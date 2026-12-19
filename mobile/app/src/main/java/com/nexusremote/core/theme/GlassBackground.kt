package com.nexusremote.core.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Shared ambient dark-navy Liquid Glass backdrop used across every screen.
 * Uses hardware RenderEffect blur on Android 12+ and lightweight soft radial
 * gradient fallbacks on Android 10/11 or power-save/reduced-motion states.
 */
@Composable
fun NexusGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = GlassTheme.tokens

    val drift = if (tokens.reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "glass_ambient_drift")
        val anim by transition.animateFloat(
            initialValue = -18f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambient_offset",
        )
        anim
    }

    val blurModifier = if (tokens.supportsBlur) {
        Modifier.blur(78.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.backgroundMain,
                        tokens.backgroundSecondary,
                        tokens.backgroundMain,
                    ),
                ),
            ),
    ) {
        // Cached ambient light layer so scrolling cards never trigger backdrop recomposition
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .then(blurModifier),
        ) {
            val w = size.width
            val h = size.height

            val cyanAlpha = if (tokens.isDark) 0.16f else 0.12f
            val purpleAlpha = if (tokens.isDark) 0.13f else 0.08f
            val mintAlpha = if (tokens.isDark) 0.10f else 0.08f

            // Top-left cyan ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.primaryAccent.copy(alpha = cyanAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.16f + drift, h * 0.12f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.16f + drift, h * 0.12f),
            )

            // Mid-right soft purple refraction orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.purpleAccent.copy(alpha = purpleAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.88f - drift, h * 0.36f),
                    radius = w * 0.65f,
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.88f - drift, h * 0.36f),
            )

            // Lower-left subtle mint/cyan ocean glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.secondaryAccent.copy(alpha = mintAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.25f, h * 0.82f - drift * 0.6f),
                    radius = w * 0.68f,
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.25f, h * 0.82f - drift * 0.6f),
            )
        }

        content()
    }
}
