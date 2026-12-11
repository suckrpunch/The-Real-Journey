package com.newjourney.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.newjourney.core.designsystem.component.rememberCover
import com.newjourney.core.designsystem.living.breathe
import com.newjourney.core.designsystem.living.phase
import com.newjourney.core.designsystem.living.rememberReduceMotion
import com.newjourney.core.designsystem.living.rememberSeconds
import com.newjourney.core.designsystem.living.sway
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The picture above each page of the meditation explanation ([page] 0–3), drawn in code in the
 * app's colours and gently alive. An image in assets/covers named "intro-1.webp" … "intro-4.webp"
 * replaces the drawing of that page, so illustrations can be swapped without touching this code.
 * Decorative: screen readers skip it. With "Remove animations" on, it stands still.
 */
@Composable
fun IntroIllustration(page: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    val colors = MaterialTheme.colorScheme
    val backdrop = Brush.verticalGradient(
        listOf(colors.surfaceContainer, lerp(colors.surfaceContainer, colors.primaryContainer, 0.55f)),
    )
    Box(modifier.height(220.dp).clip(shape).background(backdrop)) {
        val image = rememberCover("intro-${page + 1}")
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val reduceMotion = rememberReduceMotion()
            val seconds by rememberSeconds(!reduceMotion)
            // A still moment that reads well when animations are off.
            val t = if (reduceMotion) 1.6f else seconds
            val ink = IntroInk(
                accent = colors.primary,
                surface = colors.surface,
                quiet = colors.onSurfaceVariant,
            )
            Canvas(Modifier.fillMaxSize()) {
                when (page) {
                    0 -> drawStillness(t, ink)
                    1 -> drawBenefits(t, ink)
                    2 -> drawBreath(t, ink)
                    else -> drawBowl(t, ink)
                }
            }
        }
    }
}

private data class IntroInk(val accent: Color, val surface: Color, val quiet: Color)

/** A soft four-pointed star, like the stars of the logo. */
private fun DrawScope.sparkle(center: Offset, radius: Float, color: Color) {
    val r = radius
    val k = r * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x + k, center.y - k, center.x + r, center.y)
        quadraticTo(center.x + k, center.y + k, center.x, center.y + r)
        quadraticTo(center.x - k, center.y + k, center.x - r, center.y)
        quadraticTo(center.x - k, center.y - k, center.x, center.y - r)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.glowAt(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

/** 1. What is meditation: someone sitting quietly, breathing, in a soft halo. */
private fun DrawScope.drawStillness(t: Float, ink: IntroInk) {
    val u = size.height
    val cx = size.width / 2f
    val b = breathe(t, period = 8f)
    glowAt(Offset(cx, 0.46f * u), 0.46f * u, ink.accent, 0.10f + 0.10f * b)
    drawCircle(ink.accent.copy(alpha = 0.10f + 0.06f * b), radius = (0.33f + 0.012f * b) * u, center = Offset(cx, 0.46f * u), style = Stroke(0.006f * u))

    listOf(Offset(0.2f, 0.24f) to 0f, Offset(0.8f, 0.2f) to 0.35f, Offset(0.84f, 0.58f) to 0.7f).forEach { (p, offset) ->
        val tw = breathe(t, period = 5f, offset = offset)
        sparkle(Offset(p.x * size.width, p.y * u), 0.026f * u * (0.8f + 0.3f * tw), ink.accent.copy(alpha = 0.35f + 0.45f * tw))
    }

    // Breathing: the body rises a little on every in-breath.
    scale(scaleX = 1f, scaleY = 1f + 0.02f * b, pivot = Offset(cx, 0.72f * u)) {
        drawCircle(ink.accent, radius = 0.068f * u, center = Offset(cx, 0.29f * u))
        val torso = Path().apply {
            moveTo(cx - 0.05f * u, 0.375f * u)
            cubicTo(cx - 0.15f * u, 0.39f * u, cx - 0.165f * u, 0.55f * u, cx - 0.145f * u, 0.65f * u)
            lineTo(cx + 0.145f * u, 0.65f * u)
            cubicTo(cx + 0.165f * u, 0.55f * u, cx + 0.15f * u, 0.39f * u, cx + 0.05f * u, 0.375f * u)
            close()
        }
        drawPath(torso, ink.accent)
    }
    // Crossed legs, arms resting, hands on the knees.
    drawRoundRect(
        ink.accent,
        topLeft = Offset(cx - 0.27f * u, 0.63f * u),
        size = Size(0.54f * u, 0.12f * u),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.06f * u),
    )
    listOf(-1f, 1f).forEach { side ->
        drawLine(
            ink.accent,
            start = Offset(cx + side * 0.115f * u, 0.43f * u),
            end = Offset(cx + side * 0.215f * u, 0.64f * u),
            strokeWidth = 0.05f * u,
            cap = StrokeCap.Round,
        )
        drawCircle(lerp(ink.accent, ink.surface, 0.3f), radius = 0.026f * u, center = Offset(cx + side * 0.225f * u, 0.655f * u))
    }
}

/** 2. What it can do: three gentle bubbles for sleep, calm and focus. */
private fun DrawScope.drawBenefits(t: Float, ink: IntroInk) {
    val r = min(0.19f * size.height, 0.13f * size.width)
    val xs = listOf(0.2f, 0.5f, 0.8f)
    xs.forEachIndexed { i, fx ->
        val center = Offset(fx * size.width, 0.5f * size.height + sway(t, period = 6f, offset = i * 0.3f) * 0.025f * size.height)
        glowAt(center, r * 1.7f, ink.accent, 0.12f)
        drawCircle(ink.surface.copy(alpha = 0.92f), radius = r, center = center)
        val s = r * 0.5f
        when (i) {
            // Sleep: a crescent moon with a small star.
            0 -> {
                drawCircle(ink.accent, radius = s, center = center)
                drawCircle(ink.surface, radius = s * 0.86f, center = center + Offset(s * 0.48f, -s * 0.32f))
                val tw = breathe(t, period = 4f)
                sparkle(center + Offset(s * 0.75f, s * 0.55f), s * 0.28f, ink.accent.copy(alpha = 0.4f + 0.5f * tw))
            }
            // Calm: a leaf that sways.
            1 -> rotate(degrees = 6f * sway(t, period = 5f), pivot = center) {
                val leaf = Path().apply {
                    moveTo(center.x - s * 0.8f, center.y + s * 0.8f)
                    quadraticTo(center.x - s * 0.95f, center.y - s * 0.95f, center.x + s * 0.8f, center.y - s * 0.8f)
                    quadraticTo(center.x + s * 0.95f, center.y + s * 0.95f, center.x - s * 0.8f, center.y + s * 0.8f)
                    close()
                }
                drawPath(leaf, ink.accent)
                drawLine(
                    ink.surface,
                    start = center + Offset(-s * 0.6f, s * 0.6f),
                    end = center + Offset(s * 0.55f, -s * 0.55f),
                    strokeWidth = s * 0.08f,
                    cap = StrokeCap.Round,
                )
            }
            // Focus and energy: a small sun, its rays turning slowly.
            else -> {
                drawCircle(ink.accent, radius = s * 0.45f, center = center)
                val turn = phase(t, period = 24f) * 2f * PI.toFloat()
                repeat(8) { k ->
                    val a = turn + k * PI.toFloat() / 4f
                    drawLine(
                        ink.accent,
                        start = center + Offset(cos(a), sin(a)) * (s * 0.66f),
                        end = center + Offset(cos(a), sin(a)) * (s * 0.95f),
                        strokeWidth = s * 0.12f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/** 3. How: a circle that breathes in (4 s) and out (6 s), and a thought that drifts away. */
private fun DrawScope.drawBreath(t: Float, ink: IntroInk) {
    val u = size.height
    val center = Offset(size.width * 0.46f, 0.52f * u)
    val p = phase(t, period = 10f)
    val b = if (p < 0.4f) smooth(p / 0.4f) else 1f - smooth((p - 0.4f) / 0.6f)
    drawCircle(ink.accent.copy(alpha = 0.12f), radius = 0.40f * u * (0.72f + 0.28f * b), center = center)
    drawCircle(ink.accent.copy(alpha = 0.22f), radius = 0.28f * u * (0.72f + 0.28f * b), center = center)
    drawCircle(ink.accent.copy(alpha = 0.9f), radius = 0.15f * u * (0.78f + 0.22f * b), center = center)

    // A thought: it appears, drifts off and fades; attention returns to the breath.
    val q = phase(t, period = 8f)
    val alpha = when {
        q < 0.15f -> q / 0.15f
        q > 0.6f -> (1f - (q - 0.6f) / 0.4f).coerceAtLeast(0f)
        else -> 1f
    } * 0.75f
    val start = Offset(size.width * 0.7f, 0.36f * u)
    val end = Offset(size.width * 0.9f, 0.14f * u)
    val at = start + (end - start) * smooth(q)
    val cloud = ink.quiet.copy(alpha = alpha * 0.55f)
    drawCircle(cloud, radius = 0.045f * u, center = at + Offset(-0.055f * u, 0.01f * u))
    drawCircle(cloud, radius = 0.062f * u, center = at)
    drawCircle(cloud, radius = 0.045f * u, center = at + Offset(0.058f * u, 0.012f * u))
    drawCircle(cloud, radius = 0.018f * u, center = at + Offset(-0.1f * u, 0.09f * u))
    drawCircle(cloud, radius = 0.011f * u, center = at + Offset(-0.135f * u, 0.13f * u))
}

/** 4. A first time: a singing bowl whose sound spreads out in soft rings. */
private fun DrawScope.drawBowl(t: Float, ink: IntroInk) {
    val u = size.height
    val cx = size.width / 2f
    val rimY = 0.58f * u
    val bw = 0.22f * u

    repeat(3) { k ->
        val p = phase(t, period = 4.5f, offset = k / 3f)
        val radius = bw * (1.05f + 1.5f * p)
        drawArc(
            ink.accent.copy(alpha = (1f - p) * 0.45f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - radius, rimY - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = 0.012f * u, cap = StrokeCap.Round),
        )
    }
    // Cushion, bowl and its lighter rim.
    drawRoundRect(
        ink.accent.copy(alpha = 0.3f),
        topLeft = Offset(cx - bw * 0.85f, rimY + 0.16f * u),
        size = Size(bw * 1.7f, 0.07f * u),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.035f * u),
    )
    val bowl = Path().apply {
        moveTo(cx - bw, rimY)
        cubicTo(cx - bw, rimY + 0.26f * u, cx + bw, rimY + 0.26f * u, cx + bw, rimY)
        close()
    }
    drawPath(bowl, ink.accent)
    drawOval(lerp(ink.accent, ink.surface, 0.35f), topLeft = Offset(cx - bw, rimY - 0.03f * u), size = Size(bw * 2, 0.06f * u))
    // The striker, resting against the bowl.
    val tip = Offset(cx + bw * 1.15f, rimY + 0.1f * u)
    val handle = Offset(cx + bw * 1.85f, rimY - 0.14f * u)
    drawLine(ink.accent, start = tip, end = handle, strokeWidth = 0.028f * u, cap = StrokeCap.Round)
    drawCircle(ink.accent, radius = 0.03f * u, center = tip)
}

/** Ease in and out, 0..1. */
private fun smooth(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}
