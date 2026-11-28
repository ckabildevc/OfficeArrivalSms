package com.example.officearrival.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Fades and slides its content in, [index] * 90ms after first composition. */
@Composable
fun Staggered(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 90L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 6 }
    ) { content() }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 3.dp
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** Gradient hero with pulsing radar rings; rings pulse only while [armed]. */
@Composable
fun RadarHero(armed: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "radar")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "phase"
    )
    val base by animateColorAsState(if (armed) Indigo else Slate, tween(700), label = "base")
    val accent by animateColorAsState(if (armed) Teal else Color(0xFFCBD5E1), tween(700), label = "accent")
    val bounce = if (armed) 1f + 0.07f * sin(phase * 2f * PI.toFloat()) else 1f

    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(base, lerp(base, accent, 0.55f)))),
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    for (i in 0 until 3) {
                        val p = (phase + i / 3f) % 1f
                        val alpha = if (armed) (1f - p) * 0.55f else 0.12f
                        drawCircle(
                            color = accent.copy(alpha = alpha),
                            radius = if (armed) p * maxR else maxR * (0.45f + 0.18f * i),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    drawCircle(Color.White.copy(alpha = 0.22f), radius = maxR * 0.34f)
                }
                Text("🏢", fontSize = 40.sp, modifier = Modifier.scale(bounce))
            }
            Spacer(Modifier.height(8.dp))
            Text("Office Arrival SMS", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                Text(
                    if (armed) "● Armed - watching for your arrival" else "○ Off",
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** A setup checklist row; the tick springs in when [done]. */
@Composable
fun StepRow(emoji: String, title: String, subtitle: String, done: Boolean, onClick: () -> Unit) {
    val tick by animateFloatAsState(
        if (done) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "tick"
    )
    val container by animateColorAsState(
        if (done) MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
        else MaterialTheme.colorScheme.surfaceVariant,
        tween(400), label = "container"
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(container)
            .clickable(enabled = !done, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            if (!done) Text(emoji, fontSize = 18.sp)
            Text("✓", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary, modifier = Modifier.scale(tick))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!done) Text("Fix ›", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

/** Live preview of the SMS as a chat bubble. */
@Composable
fun SmsBubble(text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            shape = RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.animateContentSize()
        ) {
            Text(
                text.ifBlank { "..." }, color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

/** Big on/off button with press feedback and a colour/label transition. */
@Composable
fun ArmButton(armed: Boolean, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
    val color by animateColorAsState(if (armed) Coral else Indigo, tween(500), label = "armColor")
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggle()
        },
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().height(60.dp).scale(scale)
    ) {
        Text(
            if (armed) "Turn automation OFF" else "Arm automation  🚀",
            fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
    }
}

private class Particle(
    val angle: Float, val speed: Float, val color: Color, val size: Float, val spin: Float
)

private val ConfettiColors = listOf(Indigo, Teal, Coral, Color(0xFFFBBF24), Color(0xFF60A5FA))

/** Full-screen confetti burst; a new burst plays each time [trigger] increases. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        List(70) {
            Particle(
                angle = Random.nextFloat() * 2f * PI.toFloat(),
                speed = 0.35f + Random.nextFloat() * 0.8f,
                color = ConfettiColors.random(),
                size = 10f + Random.nextFloat() * 14f,
                spin = Random.nextFloat() * 2f - 1f
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1800, easing = LinearOutSlowInEasing))
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        if (p < 1f) {
            val cx = size.width / 2f
            val cy = size.height * 0.30f
            for (pt in particles) {
                val dist = pt.speed * size.minDimension * 0.65f * p
                val x = cx + cos(pt.angle) * dist
                val y = cy + sin(pt.angle) * dist + 700f * p * p
                rotate(degrees = pt.spin * 540f * p, pivot = Offset(x, y)) {
                    drawRect(
                        color = pt.color.copy(alpha = 1f - p),
                        topLeft = Offset(x, y),
                        size = Size(pt.size, pt.size * 0.55f)
                    )
                }
            }
        }
    }
}
