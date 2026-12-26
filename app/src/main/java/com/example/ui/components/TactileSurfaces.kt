package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay

/**
 * Adaptive surface switching cleanly between Material 3 Expressive (default clean elevated surface)
 * and Liquid Glass (frosted Glassmorphism with luminous rim highlight across the entire UI & Settings).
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
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val isCustomTint = containerColor != MaterialTheme.colorScheme.surfaceContainerLow &&
        containerColor != MaterialTheme.colorScheme.surface

    val effectiveColor = if (glassEnabled) {
        when {
            isCustomTint && containerColor.alpha < 0.98f -> containerColor
            isCustomTint -> containerColor.copy(alpha = if (isDark) 0.72f else 0.88f)
            isDark -> Color(0xFF0B1C3D).copy(alpha = 0.46f)
            else -> Color.White.copy(alpha = 0.66f)
        }
    } else {
        if (containerColor.alpha < 0.99f) containerColor else containerColor.copy(alpha = 0.95f)
    }

    val resolvedContentColor = if (glassEnabled) {
        if (isCustomTint) {
            MaterialTheme.colorScheme.contentColorFor(containerColor).takeOrElse {
                if (isDark) Color.White else Color.Black
            }
        } else {
            if (isDark) Color.White else Color.Black
        }
    } else {
        MaterialTheme.colorScheme.contentColorFor(containerColor).takeOrElse {
            if (effectiveColor.alpha >= 0.72f) {
                if (effectiveColor.luminance() > 0.45f) Color.Black else Color.White
            } else {
                if (isDark) Color.White else Color.Black
            }
        }
    }

    val rimBorder = if (glassEnabled) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color(0xFF7DD3FC).copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.08f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.90f),
                        Color(0xFF93C5FD).copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.62f)
                    )
                }
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.52f)
        )
    }

    val specularHighlight = if (glassEnabled) {
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f)
    }

    Surface(
        shape = shape,
        color = effectiveColor,
        contentColor = resolvedContentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = rimBorder,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .let { m ->
                    if (glassEnabled) {
                        m.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.07f else 0.32f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else {
                        m
                    }
                }
                .drawBehind {
                    val inset = size.width * 0.09f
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
 * Silky, ultra-smooth GPU-layer entrance animation keeping content always composed
 * for glitch-free scrolling and accessibility.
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
    var revealed by remember(effectiveReduce) { mutableStateOf(effectiveReduce || delayMillis <= 0) }

    LaunchedEffect(delayMillis, effectiveReduce) {
        if (!effectiveReduce && !revealed) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            revealed = true
        }
    }

    if (effectiveReduce) {
        Box(modifier = modifier) { content() }
    } else {
        val alpha by animateFloatAsState(
            targetValue = if (revealed) 1f else 0f,
            animationSpec = tween(420, easing = ExpressiveMotion.EmphasizedDecelerate),
            label = "stagger_alpha"
        )
        val scale by animateFloatAsState(
            targetValue = if (revealed) 1f else 0.978f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = 0.88f,
                stiffness = 220f
            ),
            label = "stagger_scale"
        )
        val offsetY by animateFloatAsState(
            targetValue = if (revealed) 0f else 14f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = 0.90f,
                stiffness = 210f
            ),
            label = "stagger_offset_y"
        )
        Box(
            modifier = modifier.graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                translationY = offsetY
            }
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
            animateEntrance = true,
            animateDots = !effectiveReduce,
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
            LyricRevealText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                delayMillis = 0
            )
            if (!subtitle.isNullOrBlank()) {
                LyricRevealText(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    delayMillis = 85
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
 * Horizontal carousel wrapper displaying a rounded subtle trailing fade and glass chevron cue
 * whenever more horizontal pills or cards can be scrolled — zero sharp rectangular clipping.
 */
@Composable
fun HorizontalScrollFadeRow(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    fadeColor: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val fadeLeft = scrollState.canScrollBackward
    val fadeRight = scrollState.canScrollForward
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fadeLeft || fadeRight) {
                        Modifier
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                val fadeWidthPx = 32.dp.toPx().coerceAtMost(size.width * 0.22f)
                                if (fadeWidthPx > 1f) {
                                    val leftStop = (fadeWidthPx / size.width).coerceIn(0.02f, 0.35f)
                                    val rightStop = ((size.width - fadeWidthPx) / size.width).coerceIn(0.65f, 0.98f)
                                    val leftAlpha = if (fadeLeft) 0.0f else 1.0f
                                    val rightAlpha = if (fadeRight) 0.0f else 1.0f
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            0f to Color.Black.copy(alpha = leftAlpha),
                                            leftStop to Color.Black,
                                            rightStop to Color.Black,
                                            1f to Color.Black.copy(alpha = rightAlpha)
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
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
 * Shared styling tokens so every ModalBottomSheet and Drawer across Noviq adapts seamlessly
 * between Material 3 Expressive (clean solid container) and Liquid Glass (frosted midnight-blue
 * or luminous white-celeste glassmorphism with crisp readability and zero muddy bleed-through).
 */
object NoviqSheetDefaults {
    val shape: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    @Composable
    fun containerColor(): Color {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        return when {
            glass.enabled && isDark -> Color(0xFF0A1833).copy(alpha = 0.90f)
            glass.enabled -> Color(0xFFF4F8FF).copy(alpha = 0.94f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        }
    }

    @Composable
    fun contentColor(): Color {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        return when {
            glass.enabled && isDark -> Color.White
            glass.enabled -> Color(0xFF0A162E)
            else -> MaterialTheme.colorScheme.onSurface
        }
    }

    @Composable
    fun scrimColor(): Color {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        return when {
            glass.enabled && isDark -> Color(0xFF020714).copy(alpha = 0.56f)
            glass.enabled -> Color(0xFF0B1C3D).copy(alpha = 0.24f)
            else -> Color.Black.copy(alpha = 0.36f)
        }
    }

    @Composable
    fun tileColor(selected: Boolean = false): Color {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        return when {
            glass.enabled && selected && isDark -> Color(0xFF1D66E8).copy(alpha = 0.42f)
            glass.enabled && selected -> Color(0xFFD8E8FF).copy(alpha = 0.92f)
            glass.enabled && isDark -> Color.White.copy(alpha = 0.08f)
            glass.enabled -> Color.White.copy(alpha = 0.72f)
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        }
    }

    @Composable
    fun tileBorder(selected: Boolean = false): BorderStroke? {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        if (!glass.enabled) return null
        return BorderStroke(
            width = if (selected) 1.4.dp else 0.9.dp,
            brush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = if (selected) 0.44f else 0.22f),
                        Color(0xFF7DD3FC).copy(alpha = if (selected) 0.34f else 0.14f),
                        Color.White.copy(alpha = 0.06f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.95f),
                        Color(0xFF93C5FD).copy(alpha = if (selected) 0.58f else 0.30f)
                    )
                }
            )
        )
    }

    @Composable
    fun DragHandle() {
        val glass = LocalLiquidGlassConfig.current
        val isDark = LocalIsDarkTheme.current
        val handleColor = when {
            glass.enabled && isDark -> Color(0xFF93C5FD).copy(alpha = 0.48f)
            glass.enabled -> Color(0xFF1E3A8A).copy(alpha = 0.26f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .background(handleColor, CircleShape)
            )
        }
    }
}

/**
 * Music-lyrics-inspired subtle GPU reveal wrapper (gentle fade + soft upward settle + slight scale)
 * that keeps children always composed for instant accessibility and testability.
 */
@Composable
fun LyricRevealBlock(
    key: Any? = Unit,
    delayMillis: Int = 0,
    durationMillis: Int = 440,
    risePx: Float = 18f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val enabled = config.animatedTextEnabled && config.motionLevel != MotionLevel.REDUCED
    val speedMult = config.animationSpeed.durationMultiplier
    val effDuration = (durationMillis * speedMult).toInt().coerceIn(180, 720)
    val effDelay = (delayMillis * speedMult).toInt().coerceIn(0, 620)

    var revealed by remember(key, enabled) { mutableStateOf(!enabled) }
    LaunchedEffect(key, enabled) {
        if (!enabled) {
            revealed = true
        } else {
            revealed = false
            if (effDelay > 0) delay(effDelay.toLong())
            revealed = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (!enabled) tween(0) else tween(effDuration, easing = FastOutSlowInEasing),
        label = "lyric_reveal_progress"
    )

    Box(
        modifier = modifier.graphicsLayer {
            alpha = if (!enabled) 1f else (0.18f + 0.82f * progress)
            translationY = if (!enabled) 0f else risePx * (1f - progress)
            val s = if (!enabled) 1f else (0.985f + 0.015f * progress)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * Keeps the last non-null value alive synchronously so nullable-state dialogs
 * animate out smoothly without losing their copy mid-transition.
 */
@Composable
fun <T : Any> rememberRetainedValue(value: T?): T? {
    val holder = remember {
        object {
            var last: T? = value
        }
    }
    if (value != null) {
        holder.last = value
    }
    return value ?: holder.last
}

/**
 * Unified modal overlay window with edge-to-edge scrim fade and spring/decelerate scale+fade+slide
 * appear and disappear animations. Renders Liquid Glass frosting when Liquid Glass is active,
 * and crisp Material 3 Expressive containers otherwise.
 */
@Composable
fun NoviqAnimatedOverlayDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable (visibleState: MutableTransitionState<Boolean>) -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val effectiveReduce = reduceMotion || config.motionLevel == MotionLevel.REDUCED
    val speedMult = config.animationSpeed.durationMultiplier

    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(visible, effectiveReduce) {
        transitionState.targetState = visible
    }

    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside
            )
        ) {
            val scrimFadeIn = if (effectiveReduce) 0 else (200 * speedMult).toInt().coerceIn(90, 320)
            val scrimFadeOut = if (effectiveReduce) 0 else (180 * speedMult).toInt().coerceIn(80, 280)
            val dismissInteraction = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visibleState = transitionState,
                    enter = fadeIn(tween(scrimFadeIn, easing = ExpressiveMotion.EmphasizedDecelerate)),
                    exit = fadeOut(tween(scrimFadeOut, easing = ExpressiveMotion.EmphasizedAccelerate)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NoviqSheetDefaults.scrimColor())
                            .clickable(
                                interactionSource = dismissInteraction,
                                indication = null,
                                enabled = dismissOnClickOutside,
                                onClick = onDismissRequest
                            )
                    )
                }

                content(transitionState)
            }
        }
    }
}

/**
 * Adaptive AlertDialog replacement with Liquid Glassmorphism & Material 3 Expressive styling
 * plus fluid scale+fade+slide appear and disappear animations across all Noviq popups.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoviqAnimatedDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    reduceMotion: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val config = LocalLiquidGlassConfig.current
    val isDark = LocalIsDarkTheme.current
    val glassEnabled = config.enabled
    val effectiveReduce = reduceMotion || config.motionLevel == MotionLevel.REDUCED
    val speedMult = config.animationSpeed.durationMultiplier

    NoviqAnimatedOverlayDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        reduceMotion = effectiveReduce
    ) { transitionState ->
        val enterDur = if (effectiveReduce) 0 else (260 * speedMult).toInt().coerceIn(120, 420)
        val exitDur = if (effectiveReduce) 0 else (185 * speedMult).toInt().coerceIn(90, 300)

        val enterAnim = if (effectiveReduce) {
            fadeIn(tween(0))
        } else {
            fadeIn(tween(enterDur, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = 380f / speedMult.coerceAtLeast(0.65f)
                    )
                ) +
                slideInVertically(
                    initialOffsetY = { (it / 14).coerceAtMost(48) },
                    animationSpec = tween(enterDur, easing = ExpressiveMotion.EmphasizedDecelerate)
                )
        }
        val exitAnim = if (effectiveReduce) {
            fadeOut(tween(0))
        } else {
            fadeOut(tween(exitDur, easing = ExpressiveMotion.EmphasizedAccelerate)) +
                scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(exitDur, easing = ExpressiveMotion.EmphasizedAccelerate)
                ) +
                slideOutVertically(
                    targetOffsetY = { (it / 16).coerceAtMost(40) },
                    animationSpec = tween(exitDur, easing = ExpressiveMotion.EmphasizedAccelerate)
                )
        }

        val dialogShape = RoundedCornerShape(30.dp)
        val cardColor = when {
            glassEnabled && isDark -> Color(0xFF0A1833).copy(alpha = 0.90f)
            glassEnabled -> Color(0xFFF5F9FF).copy(alpha = 0.95f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val primaryContentColor = when {
            glassEnabled && isDark -> Color.White
            glassEnabled -> Color(0xFF0A162E)
            else -> MaterialTheme.colorScheme.onSurface
        }
        val secondaryContentColor = when {
            glassEnabled && isDark -> Color(0xFFD6E6FF)
            glassEnabled -> Color(0xFF28426B)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val cardBorder = if (glassEnabled) {
            BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.36f),
                            Color(0xFF7DD3FC).copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.98f),
                            Color(0xFF93C5FD).copy(alpha = 0.48f),
                            Color.White.copy(alpha = 0.72f)
                        )
                    }
                )
            )
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.38f else 0.50f)
            )
        }
        val topRimHighlight = if (glassEnabled) {
            if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.88f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f)
        }

        AnimatedVisibility(
            visibleState = transitionState,
            enter = enterAnim,
            exit = exitAnim,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            val stopClickBubble = remember { MutableInteractionSource() }
            Surface(
                shape = dialogShape,
                color = cardColor,
                contentColor = primaryContentColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = cardBorder,
                modifier = modifier
                    .widthIn(min = 280.dp, max = 420.dp)
                    .fillMaxWidth()
                    .clip(dialogShape)
                    .clickable(
                        interactionSource = stopClickBubble,
                        indication = null,
                        onClick = {}
                    )
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (glassEnabled) {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        colors = if (isDark) {
                                            listOf(
                                                Color(0xFF1E56B5).copy(alpha = 0.22f),
                                                Color(0xFF0A1833).copy(alpha = 0.04f),
                                                Color(0xFF071329).copy(alpha = 0.14f)
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.55f),
                                                Color(0xFFE0F2FE).copy(alpha = 0.22f),
                                                Color.White.copy(alpha = 0.36f)
                                            )
                                        }
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .drawBehind {
                            val inset = size.width * 0.10f
                            if (size.width > inset * 2f) {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, topRimHighlight, Color.Transparent),
                                        startX = inset,
                                        endX = size.width - inset
                                    ),
                                    start = Offset(inset, 1.2.dp.toPx()),
                                    end = Offset(size.width - inset, 1.2.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CompositionLocalProvider(
                                    LocalContentColor provides if (glassEnabled && isDark) {
                                        Color(0xFF93E5FF)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                ) {
                                    icon()
                                }
                            }
                        }

                        if (title != null) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                            ) {
                                CompositionLocalProvider(LocalContentColor provides primaryContentColor) {
                                    ProvideTextStyle(
                                        value = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = primaryContentColor,
                                            textAlign = if (icon != null) TextAlign.Center else TextAlign.Start
                                        ),
                                        content = title
                                    )
                                }
                            }
                        }

                        if (text != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                            ) {
                                CompositionLocalProvider(LocalContentColor provides secondaryContentColor) {
                                    ProvideTextStyle(
                                        value = MaterialTheme.typography.bodyMedium.copy(
                                            color = secondaryContentColor
                                        ),
                                        content = text
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dismissButton?.invoke()
                                confirmButton()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single text line/heading styled with the subtle synced-lyrics-inspired arrival motion.
 * Remains fully composed on frame 0 so TalkBack and tests always see the complete text.
 */
@Composable
fun LyricRevealText(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    delayMillis: Int = 0,
    modifier: Modifier = Modifier
) {
    LyricRevealBlock(
        key = text,
        delayMillis = delayMillis,
        durationMillis = 460,
        risePx = 14f,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = style,
            color = color,
            fontWeight = fontWeight,
            textAlign = textAlign,
            maxLines = maxLines,
            softWrap = true,
            overflow = overflow
        )
    }
}

