package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.model.AiLearningMemory
import com.example.model.LearningMemoryType
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.DataUiState

@Composable
fun AiLearningMemoryTab(
    memoriesState: DataUiState<List<AiLearningMemory>>,
    activeGameTitle: String,
    activeGameUrl: String,
    onAddManualMemory: (LearningMemoryType, String, Boolean) -> Unit,
    onTogglePinned: (AiLearningMemory) -> Unit,
    onReinforce: (AiLearningMemory) -> Unit,
    onDelete: (AiLearningMemory) -> Unit
) {
    var selectedType by remember { mutableStateOf(LearningMemoryType.WIN_TACTIC) }
    var insightInput by remember { mutableStateOf("") }
    var applyGlobally by remember { mutableStateOf(false) }
    var filterCurrentGameOnly by remember { mutableStateOf(false) }

    val allMemories = (memoriesState as? DataUiState.Success)?.data.orEmpty()
    val filteredMemories = remember(allMemories, filterCurrentGameOnly, activeGameUrl, activeGameTitle) {
        if (!filterCurrentGameOnly) {
            allMemories
        } else {
            val suffix = activeGameUrl.substringAfterLast('/')
            allMemories.filter { m ->
                m.gameKey == "global" ||
                    m.gameTitle.equals(activeGameTitle, ignoreCase = true) ||
                    (suffix.isNotBlank() && m.gameKey.contains(suffix, ignoreCase = true))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Memory Bank Summary Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.5.dp, ElectricViolet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Memory,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI LEARNING MEMORY BANK",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricViolet
                        )
                        Text(
                            text = "${allMemories.size} Persistent Insights • ${allMemories.count { it.pinned }} Pinned • Recalled automatically by Ollama Local Auto-Pilot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Manual Memory Teaching Form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TEACH LONG-TERM AI MEMORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LearningMemoryType.entries) { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.displayLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.25f),
                                    selectedLabelColor = ElectricCyan
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = insightInput,
                        onValueChange = { insightInput = it.take(360) },
                        label = { Text("What should the Duo-Player remember?") },
                        placeholder = { Text("e.g. Stay center-right when brick wave drops fast") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_memory_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Apply globally across all games",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = applyGlobally,
                            onCheckedChange = { applyGlobally = it },
                            modifier = Modifier.testTag("ai_memory_global_switch")
                        )
                    }

                    Button(
                        onClick = {
                            onAddManualMemory(selectedType, insightInput, applyGlobally)
                            insightInput = ""
                        },
                        enabled = insightInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_ai_memory_button")
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("STORE IN AI MEMORY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Scope Filter Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !filterCurrentGameOnly,
                    onClick = { filterCurrentGameOnly = false },
                    label = { Text("All Memories (${allMemories.size})") }
                )
                FilterChip(
                    selected = filterCurrentGameOnly,
                    onClick = { filterCurrentGameOnly = true },
                    label = { Text("Current Game") }
                )
            }
        }

        when (memoriesState) {
            is DataUiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = ElectricViolet)
                    }
                }
            }

            is DataUiState.Error -> {
                item {
                    Text(
                        text = memoriesState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }

            is DataUiState.Success -> {
                if (filteredMemories.isEmpty()) {
                    item {
                        Text(
                            text = "No AI Learning Memories stored yet. Play on Auto-Pilot, run Auto-Learn & Upgrade, apply an AI Patch, or add a lasting insight above!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filteredMemories, key = { it.id }) { mem ->
                        LearningMemoryCard(
                            memory = mem,
                            onTogglePin = { onTogglePinned(mem) },
                            onReinforce = { onReinforce(mem) },
                            onDelete = { onDelete(mem) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningMemoryCard(
    memory: AiLearningMemory,
    onTogglePin: () -> Unit,
    onReinforce: () -> Unit,
    onDelete: () -> Unit
) {
    val typeAccent = when (memory.parsedMemoryType) {
        LearningMemoryType.WIN_TACTIC -> CyberEmerald
        LearningMemoryType.HAZARD_AVOID -> CrimsonAlert
        LearningMemoryType.CONTROL_MAPPING -> ElectricCyan
        LearningMemoryType.PATCH_FIX -> NeonAmber
        LearningMemoryType.PLAYER_PREFERENCE -> ElectricViolet
    }

    Surface(
        color = Color(0xFF0A1020),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (memory.pinned) 1.5.dp else 1.dp,
            color = if (memory.pinned) ElectricCyan else typeAccent.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = typeAccent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${memory.parsedMemoryType.displayLabel} • ${memory.confidence}% • x${memory.reinforcedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = typeAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = memory.gameTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = memory.insight,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onTogglePin, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (memory.pinned) "Unpin memory" else "Pin memory",
                        tint = if (memory.pinned) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onReinforce, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = "Reinforce memory",
                        tint = CyberEmerald
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete memory",
                        tint = CrimsonAlert
                    )
                }
            }
        }
    }
}
