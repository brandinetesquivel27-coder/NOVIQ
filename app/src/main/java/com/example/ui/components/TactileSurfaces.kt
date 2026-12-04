package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay

/**
 * Clean, GPU-optimized Material 3 3D elevated surface with soft drop shadow,
 * subtle beveled rim light, and guaranteed adaptive text/icon contrast.
 */
@Composable
fun SoftReliefSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    @Suppress("UNUSED_PARAMETER") elevation: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") showTexture: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveColor = if (containerColor.alpha < 0.99f) {
        containerColor
    } else {
        containerColor.copy(alpha = 0.95f)
    }

    val resolvedContentColor = MaterialTheme.colorScheme.contentColorFor(containerColor).takeOrElse {
        if (effectiveColor.alpha >= 0.72f) {
            if (effectiveColor.luminance() > 0.45f) Color.Black else Color.White
        } else {
            if (isDark) Color.White else Color.Black
        }
    }

    val specularHighlight = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }

    Surface(
        shape = shape,
        color = effectiveColor,
        contentColor = resolvedContentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.52f)
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.drawBehind {
                val inset = size.width * 0.08f
                if (size.width > inset * 2f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, specularHighlight, Color.Transparent),
                            startX = inset,
                            endX = size.width - inset
                        ),
                        start = Offset(inset, 1.dp.toPx()),
                        end = Offset(size.width - inset, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        ) {
            content()
        }
    }
}

/**
 * Lightweight, mid-range-friendly staggered entrance animation respecting MotionLevel and reduceMotion.
 */
@Composable
fun SmoothStaggerReveal(
    delayMillis: Int = 0,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || glass.motionLevel == MotionLevel.REDUCED
    var visible by remember(effectiveReduce) { mutableStateOf(effectiveReduce || delayMillis <= 0) }

    LaunchedEffect(delayMillis, effectiveReduce) {
        if (!effectiveReduce && !visible) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }

    if (effectiveReduce) {
        Box(modifier = modifier) { content() }
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + slideInVertically(
                initialOffsetY = { (it / 8).coerceAtMost(36) },
                animationSpec = androidx.compose.animation.core.spring<IntOffset>(
                    dampingRatio = 0.80f,
                    stiffness = 460f
                )
            ),
            modifier = modifier
        ) {
            content()
        }
    }
}

/**
 * Animated Noviq emblem featuring a luminous soft halo/glow around the badge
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
        modifier = modifier.size(size + 30.dp),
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
                size = Size(badgePx, badgePx),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 2.6.dp.toPx())
            )
        }
        NoviqLogoBadge(
            variant = variant,
            iconStyle = iconStyle,
            isSelected = isThinking,
            reduceMotion = effectiveReduce,
            size = size,
            cornerRadius = cornerRadius,
            modifier = Modifier
                .graphicsLayer {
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
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Clean Google 4-color "G" mark drawn with vector arcs.
 */
@Composable
fun GoogleLogoMark(
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.22f
        val inset = strokePx * 0.6f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)

        // Red (top-left to top-right)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 212f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 148f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 108f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue (bottom-right + horizontal bar)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.50f, this.size.height * 0.50f),
            end = Offset(this.size.width - inset * 0.5f, this.size.height * 0.50f),
            strokeWidth = strokePx,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Clean brand pill displaying only the Google logo and "Google" name.
 */
@Composable
fun GoogleBrandPill(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GoogleLogoMark(size = 15.dp)
            Text(
                text = stringResource(R.string.powered_by_google),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun GeminiAttributionPill(modifier: Modifier = Modifier) {
    GoogleBrandPill(modifier = modifier)
}

/**
 * Clean vector GitHub Octocat-inspired mark for attribution cards.
 */
@Composable
fun GitHubLogoMark(
    size: Dp = 18.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.54f
        val headR = w * 0.34f

        // Head dome
        drawCircle(
            color = tint,
            radius = headR,
            center = Offset(cx, cy)
        )
        // Left & right cat ears
        val earPath = Path().apply {
            moveTo(cx - headR * 0.85f, cy - headR * 0.25f)
            lineTo(cx - headR * 0.92f, cy - headR * 1.10f)
            lineTo(cx - headR * 0.25f, cy - headR * 0.72f)
            close()
            moveTo(cx + headR * 0.85f, cy - headR * 0.25f)
            lineTo(cx + headR * 0.92f, cy - headR * 1.10f)
            lineTo(cx + headR * 0.25f, cy - headR * 0.72f)
            close()
        }
        drawPath(path = earPath, color = tint)

        // Subtle inner neck/tail base
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - headR * 0.42f, cy + headR * 0.55f),
            size = Size(headR * 0.84f, headR * 0.62f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
    }
}

/**
 * Horizontal carousel wrapper displaying a subtle trailing fade and forward chevron cue
 * whenever more horizontal pills or cards can be scrolled.
 */
@Composable
fun HorizontalScrollFadeRow(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    fadeColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxWidth()) {
        content()
        if (scrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(30.dp)
                    .height(38.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                fadeColor.copy(alpha = 0.86f)
                            )
                        )
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 0.dp,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Desliza para ver más opciones",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
