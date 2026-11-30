package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig

/**
 * Tactile Material 3 Liquid Glass surface with translucent frosted depth,
 * specular highlight rim, and subtle micro-dot study texture.
 */
@Composable
fun SoftReliefSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    elevation: Dp = 6.dp,
    showTexture: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalLiquidGlassConfig.current

    val resolvedAlpha = if (glass.enabled) {
        val base = if (isDark) 0.64f else 0.76f
        (base - glass.blurIntensity * 0.14f).coerceIn(0.46f, 0.90f)
    } else {
        0.96f
    }

    val effectiveColor = if (containerColor.alpha < 0.99f) {
        containerColor
    } else {
        containerColor.copy(alpha = resolvedAlpha)
    }

    val highlightTop = if (glass.enabled) {
        if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.96f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    }
    val highlightMid = if (glass.enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)
    } else {
        Color.Transparent
    }
    val rimBottomColor = if (isDark) {
        Color.Black.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    }
    val dotColor = if (isDark) {
        Color.White.copy(alpha = 0.025f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.022f)
    }
    val innerSheenTop = if (glass.enabled) {
        Color.White.copy(alpha = if (isDark) 0.06f else 0.24f)
    } else {
        Color.Transparent
    }

    Surface(
        shape = shape,
        color = effectiveColor,
        tonalElevation = if (glass.enabled) 1.dp else 2.dp,
        border = BorderStroke(
            width = if (glass.enabled) 1.15.dp else 1.dp,
            brush = Brush.linearGradient(
                colors = if (glass.enabled) {
                    listOf(highlightTop, highlightMid, rimBottomColor)
                } else {
                    listOf(highlightTop, rimBottomColor)
                }
            )
        ),
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = if (glass.enabled) 0.20f else 0.12f),
            spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(innerSheenTop, Color.Transparent)
                    )
                )
                .then(
                    if (showTexture) {
                        Modifier.drawBehind {
                            val step = 18.dp.toPx()
                            val radius = 0.85.dp.toPx()
                            var x = step * 0.5f
                            var row = 0
                            while (x < size.width) {
                                var y = if (row % 2 == 0) step * 0.5f else step
                                while (y < size.height) {
                                    drawCircle(
                                        color = dotColor,
                                        radius = radius,
                                        center = Offset(x, y)
                                    )
                                    y += step
                                }
                                x += step
                                row++
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
        }
    }
}

/**
 * Animated Noviq emblem featuring a luminous soft neon halo/glow around the badge
 * that gently breathes and intensifies while Noviq is thinking, respecting MotionLevel.
 */
@Composable
fun BreathingNoviqLogo(
    variant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    isThinking: Boolean = false,
    size: Dp = 68.dp,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    val isModerate = glass.motionLevel == MotionLevel.MODERATE

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val neonCyan = Color(0xFF38BDF8)
    val neonIndigo = Color(0xFF818CF8)

    val breath = if (effectiveReduce) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "noviq_neon_breath")
        val duration = when {
            isThinking && isModerate -> 1900
            isThinking -> 1150
            isModerate -> 3800
            else -> 2600
        }
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "neon_breath_progress"
        )
        value
    }

    val targetScale = when {
        effectiveReduce -> 1f
        isThinking -> 1f + breath * (if (isModerate) 0.04f else 0.08f)
        else -> 1f + breath * (if (isModerate) 0.025f else 0.045f)
    }
    val smoothScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(180),
        label = "logo_smooth_scale"
    )

    Box(
        modifier = modifier.size(size + 34.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseBoost = if (isDark) 0.14f else 0.06f
            val haloAlpha = if (isThinking) {
                0.28f + baseBoost + breath * 0.18f
            } else {
                0.18f + baseBoost + breath * 0.12f
            }
            val haloRadius = (this.size.minDimension / 2f) * (0.86f + breath * 0.14f)

            // Outer soft neon bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        neonCyan.copy(alpha = haloAlpha),
                        primary.copy(alpha = haloAlpha * 0.78f),
                        neonIndigo.copy(alpha = haloAlpha * 0.42f),
                        tertiary.copy(alpha = haloAlpha * 0.20f),
                        Color.Transparent
                    )
                ),
                radius = haloRadius
            )

            // Crisp neon rim aura right around the badge silhouette
            val badgePx = size.toPx() + 8.dp.toPx()
            val offset = (this.size.minDimension - badgePx) / 2f
            val cornerPx = (cornerRadius + 4.dp).toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        neonCyan.copy(alpha = 0.55f + breath * 0.25f),
                        primary.copy(alpha = 0.50f + breath * 0.25f),
                        neonIndigo.copy(alpha = 0.55f + breath * 0.25f)
                    )
                ),
                topLeft = Offset(offset, offset),
                size = androidx.compose.ui.geometry.Size(badgePx, badgePx),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 3.dp.toPx())
            )
        }
        NoviqLogoBadge(
            variant = variant,
            iconStyle = iconStyle,
            isSelected = isThinking,
            reduceMotion = effectiveReduce,
            size = size,
            cornerRadius = cornerRadius,
            modifier = Modifier.graphicsLayer {
                scaleX = smoothScale
                scaleY = smoothScale
            }
        )
    }
}

@Composable
fun NoviqHighlightedTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(if (subtitle != null) 34.dp else 22.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GeminiAttributionPill(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.powered_by_gemini),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
