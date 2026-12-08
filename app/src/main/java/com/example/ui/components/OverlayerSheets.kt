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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.BrowserTab
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.RuleActionType
import com.example.model.UnderCodeScanResult
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.ScanUiState

@Composable
fun TeachModeDrawerPanel(
    pinnedX: Float?,
    pinnedY: Float?,
    activePlaybook: Playbook?,
    rules: List<PlaybookRule>,
    isCompiling: Boolean,
    feedback: String?,
    onSaveManualRule: (label: String, condition: String, actionType: RuleActionType, keyCode: String?, priority: Int) -> Unit,
    onCompileAiTeach: (instruction: String) -> Unit,
    onToggleRule: (PlaybookRule) -> Unit,
    onDeleteRule: (PlaybookRule) -> Unit
) {
    var naturalTeachText by remember { mutableStateOf("") }
    var ruleLabel by remember { mutableStateOf("") }
    var triggerCondition by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf(RuleActionType.TAP) }
    var keyCodeInput by remember { mutableStateOf("Space") }
    var showManualBuilder by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, NeonAmber),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "TEACH CO-PLAYER",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeonAmber
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (pinnedX != null && pinnedY != null) {
                            "PIN (${"%.2f".format(pinnedX)}, ${"%.2f".format(pinnedY)})"
                        } else {
                            "Tap screen to pin target"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pinnedX != null) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (feedback != null) {
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberEmerald
                )
            }

            // Natural-language AI teaching bar
            OutlinedTextField(
                value = naturalTeachText,
                onValueChange = { naturalTeachText = it },
                label = { Text("Tell Co-Player how to play & win") },
                placeholder = { Text("e.g. Tap left side when ball moves left, tap right otherwise") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teach_ai_instruction_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onCompileAiTeach(naturalTeachText)
                        naturalTeachText = ""
                    },
                    enabled = naturalTeachText.isNotBlank() && !isCompiling,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonAmber,
                        contentColor = Color(0xFF1F1400)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("teach_ai_compile_button")
                ) {
                    if (isCompiling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF1F1400)
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI COMPILE RULE", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedButton(
                    onClick = { showManualBuilder = !showManualBuilder },
                    modifier = Modifier.testTag("toggle_manual_rule_button")
                ) {
                    Text(if (showManualBuilder) "Hide Form" else "Exact Rule")
                }
            }

            if (showManualBuilder) {
                OutlinedTextField(
                    value = ruleLabel,
                    onValueChange = { ruleLabel = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = triggerCondition,
                    onValueChange = { triggerCondition = it },
                    label = { Text("Trigger Condition") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RuleActionType.entries) { action ->
                        FilterChip(
                            selected = selectedAction == action,
                            onClick = { selectedAction = action },
                            label = { Text(action.name, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
                if (selectedAction == RuleActionType.KEY_PRESS) {
                    OutlinedTextField(
                        value = keyCodeInput,
                        onValueChange = { keyCodeInput = it },
                        label = { Text("Key Name (e.g. ArrowLeft, Space)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        onSaveManualRule(
                            ruleLabel,
                            triggerCondition,
                            selectedAction,
                            if (selectedAction == RuleActionType.KEY_PRESS) keyCodeInput else null,
                            75
                        )
                        ruleLabel = ""
                        triggerCondition = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_manual_rule_button")
                ) {
                    Text("SAVE RULE TO PLAYBOOK")
                }
            }

            if (rules.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = "TAUGHT / SCANNED RULES (${activePlaybook?.title ?: "Active"}: ${rules.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                rules.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${rule.triggerCondition} -> ${rule.actionType} (${"%.2f".format(rule.targetX)}, ${"%.2f".format(rule.targetY)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onToggleRule(rule) }
                        )
                        IconButton(onClick = { onDeleteRule(rule) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete rule",
                                tint = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnderCodeScanSheet(
    scanState: ScanUiState,
    onDismiss: () -> Unit,
    onSavePlaybook: (UnderCodeScanResult, Boolean) -> Unit
) {
    if (scanState is ScanUiState.Idle) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = ElectricCyan
                )
                Text(
                    text = "UNDER-CODE & VISION SCANNER",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
            }

            when (scanState) {
                is ScanUiState.Scanning -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                        Text(
                            text = "Reading DOM, inline scripts, canvas & visual frame with AI Agent Engine...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is ScanUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = scanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Close")
                    }
                }

                is ScanUiState.Ready -> {
                    val res = scanState.result
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = res.gameTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${res.canvasCount} Canvas • ${res.domCluesCount} Controls",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberEmerald
                                )
                            }
                            Text(
                                text = "Win Condition: ${res.winCondition}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Controls: ${res.controlsSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonAmber
                            )
                            Text(
                                text = res.strategySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (res.rawCodeSnippet.isNotBlank()) {
                        Text(
                            text = "EXTRACTED UNDER-CODE SAMPLE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = Color(0xFF050811),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = res.rawCodeSnippet.take(450),
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberEmerald,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        text = "AUTO-LEARNED RULES (${res.suggestedRules.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    res.suggestedRules.forEach { r ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${r.label} [${r.actionType}]",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = r.triggerCondition,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSavePlaybook(res, false) },
                            modifier = Modifier.weight(1f).testTag("save_scanned_playbook_button")
                        ) {
                            Text("Save Only")
                        }
                        Button(
                            onClick = { onSavePlaybook(res, true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberEmerald,
                                contentColor = Color(0xFF070B14)
                            ),
                            modifier = Modifier.weight(1.3f).testTag("save_and_watch_autopilot_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save & Auto-Pilot", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ScanUiState.Idle -> Unit
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybooksSheet(
    playbooks: List<Playbook>,
    selectedPlaybookId: String?,
    onDismiss: () -> Unit,
    onSelectPlaybook: (Playbook) -> Unit,
    onDeletePlaybook: (Playbook) -> Unit,
    onSharePlaybook: (Playbook) -> Unit,
    onPublishPlaybookToNeoCore: (Playbook) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "MY CO-PLAYER PLAYBOOKS",
                style = MaterialTheme.typography.titleLarge,
                color = ElectricCyan
            )
            if (playbooks.isEmpty()) {
                Text(
                    text = "No playbooks yet. Open any game and tap SCAN CODE or TEACH to train your Co-Player.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(playbooks, key = { it.id }) { pb ->
                        val isSelected = pb.id == selectedPlaybookId
                        Card(
                            onClick = {
                                onSelectPlaybook(pb)
                                onDismiss()
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = BorderStroke(1.dp, if (isSelected) ElectricCyan else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pb.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${pb.genre} • ${pb.sourceMode.replace("_", " ")} • ${pb.autoPilotRuns} runs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonAmber
                                    )
                                    Text(
                                        text = pb.strategySummary.ifBlank { pb.winCondition },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onSharePlaybook(pb) }) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share playbook with Friends & Family",
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(onClick = { onPublishPlaybookToNeoCore(pb) }) {
                                    Icon(
                                        imageVector = Icons.Default.Hub,
                                        contentDescription = "Publish to Neo Core EcoSystem",
                                        tint = CyberEmerald
                                    )
                                }
                                IconButton(onClick = { onDeletePlaybook(pb) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete playbook",
                                        tint = CrimsonAlert
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserTabsSheet(
    tabs: List<BrowserTab>,
    activeTabIndex: Int,
    onDismiss: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onCloseTab: (Int) -> Unit,
    onNewTab: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BROWSER TABS (${tabs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
                Button(
                    onClick = {
                        onNewTab()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("new_tab_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Tab")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tabs, key = { _, t -> t.id }) { idx, tab ->
                    val active = idx == activeTabIndex
                    Card(
                        onClick = {
                            onSelectTab(idx)
                            onDismiss()
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = BorderStroke(1.dp, if (active) ElectricCyan else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tab.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (tabs.size > 1) {
                                IconButton(onClick = { onCloseTab(idx) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close tab",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileDialog(
    pilotHandle: String,
    onDismiss: () -> Unit,
    onSaveHandle: (String) -> Unit
) {
    var handleInput by remember(pilotHandle) { mutableStateOf(pilotHandle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Sovereign Pilot Profile",
                style = MaterialTheme.typography.titleLarge,
                color = ElectricCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Browser Helper • User Aid (100% Sovereign On-Device — Zero Google, Microsoft, or Cloud accounts).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberEmerald
                )
                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { handleInput = it.take(36) },
                    label = { Text("Local Pilot Handle") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sovereign_handle_input")
                )
                Text(
                    text = "All Playbooks, Bookmarks, and AI Learning Memory stay encrypted in your device's local Room SQLite vault.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveHandle(handleInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberEmerald,
                    contentColor = Color(0xFF070B14)
                ),
                modifier = Modifier.testTag("save_sovereign_profile_button")
            ) {
                Text("Save Handle", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
