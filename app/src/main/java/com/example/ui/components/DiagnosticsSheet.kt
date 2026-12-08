package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.DiagnosticsReport
import com.example.diagnostics.HealthStatus
import com.example.diagnostics.ProbeResult
import com.example.model.AiAgentProvider
import com.example.model.AiLearningMemory
import com.example.model.AiPatchProposal
import com.example.model.AiRouterConfig
import com.example.model.LearningMemoryType
import com.example.model.PerformanceTelemetry
import com.example.model.PrivacySecurityConfig
import com.example.model.SafeWatchSite
import com.example.security.PrivacySecurityShield
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.AiPatchUiState
import com.example.viewmodel.DataUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(
    report: DiagnosticsReport,
    performance: PerformanceTelemetry,
    privacy: PrivacySecurityConfig,
    safeWatchSites: List<SafeWatchSite>,
    aiPatchState: AiPatchUiState,
    learningMemoriesState: DataUiState<List<AiLearningMemory>>,
    activeGameTitle: String,
    activeGameUrl: String,
    isAutoLearning: Boolean,
    aiRouterConfig: AiRouterConfig,
    availableRouterModels: List<String>,
    isFetchingRouterModels: Boolean,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onRunFullCheck: () -> Unit,
    onTriggerSelfHeal: () -> Unit,
    onSeedStarters: () -> Unit,
    onToggleAutoHeal: (Boolean) -> Unit,
    onClearLog: () -> Unit,
    onToggleOverdrive: (Boolean) -> Unit,
    onToggleAutoLearn: (Boolean) -> Unit,
    onTriggerAutoUpgrade: () -> Unit,
    onLoadProviderDraft: (AiAgentProvider) -> AiRouterConfig,
    onSaveRouterConfig: (
        provider: AiAgentProvider,
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String,
        apiKey: String,
        autoFallbackToLocalEngine: Boolean
    ) -> Unit,
    onRefreshRouterModels: (AiRouterConfig) -> Unit,
    onAnalyzeErrorsForPatch: () -> Unit,
    onApplyAiPatch: (AiPatchProposal) -> Unit,
    onDismissAiPatch: () -> Unit,
    onUpdatePrivacy: ((PrivacySecurityConfig) -> PrivacySecurityConfig) -> Unit,
    onWipeBrowserFootprint: () -> Unit,
    onAddSafeWatchSite: (String, Boolean, String) -> Unit,
    onToggleSafeWatchSite: (SafeWatchSite) -> Unit,
    onDeleteSafeWatchSite: (SafeWatchSite) -> Unit,
    onAddManualMemory: (LearningMemoryType, String, Boolean) -> Unit,
    onToggleMemoryPinned: (AiLearningMemory) -> Unit,
    onReinforceMemory: (AiLearningMemory) -> Unit,
    onDeleteMemory: (AiLearningMemory) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val errorCount = report.events.count {
        it.severity == DiagnosticSeverity.ERROR || it.severity == DiagnosticSeverity.WARN
    }
    val memoryCount = (learningMemoriesState as? DataUiState.Success)?.data?.size ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = statusColor(report.overallStatus),
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "COMMAND, PATCH & SHIELD",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Heals: ${report.healCount} • Blocked: ${privacy.blockedTrackersCount} • Memories: $memoryCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = statusColor(report.overallStatus).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, statusColor(report.overallStatus))
                ) {
                    Text(
                        text = when (report.overallStatus) {
                            HealthStatus.HEALTHY -> "NOMINAL"
                            HealthStatus.DEGRADED -> "DEGRADED"
                            HealthStatus.ERROR -> "ATTENTION"
                            HealthStatus.CHECKING -> "SCANNING"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor(report.overallStatus),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ElectricCyan
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Health", maxLines = 1) },
                    modifier = Modifier.testTag("diag_tab_health")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            if (errorCount > 0) "Patch ($errorCount)" else "AI Patch",
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("diag_tab_patch")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Privacy", maxLines = 1) },
                    modifier = Modifier.testTag("diag_tab_privacy")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = {
                        Text(
                            if (memoryCount > 0) "Memory ($memoryCount)" else "Memory",
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("diag_tab_memory")
                )
            }

            when (selectedTab) {
                0 -> HealthAndOverdriveTab(
                    report = report,
                    performance = performance,
                    isAutoLearning = isAutoLearning,
                    aiRouterConfig = aiRouterConfig,
                    availableRouterModels = availableRouterModels,
                    isFetchingRouterModels = isFetchingRouterModels,
                    onRunFullCheck = onRunFullCheck,
                    onTriggerSelfHeal = onTriggerSelfHeal,
                    onSeedStarters = onSeedStarters,
                    onToggleAutoHeal = onToggleAutoHeal,
                    onToggleOverdrive = onToggleOverdrive,
                    onToggleAutoLearn = onToggleAutoLearn,
                    onTriggerAutoUpgrade = onTriggerAutoUpgrade,
                    onLoadProviderDraft = onLoadProviderDraft,
                    onSaveRouterConfig = onSaveRouterConfig,
                    onRefreshRouterModels = onRefreshRouterModels
                )

                1 -> ErrorLogAndPatchTab(
                    events = report.events,
                    aiPatchState = aiPatchState,
                    onAnalyzeErrors = onAnalyzeErrorsForPatch,
                    onApplyPatch = onApplyAiPatch,
                    onDismissPatch = onDismissAiPatch,
                    onClearLog = onClearLog
                )

                2 -> PrivacySecurityMaxTab(
                    privacy = privacy,
                    safeWatchSites = safeWatchSites,
                    activePageUrl = activeGameUrl,
                    onUpdatePrivacy = onUpdatePrivacy,
                    onWipeBrowserFootprint = onWipeBrowserFootprint,
                    onAddSafeWatchSite = onAddSafeWatchSite,
                    onToggleSafeWatchSite = onToggleSafeWatchSite,
                    onDeleteSafeWatchSite = onDeleteSafeWatchSite
                )

                3 -> AiLearningMemoryTab(
                    memoriesState = learningMemoriesState,
                    activeGameTitle = activeGameTitle,
                    activeGameUrl = activeGameUrl,
                    onAddManualMemory = onAddManualMemory,
                    onTogglePinned = onToggleMemoryPinned,
                    onReinforce = onReinforceMemory,
                    onDelete = onDeleteMemory
                )
            }
        }
    }
}

@Composable
private fun HealthAndOverdriveTab(
    report: DiagnosticsReport,
    performance: PerformanceTelemetry,
    isAutoLearning: Boolean,
    aiRouterConfig: AiRouterConfig,
    availableRouterModels: List<String>,
    isFetchingRouterModels: Boolean,
    onRunFullCheck: () -> Unit,
    onTriggerSelfHeal: () -> Unit,
    onSeedStarters: () -> Unit,
    onToggleAutoHeal: (Boolean) -> Unit,
    onToggleOverdrive: (Boolean) -> Unit,
    onToggleAutoLearn: (Boolean) -> Unit,
    onTriggerAutoUpgrade: () -> Unit,
    onLoadProviderDraft: (AiAgentProvider) -> AiRouterConfig,
    onSaveRouterConfig: (
        provider: AiAgentProvider,
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String,
        apiKey: String,
        autoFallbackToLocalEngine: Boolean
    ) -> Unit,
    onRefreshRouterModels: (AiRouterConfig) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Open AI Agent Router Card
        item {
            AiAgentRouterConfigCard(
                routerConfig = aiRouterConfig,
                availableModels = availableRouterModels,
                isFetchingModels = isFetchingRouterModels,
                onLoadProviderDraft = onLoadProviderDraft,
                onSaveConfig = onSaveRouterConfig,
                onRefreshModels = onRefreshRouterModels
            )
        }

        // Aggressive Overdrive Performance Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(
                    1.5.dp,
                    if (performance.overdriveEnabled) NeonAmber else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = NeonAmber)
                            Column {
                                Text(
                                    text = "Aggressive Overdrive Engine",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonAmber
                                )
                                Text(
                                    text = "140ms reflex loop, hardware-accelerated WebView & fast vision cadence",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = performance.overdriveEnabled,
                            onCheckedChange = onToggleOverdrive,
                            modifier = Modifier.testTag("overdrive_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "Loop Rate",
                            value = if (performance.tickRateHz > 0f) "${"%.1f".format(performance.tickRateHz)} Hz" else "Standby",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Latency",
                            value = "${performance.avgLatencyMs} ms",
                            accent = CyberEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Frames",
                            value = "${performance.totalAutoPilotFrames}",
                            accent = NeonAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Auto-Learning & Upgrading Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, ElectricViolet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = ElectricViolet)
                            Column {
                                Text(
                                    text = "Auto-Learning & Upgrading (v${performance.autoLearnUpgradesCount + 1})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ElectricViolet
                                )
                                Text(
                                    text = "Evolves rules from live play every ${performance.autoLearnCycleTarget} frames",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = performance.autoLearnEnabled,
                            onCheckedChange = onToggleAutoLearn,
                            modifier = Modifier.testTag("auto_learn_switch")
                        )
                    }

                    LinearProgressIndicator(
                        progress = {
                            (performance.autoLearnCycleProgress.toFloat() /
                                performance.autoLearnCycleTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        color = ElectricViolet,
                        trackColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )

                    if (!performance.lastUpgradeSummary.isNullOrBlank()) {
                        Text(
                            text = "Last Upgrade: ${performance.lastUpgradeSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberEmerald
                        )
                    }

                    Button(
                        onClick = onTriggerAutoUpgrade,
                        enabled = !isAutoLearning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auto_upgrade_now_button")
                    ) {
                        if (isAutoLearning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Upgrading Playbook with AI...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AUTO-LEARN & UPGRADE NOW", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Autonomous Self-Healing Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Autonomous Self-Healing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Auto-recovers WebView crashes, stuck Auto-Pilot loops & transient AI errors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = report.autoHealEnabled,
                        onCheckedChange = onToggleAutoHeal,
                        modifier = Modifier.testTag("diag_auto_heal_switch")
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRunFullCheck,
                    enabled = !report.isRunningCheck,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF070B14)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("diag_run_check_button")
                ) {
                    if (report.isRunningCheck) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF070B14))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Check", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                Button(
                    onClick = onTriggerSelfHeal,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = Color(0xFF070B14)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("diag_self_heal_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Self-Heal", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSeedStarters,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("diag_seed_starters_button")
                ) {
                    Icon(Icons.Default.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Starters", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        item {
            Text(
                text = "LIVE SUBSYSTEM PROBES (${report.probes.size}) • ${report.lastCheckedLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }

        items(report.probes, key = { it.id }) { probe ->
            ProbeCard(probe = probe)
        }
    }
}

@Composable
private fun ErrorLogAndPatchTab(
    events: List<DiagnosticEvent>,
    aiPatchState: AiPatchUiState,
    onAnalyzeErrors: () -> Unit,
    onApplyPatch: (AiPatchProposal) -> Unit,
    onDismissPatch: () -> Unit,
    onClearLog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Patch Center Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.5.dp, ElectricCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = ElectricCyan)
                        Column {
                            Text(
                                text = "AI PATCH CENTER",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Active AI Agent Engine analyzes your Error Log & page state to synthesize an instant fix.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onAnalyzeErrors,
                        enabled = aiPatchState !is AiPatchUiState.Analyzing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF070B14)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_patch_analyze_button")
                    ) {
                        if (aiPatchState is AiPatchUiState.Analyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF070B14))
                            Spacer(Modifier.width(8.dp))
                            Text("Synthesizing AI Patch...")
                        } else {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ANALYZE LOG & BUILD AI PATCH", fontWeight = FontWeight.Bold)
                        }
                    }

                    when (aiPatchState) {
                        is AiPatchUiState.Error -> {
                            Text(
                                text = aiPatchState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAlert
                            )
                        }

                        is AiPatchUiState.Ready -> {
                            val p = aiPatchState.proposal
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "${p.patchTitle} (${p.confidencePercent}% confidence)",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberEmerald
                            )
                            Text(
                                text = "Root Cause: ${p.rootCause}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonAmber
                            )
                            Text(
                                text = "Fix: ${p.fixSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Includes ${p.patchedRules.size} patched rules • ${p.patchType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDismissPatch,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Dismiss")
                                }
                                Button(
                                    onClick = { onApplyPatch(p) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberEmerald,
                                        contentColor = Color(0xFF070B14)
                                    ),
                                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("ai_patch_apply_button")
                                ) {
                                    Text("APPLY AI PATCH", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }

        // Error & Event Log Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ERROR & HEALING LOG (${events.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonAmber
                )
                if (events.isNotEmpty()) {
                    TextButton(
                        onClick = onClearLog,
                        modifier = Modifier.testTag("diag_clear_log_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (events.isEmpty()) {
            item {
                Text(
                    text = "No errors recorded yet. Errors, stalls, and AI auto-heals appear here for instant AI patching.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(events, key = { it.id }) { event ->
                DiagnosticEventCard(event = event)
            }
        }
    }
}

@Composable
private fun PrivacySecurityMaxTab(
    privacy: PrivacySecurityConfig,
    safeWatchSites: List<SafeWatchSite>,
    activePageUrl: String,
    onUpdatePrivacy: ((PrivacySecurityConfig) -> PrivacySecurityConfig) -> Unit,
    onWipeBrowserFootprint: () -> Unit,
    onAddSafeWatchSite: (String, Boolean, String) -> Unit,
    onToggleSafeWatchSite: (SafeWatchSite) -> Unit,
    onDeleteSafeWatchSite: (SafeWatchSite) -> Unit
) {
    var domainInput by remember { mutableStateOf("") }
    var carefulWatchDefault by remember { mutableStateOf(true) }
    val currentHost = remember(activePageUrl) { PrivacySecurityShield.extractHost(activePageUrl) }
    val currentAlreadyAdded = remember(currentHost, safeWatchSites) {
        currentHost.isNotBlank() && PrivacySecurityShield.findMatchingSafeWatchSite(currentHost, safeWatchSites) != null
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.5.dp, CyberEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = CyberEmerald,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PRIVACY & SECURITY MAX",
                            style = MaterialTheme.typography.titleSmall,
                            color = CyberEmerald
                        )
                        Text(
                            text = "Trackers Blocked: ${privacy.blockedTrackersCount} • It's OK List: ${safeWatchSites.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!privacy.lastBlockedHost.isNullOrBlank()) {
                            Text(
                                text = "Last blocked: ${privacy.lastBlockedHost}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonAmber
                            )
                        }
                    }
                }
            }
        }

        // It's OK List (Careful Watch Websites) Manager
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.5.dp, NeonAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = NeonAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "IT'S OK LIST (CAREFUL WATCH)",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonAmber
                            )
                            Text(
                                text = "Allow websites to Go On even when flagged, while keeping Careful Watch active to block 3rd-party trackers & cookie leaks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (currentHost.isNotBlank() && !currentAlreadyAdded) {
                        OutlinedButton(
                            onClick = {
                                onAddSafeWatchSite(
                                    activePageUrl,
                                    true,
                                    "Added from active tab • Careful Watch active"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_add_current_site_button")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Current Site ($currentHost) to It's OK List", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text("Website URL or domain (e.g. arcade-site.org)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("safe_watch_domain_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enable Careful Watch Shield",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = carefulWatchDefault,
                            onCheckedChange = { carefulWatchDefault = it },
                            modifier = Modifier.testTag("safe_watch_careful_default_switch")
                        )
                    }

                    Button(
                        onClick = {
                            onAddSafeWatchSite(domainInput, carefulWatchDefault, "")
                            domainInput = ""
                        },
                        enabled = domainInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber,
                            contentColor = Color(0xFF1F1400)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("safe_watch_add_button")
                    ) {
                        Text("ADD WEBSITE TO IT'S OK LIST", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (safeWatchSites.isNotEmpty()) {
            items(safeWatchSites, key = { it.id }) { site ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (site.carefulWatchEnabled) NeonAmber.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (site.carefulWatchEnabled) NeonAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = site.host,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (site.carefulWatchEnabled) {
                                    "Careful Watch ON • ${site.blockedThirdPartyCount} 3rd-party blocked"
                                } else {
                                    "Careful Watch PAUSED • ${site.reasonNote}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (site.carefulWatchEnabled) NeonAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = site.carefulWatchEnabled,
                            onCheckedChange = { onToggleSafeWatchSite(site) },
                            modifier = Modifier.testTag("safe_watch_toggle_${site.host}")
                        )
                        IconButton(
                            onClick = { onDeleteSafeWatchSite(site) },
                            modifier = Modifier.testTag("safe_watch_delete_${site.host}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove ${site.host} from It's OK List",
                                tint = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }

        item {
            PrivacyToggleCard(
                title = "Tracker & Telemetry Firewall",
                subtitle = "Intercepts and blocks ad/analytics domains inside the web helper.",
                checked = privacy.trackerBlockerEnabled,
                tag = "privacy_tracker_switch",
                onCheckedChange = { enabled ->
                    onUpdatePrivacy { it.copy(trackerBlockerEnabled = enabled) }
                }
            )
        }

        item {
            PrivacyToggleCard(
                title = "HTTPS-Only Strict Upgrade",
                subtitle = "Auto-upgrades insecure HTTP URLs unless approved on the It's OK List.",
                checked = privacy.httpsOnlyUpgrade,
                tag = "privacy_https_switch",
                onCheckedChange = { enabled ->
                    onUpdatePrivacy { it.copy(httpsOnlyUpgrade = enabled) }
                }
            )
        }

        item {
            PrivacyToggleCard(
                title = "Zero-Footprint Sandbox",
                subtitle = "Blocks 3rd-party cookies and disables browser form-data retention.",
                checked = privacy.zeroFootprintSandbox,
                tag = "privacy_sandbox_switch",
                onCheckedChange = { enabled ->
                    onUpdatePrivacy { it.copy(zeroFootprintSandbox = enabled) }
                }
            )
        }

        item {
            PrivacyToggleCard(
                title = "AI Prompt Data Redaction",
                subtitle = "Strips URL query tokens, session IDs, and emails before AI router vision prompts.",
                checked = privacy.redactAiPayloads,
                tag = "privacy_redact_switch",
                onCheckedChange = { enabled ->
                    onUpdatePrivacy { it.copy(redactAiPayloads = enabled) }
                }
            )
        }

        item {
            Button(
                onClick = onWipeBrowserFootprint,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAlert,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("privacy_wipe_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("1-TAP PANIC WIPE COOKIES & CACHE", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (checked) CyberEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (checked) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0A1020),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProbeCard(probe: ProbeResult) {
    val accent = statusColor(probe.status)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (probe.status) {
                    HealthStatus.HEALTHY -> Icons.Default.CheckCircle
                    HealthStatus.DEGRADED, HealthStatus.CHECKING -> Icons.Default.Warning
                    HealthStatus.ERROR -> Icons.Default.Error
                },
                contentDescription = probe.status.name,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = probe.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (probe.latencyMs != null) {
                        Text(
                            text = "${probe.latencyMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                Text(
                    text = probe.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DiagnosticEventCard(event: DiagnosticEvent) {
    val badgeColor = when (event.severity) {
        DiagnosticSeverity.HEALED -> CyberEmerald
        DiagnosticSeverity.INFO -> ElectricCyan
        DiagnosticSeverity.WARN -> NeonAmber
        DiagnosticSeverity.ERROR -> CrimsonAlert
    }
    Surface(
        color = Color(0xFF0A1020),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${event.severity.name} • ${event.subsystem.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = event.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = event.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!event.remediationAction.isNullOrBlank()) {
                Text(
                    text = "Fix: ${event.remediationAction}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberEmerald
                )
            }
        }
    }
}

private fun statusColor(status: HealthStatus): Color = when (status) {
    HealthStatus.HEALTHY -> CyberEmerald
    HealthStatus.DEGRADED -> NeonAmber
    HealthStatus.ERROR -> CrimsonAlert
    HealthStatus.CHECKING -> ElectricCyan
}
