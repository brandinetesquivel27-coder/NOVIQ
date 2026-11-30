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
    val resolvedWhiteBackground = when (iconStyle) {
        IconMonochromeStyle.BLACK -> false
        IconMonochromeStyle.WHITE -> true
        IconMonochromeStyle.CHARCOAL -> false
        IconMonochromeStyle.AUTO_CONTRAST -> !isDark
    }

    val targetContainer = when (iconStyle) {
        IconMonochromeStyle.BLACK -> Color(0xFF0A0A0C)
        IconMonochromeStyle.WHITE -> Color(0xFFFFFFFF)
        IconMonochromeStyle.CHARCOAL -> Color(0xFF1E2024)
        IconMonochromeStyle.AUTO_CONTRAST -> if (resolvedWhiteBackground) Color(0xFFFFFFFF) else Color(0xFF0D0F12)
    }

    val targetBorder = when {
        isSelected && resolvedWhiteBackground -> Color(0xFF111111)
        isSelected && !resolvedWhiteBackground -> Color(0xFFFFFFFF)
        resolvedWhiteBackground -> Color(0xFFD1D5DB)
        else -> Color(0xFF374151)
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

    // Convert original logo strictly to pure high-contrast monochrome (black & white)
    val monochromeFilter = if (resolvedWhiteBackground) {
        // Invert white-on-dark logo to crisp black-on-white monochrome using luminance coefficients
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    -0.2445f, -0.8225f, -0.0830f, 0f, 282f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    } else {
        // Pure monochrome white-on-black
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
            }
        )
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(BorderStroke(if (isSelected) 2.dp else 1.25.dp, borderColor), shape)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.noviq_logo),
            contentDescription = "Logotipo de Noviq",
            contentScale = ContentScale.Crop,
            colorFilter = monochromeFilter,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(6.dp)))
        )
    }
}
