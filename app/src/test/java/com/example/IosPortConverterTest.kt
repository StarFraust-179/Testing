package com.example

import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.model.AiAgentProvider
import com.example.model.AiLearningMemory
import com.example.model.AiRouterConfig
import com.example.model.GameBookmark
import com.example.model.LearningMemoryType
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PrivacySecurityConfig
import com.example.model.RuleActionType
import com.example.model.SafeWatchSite
import com.example.share.IosConversionSnapshot
import com.example.share.IosExportTarget
import com.example.share.IosPortConverter
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IosPortConverterTest {

    private fun sampleSnapshot(includeApiKeys: Boolean = false) = IosConversionSnapshot(
        pilotHandle = "NeoPilot-iOS",
        aiRouterConfig = AiRouterConfig(
            provider = AiAgentProvider.OPENROUTER,
            baseUrl = "https://openrouter.ai/api/v1",
            primaryModel = "qwen/qwen2.5-vl-72b-instruct",
            fastModel = "meta-llama/llama-3.3-70b-instruct:free",
            fallbackTextModel = "deepseek/deepseek-chat-v3-0324:free",
            apiKey = "secret-or-token-123",
            autoFallbackToLocalEngine = true
        ),
        privacyConfig = PrivacySecurityConfig(
            trackerBlockerEnabled = true,
            httpsOnlyUpgrade = true,
            zeroFootprintSandbox = true,
            redactAiPayloads = true
        ),
        playbooks = listOf(
            Playbook(
                id = "pb_1",
                title = "Helper Flow",
                urlPattern = "https://example.org/flow",
                genre = "Utility",
                winCondition = "Complete workflow",
                strategySummary = "Tap confirm button cleanly",
                controlsSummary = "Tap"
            )
        ),
        rulesByPlaybookId = mapOf(
            "pb_1" to listOf(
                PlaybookRule(
                    id = "r_1",
                    playbookId = "pb_1",
                    label = "Confirm Step",
                    triggerCondition = "Ready visible",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.5,
                    targetY = 0.8
                )
            )
        ),
        bookmarks = listOf(
            GameBookmark(id = "bm_1", title = "Example Portal", url = "https://example.org", category = "Web")
        ),
        safeWatchSites = listOf(
            SafeWatchSite(
                id = "sw_1",
                host = "legacy-portal.org",
                sampleUrl = "http://legacy-portal.org",
                carefulWatchEnabled = true,
                reasonNote = "Trusted legacy portal"
            )
        ),
        learningMemories = listOf(
            AiLearningMemory(
                id = "mem_1",
                gameTitle = "Helper Flow",
                memoryType = LearningMemoryType.CONTROL_MAPPING.name,
                insight = "Prefer high-contrast submit button",
                confidence = 90L,
                pinned = true
            )
        ),
        includeApiKeys = includeApiKeys
    )

    @Test
    fun `state json redacts api keys by default and preserves vault items`() {
        val redactedJson = JSONObject(IosPortConverter.buildSovereignStateJson(sampleSnapshot(includeApiKeys = false)))
        val routerObj = redactedJson.getJSONObject("aiRouter")
        assertEquals("", routerObj.getString("apiKey"))
        assertTrue(routerObj.getBoolean("apiKeyRedacted"))
        assertEquals("legacy-portal.org", redactedJson.getJSONArray("itsOkList").getJSONObject(0).getString("host"))
        assertEquals(1, redactedJson.getJSONArray("playbooks").length())
        assertEquals(1, redactedJson.getJSONArray("learningMemories").length())

        val unredactedJson = JSONObject(IosPortConverter.buildSovereignStateJson(sampleSnapshot(includeApiKeys = true)))
        assertEquals("secret-or-token-123", unredactedJson.getJSONObject("aiRouter").getString("apiKey"))
    }

    @Test
    fun `SwiftUI Xcode zip generator builds valid archive with ATS and Swift sources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = IosPortConverter.generateBundle(
            context = context,
            snapshot = sampleSnapshot(),
            target = IosExportTarget.SWIFTUI_XCODE_ZIP
        )

        assertEquals("NeoArcadeDuoPlayer_iOS_SwiftUI.zip", bundle.fileName)
        assertTrue(bundle.fileCount >= 10)
        val zipFile = File(bundle.exportedFilePath)
        assertTrue(zipFile.exists() && zipFile.length() > 1000L)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipFile.readBytes())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("NeoArcadeDuoPlayer-iOS/Package.swift"))
        assertTrue(entries.containsKey("NeoArcadeDuoPlayer-iOS/Sources/NeoArcadeDuoApp.swift"))
        assertTrue(entries.containsKey("NeoArcadeDuoPlayer-iOS/Sources/UI/ContentView.swift"))
        assertTrue(entries.containsKey("NeoArcadeDuoPlayer-iOS/Sources/Browser/WebHelperView.swift"))
        assertTrue(entries.containsKey("NeoArcadeDuoPlayer-iOS/Sources/Security/PrivacySecurityShield.swift"))

        val plist = entries["NeoArcadeDuoPlayer-iOS/Info.plist"].orEmpty()
        assertTrue(plist.contains("legacy-portal.org"))
        assertTrue(plist.contains("NSLocalNetworkUsageDescription"))

        val providerUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
        assertTrue(providerUri.toString().startsWith("content://"))
    }

    @Test
    fun `iPhone Safari Web App HTML port contains iOS home-screen meta and escaped seed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = IosPortConverter.generateBundle(
            context = context,
            snapshot = sampleSnapshot(),
            target = IosExportTarget.IPHONE_SAFARI_APP
        )

        assertEquals("NeoArcadeDuoPlayer_iPhone.html", bundle.fileName)
        val html = File(bundle.exportedFilePath).readText(Charsets.UTF_8)
        assertTrue(html.contains("apple-mobile-web-app-capable"))
        assertTrue(html.contains("apple-touch-icon"))
        assertTrue(html.contains("viewport-fit=cover"))
        assertTrue(html.contains("legacy-portal.org"))
        assertFalse(html.contains("</script><script>alert"))
    }
}
