package com.xiaozhi.tv.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.xiaozhi.tv.domain.DeviceState
import com.xiaozhi.tv.ui.theme.*
import kotlin.math.sin

/**
 * Animated waveform / pulse visualization that changes based on device state.
 *   - IDLE:       Subtle breathing dot
 *   - LISTENING:  Green audio waveform bars
 *   - SPEAKING:   Orange pulsing wave
 *   - CONNECTING: Amber spinning dots
 */
@Composable
fun WaveformAnimation(
    state: DeviceState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    DeviceState.LISTENING -> 1200
                    DeviceState.SPEAKING -> 1500
                    DeviceState.CONNECTING -> 2000
                    else -> 3000
                },
                easing = LinearEasing
            )
        ),
        label = "phase"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val color = when (state) {
        DeviceState.IDLE -> Idle
        DeviceState.LISTENING -> Listening
        DeviceState.SPEAKING -> Speaking
        DeviceState.CONNECTING -> Connecting
        DeviceState.ERROR -> ErrorRed
    }

    Canvas(modifier = modifier.size(200.dp)) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val barCount = 12
        val barWidth = size.width / (barCount * 2.5f)
        val maxBarHeight = size.height * 0.7f

        when (state) {
            DeviceState.LISTENING, DeviceState.SPEAKING -> {
                // Audio waveform bars
                for (i in 0 until barCount) {
                    val x = centerX + (i - barCount / 2f) * barWidth * 2.2f
                    val radians = Math.toRadians((phase + i * 30.0))
                    val heightFactor = (sin(radians).toFloat() + 1f) / 2f
                    val h = maxBarHeight * 0.15f + maxBarHeight * 0.85f * heightFactor
                    val alpha = 0.5f + 0.5f * heightFactor

                    drawLine(
                        color = color.copy(alpha = alpha),
                        start = Offset(x, centerY - h / 2),
                        end = Offset(x, centerY + h / 2),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round
                    )
                }
            }

            DeviceState.CONNECTING -> {
                // Spinning dots
                for (i in 0 until 8) {
                    val angle = Math.toRadians((phase + i * 45.0))
                    val radius = size.minDimension * 0.3f
                    val x = centerX + (radius * kotlin.math.cos(angle)).toFloat()
                    val y = centerY + (radius * sin(angle)).toFloat()
                    val dotAlpha = ((i + 1) / 8f) * 0.8f + 0.2f

                    drawCircle(
                        color = color.copy(alpha = dotAlpha),
                        radius = barWidth * 1.2f,
                        center = Offset(x, y)
                    )
                }
            }

            else -> {
                // Idle: breathing center dot
                val r = size.minDimension * 0.08f * breathe + size.minDimension * 0.04f
                drawCircle(
                    color = color.copy(alpha = breathe * 0.6f + 0.2f),
                    radius = r * 2.5f,
                    center = Offset(centerX, centerY)
                )
                drawCircle(
                    color = color,
                    radius = r,
                    center = Offset(centerX, centerY)
                )
            }
        }
    }
}
