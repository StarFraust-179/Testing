package com.example.browser

import com.example.model.AutoPilotStepDecision
import com.example.model.PlaybookRule
import com.example.model.RuleActionType
import com.example.model.VisionBox
import org.json.JSONObject

object TacticalTelemetryPlanner {

    fun deriveDecision(
        telemetryJson: String,
        activeRules: List<PlaybookRule>,
        moveCount: Int
    ): AutoPilotStepDecision? {
        val root = runCatching { JSONObject(telemetryJson) }.getOrNull() ?: return null
        val tel = root.optJSONObject("telemetry") ?: return null
        val gameName = tel.optString("game", "")

        return when {
            gameName.contains("Neon Brick Breaker", ignoreCase = true) -> {
                val ballX = tel.optDouble("ballX", 0.5).toFloat().coerceIn(0.08f, 0.92f)
                val ballY = tel.optDouble("ballY", 0.5).toFloat().coerceIn(0.08f, 0.92f)
                val paddleX = tel.optDouble("paddleCenterX", 0.5).toFloat().coerceIn(0.08f, 0.92f)
                val diff = ballX - paddleX
                val (act, tx, ty, desc) = when {
                    diff > 0.035f -> listOf(RuleActionType.TAP, 0.78f, 0.90f, "Ball x=${"%.2f".format(ballX)} > paddle -> RIGHT")
                    diff < -0.035f -> listOf(RuleActionType.TAP, 0.22f, 0.90f, "Ball x=${"%.2f".format(ballX)} < paddle -> LEFT")
                    else -> listOf(RuleActionType.TAP, ballX, 0.58f, "Locked on ball x=${"%.2f".format(ballX)}")
                }
                val boxes = listOf(
                    VisionBox("Ball", "TARGET", (ballX - 0.04f).coerceAtLeast(0f), (ballY - 0.04f).coerceAtLeast(0f), (ballX + 0.04f).coerceAtMost(1f), (ballY + 0.04f).coerceAtMost(1f)),
                    VisionBox("Paddle", "PLAYER", (paddleX - 0.12f).coerceAtLeast(0f), 0.78f, (paddleX + 0.12f).coerceAtMost(1f), 0.85f)
                )
                AutoPilotStepDecision(
                    actionType = act as RuleActionType,
                    targetX = tx as Float,
                    targetY = ty as Float,
                    reasoning = desc as String,
                    boxes = boxes,
                    engineSource = "HUD Telemetry"
                )
            }

            gameName.contains("Starfighter Dodge", ignoreCase = true) -> {
                val lanesArr = tel.optJSONArray("lanes") ?: return null
                val shipLane = tel.optInt("shipLane", 1)
                var bestLane = shipLane
                var bestScore = -999f
                val boxes = mutableListOf<VisionBox>()
                val laneCenters = listOf(0.20f, 0.50f, 0.80f)

                for (i in 0 until lanesArr.length()) {
                    val laneObj = lanesArr.optJSONObject(i) ?: continue
                    val laneIdx = laneObj.optInt("lane", i).coerceIn(0, 2)
                    val type = laneObj.optString("type", "clear")
                    val yNorm = laneObj.optDouble("yNorm", 0.0).toFloat()
                    val laneScore = when (type) {
                        "meteor" -> -100f * (0.3f + yNorm)
                        "core" -> 80f * (0.4f + yNorm)
                        else -> 25f
                    } - if (laneIdx == shipLane) 0f else 3f
                    if (laneScore > bestScore) {
                        bestScore = laneScore
                        bestLane = laneIdx
                    }
                    if (type != "clear") {
                        val cx = laneCenters[laneIdx]
                        boxes.add(
                            VisionBox(
                                label = if (type == "meteor") "Meteor" else "Energy Core",
                                category = if (type == "meteor") "HAZARD" else "TARGET",
                                left = cx - 0.08f,
                                top = (yNorm - 0.05f).coerceIn(0.1f, 0.85f),
                                right = cx + 0.08f,
                                bottom = (yNorm + 0.05f).coerceIn(0.15f, 0.90f)
                            )
                        )
                    }
                }
                val shipCx = laneCenters[shipLane]
                boxes.add(VisionBox("Starfighter", "PLAYER", shipCx - 0.08f, 0.72f, shipCx + 0.08f, 0.82f))
                val targetX = laneCenters[bestLane]
                AutoPilotStepDecision(
                    actionType = RuleActionType.TAP,
                    targetX = targetX,
                    targetY = 0.91f,
                    reasoning = "Choosing safest Lane ${bestLane + 1} (avoiding meteors, grabbing cores)",
                    boxes = boxes,
                    engineSource = "HUD Telemetry"
                )
            }

            gameName.contains("Rune Target Blitz", ignoreCase = true) -> {
                val buttons = root.optJSONArray("buttons")
                var targetX = 0.5f
                var targetY = 0.5f
                val boxes = mutableListOf<VisionBox>()
                if (buttons != null) {
                    for (i in 0 until buttons.length()) {
                        val b = buttons.optJSONObject(i) ?: continue
                        val role = b.optString("role", "")
                        val cx = b.optDouble("cx", 0.5).toFloat()
                        val cy = b.optDouble("cy", 0.5).toFloat()
                        if (role == "ENERGY_TARGET") {
                            targetX = cx
                            targetY = cy
                            boxes.add(VisionBox("Energy Rune", "TARGET", (cx - 0.12f).coerceAtLeast(0f), (cy - 0.08f).coerceAtLeast(0f), (cx + 0.12f).coerceAtMost(1f), (cy + 0.08f).coerceAtMost(1f)))
                        } else if (role == "HAZARD") {
                            boxes.add(VisionBox("Hazard", "HAZARD", (cx - 0.12f).coerceAtLeast(0f), (cy - 0.08f).coerceAtLeast(0f), (cx + 0.12f).coerceAtMost(1f), (cy + 0.08f).coerceAtMost(1f)))
                        }
                    }
                }
                AutoPilotStepDecision(
                    actionType = RuleActionType.TAP,
                    targetX = targetX,
                    targetY = targetY,
                    reasoning = "Locking onto glowing green Energy Rune at (${"%.2f".format(targetX)}, ${"%.2f".format(targetY)})",
                    boxes = boxes,
                    engineSource = "HUD Telemetry"
                )
            }

            gameName.contains("Cyber Grid 2048", ignoreCase = true) -> {
                val dirs = listOf("ArrowDown", "ArrowLeft", "ArrowDown", "ArrowRight", "ArrowUp")
                val moveIdx = moveCount % dirs.size
                val key = dirs[moveIdx]
                val (tx, ty) = when (key) {
                    "ArrowDown" -> 0.50f to 0.90f
                    "ArrowLeft" -> 0.22f to 0.90f
                    "ArrowRight" -> 0.78f to 0.90f
                    else -> 0.50f to 0.78f
                }
                AutoPilotStepDecision(
                    actionType = RuleActionType.KEY_PRESS,
                    targetX = tx,
                    targetY = ty,
                    keyCode = key,
                    reasoning = "Corner-stacking 2048 strategy -> $key",
                    boxes = listOf(VisionBox("2048 Board", "PLAYER", 0.10f, 0.22f, 0.90f, 0.68f)),
                    engineSource = "HUD Telemetry"
                )
            }

            activeRules.any { it.enabled } -> {
                val enabledRules = activeRules.filter { it.enabled }.sortedByDescending { it.priority }
                val chosen = enabledRules[moveCount % enabledRules.size]
                AutoPilotStepDecision(
                    actionType = chosen.parsedActionType,
                    targetX = chosen.targetX.toFloat(),
                    targetY = chosen.targetY.toFloat(),
                    keyCode = chosen.keyCode,
                    reasoning = "Executing taught rule: ${chosen.label} (${chosen.triggerCondition})",
                    boxes = listOf(
                        VisionBox(
                            label = chosen.label,
                            category = "CONTROL",
                            left = (chosen.targetX.toFloat() - 0.09f).coerceAtLeast(0f),
                            top = (chosen.targetY.toFloat() - 0.06f).coerceAtLeast(0f),
                            right = (chosen.targetX.toFloat() + 0.09f).coerceAtMost(1f),
                            bottom = (chosen.targetY.toFloat() + 0.06f).coerceAtMost(1f)
                        )
                    ),
                    engineSource = "Taught Playbook"
                )
            }

            else -> null
        }
    }
}
