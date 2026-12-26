package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.repository.VisualVariant

data class VariantPalette(
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme,
    val iconContainerColor: Color,
    val iconBorderColor: Color,
    val iconTintOverlay: Color,
    val ambientTop: Color,
    val ambientBottom: Color
)

private val ClassicNightPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF1D4ED8),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF0F296B),
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE2E8F0),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF0F766E),
        background = Color(0xFFF6F8FC),
        surface = Color(0xFFF6F8FC),
        surfaceVariant = Color(0xFFE9EEF7),
        onBackground = Color(0xFF0F172A),
        onSurface = Color(0xFF0F172A),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF93C5FD),
        onPrimary = Color(0xFF0B2559),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF94A3B8),
        onSecondary = Color(0xFF1E293B),
        secondaryContainer = Color(0xFF1E293B),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFF5EEAD4),
        background = Color(0xFF0B101B),
        surface = Color(0xFF111827),
        surfaceVariant = Color(0xFF1B2436),
        onBackground = Color(0xFFF1F5F9),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF334155)
    ),
    iconContainerColor = Color(0xFF16191E),
    iconBorderColor = Color(0xFF60A5FA),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFF1E3A8A),
    ambientBottom = Color(0xFF0F172A)
)

private val ClassicDayPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF2563EB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0ECFF),
        onPrimaryContainer = Color(0xFF102A63),
        secondary = Color(0xFF334155),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8EDF5),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF0284C7),
        background = Color(0xFFFAFBFD),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF1F5F9),
        onBackground = Color(0xFF0F172A),
        onSurface = Color(0xFF0F172A),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF09224D),
        primaryContainer = Color(0xFF1D4ED8),
        onPrimaryContainer = Color(0xFFE0ECFF),
        secondary = Color(0xFFCBD5E1),
        secondaryContainer = Color(0xFF243044),
        tertiary = Color(0xFF38BDF8),
        background = Color(0xFF10141C),
        surface = Color(0xFF171C26),
        surfaceVariant = Color(0xFF222938),
        onBackground = Color(0xFFF8FAFC),
        onSurface = Color(0xFFF8FAFC),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF334155)
    ),
    iconContainerColor = Color(0xFFF8FAFC),
    iconBorderColor = Color(0xFF2563EB),
    iconTintOverlay = Color(0xFF111827),
    ambientTop = Color(0xFFDBEAFE),
    ambientBottom = Color(0xFFF8FAFC)
)

private val LavenderStudyPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF6D28D9),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF3B0764),
        secondary = Color(0xFF6B7280),
        secondaryContainer = Color(0xFFF3E8FF),
        onSecondaryContainer = Color(0xFF4C1D95),
        tertiary = Color(0xFF0D9488),
        background = Color(0xFFFAF8FF),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF2EDFC),
        onBackground = Color(0xFF1E1B2E),
        onSurface = Color(0xFF1E1B2E),
        onSurfaceVariant = Color(0xFF5B556F),
        outline = Color(0xFFD8CFF0)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFC4B5FD),
        onPrimary = Color(0xFF2E1065),
        primaryContainer = Color(0xFF5B21B6),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFFA78BFA),
        secondaryContainer = Color(0xFF281E42),
        tertiary = Color(0xFF5EEAD4),
        background = Color(0xFF120F1D),
        surface = Color(0xFF1A1628),
        surfaceVariant = Color(0xFF26203A),
        onBackground = Color(0xFFF5F3FF),
        onSurface = Color(0xFFF5F3FF),
        onSurfaceVariant = Color(0xFFBDB4D9),
        outline = Color(0xFF3F355E)
    ),
    iconContainerColor = Color(0xFF3B1F6E),
    iconBorderColor = Color(0xFFC4B5FD),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFFDDD6FE),
    ambientBottom = Color(0xFFFAF8FF)
)

private val SereneSkyPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF0369A1),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF0C4A6E),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        tertiary = Color(0xFF4F46E5),
        background = Color(0xFFF5FAFD),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE7F2F8),
        onBackground = Color(0xFF0F1E2E),
        onSurface = Color(0xFF0F1E2E),
        onSurfaceVariant = Color(0xFF475B6E),
        outline = Color(0xFFC6DCEB)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF7DD3FC),
        onPrimary = Color(0xFF082F49),
        primaryContainer = Color(0xFF075985),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = Color(0xFF5EEAD4),
        secondaryContainer = Color(0xFF133A42),
        tertiary = Color(0xFFA5B4FC),
        background = Color(0xFF0B141D),
        surface = Color(0xFF121E2A),
        surfaceVariant = Color(0xFF1B2B3A),
        onBackground = Color(0xFFF0F9FF),
        onSurface = Color(0xFFF0F9FF),
        onSurfaceVariant = Color(0xFF9FB8CC),
        outline = Color(0xFF2D4559)
    ),
    iconContainerColor = Color(0xFF075985),
    iconBorderColor = Color(0xFF7DD3FC),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFFBAE6FD),
    ambientBottom = Color(0xFFF5FAFD)
)

private val MintForestPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF047857),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0F3F3C),
        tertiary = Color(0xFFD97706),
        background = Color(0xFFF5FBF8),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE4F3EC),
        onBackground = Color(0xFF0F241D),
        onSurface = Color(0xFF0F241D),
        onSurfaceVariant = Color(0xFF446156),
        outline = Color(0xFFC2DFD2)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFF6EE7B7),
        onPrimary = Color(0xFF022C22),
        primaryContainer = Color(0xFF065F46),
        onPrimaryContainer = Color(0xFFD1FAE5),
        secondary = Color(0xFF5EEAD4),
        secondaryContainer = Color(0xFF14352B),
        tertiary = Color(0xFFFBBF24),
        background = Color(0xFF0B1713),
        surface = Color(0xFF12211B),
        surfaceVariant = Color(0xFF1B3028),
        onBackground = Color(0xFFECFDF5),
        onSurface = Color(0xFFECFDF5),
        onSurfaceVariant = Color(0xFF9AC2B3),
        outline = Color(0xFF2B4B3E)
    ),
    iconContainerColor = Color(0xFF065F46),
    iconBorderColor = Color(0xFF6EE7B7),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFFA7F3D0),
    ambientBottom = Color(0xFFF5FBF8)
)

private val WarmAmberPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFFB45309),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFF57534E),
        secondaryContainer = Color(0xFFF5EFE6),
        onSecondaryContainer = Color(0xFF44403C),
        tertiary = Color(0xFF0D9488),
        background = Color(0xFFFFFBF4),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF5EDE0),
        onBackground = Color(0xFF241D15),
        onSurface = Color(0xFF241D15),
        onSurfaceVariant = Color(0xFF64584C),
        outline = Color(0xFFE3D5C3)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFFCD34D),
        onPrimary = Color(0xFF451A03),
        primaryContainer = Color(0xFF92400E),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFD6D3D1),
        secondaryContainer = Color(0xFF2B231A),
        tertiary = Color(0xFF5EEAD4),
        background = Color(0xFF17130E),
        surface = Color(0xFF211B14),
        surfaceVariant = Color(0xFF2D251C),
        onBackground = Color(0xFFFEF9EF),
        onSurface = Color(0xFFFEF9EF),
        onSurfaceVariant = Color(0xFFC7B8A5),
        outline = Color(0xFF493D30)
    ),
    iconContainerColor = Color(0xFF92400E),
    iconBorderColor = Color(0xFFFCD34D),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFFFDE68A),
    ambientBottom = Color(0xFFFFFBF4)
)

private val MinimalGraphitePalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF334155),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF4F46E5),
        secondaryContainer = Color(0xFFE0E7FF),
        onSecondaryContainer = Color(0xFF1E1B4B),
        tertiary = Color(0xFF0F766E),
        background = Color(0xFFF8FAFC),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEDF1F5),
        onBackground = Color(0xFF0F172A),
        onSurface = Color(0xFF0F172A),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFE2E8F0),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF8FAFC),
        secondary = Color(0xFFA5B4FC),
        secondaryContainer = Color(0xFF232834),
        tertiary = Color(0xFF5EEAD4),
        background = Color(0xFF121417),
        surface = Color(0xFF1B1E23),
        surfaceVariant = Color(0xFF262A31),
        onBackground = Color(0xFFF1F5F9),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFFA1AAB8),
        outline = Color(0xFF383E49)
    ),
    iconContainerColor = Color(0xFF272B33),
    iconBorderColor = Color(0xFFE2E8F0),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFF334155),
    ambientBottom = Color(0xFF121417)
)

private val SoftAuroraPalette = VariantPalette(
    lightScheme = lightColorScheme(
        primary = Color(0xFF4338CA),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondary = Color(0xFF0D9488),
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        tertiary = Color(0xFF7C3AED),
        background = Color(0xFFF6F7FE),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEAEFFB),
        onBackground = Color(0xFF141830),
        onSurface = Color(0xFF141830),
        onSurfaceVariant = Color(0xFF4B5272),
        outline = Color(0xFFCBD2EC)
    ),
    darkScheme = darkColorScheme(
        primary = Color(0xFFA5B4FC),
        onPrimary = Color(0xFF1E1B4B),
        primaryContainer = Color(0xFF3730A3),
        onPrimaryContainer = Color(0xFFE0E7FF),
        secondary = Color(0xFF5EEAD4),
        secondaryContainer = Color(0xFF162A36),
        tertiary = Color(0xFFC4B5FD),
        background = Color(0xFF0E1220),
        surface = Color(0xFF161B2E),
        surfaceVariant = Color(0xFF202740),
        onBackground = Color(0xFFEEF2FF),
        onSurface = Color(0xFFEEF2FF),
        onSurfaceVariant = Color(0xFFA3ACD0),
        outline = Color(0xFF333D61)
    ),
    iconContainerColor = Color(0xFF1E1B4B),
    iconBorderColor = Color(0xFF5EEAD4),
    iconTintOverlay = Color.White,
    ambientTop = Color(0xFF312E81),
    ambientBottom = Color(0xFF0F766E)
)

fun paletteForVariant(variant: VisualVariant): VariantPalette = when (variant) {
    VisualVariant.CLASSIC_NIGHT -> ClassicNightPalette
    VisualVariant.CLASSIC_DAY -> ClassicDayPalette
    VisualVariant.LAVENDER_STUDY -> LavenderStudyPalette
    VisualVariant.SERENE_SKY -> SereneSkyPalette
    VisualVariant.MINT_FOREST -> MintForestPalette
    VisualVariant.WARM_AMBER -> WarmAmberPalette
    VisualVariant.MINIMAL_GRAPHITE -> MinimalGraphitePalette
    VisualVariant.SOFT_AURORA -> SoftAuroraPalette
}

data class VariantSwatchColors(
    val background: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

fun swatchColorsForVariant(variant: VisualVariant): VariantSwatchColors {
    val palette = paletteForVariant(variant)
    val scheme = if (variant.prefersDark) palette.darkScheme else palette.lightScheme
    return VariantSwatchColors(
        background = scheme.background,
        primary = scheme.primary,
        secondary = scheme.secondary,
        tertiary = scheme.tertiary
    )
}

fun enforceUltraDarkScheme(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = Color.Black,
    surface = Color(0xFF050608),
    surfaceVariant = Color(0xFF0C0F14),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF040507),
    surfaceContainer = Color(0xFF080A0E),
    surfaceContainerHigh = Color(0xFF0D1017),
    surfaceContainerHighest = Color(0xFF131722),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFD6DCE8),
    outline = Color(0xFF28303E),
    outlineVariant = Color(0xFF1A202B)
)
