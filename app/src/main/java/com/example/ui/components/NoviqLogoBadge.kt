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
    iconStyle: IconMonochromeStyle = IconMonochromeStyle.CRISTAL,
    isSelected: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedLightBg = iconStyle == IconMonochromeStyle.CLARO || (iconStyle == IconMonochromeStyle.SIMPLE && !isDark)

    val targetContainer = when (iconStyle) {
        IconMonochromeStyle.CLARO -> Color(0xFFFFFFFF)
        IconMonochromeStyle.OSCURO -> Color(0xFF0A0A0C)
        IconMonochromeStyle.AZUL_NOCHE -> Color(0xFF1E2030)
        IconMonochromeStyle.DEGRADADO -> Color(0xFF3B82F6)
        IconMonochromeStyle.GRADIENTE -> Color(0xFF091326)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF1A2538) else Color(0xFFEAF4FF)
        IconMonochromeStyle.ELEGANTE -> Color(0xFF111827)
        IconMonochromeStyle.SIMPLE -> if (isDark) Color(0xFF18181B) else Color(0xFFF4F4F5)
    }

    val targetBorder = when (iconStyle) {
        IconMonochromeStyle.CLARO -> if (isSelected) Color(0xFF111111) else Color(0xFFD1D5DB)
        IconMonochromeStyle.OSCURO -> if (isSelected) Color.White else Color(0xFF374151)
        IconMonochromeStyle.AZUL_NOCHE -> if (isSelected) Color.White else Color(0xFF4338CA)
        IconMonochromeStyle.DEGRADADO -> Color(0xFF93C5FD)
        IconMonochromeStyle.GRADIENTE -> Color(0xFF38BDF8)
        IconMonochromeStyle.CRISTAL -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        IconMonochromeStyle.ELEGANTE -> Color(0xFFD97706)
        IconMonochromeStyle.SIMPLE -> if (isSelected) Color.Gray else Color.Transparent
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

    val useInvertedInk = iconStyle == IconMonochromeStyle.CLARO ||
        (iconStyle == IconMonochromeStyle.SIMPLE && !isDark)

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
        iconStyle == IconMonochromeStyle.GRADIENTE || iconStyle == IconMonochromeStyle.DEGRADADO -> ColorFilter.tint(Color(0xFF7DD3FC))
        iconStyle == IconMonochromeStyle.ELEGANTE -> ColorFilter.tint(Color(0xFFFDE68A))
        else -> ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
            }
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (iconStyle) {
        IconMonochromeStyle.GRADIENTE -> Brush.linearGradient(listOf(Color(0xFF071121), Color(0xFF172554), Color(0xFF7C3AED)))
        IconMonochromeStyle.DEGRADADO -> Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF93C5FD)))
        IconMonochromeStyle.CRISTAL -> Brush.linearGradient(
            listOf(
                containerColor.copy(alpha = 0.88f),
                targetBorder.copy(alpha = 0.24f)
            )
        )
        IconMonochromeStyle.AZUL_NOCHE -> Brush.linearGradient(listOf(Color(0xFF1E2030), Color(0xFF312E81)))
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
