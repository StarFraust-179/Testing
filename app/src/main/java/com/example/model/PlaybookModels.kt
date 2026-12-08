package com.example.model

enum class PlaybookSourceMode {
    UNDER_CODE_SCAN,
    USER_TAUGHT,
    HYBRID;

    companion object {
        fun fromRaw(raw: String?): PlaybookSourceMode =
            entries.firstOrNull { it.name == raw } ?: USER_TAUGHT
    }
}

enum class RuleActionType(val label: String) {
    TAP("Tap Coordinate"),
    HOLD_LEFT("Hold / Steer Left"),
    HOLD_RIGHT("Hold / Steer Right"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    KEY_PRESS("Key Press");

    companion object {
        fun fromRaw(raw: String?): RuleActionType =
            entries.firstOrNull { it.name == raw } ?: TAP
    }
}

data class Playbook(
    val id: String = "",
    val userId: String = "local_pilot",
    val title: String = "",
    val urlPattern: String = "",
    val genre: String = "Arcade",
    val sourceMode: String = PlaybookSourceMode.USER_TAUGHT.name,
    val winCondition: String = "",
    val strategySummary: String = "",
    val controlsSummary: String = "",
    val autoPilotWins: Long = 0L,
    val autoPilotRuns: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val parsedSourceMode: PlaybookSourceMode
        get() = PlaybookSourceMode.fromRaw(sourceMode)
}

data class PlaybookRule(
    val id: String = "",
    val userId: String = "local_pilot",
    val playbookId: String = "",
    val label: String = "",
    val triggerCondition: String = "",
    val actionType: String = RuleActionType.TAP.name,
    val targetX: Double = 0.5,
    val targetY: Double = 0.5,
    val keyCode: String? = null,
    val priority: Long = 50L,
    val enabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val parsedActionType: RuleActionType
        get() = RuleActionType.fromRaw(actionType)
}

data class GameBookmark(
    val id: String = "",
    val userId: String = "local_pilot",
    val title: String = "",
    val url: String = "",
    val category: String = "Arcade",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class AutoPilotSpeed(
    val label: String,
    val intervalMs: Long,
    val visionCadenceTicks: Int
) {
    CAREFUL("Careful", 1100L, 4),
    BALANCED("Balanced", 650L, 6),
    TURBO("Turbo", 320L, 8),
    OVERDRIVE("Overdrive", 140L, 12)
}

enum class OverlayerMode {
    WATCH,
    TEACH,
    AUTO_PILOT
}

data class VisionBox(
    val label: String,
    val category: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val confidence: Float = 0.9f
)

data class VisionActionPulse(
    val x: Float,
    val y: Float,
    val actionLabel: String,
    val keyCode: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class UnderCodeScanResult(
    val gameTitle: String,
    val genre: String,
    val winCondition: String,
    val controlsSummary: String,
    val strategySummary: String,
    val domCluesCount: Int,
    val canvasCount: Int,
    val detectedBoxes: List<VisionBox>,
    val suggestedRules: List<PlaybookRule>,
    val rawCodeSnippet: String
)

data class AutoPilotStepDecision(
    val actionType: RuleActionType,
    val targetX: Float,
    val targetY: Float,
    val keyCode: String? = null,
    val reasoning: String,
    val boxes: List<VisionBox> = emptyList(),
    val scoreEstimate: String? = null,
    val engineSource: String = "AI Agent Router"
)

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val isBuiltInGame: Boolean = false
)

data class BuiltInGameTitle(
    val id: String,
    val title: String,
    val genre: String,
    val description: String,
    val assetUrl: String,
    val badgeText: String
)

data class PrivacySecurityConfig(
    val trackerBlockerEnabled: Boolean = true,
    val httpsOnlyUpgrade: Boolean = true,
    val zeroFootprintSandbox: Boolean = true,
    val redactAiPayloads: Boolean = true,
    val blockedTrackersCount: Int = 0,
    val lastBlockedHost: String? = null
)

data class SafeWatchSite(
    val id: String = "",
    val userId: String = "local_pilot",
    val host: String = "",
    val sampleUrl: String = "",
    val carefulWatchEnabled: Boolean = true,
    val reasonNote: String = "It's OK List • Careful Watch active",
    val blockedThirdPartyCount: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class PendingSiteCaution(
    val url: String,
    val host: String,
    val reason: String,
    val isHttpDowngrade: Boolean = false
)

data class PerformanceTelemetry(
    val overdriveEnabled: Boolean = true,
    val tickRateHz: Float = 0f,
    val avgLatencyMs: Long = 0L,
    val totalAutoPilotFrames: Int = 0,
    val autoLearnEnabled: Boolean = true,
    val autoLearnCycleProgress: Int = 0,
    val autoLearnCycleTarget: Int = 18,
    val autoLearnUpgradesCount: Int = 0,
    val lastUpgradeSummary: String? = null
)

enum class AiAgentProvider(
    val displayName: String,
    val shortLabel: String,
    val defaultBaseUrl: String,
    val defaultPrimaryModel: String,
    val defaultFastModel: String,
    val defaultFallbackModel: String,
    val requiresApiKey: Boolean,
    val supportsApiKey: Boolean,
    val isOpenAiCompatible: Boolean,
    val isLocalOnly: Boolean,
    val description: String,
    val curatedModels: List<String>
) {
    LOCAL_AUTONOMOUS(
        displayName = "On-Device Autonomous",
        shortLabel = "On-Device",
        defaultBaseUrl = "local://autonomous",
        defaultPrimaryModel = "hud-dom-reflex-v2",
        defaultFastModel = "hud-dom-reflex-v2",
        defaultFallbackModel = "hud-dom-reflex-v2",
        requiresApiKey = false,
        supportsApiKey = false,
        isOpenAiCompatible = false,
        isLocalOnly = true,
        description = "Zero-network DOM, inline script & rule heuristic engine — instant offline execution.",
        curatedModels = listOf("hud-dom-reflex-v2")
    ),
    OLLAMA_LOCAL(
        displayName = "Local Ollama / Self-Hosted",
        shortLabel = "Ollama",
        defaultBaseUrl = "http://10.0.2.2:11434",
        defaultPrimaryModel = "qwen2.5vl:7b",
        defaultFastModel = "llama3.2-vision:latest",
        defaultFallbackModel = "llama3.2:latest",
        requiresApiKey = false,
        supportsApiKey = true,
        isOpenAiCompatible = false,
        isLocalOnly = true,
        description = "Local or self-hosted Ollama server via /api/chat (optional bearer token).",
        curatedModels = listOf(
            "qwen2.5vl:7b",
            "llama3.2-vision:latest",
            "qwen3:8b",
            "llama3.2:latest",
            "deepseek-r1:8b"
        )
    ),
    OPENROUTER(
        displayName = "OpenRouter (Open-Weights)",
        shortLabel = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultPrimaryModel = "qwen/qwen2.5-vl-72b-instruct",
        defaultFastModel = "meta-llama/llama-3.3-70b-instruct:free",
        defaultFallbackModel = "mistralai/mistral-small-3.1-24b-instruct:free",
        requiresApiKey = true,
        supportsApiKey = true,
        isOpenAiCompatible = true,
        isLocalOnly = false,
        description = "OpenRouter open-weights models (Qwen, Llama, Mistral, DeepSeek) with direct unfiltered JSON routing.",
        curatedModels = listOf(
            "qwen/qwen2.5-vl-72b-instruct",
            "meta-llama/llama-3.3-70b-instruct:free",
            "mistralai/mistral-small-3.1-24b-instruct:free",
            "deepseek/deepseek-chat-v3-0324:free",
            "qwen/qwen3-32b:free"
        )
    ),
    GROQ(
        displayName = "Groq (Open-Weights LPU)",
        shortLabel = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultPrimaryModel = "meta-llama/llama-4-scout-17b-16e-instruct",
        defaultFastModel = "llama-3.3-70b-versatile",
        defaultFallbackModel = "llama-3.1-8b-instant",
        requiresApiKey = true,
        supportsApiKey = true,
        isOpenAiCompatible = true,
        isLocalOnly = false,
        description = "Ultra-low latency Groq LPU inference for open-weights Llama & Qwen models.",
        curatedModels = listOf(
            "meta-llama/llama-4-scout-17b-16e-instruct",
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "qwen/qwen3-32b"
        )
    ),
    CUSTOM_OPENAI(
        displayName = "Custom OpenAI-Compatible",
        shortLabel = "Custom",
        defaultBaseUrl = "http://127.0.0.1:8080/v1",
        defaultPrimaryModel = "local-model",
        defaultFastModel = "local-model",
        defaultFallbackModel = "local-model",
        requiresApiKey = false,
        supportsApiKey = true,
        isOpenAiCompatible = true,
        isLocalOnly = false,
        description = "Any OpenAI /v1/chat/completions compatible endpoint (LM Studio, vLLM, llama.cpp, KoboldCpp, Together).",
        curatedModels = listOf("local-model")
    );

    companion object {
        fun fromRaw(raw: String?): AiAgentProvider =
            entries.firstOrNull { it.name == raw } ?: OLLAMA_LOCAL
    }
}

data class AiRouterConfig(
    val provider: AiAgentProvider = AiAgentProvider.OLLAMA_LOCAL,
    val baseUrl: String = AiAgentProvider.OLLAMA_LOCAL.defaultBaseUrl,
    val primaryModel: String = AiAgentProvider.OLLAMA_LOCAL.defaultPrimaryModel,
    val fastModel: String = AiAgentProvider.OLLAMA_LOCAL.defaultFastModel,
    val fallbackTextModel: String = AiAgentProvider.OLLAMA_LOCAL.defaultFallbackModel,
    val apiKey: String = "",
    val autoFallbackToLocalEngine: Boolean = true
) {
    companion object {
        const val OLLAMA_EMULATOR_URL = "http://10.0.2.2:11434"
        const val OLLAMA_LOCALHOST_URL = "http://127.0.0.1:11434"
    }
}

data class AiPatchProposal(
    val patchTitle: String,
    val rootCause: String,
    val patchType: String,
    val fixSummary: String,
    val patchedStrategy: String,
    val patchedRules: List<PlaybookRule>,
    val recommendedSpeed: AutoPilotSpeed? = null,
    val clearWebCache: Boolean = false,
    val confidencePercent: Int = 90
)

enum class LearningMemoryType(val displayLabel: String) {
    WIN_TACTIC("Win Tactic"),
    HAZARD_AVOID("Hazard Avoid"),
    CONTROL_MAPPING("Control Map"),
    PATCH_FIX("Patch Fix"),
    PLAYER_PREFERENCE("Coach Pref");

    companion object {
        fun fromRaw(raw: String?): LearningMemoryType =
            entries.firstOrNull { it.name == raw } ?: WIN_TACTIC
    }
}

data class LearningMemoryDraft(
    val memoryType: LearningMemoryType,
    val insight: String,
    val confidence: Long
)

data class AiLearningMemory(
    val id: String = "",
    val userId: String = "local_pilot",
    val gameKey: String = "",
    val gameTitle: String = "",
    val memoryType: String = LearningMemoryType.WIN_TACTIC.name,
    val insight: String = "",
    val confidence: Long = 80L,
    val reinforcedCount: Long = 1L,
    val pinned: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val parsedMemoryType: LearningMemoryType
        get() = LearningMemoryType.fromRaw(memoryType)
}

data class AutoLearnUpgradeResult(
    val upgradeNotes: String,
    val improvedStrategy: String,
    val upgradedRules: List<PlaybookRule>,
    val recommendedSpeed: AutoPilotSpeed? = null,
    val extractedMemories: List<LearningMemoryDraft> = emptyList()
)

data class EcosystemPlaybook(
    val id: String = "",
    val authorUid: String = "local_pilot",
    val authorTag: String = "NeoPilot",
    val title: String = "",
    val urlPattern: String = "",
    val genre: String = "Arcade",
    val winCondition: String = "",
    val strategySummary: String = "",
    val controlsSummary: String = "",
    val serializedRulesJson: String = "[]",
    val aiTier: String = "NEOCORE",
    val upvotes: Long = 0L,
    val importsCount: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun decodeRules(): List<PlaybookRule> {
        return runCatching {
            val arr = org.json.JSONArray(serializedRulesJson)
            buildList {
                for (i in 0 until arr.length().coerceAtMost(12)) {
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
        }.getOrDefault(emptyList())
    }

    companion object {
        fun serializeRules(rules: List<PlaybookRule>): String {
            val arr = org.json.JSONArray()
            rules.take(10).forEach { r ->
                val obj = org.json.JSONObject().apply {
                    put("label", r.label.take(60))
                    put("triggerCondition", r.triggerCondition.take(160))
                    put("actionType", r.actionType)
                    put("targetX", r.targetX)
                    put("targetY", r.targetY)
                    if (!r.keyCode.isNullOrBlank()) put("keyCode", r.keyCode.take(30))
                    put("priority", r.priority)
                }
                arr.put(obj)
            }
            return arr.toString().take(3950)
        }
    }
}
