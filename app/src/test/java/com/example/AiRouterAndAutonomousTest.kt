package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiCoPlayerEngine
import com.example.ai.LocalAutonomousEngine
import com.example.model.AiAgentProvider
import com.example.model.RuleActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiRouterAndAutonomousTest {

    @Test
    fun `router persists separate profiles per provider`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AiCoPlayerEngine(context)

        val orSaved = engine.updateConfig(
            provider = AiAgentProvider.OPENROUTER,
            baseUrl = "https://openrouter.ai/api/v1",
            primaryModel = "qwen/qwen2.5-vl-72b-instruct",
            fastModel = "meta-llama/llama-3.3-70b-instruct:free",
            fallbackTextModel = "deepseek/deepseek-chat-v3-0324:free",
            apiKey = "or-test-key",
            autoFallbackToLocalEngine = true
        )
        assertEquals(AiAgentProvider.OPENROUTER, orSaved.provider)
        assertEquals("or-test-key", orSaved.apiKey)

        val groqSaved = engine.updateConfig(
            provider = AiAgentProvider.GROQ,
            baseUrl = "https://api.groq.com/openai/v1",
            primaryModel = "meta-llama/llama-4-scout-17b-16e-instruct",
            fastModel = "llama-3.3-70b-versatile",
            fallbackTextModel = "llama-3.1-8b-instant",
            apiKey = "groq-test-key",
            autoFallbackToLocalEngine = false
        )
        assertEquals(AiAgentProvider.GROQ, groqSaved.provider)
        assertFalse(groqSaved.autoFallbackToLocalEngine)

        val reloadedOr = engine.selectProvider(AiAgentProvider.OPENROUTER)
        assertEquals("or-test-key", reloadedOr.apiKey)
        assertEquals("qwen/qwen2.5-vl-72b-instruct", reloadedOr.primaryModel)

        val local = engine.selectProvider(AiAgentProvider.LOCAL_AUTONOMOUS)
        assertEquals("local://autonomous", local.baseUrl)
        assertTrue(local.provider.isLocalOnly)
    }

    @Test
    fun `router builds OpenAI endpoints and strips think blocks cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AiCoPlayerEngine(context)

        assertEquals(
            "https://openrouter.ai/api/v1/chat/completions",
            engine.buildOpenAiCompletionsUrl("https://openrouter.ai/api/v1/")
        )
        assertEquals(
            "https://api.groq.com/openai/v1/models",
            engine.buildOpenAiModelsUrl("https://api.groq.com/openai/v1")
        )
        assertEquals(
            "http://127.0.0.1:8080/v1/models",
            engine.buildOpenAiModelsUrl("http://127.0.0.1:8080/v1/chat/completions")
        )

        val parsed = engine.extractJsonObject(
            """
            <think>Analyzing controls and telemetry carefully...</think>
            ```json
            {"actionType": "TAP", "targetX": 0.42, "targetY": 0.77, "reasoning": "Target locked"}
            ```
            """.trimIndent()
        )
        assertEquals("TAP", parsed.getString("actionType"))
        assertEquals(0.42, parsed.getDouble("targetX"), 0.001)
    }

    @Test
    fun `local autonomous engine scans DOM and compiles offline rules`() {
        val domJson = """
            {
              "title": "Demo Helper Page",
              "canvasCount": 1,
              "canvases": [{"id": "mainCanvas", "left": 0.05, "top": 0.1, "right": 0.95, "bottom": 0.85}],
              "interactiveCount": 1,
              "interactive": [{"tag": "button", "id": "startBtn", "text": "Start", "role": "TARGET", "cx": 0.5, "cy": 0.6, "left": 0.4, "top": 0.55, "right": 0.6, "bottom": 0.65}],
              "visibleText": "Press Start to begin",
              "inlineScriptSample": "window.addEventListener('keydown', e => { if (e.key === 'ArrowLeft') {} });"
            }
        """.trimIndent()

        val scan = LocalAutonomousEngine.scanUnderCode(
            pageTitle = "Demo Helper Page",
            pageUrl = "https://example.org/helper",
            domAndCodeDump = domJson,
            memories = emptyList()
        )
        assertEquals(1, scan.canvasCount)
        assertTrue(scan.suggestedRules.isNotEmpty())
        assertTrue(scan.detectedBoxes.any { it.label == "Start" })

        val step = LocalAutonomousEngine.decideNextMove(
            pageUrl = "https://example.org/helper",
            domTelemetry = domJson,
            activePlaybook = null,
            activeRules = emptyList(),
            memories = emptyList()
        )
        assertEquals("On-Device Autonomous", step.engineSource)
        assertEquals(RuleActionType.TAP, step.actionType)

        val taught = LocalAutonomousEngine.compileTaughtInstruction(
            userInstruction = "Swipe left quickly on cards",
            pinnedX = 0.4f,
            pinnedY = 0.5f
        )
        assertEquals(RuleActionType.SWIPE_LEFT.name, taught.first().actionType)
    }
}
