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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AiAgentProvider
import com.example.model.AiRouterConfig
import com.example.model.PerformanceTelemetry
import com.example.model.PrivacySecurityConfig
import com.example.share.IosExportTarget
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber
import com.example.viewmodel.IosPortUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    aiRouterConfig: AiRouterConfig,
    availableModels: List<String>,
    isFetchingModels: Boolean,
    pilotHandle: String,
    performance: PerformanceTelemetry,
    privacy: PrivacySecurityConfig,
    autoHealEnabled: Boolean,
    iosPortState: IosPortUiState,
    playbookCount: Int,
    bookmarkCount: Int,
    safeWatchCount: Int,
    memoryCount: Int,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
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
    onRefreshModels: (AiRouterConfig) -> Unit,
    onSavePilotHandle: (String) -> Unit,
    onToggleOverdrive: (Boolean) -> Unit,
    onToggleAutoLearn: (Boolean) -> Unit,
    onToggleAutoHeal: (Boolean) -> Unit,
    onOpenDiagnosticsCenter: (Int) -> Unit,
    onConvertForIphone: (IosExportTarget, Boolean) -> Unit,
    onClearIosPort: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 670.dp)
        ) {
            // Header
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
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "SETTINGS",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Active Engine: ${aiRouterConfig.provider.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberEmerald
                        )
                    }
                }

                Surface(
                    color = CyberEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberEmerald)
                ) {
                    Text(
                        text = "USER AID",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyberEmerald,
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
                    text = { Text("AI Agent Engine", maxLines = 1) },
                    modifier = Modifier.testTag("settings_tab_ai_engine")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("System", maxLines = 1) },
                    modifier = Modifier.testTag("settings_tab_profile")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Apple iPhone", maxLines = 1) },
                    modifier = Modifier.testTag("settings_tab_iphone")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            AiAgentRouterConfigCard(
                                routerConfig = aiRouterConfig,
                                availableModels = availableModels,
                                isFetchingModels = isFetchingModels,
                                onLoadProviderDraft = onLoadProviderDraft,
                                onSaveConfig = onSaveRouterConfig,
                                onRefreshModels = onRefreshModels
                            )
                        }
                    }
                }

                1 -> {
                    SettingsProfileAndSystemTab(
                        pilotHandle = pilotHandle,
                        performance = performance,
                        privacy = privacy,
                        autoHealEnabled = autoHealEnabled,
                        onSavePilotHandle = onSavePilotHandle,
                        onToggleOverdrive = onToggleOverdrive,
                        onToggleAutoLearn = onToggleAutoLearn,
                        onToggleAutoHeal = onToggleAutoHeal,
                        onOpenDiagnosticsCenter = { tabIdx ->
                            onDismiss()
                            onOpenDiagnosticsCenter(tabIdx)
                        }
                    )
                }

                2 -> {
                    AppleIphonePortTab(
                        iosPortState = iosPortState,
                        aiRouterConfig = aiRouterConfig,
                        playbookCount = playbookCount,
                        bookmarkCount = bookmarkCount,
                        safeWatchCount = safeWatchCount,
                        memoryCount = memoryCount,
                        onConvertForIphone = onConvertForIphone,
                        onClearResult = onClearIosPort
                    )
                }
            }
        }
    }
}

@Composable
fun AiAgentRouterConfigCard(
    routerConfig: AiRouterConfig,
    availableModels: List<String>,
    isFetchingModels: Boolean,
    onLoadProviderDraft: (AiAgentProvider) -> AiRouterConfig,
    onSaveConfig: (
        provider: AiAgentProvider,
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String,
        apiKey: String,
        autoFallbackToLocalEngine: Boolean
    ) -> Unit,
    onRefreshModels: (AiRouterConfig) -> Unit
) {
    var selectedProvider by remember(routerConfig.provider) { mutableStateOf(routerConfig.provider) }
    var baseUrlInput by remember(routerConfig.provider, routerConfig.baseUrl) { mutableStateOf(routerConfig.baseUrl) }
    var primaryModelInput by remember(routerConfig.provider, routerConfig.primaryModel) { mutableStateOf(routerConfig.primaryModel) }
    var fastModelInput by remember(routerConfig.provider, routerConfig.fastModel) { mutableStateOf(routerConfig.fastModel) }
    var fallbackModelInput by remember(routerConfig.provider, routerConfig.fallbackTextModel) { mutableStateOf(routerConfig.fallbackTextModel) }
    var apiKeyInput by remember(routerConfig.provider, routerConfig.apiKey) { mutableStateOf(routerConfig.apiKey) }
    var autoFallbackEnabled by remember(routerConfig.autoFallbackToLocalEngine) { mutableStateOf(routerConfig.autoFallbackToLocalEngine) }
    var showApiKey by remember { mutableStateOf(false) }

    LaunchedEffect(routerConfig) {
        selectedProvider = routerConfig.provider
        baseUrlInput = routerConfig.baseUrl
        primaryModelInput = routerConfig.primaryModel
        fastModelInput = routerConfig.fastModel
        fallbackModelInput = routerConfig.fallbackTextModel
        apiKeyInput = routerConfig.apiKey
        autoFallbackEnabled = routerConfig.autoFallbackToLocalEngine
    }

    val draftSnapshot = AiRouterConfig(
        provider = selectedProvider,
        baseUrl = baseUrlInput,
        primaryModel = primaryModelInput,
        fastModel = fastModelInput,
        fallbackTextModel = fallbackModelInput,
        apiKey = apiKeyInput,
        autoFallbackToLocalEngine = autoFallbackEnabled
    )

    val modelSuggestions = remember(selectedProvider, availableModels, routerConfig.provider) {
        if (selectedProvider == routerConfig.provider && availableModels.isNotEmpty()) {
            (availableModels + selectedProvider.curatedModels).distinct()
        } else {
            selectedProvider.curatedModels
        }
    }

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
                Icon(Icons.Default.Dns, contentDescription = null, tint = ElectricCyan)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OPEN AI AGENT ROUTER",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Zero cloud content filters • Zero App Check dependencies • Configurable anytime",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberEmerald
                    )
                }
            }

            Text(
                text = "SELECT ENGINE ROUTE",
                style = MaterialTheme.typography.labelSmall,
                color = NeonAmber
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AiAgentProvider.entries) { provider ->
                    val isSelected = selectedProvider == provider
                    val accent = when (provider) {
                        AiAgentProvider.OPENROUTER -> ElectricViolet
                        AiAgentProvider.GROQ -> NeonAmber
                        AiAgentProvider.OLLAMA_LOCAL -> ElectricCyan
                        AiAgentProvider.CUSTOM_OPENAI -> CyberEmerald
                        AiAgentProvider.LOCAL_AUTONOMOUS -> CyberEmerald
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedProvider = provider
                            val loaded = onLoadProviderDraft(provider)
                            baseUrlInput = loaded.baseUrl
                            primaryModelInput = loaded.primaryModel
                            fastModelInput = loaded.fastModel
                            fallbackModelInput = loaded.fallbackTextModel
                            apiKeyInput = loaded.apiKey
                        },
                        label = {
                            Text(
                                text = provider.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("provider_chip_${provider.name}")
                    )
                }
            }

            Surface(
                color = Color(0xFF0A1020),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = selectedProvider.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Text(
                        text = selectedProvider.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (selectedProvider == AiAgentProvider.OLLAMA_LOCAL) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = baseUrlInput == AiRouterConfig.OLLAMA_EMULATOR_URL,
                        onClick = { baseUrlInput = AiRouterConfig.OLLAMA_EMULATOR_URL },
                        label = { Text("Host 10.0.2.2", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan
                        ),
                        modifier = Modifier.testTag("ollama_preset_emulator")
                    )
                    FilterChip(
                        selected = baseUrlInput == AiRouterConfig.OLLAMA_LOCALHOST_URL,
                        onClick = { baseUrlInput = AiRouterConfig.OLLAMA_LOCALHOST_URL },
                        label = { Text("Device 127.0.0.1", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberEmerald.copy(alpha = 0.2f),
                            selectedLabelColor = CyberEmerald
                        ),
                        modifier = Modifier.testTag("ollama_preset_localhost")
                    )
                }
            } else if (selectedProvider == AiAgentProvider.CUSTOM_OPENAI) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = baseUrlInput == "http://127.0.0.1:8080/v1",
                        onClick = { baseUrlInput = "http://127.0.0.1:8080/v1" },
                        label = { Text("llama.cpp :8080", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = baseUrlInput == "http://10.0.2.2:1234/v1",
                        onClick = { baseUrlInput = "http://10.0.2.2:1234/v1" },
                        label = { Text("LM Studio :1234", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (selectedProvider != AiAgentProvider.LOCAL_AUTONOMOUS) {
                OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = { baseUrlInput = it },
                    label = { Text("Endpoint Base URL") },
                    placeholder = { Text(selectedProvider.defaultBaseUrl) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("router_url_input")
                )

                if (selectedProvider.supportsApiKey) {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = {
                            Text(
                                if (selectedProvider.requiresApiKey) {
                                    "API Key (Required for ${selectedProvider.shortLabel})"
                                } else {
                                    "Bearer API Key (Optional)"
                                }
                            )
                        },
                        placeholder = { Text("Stored locally on device only") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = {
                            Icon(Icons.Default.Key, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("router_api_key_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = primaryModelInput,
                        onValueChange = { primaryModelInput = it },
                        label = { Text("Primary / Vision Model") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("router_primary_model_input")
                    )
                    OutlinedTextField(
                        value = fastModelInput,
                        onValueChange = { fastModelInput = it },
                        label = { Text("Overdrive Fast Model") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("router_fast_model_input")
                    )
                }

                OutlinedTextField(
                    value = fallbackModelInput,
                    onValueChange = { fallbackModelInput = it },
                    label = { Text("Text-Only Fallback Model") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("router_fallback_model_input")
                )

                if (modelSuggestions.isNotEmpty()) {
                    Text(
                        text = "OPEN-WEIGHTS & DISCOVERED MODELS (${modelSuggestions.size}) — tap to set Primary:",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberEmerald
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(modelSuggestions) { modelName ->
                            FilterChip(
                                selected = primaryModelInput == modelName,
                                onClick = { primaryModelInput = modelName },
                                label = { Text(modelName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberEmerald.copy(alpha = 0.22f),
                                    selectedLabelColor = CyberEmerald
                                )
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            text = "On-Device Autonomous Fallback",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Auto-continue with local DOM/telemetry if remote route is offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoFallbackEnabled,
                        onCheckedChange = { autoFallbackEnabled = it },
                        modifier = Modifier.testTag("router_local_fallback_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedProvider != AiAgentProvider.LOCAL_AUTONOMOUS) {
                    OutlinedButton(
                        onClick = { onRefreshModels(draftSnapshot) },
                        enabled = !isFetchingModels,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("router_scan_models_button")
                    ) {
                        if (isFetchingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text("Scan Models", maxLines = 1)
                    }
                }

                Button(
                    onClick = {
                        onSaveConfig(
                            selectedProvider,
                            baseUrlInput,
                            primaryModelInput,
                            fastModelInput,
                            fallbackModelInput,
                            apiKeyInput,
                            autoFallbackEnabled
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF070B14)
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("router_save_config_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (selectedProvider == AiAgentProvider.LOCAL_AUTONOMOUS) {
                            "Activate On-Device"
                        } else {
                            "Save & Test Engine"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsProfileAndSystemTab(
    pilotHandle: String,
    performance: PerformanceTelemetry,
    privacy: PrivacySecurityConfig,
    autoHealEnabled: Boolean,
    onSavePilotHandle: (String) -> Unit,
    onToggleOverdrive: (Boolean) -> Unit,
    onToggleAutoLearn: (Boolean) -> Unit,
    onToggleAutoHeal: (Boolean) -> Unit,
    onOpenDiagnosticsCenter: (Int) -> Unit
) {
    var handleInput by remember(pilotHandle) { mutableStateOf(pilotHandle) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, ElectricCyan),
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
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = ElectricCyan)
                        Column {
                            Text("Sovereign User Aid Profile", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                            Text(
                                "100% On-Device Room SQLite Vault • Zero Cloud Accounts",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberEmerald
                            )
                        }
                    }
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it.take(36) },
                        label = { Text("Local Pilot Handle") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_handle_input")
                    )
                    Button(
                        onClick = { onSavePilotHandle(handleInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = Color(0xFF070B14)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_save_handle_button")
                    ) {
                        Text("Save Local Handle", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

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
                    SettingsToggleRow(
                        icon = Icons.Default.Bolt,
                        tint = NeonAmber,
                        title = "Aggressive Overdrive Loop",
                        subtitle = "140ms reflex cadence & hardware-accelerated WebView",
                        checked = performance.overdriveEnabled,
                        onCheckedChange = onToggleOverdrive
                    )
                    SettingsToggleRow(
                        icon = Icons.Default.Psychology,
                        tint = ElectricViolet,
                        title = "Auto-Learning & Upgrading",
                        subtitle = "Consolidate live experience into AI Memory automatically",
                        checked = performance.autoLearnEnabled,
                        onCheckedChange = onToggleAutoLearn
                    )
                    SettingsToggleRow(
                        icon = Icons.Default.HealthAndSafety,
                        tint = CyberEmerald,
                        title = "Autonomous Self-Healing",
                        subtitle = "Recover WebView stalls & renderer disconnects",
                        checked = autoHealEnabled,
                        onCheckedChange = onToggleAutoHeal
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenDiagnosticsCenter(2) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Privacy (${privacy.blockedTrackersCount})", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onOpenDiagnosticsCenter(1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Patch & Health", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
