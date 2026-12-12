package com.vipin77h.jarvis.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.ui.theme.JarvisAmberWarning
import com.vipin77h.jarvis.ui.theme.JarvisBorderBlue
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisDeepNavy
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisIndigoPulse
import com.vipin77h.jarvis.ui.theme.JarvisPanelNavy
import kotlin.math.sin

@Composable
fun JarvisCoreOrb(
    status: AssistantVoiceStatus,
    amplitude: Float,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 156.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_transition")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantVoiceStatus.IDLE -> 11000
                    AssistantVoiceStatus.WAKE_STANDBY -> 7500
                    AssistantVoiceStatus.LISTENING -> 3800
                    AssistantVoiceStatus.THINKING -> 2200
                    AssistantVoiceStatus.SEARCHING -> 1900
                    AssistantVoiceStatus.EXECUTING -> 1600
                    AssistantVoiceStatus.SPEAKING -> 3200
                    AssistantVoiceStatus.INTERRUPTED -> 4500
                    AssistantVoiceStatus.ERROR -> 9000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "orb_amp"
    )

    val activeAccent = when (status) {
        AssistantVoiceStatus.IDLE -> JarvisElectricBlue
        AssistantVoiceStatus.WAKE_STANDBY -> JarvisIndigoPulse
        AssistantVoiceStatus.LISTENING -> JarvisCyanGlow
        AssistantVoiceStatus.THINKING -> JarvisAmberWarning
        AssistantVoiceStatus.SEARCHING -> JarvisCyanGlow
        AssistantVoiceStatus.EXECUTING -> JarvisElectricBlue
        AssistantVoiceStatus.SPEAKING -> JarvisEmeraldOk
        AssistantVoiceStatus.INTERRUPTED -> JarvisAmberWarning
        AssistantVoiceStatus.ERROR -> com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(orbSize)
                .clip(CircleShape)
                .clickable(onClick = onToggleVoice)
                .testTag("jarvis_orb_button")
                .semantics {
                    contentDescription = if (status == AssistantVoiceStatus.LISTENING) {
                        "Stop JARVIS listening"
                    } else {
                        "Activate JARVIS voice command"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (size.minDimension / 2f) * 0.78f * (pulse + smoothAmp * 0.12f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.34f + smoothAmp * 0.25f),
                            JarvisIndigoPulse.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )

                // Outer segmented HUD arc
                drawArc(
                    color = activeAccent.copy(alpha = 0.75f),
                    startAngle = rotation,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 2f, baseRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = JarvisIndigoPulse.copy(alpha = 0.65f),
                    startAngle = rotation + 180f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 2f, baseRadius * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Inner ring
                val innerRadius = baseRadius * 0.74f
                drawArc(
                    color = activeAccent.copy(alpha = 0.55f),
                    startAngle = -rotation * 1.4f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = androidx.compose.ui.geometry.Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Core disc
                drawCircle(
                    color = JarvisDeepNavy,
                    radius = innerRadius * 0.78f,
                    center = center
                )
                drawCircle(
                    color = activeAccent.copy(alpha = 0.35f),
                    radius = innerRadius * 0.78f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Icon(
                imageVector = if (status == AssistantVoiceStatus.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = null,
                tint = activeAccent,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        StatusPill(status = status, accent = activeAccent)

        if (status == AssistantVoiceStatus.LISTENING ||
            status == AssistantVoiceStatus.SPEAKING ||
            status == AssistantVoiceStatus.WAKE_STANDBY
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            SubtleWaveformBar(
                amplitude = when (status) {
                    AssistantVoiceStatus.SPEAKING -> 0.55f
                    AssistantVoiceStatus.WAKE_STANDBY -> smoothAmp.coerceAtLeast(0.08f)
                    else -> smoothAmp.coerceAtLeast(0.18f)
                },
                accent = activeAccent,
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(22.dp)
            )
        }
    }
}

@Composable
private fun StatusPill(status: AssistantVoiceStatus, accent: Color) {
    val label = when (status) {
            AssistantVoiceStatus.IDLE -> "STANDBY · TAP TO SPEAK"
        AssistantVoiceStatus.WAKE_STANDBY -> "WAKE STANDBY · SAY \"HEY JARVIS\""
        AssistantVoiceStatus.LISTENING -> "MIC ACTIVE · LISTENING"
        AssistantVoiceStatus.THINKING -> "PROCESSING..."
        AssistantVoiceStatus.SEARCHING -> "SEARCHING..."
        AssistantVoiceStatus.EXECUTING -> "EXECUTING ACTION..."
        AssistantVoiceStatus.SPEAKING -> "SPEAKING RESPONSE"
        AssistantVoiceStatus.INTERRUPTED -> "INTERRUPTED · LISTENING"
        AssistantVoiceStatus.ERROR -> "VOICE ISSUE · TAP TO RETRY"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(JarvisPanelNavy)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent
        )
    }
}

@Composable
fun SubtleWaveformBar(
    amplitude: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing)
        ),
        label = "wave_phase"
    )
    Canvas(modifier = modifier) {
        val barCount = 18
        val spacing = size.width / barCount
        val midY = size.height / 2f
        for (i in 0 until barCount) {
            val wave = kotlin.math.abs(sin(phase + i * 0.45f))
            val barHalfHeight = (size.height * 0.44f * (0.25f + wave * amplitude)).coerceAtLeast(2.dp.toPx())
            val x = i * spacing + spacing / 2f
            drawLine(
                color = accent.copy(alpha = 0.85f),
                start = Offset(x, midY - barHalfHeight),
                end = Offset(x, midY + barHalfHeight),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun JarvisHudCard(
    modifier: Modifier = Modifier,
    borderColor: Color = JarvisBorderBlue,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        JarvisPanelNavy.copy(alpha = 0.96f),
                        JarvisDeepNavy.copy(alpha = 0.96f)
                    )
                )
            )
            .border(1.dp, borderColor.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .padding(16.dp)
    ) {
        content()
    }
}
