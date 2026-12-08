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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.model.PendingSiteCaution
import com.example.model.SafeWatchSite
import com.example.security.PrivacySecurityShield
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber

@Composable
fun SiteCautionDialog(
    caution: PendingSiteCaution,
    onStaySafe: () -> Unit,
    onApproveAndProceed: (carefulWatch: Boolean, note: String) -> Unit
) {
    var carefulWatchEnabled by remember(caution.url) { mutableStateOf(true) }
    var noteInput by remember(caution.url) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onStaySafe,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.GppMaybe,
                contentDescription = "Website Caution",
                tint = NeonAmber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Caution: ${caution.host}",
                style = MaterialTheme.typography.titleLarge,
                color = NeonAmber
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = caution.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (carefulWatchEnabled) NeonAmber else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Careful Watch Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (carefulWatchEnabled) NeonAmber else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Go on safely: keeps blocking 3rd-party trackers, cookie leaks & AI tokens.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = carefulWatchEnabled,
                            onCheckedChange = { carefulWatchEnabled = it },
                            modifier = Modifier.testTag("caution_careful_watch_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(120) },
                    label = { Text("Optional Note (e.g. Trusted Retro Game)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("caution_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApproveAndProceed(carefulWatchEnabled, noteInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonAmber,
                    contentColor = Color(0xFF1F1400)
                ),
                modifier = Modifier.testTag("caution_approve_proceed_button")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add to It's OK List & Go On", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onStaySafe,
                modifier = Modifier.testTag("caution_stay_safe_button")
            ) {
                Text("Stay Safe")
            }
        }
    )
}

@Composable
fun SafeWatchQuickSheetDialog(
    currentUrl: String,
    existingEntry: SafeWatchSite?,
    onDismiss: () -> Unit,
    onAddOrUpdate: (carefulWatch: Boolean, note: String) -> Unit,
    onRemove: (SafeWatchSite) -> Unit,
    onOpenPrivacyManager: () -> Unit
) {
    val host = remember(currentUrl, existingEntry) {
        existingEntry?.host ?: PrivacySecurityShield.extractHost(currentUrl).ifBlank { currentUrl }
    }
    var carefulWatch by remember(existingEntry) {
        mutableStateOf(existingEntry?.carefulWatchEnabled ?: true)
    }
    var note by remember(existingEntry) {
        mutableStateOf(existingEntry?.reasonNote ?: "It's OK List • Careful Watch active")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = if (existingEntry != null) Icons.Default.Visibility else Icons.Default.AddModerator,
                contentDescription = "It's OK List",
                tint = if (existingEntry != null) NeonAmber else ElectricCyan,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = if (existingEntry != null) "Careful Watch: $host" else "Add to It's OK List",
                style = MaterialTheme.typography.titleLarge,
                color = if (existingEntry != null) NeonAmber else ElectricCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (existingEntry != null) {
                        "This website is on your It's OK List (${existingEntry.blockedThirdPartyCount} 3rd-party trackers blocked)."
                    } else {
                        "Allow $host to load freely when needed while keeping Careful Watch active so we stay safe."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (carefulWatch) NeonAmber else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Careful Watch Active",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (carefulWatch) NeonAmber else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Continue blocking 3rd-party trackers & redacting sensitive URL tokens.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = carefulWatch,
                            onCheckedChange = { carefulWatch = it },
                            modifier = Modifier.testTag("quick_watch_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text("Watch Note") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_watch_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenPrivacyManager()
                        }
                    ) {
                        Text("Manage All Sites", color = ElectricCyan)
                    }

                    if (existingEntry != null) {
                        TextButton(
                            onClick = {
                                onRemove(existingEntry)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("quick_watch_remove_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", color = CrimsonAlert)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAddOrUpdate(carefulWatch, note)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (existingEntry != null) NeonAmber else CyberEmerald,
                    contentColor = Color(0xFF070B14)
                ),
                modifier = Modifier.testTag("quick_watch_save_button")
            ) {
                Text(
                    text = if (existingEntry != null) "Update Watch" else "Add & Go On",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CarefulWatchViewportStrip(
    activeUrl: String,
    activeWatch: SafeWatchSite?,
    onOpenQuickWatchDialog: () -> Unit
) {
    if (activeUrl.startsWith("file:///") || activeUrl.startsWith("gamepilot://")) return
    val host = activeWatch?.host ?: PrivacySecurityShield.extractHost(activeUrl)
    if (host.isBlank()) return

    val isCareful = activeWatch?.carefulWatchEnabled == true
    val bg = when {
        activeWatch != null && isCareful -> NeonAmber.copy(alpha = 0.14f)
        activeWatch != null -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    val border = when {
        activeWatch != null && isCareful -> NeonAmber.copy(alpha = 0.7f)
        activeWatch != null -> MaterialTheme.colorScheme.outline
        else -> CyberEmerald.copy(alpha = 0.35f)
    }

    Surface(
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("careful_watch_viewport_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when {
                        activeWatch != null && isCareful -> Icons.Default.Visibility
                        activeWatch != null -> Icons.Default.Warning
                        else -> Icons.Default.Security
                    },
                    contentDescription = null,
                    tint = when {
                        activeWatch != null && isCareful -> NeonAmber
                        activeWatch != null -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> CyberEmerald
                    },
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        activeWatch != null && isCareful ->
                            "IT'S OK LIST • CAREFUL WATCH ($host) • ${activeWatch.blockedThirdPartyCount} blocked"
                        activeWatch != null ->
                            "IT'S OK LIST • WATCH PAUSED ($host)"
                        else ->
                            "Privacy Shield Active on $host"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        activeWatch != null && isCareful -> NeonAmber
                        activeWatch != null -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onOpenQuickWatchDialog,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(26.dp)
                    .testTag("careful_watch_strip_button")
            ) {
                Text(
                    text = if (activeWatch != null) "Manage Watch" else "+ It's OK List",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeWatch != null) NeonAmber else ElectricCyan
                )
            }
        }
    }
}
