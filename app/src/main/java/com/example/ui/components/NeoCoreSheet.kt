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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EcosystemPlaybook
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.share.ShareAndEcosystemHelper
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.DataUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoCoreEcosystemSheet(
    currentUserId: String,
    defaultPilotHandle: String,
    ecosystemState: DataUiState<List<EcosystemPlaybook>>,
    activePlaybook: Playbook?,
    activeRules: List<PlaybookRule>,
    myPlaybooks: List<Playbook>,
    onDismiss: () -> Unit,
    onPublishPlaybook: (Playbook, List<PlaybookRule>, String) -> Unit,
    onImportEcosystemEntry: (EcosystemPlaybook, Boolean) -> Unit,
    onUpvoteEcosystemEntry: (EcosystemPlaybook) -> Unit,
    onDeleteEcosystemEntry: (EcosystemPlaybook) -> Unit,
    onImportFriendCode: (String) -> Unit,
    onOpenIphonePort: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pilotHandle by remember(defaultPilotHandle) { mutableStateOf(defaultPilotHandle) }
    var codeInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Hub, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                Column {
                    Text(
                        text = "NEO CORE ECOSYSTEM",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Share AI Playbooks with Friends & Family across Neo Core",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    text = { Text("Community Hub", maxLines = 1) },
                    modifier = Modifier.testTag("neocore_tab_hub")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Share Friends", maxLines = 1) },
                    modifier = Modifier.testTag("neocore_tab_share")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Import Code", maxLines = 1) },
                    modifier = Modifier.testTag("neocore_tab_import")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val publishCandidate = activePlaybook ?: myPlaybooks.firstOrNull()
                        if (publishCandidate != null) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    border = BorderStroke(1.dp, CyberEmerald),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "ARCHIVE TO SOVEREIGN SHARE HUB (LOCAL)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberEmerald
                                        )
                                        OutlinedTextField(
                                            value = pilotHandle,
                                            onValueChange = { pilotHandle = it.take(36) },
                                            label = { Text("Your Local Pilot Handle") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                onPublishPlaybook(publishCandidate, activeRules, pilotHandle)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CyberEmerald,
                                                contentColor = Color(0xFF070B14)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("neocore_publish_button")
                                        ) {
                                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("SAVE \"${publishCandidate.title.take(22)}\" TO P2P HUB", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        when (ecosystemState) {
                            is DataUiState.Loading -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(color = ElectricCyan)
                                    }
                                }
                            }

                            is DataUiState.Error -> {
                                item {
                                    Text(
                                        text = ecosystemState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonAlert
                                    )
                                }
                            }

                            is DataUiState.Success -> {
                                val entries = ecosystemState.data
                                item {
                                    Text(
                                        text = "NEO CORE SHARED PLAYBOOKS (${entries.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                }
                                if (entries.isEmpty()) {
                                    item {
                                        Text(
                                            text = "Archive any Playbook above to share direct offline P2P codes with Friends & Family — zero cloud servers!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(entries, key = { it.id }) { entry ->
                                        EcosystemPlaybookCard(
                                            entry = entry,
                                            isMine = entry.authorUid == currentUserId,
                                            onImport = { launch ->
                                                onImportEcosystemEntry(entry, launch)
                                                onDismiss()
                                            },
                                            onUpvote = { onUpvoteEcosystemEntry(entry) },
                                            onShare = { ShareAndEcosystemHelper.shareEcosystemEntryWithFriends(context, entry) },
                                            onDelete = { onDeleteEcosystemEntry(entry) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.5.dp, ElectricViolet),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "INVITE FRIENDS & FAMILY",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricViolet
                                    )
                                    Text(
                                        text = "Bring friends and family into the Neo Core EcoSystem so they can watch Auto-Pilot play and trade AI Playbooks.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { ShareAndEcosystemHelper.shareNeoCoreInvite(context, pilotHandle) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("neocore_invite_friends_button")
                                    ) {
                                        Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("SHARE NEO CORE APP INVITE", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenIphonePort()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("neocore_iphone_port_button")
                                    ) {
                                        Icon(Icons.Default.PhoneIphone, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("CONVERT FOR APPLE iPHONE (iOS)", color = ElectricCyan, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        val shareTarget = activePlaybook ?: myPlaybooks.firstOrNull()
                        if (shareTarget != null) {
                            item {
                                val rulesForTarget = if (activePlaybook?.id == shareTarget.id) activeRules else emptyList()
                                val shareCode = remember(shareTarget.id, rulesForTarget.size) {
                                    ShareAndEcosystemHelper.encodeShareCode(shareTarget, rulesForTarget)
                                }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "SHARE PLAYBOOK: ${shareTarget.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ElectricCyan
                                        )
                                        Text(
                                            text = shareTarget.strategySummary.ifBlank { shareTarget.winCondition },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (copiedNotice != null) {
                                            Text(copiedNotice!!, style = MaterialTheme.typography.labelSmall, color = CyberEmerald)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(shareCode))
                                                    copiedNotice = "Copied Share Code to clipboard!"
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("copy_share_code_button")
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Copy Code")
                                            }
                                            Button(
                                                onClick = {
                                                    ShareAndEcosystemHelper.sharePlaybookWithFriendsAndFamily(
                                                        context,
                                                        shareTarget,
                                                        rulesForTarget
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF070B14)),
                                                modifier = Modifier.weight(1.2f).height(48.dp).testTag("share_friends_button")
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Send to Family", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = NeonAmber)
                            Text(
                                text = "IMPORT FRIEND OR FAMILY SHARE CODE",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonAmber
                            )
                        }
                        Text(
                            text = "Paste a message or NEOCORE1:... code shared by a friend to import their trained AI Playbook and launch it immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            label = { Text("Paste Neo Core Share Code") },
                            placeholder = { Text("NEOCORE1:...") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("import_share_code_input")
                        )
                        Button(
                            onClick = {
                                onImportFriendCode(codeInput)
                                codeInput = ""
                                onDismiss()
                            },
                            enabled = codeInput.contains("NEOCORE1:"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = Color(0xFF070B14)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_share_code_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("IMPORT PLAYBOOK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EcosystemPlaybookCard(
    entry: EcosystemPlaybook,
    isMine: Boolean,
    onImport: (Boolean) -> Unit,
    onUpvote: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val tierColor = when (entry.aiTier) {
        "OVERDRIVE" -> NeonAmber
        "AUTO_LEARNED" -> ElectricViolet
        else -> ElectricCyan
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "by ${entry.authorTag} • ${entry.genre} • ${entry.importsCount} imports",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = tierColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, tierColor)
                ) {
                    Text(
                        text = entry.aiTier.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = entry.strategySummary.ifBlank { entry.winCondition },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onUpvote,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.ThumbUp, contentDescription = "Upvote playbook", modifier = Modifier.size(16.dp), tint = ElectricCyan)
                    Spacer(Modifier.width(4.dp))
                    Text("${entry.upvotes}", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share with Friends & Family", tint = NeonAmber)
                }

                if (isMine) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove from Neo Core", tint = CrimsonAlert)
                    }
                }

                Button(
                    onClick = { onImport(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = Color(0xFF070B14)),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import & Play", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
