package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.WebBrowserCatalog
import com.example.diagnostics.HealthStatus
import com.example.model.AiRouterConfig
import com.example.model.AutoPilotSpeed
import com.example.model.BuiltInGameTitle
import com.example.model.GameBookmark
import com.example.model.OverlayerMode
import com.example.model.PerformanceTelemetry
import com.example.model.Playbook
import com.example.model.PrivacySecurityConfig
import com.example.model.SafeWatchSite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber

@Composable
fun BrowserOmniboxBar(
    addressText: String,
    tabCount: Int,
    pageProgress: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isHomePage: Boolean,
    healthStatus: HealthStatus,
    activeSafeWatchSite: SafeWatchSite?,
    onAddressChange: (String) -> Unit,
    onSubmitUrl: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onGoHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onBookmarkPage: () -> Unit,
    onOpenSafeWatchForPage: () -> Unit,
    onOpenNeoCore: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onGoHome,
                    modifier = Modifier.size(40.dp).testTag("browser_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Arcade Hub",
                        tint = if (isHomePage) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onGoBack,
                    enabled = canGoBack && !isHomePage,
                    modifier = Modifier.size(36.dp).testTag("browser_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (canGoBack && !isHomePage) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onGoForward,
                    enabled = canGoForward && !isHomePage,
                    modifier = Modifier.size(36.dp).testTag("browser_forward_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (canGoForward && !isHomePage) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Address Omnibox
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconTint = when {
                            activeSafeWatchSite?.carefulWatchEnabled == true -> NeonAmber
                            activeSafeWatchSite != null -> MaterialTheme.colorScheme.onSurfaceVariant
                            addressText.startsWith("https://") -> CyberEmerald
                            else -> ElectricCyan
                        }
                        val statusIcon = when {
                            activeSafeWatchSite != null -> Icons.Default.Visibility
                            addressText.startsWith("https://") -> Icons.Default.Lock
                            else -> Icons.Default.Public
                        }
                        if (!isHomePage) {
                            IconButton(
                                onClick = onOpenSafeWatchForPage,
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("omnibox_safe_watch_button")
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = if (activeSafeWatchSite != null) {
                                        "Careful Watch active — manage It's OK List"
                                    } else {
                                        "Add website to It's OK List"
                                    },
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        BasicTextField(
                            value = addressText,
                            onValueChange = onAddressChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(ElectricCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    onSubmitUrl(addressText)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("browser_address_input")
                        )
                        if (!isHomePage) {
                            IconButton(
                                onClick = onReload,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reload page",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (!isHomePage) {
                    IconButton(
                        onClick = onBookmarkPage,
                        modifier = Modifier.size(38.dp).testTag("browser_bookmark_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Bookmark game URL",
                            tint = NeonAmber,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Browser Tabs Pill
                Surface(
                    onClick = onOpenTabs,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, ElectricCyan),
                    modifier = Modifier
                        .size(width = 30.dp, height = 30.dp)
                        .testTag("browser_tabs_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tabCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Neo Core EcoSystem & Share Hub
                IconButton(
                    onClick = onOpenNeoCore,
                    modifier = Modifier.size(34.dp).testTag("browser_neocore_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = "Neo Core EcoSystem and Share",
                        tint = ElectricViolet,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Diagnostics, AI Patch & Privacy Max Shield
                IconButton(
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.size(34.dp).testTag("browser_diagnostics_button")
                ) {
                    val shieldTint = when (healthStatus) {
                        HealthStatus.HEALTHY -> CyberEmerald
                        HealthStatus.DEGRADED, HealthStatus.CHECKING -> NeonAmber
                        HealthStatus.ERROR -> CrimsonAlert
                    }
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = "Command Center, AI Patch, and Privacy Max",
                        tint = shieldTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp).testTag("browser_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings and AI Agent Engine",
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (pageProgress in 1..99 && !isHomePage) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    color = ElectricCyan,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
            }
        }
    }
}

@Composable
fun CoPlayerControlDock(
    overlayerMode: OverlayerMode,
    autoPilotSpeed: AutoPilotSpeed,
    performance: PerformanceTelemetry,
    memoryCount: Int,
    isAutoLearning: Boolean,
    activePlaybook: Playbook?,
    isScanning: Boolean,
    onSelectMode: (OverlayerMode) -> Unit,
    onChangeSpeed: (AutoPilotSpeed) -> Unit,
    onScanUnderCode: () -> Unit,
    onOpenPlaybooks: () -> Unit,
    onTriggerAutoUpgrade: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active Playbook + Speed strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenPlaybooks() }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activePlaybook?.let { "Playbook: ${it.title}" } ?: "No Playbook (Tap to pick)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activePlaybook != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (overlayerMode == OverlayerMode.AUTO_PILOT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AutoPilotSpeed.entries.forEach { spd ->
                            val selected = spd == autoPilotSpeed
                            val isOverdrive = spd == AutoPilotSpeed.OVERDRIVE
                            val accent = if (isOverdrive) NeonAmber else ElectricCyan
                            Surface(
                                onClick = { onChangeSpeed(spd) },
                                color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) accent else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Text(
                                    text = if (isOverdrive) "MAX" else spd.label.take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isOverdrive && selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        onClick = onTriggerAutoUpgrade,
                        enabled = !isAutoLearning,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ElectricViolet),
                        modifier = Modifier.testTag("dock_autoupgrade_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Auto-Learn and Upgrade",
                                tint = ElectricViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isAutoLearning) "Learning..." else "Mem:$memoryCount • v${performance.autoLearnUpgradesCount + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricViolet
                            )
                        }
                    }
                }
            }

            // Primary Action Dock: Watch / Teach / Scan Code / Auto-Pilot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockModeButton(
                    label = "WATCH",
                    icon = Icons.Default.Visibility,
                    selected = overlayerMode == OverlayerMode.WATCH,
                    accent = ElectricCyan,
                    onClick = { onSelectMode(OverlayerMode.WATCH) },
                    modifier = Modifier.weight(1f).testTag("mode_watch_button")
                )

                DockModeButton(
                    label = "TEACH",
                    icon = Icons.Default.School,
                    selected = overlayerMode == OverlayerMode.TEACH,
                    accent = NeonAmber,
                    onClick = { onSelectMode(OverlayerMode.TEACH) },
                    modifier = Modifier.weight(1f).testTag("mode_teach_button")
                )

                Surface(
                    onClick = onScanUnderCode,
                    enabled = !isScanning,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .testTag("scan_undercode_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Scan Under-Code",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isScanning) "SCAN..." else "SCAN CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                val pilotOn = overlayerMode == OverlayerMode.AUTO_PILOT
                Button(
                    onClick = {
                        onSelectMode(if (pilotOn) OverlayerMode.WATCH else OverlayerMode.AUTO_PILOT)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pilotOn) CrimsonAlert else CyberEmerald,
                        contentColor = Color(0xFF070B14)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("autopilot_toggle_button")
                ) {
                    Icon(
                        imageVector = if (pilotOn) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (pilotOn) "STOP AI" else "AUTO-PILOT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DockModeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ArcadeHubContent(
    bookmarks: List<GameBookmark>,
    playbooks: List<Playbook>,
    privacy: PrivacySecurityConfig,
    performance: PerformanceTelemetry,
    aiRouterConfig: AiRouterConfig,
    memoryCount: Int,
    onOpenGame: (BuiltInGameTitle) -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onDeleteBookmark: (GameBookmark) -> Unit,
    onSelectPlaybookAndLaunch: (Playbook) -> Unit,
    onOpenNeoCore: () -> Unit,
    onOpenPrivacyMax: () -> Unit,
    onOpenAiMemory: () -> Unit,
    onOpenAiAgentSettings: () -> Unit,
    onOpenIphonePort: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_coplayer),
                    contentDescription = "The Neo Arcade Duo-Player overlayer",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE6070B14), Color(0x66070B14))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "BROWSER HELPER • USER AID",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                    }
                    Text(
                        text = "Scan Web Pages or Teach Rules.\nLet Your AI Helper Assist Live.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "AI Learning Memory ($memoryCount) • Privacy Max • Neo Core Share.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Neo Core EcoSystem + AI Memory + Privacy Max Quick Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    onClick = onOpenNeoCore,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ElectricViolet),
                    modifier = Modifier.weight(1f).testTag("hub_neocore_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                        Text("Neo Core", style = MaterialTheme.typography.labelLarge, color = ElectricViolet, maxLines = 1)
                        Text("Share Hub", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Card(
                    onClick = onOpenAiMemory,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.weight(1f).testTag("hub_memory_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Text("AI Memory", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, maxLines = 1)
                        Text("$memoryCount Insights", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }

                Card(
                    onClick = onOpenPrivacyMax,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CyberEmerald),
                    modifier = Modifier.weight(1f).testTag("hub_privacy_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (performance.overdriveEnabled) "Overdrive" else "Shield Max",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberEmerald,
                            maxLines = 1
                        )
                        Text(
                            text = "${privacy.blockedTrackersCount} Blocked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Open AI Agent Router Quick Entry (Settings -> AI Agent Engine)
        item {
            Card(
                onClick = onOpenAiAgentSettings,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_ai_engine_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI AGENT ENGINE: ${aiRouterConfig.provider.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${aiRouterConfig.primaryModel} • Settings → AI Agent Engine",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configure AI Agent Engine",
                        tint = NeonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Apple iPhone (iOS) Port Converter Quick Entry
        item {
            Card(
                onClick = onOpenIphonePort,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_iphone_port_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneIphone,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APPLE iPHONE PORT (iOS 17+)",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricViolet,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Convert to Safari iPhone Web App (.html) or SwiftUI Xcode Bundle (.zip)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Convert app for Apple iPhone",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = "HELPER TESTBED PAGES (LOCAL SANDBOXES)",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan
            )
        }

        items(WebBrowserCatalog.builtInGames, key = { it.id }) { game ->
            Card(
                onClick = { onOpenGame(game) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arcade_game_${game.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = ElectricCyan
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = game.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = game.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Launch ${game.title}",
                        tint = CyberEmerald
                    )
                }
            }
        }

        item {
            Text(
                text = "QUICK WEB DESTINATIONS",
                style = MaterialTheme.typography.labelLarge,
                color = NeonAmber
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WebBrowserCatalog.quickWebSites) { (label, url) ->
                    AssistChip(
                        onClick = { onOpenUrl(url, label) },
                        label = { Text(label) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        }

        if (playbooks.isNotEmpty()) {
            item {
                Text(
                    text = "SAVED HELPER PLAYBOOKS (${playbooks.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyberEmerald
                )
            }
            items(playbooks.take(4), key = { it.id }) { pb ->
                Card(
                    onClick = { onSelectPlaybookAndLaunch(pb) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pb.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pb.sourceMode.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                        Text(
                            text = pb.strategySummary.ifBlank { pb.winCondition },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SAVED BOOKMARKS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            items(bookmarks, key = { it.id }) { bm ->
                Card(
                    onClick = { onOpenUrl(bm.url, bm.title) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bm.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = bm.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteBookmark(bm) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete bookmark",
                                tint = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }
    }
}
