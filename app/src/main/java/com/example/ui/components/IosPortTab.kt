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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiRouterConfig
import com.example.share.IosExportTarget
import com.example.share.IosGeneratedBundle
import com.example.share.IosPortConverter
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.IosPortUiState

@Composable
fun AppleIphonePortTab(
    iosPortState: IosPortUiState,
    aiRouterConfig: AiRouterConfig,
    playbookCount: Int,
    bookmarkCount: Int,
    safeWatchCount: Int,
    memoryCount: Int,
    onConvertForIphone: (IosExportTarget, Boolean) -> Unit,
    onClearResult: () -> Unit
) {
    val context = LocalContext.current
    var selectedTarget by remember { mutableStateOf(IosExportTarget.IPHONE_SAFARI_APP) }
    var includeApiKeys by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.5.dp, ElectricCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneIphone,
                            contentDescription = "Apple iPhone Port",
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APPLE iPHONE CONVERTER (iOS 17+)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Convert this Sovereign Browser Helper, your AI Agent Router, and It's OK List into an iPhone-ready package.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PortCountBadge("Playbooks", "$playbookCount", ElectricCyan, Modifier.weight(1f))
                        PortCountBadge("It's OK", "$safeWatchCount", NeonAmber, Modifier.weight(1f))
                        PortCountBadge("Memories", "$memoryCount", ElectricViolet, Modifier.weight(1f))
                        PortCountBadge("Links", "$bookmarkCount", CyberEmerald, Modifier.weight(1f))
                    }

                    Text(
                        text = "Active AI Route: ${aiRouterConfig.provider.displayName} (${aiRouterConfig.primaryModel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Text(
                text = "CHOOSE iPHONE FORMAT",
                style = MaterialTheme.typography.labelSmall,
                color = NeonAmber
            )
        }

        IosExportTarget.entries.forEach { target ->
            item(key = target.name) {
                val isSelected = selectedTarget == target
                val accent = if (target == IosExportTarget.IPHONE_SAFARI_APP) CyberEmerald else ElectricViolet
                Card(
                    onClick = { selectedTarget = target },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ios_target_${target.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (target == IosExportTarget.IPHONE_SAFARI_APP) {
                                Icons.Default.InstallMobile
                            } else {
                                Icons.Default.Code
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = target.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = target.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include Local API Keys in Port",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Keep OFF to redact OpenRouter/Groq keys when sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeApiKeys,
                        onCheckedChange = { includeApiKeys = it },
                        modifier = Modifier.testTag("ios_include_keys_switch")
                    )
                }
            }
        }

        item {
            Button(
                onClick = { onConvertForIphone(selectedTarget, includeApiKeys) },
                enabled = iosPortState !is IosPortUiState.Converting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF070B14)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("convert_iphone_button")
            ) {
                if (iosPortState is IosPortUiState.Converting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF070B14)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Converting for Apple iPhone...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.PhoneIphone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("CONVERT FOR APPLE IPHONE", fontWeight = FontWeight.Bold)
                }
            }
        }

        when (iosPortState) {
            is IosPortUiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = iosPortState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            is IosPortUiState.Ready -> {
                item {
                    IosExportReadyCard(
                        bundle = iosPortState.bundle,
                        onShareBundle = { IosPortConverter.shareExportedBundle(context, iosPortState.bundle) },
                        onReset = onClearResult
                    )
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun IosExportReadyCard(
    bundle: IosGeneratedBundle,
    onShareBundle: () -> Unit,
    onReset: () -> Unit
) {
    val sizeKb = ((bundle.byteSize + 512L) / 1024L).coerceAtLeast(1L)
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1424)),
        border = BorderStroke(1.5.dp, CyberEmerald),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ios_export_ready_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberEmerald)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bundle.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = CyberEmerald
                    )
                    Text(
                        text = "${bundle.fileCount} file(s) • $sizeKb KB",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber
                    )
                }
            }

            Text(
                text = bundle.generatedSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                color = Color(0xFF050811),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = bundle.previewFiles.joinToString("\n") { "• $it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) {
                    Text("Clear")
                }
                Button(
                    onClick = onShareBundle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberEmerald,
                        contentColor = Color(0xFF070B14)
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("share_iphone_bundle_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SEND TO iPHONE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PortCountBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF070B14),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
