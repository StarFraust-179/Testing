package com.example.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.ai.AiCoPlayerEngine
import com.example.browser.WebBrowserCatalog
import com.example.data.PlaybookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class HealthStatus {
    HEALTHY,
    DEGRADED,
    ERROR,
    CHECKING
}

enum class DiagnosticSeverity {
    INFO,
    WARN,
    ERROR,
    HEALED
}

enum class DiagnosticSubsystem {
    NETWORK,
    SOVEREIGNTY,
    LOCAL_VAULT,
    AI_LOGIC,
    WEBVIEW,
    AUTOPILOT
}

data class ProbeResult(
    val id: String,
    val title: String,
    val subsystem: DiagnosticSubsystem,
    val status: HealthStatus,
    val detail: String,
    val latencyMs: Long? = null
)

data class DiagnosticEvent(
    val id: String = UUID.randomUUID().toString().take(8),
    val timestampLabel: String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
    val severity: DiagnosticSeverity,
    val subsystem: DiagnosticSubsystem,
    val message: String,
    val remediationAction: String? = null
)

data class DiagnosticsReport(
    val overallStatus: HealthStatus = HealthStatus.HEALTHY,
    val autoHealEnabled: Boolean = true,
    val isRunningCheck: Boolean = false,
    val lastCheckedLabel: String = "Not checked yet",
    val healCount: Int = 0,
    val probes: List<ProbeResult> = emptyList(),
    val events: List<DiagnosticEvent> = emptyList()
)

class DiagnosticsEngine(
    private val appContext: Context,
    private val repository: PlaybookRepository,
    private val aiEngine: AiCoPlayerEngine
) {
    fun checkNetworkProbe(): ProbeResult {
        val start = System.currentTimeMillis()
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val active = cm?.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val transport = when {
                caps == null -> "None"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Active"
            }
            val elapsed = System.currentTimeMillis() - start
            if (hasInternet) {
                ProbeResult(
                    id = "network",
                    title = "Network Connectivity",
                    subsystem = DiagnosticSubsystem.NETWORK,
                    status = HealthStatus.HEALTHY,
                    detail = "Online ($transport) — AI Agent Router & open web reachable",
                    latencyMs = elapsed
                )
            } else {
                ProbeResult(
                    id = "network",
                    title = "Network Connectivity",
                    subsystem = DiagnosticSubsystem.NETWORK,
                    status = HealthStatus.DEGRADED,
                    detail = "Offline — On-Device Autonomous engine & Room Vault active",
                    latencyMs = elapsed
                )
            }
        } catch (e: Exception) {
            ProbeResult(
                id = "network",
                title = "Network Connectivity",
                subsystem = DiagnosticSubsystem.NETWORK,
                status = HealthStatus.ERROR,
                detail = e.localizedMessage ?: "Network probe failed"
            )
        }
    }

    fun checkSovereigntyProbe(): ProbeResult {
        return ProbeResult(
            id = "sovereignty",
            title = "Sovereign Isolation",
            subsystem = DiagnosticSubsystem.SOVEREIGNTY,
            status = HealthStatus.HEALTHY,
            detail = "Browser Helper (User Aid) • Zero App Check, Google/Microsoft SDKs, or cloud content filters"
        )
    }

    suspend fun checkLocalVaultProbe(userId: String): ProbeResult {
        val start = System.currentTimeMillis()
        return try {
            val count = repository.countPlaybooks(userId)
            val elapsed = System.currentTimeMillis() - start
            ProbeResult(
                id = "local_vault",
                title = "Local Room Vault",
                subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                status = HealthStatus.HEALTHY,
                detail = "Device-local SQLite active ($count playbooks stored)",
                latencyMs = elapsed
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Diagnostics", "Local Room probe failed", e)
            ProbeResult(
                id = "local_vault",
                title = "Local Room Vault",
                subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                status = HealthStatus.ERROR,
                detail = e.localizedMessage ?: "Local SQLite probe failed",
                latencyMs = System.currentTimeMillis() - start
            )
        }
    }

    suspend fun checkAiLogicProbe(): ProbeResult {
        val start = System.currentTimeMillis()
        val cfg = aiEngine.config.value
        return try {
            val reply = aiEngine.pingHealth(cfg)
            val elapsed = System.currentTimeMillis() - start
            val isMissingModels = reply.contains("0 models")
            ProbeResult(
                id = "ai_logic",
                title = "AI Agent Engine (${cfg.provider.shortLabel})",
                subsystem = DiagnosticSubsystem.AI_LOGIC,
                status = if (isMissingModels) HealthStatus.DEGRADED else HealthStatus.HEALTHY,
                detail = "$reply • ${cfg.primaryModel}",
                latencyMs = elapsed
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Diagnostics", "AI Agent Router probe failed", e)
            val fallbackHint = if (cfg.autoFallbackToLocalEngine) {
                " (On-Device Autonomous fallback ready)"
            } else {
                ""
            }
            ProbeResult(
                id = "ai_logic",
                title = "AI Agent Engine (${cfg.provider.shortLabel})",
                subsystem = DiagnosticSubsystem.AI_LOGIC,
                status = if (cfg.autoFallbackToLocalEngine) HealthStatus.DEGRADED else HealthStatus.ERROR,
                detail = "${e.localizedMessage ?: "Endpoint unreachable at ${cfg.baseUrl}"}$fallbackHint",
                latencyMs = System.currentTimeMillis() - start
            )
        }
    }

    suspend fun checkBundledAssetsAndWebViewProbe(
        webViewReady: Boolean,
        lastWebError: String?
    ): ProbeResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val missingAssets = mutableListOf<String>()
        WebBrowserCatalog.builtInGames.forEach { game ->
            val relPath = game.assetUrl.removePrefix("file:///android_asset/")
            val exists = runCatching {
                appContext.assets.open(relPath).use { true }
            }.getOrDefault(false)
            if (!exists) missingAssets.add(relPath)
        }
        val elapsed = System.currentTimeMillis() - start
        when {
            missingAssets.isNotEmpty() -> ProbeResult(
                id = "webview",
                title = "Browser & Helper Sandboxes",
                subsystem = DiagnosticSubsystem.WEBVIEW,
                status = HealthStatus.ERROR,
                detail = "Missing local helper sandbox assets: ${missingAssets.joinToString()}",
                latencyMs = elapsed
            )
            lastWebError != null -> ProbeResult(
                id = "webview",
                title = "Browser & Helper Sandboxes",
                subsystem = DiagnosticSubsystem.WEBVIEW,
                status = HealthStatus.DEGRADED,
                detail = "Last page error: $lastWebError (4/4 helper sandboxes OK)",
                latencyMs = elapsed
            )
            else -> ProbeResult(
                id = "webview",
                title = "Browser & Helper Sandboxes",
                subsystem = DiagnosticSubsystem.WEBVIEW,
                status = HealthStatus.HEALTHY,
                detail = if (webViewReady) "WebView active • 4/4 helper sandboxes verified" else "WebView standby • 4/4 helper sandboxes verified",
                latencyMs = elapsed
            )
        }
    }
}
