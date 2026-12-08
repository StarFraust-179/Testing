package com.example.share

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.model.AiAgentProvider
import com.example.model.AiLearningMemory
import com.example.model.AiRouterConfig
import com.example.model.GameBookmark
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PrivacySecurityConfig
import com.example.model.SafeWatchSite
import com.example.security.PrivacySecurityShield
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class IosExportTarget(
    val title: String,
    val fileExt: String,
    val mimeType: String,
    val subtitle: String
) {
    IPHONE_SAFARI_APP(
        title = "Instant iPhone Web App (.html)",
        fileExt = "html",
        mimeType = "text/html",
        subtitle = "Runs directly on Apple iPhone Safari (zero Mac required). Open & tap Share -> Add to Home Screen."
    ),
    SWIFTUI_XCODE_ZIP(
        title = "Native SwiftUI Xcode Bundle (.zip)",
        fileExt = "zip",
        mimeType = "application/zip",
        subtitle = "Full Swift 5.9 / SwiftUI + WKWebView iOS 17+ source project with Careful Watch, AI Router & your Vault."
    )
}

data class IosConversionSnapshot(
    val pilotHandle: String,
    val aiRouterConfig: AiRouterConfig,
    val privacyConfig: PrivacySecurityConfig,
    val playbooks: List<Playbook>,
    val rulesByPlaybookId: Map<String, List<PlaybookRule>>,
    val bookmarks: List<GameBookmark>,
    val safeWatchSites: List<SafeWatchSite>,
    val learningMemories: List<AiLearningMemory>,
    val includeApiKeys: Boolean = false
)

data class IosGeneratedBundle(
    val target: IosExportTarget,
    val fileName: String,
    val mimeType: String,
    val fileCount: Int,
    val byteSize: Long,
    val generatedSummary: String,
    val previewFiles: List<String>,
    val exportedFilePath: String = ""
)

object IosPortConverter {

    private const val IOS_PROJECT_ROOT = "NeoArcadeDuoPlayer-iOS"

    fun generateBundle(
        context: Context,
        snapshot: IosConversionSnapshot,
        target: IosExportTarget
    ): IosGeneratedBundle {
        val exportDir = File(context.cacheDir, "ios_exports").apply { mkdirs() }
        return when (target) {
            IosExportTarget.IPHONE_SAFARI_APP -> {
                val html = buildIphoneSafariHtml(snapshot)
                val outFile = File(exportDir, "NeoArcadeDuoPlayer_iPhone.html")
                outFile.writeText(html, Charsets.UTF_8)
                IosGeneratedBundle(
                    target = target,
                    fileName = outFile.name,
                    mimeType = target.mimeType,
                    fileCount = 1,
                    byteSize = outFile.length(),
                    generatedSummary = "Converted ${snapshot.playbooks.size} playbooks, ${snapshot.safeWatchSites.size} It's OK sites & ${snapshot.aiRouterConfig.provider.shortLabel} router into an instant iPhone Safari Web App.",
                    previewFiles = listOf(outFile.name),
                    exportedFilePath = outFile.absolutePath
                )
            }

            IosExportTarget.SWIFTUI_XCODE_ZIP -> {
                val files = buildXcodeSwiftUiFiles(snapshot)
                val outFile = File(exportDir, "NeoArcadeDuoPlayer_iOS_SwiftUI.zip")
                val zipBytes = packageAsZipBytes(files)
                outFile.writeBytes(zipBytes)
                IosGeneratedBundle(
                    target = target,
                    fileName = outFile.name,
                    mimeType = target.mimeType,
                    fileCount = files.size,
                    byteSize = outFile.length(),
                    generatedSummary = "Generated ${files.size} SwiftUI/WKWebView files (${snapshot.safeWatchSites.size} Careful Watch hosts, ${snapshot.learningMemories.size} AI memories) ready for Xcode 15+ / iOS 17.",
                    previewFiles = files.keys.sorted(),
                    exportedFilePath = outFile.absolutePath
                )
            }
        }
    }

    fun shareExportedBundle(context: Context, bundle: IosGeneratedBundle) {
        val file = File(bundle.exportedFilePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = bundle.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "The Neo Arcade Duo-Player — Apple iPhone Port (${bundle.fileName})")
            putExtra(
                Intent.EXTRA_TEXT,
                if (bundle.target == IosExportTarget.IPHONE_SAFARI_APP) {
                    "Open ${bundle.fileName} in Safari on your Apple iPhone, then tap Share -> Add to Home Screen."
                } else {
                    "Unzip ${bundle.fileName} on macOS with Xcode 15+ (iOS 17+) to build the native SwiftUI + WKWebView iPhone app."
                }
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Send Apple iPhone Port"))
    }

    fun packageAsZipBytes(files: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            files.toSortedMap().forEach { (path, content) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    fun buildSovereignStateJson(snapshot: IosConversionSnapshot): String {
        val router = snapshot.aiRouterConfig
        val root = JSONObject().apply {
            put("appName", "The Neo Arcade Duo-Player")
            put("appCategory", "Browser Helper / User Aid")
            put("platformTarget", "Apple iOS 17+ (iPhone)")
            put("exportedAtMs", System.currentTimeMillis())
            put("pilotHandle", snapshot.pilotHandle)

            put(
                "aiRouter",
                JSONObject().apply {
                    put("provider", router.provider.name)
                    put("providerLabel", router.provider.displayName)
                    put("baseUrl", router.baseUrl)
                    put("primaryModel", router.primaryModel)
                    put("fastModel", router.fastModel)
                    put("fallbackTextModel", router.fallbackTextModel)
                    put("apiKey", if (snapshot.includeApiKeys) router.apiKey else "")
                    put("apiKeyRedacted", !snapshot.includeApiKeys && router.apiKey.isNotBlank())
                    put("autoFallbackToLocalEngine", router.autoFallbackToLocalEngine)
                }
            )

            put(
                "privacyMax",
                JSONObject().apply {
                    put("trackerBlockerEnabled", snapshot.privacyConfig.trackerBlockerEnabled)
                    put("httpsOnlyUpgrade", snapshot.privacyConfig.httpsOnlyUpgrade)
                    put("zeroFootprintSandbox", snapshot.privacyConfig.zeroFootprintSandbox)
                    put("redactAiPayloads", snapshot.privacyConfig.redactAiPayloads)
                }
            )

            put(
                "itsOkList",
                JSONArray().apply {
                    snapshot.safeWatchSites.forEach { site ->
                        put(
                            JSONObject().apply {
                                put("host", site.host)
                                put("sampleUrl", site.sampleUrl)
                                put("carefulWatchEnabled", site.carefulWatchEnabled)
                                put("reasonNote", site.reasonNote)
                            }
                        )
                    }
                }
            )

            put(
                "playbooks",
                JSONArray().apply {
                    snapshot.playbooks.forEach { pb ->
                        val rules = snapshot.rulesByPlaybookId[pb.id].orEmpty()
                        put(
                            JSONObject().apply {
                                put("id", pb.id)
                                put("title", pb.title)
                                put("urlPattern", pb.urlPattern)
                                put("genre", pb.genre)
                                put("winCondition", pb.winCondition)
                                put("strategySummary", pb.strategySummary)
                                put("controlsSummary", pb.controlsSummary)
                                put(
                                    "rules",
                                    JSONArray().apply {
                                        rules.forEach { r ->
                                            put(
                                                JSONObject().apply {
                                                    put("label", r.label)
                                                    put("triggerCondition", r.triggerCondition)
                                                    put("actionType", r.actionType)
                                                    put("targetX", r.targetX)
                                                    put("targetY", r.targetY)
                                                    if (!r.keyCode.isNullOrBlank()) put("keyCode", r.keyCode)
                                                    put("priority", r.priority)
                                                    put("enabled", r.enabled)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )

            put(
                "bookmarks",
                JSONArray().apply {
                    snapshot.bookmarks.forEach { bm ->
                        put(
                            JSONObject().apply {
                                put("title", bm.title)
                                put("url", bm.url)
                                put("category", bm.category)
                            }
                        )
                    }
                }
            )

            put(
                "learningMemories",
                JSONArray().apply {
                    snapshot.learningMemories.take(40).forEach { mem ->
                        put(
                            JSONObject().apply {
                                put("gameTitle", mem.gameTitle)
                                put("memoryType", mem.memoryType)
                                put("insight", mem.insight)
                                put("confidence", mem.confidence)
                                put("pinned", mem.pinned)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    fun buildXcodeSwiftUiFiles(snapshot: IosConversionSnapshot): Map<String, String> {
        val stateJson = buildSovereignStateJson(snapshot)
        val atsHosts = snapshot.safeWatchSites
            .mapNotNull { PrivacySecurityShield.extractHost(it.host).takeIf(String::isNotBlank) }
            .distinct()

        return linkedMapOf(
            "$IOS_PROJECT_ROOT/Package.swift" to buildPackageSwift(),
            "$IOS_PROJECT_ROOT/Info.plist" to buildInfoPlist(atsHosts),
            "$IOS_PROJECT_ROOT/README_IOS_BUILD.md" to buildReadmeMarkdown(snapshot),
            "$IOS_PROJECT_ROOT/Resources/SovereignStateBackup.json" to stateJson,
            "$IOS_PROJECT_ROOT/Sources/NeoArcadeDuoApp.swift" to buildAppEntrySwift(),
            "$IOS_PROJECT_ROOT/Sources/Models/SovereignModels.swift" to buildModelsSwift(snapshot),
            "$IOS_PROJECT_ROOT/Sources/Security/PrivacySecurityShield.swift" to buildSecurityShieldSwift(),
            "$IOS_PROJECT_ROOT/Sources/AI/AiAgentRouter.swift" to buildAiRouterSwift(),
            "$IOS_PROJECT_ROOT/Sources/Browser/WebHelperView.swift" to buildWebHelperViewSwift(),
            "$IOS_PROJECT_ROOT/Sources/UI/ContentView.swift" to buildContentViewSwift()
        )
    }

    private fun buildPackageSwift(): String = """
        // swift-tools-version: 5.9
        import PackageDescription

        let package = Package(
            name: "NeoArcadeDuoPlayer",
            platforms: [
                .iOS(.v17)
            ],
            products: [
                .library(
                    name: "NeoArcadeDuoPlayer",
                    targets: ["NeoArcadeDuoPlayer"]
                )
            ],
            targets: [
                .target(
                    name: "NeoArcadeDuoPlayer",
                    path: "Sources",
                    resources: [
                        .process("../Resources")
                    ]
                )
            ]
        )
    """.trimIndent() + "\n"

    private fun buildInfoPlist(httpSafeWatchHosts: List<String>): String {
        val exceptionDomainsXml = if (httpSafeWatchHosts.isEmpty()) {
            ""
        } else {
            val entries = httpSafeWatchHosts.joinToString("\n") { host ->
                val escaped = escapeXml(host)
                """
                    <key>$escaped</key>
                    <dict>
                        <key>NSIncludesSubdomains</key>
                        <true/>
                        <key>NSExceptionAllowsInsecureHTTPLoads</key>
                        <true/>
                    </dict>
                """.trimIndent().prependIndent("                ")
            }
            """
                <key>NSExceptionDomains</key>
                <dict>
        $entries
                </dict>
            """.trimIndent()
        }

        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
            <plist version="1.0">
            <dict>
                <key>CFBundleDisplayName</key>
                <string>Neo Arcade</string>
                <key>CFBundleIdentifier</key>
                <string>com.aistudio.neoarcade.duoplayer.ios</string>
                <key>LSApplicationCategoryType</key>
                <string>public.app-category.utilities</string>
                <key>NSLocalNetworkUsageDescription</key>
                <string>Allows connecting to self-hosted Local Ollama or LAN OpenAI-compatible AI agents.</string>
                <key>NSAppTransportSecurity</key>
                <dict>
                    <key>NSAllowsLocalNetworking</key>
                    <true/>
            $exceptionDomainsXml
                </dict>
            </dict>
            </plist>
        """.trimIndent() + "\n"
    }

    private fun buildReadmeMarkdown(snapshot: IosConversionSnapshot): String = """
        # The Neo Arcade Duo-Player — Apple iPhone (iOS 17+) Port

        Converted directly from your Android Sovereign Browser Helper (${snapshot.pilotHandle}).
        Classified as a **Browser Helper / User Aid** with zero Google, Microsoft, Firebase, or Cloud dependencies.

        ## Included From Your Android Vault
        - **AI Agent Engine**: `${snapshot.aiRouterConfig.provider.displayName}` (`${snapshot.aiRouterConfig.primaryModel}`)
        - **Playbooks**: ${snapshot.playbooks.size} exported
        - **It's OK List (Careful Watch)**: ${snapshot.safeWatchSites.size} websites
        - **AI Learning Memories**: ${snapshot.learningMemories.size} insights
        - **Bookmarks**: ${snapshot.bookmarks.size} links

        ## Option 1: Build Native iPhone App in Xcode (macOS)
        1. Create a new **Xcode -> iOS App (SwiftUI)** project targeting **iOS 17.0+**.
        2. Drag `Sources/` and `Resources/SovereignStateBackup.json` into your Xcode target.
        3. Merge `Info.plist` keys (`NSAppTransportSecurity` & `NSLocalNetworkUsageDescription`) so Local Ollama / LAN servers and Careful Watch sites work seamlessly.
        4. Connect your iPhone and press **Cmd + R** to install onto your iPhone!

        ## Option 2: Zero-Mac Instant Safari Web App
        Use the **Instant iPhone Web App (.html)** export mode inside the Android app and AirDrop/share it to Safari on your iPhone -> **Share -> Add to Home Screen**.
    """.trimIndent() + "\n"

    private fun buildAppEntrySwift(): String = """
        import SwiftUI

        @main
        struct NeoArcadeDuoApp: App {
            @StateObject private var store = SovereignHelperStore()

            var body: some Scene {
                WindowGroup {
                    ContentView()
                        .environmentObject(store)
                        .preferredColorScheme(.dark)
                }
            }
        }
    """.trimIndent() + "\n"

    private fun buildModelsSwift(snapshot: IosConversionSnapshot): String {
        val defaultProviderCase = when (snapshot.aiRouterConfig.provider) {
            AiAgentProvider.LOCAL_AUTONOMOUS -> ".localAutonomous"
            AiAgentProvider.OLLAMA_LOCAL -> ".ollamaLocal"
            AiAgentProvider.OPENROUTER -> ".openRouter"
            AiAgentProvider.GROQ -> ".groq"
            AiAgentProvider.CUSTOM_OPENAI -> ".customOpenAi"
        }

        return """
            import Foundation

            enum AiAgentProvider: String, Codable, CaseIterable, Identifiable {
                case localAutonomous = "LOCAL_AUTONOMOUS"
                case ollamaLocal = "OLLAMA_LOCAL"
                case openRouter = "OPENROUTER"
                case groq = "GROQ"
                case customOpenAi = "CUSTOM_OPENAI"

                var id: String { rawValue }

                var displayName: String {
                    switch self {
                    case .localAutonomous: return "On-Device Autonomous"
                    case .ollamaLocal: return "Local Ollama / Self-Hosted"
                    case .openRouter: return "OpenRouter (Open-Weights)"
                    case .groq: return "Groq (Open-Weights LPU)"
                    case .customOpenAi: return "Custom OpenAI-Compatible"
                    }
                }
            }

            struct AiRouterConfig: Codable {
                var provider: AiAgentProvider = $defaultProviderCase
                var baseUrl: String = "${escapeSwift(snapshot.aiRouterConfig.baseUrl)}"
                var primaryModel: String = "${escapeSwift(snapshot.aiRouterConfig.primaryModel)}"
                var fastModel: String = "${escapeSwift(snapshot.aiRouterConfig.fastModel)}"
                var fallbackTextModel: String = "${escapeSwift(snapshot.aiRouterConfig.fallbackTextModel)}"
                var apiKey: String = "${if (snapshot.includeApiKeys) escapeSwift(snapshot.aiRouterConfig.apiKey) else ""}"
                var autoFallbackToLocalEngine: Bool = ${snapshot.aiRouterConfig.autoFallbackToLocalEngine}
            }

            struct SafeWatchSite: Codable, Identifiable, Equatable {
                var id: String { host }
                var host: String
                var sampleUrl: String
                var carefulWatchEnabled: Bool = true
                var reasonNote: String = "It's OK List • Careful Watch active"
                var blockedThirdPartyCount: Int = 0
            }

            struct PendingSiteCaution: Identifiable {
                let id = UUID()
                let url: String
                let host: String
                let reason: String
                let isHttpDowngrade: Bool
            }

            struct PrivacySecurityConfig: Codable {
                var trackerBlockerEnabled: Bool = ${snapshot.privacyConfig.trackerBlockerEnabled}
                var httpsOnlyUpgrade: Bool = ${snapshot.privacyConfig.httpsOnlyUpgrade}
                var zeroFootprintSandbox: Bool = ${snapshot.privacyConfig.zeroFootprintSandbox}
                var redactAiPayloads: Bool = ${snapshot.privacyConfig.redactAiPayloads}
                var blockedTrackersCount: Int = 0
            }

            struct PlaybookRule: Codable, Identifiable {
                var id: String { label + actionType }
                let label: String
                let triggerCondition: String
                let actionType: String
                let targetX: Double
                let targetY: Double
                let keyCode: String?
                let priority: Int
                let enabled: Bool
            }

            struct Playbook: Codable, Identifiable {
                let id: String
                let title: String
                let urlPattern: String
                let genre: String
                let winCondition: String
                let strategySummary: String
                let controlsSummary: String
                let rules: [PlaybookRule]
            }

            struct SovereignStateBackup: Codable {
                let pilotHandle: String
                let aiRouter: AiRouterConfig
                let privacyMax: PrivacySecurityConfig
                let itsOkList: [SafeWatchSite]
                let playbooks: [Playbook]
            }

            @MainActor
            final class SovereignHelperStore: ObservableObject {
                @Published var addressInput: String = "https://example.org"
                @Published var activeUrl: URL? = URL(string: "https://example.org")
                @Published var pageTitle: String = "Browser Helper Ready"
                @Published var aiThought: String = "Sovereign User Aid loaded for Apple iPhone."
                @Published var aiRouter = AiRouterConfig()
                @Published var privacy = PrivacySecurityConfig()
                @Published var itsOkList: [SafeWatchSite] = []
                @Published var playbooks: [Playbook] = []
                @Published var pendingCaution: PendingSiteCaution? = nil

                private let storageKey = "neo_arcade_ios_safe_watch_v1"

                init() {
                    loadSeededBackup()
                    loadSavedWatchList()
                }

                func navigate(to raw: String, bypassCaution: Bool = false) {
                    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !trimmed.isEmpty else { return }
                    let candidate = trimmed.contains("://") ? trimmed : "https://\\(trimmed)"
                    if !bypassCaution, let caution = PrivacySecurityShield.evaluateNavigationCaution(
                        urlString: candidate,
                        config: privacy,
                        safeWatchList: itsOkList
                    ) {
                        pendingCaution = caution
                        return
                    }
                    let finalUrlString = PrivacySecurityShield.enforceHttpsIfNeeded(
                        urlString: candidate,
                        config: privacy,
                        safeWatchList: itsOkList
                    )
                    addressInput = finalUrlString
                    activeUrl = URL(string: finalUrlString)
                }

                func approvePendingAndProceed(carefulWatch: Bool, note: String) {
                    guard let caution = pendingCaution else { return }
                    pendingCaution = nil
                    upsertSafeWatch(
                        hostOrUrl: caution.host,
                        sampleUrl: caution.url,
                        carefulWatch: carefulWatch,
                        note: note.isEmpty ? "It's OK List • Careful Watch active" : note
                    )
                    navigate(to: caution.url, bypassCaution: true)
                }

                func upsertSafeWatch(hostOrUrl: String, sampleUrl: String, carefulWatch: Bool, note: String) {
                    let host = PrivacySecurityShield.extractHost(hostOrUrl)
                    guard !host.isEmpty else { return }
                    if let idx = itsOkList.firstIndex(where: { $0.host == host }) {
                        itsOkList[idx].carefulWatchEnabled = carefulWatch
                        itsOkList[idx].reasonNote = note
                    } else {
                        itsOkList.insert(
                            SafeWatchSite(host: host, sampleUrl: sampleUrl, carefulWatchEnabled: carefulWatch, reasonNote: note),
                            at: 0
                        )
                    }
                    persistWatchList()
                }

                func recordBlockedTracker(for pageUrl: String) {
                    privacy.blockedTrackersCount += 1
                    if let matched = PrivacySecurityShield.findMatchingSafeWatchSite(urlOrHost: pageUrl, safeWatchList: itsOkList),
                       matched.carefulWatchEnabled,
                       let idx = itsOkList.firstIndex(where: { $0.host == matched.host }) {
                        itsOkList[idx].blockedThirdPartyCount += 1
                    }
                }

                private func loadSeededBackup() {
                    guard let url = Bundle.main.url(forResource: "SovereignStateBackup", withExtension: "json"),
                          let data = try? Data(contentsOf: url),
                          let decoded = try? JSONDecoder().decode(SovereignStateBackup.self, from: data) else {
                        return
                    }
                    aiRouter = decoded.aiRouter
                    privacy = decoded.privacyMax
                    itsOkList = decoded.itsOkList
                    playbooks = decoded.playbooks
                }

                private func loadSavedWatchList() {
                    guard let data = UserDefaults.standard.data(forKey: storageKey),
                          let saved = try? JSONDecoder().decode([SafeWatchSite].self, from: data) else {
                        return
                    }
                    itsOkList = saved
                }

                private func persistWatchList() {
                    if let data = try? JSONEncoder().encode(itsOkList) {
                        UserDefaults.standard.set(data, forKey: storageKey)
                    }
                }
            }
        """.trimIndent() + "\n"
    }

    private fun buildSecurityShieldSwift(): String = """
        import Foundation

        enum PrivacySecurityShield {
            static let blockedTrackerSuffixes: [String] = [
                "doubleclick.net", "googlesyndication.com", "googleadservices.com",
                "google-analytics.com", "googletagmanager.com", "facebook.net",
                "connect.facebook.net", "scorecardresearch.com", "adnxs.com",
                "criteo.com", "taboola.com", "outbrain.com", "pubmatic.com",
                "mixpanel.com", "hotjar.com", "amplitude.com", "clarity.ms"
            ]

            static func extractHost(_ urlOrHost: String?) -> String {
                let raw = (urlOrHost ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
                guard !raw.isEmpty else { return "" }
                let candidate = raw.contains("://") ? raw : "https://\\(raw)"
                guard let host = URL(string: candidate)?.host?.lowercased() else { return "" }
                return host.hasPrefix("www.") ? String(host.dropFirst(4)) : host
            }

            static func findMatchingSafeWatchSite(urlOrHost: String?, safeWatchList: [SafeWatchSite]) -> SafeWatchSite? {
                let host = extractHost(urlOrHost)
                guard !host.isEmpty else { return nil }
                return safeWatchList.first { entry in
                    let saved = extractHost(entry.host)
                    return !saved.isEmpty && (host == saved || host.hasSuffix(".\\(saved)"))
                }
            }

            static func evaluateNavigationCaution(
                urlString: String,
                config: PrivacySecurityConfig,
                safeWatchList: [SafeWatchSite]
            ) -> PendingSiteCaution? {
                let host = extractHost(urlString)
                guard !host.isEmpty else { return nil }
                if findMatchingSafeWatchSite(urlOrHost: host, safeWatchList: safeWatchList) != nil {
                    return nil
                }
                if config.trackerBlockerEnabled,
                   let match = blockedTrackerSuffixes.first(where: { host == $0 || host.hasSuffix(".\\($0)") }) {
                    return PendingSiteCaution(
                        url: urlString,
                        host: host,
                        reason: "Flagged tracking domain (\\(match)). Add to It's OK List to proceed under Careful Watch.",
                        isHttpDowngrade: false
                    )
                }
                let isLocal = host == "localhost" || host == "127.0.0.1" || host.hasPrefix("192.168.")
                if urlString.lowercased().hasPrefix("http://") && !isLocal && config.httpsOnlyUpgrade {
                    return PendingSiteCaution(
                        url: urlString,
                        host: host,
                        reason: "Unencrypted HTTP site (\\(host)). Add to It's OK List to go on with Careful Watch.",
                        isHttpDowngrade: true
                    )
                }
                return nil
            }

            static func shouldBlockRequest(
                urlString: String?,
                config: PrivacySecurityConfig,
                pageUrl: String?,
                safeWatchList: [SafeWatchSite]
            ) -> String? {
                guard config.trackerBlockerEnabled, let urlString, !urlString.isEmpty else { return nil }
                let host = extractHost(urlString)
                guard !host.isEmpty else { return nil }
                if let reqWatch = findMatchingSafeWatchSite(urlOrHost: host, safeWatchList: safeWatchList),
                   !reqWatch.carefulWatchEnabled {
                    return nil
                }
                let pageWatch = findMatchingSafeWatchSite(urlOrHost: pageUrl, safeWatchList: safeWatchList)
                if let suffix = blockedTrackerSuffixes.first(where: { host == $0 || host.hasSuffix(".\\($0)") }) {
                    return (pageWatch == nil || pageWatch?.carefulWatchEnabled == true) ? suffix : nil
                }
                return nil
            }

            static func enforceHttpsIfNeeded(
                urlString: String,
                config: PrivacySecurityConfig,
                safeWatchList: [SafeWatchSite]
            ) -> String {
                guard config.httpsOnlyUpgrade else { return urlString }
                if urlString.lowercased().hasPrefix("http://") {
                    if findMatchingSafeWatchSite(urlOrHost: urlString, safeWatchList: safeWatchList) != nil {
                        return urlString
                    }
                    return "https://" + urlString.dropFirst(7)
                }
                return urlString
            }
        }
    """.trimIndent() + "\n"

    private fun buildAiRouterSwift(): String = """
        import Foundation

        enum AiAgentRouterClient {
            static func queryAssistant(
                config: AiRouterConfig,
                domSummary: String,
                pageUrl: String
            ) async -> String {
                if config.provider == .localAutonomous {
                    return "On-Device Autonomous: Page interactive elements ready at \\(pageUrl)."
                }

                let endpoint = config.provider == .ollamaLocal
                    ? config.baseUrl.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + "/api/chat"
                    : config.baseUrl.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + "/chat/completions"

                guard let url = URL(string: endpoint) else {
                    return "Invalid AI endpoint URL."
                }

                var request = URLRequest(url: url)
                request.httpMethod = "POST"
                request.setValue("application/json", forHTTPHeaderField: "Content-Type")
                if !config.apiKey.isEmpty {
                    request.setValue("Bearer \\(config.apiKey)", forHTTPHeaderField: "Authorization")
                }

                let payload: [String: Any] = [
                    "model": config.primaryModel,
                    "stream": false,
                    "messages": [
                        ["role": "system", "content": "You are a helpful iPhone browser assistant."],
                        ["role": "user", "content": "Analyze URL \\(pageUrl) with DOM clues: \\(domSummary.prefix(800))"]
                    ]
                ]
                request.httpBody = try? JSONSerialization.data(withJSONObject: payload)

                do {
                    let (data, _) = try await URLSession.shared.data(for: request)
                    if let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
                        if let choices = json["choices"] as? [[String: Any]],
                           let msg = choices.first?["message"] as? [String: Any],
                           let content = msg["content"] as? String {
                            return content
                        }
                        if let msg = json["message"] as? [String: Any],
                           let content = msg["content"] as? String {
                            return content
                        }
                    }
                    return String(data: data, encoding: .utf8) ?? "Empty response"
                } catch {
                    return config.autoFallbackToLocalEngine
                        ? "Local Autonomous Fallback active (\\(error.localizedDescription))"
                        : "AI Router Error: \\(error.localizedDescription)"
                }
            }
        }
    """.trimIndent() + "\n"

    private fun buildWebHelperViewSwift(): String = """
        import SwiftUI
        import WebKit

        struct WebHelperView: UIViewRepresentable {
            @ObservedObject var store: SovereignHelperStore

            func makeCoordinator() -> Coordinator {
                Coordinator(store: store)
            }

            func makeUIView(context: Context) -> WKWebView {
                let config = WKWebViewConfiguration()
                if store.privacy.zeroFootprintSandbox {
                    config.websiteDataStore = .nonPersistent()
                }
                let webView = WKWebView(frame: .zero, configuration: config)
                webView.navigationDelegate = context.coordinator
                webView.allowsBackForwardNavigationGestures = true
                if let url = store.activeUrl {
                    webView.load(URLRequest(url: url))
                }
                return webView
            }

            func updateUIView(_ uiView: WKWebView, context: Context) {
                guard let url = store.activeUrl, uiView.url != url else { return }
                uiView.load(URLRequest(url: url))
            }

            final class Coordinator: NSObject, WKNavigationDelegate {
                let store: SovereignHelperStore

                init(store: SovereignHelperStore) {
                    self.store = store
                }

                func webView(
                    _ webView: WKWebView,
                    decidePolicyFor navigationAction: WKNavigationAction,
                    decisionHandler: @escaping (WKNavigationActionPolicy) -> Void
                ) {
                    let target = navigationAction.request.url?.absoluteString ?? ""
                    if let _ = PrivacySecurityShield.shouldBlockRequest(
                        urlString: target,
                        config: store.privacy,
                        pageUrl: store.addressInput,
                        safeWatchList: store.itsOkList
                    ) {
                        Task { @MainActor in store.recordBlockedTracker(for: store.addressInput) }
                        decisionHandler(.cancel)
                        return
                    }
                    if navigationAction.targetFrame?.isMainFrame == true,
                       let caution = PrivacySecurityShield.evaluateNavigationCaution(
                           urlString: target,
                           config: store.privacy,
                           safeWatchList: store.itsOkList
                       ) {
                        Task { @MainActor in store.pendingCaution = caution }
                        decisionHandler(.cancel)
                        return
                    }
                    decisionHandler(.allow)
                }

                func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
                    Task { @MainActor in
                        store.pageTitle = webView.title ?? "Web Helper"
                    }
                }
            }
        }
    """.trimIndent() + "\n"

    private fun buildContentViewSwift(): String = """
        import SwiftUI

        struct ContentView: View {
            @EnvironmentObject var store: SovereignHelperStore
            @State private var showSettings = false
            @State private var showWatchList = false

            var body: some View {
                NavigationStack {
                    VStack(spacing: 0) {
                        HStack(spacing: 8) {
                            TextField("Enter URL...", text: ${'$'}store.addressInput)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.URL)
                                .autocorrectionDisabled()
                                .textInputAutocapitalization(.never)
                                .onSubmit { store.navigate(to: store.addressInput) }

                            Button("Go") { store.navigate(to: store.addressInput) }
                                .buttonStyle(.borderedProminent)

                            Button { showWatchList = true } label: {
                                Image(systemName: "eye.trianglebadge.exclamationmark")
                            }

                            Button { showSettings = true } label: {
                                Image(systemName: "gearshape.fill")
                            }
                        }
                        .padding(10)

                        if let match = PrivacySecurityShield.findMatchingSafeWatchSite(
                            urlOrHost: store.addressInput,
                            safeWatchList: store.itsOkList
                        ) {
                            HStack {
                                Text(match.carefulWatchEnabled
                                     ? "IT'S OK LIST • CAREFUL WATCH (\\(match.blockedThirdPartyCount) blocked)"
                                     : "IT'S OK LIST • WATCH PAUSED")
                                    .font(.caption2.bold())
                                    .foregroundStyle(.orange)
                                Spacer()
                                Button("Manage") { showWatchList = true }
                                    .font(.caption2.bold())
                            }
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(Color.orange.opacity(0.15))
                        }

                        WebHelperView(store: store)
                            .frame(maxWidth: .infinity, maxHeight: .infinity)

                        HStack {
                            Text(store.aiThought)
                                .font(.caption)
                                .lineLimit(1)
                            Spacer()
                            Button("Scan AI") {
                                Task {
                                    store.aiThought = await AiAgentRouterClient.queryAssistant(
                                        config: store.aiRouter,
                                        domSummary: store.pageTitle,
                                        pageUrl: store.addressInput
                                    )
                                }
                            }
                            .buttonStyle(.bordered)
                        }
                        .padding(10)
                        .background(.ultraThinMaterial)
                    }
                    .navigationTitle("Neo Arcade")
                    .navigationBarTitleDisplayMode(.inline)
                    .alert(item: ${'$'}store.pendingCaution) { caution in
                        Alert(
                            title: Text("Caution: \\(caution.host)"),
                            message: Text(caution.reason),
                            primaryButton: .default(Text("Add to It's OK List & Go On")) {
                                store.approvePendingAndProceed(carefulWatch: true, note: "")
                            },
                            secondaryButton: .cancel(Text("Stay Safe"))
                        )
                    }
                    .sheet(isPresented: ${'$'}showSettings) {
                        NavigationStack {
                            Form {
                                Section("Open AI Agent Router") {
                                    Picker("Engine", selection: ${'$'}store.aiRouter.provider) {
                                        ForEach(AiAgentProvider.allCases) { p in
                                            Text(p.displayName).tag(p)
                                        }
                                    }
                                    TextField("Base URL", text: ${'$'}store.aiRouter.baseUrl)
                                    TextField("Primary Model", text: ${'$'}store.aiRouter.primaryModel)
                                    SecureField("API Key", text: ${'$'}store.aiRouter.apiKey)
                                }
                                Section("Privacy & Security Max") {
                                    Toggle("Tracker Firewall", isOn: ${'$'}store.privacy.trackerBlockerEnabled)
                                    Toggle("HTTPS-Only Upgrade", isOn: ${'$'}store.privacy.httpsOnlyUpgrade)
                                    Toggle("Zero-Footprint Sandbox", isOn: ${'$'}store.privacy.zeroFootprintSandbox)
                                }
                            }
                            .navigationTitle("iPhone Settings")
                            .toolbar { Button("Done") { showSettings = false } }
                        }
                    }
                    .sheet(isPresented: ${'$'}showWatchList) {
                        NavigationStack {
                            List {
                                ForEach(${'$'}store.itsOkList) { ${'$'}site in
                                    Toggle(isOn: ${'$'}site.carefulWatchEnabled) {
                                        VStack(alignment: .leading) {
                                            Text(site.host).font(.headline)
                                            Text("Careful Watch: \\(site.blockedThirdPartyCount) blocked")
                                                .font(.caption)
                                        }
                                    }
                                }
                            }
                            .navigationTitle("It's OK List")
                            .toolbar { Button("Done") { showWatchList = false } }
                        }
                    }
                }
            }
        }
    """.trimIndent() + "\n"

    fun buildIphoneSafariHtml(snapshot: IosConversionSnapshot): String {
        val safeSeedJson = buildSovereignStateJson(snapshot).replace("</", "<\\/")
        val iconSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 180">
              <rect width="180" height="180" rx="38" fill="#070B14"/>
              <rect x="34" y="22" width="112" height="136" rx="16" fill="#131D36" stroke="#00E5FF" stroke-width="6"/>
              <rect x="48" y="42" width="84" height="52" rx="8" fill="#050811" stroke="#00E676" stroke-width="4"/>
              <circle cx="70" cy="118" r="10" fill="#FFB300"/>
              <circle cx="110" cy="114" r="6" fill="#00E5FF"/>
              <circle cx="122" cy="124" r="6" fill="#9C4DFF"/>
            </svg>
        """.trimIndent()
        val iconBase64 = Base64.encodeToString(iconSvg.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover" />
              <meta name="apple-mobile-web-app-capable" content="yes" />
              <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
              <meta name="apple-mobile-web-app-title" content="Neo Arcade" />
              <link rel="apple-touch-icon" href="data:image/svg+xml;base64,$iconBase64" />
              <title>The Neo Arcade Duo-Player • iPhone</title>
              <style>
                :root { --bg:#070B14; --card:#10182B; --cyan:#00E5FF; --emerald:#00E676; --amber:#FFB300; --text:#EBF3FF; --muted:#8FA4C8; }
                * { box-sizing:border-box; font-family:-apple-system,BlinkMacSystemFont,"SF Pro Text",sans-serif; }
                body { margin:0; background:var(--bg); color:var(--text); padding:env(safe-area-inset-top) 14px env(safe-area-inset-bottom) 14px; }
                header { display:flex; justify-content:space-between; align-items:center; padding:12px 0; }
                .badge { font-size:11px; font-weight:700; color:var(--emerald); border:1px solid var(--emerald); border-radius:999px; padding:4px 9px; }
                .card { background:var(--card); border:1px solid #223154; border-radius:16px; padding:14px; margin-bottom:12px; }
                .row { display:flex; gap:8px; align-items:center; flex-wrap:wrap; }
                input, select, button { border-radius:11px; border:1px solid #2A3C66; background:#0A1020; color:var(--text); padding:10px 12px; font-size:14px; }
                input, select { flex:1; min-width:140px; }
                button { font-weight:700; cursor:pointer; }
                button.primary { background:var(--cyan); color:#070B14; border:none; }
                button.amber { background:var(--amber); color:#1F1400; border:none; }
                .pill { font-size:12px; color:var(--amber); background:rgba(255,179,0,0.12); border:1px solid rgba(255,179,0,0.4); border-radius:10px; padding:8px 10px; margin-bottom:10px; }
                ul { list-style:none; padding:0; margin:8px 0 0 0; }
                li { display:flex; justify-content:space-between; align-items:center; padding:8px 0; border-bottom:1px solid #1C2845; gap:8px; }
                small { color:var(--muted); }
              </style>
            </head>
            <body>
              <header>
                <div>
                  <div style="font-weight:800;font-size:18px;color:var(--cyan);">THE NEO ARCADE</div>
                  <small>iPhone User Aid • Sovereign Safari App</small>
                </div>
                <span class="badge">APPLE iOS</span>
              </header>

              <div class="card">
                <div class="row">
                  <input id="urlInput" type="url" placeholder="Enter website URL (e.g. https://example.org)" />
                  <button class="primary" onclick="goUrl()">Go</button>
                </div>
                <div id="watchBanner" class="pill" style="display:none;margin-top:10px;"></div>
              </div>

              <div class="card">
                <div style="font-weight:700;color:var(--amber);margin-bottom:6px;">IT'S OK LIST (CAREFUL WATCH)</div>
                <div class="row">
                  <input id="watchHostInput" type="text" placeholder="Add website domain..." />
                  <button class="amber" onclick="addWatchHost()">Add</button>
                </div>
                <ul id="watchListEl"></ul>
              </div>

              <div class="card">
                <div style="font-weight:700;color:var(--cyan);margin-bottom:6px;">OPEN AI AGENT ROUTER</div>
                <small id="routerInfo"></small>
                <div class="row" style="margin-top:8px;">
                  <input id="aiPrompt" type="text" placeholder="Ask helper AI about current page..." />
                  <button class="primary" onclick="askAgent()">Run AI</button>
                </div>
                <div id="aiReply" style="margin-top:8px;font-size:13px;color:var(--emerald);"></div>
              </div>

              <div class="card">
                <div style="font-weight:700;color:var(--emerald);margin-bottom:6px;">EXPORTED PLAYBOOKS & BOOKMARKS</div>
                <ul id="playbookListEl"></ul>
              </div>

              <script id="sovereign-seed" type="application/json">$safeSeedJson</script>
              <script>
                const STORAGE_KEY = 'neo_arcade_iphone_state_v1';
                const seed = JSON.parse(document.getElementById('sovereign-seed').textContent);
                const state = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null') || seed;

                function saveState() { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); }
                function extractHost(u) {
                  try { return new URL(u.includes('://') ? u : 'https://' + u).hostname.replace(/^www\\./, '').toLowerCase(); }
                  catch { return u.trim().toLowerCase(); }
                }

                function findWatch(host) {
                  return (state.itsOkList || []).find(s => host === s.host || host.endsWith('.' + s.host));
                }

                function goUrl() {
                  const raw = document.getElementById('urlInput').value.trim();
                  if (!raw) return;
                  const target = raw.includes('://') ? raw : 'https://' + raw;
                  const host = extractHost(target);
                  const matched = findWatch(host);
                  const isHttp = target.toLowerCase().startsWith('http://');
                  if (isHttp && !matched) {
                    if (confirm('Unencrypted HTTP site (' + host + '). Add to It\\'s OK List & Go On with Careful Watch?')) {
                      state.itsOkList.unshift({ host, sampleUrl: target, carefulWatchEnabled: true, reasonNote: 'Approved on iPhone' });
                      saveState(); render();
                    } else { return; }
                  }
                  const banner = document.getElementById('watchBanner');
                  banner.style.display = 'block';
                  banner.textContent = matched
                    ? 'CAREFUL WATCH ACTIVE (' + host + ') • Opening cleanly'
                    : 'PRIVACY SHIELD ACTIVE (' + host + ')';
                  window.open(target, '_blank', 'noopener');
                }

                function addWatchHost() {
                  const v = document.getElementById('watchHostInput').value.trim();
                  if (!v) return;
                  const host = extractHost(v);
                  if (!findWatch(host)) {
                    state.itsOkList.unshift({ host, sampleUrl: 'https://' + host, carefulWatchEnabled: true, reasonNote: 'Added on iPhone' });
                    saveState(); render();
                  }
                  document.getElementById('watchHostInput').value = '';
                }

                function toggleWatch(idx) {
                  state.itsOkList[idx].carefulWatchEnabled = !state.itsOkList[idx].carefulWatchEnabled;
                  saveState(); render();
                }

                async function askAgent() {
                  const prompt = document.getElementById('aiPrompt').value.trim();
                  if (!prompt) return;
                  const out = document.getElementById('aiReply');
                  const r = state.aiRouter || {};
                  if (r.provider === 'LOCAL_AUTONOMOUS' || !r.baseUrl) {
                    out.textContent = 'On-Device Autonomous: Ready to assist with "' + prompt + '".';
                    return;
                  }
                  out.textContent = 'Contacting ' + r.providerLabel + '...';
                  try {
                    const isOllama = r.provider === 'OLLAMA_LOCAL';
                    const endpoint = r.baseUrl.replace(/\\/+$/, '') + (isOllama ? '/api/chat' : '/chat/completions');
                    const headers = { 'Content-Type': 'application/json' };
                    if (r.apiKey) headers['Authorization'] = 'Bearer ' + r.apiKey;
                    const res = await fetch(endpoint, {
                      method: 'POST', headers,
                      body: JSON.stringify({ model: r.primaryModel, stream: false, messages: [{ role: 'user', content: prompt }] })
                    });
                    const data = await res.json();
                    out.textContent = data.choices?.[0]?.message?.content || data.message?.content || JSON.stringify(data).slice(0, 240);
                  } catch (e) {
                    out.textContent = 'Local Autonomous Fallback: ' + e.message;
                  }
                }

                function render() {
                  const r = state.aiRouter || {};
                  document.getElementById('routerInfo').textContent = (r.providerLabel || 'On-Device') + ' • ' + (r.primaryModel || 'hud-dom-reflex-v2');
                  const wl = document.getElementById('watchListEl');
                  wl.innerHTML = '';
                  (state.itsOkList || []).forEach((s, i) => {
                    const li = document.createElement('li');
                    li.innerHTML = '<div><b>' + s.host + '</b><br><small>' + (s.carefulWatchEnabled ? 'Careful Watch ON' : 'Paused') + '</small></div>' +
                      '<button onclick="toggleWatch(' + i + ')">' + (s.carefulWatchEnabled ? 'ON' : 'OFF') + '</button>';
                    wl.appendChild(li);
                  });
                  const pl = document.getElementById('playbookListEl');
                  pl.innerHTML = '';
                  (state.playbooks || []).forEach(p => {
                    const li = document.createElement('li');
                    li.innerHTML = '<div><b>' + p.title + '</b><br><small>' + (p.strategySummary || p.urlPattern) + '</small></div>';
                    pl.appendChild(li);
                  });
                }
                render();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun escapeSwift(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
}
