package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.model.AiLearningMemory
import com.example.model.AiPatchProposal
import com.example.model.AutoLearnUpgradeResult
import com.example.model.AutoPilotSpeed
import com.example.model.AutoPilotStepDecision
import com.example.model.LearningMemoryDraft
import com.example.model.LearningMemoryType
import com.example.model.OllamaConfig
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.RuleActionType
import com.example.model.UnderCodeScanResult
import com.example.model.VisionBox
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "OllamaCoPlayerEngine"
private const val PREFS_NAME = "neo_arcade_ollama_prefs"
private const val KEY_BASE_URL = "ollama_base_url"
private const val KEY_PRIMARY_MODEL = "ollama_primary_model"
private const val KEY_FAST_MODEL = "ollama_fast_model"
private const val KEY_FALLBACK_TEXT_MODEL = "ollama_fallback_text_model"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val HEALTH_TIMEOUT_MS = 6_000L
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

class AiCoPlayerEngine(appContext: Context) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadStoredConfig())
    val config: StateFlow<OllamaConfig> = _config.asStateFlow()

    private val _installedModels = MutableStateFlow<List<String>>(emptyList())
    val installedModels: StateFlow<List<String>> = _installedModels.asStateFlow()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val healthClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private fun loadStoredConfig(): OllamaConfig {
        val defaultCfg = OllamaConfig()
        val rawUrl = prefs.getString(KEY_BASE_URL, defaultCfg.baseUrl) ?: defaultCfg.baseUrl
        val primary = prefs.getString(KEY_PRIMARY_MODEL, defaultCfg.primaryModel) ?: defaultCfg.primaryModel
        val fast = prefs.getString(KEY_FAST_MODEL, defaultCfg.fastModel) ?: defaultCfg.fastModel
        val textFallback = prefs.getString(KEY_FALLBACK_TEXT_MODEL, defaultCfg.fallbackTextModel)
            ?: defaultCfg.fallbackTextModel
        return OllamaConfig(
            baseUrl = normalizeBaseUrl(rawUrl),
            primaryModel = primary.trim().ifBlank { defaultCfg.primaryModel },
            fastModel = fast.trim().ifBlank { defaultCfg.fastModel },
            fallbackTextModel = textFallback.trim().ifBlank { defaultCfg.fallbackTextModel }
        )
    }

    fun updateConfig(
        baseUrl: String,
        primaryModel: String,
        fastModel: String,
        fallbackTextModel: String = _config.value.fallbackTextModel
    ): OllamaConfig {
        val normalized = OllamaConfig(
            baseUrl = normalizeBaseUrl(baseUrl),
            primaryModel = primaryModel.trim().ifBlank { OllamaConfig().primaryModel },
            fastModel = fastModel.trim().ifBlank { OllamaConfig().fastModel },
            fallbackTextModel = fallbackTextModel.trim().ifBlank { OllamaConfig().fallbackTextModel }
        )
        prefs.edit()
            .putString(KEY_BASE_URL, normalized.baseUrl)
            .putString(KEY_PRIMARY_MODEL, normalized.primaryModel)
            .putString(KEY_FAST_MODEL, normalized.fastModel)
            .putString(KEY_FALLBACK_TEXT_MODEL, normalized.fallbackTextModel)
            .apply()
        _config.value = normalized
        return normalized
    }

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return OllamaConfig.DEFAULT_EMULATOR_URL
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return withScheme.trimEnd('/')
    }

    suspend fun fetchInstalledModels(): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = _config.value.baseUrl
            val request = Request.Builder()
                .url("$baseUrl/api/tags")
                .get()
                .build()
            val bodyStr = executeCall(healthClient, request)
            val root = JSONObject(bodyStr)
            val arr = root.optJSONArray("models") ?: JSONArray()
            val names = buildList {
                for (i in 0 until arr.length()) {
                    val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                    if (name.isNotBlank()) add(name)
                }
            }.distinct()
            _installedModels.value = names
            names
        }
    }

    suspend fun pingHealth(): String = withTimeout(HEALTH_TIMEOUT_MS) {
        val cfg = _config.value
        val result = fetchInstalledModels()
        val models = result.getOrElse { err ->
            throw IllegalStateException(
                "Ollama unreachable at ${cfg.baseUrl}: ${err.localizedMessage ?: "Connection failed"}"
            )
        }
        if (models.isEmpty()) {
            return@withTimeout "Online @ ${cfg.baseUrl} (0 models pulled — run: ollama pull ${cfg.primaryModel})"
        }
        val activeMatch = models.firstOrNull { it.equals(cfg.primaryModel, ignoreCase = true) }
            ?: models.firstOrNull { it.equals(cfg.fastModel, ignoreCase = true) }
            ?: models.first()
        "Online (${models.size} local models • $activeMatch ready)"
    }

    private fun formatMemoryContext(memories: List<AiLearningMemory>): String {
        if (memories.isEmpty()) return "None stored yet."
        return memories.take(8).joinToString("\n") { m ->
            "- [${m.parsedMemoryType.displayLabel} | conf=${m.confidence}% | x${m.reinforcedCount}] ${m.insight}"
        }
    }

    suspend fun scanUnderCodeAndScreen(
        screenshot: Bitmap?,
        pageTitle: String,
        pageUrl: String,
        domAndCodeDump: String,
        memories: List<AiLearningMemory> = emptyList()
    ): UnderCodeScanResult {
        val memoryPrompt = formatMemoryContext(memories)
        val systemPrompt = """
            You are The Neo Arcade Duo-Player's local Under-Code & Vision Analyzer running on Ollama.
            Inspect the webpage DOM, inline JavaScript, interactive buttons, AI Learning Memory, and screenshot (if provided).
            Respond ONLY with valid JSON matching this exact structure:
            {
              "gameTitle": "string",
              "genre": "string",
              "winCondition": "string explaining how to play and win",
              "controlsSummary": "string summarizing buttons/touch zones/keys",
              "strategySummary": "string step-by-step winning strategy",
              "detectedObjects": [
                { "label": "string", "category": "PLAYER|TARGET|HAZARD|CONTROL|HUD", "left": 0.1, "top": 0.1, "right": 0.3, "bottom": 0.2 }
              ],
              "suggestedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 75 }
              ]
            }
            Normalized coordinates must be floats in [0.0, 1.0]. Include 2 to 6 concrete suggestedRules.
        """.trimIndent()

        val userPrompt = """
            Analyze this webpage/game so the user can watch Auto-Pilot play immediately without manual teaching.
            Page Title: $pageTitle
            Page URL: $pageUrl
            AI Learning Memory Bank:
            $memoryPrompt
            Extracted DOM & Under-Code Snapshot:
            $domAndCodeDump
        """.trimIndent()

        val json = callOllamaJsonWithFallback(
            preferFastModel = false,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            screenshot = screenshot
        )
        val parsedDom = runCatching { JSONObject(domAndCodeDump) }.getOrNull()
        val boxes = parseBoxes(json.optJSONArray("detectedObjects"))
        val rules = parseRules(json.optJSONArray("suggestedRules"))

        return UnderCodeScanResult(
            gameTitle = json.optString("gameTitle", pageTitle.ifBlank { "Web Game" }),
            genre = json.optString("genre", "Arcade"),
            winCondition = json.optString("winCondition", "Follow on-screen objectives to maximize score."),
            controlsSummary = json.optString("controlsSummary", "Tap / Swipe / Arrow keys"),
            strategySummary = json.optString("strategySummary", "Track primary targets and avoid hazards."),
            domCluesCount = parsedDom?.optInt("interactiveCount", 0) ?: 0,
            canvasCount = parsedDom?.optInt("canvasCount", 0) ?: 0,
            detectedBoxes = boxes,
            suggestedRules = rules,
            rawCodeSnippet = parsedDom?.optString("inlineScriptSample", "")?.take(1200)
                ?: domAndCodeDump.take(1200)
        )
    }

    suspend fun decideNextAutoPilotMove(
        screenshot: Bitmap?,
        pageUrl: String,
        domTelemetry: String,
        activePlaybook: Playbook?,
        activeRules: List<PlaybookRule>,
        overdriveFastVision: Boolean = false,
        memories: List<AiLearningMemory> = emptyList()
    ): AutoPilotStepDecision {
        val rulesPrompt = if (activeRules.isEmpty()) {
            "No custom user rules yet; rely on computer vision and DOM telemetry."
        } else {
            activeRules.filter { it.enabled }.take(10).joinToString("\n") { r ->
                "- [P${r.priority}] ${r.label}: IF (${r.triggerCondition}) -> ${r.actionType} at (${r.targetX}, ${r.targetY}) key=${r.keyCode ?: "none"}"
            }
        }
        val memoryPrompt = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's real-time Ollama Local Auto-Pilot Co-Player.
            Analyze the current game screenshot, DOM telemetry, AI Learning Memory, and Playbook rules, then output the single best immediate action as valid JSON:
            {
              "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS",
              "targetX": 0.5,
              "targetY": 0.5,
              "keyCode": null,
              "reasoning": "concise live explanation of what is seen and chosen move",
              "scoreEstimate": "visible score or state or null",
              "detectedObjects": [
                { "label": "string", "category": "PLAYER|TARGET|HAZARD|CONTROL|HUD", "left": 0.1, "top": 0.1, "right": 0.25, "bottom": 0.2 }
              ]
            }
            Normalized coordinates must be floats in [0.0, 1.0].
        """.trimIndent()

        val userPrompt = """
            URL: $pageUrl
            Playbook Strategy: ${activePlaybook?.strategySummary ?: "General visual gameplay"}
            Win Condition: ${activePlaybook?.winCondition ?: "Score points and avoid losing"}
            AI Learning Memory Bank:
            $memoryPrompt
            Active Rules:
            $rulesPrompt

            Live DOM/Game Telemetry:
            $domTelemetry

            Decide the single best immediate action right now.
        """.trimIndent()

        val (json, usedModel) = callOllamaJsonWithFallbackAndModel(
            preferFastModel = overdriveFastVision,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            screenshot = screenshot
        )
        val shortModel = usedModel.substringBefore(":")
        return AutoPilotStepDecision(
            actionType = RuleActionType.fromRaw(json.optString("actionType", "TAP")),
            targetX = json.optDouble("targetX", 0.5).toFloat().coerceIn(0.02f, 0.98f),
            targetY = json.optDouble("targetY", 0.5).toFloat().coerceIn(0.02f, 0.98f),
            keyCode = json.optString("keyCode").takeIf { it.isNotBlank() && it != "null" },
            reasoning = json.optString("reasoning", "Tracking optimal target"),
            boxes = parseBoxes(json.optJSONArray("detectedObjects")),
            scoreEstimate = json.optString("scoreEstimate").takeIf { it.isNotBlank() && it != "null" },
            engineSource = if (overdriveFastVision) "Overdrive Ollama ($shortModel)" else "Ollama ($shortModel)"
        )
    }

    suspend fun compileTaughtInstructionToRules(
        userInstruction: String,
        pageTitle: String,
        pageUrl: String,
        pinnedX: Float?,
        pinnedY: Float?
    ): List<PlaybookRule> {
        val pinHint = if (pinnedX != null && pinnedY != null) {
            "User pinned screen coordinate: x=${"%.3f".format(pinnedX)}, y=${"%.3f".format(pinnedY)}"
        } else {
            "No specific coordinate pinned."
        }

        val systemPrompt = """
            Convert natural-language game coaching from a user into precise, executable Playbook rules with normalized coordinates [0.0, 1.0].
            Respond ONLY with valid JSON:
            {
              "rules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 75 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Game: $pageTitle ($pageUrl)
            $pinHint
            User Teaching Instruction: "$userInstruction"

            Convert this coaching instruction into 1 to 4 clear Playbook rules.
        """.trimIndent()

        val json = callOllamaJsonWithFallback(
            preferFastModel = false,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            screenshot = null
        )
        return parseRules(json.optJSONArray("rules"))
    }

    suspend fun generateAiPatch(
        errorSummaryLines: List<String>,
        pageTitle: String,
        pageUrl: String,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>,
        memories: List<AiLearningMemory> = emptyList()
    ): AiPatchProposal {
        val errorsText = if (errorSummaryLines.isEmpty()) {
            "No fatal crashes, optimize stability and response precision."
        } else {
            errorSummaryLines.take(12).joinToString("\n")
        }
        val rulesText = currentRules.take(8).joinToString("\n") {
            "- ${it.label} [${it.actionType}] @ (${it.targetX},${it.targetY}): ${it.triggerCondition}"
        }.ifBlank { "None" }
        val memoryText = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's local Ollama Patch Center Engineer.
            Analyze runtime errors, WebView console failures, AI Learning Memory, and Auto-Pilot stalls to synthesize a fix.
            Respond ONLY with valid JSON:
            {
              "patchTitle": "string",
              "rootCause": "string",
              "patchType": "PLAYBOOK_UPGRADE|RULE_INJECTION|WEBVIEW_SHIELD_FIX|ENGINE_TUNING",
              "fixSummary": "string",
              "patchedStrategy": "string",
              "recommendedSpeed": "CAREFUL|BALANCED|TURBO|OVERDRIVE|null",
              "clearWebCache": false,
              "confidencePercent": 90,
              "patchedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 80 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Target Page: $pageTitle ($pageUrl)
            Active Playbook: ${activePlaybook?.title ?: "None"} | Strategy: ${activePlaybook?.strategySummary ?: "General"}
            AI Learning Memory:
            $memoryText
            Existing Rules:
            $rulesText

            Recent Diagnostic & Error Logs:
            $errorsText

            Generate a targeted AI Patch fixing the root cause and improving Auto-Pilot reliability.
        """.trimIndent()

        val json = callOllamaJsonWithFallback(
            preferFastModel = false,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            screenshot = null
        )
        val recSpeed = json.optString("recommendedSpeed").takeIf { it.isNotBlank() && it != "null" }?.let { raw ->
            AutoPilotSpeed.entries.firstOrNull { it.name == raw }
        }
        return AiPatchProposal(
            patchTitle = json.optString("patchTitle", "Stability & Reflex Patch").take(100),
            rootCause = json.optString("rootCause", "Detected transient gameplay or DOM desync.").take(300),
            patchType = json.optString("patchType", "PLAYBOOK_UPGRADE"),
            fixSummary = json.optString("fixSummary", "Refined trigger timing and action coordinates.").take(400),
            patchedStrategy = json.optString("patchedStrategy", activePlaybook?.strategySummary.orEmpty()).take(1000),
            patchedRules = parseRules(json.optJSONArray("patchedRules")),
            recommendedSpeed = recSpeed,
            clearWebCache = json.optBoolean("clearWebCache", false),
            confidencePercent = json.optInt("confidencePercent", 90).coerceIn(50, 99)
        )
    }

    suspend fun evolveAndUpgradePlaybook(
        pageTitle: String,
        pageUrl: String,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>,
        experienceLog: List<String>,
        memories: List<AiLearningMemory> = emptyList()
    ): AutoLearnUpgradeResult {
        val expText = experienceLog.takeLast(16).joinToString("\n").ifBlank { "Standard active play session." }
        val rulesText = currentRules.take(8).joinToString("\n") {
            "- [P${it.priority}] ${it.label}: ${it.triggerCondition} -> ${it.actionType} (${it.targetX},${it.targetY})"
        }.ifBlank { "No rules yet" }
        val memoryText = formatMemoryContext(memories)

        val systemPrompt = """
            You are The Neo Arcade Duo-Player's local Ollama Autonomous Learning Memory & Upgrade Engine.
            Inspect gameplay telemetry, AI Learning Memory, and existing rules to evolve higher-precision rules and store lasting memory insights.
            Respond ONLY with valid JSON:
            {
              "upgradeNotes": "string",
              "improvedStrategy": "string",
              "recommendedSpeed": "CAREFUL|BALANCED|TURBO|OVERDRIVE|null",
              "upgradedRules": [
                { "label": "string", "triggerCondition": "string", "actionType": "TAP|HOLD_LEFT|HOLD_RIGHT|SWIPE_UP|SWIPE_DOWN|SWIPE_LEFT|SWIPE_RIGHT|KEY_PRESS", "targetX": 0.5, "targetY": 0.5, "keyCode": null, "priority": 80 }
              ],
              "extractedMemories": [
                { "memoryType": "WIN_TACTIC|HAZARD_AVOID|CONTROL_MAPPING|PATCH_FIX|PLAYER_PREFERENCE", "insight": "string", "confidence": 88 }
              ]
            }
        """.trimIndent()

        val userPrompt = """
            Game: $pageTitle ($pageUrl)
            Current Strategy: ${activePlaybook?.strategySummary ?: "Adaptive vision play"}
            Existing AI Learning Memory Bank:
            $memoryText
            Current Rules:
            $rulesText

            Recent Auto-Pilot Experience Buffer:
            $expText

            Synthesize an upgraded strategy, 1 to 4 higher-precision rules, and 1 to 3 durable AI Learning Memory insights.
        """.trimIndent()

        val json = callOllamaJsonWithFallback(
            preferFastModel = false,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            screenshot = null
        )
        val recSpeed = json.optString("recommendedSpeed").takeIf { it.isNotBlank() && it != "null" }?.let { raw ->
            AutoPilotSpeed.entries.firstOrNull { it.name == raw }
        }
        return AutoLearnUpgradeResult(
            upgradeNotes = json.optString("upgradeNotes", "Refined move prioritization from live gameplay telemetry.").take(350),
            improvedStrategy = json.optString("improvedStrategy", activePlaybook?.strategySummary.orEmpty()).take(1000),
            upgradedRules = parseRules(json.optJSONArray("upgradedRules")),
            recommendedSpeed = recSpeed,
            extractedMemories = parseMemoryDrafts(json.optJSONArray("extractedMemories"))
        )
    }

    private suspend fun callOllamaJsonWithFallback(
        preferFastModel: Boolean,
        systemPrompt: String,
        userPrompt: String,
        screenshot: Bitmap?
    ): JSONObject = callOllamaJsonWithFallbackAndModel(
        preferFastModel = preferFastModel,
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        screenshot = screenshot
    ).first

    private suspend fun callOllamaJsonWithFallbackAndModel(
        preferFastModel: Boolean,
        systemPrompt: String,
        userPrompt: String,
        screenshot: Bitmap?
    ): Pair<JSONObject, String> {
        val cfg = _config.value
        val discovered = _installedModels.value
        val imageBase64 = if (screenshot != null) encodeBitmapToBase64Jpeg(screenshot) else null

        val candidateOrder = buildList {
            if (imageBase64 != null) {
                if (preferFastModel) {
                    add(cfg.fastModel)
                    add(cfg.primaryModel)
                } else {
                    add(cfg.primaryModel)
                    add(cfg.fastModel)
                }
            } else {
                add(cfg.fallbackTextModel)
                add(cfg.primaryModel)
                add(cfg.fastModel)
            }
            discovered.forEach { if (it !in this) add(it) }
        }.distinct()

        var lastError: Exception? = null
        for (modelName in candidateOrder) {
            try {
                val json = withTimeout(PRIMARY_TIMEOUT_MS) {
                    requestOllamaChat(
                        baseUrl = cfg.baseUrl,
                        modelName = modelName,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt,
                        imageBase64 = imageBase64
                    )
                }
                return json to modelName
            } catch (e: CancellationException) {
                throw e
            } catch (e: OllamaHttpException) {
                lastError = e
                // If the local model is text-only and rejected "images", retry same model with DOM telemetry only.
                if (e.statusCode == 400 && imageBase64 != null) {
                    try {
                        val jsonNoImg = withTimeout(PRIMARY_TIMEOUT_MS) {
                            requestOllamaChat(
                                baseUrl = cfg.baseUrl,
                                modelName = modelName,
                                systemPrompt = systemPrompt,
                                userPrompt = "$userPrompt\n(Visual screenshot omitted for text-only local model; rely on DOM/Code telemetry.)",
                                imageBase64 = null
                            )
                        }
                        return jsonNoImg to modelName
                    } catch (inner: CancellationException) {
                        throw inner
                    } catch (inner: Exception) {
                        lastError = inner
                    }
                }
                if (e.statusCode == 404 || e.statusCode == 400) {
                    Log.w(TAG, "Ollama model '$modelName' returned HTTP ${e.statusCode}, trying next candidate")
                    continue
                }
                throw e
            } catch (e: IOException) {
                throw IllegalStateException(
                    "Ollama Local unreachable at ${cfg.baseUrl}. Start 'ollama serve' or update host URL in Health -> Ollama Config.",
                    e
                )
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Ollama call with '$modelName' failed, trying next if available", e)
            }
        }

        throw lastError ?: IllegalStateException("No responsive Ollama Local model found at ${cfg.baseUrl}.")
    }

    private suspend fun requestOllamaChat(
        baseUrl: String,
        modelName: String,
        systemPrompt: String,
        userPrompt: String,
        imageBase64: String?
    ): JSONObject = withContext(Dispatchers.IO) {
        val systemMsg = JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        }
        val userMsg = JSONObject().apply {
            put("role", "user")
            put("content", userPrompt)
            if (imageBase64 != null) {
                put("images", JSONArray().apply { put(imageBase64) })
            }
        }
        val payload = JSONObject().apply {
            put("model", modelName)
            put("messages", JSONArray().apply {
                put(systemMsg)
                put(userMsg)
            })
            put("format", "json")
            put("stream", false)
            put("options", JSONObject().apply {
                put("temperature", 0.2)
                put("num_predict", 1400)
            })
        }

        val request = Request.Builder()
            .url("$baseUrl/api/chat")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val rawResponse = executeCall(client, request)
        val envelope = JSONObject(rawResponse)
        val errField = envelope.optString("error")
        if (errField.isNotBlank()) {
            throw IllegalStateException("Ollama error ($modelName): $errField")
        }
        val content = envelope.optJSONObject("message")?.optString("content").orEmpty()
        if (content.isBlank()) {
            throw IllegalStateException("Ollama ($modelName) returned empty response.")
        }
        extractJsonObject(content)
    }

    private suspend fun executeCall(httpClient: OkHttpClient, request: Request): String =
        suspendCancellableCoroutine { cont ->
            val call = httpClient.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyText = res.body?.string().orEmpty()
                        if (!res.isSuccessful) {
                            val apiErr = runCatching { JSONObject(bodyText).optString("error") }
                                .getOrNull()
                                ?.takeIf { it.isNotBlank() }
                            val msg = apiErr ?: "HTTP ${res.code} from Ollama (${request.url})"
                            if (cont.isActive) {
                                cont.resumeWithException(OllamaHttpException(res.code, msg))
                            }
                            return
                        }
                        if (cont.isActive) {
                            cont.resume(bodyText)
                        }
                    }
                }
            })
        }

    private fun extractJsonObject(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        runCatching { return JSONObject(cleaned) }
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start in 0 until end) {
            return JSONObject(cleaned.substring(start, end + 1))
        }
        throw IllegalStateException("Ollama returned non-JSON output: ${cleaned.take(160)}")
    }

    private fun encodeBitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        val scaled = if (maxDim > 512) {
            val scale = 512f / maxDim.toFloat()
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, stream)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseMemoryDrafts(arr: JSONArray?): List<LearningMemoryDraft> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(4)) {
                val obj = arr.optJSONObject(i) ?: continue
                val insight = obj.optString("insight", "").trim().take(400)
                if (insight.isBlank()) continue
                add(
                    LearningMemoryDraft(
                        memoryType = LearningMemoryType.fromRaw(obj.optString("memoryType", "WIN_TACTIC")),
                        insight = insight,
                        confidence = obj.optLong("confidence", 82L).coerceIn(1L, 100L)
                    )
                )
            }
        }
    }

    private fun parseBoxes(arr: JSONArray?): List<VisionBox> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val obj = arr.optJSONObject(i) ?: continue
                val left = obj.optDouble("left", 0.1).coerceIn(0.0, 1.0).toFloat()
                val top = obj.optDouble("top", 0.1).coerceIn(0.0, 1.0).toFloat()
                val right = obj.optDouble("right", (left + 0.15).coerceAtMost(1.0)).coerceIn(left.toDouble(), 1.0).toFloat()
                val bottom = obj.optDouble("bottom", (top + 0.1).coerceAtMost(1.0)).coerceIn(top.toDouble(), 1.0).toFloat()
                add(
                    VisionBox(
                        label = obj.optString("label", "Target").take(28),
                        category = obj.optString("category", "TARGET"),
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom
                    )
                )
            }
        }
    }

    private fun parseRules(arr: JSONArray?): List<PlaybookRule> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    PlaybookRule(
                        label = obj.optString("label", "Rule ${i + 1}").take(80),
                        triggerCondition = obj.optString("triggerCondition", "Always").take(300),
                        actionType = RuleActionType.fromRaw(obj.optString("actionType", "TAP")).name,
                        targetX = obj.optDouble("targetX", 0.5).coerceIn(0.0, 1.0),
                        targetY = obj.optDouble("targetY", 0.5).coerceIn(0.0, 1.0),
                        keyCode = obj.optString("keyCode").takeIf { it.isNotBlank() && it != "null" }?.take(40),
                        priority = obj.optLong("priority", 60L).coerceIn(1L, 100L),
                        enabled = true
                    )
                )
            }
        }
    }

    private class OllamaHttpException(
        val statusCode: Int,
        message: String
    ) : IOException(message)
}
