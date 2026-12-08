package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.OverlayerMode
import com.example.model.VisionActionPulse
import com.example.model.VisionBox
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonAmber

@Composable
fun VisionOverlayCanvas(
    overlayerMode: OverlayerMode,
    hudVisible: Boolean,
    visionBoxes: List<VisionBox>,
    lastActionPulse: VisionActionPulse?,
    pinnedTeachX: Float?,
    pinnedTeachY: Float?,
    coPlayerThought: String,
    movesCount: Int,
    onTeachTap: (Float, Float) -> Unit,
    onToggleHudVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hudPulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    val scanLineY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanLine"
    )

    val boxModifier = if (overlayerMode == OverlayerMode.TEACH) {
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.coerceAtLeast(1)
                    val h = size.height.coerceAtLeast(1)
                    onTeachTap(offset.x / w.toFloat(), offset.y / h.toFloat())
                }
            }
    } else {
        modifier.fillMaxSize()
    }

    Box(modifier = boxModifier) {
        if (hudVisible) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Tactical scan line & perimeter brackets during Auto-Pilot or Teach mode
                if (overlayerMode == OverlayerMode.AUTO_PILOT) {
                    val sy = scanLineY * h
                    drawLine(
                        color = ElectricCyan.copy(alpha = 0.22f),
                        start = Offset(0f, sy),
                        end = Offset(w, sy),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawRect(
                        color = ElectricCyan.copy(alpha = 0.35f),
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(w - 8.dp.toPx(), h - 8.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                } else if (overlayerMode == OverlayerMode.TEACH) {
                    drawRect(
                        color = NeonAmber.copy(alpha = 0.45f),
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(w - 8.dp.toPx(), h - 8.dp.toPx()),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                        )
                    )
                }

                // Bounding boxes detected by Ollama Local Vision or HUD Telemetry
                visionBoxes.forEach { box ->
                    val boxColor = when (box.category.uppercase()) {
                        "PLAYER" -> ElectricCyan
                        "TARGET" -> CyberEmerald
                        "HAZARD" -> CrimsonAlert
                        "CONTROL" -> NeonAmber
                        else -> ElectricViolet
                    }
                    val left = box.left * w
                    val top = box.top * h
                    val bw = ((box.right - box.left) * w).coerceAtLeast(18f)
                    val bh = ((box.bottom - box.top) * h).coerceAtLeast(18f)

                    drawRect(
                        color = boxColor.copy(alpha = 0.12f),
                        topLeft = Offset(left, top),
                        size = Size(bw, bh)
                    )
                    drawRect(
                        color = boxColor.copy(alpha = 0.85f),
                        topLeft = Offset(left, top),
                        size = Size(bw, bh),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Live Auto-Pilot action pulse & crosshair
                if (lastActionPulse != null) {
                    val px = lastActionPulse.x * w
                    val py = lastActionPulse.y * h
                    val ringRadius = (16.dp.toPx() + 24.dp.toPx() * pulseFraction)
                    drawCircle(
                        color = ElectricCyan.copy(alpha = (1f - pulseFraction) * 0.85f),
                        radius = ringRadius,
                        center = Offset(px, py),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = CyberEmerald,
                        radius = 7.dp.toPx(),
                        center = Offset(px, py)
                    )
                    drawLine(
                        color = ElectricCyan.copy(alpha = 0.7f),
                        start = Offset(px - 18.dp.toPx(), py),
                        end = Offset(px + 18.dp.toPx(), py),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = ElectricCyan.copy(alpha = 0.7f),
                        start = Offset(px, py - 18.dp.toPx()),
                        end = Offset(px, py + 18.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // Pinned Teach target crosshair
                if (overlayerMode == OverlayerMode.TEACH && pinnedTeachX != null && pinnedTeachY != null) {
                    val tx = pinnedTeachX * w
                    val ty = pinnedTeachY * h
                    drawCircle(
                        color = NeonAmber.copy(alpha = 0.28f),
                        radius = 22.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = NeonAmber,
                        radius = 12.dp.toPx(),
                        center = Offset(tx, ty),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = NeonAmber,
                        radius = 4.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                }
            }

            // Floating labels for vision boxes
            visionBoxes.take(6).forEach { box ->
                val chipColor = when (box.category.uppercase()) {
                    "PLAYER" -> ElectricCyan
                    "TARGET" -> CyberEmerald
                    "HAZARD" -> CrimsonAlert
                    "CONTROL" -> NeonAmber
                    else -> ElectricViolet
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = (box.left * 280).dp.coerceIn(4.dp, 240.dp),
                            top = (box.top * 420).dp.coerceIn(4.dp, 380.dp)
                        )
                ) {
                    Surface(
                        color = Color(0xCC070B14),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = box.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = chipColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        // Top Live Co-Player HUD Pill + Visibility Toggle
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xD90B1222),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        when (overlayerMode) {
                            OverlayerMode.AUTO_PILOT -> ElectricCyan
                            OverlayerMode.TEACH -> NeonAmber
                            OverlayerMode.WATCH -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    color = when (overlayerMode) {
                                        OverlayerMode.AUTO_PILOT -> CyberEmerald
                                        OverlayerMode.TEACH -> NeonAmber
                                        OverlayerMode.WATCH -> ElectricCyan
                                    },
                                    shape = CircleShape
                                )
                        )
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = when (overlayerMode) {
                                OverlayerMode.AUTO_PILOT -> ElectricCyan
                                OverlayerMode.TEACH -> NeonAmber
                                OverlayerMode.WATCH -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (overlayerMode == OverlayerMode.AUTO_PILOT) {
                                "[$movesCount] $coPlayerThought"
                            } else {
                                coPlayerThought
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleHudVisibility,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(40.dp)
                        .background(Color(0xCC0B1222), CircleShape)
                        .testTag("toggle_hud_overlay_button")
                ) {
                    Icon(
                        imageVector = if (hudVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (hudVisible) "Hide vision overlay" else "Show vision overlay",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
