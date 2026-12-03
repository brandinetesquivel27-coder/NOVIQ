package com.example.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.BundledFontStyle
import java.io.File

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
    Font(R.font.space_grotesk, FontWeight.ExtraBold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.ExtraBold)
)

val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold),
    Font(R.font.poppins, FontWeight.ExtraBold)
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
    Font(R.font.playfair_display, FontWeight.ExtraBold)
)

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val RobotoMonoFontFamily = FontFamily(
    Font(R.font.roboto_mono, FontWeight.Normal),
    Font(R.font.roboto_mono, FontWeight.Medium),
    Font(R.font.roboto_mono, FontWeight.SemiBold),
    Font(R.font.roboto_mono, FontWeight.Bold)
)

val NunitoFontFamily = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.Medium),
    Font(R.font.nunito, FontWeight.SemiBold),
    Font(R.font.nunito, FontWeight.Bold),
    Font(R.font.nunito, FontWeight.ExtraBold)
)

fun fontFamilyPairFor(
    fontStyleId: String,
    customFontPath: String,
    downloadedFontFile: File? = null
): Pair<FontFamily, FontFamily> {
    if (fontStyleId == "CUSTOM_FILE" && customFontPath.isNotBlank()) {
        val file = File(customFontPath)
        if (file.exists()) {
            val tf = runCatching { Typeface.createFromFile(file) }.getOrNull()
            if (tf != null) {
                val ff = FontFamily(tf)
                return ff to ff
            }
        }
    }
    if (downloadedFontFile != null && downloadedFontFile.exists()) {
        val tf = runCatching { Typeface.createFromFile(downloadedFontFile) }.getOrNull()
        if (tf != null) {
            val ff = FontFamily(tf)
            return ff to ff
        }
    }
    return when (BundledFontStyle.fromId(fontStyleId)) {
        BundledFontStyle.NOVIQ_MODERNO -> SpaceGroteskFontFamily to PlusJakartaFontFamily
        BundledFontStyle.PIXEL_GEOMETRIC -> OutfitFontFamily to OutfitFontFamily
        BundledFontStyle.POPPINS_PRO -> PoppinsFontFamily to PoppinsFontFamily
        BundledFontStyle.EDITORIAL_SERIF -> PlayfairDisplayFontFamily to LoraFontFamily
        BundledFontStyle.TECH_MONO -> RobotoMonoFontFamily to RobotoMonoFontFamily
        BundledFontStyle.FRIENDLY_ROUNDED -> NunitoFontFamily to NunitoFontFamily
    }
}

fun buildNoviqTypography(
    fontStyleId: String = BundledFontStyle.NOVIQ_MODERNO.id,
    customFontPath: String = "",
    downloadedFontFile: File? = null,
    fontScale: Float = 1.0f
): Typography {
    val scale = fontScale.coerceIn(0.85f, 1.35f)
    fun s(spValue: Float) = (spValue * scale).sp
    val (displayFamily, bodyFamily) = fontFamilyPairFor(fontStyleId, customFontPath, downloadedFontFile)
    return Typography(
        displayMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = s(38f),
            lineHeight = s(44f),
            letterSpacing = (-0.6).sp
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = s(32f),
            lineHeight = s(38f),
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = s(28f),
            lineHeight = s(34f),
            letterSpacing = (-0.35).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = s(24f),
            lineHeight = s(30f),
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(21f),
            lineHeight = s(27f)
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(19f),
            lineHeight = s(25f)
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(16f),
            lineHeight = s(22f)
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(14f),
            lineHeight = s(20f)
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(16f),
            lineHeight = s(24f)
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(14f),
            lineHeight = s(21f)
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(17f)
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(14f),
            lineHeight = s(20f)
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(12f),
            lineHeight = s(16f)
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(11f),
            lineHeight = s(14f)
        )
    )
}

val NoviqTypography = buildNoviqTypography()
