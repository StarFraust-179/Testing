package com.example.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.OverlayerMode
import com.example.security.PrivacySecurityShield
import com.example.share.ShareAndEcosystemHelper
import com.example.ui.components.ArcadeHubContent
import com.example.ui.components.BrowserOmniboxBar
import com.example.ui.components.BrowserTabsSheet
import com.example.ui.components.CarefulWatchViewportStrip
import com.example.ui.components.CoPlayerControlDock
import com.example.ui.components.DiagnosticsSheet
import com.example.ui.components.NeoCoreEcosystemSheet
import com.example.ui.components.PlaybooksSheet
import com.example.ui.components.SafeWatchQuickSheetDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SiteCautionDialog
import com.example.ui.components.TeachModeDrawerPanel
import com.example.ui.components.UnderCodeScanSheet
import com.example.ui.components.VisionOverlayCanvas
import com.example.ui.theme.CyberEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.GamePilotViewModel
import com.example.viewmodel.HOME_TAB_URL
import com.example.viewmodel.ScanUiState
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserGameScreen(
    viewModel: GamePilotViewModel
) {
    val context = LocalContext.current

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val playbooksState by viewModel.playbooksState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val rulesState by viewModel.activeRulesState.collectAsStateWithLifecycle()
    val diagnosticsReport by viewModel.diagnosticsReport.collectAsStateWithLifecycle()
    val webViewGeneration by viewModel.webViewGeneration.collectAsStateWithLifecycle()
    val privacyConfig by viewModel.privacyConfig.collectAsStateWithLifecycle()
    val performanceTelemetry by viewModel.performanceTelemetry.collectAsStateWithLifecycle()
    val aiPatchState by viewModel.aiPatchState.collectAsStateWithLifecycle()
    val isAutoLearning by viewModel.isAutoLearning.collectAsStateWithLifecycle()
    val ecosystemState by viewModel.ecosystemPlaybooksState.collectAsStateWithLifecycle()
    val learningMemoriesState by viewModel.learningMemoriesState.collectAsStateWithLifecycle()
    val aiRouterConfig by viewModel.aiRouterConfig.collectAsStateWithLifecycle()
    val availableRouterModels by viewModel.availableRouterModels.collectAsStateWithLifecycle()
    val isFetchingRouterModels by viewModel.isFetchingRouterModels.collectAsStateWithLifecycle()
    val pilotHandle by viewModel.pilotHandle.collectAsStateWithLifecycle()
    val safeWatchSitesState by viewModel.safeWatchSitesState.collectAsStateWithLifecycle()
    val pendingSiteCaution by viewModel.pendingSiteCaution.collectAsStateWithLifecycle()
    val iosPortState by viewModel.iosPortState.collectAsStateWithLifecycle()

    val playbooks = (playbooksState as? DataUiState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? DataUiState.Success)?.data.orEmpty()
    val activeRules = (rulesState as? DataUiState.Success)?.data.orEmpty()
    val learningMemories = (learningMemoriesState as? DataUiState.Success)?.data.orEmpty()
    val safeWatchSites = (safeWatchSitesState as? DataUiState.Success)?.data.orEmpty()
    val activePlaybook = playbooks.firstOrNull { it.id == state.selectedPlaybookId }
    val activeSafeWatch = remember(state.activeTab.url, safeWatchSites) {
        PrivacySecurityShield.findMatchingSafeWatchSite(state.activeTab.url, safeWatchSites)
    }

    val latestPrivacyConfig by rememberUpdatedState(privacyConfig)
    val latestSafeWatchSites by rememberUpdatedState(safeWatchSites)
    val latestPageUrl by rememberUpdatedState(state.activeTab.url)

    var showPlaybooksSheet by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var settingsInitialTab by remember { mutableStateOf(0) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    var diagnosticsInitialTab by remember { mutableStateOf(0) }
    var showNeoCoreSheet by remember { mutableStateOf(false) }
    var showSafeWatchQuickDialog by remember { mutableStateOf(false) }

    val isHomePage = state.activeTab.url == HOME_TAB_URL

    // Auto-dismiss transient status banner
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(3200L)
            viewModel.clearStatusBanner()
        }
    }

    // System back handling for browser history and overlayer modes
    BackHandler(
        enabled = !isHomePage || state.overlayerMode != OverlayerMode.WATCH
    ) {
        when {
            state.overlayerMode != OverlayerMode.WATCH -> {
                viewModel.setOverlayerMode(OverlayerMode.WATCH)
            }
            state.canGoBack -> {
                viewModel.webViewController.goBack()
            }
            else -> {
                viewModel.loadUrlInActiveTab(HOME_TAB_URL, titleHint = "Arcade Hub", isBuiltIn = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BrowserOmniboxBar(
            addressText = state.addressInput,
            tabCount = state.tabs.size,
            pageProgress = state.pageProgress,
            canGoBack = state.canGoBack,
            canGoForward = state.canGoForward,
            isHomePage = isHomePage,
            healthStatus = diagnosticsReport.overallStatus,
            activeSafeWatchSite = activeSafeWatch,
            onAddressChange = viewModel::updateAddressInput,
            onSubmitUrl = viewModel::navigateToInputUrl,
            onGoBack = { viewModel.webViewController.goBack() },
            onGoForward = { viewModel.webViewController.goForward() },
            onReload = { viewModel.webViewController.reload() },
            onGoHome = {
                viewModel.loadUrlInActiveTab(HOME_TAB_URL, titleHint = "Arcade Hub", isBuiltIn = true)
            },
            onOpenTabs = { showTabsSheet = true },
            onBookmarkPage = viewModel::bookmarkCurrentPage,
            onOpenSafeWatchForPage = { showSafeWatchQuickDialog = true },
            onOpenNeoCore = { showNeoCoreSheet = true },
            onOpenDiagnostics = {
                diagnosticsInitialTab = 0
                showDiagnosticsSheet = true
                viewModel.runFullDiagnostics(includeAiPing = true)
            },
            onOpenSettings = {
                settingsInitialTab = 0
                showSettingsSheet = true
            }
        )

        if (!isHomePage) {
            CarefulWatchViewportStrip(
                activeUrl = state.activeTab.url,
                activeWatch = activeSafeWatch,
                onOpenQuickWatchDialog = { showSafeWatchQuickDialog = true }
            )
        }

        // Main Browser Viewport + Overlayer HUD
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (isHomePage) {
                ArcadeHubContent(
                    bookmarks = bookmarks,
                    playbooks = playbooks,
                    privacy = privacyConfig,
                    performance = performanceTelemetry,
                    aiRouterConfig = aiRouterConfig,
                    memoryCount = learningMemories.size,
                    onOpenGame = viewModel::openBuiltInGame,
                    onOpenUrl = { url, title -> viewModel.loadUrlInActiveTab(url, titleHint = title) },
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onSelectPlaybookAndLaunch = { pb ->
                        viewModel.selectPlaybook(pb.id)
                        viewModel.loadUrlInActiveTab(pb.urlPattern, titleHint = pb.title)
                    },
                    onOpenNeoCore = { showNeoCoreSheet = true },
                    onOpenPrivacyMax = {
                        diagnosticsInitialTab = 2
                        showDiagnosticsSheet = true
                    },
                    onOpenAiMemory = {
                        diagnosticsInitialTab = 3
                        showDiagnosticsSheet = true
                    },
                    onOpenAiAgentSettings = {
                        settingsInitialTab = 0
                        showSettingsSheet = true
                    },
                    onOpenIphonePort = {
                        settingsInitialTab = 2
                        showSettingsSheet = true
                    }
                )
            } else {
                val activeUrl = state.activeTab.url
                key(webViewGeneration) {
                    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
                    var lastLoadedUrl by remember { mutableStateOf(activeUrl) }

                    LaunchedEffect(privacyConfig, performanceTelemetry.overdriveEnabled, webViewInstance) {
                        if (webViewInstance != null) {
                            viewModel.webViewController.applySecurityAndPerformanceSettings(
                                privacy = privacyConfig,
                                aggressiveOverdrive = performanceTelemetry.overdriveEnabled
                            )
                        }
                    }

                    DisposableEffect(Unit) {
                        onDispose {
                            webViewInstance?.let { wv ->
                                viewModel.webViewController.detach(wv)
                                wv.destroy()
                            }
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.mediaPlaybackRequiresUserGesture = false

                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val reqUrl = request?.url?.toString()
                                        val blockedHost = PrivacySecurityShield.shouldBlockRequest(
                                            url = reqUrl,
                                            config = latestPrivacyConfig,
                                            pageUrl = latestPageUrl,
                                            safeWatchList = latestSafeWatchSites
                                        )
                                        if (blockedHost != null) {
                                            viewModel.recordTrackerBlocked(blockedHost)
                                            return PrivacySecurityShield.emptyBlockedResponse()
                                        }
                                        return super.shouldInterceptRequest(view, request)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val target = request?.url?.toString() ?: return false
                                        if (!PrivacySecurityShield.isSafeNavigationScheme(target)) {
                                            return true
                                        }
                                        if (viewModel.evaluateRedirectNavigation(target)) {
                                            return true
                                        }
                                        val upgraded = PrivacySecurityShield.enforceHttpsIfNeeded(
                                            url = target,
                                            config = latestPrivacyConfig,
                                            safeWatchList = latestSafeWatchSites
                                        )
                                        if (upgraded != target) {
                                            view?.loadUrl(upgraded)
                                            return true
                                        }
                                        return false
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        handler?.cancel()
                                        viewModel.onSslBlocked(error?.url ?: latestPageUrl)
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        if (!url.isNullOrBlank()) {
                                            lastLoadedUrl = url
                                            viewModel.onPageStarted(url)
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        if (view != null && !url.isNullOrBlank()) {
                                            lastLoadedUrl = url
                                            viewModel.onPageFinished(
                                                url = url,
                                                title = view.title.orEmpty(),
                                                canBack = view.canGoBack(),
                                                canForward = view.canGoForward()
                                            )
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            viewModel.onWebViewError(
                                                errorCode = error?.errorCode ?: -1,
                                                description = error?.description?.toString().orEmpty(),
                                                failingUrl = request.url?.toString().orEmpty()
                                            )
                                        }
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            viewModel.onWebViewRenderProcessGone()
                                            return true
                                        }
                                        return super.onRenderProcessGone(view, detail)
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        viewModel.onPageProgress(newProgress)
                                    }

                                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                        if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                            viewModel.onWebViewConsoleError(consoleMessage.message().orEmpty())
                                        }
                                        return super.onConsoleMessage(consoleMessage)
                                    }
                                }

                                viewModel.webViewController.attach(this)
                                viewModel.webViewController.applySecurityAndPerformanceSettings(
                                    privacy = privacyConfig,
                                    aggressiveOverdrive = performanceTelemetry.overdriveEnabled
                                )
                                webViewInstance = this
                                lastLoadedUrl = activeUrl
                                loadUrl(activeUrl)
                            }
                        },
                        update = { wv ->
                            viewModel.webViewController.attach(wv)
                            if (activeUrl != lastLoadedUrl && activeUrl != HOME_TAB_URL) {
                                lastLoadedUrl = activeUrl
                                wv.loadUrl(activeUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Holographic Web Page Overlayer HUD
                VisionOverlayCanvas(
                    overlayerMode = state.overlayerMode,
                    hudVisible = state.hudOverlayVisible,
                    visionBoxes = state.visionBoxes,
                    lastActionPulse = state.lastActionPulse,
                    pinnedTeachX = state.pinnedTeachX,
                    pinnedTeachY = state.pinnedTeachY,
                    coPlayerThought = state.coPlayerThought,
                    movesCount = state.autoPilotMovesCount,
                    onTeachTap = viewModel::onTeachOverlayTap,
                    onToggleHudVisibility = viewModel::toggleHudOverlayVisibility
                )
            }

            // Transient Status Toast Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = state.statusBanner != null || state.autoPilotError != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                val isErr = state.autoPilotError != null
                Surface(
                    color = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 6.dp
                ) {
                    Text(
                        text = state.autoPilotError ?: state.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else CyberEmerald,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Teach Mode Drawer (slides up cleanly above control dock)
        AnimatedVisibility(visible = state.overlayerMode == OverlayerMode.TEACH) {
            TeachModeDrawerPanel(
                pinnedX = state.pinnedTeachX,
                pinnedY = state.pinnedTeachY,
                activePlaybook = activePlaybook,
                rules = activeRules,
                isCompiling = state.teachCompiling,
                feedback = state.teachFeedback,
                onSaveManualRule = viewModel::saveManualTaughtRule,
                onCompileAiTeach = viewModel::compileNaturalLanguageTeach,
                onToggleRule = viewModel::toggleRuleEnabled,
                onDeleteRule = viewModel::deleteRule
            )
        }

        // Bottom Browser Co-Player Dock
        CoPlayerControlDock(
            overlayerMode = state.overlayerMode,
            autoPilotSpeed = state.autoPilotSpeed,
            performance = performanceTelemetry,
            memoryCount = learningMemories.size,
            isAutoLearning = isAutoLearning,
            activePlaybook = activePlaybook,
            isScanning = scanState is ScanUiState.Scanning,
            onSelectMode = viewModel::setOverlayerMode,
            onChangeSpeed = viewModel::setAutoPilotSpeed,
            onScanUnderCode = viewModel::scanCurrentPageUnderCode,
            onOpenPlaybooks = { showPlaybooksSheet = true },
            onTriggerAutoUpgrade = { viewModel.triggerAutoLearnAndUpgrade(autoTriggered = false) }
        )
    }

    // Under-Code & Vision Scanner Modal
    UnderCodeScanSheet(
        scanState = scanState,
        onDismiss = viewModel::dismissScanSheet,
        onSavePlaybook = viewModel::saveScannedPlaybook
    )

    // Saved Playbooks Sheet
    if (showPlaybooksSheet) {
        PlaybooksSheet(
            playbooks = playbooks,
            selectedPlaybookId = state.selectedPlaybookId,
            onDismiss = { showPlaybooksSheet = false },
            onSelectPlaybook = { pb ->
                viewModel.selectPlaybook(pb.id)
                if (pb.urlPattern.isNotBlank() && pb.urlPattern != HOME_TAB_URL) {
                    viewModel.loadUrlInActiveTab(pb.urlPattern, titleHint = pb.title)
                }
            },
            onDeletePlaybook = viewModel::deletePlaybook,
            onSharePlaybook = { pb ->
                val rulesToShare = if (pb.id == activePlaybook?.id) activeRules else emptyList()
                ShareAndEcosystemHelper.sharePlaybookWithFriendsAndFamily(context, pb, rulesToShare)
            },
            onPublishPlaybookToNeoCore = { pb ->
                val rulesToPub = if (pb.id == activePlaybook?.id) activeRules else emptyList()
                viewModel.publishPlaybookToEcosystem(pb, rulesToPub, pilotHandle)
                showPlaybooksSheet = false
                showNeoCoreSheet = true
            }
        )
    }

    // Browser Tabs Sheet
    if (showTabsSheet) {
        BrowserTabsSheet(
            tabs = state.tabs,
            activeTabIndex = state.activeTabIndex,
            onDismiss = { showTabsSheet = false },
            onSelectTab = viewModel::switchTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { viewModel.addNewTab() }
        )
    }

    // Neo Core Sovereign Share & P2P Hub Sheet
    if (showNeoCoreSheet) {
        NeoCoreEcosystemSheet(
            currentUserId = "local_pilot",
            defaultPilotHandle = pilotHandle,
            ecosystemState = ecosystemState,
            activePlaybook = activePlaybook,
            activeRules = activeRules,
            myPlaybooks = playbooks,
            onDismiss = { showNeoCoreSheet = false },
            onPublishPlaybook = viewModel::publishPlaybookToEcosystem,
            onImportEcosystemEntry = viewModel::importEcosystemPlaybook,
            onUpvoteEcosystemEntry = viewModel::upvoteEcosystemPlaybook,
            onDeleteEcosystemEntry = viewModel::deleteEcosystemPlaybook,
            onImportFriendCode = viewModel::importFriendShareCode,
            onOpenIphonePort = {
                settingsInitialTab = 2
                showSettingsSheet = true
            }
        )
    }

    // Command, AI Patch Center, Overdrive, Privacy Max & AI Learning Memory Sheet
    if (showDiagnosticsSheet) {
        DiagnosticsSheet(
            report = diagnosticsReport,
            performance = performanceTelemetry,
            privacy = privacyConfig,
            safeWatchSites = safeWatchSites,
            aiPatchState = aiPatchState,
            learningMemoriesState = learningMemoriesState,
            activeGameTitle = state.activeTab.title,
            activeGameUrl = state.activeTab.url,
            isAutoLearning = isAutoLearning,
            aiRouterConfig = aiRouterConfig,
            availableRouterModels = availableRouterModels,
            isFetchingRouterModels = isFetchingRouterModels,
            initialTab = diagnosticsInitialTab,
            onDismiss = { showDiagnosticsSheet = false },
            onRunFullCheck = { viewModel.runFullDiagnostics(includeAiPing = true) },
            onTriggerSelfHeal = viewModel::triggerManualSelfHeal,
            onSeedStarters = { viewModel.seedStarterContentIfNeeded(force = true) },
            onToggleAutoHeal = viewModel::toggleAutoHeal,
            onClearLog = viewModel::clearDiagnosticsLog,
            onToggleOverdrive = viewModel::setOverdrivePerformance,
            onToggleAutoLearn = viewModel::toggleAutoLearn,
            onTriggerAutoUpgrade = { viewModel.triggerAutoLearnAndUpgrade(autoTriggered = false) },
            onLoadProviderDraft = viewModel::loadProviderDraft,
            onSaveRouterConfig = viewModel::updateAiRouterConfig,
            onRefreshRouterModels = viewModel::refreshRouterModels,
            onAnalyzeErrorsForPatch = viewModel::analyzeErrorsAndGeneratePatch,
            onApplyAiPatch = viewModel::applyAiPatch,
            onDismissAiPatch = viewModel::dismissAiPatch,
            onUpdatePrivacy = viewModel::updatePrivacyConfig,
            onWipeBrowserFootprint = viewModel::wipeBrowserFootprint,
            onAddSafeWatchSite = viewModel::addWebsiteToSafeWatchList,
            onToggleSafeWatchSite = viewModel::toggleSafeWatchCarefulMode,
            onDeleteSafeWatchSite = viewModel::removeSiteFromSafeWatchList,
            onAddManualMemory = { type, insight, globalScope ->
                viewModel.addManualLearningMemory(type, insight, globalScope)
            },
            onToggleMemoryPinned = viewModel::toggleMemoryPinned,
            onReinforceMemory = viewModel::reinforceMemory,
            onDeleteMemory = viewModel::deleteMemory
        )
    }

    // Settings -> AI Agent Engine, System & Apple iPhone Port Sheet
    if (showSettingsSheet) {
        SettingsSheet(
            aiRouterConfig = aiRouterConfig,
            availableModels = availableRouterModels,
            isFetchingModels = isFetchingRouterModels,
            pilotHandle = pilotHandle,
            performance = performanceTelemetry,
            privacy = privacyConfig,
            autoHealEnabled = diagnosticsReport.autoHealEnabled,
            iosPortState = iosPortState,
            playbookCount = playbooks.size,
            bookmarkCount = bookmarks.size,
            safeWatchCount = safeWatchSites.size,
            memoryCount = learningMemories.size,
            initialTab = settingsInitialTab,
            onDismiss = { showSettingsSheet = false },
            onLoadProviderDraft = viewModel::loadProviderDraft,
            onSaveRouterConfig = viewModel::updateAiRouterConfig,
            onRefreshModels = viewModel::refreshRouterModels,
            onSavePilotHandle = { updated -> viewModel.updatePilotHandle(updated) },
            onToggleOverdrive = viewModel::setOverdrivePerformance,
            onToggleAutoLearn = viewModel::toggleAutoLearn,
            onToggleAutoHeal = viewModel::toggleAutoHeal,
            onOpenDiagnosticsCenter = { tabIdx ->
                diagnosticsInitialTab = tabIdx
                showDiagnosticsSheet = true
            },
            onConvertForIphone = { target, includeKeys ->
                viewModel.convertAppToAppleIphone(context, target, includeKeys)
            },
            onClearIosPort = viewModel::clearIosPortState
        )
    }

    // Website Caution Gate -> Add to It's OK List & Go On (Careful Watch)
    pendingSiteCaution?.let { caution ->
        SiteCautionDialog(
            caution = caution,
            onStaySafe = viewModel::dismissPendingSiteCaution,
            onApproveAndProceed = { carefulWatch, note ->
                viewModel.approvePendingSiteAndProceed(
                    carefulWatchEnabled = carefulWatch,
                    note = note
                )
            }
        )
    }

    // Quick It's OK List / Careful Watch Manager Dialog for Active Website
    if (showSafeWatchQuickDialog) {
        SafeWatchQuickSheetDialog(
            currentUrl = state.activeTab.url,
            existingEntry = activeSafeWatch,
            onDismiss = { showSafeWatchQuickDialog = false },
            onAddOrUpdate = { carefulWatch, note ->
                viewModel.addWebsiteToSafeWatchList(
                    urlOrDomain = state.activeTab.url,
                    carefulWatchEnabled = carefulWatch,
                    note = note
                )
            },
            onRemove = viewModel::removeSiteFromSafeWatchList,
            onOpenPrivacyManager = {
                diagnosticsInitialTab = 2
                showDiagnosticsSheet = true
            }
        )
    }
}
