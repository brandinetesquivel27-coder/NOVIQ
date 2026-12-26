package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.calendar.SpecialCalendarEvent
import com.example.core.calendar.SpecialCalendarEventManager
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.haptics.rememberNoviqHaptics
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.MotionLevel
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant

data class LiquidGlassConfig(
    val enabled: Boolean = false,
    val blurIntensity: Float = 0.0f,
    val animatedTextEnabled: Boolean = true,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FLUID
)

val LocalVariantPalette = staticCompositionLocalOf { paletteForVariant(VisualVariant.SERENE_SKY) }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsUltraDark = staticCompositionLocalOf { false }
val LocalActiveSpecialEvent = staticCompositionLocalOf<SpecialCalendarEvent?> { null }
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

val NoviqShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun NoviqTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    visualVariant: VisualVariant = VisualVariant.SERENE_SKY,
    liquidGlassEnabled: Boolean = true,
    liquidGlassBlur: Float = 0.65f,
    animatedTextEnabled: Boolean = true,
    motionLevel: MotionLevel = MotionLevel.FULL,
    animationSpeed: AnimationSpeed = AnimationSpeed.FLUID,
    reduceMotion: Boolean = motionLevel == MotionLevel.REDUCED,
    hapticFeedbackEnabled: Boolean = true,
    fontStyleId: String = BundledFontStyle.NOVIQ_MODERNO.id,
    customFontPath: String = "",
    fontScale: Float = 1.0f,
    highContrastEnabled: Boolean = false,
    specialEventOverride: SpecialCalendarEvent? = SpecialCalendarEventManager.activeEventToday(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isUltraDark = themeMode == ThemeMode.ULTRA_DARK && specialEventOverride == null
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.ULTRA_DARK -> true
    }

    val variantPalette = paletteForVariant(visualVariant)
    val rawScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> variantPalette.darkScheme
        else -> variantPalette.lightScheme
    }

    val contrastScheme = enforceAdaptiveTypographyContrast(rawScheme, useDark, highContrastEnabled)
    val eventOrModeScheme = when {
        specialEventOverride != null -> SpecialCalendarEventManager.applySpecialEventOverrides(
            baseScheme = contrastScheme,
            useDark = useDark,
            isUltraDark = false,
            event = specialEventOverride
        )
        isUltraDark -> enforceUltraDarkScheme(contrastScheme)
        else -> contrastScheme
    }

    val animatedScheme = if (reduceMotion) {
        eventOrModeScheme
    } else {
        animateColorScheme(eventOrModeScheme)
    }

    val fontManager = remember(context) { FontDownloadManager(context.applicationContext) }
    val activeTypography = remember(fontStyleId, customFontPath, fontScale) {
        val downloaded = fontManager.resolveDownloadedFile(fontStyleId)
        buildNoviqTypography(
            fontStyleId = fontStyleId,
            customFontPath = customFontPath,
            downloadedFontFile = downloaded,
            fontScale = fontScale
        )
    }

    val haptics = rememberNoviqHaptics(enabled = hapticFeedbackEnabled)

    CompositionLocalProvider(
        LocalVariantPalette provides variantPalette,
        LocalIsDarkTheme provides useDark,
        LocalIsUltraDark provides isUltraDark,
        LocalActiveSpecialEvent provides specialEventOverride,
        LocalLiquidGlassConfig provides LiquidGlassConfig(
            enabled = liquidGlassEnabled,
            blurIntensity = liquidGlassBlur.coerceIn(0.15f, 1f),
            animatedTextEnabled = animatedTextEnabled,
            motionLevel = motionLevel,
            animationSpeed = animationSpeed
        ),
        LocalNoviqHaptics provides haptics
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = activeTypography,
            shapes = NoviqShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides animatedScheme.onBackground) {
                content()
            }
        }
    }
}

private fun enforceAdaptiveTypographyContrast(
    scheme: ColorScheme,
    useDark: Boolean,
    highContrastEnabled: Boolean
): ColorScheme {
    return if (useDark) {
        val safePrimary = when {
            highContrastEnabled -> Color(0xFF93C5FD)
            scheme.primary.luminance() < 0.35f -> Color(0xFF93C5FD)
            else -> scheme.primary
        }
        val safeOnPrimary = if (safePrimary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnSecondary = if (scheme.secondary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnTertiary = if (scheme.tertiary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnError = if (scheme.error.luminance() > 0.45f) Color.Black else Color.White
        val safePrimaryContainer = if (highContrastEnabled) {
            Color(0xFF102A4C)
        } else if (scheme.primaryContainer.luminance() > 0.25f) {
            Color(0xFF1E293B)
        } else {
            scheme.primaryContainer
        }
        val safeSecondaryContainer = if (scheme.secondaryContainer.luminance() > 0.25f) Color(0xFF1E2430) else scheme.secondaryContainer
        val safeTertiaryContainer = if (scheme.tertiaryContainer.luminance() > 0.25f) Color(0xFF172534) else scheme.tertiaryContainer
        val safeErrorContainer = if (scheme.errorContainer.luminance() > 0.25f) Color(0xFF4C1D24) else scheme.errorContainer
        scheme.copy(
            primary = safePrimary,
            onPrimary = safeOnPrimary,
            onSecondary = safeOnSecondary,
            onTertiary = safeOnTertiary,
            onError = safeOnError,
            primaryContainer = safePrimaryContainer,
            onPrimaryContainer = Color.White,
            secondaryContainer = safeSecondaryContainer,
            onSecondaryContainer = Color.White,
            tertiaryContainer = safeTertiaryContainer,
            onTertiaryContainer = Color.White,
            errorContainer = safeErrorContainer,
            onErrorContainer = Color.White,
            background = if (highContrastEnabled) Color.Black else scheme.background,
            onBackground = Color.White,
            surface = if (highContrastEnabled) Color(0xFF0A0D14) else scheme.surface,
            onSurface = Color.White,
            surfaceVariant = if (highContrastEnabled) Color(0xFF171E2E) else scheme.surfaceVariant,
            onSurfaceVariant = if (highContrastEnabled) Color.White else Color(0xFFF3F6FC),
            outline = if (highContrastEnabled) Color(0xFFD6E4FF) else scheme.outline,
            outlineVariant = if (highContrastEnabled) Color(0xFF8FA8D0) else scheme.outlineVariant
        )
    } else {
        val safePrimary = if (highContrastEnabled) Color(0xFF1D4ED8) else scheme.primary
        val safeOnPrimary = if (safePrimary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnSecondary = if (scheme.secondary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnTertiary = if (scheme.tertiary.luminance() > 0.45f) Color.Black else Color.White
        val safeOnError = if (scheme.error.luminance() > 0.45f) Color.Black else Color.White
        val safePrimaryContainer = if (highContrastEnabled) {
            Color(0xFFDBEAFE)
        } else if (scheme.primaryContainer.luminance() < 0.55f) {
            Color(0xFFE0ECFF)
        } else {
            scheme.primaryContainer
        }
        val safeSecondaryContainer = if (scheme.secondaryContainer.luminance() < 0.55f) Color(0xFFE9EEF7) else scheme.secondaryContainer
        val safeTertiaryContainer = if (scheme.tertiaryContainer.luminance() < 0.55f) Color(0xFFE0F2FE) else scheme.tertiaryContainer
        val safeErrorContainer = if (scheme.errorContainer.luminance() < 0.55f) Color(0xFFFEE2E2) else scheme.errorContainer
        scheme.copy(
            primary = safePrimary,
            onPrimary = safeOnPrimary,
            onSecondary = safeOnSecondary,
            onTertiary = safeOnTertiary,
            onError = safeOnError,
            primaryContainer = safePrimaryContainer,
            onPrimaryContainer = Color.Black,
            secondaryContainer = safeSecondaryContainer,
            onSecondaryContainer = Color.Black,
            tertiaryContainer = safeTertiaryContainer,
            onTertiaryContainer = Color.Black,
            errorContainer = safeErrorContainer,
            onErrorContainer = Color.Black,
            background = if (highContrastEnabled) Color.White else scheme.background,
            onBackground = Color.Black,
            surface = if (highContrastEnabled) Color.White else scheme.surface,
            onSurface = Color.Black,
            surfaceVariant = if (highContrastEnabled) Color(0xFFE7ECF5) else scheme.surfaceVariant,
            onSurfaceVariant = if (highContrastEnabled) Color.Black else Color(0xFF14171D),
            outline = if (highContrastEnabled) Color(0xFF111827) else scheme.outline,
            outlineVariant = if (highContrastEnabled) Color(0xFF475569) else scheme.outlineVariant
        )
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 280)
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "tertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "onTertiaryContainer")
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
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant
    )
}
