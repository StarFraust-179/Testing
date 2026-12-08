package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCoPlayerEngine
import com.example.browser.TacticalTelemetryPlanner
import com.example.browser.WebBrowserCatalog
import com.example.browser.WebBrowserScripts
import com.example.browser.WebViewController
import com.example.data.PlaybookRepository
import com.example.data.StarterPlaybooks
import com.example.data.local.SovereignProfileStore
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.DiagnosticSubsystem
import com.example.diagnostics.DiagnosticsEngine
import com.example.diagnostics.DiagnosticsReport
import com.example.diagnostics.HealthStatus
import com.example.diagnostics.ProbeResult
import com.example.model.AiAgentProvider
import com.example.model.AiLearningMemory
import com.example.model.AiPatchProposal
import com.example.model.AiRouterConfig
import com.example.model.AutoPilotSpeed
import com.example.model.AutoPilotStepDecision
import com.example.model.BrowserTab
import com.example.model.BuiltInGameTitle
import com.example.model.EcosystemPlaybook
import com.example.model.GameBookmark
import com.example.model.LearningMemoryDraft
import com.example.model.LearningMemoryType
import com.example.model.OverlayerMode
import com.example.model.PendingSiteCaution
import com.example.model.PerformanceTelemetry
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PlaybookSourceMode
import com.example.model.PrivacySecurityConfig
import com.example.model.RuleActionType
import com.example.model.SafeWatchSite
import com.example.model.UnderCodeScanResult
import com.example.model.VisionActionPulse
import com.example.model.VisionBox
import com.example.security.PrivacySecurityShield
import com.example.share.IosConversionSnapshot
import com.example.share.IosExportTarget
import com.example.share.IosGeneratedBundle
import com.example.share.IosPortConverter
import com.example.share.ShareAndEcosystemHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "GamePilotVM"
const val HOME_TAB_URL = "gamepilot://arcade"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Scanning : ScanUiState
    data class Ready(val result: UnderCodeScanResult) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

sealed interface AiPatchUiState {
    data object Idle : AiPatchUiState
    data object Analyzing : AiPatchUiState
    data class Ready(val proposal: AiPatchProposal) : AiPatchUiState
    data class Error(val message: String) : AiPatchUiState
}

sealed interface IosPortUiState {
    data object Idle : IosPortUiState
    data object Converting : IosPortUiState
    data class Ready(val bundle: IosGeneratedBundle) : IosPortUiState
    data class Error(val message: String) : IosPortUiState
}

data class BrowserOverlayerState(
    val tabs: List<BrowserTab> = listOf(
        BrowserTab(
            id = "tab_home",
            title = "Arcade Hub",
            url = HOME_TAB_URL,
            isBuiltInGame = true
        ),
        BrowserTab(
            id = "tab_breaker",
            title = "Neon Brick Breaker",
            url = WebBrowserCatalog.builtInGames.first().assetUrl,
            isBuiltInGame = true
        )
    ),
    val activeTabIndex: Int = 0,
    val addressInput: String = HOME_TAB_URL,
    val pageProgress: Int = 100,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val overlayerMode: OverlayerMode = OverlayerMode.WATCH,
    val autoPilotSpeed: AutoPilotSpeed = AutoPilotSpeed.BALANCED,
    val selectedPlaybookId: String? = null,
    val visionBoxes: List<VisionBox> = emptyList(),
    val lastActionPulse: VisionActionPulse? = null,
    val coPlayerThought: String = "Co-Player ready. Open a game or scan any webpage.",
    val autoPilotMovesCount: Int = 0,
    val autoPilotError: String? = null,
    val hudOverlayVisible: Boolean = true,
    val pinnedTeachX: Float? = null,
    val pinnedTeachY: Float? = null,
    val teachCompiling: Boolean = false,
    val teachFeedback: String? = null,
    val statusBanner: String? = null
) {
    val activeTab: BrowserTab
        get() = tabs.getOrElse(activeTabIndex) { tabs.first() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GamePilotViewModel(
    private val repository: PlaybookRepository,
    private val profileStore: SovereignProfileStore,
    private val aiEngine: AiCoPlayerEngine,
    private val diagnosticsEngine: DiagnosticsEngine,
    private val currentUserId: String
) : ViewModel() {

    val webViewController = WebViewController()

    private val _uiState = MutableStateFlow(BrowserOverlayerState())
    val uiState: StateFlow<BrowserOverlayerState> = _uiState.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _diagnosticsReport = MutableStateFlow(DiagnosticsReport())
    val diagnosticsReport: StateFlow<DiagnosticsReport> = _diagnosticsReport.asStateFlow()

    private val _webViewGeneration = MutableStateFlow(0)
    val webViewGeneration: StateFlow<Int> = _webViewGeneration.asStateFlow()

    private val _privacyConfig = MutableStateFlow(PrivacySecurityConfig())
    val privacyConfig: StateFlow<PrivacySecurityConfig> = _privacyConfig.asStateFlow()

    private val _performanceTelemetry = MutableStateFlow(PerformanceTelemetry())
    val performanceTelemetry: StateFlow<PerformanceTelemetry> = _performanceTelemetry.asStateFlow()

    private val _aiPatchState = MutableStateFlow<AiPatchUiState>(AiPatchUiState.Idle)
    val aiPatchState: StateFlow<AiPatchUiState> = _aiPatchState.asStateFlow()

    private val _isAutoLearning = MutableStateFlow(false)
    val isAutoLearning: StateFlow<Boolean> = _isAutoLearning.asStateFlow()

    val pilotHandle: StateFlow<String> = profileStore.pilotHandle

    val aiRouterConfig: StateFlow<AiRouterConfig> = aiEngine.config
    val availableRouterModels: StateFlow<List<String>> = aiEngine.discoveredModels

    private val _isFetchingRouterModels = MutableStateFlow(false)
    val isFetchingRouterModels: StateFlow<Boolean> = _isFetchingRouterModels.asStateFlow()

    private val _selectedPlaybookIdFlow = MutableStateFlow<String?>(null)

    private var autoPilotJob: Job? = null
    private var lastWebError: String? = null
    private var lastConsoleError: String? = null
    private var webErrorAutoHealRetried = false
    private var starterSeedAttempted = false
    private val experienceBuffer = ArrayDeque<String>()

    val playbooksState: StateFlow<DataUiState<List<Playbook>>> = repository.observePlaybooks(currentUserId)
        .map<List<Playbook>, DataUiState<List<Playbook>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local playbooks", error)
            emit(DataUiState.Error(error.message ?: "Failed to load local playbooks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val bookmarksState: StateFlow<DataUiState<List<GameBookmark>>> = repository.observeBookmarks(currentUserId)
        .map<List<GameBookmark>, DataUiState<List<GameBookmark>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local bookmarks", error)
            emit(DataUiState.Error(error.message ?: "Failed to load local bookmarks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val activeRulesState: StateFlow<DataUiState<List<PlaybookRule>>> = _selectedPlaybookIdFlow
        .flatMapLatest { pbId ->
            if (pbId.isNullOrBlank()) {
                flowOf(DataUiState.Success(emptyList()))
            } else {
                repository.observeRules(currentUserId, pbId)
                    .map<List<PlaybookRule>, DataUiState<List<PlaybookRule>>> { DataUiState.Success(it) }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Error observing local playbook rules", error)
                        emit(DataUiState.Error(error.message ?: "Failed to load local rules"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Success(emptyList())
        )

    val ecosystemPlaybooksState: StateFlow<DataUiState<List<EcosystemPlaybook>>> = repository.observeEcosystemPlaybooks()
        .map<List<EcosystemPlaybook>, DataUiState<List<EcosystemPlaybook>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing sovereign P2P hub", error)
            emit(DataUiState.Error(error.message ?: "Failed to load Sovereign Share Hub"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val learningMemoriesState: StateFlow<DataUiState<List<AiLearningMemory>>> = repository.observeLearningMemories(currentUserId)
        .map<List<AiLearningMemory>, DataUiState<List<AiLearningMemory>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing AI learning memories", error)
            emit(DataUiState.Error(error.message ?: "Failed to load AI Learning Memory"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val safeWatchSitesState: StateFlow<DataUiState<List<SafeWatchSite>>> = repository.observeSafeWatchSites(currentUserId)
        .map<List<SafeWatchSite>, DataUiState<List<SafeWatchSite>>> { DataUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing It's OK List", error)
            emit(DataUiState.Error(error.message ?: "Failed to load It's OK List"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private val _pendingSiteCaution = MutableStateFlow<PendingSiteCaution?>(null)
    val pendingSiteCaution: StateFlow<PendingSiteCaution?> = _pendingSiteCaution.asStateFlow()

    private val _iosPortState = MutableStateFlow<IosPortUiState>(IosPortUiState.Idle)
    val iosPortState: StateFlow<IosPortUiState> = _iosPortState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(playbooksState, bookmarksState) { pbs, bms -> pbs to bms }
                .collect { (pbs, bms) ->
                    if (!starterSeedAttempted &&
                        pbs is DataUiState.Success &&
                        bms is DataUiState.Success &&
                        pbs.data.isEmpty() &&
                        bms.data.isEmpty()
                    ) {
                        starterSeedAttempted = true
                        seedStarterContentIfNeeded(force = false)
                    }
                }
        }
        runFullDiagnostics(includeAiPing = false)
    }

    fun updatePilotHandle(handle: String) {
        val clean = profileStore.updatePilotHandle(handle)
        _uiState.update { it.copy(statusBanner = "Sovereign Pilot Handle saved: $clean") }
    }

    fun updateAddressInput(input: String) {
        _uiState.update { it.copy(addressInput = input) }
    }

    fun navigateToInputUrl(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val matchedGame = WebBrowserCatalog.builtInGames.firstOrNull {
            it.title.contains(trimmed, ignoreCase = true) || it.id.contains(trimmed, ignoreCase = true)
        }
        val matchedBookmark = (bookmarksState.value as? DataUiState.Success)?.data?.firstOrNull {
            it.title.contains(trimmed, ignoreCase = true)
        }
        when {
            trimmed.equals("home", ignoreCase = true) || trimmed == HOME_TAB_URL -> {
                loadUrlInActiveTab(HOME_TAB_URL, titleHint = "Arcade Hub", isBuiltIn = true)
            }
            trimmed.startsWith("http://") ||
                trimmed.startsWith("https://") ||
                trimmed.startsWith("file:///") -> {
                val safeList = currentSafeWatchList()
                val rawTarget = if (trimmed.startsWith("http://", ignoreCase = true) &&
                    PrivacySecurityShield.findMatchingSafeWatchSite(trimmed, safeList) == null
                ) {
                    // Preserve explicit http:// so Caution Gate offers Add to It's OK List & Go On (Careful Watch)
                    trimmed
                } else {
                    PrivacySecurityShield.enforceHttpsIfNeeded(trimmed, _privacyConfig.value, safeList)
                }
                loadUrlInActiveTab(rawTarget, titleHint = trimmed)
            }
            trimmed.contains(".") && !trimmed.contains(" ") -> {
                loadUrlInActiveTab("https://$trimmed", titleHint = trimmed)
            }
            matchedGame != null -> openBuiltInGame(matchedGame)
            matchedBookmark != null -> loadUrlInActiveTab(matchedBookmark.url, titleHint = matchedBookmark.title)
            else -> {
                _uiState.update {
                    it.copy(
                        statusBanner = "Sovereign Browser: enter a direct URL (e.g. game-site.org) — Big Tech search engines disabled."
                    )
                }
            }
        }
    }

    fun openBuiltInGame(game: BuiltInGameTitle) {
        loadUrlInActiveTab(game.assetUrl, titleHint = game.title, isBuiltIn = true)
    }

    fun loadUrlInActiveTab(
        url: String,
        titleHint: String? = null,
        isBuiltIn: Boolean = url.startsWith("file:///"),
        bypassCautionCheck: Boolean = false
    ) {
        if (!bypassCautionCheck && url != HOME_TAB_URL && !url.startsWith("file:///")) {
            val caution = PrivacySecurityShield.evaluateNavigationCaution(
                url = url,
                config = _privacyConfig.value,
                safeWatchList = currentSafeWatchList()
            )
            if (caution != null) {
                _pendingSiteCaution.value = caution
                return
            }
        }
        stopAutoPilot()
        val matchedWatch = PrivacySecurityShield.findMatchingSafeWatchSite(url, currentSafeWatchList())
        _uiState.update { state ->
            val updatedTabs = state.tabs.toMutableList()
            val current = updatedTabs[state.activeTabIndex]
            updatedTabs[state.activeTabIndex] = current.copy(
                url = url,
                title = titleHint ?: current.title,
                isBuiltInGame = isBuiltIn
            )
            state.copy(
                tabs = updatedTabs,
                addressInput = url,
                visionBoxes = emptyList(),
                lastActionPulse = null,
                autoPilotError = null,
                coPlayerThought = when {
                    url == HOME_TAB_URL -> "Pick a built-in arcade title or enter any game website URL."
                    matchedWatch?.carefulWatchEnabled == true ->
                        "Careful Watch active on ${matchedWatch.host} — 3rd-party trackers blocked."
                    else -> "Loaded ${titleHint ?: url}. Scan Under-Code or Teach Co-Player!"
                }
            )
        }
        if (url != HOME_TAB_URL) {
            webViewController.loadUrl(url)
        }
        autoMatchPlaybookForUrl(url)
    }

    fun evaluateRedirectNavigation(url: String): Boolean {
        val caution = PrivacySecurityShield.evaluateNavigationCaution(
            url = url,
            config = _privacyConfig.value,
            safeWatchList = currentSafeWatchList()
        ) ?: return false
        _pendingSiteCaution.value = caution
        return true
    }

    private fun currentSafeWatchList(): List<SafeWatchSite> =
        (safeWatchSitesState.value as? DataUiState.Success)?.data.orEmpty()

    fun switchTab(index: Int) {
        stopAutoPilot()
        _uiState.update { state ->
            val safeIndex = index.coerceIn(0, state.tabs.lastIndex)
            val tab = state.tabs[safeIndex]
            state.copy(
                activeTabIndex = safeIndex,
                addressInput = tab.url,
                visionBoxes = emptyList(),
                lastActionPulse = null
            )
        }
        val tab = _uiState.value.activeTab
        if (tab.url != HOME_TAB_URL) {
            webViewController.loadUrl(tab.url)
        }
        autoMatchPlaybookForUrl(tab.url)
    }

    fun addNewTab(url: String = HOME_TAB_URL, title: String = "New Tab") {
        stopAutoPilot()
        val newTab = BrowserTab(
            id = "tab_${UUID.randomUUID().toString().take(8)}",
            title = title,
            url = url,
            isBuiltInGame = url == HOME_TAB_URL || url.startsWith("file:///")
        )
        _uiState.update { state ->
            val next = state.tabs + newTab
            state.copy(
                tabs = next,
                activeTabIndex = next.lastIndex,
                addressInput = url,
                visionBoxes = emptyList(),
                lastActionPulse = null
            )
        }
        if (url != HOME_TAB_URL) {
            webViewController.loadUrl(url)
        }
    }

    fun closeTab(index: Int) {
        _uiState.update { state ->
            if (state.tabs.size <= 1) return@update state
            val updated = state.tabs.toMutableList().apply { removeAt(index) }
            val nextIdx = state.activeTabIndex.coerceAtMost(updated.lastIndex)
            state.copy(
                tabs = updated,
                activeTabIndex = nextIdx,
                addressInput = updated[nextIdx].url
            )
        }
    }

    fun onPageStarted(url: String) {
        _uiState.update { state ->
            val updatedTabs = state.tabs.toMutableList()
            val cur = updatedTabs.getOrNull(state.activeTabIndex)
            if (cur != null && cur.url != HOME_TAB_URL) {
                updatedTabs[state.activeTabIndex] = cur.copy(url = url)
            }
            state.copy(
                tabs = updatedTabs,
                addressInput = if (state.activeTab.url == HOME_TAB_URL) HOME_TAB_URL else url,
                pageProgress = 15
            )
        }
    }

    fun onPageProgress(progress: Int) {
        _uiState.update { it.copy(pageProgress = progress) }
    }

    fun onPageFinished(url: String, title: String, canBack: Boolean, canForward: Boolean) {
        lastWebError = null
        webErrorAutoHealRetried = false
        _uiState.update { state ->
            val updatedTabs = state.tabs.toMutableList()
            val cur = updatedTabs.getOrNull(state.activeTabIndex)
            if (cur != null && cur.url != HOME_TAB_URL) {
                updatedTabs[state.activeTabIndex] = cur.copy(
                    url = url,
                    title = title.ifBlank { cur.title }
                )
            }
            state.copy(
                tabs = updatedTabs,
                addressInput = if (state.activeTab.url == HOME_TAB_URL) HOME_TAB_URL else url,
                pageProgress = 100,
                canGoBack = canBack,
                canGoForward = canForward
            )
        }
        autoMatchPlaybookForUrl(url)
    }

    fun onWebViewError(errorCode: Int, description: String, failingUrl: String) {
        val summary = "${description.ifBlank { "Page load error" }} (code $errorCode)"
        lastWebError = summary
        if (_diagnosticsReport.value.autoHealEnabled &&
            !webErrorAutoHealRetried &&
            (failingUrl.startsWith("http://") || failingUrl.startsWith("https://"))
        ) {
            webErrorAutoHealRetried = true
            logDiagnosticEvent(
                severity = DiagnosticSeverity.HEALED,
                subsystem = DiagnosticSubsystem.WEBVIEW,
                message = "Transient load failure on $failingUrl: $summary",
                remediationAction = "Cleared WebView cache and auto-reloaded page"
            )
            _uiState.update { it.copy(statusBanner = "Self-Healing: Retrying page load...") }
            webViewController.clearCacheAndReload()
        } else {
            logDiagnosticEvent(
                severity = DiagnosticSeverity.ERROR,
                subsystem = DiagnosticSubsystem.WEBVIEW,
                message = "WebView error on $failingUrl: $summary"
            )
            val host = PrivacySecurityShield.extractHost(failingUrl)
            if (failingUrl.startsWith("https://", ignoreCase = true) &&
                host.isNotBlank() &&
                PrivacySecurityShield.findMatchingSafeWatchSite(host, currentSafeWatchList()) == null
            ) {
                _pendingSiteCaution.value = PendingSiteCaution(
                    url = failingUrl.replaceFirst("https://", "http://", ignoreCase = true),
                    host = host,
                    reason = "HTTPS connection issue ($summary). Add $host to It's OK List to try unencrypted HTTP under Careful Watch?",
                    isHttpDowngrade = true
                )
            } else {
                _uiState.update {
                    it.copy(statusBanner = "Web page issue: $summary (Open Health icon to Self-Heal)")
                }
            }
        }
    }

    fun onSslBlocked(failingUrl: String) {
        val host = PrivacySecurityShield.extractHost(failingUrl).ifBlank { "this site" }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.ERROR,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "Blocked invalid SSL certificate on $host (strict security enforced)"
        )
        _uiState.update {
            it.copy(statusBanner = "Security Shield: Blocked untrusted SSL certificate on $host.")
        }
    }

    fun onWebViewRenderProcessGone() {
        _webViewGeneration.update { it + 1 }
        lastWebError = null
        logDiagnosticEvent(
            severity = DiagnosticSeverity.HEALED,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "WebView renderer process terminated unexpectedly",
            remediationAction = "Rebuilt fresh WebView instance automatically"
        )
        _uiState.update {
            it.copy(
                coPlayerThought = "Self-Healed: WebView renderer recovered automatically.",
                statusBanner = "Self-Healed crashed WebView!"
            )
        }
    }

    fun onWebViewConsoleError(message: String) {
        val trimmed = message.trim().take(180)
        if (trimmed.isBlank() || trimmed == lastConsoleError) return
        lastConsoleError = trimmed
        logDiagnosticEvent(
            severity = DiagnosticSeverity.WARN,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "Page JS console error: $trimmed"
        )
    }

    private fun autoMatchPlaybookForUrl(url: String) {
        val playbooks = (playbooksState.value as? DataUiState.Success)?.data.orEmpty()
        val matched = playbooks.firstOrNull { pb ->
            pb.urlPattern.isNotBlank() && (
                url.contains(pb.urlPattern, ignoreCase = true) ||
                    pb.urlPattern.contains(url.substringAfterLast('/'), ignoreCase = true)
                )
        }
        if (matched != null) {
            selectPlaybook(matched.id)
        }
    }

    fun selectPlaybook(playbookId: String?) {
        _selectedPlaybookIdFlow.value = playbookId
        _uiState.update { it.copy(selectedPlaybookId = playbookId) }
    }

    fun setOverlayerMode(mode: OverlayerMode) {
        if (mode == OverlayerMode.AUTO_PILOT) {
            startAutoPilot()
        } else {
            stopAutoPilot()
            _uiState.update {
                it.copy(
                    overlayerMode = mode,
                    coPlayerThought = when (mode) {
                        OverlayerMode.WATCH -> "Watch Mode: Browse freely or start Auto-Pilot."
                        OverlayerMode.TEACH -> "Teach Mode: Tap anywhere on the game to pin a target, then add a rule!"
                        OverlayerMode.AUTO_PILOT -> it.coPlayerThought
                    }
                )
            }
        }
    }

    fun setAutoPilotSpeed(speed: AutoPilotSpeed) {
        _uiState.update { it.copy(autoPilotSpeed = speed) }
        _performanceTelemetry.update {
            it.copy(overdriveEnabled = speed == AutoPilotSpeed.OVERDRIVE || it.overdriveEnabled)
        }
    }

    fun setOverdrivePerformance(enabled: Boolean) {
        _performanceTelemetry.update { it.copy(overdriveEnabled = enabled) }
        if (enabled && _uiState.value.autoPilotSpeed != AutoPilotSpeed.OVERDRIVE) {
            _uiState.update { it.copy(autoPilotSpeed = AutoPilotSpeed.OVERDRIVE) }
        } else if (!enabled && _uiState.value.autoPilotSpeed == AutoPilotSpeed.OVERDRIVE) {
            _uiState.update { it.copy(autoPilotSpeed = AutoPilotSpeed.BALANCED) }
        }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.AUTOPILOT,
            message = if (enabled) "Aggressive Overdrive Performance ENGAGED (140ms loop + hardware layer)" else "Overdrive Performance returned to Standard"
        )
    }

    fun toggleAutoLearn(enabled: Boolean) {
        _performanceTelemetry.update { it.copy(autoLearnEnabled = enabled) }
    }

    fun loadProviderDraft(provider: AiAgentProvider): AiRouterConfig =
        aiEngine.loadProfileForProvider(provider)

    fun selectAiProvider(provider: AiAgentProvider) {
        val updated = aiEngine.selectProvider(provider)
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.AI_LOGIC,
            message = "Switched AI Agent Engine to ${updated.provider.displayName} (${updated.primaryModel})"
        )
        _uiState.update {
            it.copy(statusBanner = "AI Engine: ${updated.provider.displayName} (${updated.primaryModel})")
        }
        runFullDiagnostics(includeAiPing = updated.provider != AiAgentProvider.LOCAL_AUTONOMOUS)
    }

    fun updateAiRouterConfig(
        provider: AiAgentProvider,
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String,
        apiKey: String,
        autoFallbackToLocalEngine: Boolean
    ) {
        val updated = aiEngine.updateConfig(
            provider = provider,
            baseUrl = baseUrl,
            primaryModel = primaryModel,
            fastModel = fastModel,
            fallbackTextModel = fallbackTextModel,
            apiKey = apiKey,
            autoFallbackToLocalEngine = autoFallbackToLocalEngine
        )
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.AI_LOGIC,
            message = "Saved ${updated.provider.displayName}: ${updated.primaryModel} @ ${updated.baseUrl}"
        )
        _uiState.update {
            it.copy(statusBanner = "AI Agent Engine saved: ${updated.provider.shortLabel} • ${updated.primaryModel}")
        }
        runFullDiagnostics(includeAiPing = true)
    }

    fun refreshRouterModels(draftConfig: AiRouterConfig? = null) {
        if (_isFetchingRouterModels.value) return
        viewModelScope.launch {
            _isFetchingRouterModels.value = true
            try {
                val cfg = draftConfig ?: aiEngine.config.value
                aiEngine.fetchAvailableModels(cfg)
                    .onSuccess { models ->
                        _uiState.update {
                            it.copy(
                                statusBanner = if (models.isEmpty()) {
                                    "${cfg.provider.shortLabel} connected, 0 models listed."
                                } else {
                                    "${cfg.provider.shortLabel}: ${models.size} models ready (${models.take(2).joinToString()})"
                                }
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(statusBanner = "${cfg.provider.shortLabel} model scan failed: ${err.localizedMessage ?: "Unreachable"}")
                        }
                    }
            } finally {
                _isFetchingRouterModels.value = false
            }
        }
    }

    fun updatePrivacyConfig(transform: (PrivacySecurityConfig) -> PrivacySecurityConfig) {
        _privacyConfig.update(transform)
    }

    fun recordTrackerBlocked(host: String) {
        _privacyConfig.update { cfg ->
            cfg.copy(
                blockedTrackersCount = cfg.blockedTrackersCount + 1,
                lastBlockedHost = host
            )
        }
        val activeUrl = _uiState.value.activeTab.url
        val matchedWatch = PrivacySecurityShield.findMatchingSafeWatchSite(activeUrl, currentSafeWatchList())
        if (matchedWatch != null && matchedWatch.carefulWatchEnabled) {
            viewModelScope.launch {
                repository.incrementWatchBlockedCount(currentUserId, matchedWatch.host)
            }
        }
    }

    fun approvePendingSiteAndProceed(
        carefulWatchEnabled: Boolean = true,
        note: String = ""
    ) {
        val caution = _pendingSiteCaution.value ?: return
        _pendingSiteCaution.value = null
        val existing = currentSafeWatchList().firstOrNull {
            PrivacySecurityShield.extractHost(it.host) == caution.host
        }
        val cleanNote = note.trim().take(180).ifBlank {
            if (carefulWatchEnabled) "It's OK List • Careful Watch active" else "It's OK List • Watch relaxed"
        }
        val entry = SafeWatchSite(
            id = existing?.id.orEmpty(),
            userId = currentUserId,
            host = caution.host,
            sampleUrl = caution.url,
            carefulWatchEnabled = carefulWatchEnabled,
            reasonNote = cleanNote,
            blockedThirdPartyCount = existing?.blockedThirdPartyCount ?: 0L,
            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.upsertSafeWatchSite(currentUserId, entry)
        }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "It's OK List: Approved ${caution.host} (Careful Watch=${if (carefulWatchEnabled) "ON" else "OFF"})"
        )
        _uiState.update {
            it.copy(
                statusBanner = "Going on to ${caution.host} — ${if (carefulWatchEnabled) "Careful Watch ON" else "Watch OFF"}"
            )
        }
        loadUrlInActiveTab(
            url = caution.url,
            titleHint = caution.host,
            bypassCautionCheck = true
        )
    }

    fun dismissPendingSiteCaution() {
        _pendingSiteCaution.value = null
        _uiState.update { it.copy(statusBanner = "Stayed safe — navigation paused.") }
    }

    fun addWebsiteToSafeWatchList(
        urlOrDomain: String,
        carefulWatchEnabled: Boolean = true,
        note: String = ""
    ) {
        val host = PrivacySecurityShield.extractHost(urlOrDomain)
        if (host.isBlank()) {
            _uiState.update { it.copy(statusBanner = "Enter a valid website domain (e.g. arcade-site.org)") }
            return
        }
        val existing = currentSafeWatchList().firstOrNull {
            PrivacySecurityShield.extractHost(it.host) == host
        }
        val sample = if (urlOrDomain.trim().startsWith("http://") || urlOrDomain.trim().startsWith("https://")) {
            urlOrDomain.trim()
        } else {
            existing?.sampleUrl?.takeIf { it.isNotBlank() } ?: "https://$host"
        }
        val cleanNote = note.trim().take(180).ifBlank {
            if (carefulWatchEnabled) "It's OK List • Careful Watch active" else "It's OK List • Watch relaxed"
        }
        val site = SafeWatchSite(
            id = existing?.id.orEmpty(),
            userId = currentUserId,
            host = host,
            sampleUrl = sample,
            carefulWatchEnabled = carefulWatchEnabled,
            reasonNote = cleanNote,
            blockedThirdPartyCount = existing?.blockedThirdPartyCount ?: 0L,
            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.upsertSafeWatchSite(currentUserId, site)
        }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "Added $host to It's OK List (Careful Watch=${if (carefulWatchEnabled) "ON" else "OFF"})"
        )
        _uiState.update {
            it.copy(
                statusBanner = "Added $host to It's OK List (${if (carefulWatchEnabled) "Careful Watch" else "Relaxed"})"
            )
        }
    }

    fun toggleSafeWatchCarefulMode(site: SafeWatchSite) {
        if (site.id.isBlank()) return
        val next = !site.carefulWatchEnabled
        viewModelScope.launch {
            repository.toggleCarefulWatch(currentUserId, site.id, next)
        }
        _uiState.update {
            it.copy(statusBanner = "${site.host}: Careful Watch ${if (next) "ENABLED" else "PAUSED"}")
        }
    }

    fun removeSiteFromSafeWatchList(site: SafeWatchSite) {
        if (site.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteSafeWatchSite(currentUserId, site.id)
        }
        _uiState.update {
            it.copy(statusBanner = "Removed ${site.host} from It's OK List")
        }
    }

    fun wipeBrowserFootprint() {
        stopAutoPilot()
        webViewController.wipeAllBrowserData()
        _uiState.update {
            it.copy(
                statusBanner = "Zero-Footprint Wipe complete: cookies, cache & history cleared."
            )
        }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.HEALED,
            subsystem = DiagnosticSubsystem.WEBVIEW,
            message = "Zero-Footprint Privacy Wipe executed",
            remediationAction = "Cleared all cookies, WebStorage, form data, and browser cache"
        )
    }

    fun toggleHudOverlayVisibility() {
        _uiState.update { it.copy(hudOverlayVisible = !it.hudOverlayVisible) }
    }

    fun onTeachOverlayTap(normX: Float, normY: Float) {
        _uiState.update {
            it.copy(
                pinnedTeachX = normX.coerceIn(0.02f, 0.98f),
                pinnedTeachY = normY.coerceIn(0.02f, 0.98f),
                lastActionPulse = VisionActionPulse(
                    x = normX,
                    y = normY,
                    actionLabel = "PINNED TARGET"
                ),
                coPlayerThought = "Pinned target at (${"%.2f".format(normX)}, ${"%.2f".format(normY)}). Add rule below!"
            )
        }
    }

    fun scanCurrentPageUnderCode() {
        val tab = _uiState.value.activeTab
        if (tab.url == HOME_TAB_URL) {
            _scanState.value = ScanUiState.Error("Open a web game or website first before scanning its under-code.")
            return
        }
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning
            _uiState.update {
                it.copy(
                    coPlayerThought = "Scanning webpage DOM, scripts, canvas & visual frame...",
                    autoPilotError = null
                )
            }
            try {
                val rawDomDump = webViewController.evaluateJsonProbe(WebBrowserScripts.UNDER_CODE_SCAN_JS)
                val privacy = _privacyConfig.value
                val safeDomDump = PrivacySecurityShield.redactSensitiveText(rawDomDump, privacy)
                val safeUrl = PrivacySecurityShield.sanitizeUrlForAi(tab.url, privacy)
                val screenshot = webViewController.captureScaledBitmap()
                val recalledMemories = relevantMemoriesForUrl(tab.url)
                val result = aiEngine.scanUnderCodeAndScreen(
                    screenshot = screenshot,
                    pageTitle = tab.title,
                    pageUrl = safeUrl,
                    domAndCodeDump = safeDomDump,
                    memories = recalledMemories
                )
                _scanState.value = ScanUiState.Ready(result)
                if (result.strategySummary.isNotBlank()) {
                    persistLearningMemories(
                        gameKey = normalizeGameKey(tab.url),
                        gameTitle = result.gameTitle,
                        drafts = listOf(
                            LearningMemoryDraft(
                                memoryType = LearningMemoryType.CONTROL_MAPPING,
                                insight = "${result.controlsSummary} — ${result.strategySummary}".take(380),
                                confidence = 84L
                            )
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        visionBoxes = result.detectedBoxes,
                        coPlayerThought = "Under-code scanned! Found ${result.suggestedRules.size} rules for ${result.gameTitle}."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Under-code scan failed", e)
                val msg = e.localizedMessage ?: "Failed to scan webpage under-code."
                _scanState.value = ScanUiState.Error(msg)
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.ERROR,
                    subsystem = DiagnosticSubsystem.AI_LOGIC,
                    message = "Under-code scan error: $msg"
                )
                _uiState.update { it.copy(coPlayerThought = "Scan failed: $msg") }
            }
        }
    }

    fun dismissScanSheet() {
        _scanState.value = ScanUiState.Idle
    }

    fun saveScannedPlaybook(result: UnderCodeScanResult, launchAutoPilotAfter: Boolean) {
        val tab = _uiState.value.activeTab
        viewModelScope.launch {
            val playbook = Playbook(
                title = result.gameTitle,
                urlPattern = tab.url,
                genre = result.genre,
                sourceMode = PlaybookSourceMode.UNDER_CODE_SCAN.name,
                winCondition = result.winCondition,
                strategySummary = result.strategySummary,
                controlsSummary = result.controlsSummary
            )
            val saveRes = repository.createPlaybookWithRules(
                userId = currentUserId,
                playbook = playbook,
                initialRules = result.suggestedRules
            )
            saveRes.onSuccess { newId ->
                selectPlaybook(newId)
                _scanState.value = ScanUiState.Idle
                _uiState.update { it.copy(statusBanner = "Playbook saved: ${result.gameTitle}") }
                if (launchAutoPilotAfter) {
                    startAutoPilot()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusBanner = "Could not save playbook: ${err.localizedMessage}")
                }
            }
        }
    }

    fun saveManualTaughtRule(
        label: String,
        triggerCondition: String,
        actionType: RuleActionType,
        keyCode: String?,
        priority: Int
    ) {
        val state = _uiState.value
        val tab = state.activeTab
        val tx = (state.pinnedTeachX ?: 0.5f).toDouble()
        val ty = (state.pinnedTeachY ?: 0.7f).toDouble()

        viewModelScope.launch {
            val existingPbId = state.selectedPlaybookId
            val newRule = PlaybookRule(
                label = label.ifBlank { "Custom Rule" },
                triggerCondition = triggerCondition.ifBlank { "Always active" },
                actionType = actionType.name,
                targetX = tx,
                targetY = ty,
                keyCode = keyCode?.takeIf { it.isNotBlank() },
                priority = priority.toLong().coerceIn(1L, 100L),
                enabled = true
            )

            if (existingPbId.isNullOrBlank()) {
                val pb = Playbook(
                    title = tab.title.ifBlank { "Custom Game" },
                    urlPattern = tab.url,
                    genre = "Custom",
                    sourceMode = PlaybookSourceMode.USER_TAUGHT.name,
                    winCondition = "User-taught winning playbook",
                    strategySummary = "Trained with interactive Teach Mode rules.",
                    controlsSummary = actionType.label
                )
                repository.createPlaybookWithRules(currentUserId, pb, listOf(newRule))
                    .onSuccess { createdId ->
                        selectPlaybook(createdId)
                        persistLearningMemories(
                            gameKey = normalizeGameKey(tab.url),
                            gameTitle = tab.title.ifBlank { "Custom Game" },
                            drafts = listOf(
                                LearningMemoryDraft(
                                    memoryType = LearningMemoryType.PLAYER_PREFERENCE,
                                    insight = "Coach taught '${newRule.label}': ${newRule.triggerCondition} -> ${newRule.actionType}".take(380),
                                    confidence = 92L
                                )
                            ),
                            pinned = true
                        )
                        _uiState.update {
                            it.copy(
                                teachFeedback = "Created playbook & saved rule '${newRule.label}'!",
                                pinnedTeachX = null,
                                pinnedTeachY = null
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(teachFeedback = "Save failed: ${err.localizedMessage}") }
                    }
            } else {
                repository.addRule(currentUserId, existingPbId, newRule)
                    .onSuccess {
                        persistLearningMemories(
                            gameKey = normalizeGameKey(tab.url),
                            gameTitle = tab.title.ifBlank { "Custom Game" },
                            drafts = listOf(
                                LearningMemoryDraft(
                                    memoryType = LearningMemoryType.PLAYER_PREFERENCE,
                                    insight = "Coach taught '${newRule.label}': ${newRule.triggerCondition} -> ${newRule.actionType}".take(380),
                                    confidence = 92L
                                )
                            ),
                            pinned = true
                        )
                        _uiState.update {
                            it.copy(
                                teachFeedback = "Added rule '${newRule.label}'!",
                                pinnedTeachX = null,
                                pinnedTeachY = null
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(teachFeedback = "Add rule failed: ${err.localizedMessage}") }
                    }
            }
        }
    }

    fun compileNaturalLanguageTeach(instruction: String) {
        if (instruction.isBlank()) return
        val state = _uiState.value
        val tab = state.activeTab
        viewModelScope.launch {
            _uiState.update { it.copy(teachCompiling = true, teachFeedback = null) }
            try {
                val rules = aiEngine.compileTaughtInstructionToRules(
                    userInstruction = instruction,
                    pageTitle = tab.title,
                    pageUrl = tab.url,
                    pinnedX = state.pinnedTeachX,
                    pinnedY = state.pinnedTeachY
                )
                if (rules.isEmpty()) {
                    _uiState.update {
                        it.copy(teachCompiling = false, teachFeedback = "AI could not extract rules from that instruction.")
                    }
                    return@launch
                }

                val existingPbId = state.selectedPlaybookId
                if (existingPbId.isNullOrBlank()) {
                    val pb = Playbook(
                        title = tab.title.ifBlank { "Taught Game" },
                        urlPattern = tab.url,
                        genre = "Custom",
                        sourceMode = PlaybookSourceMode.HYBRID.name,
                        winCondition = instruction.take(280),
                        strategySummary = instruction.take(800),
                        controlsSummary = "AI-compiled user coaching"
                    )
                    repository.createPlaybookWithRules(currentUserId, pb, rules)
                        .onSuccess { newId ->
                            selectPlaybook(newId)
                            persistLearningMemories(
                                gameKey = normalizeGameKey(tab.url),
                                gameTitle = tab.title.ifBlank { "Taught Game" },
                                drafts = listOf(
                                    LearningMemoryDraft(
                                        memoryType = LearningMemoryType.PLAYER_PREFERENCE,
                                        insight = instruction.trim().take(380),
                                        confidence = 94L
                                    )
                                ),
                                pinned = true
                            )
                            _uiState.update {
                                it.copy(
                                    teachCompiling = false,
                                    teachFeedback = "Compiled & saved ${rules.size} AI rules + Learning Memory!",
                                    pinnedTeachX = null,
                                    pinnedTeachY = null
                                )
                            }
                        }
                        .onFailure { err ->
                            _uiState.update {
                                it.copy(teachCompiling = false, teachFeedback = "Save failed: ${err.localizedMessage}")
                            }
                        }
                } else {
                    var saved = 0
                    for (rule in rules) {
                        if (repository.addRule(currentUserId, existingPbId, rule).isSuccess) saved++
                    }
                    persistLearningMemories(
                        gameKey = normalizeGameKey(tab.url),
                        gameTitle = tab.title.ifBlank { "Taught Game" },
                        drafts = listOf(
                            LearningMemoryDraft(
                                memoryType = LearningMemoryType.PLAYER_PREFERENCE,
                                insight = instruction.trim().take(380),
                                confidence = 94L
                            )
                        ),
                        pinned = true
                    )
                    _uiState.update {
                        it.copy(
                            teachCompiling = false,
                            teachFeedback = "Compiled & added $saved rules + Learning Memory!",
                            pinnedTeachX = null,
                            pinnedTeachY = null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teach compile failed", e)
                _uiState.update {
                    it.copy(
                        teachCompiling = false,
                        teachFeedback = "AI compile error: ${e.localizedMessage ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun toggleRuleEnabled(rule: PlaybookRule) {
        val pbId = rule.playbookId.ifBlank { _uiState.value.selectedPlaybookId.orEmpty() }
        if (pbId.isBlank() || rule.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleRuleEnabled(currentUserId, pbId, rule.id, !rule.enabled)
        }
    }

    fun deleteRule(rule: PlaybookRule) {
        val pbId = rule.playbookId.ifBlank { _uiState.value.selectedPlaybookId.orEmpty() }
        if (pbId.isBlank() || rule.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteRule(currentUserId, pbId, rule.id)
        }
    }

    fun deletePlaybook(playbook: Playbook) {
        if (playbook.id.isBlank()) return
        viewModelScope.launch {
            repository.deletePlaybook(currentUserId, playbook.id).onSuccess {
                if (_uiState.value.selectedPlaybookId == playbook.id) {
                    selectPlaybook(null)
                }
            }
        }
    }

    fun bookmarkCurrentPage() {
        val tab = _uiState.value.activeTab
        if (tab.url == HOME_TAB_URL) return
        viewModelScope.launch {
            val bm = GameBookmark(
                title = tab.title.ifBlank { tab.url }.take(75),
                url = tab.url,
                category = if (tab.isBuiltInGame) "Arcade" else "Web"
            )
            repository.addBookmark(currentUserId, bm).onSuccess {
                _uiState.update { it.copy(statusBanner = "Bookmarked ${bm.title}") }
            }
        }
    }

    fun deleteBookmark(bookmark: GameBookmark) {
        if (bookmark.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteBookmark(currentUserId, bookmark.id)
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null, teachFeedback = null) }
    }

    fun seedStarterContentIfNeeded(force: Boolean = false) {
        viewModelScope.launch {
            val existingPlaybooks = (playbooksState.value as? DataUiState.Success)?.data.orEmpty()
            val existingBookmarks = (bookmarksState.value as? DataUiState.Success)?.data.orEmpty()

            val existingPbKeys = existingPlaybooks.map { it.urlPattern.lowercase() }.toSet()
            val existingBmUrls = existingBookmarks.map { it.url.lowercase() }.toSet()

            var addedBookmarks = 0
            StarterPlaybooks.defaultBookmarks().forEach { bm ->
                if (bm.url.lowercase() !in existingBmUrls) {
                    if (repository.addBookmark(currentUserId, bm).isSuccess) {
                        addedBookmarks++
                    }
                }
            }

            var addedPlaybooks = 0
            StarterPlaybooks.defaultPlaybooks().forEach { bundle ->
                if (bundle.playbook.urlPattern.lowercase() !in existingPbKeys) {
                    if (repository.createPlaybookWithRules(currentUserId, bundle.playbook, bundle.rules).isSuccess) {
                        addedPlaybooks++
                    }
                }
            }

            if (addedPlaybooks > 0 || addedBookmarks > 0) {
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.HEALED,
                    subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                    message = "Starter setup provisioned",
                    remediationAction = "Added $addedPlaybooks starter playbooks & $addedBookmarks bookmarks"
                )
                _uiState.update {
                    it.copy(statusBanner = "Ready! Loaded $addedPlaybooks starter playbooks & $addedBookmarks bookmarks.")
                }
            } else if (force) {
                _uiState.update {
                    it.copy(statusBanner = "All starter playbooks and bookmarks are already present.")
                }
            }
        }
    }

    fun runFullDiagnostics(includeAiPing: Boolean = true) {
        viewModelScope.launch {
            _diagnosticsReport.update { it.copy(isRunningCheck = true, overallStatus = HealthStatus.CHECKING) }
            val networkProbe = diagnosticsEngine.checkNetworkProbe()
            val sovereigntyProbe = diagnosticsEngine.checkSovereigntyProbe()
            val webProbe = diagnosticsEngine.checkBundledAssetsAndWebViewProbe(
                webViewReady = webViewController.isAttached(),
                lastWebError = lastWebError
            )
            val vaultProbe = diagnosticsEngine.checkLocalVaultProbe(currentUserId)
            val aiProbe = if (includeAiPing) {
                diagnosticsEngine.checkAiLogicProbe()
            } else {
                val cfg = aiEngine.config.value
                ProbeResult(
                    id = "ai_logic",
                    title = "AI Agent Engine (${cfg.provider.shortLabel})",
                    subsystem = DiagnosticSubsystem.AI_LOGIC,
                    status = HealthStatus.HEALTHY,
                    detail = if (cfg.provider == AiAgentProvider.LOCAL_AUTONOMOUS) {
                        "On-Device Autonomous active • 0ms offline"
                    } else {
                        "${cfg.baseUrl} (${cfg.primaryModel}) — configure in Settings -> AI Agent Engine"
                    }
                )
            }

            val probes = listOf(networkProbe, sovereigntyProbe, vaultProbe, aiProbe, webProbe)
            val overall = when {
                probes.any { it.status == HealthStatus.ERROR } -> HealthStatus.ERROR
                probes.any { it.status == HealthStatus.DEGRADED } -> HealthStatus.DEGRADED
                else -> HealthStatus.HEALTHY
            }
            val checkedAt = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            _diagnosticsReport.update {
                it.copy(
                    overallStatus = overall,
                    isRunningCheck = false,
                    lastCheckedLabel = checkedAt,
                    probes = probes
                )
            }
            if (includeAiPing) {
                logDiagnosticEvent(
                    severity = if (overall == HealthStatus.HEALTHY) DiagnosticSeverity.INFO else DiagnosticSeverity.WARN,
                    subsystem = DiagnosticSubsystem.AUTOPILOT,
                    message = "Full diagnostics scan finished: ${overall.name}"
                )
            }
        }
    }

    fun triggerManualSelfHeal() {
        viewModelScope.launch {
            lastWebError = null
            lastConsoleError = null
            webErrorAutoHealRetried = false
            _uiState.update {
                it.copy(
                    autoPilotError = null,
                    visionBoxes = emptyList(),
                    lastActionPulse = null,
                    statusBanner = "Self-Healing subsystems & resetting browser..."
                )
            }
            if (_uiState.value.activeTab.url != HOME_TAB_URL) {
                _webViewGeneration.update { it + 1 }
            }
            seedStarterContentIfNeeded(force = false)
            logDiagnosticEvent(
                severity = DiagnosticSeverity.HEALED,
                subsystem = DiagnosticSubsystem.WEBVIEW,
                message = "Manual Self-Heal triggered by user",
                remediationAction = "Rebuilt WebView container, cleared transient errors & verified starters"
            )
            runFullDiagnostics(includeAiPing = true)
        }
    }

    fun toggleAutoHeal(enabled: Boolean) {
        _diagnosticsReport.update { it.copy(autoHealEnabled = enabled) }
        logDiagnosticEvent(
            severity = DiagnosticSeverity.INFO,
            subsystem = DiagnosticSubsystem.AUTOPILOT,
            message = if (enabled) "Autonomous Self-Healing enabled" else "Autonomous Self-Healing paused"
        )
    }

    fun clearDiagnosticsLog() {
        _diagnosticsReport.update { it.copy(events = emptyList()) }
    }

    // --- AI Patch Center ---

    fun analyzeErrorsAndGeneratePatch() {
        viewModelScope.launch {
            _aiPatchState.value = AiPatchUiState.Analyzing
            try {
                val tab = _uiState.value.activeTab
                val pb = currentSelectedPlaybook()
                val rules = (activeRulesState.value as? DataUiState.Success)?.data.orEmpty()
                val logs = _diagnosticsReport.value.events
                    .filter { it.severity == DiagnosticSeverity.ERROR || it.severity == DiagnosticSeverity.WARN || it.severity == DiagnosticSeverity.HEALED }
                    .map { "[${it.severity.name}/${it.subsystem.name}] ${it.message}" }
                val safeUrl = PrivacySecurityShield.sanitizeUrlForAi(tab.url, _privacyConfig.value)
                val recalledMemories = relevantMemoriesForUrl(tab.url)

                val proposal = aiEngine.generateAiPatch(
                    errorSummaryLines = logs,
                    pageTitle = tab.title,
                    pageUrl = safeUrl,
                    activePlaybook = pb,
                    currentRules = rules,
                    memories = recalledMemories
                )
                _aiPatchState.value = AiPatchUiState.Ready(proposal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiPatchState.value = AiPatchUiState.Error(e.localizedMessage ?: "Failed to synthesize AI patch")
            }
        }
    }

    fun applyAiPatch(proposal: AiPatchProposal) {
        viewModelScope.launch {
            val pb = currentSelectedPlaybook()
            val tab = _uiState.value.activeTab

            if (proposal.clearWebCache && tab.url != HOME_TAB_URL) {
                webViewController.clearCacheAndReload()
            }
            proposal.recommendedSpeed?.let { speed ->
                setAutoPilotSpeed(speed)
            }

            if (pb != null && pb.id.isNotBlank()) {
                repository.updatePlaybookStrategy(
                    userId = currentUserId,
                    playbookId = pb.id,
                    title = pb.title,
                    urlPattern = pb.urlPattern,
                    genre = pb.genre,
                    sourceMode = PlaybookSourceMode.HYBRID.name,
                    winCondition = pb.winCondition,
                    strategySummary = proposal.patchedStrategy.ifBlank { pb.strategySummary },
                    controlsSummary = pb.controlsSummary
                )
                proposal.patchedRules.forEach { rule ->
                    repository.addRule(currentUserId, pb.id, rule)
                }
            } else {
                val newPb = Playbook(
                    title = tab.title.ifBlank { proposal.patchTitle }.take(100),
                    urlPattern = tab.url,
                    genre = "Patched",
                    sourceMode = PlaybookSourceMode.HYBRID.name,
                    winCondition = proposal.fixSummary.take(280),
                    strategySummary = proposal.patchedStrategy.ifBlank { proposal.fixSummary },
                    controlsSummary = "AI Patch Center"
                )
                repository.createPlaybookWithRules(currentUserId, newPb, proposal.patchedRules)
                    .onSuccess { selectPlaybook(it) }
            }

            _aiPatchState.value = AiPatchUiState.Idle
            persistLearningMemories(
                gameKey = normalizeGameKey(tab.url),
                gameTitle = pb?.title ?: tab.title.ifBlank { proposal.patchTitle },
                drafts = listOf(
                    LearningMemoryDraft(
                        memoryType = LearningMemoryType.PATCH_FIX,
                        insight = "${proposal.patchTitle}: ${proposal.fixSummary}".take(380),
                        confidence = proposal.confidencePercent.toLong()
                    )
                )
            )
            logDiagnosticEvent(
                severity = DiagnosticSeverity.HEALED,
                subsystem = DiagnosticSubsystem.AI_LOGIC,
                message = "Applied AI Patch: ${proposal.patchTitle}",
                remediationAction = proposal.fixSummary
            )
            _uiState.update {
                it.copy(
                    autoPilotError = null,
                    statusBanner = "AI Patch Applied & Stored to Memory: ${proposal.patchTitle}"
                )
            }
        }
    }

    fun dismissAiPatch() {
        _aiPatchState.value = AiPatchUiState.Idle
    }

    // --- Auto-Learning & Upgrading Engine ---

    fun triggerAutoLearnAndUpgrade(autoTriggered: Boolean = false) {
        if (_isAutoLearning.value) return
        val tab = _uiState.value.activeTab
        if (tab.url == HOME_TAB_URL && experienceBuffer.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "Open a game or run Auto-Pilot first so AI can learn & upgrade!") }
            return
        }
        viewModelScope.launch {
            _isAutoLearning.value = true
            try {
                val pb = currentSelectedPlaybook()
                val rules = (activeRulesState.value as? DataUiState.Success)?.data.orEmpty()
                val safeUrl = PrivacySecurityShield.sanitizeUrlForAi(tab.url, _privacyConfig.value)
                val recalledMemories = relevantMemoriesForUrl(tab.url)
                val upgrade = aiEngine.evolveAndUpgradePlaybook(
                    pageTitle = tab.title.ifBlank { pb?.title ?: "Active Game" },
                    pageUrl = safeUrl,
                    activePlaybook = pb,
                    currentRules = rules,
                    experienceLog = experienceBuffer.toList(),
                    memories = recalledMemories
                )

                if (pb != null && pb.id.isNotBlank()) {
                    repository.updatePlaybookStrategy(
                        userId = currentUserId,
                        playbookId = pb.id,
                        title = pb.title,
                        urlPattern = pb.urlPattern,
                        genre = pb.genre,
                        sourceMode = PlaybookSourceMode.HYBRID.name,
                        winCondition = pb.winCondition,
                        strategySummary = upgrade.improvedStrategy.ifBlank { pb.strategySummary },
                        controlsSummary = pb.controlsSummary
                    )
                    upgrade.upgradedRules.forEach { r ->
                        repository.addRule(currentUserId, pb.id, r)
                    }
                } else {
                    val created = Playbook(
                        title = tab.title.ifBlank { "Auto-Learned Game" },
                        urlPattern = tab.url,
                        genre = "Auto-Learned",
                        sourceMode = PlaybookSourceMode.HYBRID.name,
                        winCondition = "Continuous AI Auto-Learned winning strategy",
                        strategySummary = upgrade.improvedStrategy,
                        controlsSummary = "Upgraded via Auto-Learn"
                    )
                    repository.createPlaybookWithRules(currentUserId, created, upgrade.upgradedRules)
                        .onSuccess { selectPlaybook(it) }
                }

                val memoryDrafts = upgrade.extractedMemories.ifEmpty {
                    listOf(
                        LearningMemoryDraft(
                            memoryType = LearningMemoryType.WIN_TACTIC,
                            insight = upgrade.upgradeNotes.take(380),
                            confidence = 85L
                        )
                    )
                }
                persistLearningMemories(
                    gameKey = normalizeGameKey(tab.url),
                    gameTitle = tab.title.ifBlank { pb?.title ?: "Arcade Game" },
                    drafts = memoryDrafts
                )

                upgrade.recommendedSpeed?.let { spd ->
                    if (spd == AutoPilotSpeed.OVERDRIVE && _performanceTelemetry.value.overdriveEnabled) {
                        _uiState.update { it.copy(autoPilotSpeed = AutoPilotSpeed.OVERDRIVE) }
                    }
                }

                _performanceTelemetry.update {
                    it.copy(
                        autoLearnCycleProgress = 0,
                        autoLearnUpgradesCount = it.autoLearnUpgradesCount + 1,
                        lastUpgradeSummary = upgrade.upgradeNotes
                    )
                }
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.HEALED,
                    subsystem = DiagnosticSubsystem.AI_LOGIC,
                    message = if (autoTriggered) "Autonomous Auto-Learn cycle upgraded playbook & stored ${memoryDrafts.size} memories" else "Manual Auto-Upgrade & Memory consolidation completed",
                    remediationAction = upgrade.upgradeNotes
                )
                _uiState.update {
                    it.copy(
                        statusBanner = "Auto-Upgraded v${_performanceTelemetry.value.autoLearnUpgradesCount} (+${memoryDrafts.size} AI Memories): ${upgrade.upgradeNotes.take(60)}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Auto-Learn upgrade failed", e)
                if (!autoTriggered) {
                    _uiState.update { it.copy(statusBanner = "Auto-Upgrade failed: ${e.localizedMessage}") }
                }
            } finally {
                _isAutoLearning.value = false
            }
        }
    }

    // --- Persistent AI Learning Memory Management ---

    fun addManualLearningMemory(
        memoryType: LearningMemoryType,
        insight: String,
        globalScope: Boolean,
        pinned: Boolean = true
    ) {
        val trimmed = insight.trim()
        if (trimmed.isBlank()) return
        val tab = _uiState.value.activeTab
        val pb = currentSelectedPlaybook()
        val key = if (globalScope || tab.url == HOME_TAB_URL) "global" else normalizeGameKey(tab.url)
        val title = if (globalScope || tab.url == HOME_TAB_URL) "All Games (Global)" else tab.title.ifBlank { pb?.title ?: "Arcade Game" }
        viewModelScope.launch {
            val memory = AiLearningMemory(
                gameKey = key,
                gameTitle = title,
                memoryType = memoryType.name,
                insight = trimmed.take(400),
                confidence = if (pinned) 95L else 85L,
                reinforcedCount = 1L,
                pinned = pinned
            )
            repository.addLearningMemory(currentUserId, memory)
                .onSuccess {
                    _uiState.update { it.copy(statusBanner = "Saved AI Learning Memory for $title!") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusBanner = "Could not save memory: ${err.localizedMessage}") }
                }
        }
    }

    fun toggleMemoryPinned(memory: AiLearningMemory) {
        if (memory.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleLearningMemoryPinned(currentUserId, memory.id, !memory.pinned)
        }
    }

    fun reinforceMemory(memory: AiLearningMemory) {
        if (memory.id.isBlank()) return
        viewModelScope.launch {
            repository.reinforceLearningMemory(currentUserId, memory)
        }
    }

    fun deleteMemory(memory: AiLearningMemory) {
        if (memory.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteLearningMemory(currentUserId, memory.id)
        }
    }

    fun relevantMemoriesForUrl(url: String, limit: Int = 8): List<AiLearningMemory> {
        val all = (learningMemoriesState.value as? DataUiState.Success)?.data.orEmpty()
        if (all.isEmpty()) return emptyList()
        val key = normalizeGameKey(url)
        return all.filter { mem ->
            mem.gameKey == "global" ||
                mem.gameKey.equals(key, ignoreCase = true) ||
                url.contains(mem.gameKey, ignoreCase = true) ||
                mem.pinned
        }.take(limit)
    }

    private fun normalizeGameKey(url: String): String {
        if (url.isBlank() || url == HOME_TAB_URL) return "global"
        return if (url.startsWith("file:///")) {
            url.substringAfterLast('/').take(120).ifBlank { "global" }
        } else {
            val uri = runCatching { android.net.Uri.parse(url) }.getOrNull()
            val host = uri?.host.orEmpty()
            val path = uri?.path.orEmpty().trimEnd('/')
            "$host$path".take(180).ifBlank { url.take(180) }
        }
    }

    private suspend fun persistLearningMemories(
        gameKey: String,
        gameTitle: String,
        drafts: List<LearningMemoryDraft>,
        pinned: Boolean = false
    ) {
        val existing = (learningMemoriesState.value as? DataUiState.Success)?.data.orEmpty()
        drafts.forEach { draft ->
            val match = existing.firstOrNull { mem ->
                (mem.gameKey.equals(gameKey, ignoreCase = true) || mem.gameKey == "global") &&
                    (mem.insight.equals(draft.insight, ignoreCase = true) ||
                        mem.insight.contains(draft.insight.take(36), ignoreCase = true) ||
                        draft.insight.contains(mem.insight.take(36), ignoreCase = true))
            }
            if (match != null && match.id.isNotBlank()) {
                repository.reinforceLearningMemory(
                    userId = currentUserId,
                    memory = match,
                    boostedConfidence = maxOf(match.confidence, draft.confidence)
                )
            } else {
                repository.addLearningMemory(
                    userId = currentUserId,
                    memory = AiLearningMemory(
                        gameKey = gameKey,
                        gameTitle = gameTitle.take(100),
                        memoryType = draft.memoryType.name,
                        insight = draft.insight,
                        confidence = draft.confidence,
                        reinforcedCount = 1L,
                        pinned = pinned
                    )
                )
            }
        }
    }

    // --- Neo Core EcoSystem & Friends/Family Sharing ---

    fun publishPlaybookToEcosystem(playbook: Playbook, rules: List<PlaybookRule>, authorTag: String) {
        viewModelScope.launch {
            val tier = when {
                _performanceTelemetry.value.overdriveEnabled -> "OVERDRIVE"
                _performanceTelemetry.value.autoLearnUpgradesCount > 0 -> "AUTO_LEARNED"
                else -> "NEOCORE"
            }
            val safeTag = authorTag.trim().ifBlank { "Pilot-${currentUserId.take(5)}" }.take(40)
            repository.publishToEcosystem(
                userId = currentUserId,
                authorTag = safeTag,
                playbook = playbook,
                rules = rules,
                aiTier = tier
            ).onSuccess {
                _uiState.update {
                    it.copy(statusBanner = "Published '${playbook.title}' to Neo Core EcoSystem!")
                }
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.INFO,
                    subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                    message = "Saved '${playbook.title}' to Sovereign Hub ($tier)"
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusBanner = "Publish failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun importEcosystemPlaybook(entry: EcosystemPlaybook, launchImmediately: Boolean) {
        viewModelScope.launch {
            val pb = Playbook(
                title = entry.title,
                urlPattern = entry.urlPattern,
                genre = entry.genre,
                sourceMode = PlaybookSourceMode.HYBRID.name,
                winCondition = entry.winCondition,
                strategySummary = entry.strategySummary,
                controlsSummary = entry.controlsSummary
            )
            val rules = entry.decodeRules()
            repository.createPlaybookWithRules(currentUserId, pb, rules)
                .onSuccess { newId ->
                    selectPlaybook(newId)
                    if (entry.id.isNotBlank()) {
                        repository.incrementEcosystemImport(entry.id)
                    }
                    _uiState.update {
                        it.copy(statusBanner = "Imported '${entry.title}' (${rules.size} rules) from Neo Core!")
                    }
                    if (launchImmediately && entry.urlPattern.isNotBlank() && entry.urlPattern != HOME_TAB_URL) {
                        loadUrlInActiveTab(entry.urlPattern, titleHint = entry.title)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusBanner = "Import failed: ${err.localizedMessage}") }
                }
        }
    }

    fun upvoteEcosystemPlaybook(entry: EcosystemPlaybook) {
        if (entry.id.isBlank()) return
        viewModelScope.launch {
            repository.upvoteEcosystemPlaybook(entry.id)
        }
    }

    fun deleteEcosystemPlaybook(entry: EcosystemPlaybook) {
        if (entry.id.isBlank() || entry.authorUid != currentUserId) return
        viewModelScope.launch {
            repository.deleteEcosystemPlaybook(currentUserId, entry.id)
        }
    }

    fun importFriendShareCode(rawCode: String) {
        val decoded = ShareAndEcosystemHelper.decodeShareCode(rawCode)
        if (decoded == null) {
            _uiState.update { it.copy(statusBanner = "Invalid Neo Core Share Code (expected NEOCORE1:...).") }
            return
        }
        val (pb, rules) = decoded
        viewModelScope.launch {
            repository.createPlaybookWithRules(currentUserId, pb, rules)
                .onSuccess { newId ->
                    selectPlaybook(newId)
                    _uiState.update {
                        it.copy(statusBanner = "Imported friend's playbook '${pb.title}' (${rules.size} rules)!")
                    }
                    if (pb.urlPattern.isNotBlank() && pb.urlPattern != HOME_TAB_URL) {
                        loadUrlInActiveTab(pb.urlPattern, titleHint = pb.title)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusBanner = "Friend import failed: ${err.localizedMessage}") }
                }
        }
    }

    fun convertAppToAppleIphone(
        context: Context,
        target: IosExportTarget,
        includeApiKeys: Boolean = false
    ) {
        if (_iosPortState.value is IosPortUiState.Converting) return
        viewModelScope.launch {
            _iosPortState.value = IosPortUiState.Converting
            try {
                val playbooks = (playbooksState.value as? DataUiState.Success)?.data.orEmpty()
                val bookmarks = (bookmarksState.value as? DataUiState.Success)?.data.orEmpty()
                val memories = (learningMemoriesState.value as? DataUiState.Success)?.data.orEmpty()
                val safeWatch = (safeWatchSitesState.value as? DataUiState.Success)?.data.orEmpty()
                val groupedRules = withContext(Dispatchers.IO) {
                    repository.getRulesGroupedByPlaybook(currentUserId)
                }
                val snapshot = IosConversionSnapshot(
                    pilotHandle = pilotHandle.value,
                    aiRouterConfig = aiEngine.config.value,
                    privacyConfig = _privacyConfig.value,
                    playbooks = playbooks,
                    rulesByPlaybookId = groupedRules,
                    bookmarks = bookmarks,
                    safeWatchSites = safeWatch,
                    learningMemories = memories,
                    includeApiKeys = includeApiKeys
                )
                val bundle = withContext(Dispatchers.IO) {
                    IosPortConverter.generateBundle(context, snapshot, target)
                }
                _iosPortState.value = IosPortUiState.Ready(bundle)
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.INFO,
                    subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                    message = "Converted app for Apple iPhone (${bundle.fileName}, ${bundle.fileCount} files)"
                )
                _uiState.update {
                    it.copy(statusBanner = "Apple iPhone port ready: ${bundle.fileName}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to convert app for Apple iPhone."
                _iosPortState.value = IosPortUiState.Error(msg)
                logDiagnosticEvent(
                    severity = DiagnosticSeverity.ERROR,
                    subsystem = DiagnosticSubsystem.LOCAL_VAULT,
                    message = "Apple iPhone export error: $msg"
                )
            }
        }
    }

    fun clearIosPortState() {
        _iosPortState.value = IosPortUiState.Idle
    }

    private fun recordExperience(entry: String) {
        if (experienceBuffer.size >= 24) {
            experienceBuffer.removeFirst()
        }
        experienceBuffer.addLast(entry.take(180))
    }

    private fun logDiagnosticEvent(
        severity: DiagnosticSeverity,
        subsystem: DiagnosticSubsystem,
        message: String,
        remediationAction: String? = null
    ) {
        val event = DiagnosticEvent(
            severity = severity,
            subsystem = subsystem,
            message = message,
            remediationAction = remediationAction
        )
        _diagnosticsReport.update { report ->
            val updatedEvents = (listOf(event) + report.events).take(60)
            report.copy(
                events = updatedEvents,
                healCount = if (severity == DiagnosticSeverity.HEALED) report.healCount + 1 else report.healCount
            )
        }
    }

    fun startAutoPilot() {
        val tab = _uiState.value.activeTab
        if (tab.url == HOME_TAB_URL) {
            _uiState.update {
                it.copy(statusBanner = "Open a game page first before launching Auto-Pilot!")
            }
            return
        }
        autoPilotJob?.cancel()
        _uiState.update {
            it.copy(
                overlayerMode = OverlayerMode.AUTO_PILOT,
                autoPilotError = null,
                coPlayerThought = "Auto-Pilot ENGAGED! Initializing Vision & Telemetry..."
            )
        }

        // Record Auto-Pilot run in the local Room vault if a playbook is selected
        val activePb = currentSelectedPlaybook()
        if (activePb != null && activePb.id.isNotBlank()) {
            viewModelScope.launch {
                repository.recordAutoPilotRun(
                    userId = currentUserId,
                    playbookId = activePb.id,
                    newWinsCount = activePb.autoPilotWins,
                    newRunsCount = activePb.autoPilotRuns + 1L
                )
            }
        }

        autoPilotJob = viewModelScope.launch {
            var tick = 0
            var lastTelemetrySignature = ""
            var stagnantTickCount = 0
            var consecutiveAiFailures = 0
            var latencyAccumulator = 0L

            while (isActive && _uiState.value.overlayerMode == OverlayerMode.AUTO_PILOT) {
                val tickStartMs = System.currentTimeMillis()
                try {
                    val speed = _uiState.value.autoPilotSpeed
                    val overdrive = _performanceTelemetry.value.overdriveEnabled || speed == AutoPilotSpeed.OVERDRIVE
                    val privacy = _privacyConfig.value
                    val currentUrl = PrivacySecurityShield.sanitizeUrlForAi(_uiState.value.activeTab.url, privacy)
                    val rawTelemetryJson = webViewController.evaluateJsonProbe(WebBrowserScripts.TELEMETRY_PROBE_JS)
                    val safeTelemetryJson = PrivacySecurityShield.redactSensitiveText(rawTelemetryJson, privacy)
                    val activeRules = (activeRulesState.value as? DataUiState.Success)?.data.orEmpty()
                    val pb = currentSelectedPlaybook()

                    if (rawTelemetryJson.contains("\"telemetry\":{") && rawTelemetryJson == lastTelemetrySignature) {
                        stagnantTickCount++
                    } else {
                        lastTelemetrySignature = rawTelemetryJson
                        stagnantTickCount = 0
                    }

                    val autoHeal = _diagnosticsReport.value.autoHealEnabled
                    if (autoHeal && stagnantTickCount == 6) {
                        webViewController.dispatchTap(0.5f, 0.5f, aggressiveOverdrive = overdrive)
                        webViewController.dispatchKeyPress("Space")
                        recordExperience("Stalled frame at tick $tick -> injected unstick tap & Space")
                        logDiagnosticEvent(
                            severity = DiagnosticSeverity.HEALED,
                            subsystem = DiagnosticSubsystem.AUTOPILOT,
                            message = "Auto-Pilot frame stalled for 6 ticks",
                            remediationAction = "Injected center-tap & Space unstick nudge"
                        )
                        _uiState.update {
                            it.copy(coPlayerThought = "Self-Healing: Injected unstick nudge...")
                        }
                    } else if (autoHeal && stagnantTickCount >= 10) {
                        webViewController.evaluateJsonProbe(WebBrowserScripts.UNDER_CODE_SCAN_JS)
                        stagnantTickCount = 0
                        logDiagnosticEvent(
                            severity = DiagnosticSeverity.HEALED,
                            subsystem = DiagnosticSubsystem.AUTOPILOT,
                            message = "Persistent game stall detected at 10 ticks",
                            remediationAction = "Refreshed DOM under-code targets & reset loop"
                        )
                    }

                    val fastDecision = TacticalTelemetryPlanner.deriveDecision(
                        telemetryJson = rawTelemetryJson,
                        activeRules = activeRules,
                        moveCount = _uiState.value.autoPilotMovesCount
                    )
                    val shouldCallOllamaVision = (fastDecision == null) || (tick % speed.visionCadenceTicks == 0)

                    val decision = if (shouldCallOllamaVision) {
                        val bitmap = webViewController.captureScaledBitmap(
                            maxWidth = if (overdrive) 360 else 480
                        )
                        val recalledMemories = relevantMemoriesForUrl(_uiState.value.activeTab.url)
                        try {
                            aiEngine.decideNextAutoPilotMove(
                                screenshot = bitmap,
                                pageUrl = currentUrl,
                                domTelemetry = safeTelemetryJson,
                                activePlaybook = pb,
                                activeRules = activeRules,
                                overdriveFastVision = overdrive,
                                memories = recalledMemories
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (fastDecision != null) {
                                Log.w(TAG, "Ollama vision tick failed; using local telemetry", e)
                                logDiagnosticEvent(
                                    severity = DiagnosticSeverity.HEALED,
                                    subsystem = DiagnosticSubsystem.AI_LOGIC,
                                    message = "Vision tick fallback: ${e.localizedMessage}",
                                    remediationAction = "Continued seamlessly via local HUD telemetry"
                                )
                                fastDecision.copy(
                                    reasoning = "${fastDecision.reasoning} (Telemetry fallback)"
                                )
                            } else {
                                throw e
                            }
                        }
                    } else {
                        fastDecision
                    }

                    executeDecisionOnWebView(decision, aggressiveOverdrive = overdrive)
                    consecutiveAiFailures = 0

                    val tickElapsed = (System.currentTimeMillis() - tickStartMs).coerceAtLeast(1L)
                    latencyAccumulator += tickElapsed
                    val totalTicks = tick + 1
                    val avgLatency = latencyAccumulator / totalTicks
                    val effectiveHz = 1000f / (speed.intervalMs + avgLatency).coerceAtLeast(100L).toFloat()

                    if (tick % 3 == 0) {
                        recordExperience("t=$tick [${decision.engineSource}] ${decision.actionType}@(${"%.2f".format(decision.targetX)},${"%.2f".format(decision.targetY)}): ${decision.reasoning}")
                    }

                    val nextProgress = (_performanceTelemetry.value.autoLearnCycleProgress + 1)
                    _performanceTelemetry.update {
                        it.copy(
                            tickRateHz = effectiveHz,
                            avgLatencyMs = avgLatency,
                            totalAutoPilotFrames = it.totalAutoPilotFrames + 1,
                            autoLearnCycleProgress = nextProgress
                        )
                    }

                    if (_performanceTelemetry.value.autoLearnEnabled &&
                        nextProgress >= _performanceTelemetry.value.autoLearnCycleTarget
                    ) {
                        _performanceTelemetry.update { it.copy(autoLearnCycleProgress = 0) }
                        triggerAutoLearnAndUpgrade(autoTriggered = true)
                    }

                    _uiState.update { s ->
                        s.copy(
                            visionBoxes = if (decision.boxes.isNotEmpty()) decision.boxes else s.visionBoxes,
                            lastActionPulse = VisionActionPulse(
                                x = decision.targetX,
                                y = decision.targetY,
                                actionLabel = decision.actionType.name,
                                keyCode = decision.keyCode
                            ),
                            coPlayerThought = "[${decision.engineSource}] ${decision.reasoning}",
                            autoPilotMovesCount = s.autoPilotMovesCount + 1,
                            autoPilotError = null
                        )
                    }
                    tick++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    consecutiveAiFailures++
                    Log.e(TAG, "Auto-Pilot loop error ($consecutiveAiFailures)", e)
                    recordExperience("t=$tick ERROR #$consecutiveAiFailures: ${e.localizedMessage}")
                    logDiagnosticEvent(
                        severity = DiagnosticSeverity.WARN,
                        subsystem = DiagnosticSubsystem.AI_LOGIC,
                        message = "Auto-Pilot tick error (#$consecutiveAiFailures): ${e.localizedMessage ?: "Unknown"}"
                    )
                    val autoHeal = _diagnosticsReport.value.autoHealEnabled
                    if (autoHeal && consecutiveAiFailures >= 3) {
                        logDiagnosticEvent(
                            severity = DiagnosticSeverity.HEALED,
                            subsystem = DiagnosticSubsystem.AI_LOGIC,
                            message = "Repeated AI failures ($consecutiveAiFailures) detected",
                            remediationAction = "Applied 3.5s adaptive backoff & cleared transient state"
                        )
                        consecutiveAiFailures = 0
                        _uiState.update {
                            it.copy(
                                autoPilotError = null,
                                coPlayerThought = "Self-Healing: Cooling down AI pipeline for 3.5s..."
                            )
                        }
                        delay(3500L)
                    } else {
                        _uiState.update {
                            it.copy(
                                autoPilotError = e.localizedMessage ?: "Auto-Pilot AI error",
                                coPlayerThought = "Auto-Pilot retrying after error: ${e.localizedMessage}"
                            )
                        }
                        delay(2000L)
                    }
                }

                val interval = _uiState.value.autoPilotSpeed.intervalMs
                delay(interval)
            }
        }
    }

    fun stopAutoPilot() {
        autoPilotJob?.cancel()
        autoPilotJob = null
        _performanceTelemetry.update { it.copy(tickRateHz = 0f) }
        _uiState.update {
            if (it.overlayerMode == OverlayerMode.AUTO_PILOT) {
                it.copy(
                    overlayerMode = OverlayerMode.WATCH,
                    coPlayerThought = "Auto-Pilot stopped. Back in Watch Mode."
                )
            } else {
                it
            }
        }
    }

    private fun currentSelectedPlaybook(): Playbook? {
        val id = _uiState.value.selectedPlaybookId ?: return null
        return (playbooksState.value as? DataUiState.Success)?.data?.firstOrNull { it.id == id }
    }

    private suspend fun executeDecisionOnWebView(
        decision: AutoPilotStepDecision,
        aggressiveOverdrive: Boolean
    ) {
        when (decision.actionType) {
            RuleActionType.TAP -> webViewController.dispatchTap(decision.targetX, decision.targetY, aggressiveOverdrive)
            RuleActionType.HOLD_LEFT -> webViewController.dispatchTap(0.22f, 0.88f, aggressiveOverdrive)
            RuleActionType.HOLD_RIGHT -> webViewController.dispatchTap(0.78f, 0.88f, aggressiveOverdrive)
            RuleActionType.SWIPE_LEFT -> webViewController.dispatchSwipe(0.7f, 0.5f, 0.25f, 0.5f, aggressiveOverdrive)
            RuleActionType.SWIPE_RIGHT -> webViewController.dispatchSwipe(0.3f, 0.5f, 0.75f, 0.5f, aggressiveOverdrive)
            RuleActionType.SWIPE_UP -> webViewController.dispatchSwipe(0.5f, 0.7f, 0.5f, 0.25f, aggressiveOverdrive)
            RuleActionType.SWIPE_DOWN -> webViewController.dispatchSwipe(0.5f, 0.3f, 0.5f, 0.75f, aggressiveOverdrive)
            RuleActionType.KEY_PRESS -> webViewController.dispatchKeyPress(decision.keyCode ?: "Space")
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoPilotJob?.cancel()
    }
}
