package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.model.AiAgentProvider
import com.example.model.AiLearningMemory
import com.example.model.AiPatchProposal
import com.example.model.AiRouterConfig
import com.example.model.AutoLearnUpgradeResult
import com.example.model.AutoPilotSpeed
import com.example.model.AutoPilotStepDecision
import com.example.model.LearningMemoryDraft
import com.example.model.LearningMemoryType
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.RuleActionType
import com.example.model.UnderCodeScanResult
import com.example.model.VisionBox
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "OpenAiAgentRouter"
private const val LEGACY_OLLAMA_PREFS = "neo_arcade_ollama_prefs"
private const val PREFS_NAME = "neo_arcade_ai_router_prefs"
private const val KEY_ACTIVE_PROVIDER = "active_provider"
private const val KEY_AUTO_FALLBACK_LOCAL = "auto_fallback_local"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val HEALTH_TIMEOUT_MS = 7_000L
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

/**
 * Open AI Agent Router with zero cloud content filters or App Check dependencies.
 * Routes seamlessly across OpenRouter open-weights models, Groq, Local Ollama / Self-Hosted,
 * Custom OpenAI-Compatible endpoints, and the On-Device Local Autonomous engine.
 */
class AiCoPlayerEngine(appContext: Context) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyPrefs = appContext.getSharedPreferences(LEGACY_OLLAMA_PREFS, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadActiveConfig())
    val config: StateFlow<AiRouterConfig> = _config.asStateFlow()

    private val _discoveredModels = MutableStateFlow<List<String>>(emptyList())
    val discoveredModels: StateFlow<List<String>> = _discoveredModels.asStateFlow()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val healthClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private fun loadActiveConfig(): AiRouterConfig {
        val activeProvider = AiAgentProvider.fromRaw(prefs.getString(KEY_ACTIVE_PROVIDER, null))
        val autoFallback = prefs.getBoolean(KEY_AUTO_FALLBACK_LOCAL, true)
        return loadProfileForProvider(activeProvider, autoFallback)
    }

    fun loadProfileForProvider(
        provider: AiAgentProvider,
        autoFallback: Boolean = _config.value.autoFallbackToLocalEngine
    ): AiRouterConfig {
        val p = provider.name
        val legacyUrl = if (provider == AiAgentProvider.OLLAMA_LOCAL) {
            legacyPrefs.getString("ollama_base_url", null)
        } else null
        val legacyPrimary = if (provider == AiAgentProvider.OLLAMA_LOCAL) {
            legacyPrefs.getString("ollama_primary_model", null)
        } else null
        val legacyFast = if (provider == AiAgentProvider.OLLAMA_LOCAL) {
            legacyPrefs.getString("ollama_fast_model", null)
        } else null
        val legacyFallback = if (provider == AiAgentProvider.OLLAMA_LOCAL) {
            legacyPrefs.getString("ollama_fallback_text_model", null)
        } else null

        val rawUrl = prefs.getString("${p}_base_url", legacyUrl ?: provider.defaultBaseUrl)
            ?: provider.defaultBaseUrl
        val primary = prefs.getString("${p}_primary_model", legacyPrimary ?: provider.defaultPrimaryModel)
            ?: provider.defaultPrimaryModel
        val fast = prefs.getString("${p}_fast_model", legacyFast ?: provider.defaultFastModel)
            ?: provider.defaultFastModel
        val fallback = prefs.getString("${p}_fallback_model", legacyFallback ?: provider.defaultFallbackModel)
            ?: provider.defaultFallbackModel
        val apiKey = prefs.getString("${p}_api_key", "") ?: ""

        return AiRouterConfig(
            provider = provider,
            baseUrl = normalizeBaseUrl(rawUrl, provider),
            primaryModel = primary.trim().ifBlank { provider.defaultPrimaryModel },
            fastModel = fast.trim().ifBlank { provider.defaultFastModel },
            fallbackTextModel = fallback.trim().ifBlank { provider.defaultFallbackModel },
            apiKey = apiKey.trim(),
            autoFallbackToLocalEngine = autoFallback
        )
    }

    fun selectProvider(provider: AiAgentProvider): AiRouterConfig {
        val loaded = loadProfileForProvider(provider, _config.value.autoFallbackToLocalEngine)
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, provider.name).apply()
        _config.value = loaded
        _discoveredModels.value = provider.curatedModels
        return loaded
    }

    fun updateConfig(
        provider: AiAgentProvider = _config.value.provider,
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String = _config.value.fallbackTextModel,
        apiKey: String = _config.value.apiKey,
        autoFallbackToLocalEngine: Boolean = _config.value.autoFallbackToLocalEngine
    ): AiRouterConfig {
        val normalized = AiRouterConfig(
            provider = provider,
            baseUrl = normalizeBaseUrl(baseUrl, provider),
            primaryModel = primaryModel.trim().ifBlank { provider.defaultPrimaryModel },
            fastModel = fastModel.trim().ifBlank { provider.defaultFastModel },
            fallbackTextModel = fallbackTextModel.trim().ifBlank { provider.defaultFallbackModel },
            apiKey = apiKey.trim(),
            autoFallbackToLocalEngine = autoFallbackToLocalEngine
        )
        val p = provider.name
        prefs.edit()
            .putString(KEY_ACTIVE_PROVIDER, provider.name)
            .putBoolean(KEY_AUTO_FALLBACK_LOCAL, normalized.autoFallbackToLocalEngine)
            .putString("${p}_base_url", normalized.baseUrl)
            .putString("${p}_primary_model", normalized.primaryModel)
            .putString("${p}_fast_model", normalized.fastModel)
            .putString("${p}_fallback_model", normalized.fallbackTextModel)
            .putString("${p}_api_key", normalized.apiKey)
            .apply()
        _config.value = normalized
        return normalized
    }

    fun normalizeBaseUrl(raw: String, provider: AiAgentProvider = _config.value.provider): String {
        val trimmed = raw.trim().trimEnd('/')
        if (provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return AiAgentProvider.LOCAL_AUTONOMOUS.defaultBaseUrl
        }
        if (trimmed.isBlank()) return provider.defaultBaseUrl
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            val defaultScheme = if (trimmed.startsWith("127.") ||
                trimmed.startsWith("10.") ||
                trimmed.startsWith("192.168.") ||
                trimmed.startsWith("localhost", ignoreCase = true)
            ) {
                "http://"
            } else {
                "https://"
            }
            "$defaultScheme$trimmed"
        }
        return withScheme.trimEnd('/')
    }

    suspend fun fetchAvailableModels(cfg: AiRouterConfig = _config.value): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (cfg.provider) {
                    AiAgentProvider.LOCAL_AUTONOMOUS -> {
                        val list = AiAgentProvider.LOCAL_AUTONOMOUS.curatedModels
                        _discoveredModels.value = list
                        list
                    }

                    AiAgentProvider.OLLAMA_LOCAL -> {
                        val reqBuilder = Request.Builder()
                            .url("${cfg.baseUrl}/api/tags")
                            .get()
                        if (cfg.apiKey.isNotBlank()) {
                            reqBuilder.header("Authorization", "Bearer ${cfg.apiKey}")
                        }
                        val bodyStr = executeCall(healthClient, reqBuilder.build())
                        val root = JSONObject(bodyStr)
                        val arr = root.optJSONArray("models") ?: JSONArray()
                        val names = buildList {
                            for (i in 0 until arr.length()) {
                                val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                                if (name.isNotBlank()) add(name)
                            }
                        }.distinct()
                        _discoveredModels.value = names
                        names
                    }

                    AiAgentProvider.OPENROUTER,
                    AiAgentProvider.GROQ,
                    AiAgentProvider.CUSTOM_OPENAI -> {
                        val modelsUrl = buildOpenAiModelsUrl(cfg.baseUrl)
                        val reqBuilder = Request.Builder()
                            .url(modelsUrl)
                            .get()
                        if (cfg.apiKey.isNotBlank()) {
                            reqBuilder.header("Authorization", "Bearer ${cfg.apiKey}")
                        }
                        if (cfg.provider == AiAgentProvider.OPENROUTER) {
                            reqBuilder.header("HTTP-Referer", "https://neoarcade.local")
                            reqBuilder.header("X-Title", "The Neo Arcade Duo-Player")
                        }
                        val bodyStr = executeCall(healthClient, reqBuilder.build())
                        val root = JSONObject(bodyStr)
                        val arr = root.optJSONArray("data") ?: JSONArray()
                        val parsed = buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id").trim()
                                if (id.isNotBlank()) add(id)
                            }
                        }
                        val prioritized = if (cfg.provider == AiAgentProvider.OPENROUTER) {
                            // Favor open-weights families (Qwen, Llama, Mistral, DeepSeek, Gemma) first
                            val openWeights = parsed.filter { id ->
                                val low = id.lowercase()
                                low.contains("llama") ||
                                    low.contains("qwen") ||
                                    low.contains("mistral") ||
                                    low.contains("deepseek") ||
                                    low.contains("gemma") ||
                                    low.contains("phi")
                            }
                            (cfg.provider.curatedModels + openWeights + parsed).distinct().take(40)
                        } else {
                            (cfg.provider.curatedModels + parsed).distinct().take(40)
                        }
                        _discoveredModels.value = prioritized
                        prioritized
                    }
                }
            }
        }

    suspend fun pingHealth(cfg: AiRouterConfig = _config.value): String = withTimeout(HEALTH_TIMEOUT_MS) {
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return@withTimeout "Active (On-Device DOM/Telemetry engine • 0ms offline)"
        }
        if (cfg.provider.requiresApiKey && cfg.apiKey.isBlank()) {
            throw IllegalStateException(
                "${cfg.provider.displayName} API key not set — configure in Settings -> AI Agent Engine"
            )
        }
        val result = fetchAvailableModels(cfg)
        val models = result.getOrElse { err ->
            throw IllegalStateException(
                "${cfg.provider.shortLabel} unreachable at ${cfg.baseUrl}: ${err.localizedMessage ?: "Connection failed"}"
            )
        }
        if (models.isEmpty()) {
            return@withTimeout "${cfg.provider.shortLabel} online @ ${cfg.baseUrl} (0 models returned)"
        }
        val activeMatch = models.firstOrNull { it.equals(cfg.primaryModel, ignoreCase = true) }
            ?: models.firstOrNull { it.equals(cfg.fastModel, ignoreCase = true) }
            ?: cfg.primaryModel
        "${cfg.provider.shortLabel} online (${models.size} models • $activeMatch ready)"
    }

    private fun formatMemoryContext(memories: List<AiLearningMemory>): String {
        if (memories.isEmpty()) return "None stored yet."
        return memories.take(8).joinToString("\n") { m ->
            "- [${m.parsedMemoryType.displayLabel} | conf=${m.confidence}% | x${m.reinforcedCount}] ${m.insight}"
        }
    }

    suspend fun scanUnderCodeAndScreen(
        screenshot: Bitmap?,
        pageTitle: String,
        pageUrl: String,
        domAndCodeDump: String,
        memories: List<AiLearningMemory> = emptyList()
    ): UnderCodeScanResult {
        val cfg = _config.value
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return LocalAutonomousEngine.scanUnderCode(pageTitle, pageUrl, domAndCodeDump, memories)
        }

        val memoryPrompt = formatMemoryContext(memories)
        val systemPrompt = """
            You are The Neo Arcade Duo-Player's Under-Code & Vision Browser Helper analyzer (${cfg.provider.displayName}).
            Inspect the webpage DOM, inline JavaScript, interactive buttons, AI Learning Memory, and screenshot (if provided).
            Respond ONLY with valid JSON matching this exact structure:
            {
              "gameTitle": "string",
              "genre": "string",
              "winCondition": "string explaining page goal or workflow",
              "controlsSummary": "string summarizing buttons/touch zones/keys",
              "strategySummary": "string step-by-step browser helper strategy",
              "detectedObjects": [
                { "label": "string", "category": "PLAYER|TARGET|HAZARD|CONTROL|HUD", "left": 0.1, "top": 0.1, "right": 0.3, "bottom": 0.2 }
              ],
              "suggestedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 75 }
              ]
            }
            Normalized coordinates must be floats in [0.0, 1.0]. Include 2 to 6 concrete suggestedRules.
        """.trimIndent()

        val userPrompt = """
            Analyze this webpage so the user's Browser Helper can assist immediately without manual teaching.
            Page Title: $pageTitle
            Page URL: $pageUrl
            AI Learning Memory Bank:
            $memoryPrompt
            Extracted DOM & Under-Code Snapshot:
            $domAndCodeDump
        """.trimIndent()

        return try {
            val (json, _) = routeJsonCall(
                preferFastModel = false,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                screenshot = screenshot
            )
            val parsedDom = runCatching { JSONObject(domAndCodeDump) }.getOrNull()
            UnderCodeScanResult(
                gameTitle = json.optString("gameTitle", pageTitle.ifBlank { "Web Helper Target" }),
                genre = json.optString("genre", "Web Utility"),
                winCondition = json.optString("winCondition", "Follow on-screen workflow objectives."),
                controlsSummary = json.optString("controlsSummary", "Tap / Swipe / Arrow keys"),
                strategySummary = json.optString("strategySummary", "Track primary interactive targets and avoid hazards."),
                domCluesCount = parsedDom?.optInt("interactiveCount", 0) ?: 0,
                canvasCount = parsedDom?.optInt("canvasCount", 0) ?: 0,
                detectedBoxes = parseBoxes(json.optJSONArray("detectedObjects")),
                suggestedRules = parseRules(json.optJSONArray("suggestedRules")),
                rawCodeSnippet = parsedDom?.optString("inlineScriptSample", "")?.take(1200)
                    ?: domAndCodeDump.take(1200)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg.autoFallbackToLocalEngine) {
                Log.w(TAG, "Provider ${cfg.provider.shortLabel} scan failed; falling back to LocalAutonomousEngine", e)
                LocalAutonomousEngine.scanUnderCode(pageTitle, pageUrl, domAndCodeDump, memories)
            } else {
                throw e
            }
        }
    }

    suspend fun decideNextAutoPilotMove(
        screenshot: Bitmap?,
        pageUrl: String,
        domTelemetry: String,
        activePlaybook: Playbook?,
        activeRules: List<PlaybookRule>,
        overdriveFastVision: Boolean = false,
        memories: List<AiLearningMemory> = emptyList()
    ): AutoPilotStepDecision {
        val cfg = _config.value
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return LocalAutonomousEngine.decideNextMove(pageUrl, domTelemetry, activePlaybook, activeRules, memories)
        }

        val rulesPrompt = if (activeRules.isEmpty()) {
            "No custom user rules yet; rely on computer vision and DOM telemetry."
        } else {
            activeRules.filter { it.enabled }.take(10).joinToString("\n") { r ->
                "- [P${r.priority}] ${r.label}: IF (${r.triggerCondition}) -> ${r.actionType} at (${r.targetX}, ${r.targetY}) key=${r.keyCode ?: "none"}"
            }
        }
        val memoryPrompt = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's real-time AI Browser Helper (${cfg.provider.displayName}).
            Analyze the screenshot, DOM telemetry, AI Learning Memory, and Playbook rules, then output the single best immediate action as valid JSON:
            {
              "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS",
              "targetX": 0.5,
              "targetY": 0.5,
              "keyCode": null,
              "reasoning": "concise live explanation of what is seen and chosen action",
              "scoreEstimate": "visible state or null",
              "detectedObjects": [
                { "label": "string", "category": "PLAYER|TARGET|HAZARD|CONTROL|HUD", "left": 0.1, "top": 0.1, "right": 0.25, "bottom": 0.2 }
              ]
            }
            Normalized coordinates must be floats in [0.0, 1.0].
        """.trimIndent()

        val userPrompt = """
            URL: $pageUrl
            Helper Strategy: ${activePlaybook?.strategySummary ?: "General visual page assistance"}
            Goal Condition: ${activePlaybook?.winCondition ?: "Assist user cleanly and avoid errors"}
            AI Learning Memory Bank:
            $memoryPrompt
            Active Rules:
            $rulesPrompt

            Live DOM Telemetry:
            $domTelemetry

            Decide the single best immediate action right now.
        """.trimIndent()

        return try {
            val (json, usedModel) = routeJsonCall(
                preferFastModel = overdriveFastVision,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                screenshot = screenshot
            )
            val shortModel = usedModel.substringAfterLast('/').substringBefore(":")
            val prefix = if (overdriveFastVision) "Overdrive ${cfg.provider.shortLabel}" else cfg.provider.shortLabel
            AutoPilotStepDecision(
                actionType = RuleActionType.fromRaw(json.optString("actionType", "TAP")),
                targetX = json.optDouble("targetX", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                targetY = json.optDouble("targetY", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                keyCode = json.optString("keyCode").takeIf { it.isNotBlank() && it != "null" },
                reasoning = json.optString("reasoning", "Tracking optimal target"),
                boxes = parseBoxes(json.optJSONArray("detectedObjects")),
                scoreEstimate = json.optString("scoreEstimate").takeIf { it.isNotBlank() && it != "null" },
                engineSource = "$prefix ($shortModel)"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg.autoFallbackToLocalEngine) {
                Log.w(TAG, "Provider ${cfg.provider.shortLabel} step failed; falling back to LocalAutonomousEngine", e)
                LocalAutonomousEngine.decideNextMove(pageUrl, domTelemetry, activePlaybook, activeRules, memories)
                    .copy(engineSource = "On-Device Fallback")
            } else {
                throw e
            }
        }
    }

    suspend fun compileTaughtInstructionToRules(
        userInstruction: String,
        pageTitle: String,
        pageUrl: String,
        pinnedX: Float?,
        pinnedY: Float?
    ): List<PlaybookRule> {
        val cfg = _config.value
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return LocalAutonomousEngine.compileTaughtInstruction(userInstruction, pinnedX, pinnedY)
        }

        val pinHint = if (pinnedX != null && pinnedY != null) {
            "User pinned screen coordinate: x=${"%.3f".format(pinnedX)}, y=${"%.3f".format(pinnedY)}"
        } else {
            "No specific coordinate pinned."
        }

        val systemPrompt = """
            Convert natural-language browser helper coaching from a user into precise, executable Playbook rules with normalized coordinates [0.0, 1.0].
            Respond ONLY with valid JSON:
            {
              "rules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 75 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Page: $pageTitle ($pageUrl)
            $pinHint
            User Teaching Instruction: "$userInstruction"

            Convert this coaching instruction into 1 to 4 clear Playbook rules.
        """.trimIndent()

        return try {
            val (json, _) = routeJsonCall(
                preferFastModel = false,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                screenshot = null
            )
            parseRules(json.optJSONArray("rules")).ifEmpty {
                LocalAutonomousEngine.compileTaughtInstruction(userInstruction, pinnedX, pinnedY)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg.autoFallbackToLocalEngine) {
                Log.w(TAG, "Teach compile failed on ${cfg.provider.shortLabel}; falling back locally", e)
                LocalAutonomousEngine.compileTaughtInstruction(userInstruction, pinnedX, pinnedY)
            } else {
                throw e
            }
        }
    }

    suspend fun generateAiPatch(
        errorSummaryLines: List<String>,
        pageTitle: String,
        pageUrl: String,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>,
        memories: List<AiLearningMemory> = emptyList()
    ): AiPatchProposal {
        val cfg = _config.value
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return LocalAutonomousEngine.generatePatch(errorSummaryLines, activePlaybook, currentRules)
        }

        val errorsText = if (errorSummaryLines.isEmpty()) {
            "No fatal crashes, optimize stability and response precision."
        } else {
            errorSummaryLines.take(12).joinToString("\n")
        }
        val rulesText = currentRules.take(8).joinToString("\n") {
            "- ${it.label} [${it.actionType}] @ (${it.targetX},${it.targetY}): ${it.triggerCondition}"
        }.ifBlank { "None" }
        val memoryText = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's Patch Center Engineer (${cfg.provider.displayName}).
            Analyze runtime errors, WebView console failures, AI Learning Memory, and Auto-Pilot stalls to synthesize a fix.
            Respond ONLY with valid JSON:
            {
              "patchTitle": "string",
              "rootCause": "string",
              "patchType": "PLAYBOOK_UPGRADE|RULE_INJECTION|WEBVIEW_SHIELD_FIX|ENGINE_TUNING",
              "fixSummary": "string",
              "patchedStrategy": "string",
              "recommendedSpeed": "CAREFUL|BALANCED|TURBO|OVERDRIVE|null",
              "clearWebCache": false,
              "confidencePercent": 90,
              "patchedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 80 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Target Page: $pageTitle ($pageUrl)
            Active Playbook: ${activePlaybook?.title ?: "None"} | Strategy: ${activePlaybook?.strategySummary ?: "General"}
            AI Learning Memory:
            $memoryText
            Existing Rules:
            $rulesText

            Recent Diagnostic & Error Logs:
            $errorsText

            Generate a targeted AI Patch fixing the root cause and improving reliability.
        """.trimIndent()

        return try {
            val (json, _) = routeJsonCall(
                preferFastModel = false,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                screenshot = null
            )
            val recSpeed = json.optString("recommendedSpeed").takeIf { it.isNotBlank() && it != "null" }?.let { raw ->
                AutoPilotSpeed.entries.firstOrNull { it.name == raw }
            }
            AiPatchProposal(
                patchTitle = json.optString("patchTitle", "Stability & Reflex Patch").take(100),
                rootCause = json.optString("rootCause", "Detected transient page or DOM desync.").take(300),
                patchType = json.optString("patchType", "PLAYBOOK_UPGRADE"),
                fixSummary = json.optString("fixSummary", "Refined trigger timing and action coordinates.").take(400),
                patchedStrategy = json.optString("patchedStrategy", activePlaybook?.strategySummary.orEmpty()).take(1000),
                patchedRules = parseRules(json.optJSONArray("patchedRules")),
                recommendedSpeed = recSpeed,
                clearWebCache = json.optBoolean("clearWebCache", false),
                confidencePercent = json.optInt("confidencePercent", 90).coerceIn(50, 99)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg.autoFallbackToLocalEngine) {
                Log.w(TAG, "Patch generation failed on ${cfg.provider.shortLabel}; falling back locally", e)
                LocalAutonomousEngine.generatePatch(errorSummaryLines, activePlaybook, currentRules)
            } else {
                throw e
            }
        }
    }

    suspend fun evolveAndUpgradePlaybook(
        pageTitle: String,
        pageUrl: String,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>,
        experienceLog: List<String>,
        memories: List<AiLearningMemory> = emptyList()
    ): AutoLearnUpgradeResult {
        val cfg = _config.value
        if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
            return LocalAutonomousEngine.evolveAndUpgrade(pageTitle, activePlaybook, currentRules, experienceLog, memories)
        }

        val expText = experienceLog.takeLast(16).joinToString("\n").ifBlank { "Standard active session." }
        val rulesText = currentRules.take(8).joinToString("\n") {
            "- [P${it.priority}] ${it.label}: ${it.triggerCondition} -> ${it.actionType} (${it.targetX},${it.targetY})"
        }.ifBlank { "No rules yet" }
        val memoryText = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's Autonomous Learning Memory & Upgrade Engine (${cfg.provider.displayName}).
            Inspect telemetry, AI Learning Memory, and existing rules to evolve higher-precision rules and store lasting memory insights.
            Respond ONLY with valid JSON:
            {
              "upgradeNotes": "string",
              "improvedStrategy": "string",
              "recommendedSpeed": "CAREFUL|BALANCED|TURBO|OVERDRIVE|null",
              "upgradedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 80 }
              ],
              "extractedMemories": [
                { "memoryType": "WIN_TACTIC|HAZARD_AVOID|CONTROL_MAPPING|PATCH_FIX|PLAYER_PREFERENCE", "insight": "string", "confidence": 88 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Page: $pageTitle ($pageUrl)
            Current Strategy: ${activePlaybook?.strategySummary ?: "Adaptive visual assistance"}
            Existing AI Learning Memory Bank:
            $memoryText
            Current Rules:
            $rulesText

            Recent Experience Buffer:
            $expText

            Synthesize an upgraded strategy, 1 to 4 higher-precision rules, and 1 to 3 durable AI Learning Memory insights.
        """.trimIndent()

        return try {
            val (json, _) = routeJsonCall(
                preferFastModel = false,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                screenshot = null
            )
            val recSpeed = json.optString("recommendedSpeed").takeIf { it.isNotBlank() && it != "null" }?.let { raw ->
                AutoPilotSpeed.entries.firstOrNull { it.name == raw }
            }
            AutoLearnUpgradeResult(
                upgradeNotes = json.optString("upgradeNotes", "Refined move prioritization from live telemetry.").take(350),
                improvedStrategy = json.optString("improvedStrategy", activePlaybook?.strategySummary.orEmpty()).take(1000),
                upgradedRules = parseRules(json.optJSONArray("upgradedRules")),
                recommendedSpeed = recSpeed,
                extractedMemories = parseMemoryDrafts(json.optJSONArray("extractedMemories"))
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cfg.autoFallbackToLocalEngine) {
                Log.w(TAG, "Auto-upgrade failed on ${cfg.provider.shortLabel}; falling back locally", e)
                LocalAutonomousEngine.evolveAndUpgrade(pageTitle, activePlaybook, currentRules, experienceLog, memories)
            } else {
                throw e
            }
        }
    }

    private suspend fun routeJsonCall(
        preferFastModel: Boolean,
        systemPrompt: String,
        userPrompt: String,
        screenshot: Bitmap?
    ): Pair<JSONObject, String> {
        val cfg = _config.value
        if (cfg.provider.requiresApiKey && cfg.apiKey.isBlank()) {
            throw IllegalStateException(
                "${cfg.provider.displayName} API key is empty — add it in Settings -> AI Agent Engine."
            )
        }

        val discovered = _discoveredModels.value
        val imageBase64 = if (screenshot != null) encodeBitmapToBase64Jpeg(screenshot) else null

        val candidateOrder = buildList {
            if (imageBase64 != null) {
                if (preferFastModel) {
                    add(cfg.fastModel)
                    add(cfg.primaryModel)
                } else {
                    add(cfg.primaryModel)
                    add(cfg.fastModel)
                }
                add(cfg.fallbackTextModel)
            } else {
                add(cfg.fallbackTextModel)
                add(cfg.primaryModel)
                add(cfg.fastModel)
            }
            discovered.take(3).forEach { if (it !in this) add(it) }
        }.filter { it.isNotBlank() }.distinct()

        var lastError: Exception? = null
        for (modelName in candidateOrder) {
            try {
                val json = withTimeout(PRIMARY_TIMEOUT_MS) {
                    if (cfg.provider == AiAgentProvider.OLLAMA_LOCAL) {
                        requestOllamaChat(cfg, modelName, systemPrompt, userPrompt, imageBase64)
                    } else {
                        requestOpenAiCompatibleChat(cfg, modelName, systemPrompt, userPrompt, imageBase64)
                    }
                }
                return json to modelName
            } catch (e: CancellationException) {
                throw e
            } catch (e: ProviderHttpException) {
                lastError = e
                // Auth errors (401/403) won't succeed on alternate models for the same provider key
                if (e.statusCode == 401 || e.statusCode == 403) {
                    throw e
                }
                // If model is text-only and rejected image input, retry same model without image
                if ((e.statusCode == 400 || e.statusCode == 422) && imageBase64 != null) {
                    try {
                        val jsonNoImg = withTimeout(PRIMARY_TIMEOUT_MS) {
                            val fallbackPrompt = "$userPrompt\n(Screenshot omitted for text-only model; rely on DOM/Code telemetry.)"
                            if (cfg.provider == AiAgentProvider.OLLAMA_LOCAL) {
                                requestOllamaChat(cfg, modelName, systemPrompt, fallbackPrompt, null)
                            } else {
                                requestOpenAiCompatibleChat(cfg, modelName, systemPrompt, fallbackPrompt, null)
                            }
                        }
                        return jsonNoImg to modelName
                    } catch (inner: CancellationException) {
                        throw inner
                    } catch (inner: Exception) {
                        lastError = inner
                    }
                }
                if (e.statusCode in listOf(400, 404, 422, 429)) {
                    Log.w(TAG, "${cfg.provider.shortLabel} model '$modelName' HTTP ${e.statusCode}, trying next candidate")
                    continue
                }
                throw e
            } catch (e: IOException) {
                throw IllegalStateException(
                    "${cfg.provider.displayName} unreachable at ${cfg.baseUrl}. Check URL or Settings -> AI Agent Engine.",
                    e
                )
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "${cfg.provider.shortLabel} call with '$modelName' failed, trying next if available", e)
            }
        }

        throw lastError ?: IllegalStateException("No responsive model available for ${cfg.provider.displayName}.")
    }

    private suspend fun requestOllamaChat(
        cfg: AiRouterConfig,
        modelName: String,
        systemPrompt: String,
        userPrompt: String,
        imageBase64: String?
    ): JSONObject = withContext(Dispatchers.IO) {
        val systemMsg = JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        }
        val userMsg = JSONObject().apply {
            put("role", "user")
            put("content", userPrompt)
            if (imageBase64 != null) {
                put("images", JSONArray().apply { put(imageBase64) })
            }
        }
        val payload = JSONObject().apply {
            put("model", modelName)
            put("messages", JSONArray().apply {
                put(systemMsg)
                put(userMsg)
            })
            put("format", "json")
            put("stream", false)
            put("options", JSONObject().apply {
                put("temperature", 0.2)
                put("num_predict", 1400)
            })
        }

        val reqBuilder = Request.Builder()
            .url("${cfg.baseUrl}/api/chat")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (cfg.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${cfg.apiKey}")
        }

        val rawResponse = executeCall(client, reqBuilder.build())
        val envelope = JSONObject(rawResponse)
        val errField = envelope.optString("error")
        if (errField.isNotBlank()) {
            throw IllegalStateException("Ollama error ($modelName): $errField")
        }
        val content = envelope.optJSONObject("message")?.optString("content").orEmpty()
        if (content.isBlank()) {
            throw IllegalStateException("Ollama ($modelName) returned empty response.")
        }
        extractJsonObject(content)
    }

    private suspend fun requestOpenAiCompatibleChat(
        cfg: AiRouterConfig,
        modelName: String,
        systemPrompt: String,
        userPrompt: String,
        imageBase64: String?,
        includeResponseFormat: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        val systemMsg = JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        }
        val userMsg = JSONObject().apply {
            put("role", "user")
            if (imageBase64 != null) {
                put(
                    "content",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", userPrompt)
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put(
                                "image_url",
                                JSONObject().apply {
                                    put("url", "data:image/jpeg;base64,$imageBase64")
                                }
                            )
                        })
                    }
                )
            } else {
                put("content", userPrompt)
            }
        }
        val payload = JSONObject().apply {
            put("model", modelName)
            put("messages", JSONArray().apply {
                put(systemMsg)
                put(userMsg)
            })
            put("temperature", 0.2)
            put("max_tokens", 1400)
            put("stream", false)
            if (includeResponseFormat) {
                put("response_format", JSONObject().apply { put("type", "json_object") })
            }
        }

        val endpointUrl = buildOpenAiCompletionsUrl(cfg.baseUrl)
        val reqBuilder = Request.Builder()
            .url(endpointUrl)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (cfg.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${cfg.apiKey}")
        }
        if (cfg.provider == AiAgentProvider.OPENROUTER) {
            reqBuilder.header("HTTP-Referer", "https://neoarcade.local")
            reqBuilder.header("X-Title", "The Neo Arcade Duo-Player")
        }

        val rawResponse = try {
            executeCall(client, reqBuilder.build())
        } catch (e: ProviderHttpException) {
            // Some custom/open-weights endpoints reject response_format=json_object
            if (includeResponseFormat && (e.statusCode == 400 || e.statusCode == 422) && imageBase64 == null) {
                return@withContext requestOpenAiCompatibleChat(
                    cfg = cfg,
                    modelName = modelName,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    imageBase64 = null,
                    includeResponseFormat = false
                )
            }
            throw e
        }

        val envelope = JSONObject(rawResponse)
        envelope.optJSONObject("error")?.let { errObj ->
            val msg = errObj.optString("message").ifBlank { errObj.toString() }
            throw IllegalStateException("${cfg.provider.shortLabel} error ($modelName): $msg")
        }
        val choices = envelope.optJSONArray("choices")
        val firstChoice = choices?.optJSONObject(0)
        val messageObj = firstChoice?.optJSONObject("message")
        val content = extractOpenAiMessageText(messageObj)
        if (content.isBlank()) {
            throw IllegalStateException("${cfg.provider.shortLabel} ($modelName) returned empty response.")
        }
        extractJsonObject(content)
    }

    internal fun buildOpenAiCompletionsUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return if (clean.endsWith("/chat/completions", ignoreCase = true)) {
            clean
        } else {
            "$clean/chat/completions"
        }
    }

    internal fun buildOpenAiModelsUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return when {
            clean.endsWith("/chat/completions", ignoreCase = true) ->
                clean.removeSuffix("/chat/completions") + "/models"
            clean.endsWith("/models", ignoreCase = true) -> clean
            else -> "$clean/models"
        }
    }

    private fun extractOpenAiMessageText(messageObj: JSONObject?): String {
        if (messageObj == null) return ""
        val raw = messageObj.opt("content") ?: return ""
        if (raw is String) return raw
        if (raw is JSONArray) {
            return buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i)
                    val text = part?.optString("text").orEmpty()
                    if (text.isNotBlank()) append(text)
                }
            }
        }
        return raw.toString()
    }

    private suspend fun executeCall(httpClient: OkHttpClient, request: Request): String =
        suspendCancellableCoroutine { cont ->
            val call = httpClient.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyText = res.body?.string().orEmpty()
                        if (!res.isSuccessful) {
                            val apiErr = runCatching {
                                val j = JSONObject(bodyText)
                                j.optJSONObject("error")?.optString("message")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: j.optString("error").takeIf { it.isNotBlank() }
                            }.getOrNull()
                            val msg = apiErr ?: "HTTP ${res.code} (${request.url.host})"
                            if (cont.isActive) {
                                cont.resumeWithException(ProviderHttpException(res.code, msg))
                            }
                            return
                        }
                        if (cont.isActive) {
                            cont.resume(bodyText)
                        }
                    }
                }
            })
        }

    internal fun extractJsonObject(raw: String): JSONObject {
        // Strip <think>...</think> reasoning blocks emitted by DeepSeek-R1 / Qwen3 / QwQ open-weights models
        val withoutThink = raw.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
        val cleaned = withoutThink.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        runCatching { return JSONObject(cleaned) }
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start in 0 until end) {
            return JSONObject(cleaned.substring(start, end + 1))
        }
        throw IllegalStateException("Router model returned non-JSON output: ${cleaned.take(160)}")
    }

    private fun encodeBitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        val scaled = if (maxDim > 512) {
            val scale = 512f / maxDim.toFloat()
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, stream)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseMemoryDrafts(arr: JSONArray?): List<LearningMemoryDraft> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(4)) {
                val obj = arr.optJSONObject(i) ?: continue
                val insight = obj.optString("insight", "").trim().take(400)
                if (insight.isBlank()) continue
                add(
                    LearningMemoryDraft(
                        memoryType = LearningMemoryType.fromRaw(obj.optString("memoryType", "WIN_TACTIC")),
                        insight = insight,
                        confidence = obj.optLong("confidence", 82L).coerceIn(1L, 100L)
                    )
                )
            }
        }
    }

    private fun parseBoxes(arr: JSONArray?): List<VisionBox> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val obj = arr.optJSONObject(i) ?: continue
                val left = obj.optDouble("left", 0.1).coerceIn(0.0, 1.0).toFloat()
                val top = obj.optDouble("top", 0.1).coerceIn(0.0, 1.0).toFloat()
                val right = obj.optDouble("right", (left + 0.15).coerceAtMost(1.0)).coerceIn(left.toDouble(), 1.0).toFloat()
                val bottom = obj.optDouble("bottom", (top + 0.1).coerceAtMost(1.0)).coerceIn(top.toDouble(), 1.0).toFloat()
                add(
                    VisionBox(
                        label = obj.optString("label", "Target").take(28),
                        category = obj.optString("category", "TARGET"),
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom
                    )
                )
            }
        }
    }

    private fun parseRules(arr: JSONArray?): List<PlaybookRule> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    PlaybookRule(
                        label = obj.optString("label", "Rule ${i + 1}").take(80),
                        triggerCondition = obj.optString("triggerCondition", "Always").take(300),
                        actionType = RuleActionType.fromRaw(obj.optString("actionType", "TAP")).name,
                        targetX = obj.optDouble("targetX", 0.5).coerceIn(0.0, 1.0),
                        targetY = obj.optDouble("targetY", 0.5).coerceIn(0.0, 1.0),
                        keyCode = obj.optString("keyCode").takeIf { it.isNotBlank() && it != "null" }?.take(40),
                        priority = obj.optLong("priority", 60L).coerceIn(1L, 100L),
                        enabled = true
                    )
                )
            }
        }
    }

    private class ProviderHttpException(
        val statusCode: Int,
        message: String
    ) : IOException(message)
}
