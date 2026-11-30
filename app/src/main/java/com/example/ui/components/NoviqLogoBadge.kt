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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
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
    variant: VisualVariant,
    iconStyle: IconMonochromeStyle = IconMonochromeStyle.AUTO_CONTRAST,
    isSelected: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedLightBg = when (iconStyle) {
        IconMonochromeStyle.WHITE -> true
        IconMonochromeStyle.AUTO_CONTRAST -> !isDark
        else -> false
    }

    val targetContainer = when (iconStyle) {
        IconMonochromeStyle.BLACK -> Color(0xFF0A0A0C)
        IconMonochromeStyle.WHITE -> Color(0xFFFFFFFF)
        IconMonochromeStyle.CHARCOAL -> Color(0xFF1E2024)
        IconMonochromeStyle.AUTO_CONTRAST -> if (resolvedLightBg) Color(0xFFFFFFFF) else Color(0xFF0D0F12)
        IconMonochromeStyle.NEON_NQ -> Color(0xFF091326)
        IconMonochromeStyle.CRYSTAL_GLASS -> if (isDark) Color(0xFF1A2538) else Color(0xFFEAF4FF)
        IconMonochromeStyle.ROYAL_INDIGO -> Color(0xFF1E1B4B)
        IconMonochromeStyle.EMERALD_STEM -> Color(0xFF064E3B)
    }

    val targetBorder = when (iconStyle) {
        IconMonochromeStyle.BLACK -> if (isSelected) Color.White else Color(0xFF374151)
        IconMonochromeStyle.WHITE -> if (isSelected) Color(0xFF111111) else Color(0xFFD1D5DB)
        IconMonochromeStyle.AUTO_CONTRAST -> when {
            isSelected && resolvedLightBg -> Color(0xFF111111)
            isSelected -> Color.White
            resolvedLightBg -> Color(0xFFD1D5DB)
            else -> Color(0xFF374151)
        }
        IconMonochromeStyle.CHARCOAL -> if (isSelected) Color.White else Color(0xFF4B5563)
        IconMonochromeStyle.NEON_NQ -> Color(0xFF38BDF8)
        IconMonochromeStyle.CRYSTAL_GLASS -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        IconMonochromeStyle.ROYAL_INDIGO -> Color(0xFFA5B4FC)
        IconMonochromeStyle.EMERALD_STEM -> Color(0xFF34D399)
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
    val scale by animateFloatAsState(
        targetValue = if (isSelected && !reduceMotion) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_scale"
    )

    val useInvertedInk = iconStyle == IconMonochromeStyle.WHITE ||
        (iconStyle == IconMonochromeStyle.AUTO_CONTRAST && resolvedLightBg) ||
        (iconStyle == IconMonochromeStyle.CRYSTAL_GLASS && !isDark)

    val logoFilter = when {
        useInvertedInk -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        iconStyle == IconMonochromeStyle.NEON_NQ -> ColorFilter.tint(Color(0xFF7DD3FC))
        iconStyle == IconMonochromeStyle.EMERALD_STEM -> ColorFilter.tint(Color(0xFFA7F3D0))
        iconStyle == IconMonochromeStyle.ROYAL_INDIGO -> ColorFilter.tint(Color(0xFFE0E7FF))
        else -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
            }
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (iconStyle) {
        IconMonochromeStyle.NEON_NQ -> Brush.linearGradient(listOf(Color(0xFF071121), Color(0xFF172554)))
        IconMonochromeStyle.CRYSTAL_GLASS -> Brush.linearGradient(
            listOf(
                containerColor.copy(alpha = 0.88f),
                targetBorder.copy(alpha = 0.24f)
            )
        )
        IconMonochromeStyle.ROYAL_INDIGO -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81)))
        IconMonochromeStyle.EMERALD_STEM -> Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F766E)))
        else -> Brush.linearGradient(listOf(containerColor, containerColor))
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(if (isSelected) 2.dp else 1.25.dp, borderColor), shape)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.noviq_logo),
            contentDescription = "Logotipo de Noviq",
            contentScale = ContentScale.Crop,
            colorFilter = logoFilter,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(6.dp)))
        )
    }
}
