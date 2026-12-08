package com.example.ai

import com.example.browser.TacticalTelemetryPlanner
import com.example.model.AiLearningMemory
import com.example.model.AiPatchProposal
import com.example.model.AutoLearnUpgradeResult
import com.example.model.AutoPilotSpeed
import com.example.model.AutoPilotStepDecision
import com.example.model.LearningMemoryDraft
import com.example.model.LearningMemoryType
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.RuleActionType
import com.example.model.UnderCodeScanResult
import com.example.model.VisionBox
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * 100% On-device Local Autonomous Engine.
 * Zero network dependencies, zero cloud content filters, and zero App Check requirements.
 * Inspects DOM coordinates, inline scripts, HUD telemetry, active rules, and Learning Memory locally.
 */
object LocalAutonomousEngine {

    private val autonomousStepCounter = AtomicInteger(0)

    fun scanUnderCode(
        pageTitle: String,
        pageUrl: String,
        domAndCodeDump: String,
        memories: List<AiLearningMemory>
    ): UnderCodeScanResult {
        val root = runCatching { JSONObject(domAndCodeDump) }.getOrNull()
        val resolvedTitle = root?.optString("title")?.takeIf { it.isNotBlank() }
            ?: pageTitle.ifBlank { "Web Helper Target" }
        val canvases = root?.optJSONArray("canvases")
        val interactive = root?.optJSONArray("interactive")
        val inlineScript = root?.optString("inlineScriptSample").orEmpty()
        val visibleText = root?.optString("visibleText").orEmpty()
        val telemetry = root?.optJSONObject("telemetry")

        val detectedBoxes = mutableListOf<VisionBox>()
        val suggestedRules = mutableListOf<PlaybookRule>()

        if (canvases != null) {
            for (i in 0 until canvases.length().coerceAtMost(3)) {
                val c = canvases.optJSONObject(i) ?: continue
                val left = c.optDouble("left", 0.05).toFloat().coerceIn(0f, 0.95f)
                val top = c.optDouble("top", 0.10).toFloat().coerceIn(0f, 0.95f)
                val right = c.optDouble("right", 0.95).toFloat().coerceIn(left + 0.05f, 1f)
                val bottom = c.optDouble("bottom", 0.85).toFloat().coerceIn(top + 0.05f, 1f)
                detectedBoxes.add(
                    VisionBox(
                        label = c.optString("id").ifBlank { "Canvas #${i + 1}" },
                        category = "PLAYER",
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        confidence = 0.95f
                    )
                )
            }
        }

        if (interactive != null) {
            for (i in 0 until interactive.length().coerceAtMost(8)) {
                val el = interactive.optJSONObject(i) ?: continue
                val labelText = el.optString("text")
                    .ifBlank { el.optString("role") }
                    .ifBlank { el.optString("id") }
                    .ifBlank { el.optString("tag", "control").uppercase() }
                    .take(28)
                val cx = el.optDouble("cx", 0.5).coerceIn(0.03, 0.97)
                val cy = el.optDouble("cy", 0.5).coerceIn(0.03, 0.97)
                val left = el.optDouble("left", cx - 0.08).toFloat().coerceIn(0f, 0.95f)
                val top = el.optDouble("top", cy - 0.04).toFloat().coerceIn(0f, 0.95f)
                val right = el.optDouble("right", cx + 0.08).toFloat().coerceIn(left + 0.02f, 1f)
                val bottom = el.optDouble("bottom", cy + 0.04).toFloat().coerceIn(top + 0.02f, 1f)
                val role = el.optString("role", "")
                val category = when {
                    role.contains("HAZARD", ignoreCase = true) -> "HAZARD"
                    role.contains("TARGET", ignoreCase = true) -> "TARGET"
                    else -> "CONTROL"
                }
                detectedBoxes.add(
                    VisionBox(
                        label = labelText,
                        category = category,
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        confidence = 0.92f
                    )
                )
                if (suggestedRules.size < 4 && category != "HAZARD") {
                    suggestedRules.add(
                        PlaybookRule(
                            label = "Tap $labelText",
                            triggerCondition = "When '$labelText' interactive element is visible",
                            actionType = RuleActionType.TAP.name,
                            targetX = cx,
                            targetY = cy,
                            priority = (85L - suggestedRules.size * 10L).coerceAtLeast(30L),
                            enabled = true
                        )
                    )
                }
            }
        }

        val combinedCode = "$inlineScript\n$visibleText".lowercase()
        val hasArrowKeys = combinedCode.contains("arrowleft") || combinedCode.contains("arrowright") ||
            combinedCode.contains("arrowup") || combinedCode.contains("arrowdown")
        val hasSwipe = combinedCode.contains("touchstart") || combinedCode.contains("swipe")

        if (suggestedRules.size < 2 && hasArrowKeys) {
            suggestedRules.add(
                PlaybookRule(
                    label = "Keyboard Left Sweep",
                    triggerCondition = "Navigation or dodging left required",
                    actionType = RuleActionType.KEY_PRESS.name,
                    targetX = 0.25,
                    targetY = 0.80,
                    keyCode = "ArrowLeft",
                    priority = 75L,
                    enabled = true
                )
            )
            suggestedRules.add(
                PlaybookRule(
                    label = "Keyboard Right Sweep",
                    triggerCondition = "Navigation or dodging right required",
                    actionType = RuleActionType.KEY_PRESS.name,
                    targetX = 0.75,
                    targetY = 0.80,
                    keyCode = "ArrowRight",
                    priority = 74L,
                    enabled = true
                )
            )
        } else if (suggestedRules.isEmpty() && hasSwipe) {
            suggestedRules.add(
                PlaybookRule(
                    label = "Swipe Advance",
                    triggerCondition = "Primary swipe progression",
                    actionType = RuleActionType.SWIPE_LEFT.name,
                    targetX = 0.50,
                    targetY = 0.50,
                    priority = 70L,
                    enabled = true
                )
            )
        }

        if (suggestedRules.isEmpty()) {
            suggestedRules.add(
                PlaybookRule(
                    label = "Engage Primary Focus",
                    triggerCondition = "Page active and awaiting primary action",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.50,
                    targetY = 0.55,
                    priority = 65L,
                    enabled = true
                )
            )
        }

        val controlsSummary = buildString {
            if (hasArrowKeys) append("Keyboard Arrows / ")
            if (hasSwipe) append("Touch Swipes / ")
            val ctlCount = interactive?.length() ?: 0
            append("$ctlCount DOM interactive targets")
            val cCount = canvases?.length() ?: 0
            if (cCount > 0) append(" • $cCount Canvas surface(s)")
        }

        val memoryHint = memories.firstOrNull()?.insight?.let { " Memory cue: ${it.take(90)}." }.orEmpty()
        val strategySummary = if (telemetry != null) {
            "On-Device Autonomous detected live HUD telemetry (${telemetry.optString("game", resolvedTitle)}) and mapped $controlsSummary.$memoryHint"
        } else {
            "On-Device Autonomous mapped $controlsSummary on $pageUrl and prioritized non-hazard interactive elements.$memoryHint"
        }

        return UnderCodeScanResult(
            gameTitle = resolvedTitle,
            genre = if ((canvases?.length() ?: 0) > 0) "Interactive Canvas" else "Web Utility",
            winCondition = visibleText.take(180).ifBlank { "Interact with primary page targets and execute saved helper rules." },
            controlsSummary = controlsSummary,
            strategySummary = strategySummary,
            domCluesCount = interactive?.length() ?: 0,
            canvasCount = canvases?.length() ?: 0,
            detectedBoxes = detectedBoxes,
            suggestedRules = suggestedRules,
            rawCodeSnippet = inlineScript.take(1200).ifBlank { domAndCodeDump.take(1200) }
        )
    }

    fun decideNextMove(
        pageUrl: String,
        domTelemetry: String,
        activePlaybook: Playbook?,
        activeRules: List<PlaybookRule>,
        memories: List<AiLearningMemory>
    ): AutoPilotStepDecision {
        val step = autonomousStepCounter.getAndIncrement()
        TacticalTelemetryPlanner.deriveDecision(domTelemetry, activeRules, step)?.let { planned ->
            return planned.copy(engineSource = "On-Device Autonomous")
        }

        val root = runCatching { JSONObject(domTelemetry) }.getOrNull()
        val buttons = root?.optJSONArray("buttons") ?: root?.optJSONArray("interactive")
        if (buttons != null && buttons.length() > 0) {
            val candidates = buildList {
                for (i in 0 until buttons.length().coerceAtMost(20)) {
                    val b = buttons.optJSONObject(i) ?: continue
                    val role = b.optString("role", "")
                    if (role.contains("HAZARD", ignoreCase = true)) continue
                    add(b)
                }
            }
            if (candidates.isNotEmpty()) {
                val chosen = candidates[step % candidates.size]
                val cx = chosen.optDouble("cx", 0.5).toFloat().coerceIn(0.05f, 0.95f)
                val cy = chosen.optDouble("cy", 0.5).toFloat().coerceIn(0.05f, 0.95f)
                val label = chosen.optString("text")
                    .ifBlank { chosen.optString("role") }
                    .ifBlank { chosen.optString("id") }
                    .ifBlank { "DOM Control" }
                    .take(28)
                val memNote = memories.firstOrNull { !it.insight.isBlank() }?.insight?.take(48)
                val reason = if (memNote != null) {
                    "Targeting '$label' (${"%.2f".format(cx)}, ${"%.2f".format(cy)}) • Mem: $memNote"
                } else {
                    "Targeting interactive DOM control '$label' at (${"%.2f".format(cx)}, ${"%.2f".format(cy)})"
                }
                return AutoPilotStepDecision(
                    actionType = RuleActionType.TAP,
                    targetX = cx,
                    targetY = cy,
                    reasoning = reason,
                    boxes = listOf(
                        VisionBox(
                            label = label,
                            category = "TARGET",
                            left = (cx - 0.10f).coerceAtLeast(0f),
                            top = (cy - 0.06f).coerceAtLeast(0f),
                            right = (cx + 0.10f).coerceAtMost(1f),
                            bottom = (cy + 0.06f).coerceAtMost(1f),
                            confidence = 0.88f
                        )
                    ),
                    engineSource = "On-Device Autonomous"
                )
            }
        }

        val strategyHint = activePlaybook?.strategySummary?.take(60).orEmpty()
        val scanPattern = listOf(
            RuleActionType.TAP to (0.50f to 0.52f),
            RuleActionType.SWIPE_UP to (0.50f to 0.50f),
            RuleActionType.TAP to (0.28f to 0.65f),
            RuleActionType.TAP to (0.72f to 0.65f)
        )
        val (act, coords) = scanPattern[step % scanPattern.size]
        return AutoPilotStepDecision(
            actionType = act,
            targetX = coords.first,
            targetY = coords.second,
            reasoning = if (strategyHint.isNotBlank()) {
                "Autonomous probe ($pageUrl): $strategyHint"
            } else {
                "Autonomous DOM/canvas pulse #${step + 1} (${act.label})"
            },
            boxes = listOf(
                VisionBox(
                    label = "Focus Probe",
                    category = "CONTROL",
                    left = (coords.first - 0.08f).coerceAtLeast(0f),
                    top = (coords.second - 0.06f).coerceAtLeast(0f),
                    right = (coords.first + 0.08f).coerceAtMost(1f),
                    bottom = (coords.second + 0.06f).coerceAtMost(1f),
                    confidence = 0.78f
                )
            ),
            engineSource = "On-Device Autonomous"
        )
    }

    fun compileTaughtInstruction(
        userInstruction: String,
        pinnedX: Float?,
        pinnedY: Float?
    ): List<PlaybookRule> {
        val text = userInstruction.trim()
        val lower = text.lowercase()
        val tx = (pinnedX ?: 0.5f).toDouble().coerceIn(0.04, 0.96)
        val ty = (pinnedY ?: 0.5f).toDouble().coerceIn(0.04, 0.96)

        val action = when {
            lower.contains("swipe left") -> RuleActionType.SWIPE_LEFT
            lower.contains("swipe right") -> RuleActionType.SWIPE_RIGHT
            lower.contains("swipe up") -> RuleActionType.SWIPE_UP
            lower.contains("swipe down") -> RuleActionType.SWIPE_DOWN
            lower.contains("hold left") || lower.contains("steer left") -> RuleActionType.HOLD_LEFT
            lower.contains("hold right") || lower.contains("steer right") -> RuleActionType.HOLD_RIGHT
            lower.contains("arrowleft") || lower.contains("arrow left") -> RuleActionType.KEY_PRESS
            lower.contains("arrowright") || lower.contains("arrow right") -> RuleActionType.KEY_PRESS
            lower.contains("arrowup") || lower.contains("arrow up") -> RuleActionType.KEY_PRESS
            lower.contains("arrowdown") || lower.contains("arrow down") -> RuleActionType.KEY_PRESS
            lower.contains("space") || lower.contains("enter") -> RuleActionType.KEY_PRESS
            else -> RuleActionType.TAP
        }
        val keyCode = when {
            lower.contains("arrowleft") || lower.contains("arrow left") -> "ArrowLeft"
            lower.contains("arrowright") || lower.contains("arrow right") -> "ArrowRight"
            lower.contains("arrowup") || lower.contains("arrow up") -> "ArrowUp"
            lower.contains("arrowdown") || lower.contains("arrow down") -> "ArrowDown"
            lower.contains("space") -> "Space"
            lower.contains("enter") -> "Enter"
            else -> null
        }

        val rule = PlaybookRule(
            label = text.take(48).ifBlank { "Autonomous Taught Rule" },
            triggerCondition = text.take(240).ifBlank { "Always" },
            actionType = action.name,
            targetX = tx,
            targetY = ty,
            keyCode = keyCode,
            priority = 85L,
            enabled = true
        )
        return listOf(rule)
    }

    fun generatePatch(
        errorSummaryLines: List<String>,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>
    ): AiPatchProposal {
        val joined = errorSummaryLines.joinToString("\n").lowercase()
        val webIssue = joined.contains("webview") || joined.contains("http") || joined.contains("console")
        val stallIssue = joined.contains("stall") || joined.contains("timeout")

        val patchedRules = if (currentRules.isEmpty()) {
            listOf(
                PlaybookRule(
                    label = "Recovery Focus Tap",
                    triggerCondition = "When page stalls or loses focus",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.5,
                    targetY = 0.5,
                    priority = 80L,
                    enabled = true
                )
            )
        } else {
            emptyList()
        }

        val recommendedSpeed = when {
            stallIssue -> AutoPilotSpeed.BALANCED
            webIssue -> AutoPilotSpeed.CAREFUL
            else -> null
        }

        return AiPatchProposal(
            patchTitle = if (webIssue) "WebView Cache & Timing Patch" else "Autonomous Timing Stabilization",
            rootCause = errorSummaryLines.lastOrNull()?.take(260)
                ?: "Transient execution desync detected by On-Device Autonomous Patch Engine.",
            patchType = if (webIssue) "WEBVIEW_SHIELD_FIX" else "ENGINE_TUNING",
            fixSummary = buildString {
                if (webIssue) append("Clears stale WebView cache and lowers step cadence for clean DOM readiness. ")
                if (stallIssue) append("Adjusts reflex interval to prevent frame stalls and refreshes target focus. ")
                if (!webIssue && !stallIssue) append("Re-balances rule priority and reinforces on-device execution stability.")
            }.trim(),
            patchedStrategy = activePlaybook?.strategySummary?.takeIf { it.isNotBlank() }
                ?: "Prioritize verified interactive DOM controls with deterministic stall recovery.",
            patchedRules = patchedRules,
            recommendedSpeed = recommendedSpeed,
            clearWebCache = webIssue,
            confidencePercent = 91
        )
    }

    fun evolveAndUpgrade(
        pageTitle: String,
        activePlaybook: Playbook?,
        currentRules: List<PlaybookRule>,
        experienceLog: List<String>,
        memories: List<AiLearningMemory>
    ): AutoLearnUpgradeResult {
        val errorCount = experienceLog.count { it.contains("ERROR", ignoreCase = true) }
        val topRule = currentRules.maxByOrNull { it.priority }
        val speedRecommendation = if (errorCount > 2) AutoPilotSpeed.BALANCED else AutoPilotSpeed.OVERDRIVE
        val insightText = buildString {
            append("On-Device Autonomous observed ${experienceLog.size} ticks on $pageTitle")
            if (topRule != null) append("; highest-priority action is '${topRule.label}'")
            if (errorCount > 0) append("; mitigated $errorCount transient errors by smoothing cadence")
        }.take(360)

        return AutoLearnUpgradeResult(
            upgradeNotes = "Consolidated ${experienceLog.size} live telemetry events & ${memories.size} memories offline.",
            improvedStrategy = activePlaybook?.strategySummary?.takeIf { it.isNotBlank() }
                ?: "Execute prioritized rules with DOM target lock and adaptive Overdrive pacing.",
            upgradedRules = emptyList(),
            recommendedSpeed = speedRecommendation,
            extractedMemories = listOf(
                LearningMemoryDraft(
                    memoryType = if (errorCount > 0) LearningMemoryType.PATCH_FIX else LearningMemoryType.WIN_TACTIC,
                    insight = insightText,
                    confidence = 87L
                )
            )
        )
    }
}
