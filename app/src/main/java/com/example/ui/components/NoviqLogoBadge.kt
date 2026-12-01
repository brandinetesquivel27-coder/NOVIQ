package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun NoviqLogoBadge(
    @Suppress("UNUSED_PARAMETER") variant: VisualVariant,
    iconStyle: IconMonochromeStyle = IconMonochromeStyle.CRISTAL,
    isSelected: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    val isDark = LocalIsDarkTheme.current

    val targetContainer = when (iconStyle) {
        IconMonochromeStyle.CLARO -> Color(0xFFFFFFFF)
        IconMonochromeStyle.OSCURO -> Color(0xFF0A0A0D)
        IconMonochromeStyle.AZUL_NOCHE -> Color(0xFF1E2038)
        IconMonochromeStyle.DEGRADADO -> Color(0xFF2563EB)
        IconMonochromeStyle.GRADIENTE -> Color(0xFF4F46E5)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF1A2538) else Color(0xFFE0F2FE)
        IconMonochromeStyle.ELEGANTE -> Color(0xFF111827)
        IconMonochromeStyle.SIMPLE -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
    }

    val targetBorder = when (iconStyle) {
        IconMonochromeStyle.CLARO -> if (isSelected) Color(0xFF0F172A) else Color(0xFFD1D5DB)
        IconMonochromeStyle.OSCURO -> if (isSelected) Color.White else Color(0xFF27272A)
        IconMonochromeStyle.AZUL_NOCHE -> if (isSelected) Color(0xFF93C5FD) else Color(0xFF4338CA)
        IconMonochromeStyle.DEGRADADO -> if (isSelected) Color.White else Color(0xFF93C5FD).copy(alpha = 0.65f)
        IconMonochromeStyle.GRADIENTE -> if (isSelected) Color.White else Color(0xFFC084FC).copy(alpha = 0.72f)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.85f) else Color(0xFF0284C7).copy(alpha = 0.7f)
        IconMonochromeStyle.ELEGANTE -> if (isSelected) Color(0xFFFDE68A) else Color(0xFFD97706).copy(alpha = 0.75f)
        IconMonochromeStyle.SIMPLE -> if (isSelected) Color(0xFF71717A) else Color.Transparent
    }

    val targetEmblemTint = when (iconStyle) {
        IconMonochromeStyle.CLARO -> Color(0xFF0F172A)
        IconMonochromeStyle.OSCURO -> Color(0xFFFFFFFF)
        IconMonochromeStyle.AZUL_NOCHE -> Color(0xFFFFFFFF)
        IconMonochromeStyle.DEGRADADO -> Color(0xFFFFFFFF)
        IconMonochromeStyle.GRADIENTE -> Color(0xFFFFFFFF)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
        IconMonochromeStyle.ELEGANTE -> Color(0xFFFDE68A)
        IconMonochromeStyle.SIMPLE -> if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_border"
    )
    val emblemTint by animateColorAsState(
        targetValue = targetEmblemTint,
        animationSpec = if (reduceMotion) tween(0) else tween(260),
        label = "icon_emblem_tint"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected && !reduceMotion) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (iconStyle) {
        IconMonochromeStyle.CLARO -> Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC)))
        IconMonochromeStyle.OSCURO -> Brush.linearGradient(listOf(Color(0xFF09090B), Color(0xFF18181B)))
        IconMonochromeStyle.AZUL_NOCHE -> Brush.linearGradient(
            colors = listOf(Color(0xFF0B1120), Color(0xFF1E2038), Color(0xFF312E81)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.DEGRADADO -> Brush.linearGradient(
            colors = listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6), Color(0xFF60A5FA)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.GRADIENTE -> Brush.linearGradient(
            colors = listOf(Color(0xFF06B6D4), Color(0xFF4F46E5), Color(0xFFEC4899)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.CRISTAL -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0F172A), Color(0xFF1A2538), Color(0xFF0369A1)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFF0F9FF), Color(0xFFE0F2FE), Color(0xFFBAE6FD)),
                start = Offset.Zero,
                end = Offset(140f, 140f)
            )
        }
        IconMonochromeStyle.ELEGANTE -> Brush.linearGradient(
            colors = listOf(Color(0xFF0B0F19), Color(0xFF1F2937)),
            start = Offset.Zero,
            end = Offset(140f, 140f)
        )
        IconMonochromeStyle.SIMPLE -> Brush.linearGradient(listOf(containerColor, containerColor))
    }

    val sheenBrush = when (iconStyle) {
        IconMonochromeStyle.CRISTAL -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.18f else 0.55f), Color.Transparent)
        )
        else -> null
    }

    val borderWidth = when {
        iconStyle == IconMonochromeStyle.SIMPLE && !isSelected -> 0.dp
        isSelected -> 2.dp
        else -> 1.15.dp
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(shape)
            .background(bgBrush)
            .then(
                if (sheenBrush != null) Modifier.background(sheenBrush) else Modifier
            )
            .then(
                if (borderWidth > 0.dp) Modifier.border(BorderStroke(borderWidth, borderColor), shape) else Modifier
            )
            .padding((size * 0.14f).coerceAtLeast(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.noviq_emblem),
            contentDescription = "Logotipo de Noviq",
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(emblemTint),
            modifier = Modifier.fillMaxSize()
        )
    }
}
