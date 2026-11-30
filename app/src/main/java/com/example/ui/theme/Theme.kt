package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.MotionLevel
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant

data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val blurIntensity: Float = 0.65f,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FLUID
)

val LocalVariantPalette = staticCompositionLocalOf { paletteForVariant(VisualVariant.SERENE_SKY) }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

val NoviqShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NoviqTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    visualVariant: VisualVariant = VisualVariant.SERENE_SKY,
    liquidGlassEnabled: Boolean = true,
    liquidGlassBlur: Float = 0.65f,
    motionLevel: MotionLevel = MotionLevel.FULL,
    animationSpeed: AnimationSpeed = AnimationSpeed.FLUID,
    reduceMotion: Boolean = motionLevel == MotionLevel.REDUCED,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val variantPalette = paletteForVariant(visualVariant)
    val targetScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> variantPalette.darkScheme
        else -> variantPalette.lightScheme
    }

    val animatedScheme = if (reduceMotion) {
        targetScheme
    } else {
        animateColorScheme(targetScheme)
    }

    CompositionLocalProvider(
        LocalVariantPalette provides variantPalette,
        LocalIsDarkTheme provides useDark,
        LocalLiquidGlassConfig provides LiquidGlassConfig(
            enabled = liquidGlassEnabled,
            blurIntensity = liquidGlassBlur.coerceIn(0.15f, 1f),
            motionLevel = motionLevel,
            animationSpeed = animationSpeed
        )
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = NoviqTypography,
            shapes = NoviqShapes,
            content = content
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 320)
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "tertiary")
    val background by animateColorAsState(target.background, spec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant
    )
}
