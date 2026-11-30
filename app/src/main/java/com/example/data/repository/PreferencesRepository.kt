package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val Context.noviqPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noviq_study_preferences"
)

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class MotionLevel(val label: String, val subtitle: String) {
    FULL("Fluida", "Animaciones completas y fondos vivos"),
    MODERATE("Moderada", "Transiciones suaves con menor carga"),
    REDUCED("Desactivada", "Máximo ahorro de batería y rendimiento");

    companion object {
        fun fromRaw(raw: String?, legacyReduceMotion: Boolean = false): MotionLevel {
            val found = entries.firstOrNull { it.name == raw }
            if (found != null) return found
            return if (legacyReduceMotion) REDUCED else FULL
        }
    }
}

enum class BackgroundStyle(val label: String, val description: String) {
    NOVIQ_NATIVE("Nativo Noviq", "Resplandor neón sutil y ondas propias de Noviq"),
    SYSTEM_ANDROID("Tema Android", "Armoniza con los colores del sistema"),
    UNIVERSE("Universo", "Nebulosa espacial y estrellas en movimiento suave"),
    MATHEMATICS("Matemáticas", "Coordenadas, ondas senoidales y geometría sutil"),
    SCIENCE("Ciencias", "Órbitas atómicas y partículas suaves"),
    CUSTOM_IMAGE("Imagen propia", "Fondo elegido desde tu galería"),
    SOLID_CLEAN("Sin animación", "Fondo sólido de máximo rendimiento");

    companion object {
        fun fromRaw(raw: String?): BackgroundStyle = when (raw) {
            "SOFT_GRADIENT" -> NOVIQ_NATIVE
            "SUBTLE_ORBS" -> UNIVERSE
            else -> entries.firstOrNull { it.name == raw } ?: NOVIQ_NATIVE
        }
    }
}

/**
 * Monochrome & adaptive icon options in black and white.
 */
enum class IconMonochromeStyle(
    val label: String,
    val subtitle: String
) {
    BLACK("Negro", "Fondo negro con trazo blanco"),
    WHITE("Blanco", "Fondo blanco con trazo negro"),
    AUTO_CONTRAST("Auto B/N", "Cambia entre blanco y negro según el tema"),
    CHARCOAL("Grafito B/N", "Negro suave con borde blanco");

    companion object {
        fun fromRaw(raw: String?): IconMonochromeStyle =
            entries.firstOrNull { it.name == raw } ?: AUTO_CONTRAST
    }
}

/**
 * 8 harmonious visual variants (light, dark, and soft study tones).
 */
enum class VisualVariant(
    val displayName: String,
    val subtitle: String,
    val prefersDark: Boolean
) {
    CLASSIC_NIGHT("Noche Clásica", "Azul profundo nocturno", true),
    CLASSIC_DAY("Día Claro", "Pizarra clara limpia", false),
    LAVENDER_STUDY("Lavanda Estudio", "Tonos violeta serenos", false),
    SERENE_SKY("Cielo Sereno", "Azul calma para concentración", false),
    MINT_FOREST("Bosque Menta", "Verde botánico equilibrado", false),
    WARM_AMBER("Ámbar Cálido", "Papel cálido sin fatiga visual", false),
    MINIMAL_GRAPHITE("Grafito Minimal", "Oscuro suave de alto contraste", true),
    SOFT_AURORA("Aurora Suave", "Índigo y turquesa nocturno", true);

    companion object {
        fun fromRaw(raw: String?): VisualVariant =
            entries.firstOrNull { it.name == raw } ?: SERENE_SKY
    }
}

enum class VoiceProfile(
    val label: String,
    val subtitle: String,
    val pitch: Float,
    val defaultRate: Float
) {
    SERENA("Serena (Español)", "Tono equilibrado y cálido para estudiar", 1.0f, 0.98f),
    DIDACTICA("Didáctica (Pausada)", "Ritmo pausado para seguir cada paso", 1.04f, 0.88f),
    AGIL("Ágil (Repaso)", "Lectura dinámica para repaso rápido", 1.02f, 1.14f),
    PROFUNDA("Profunda (Serena)", "Tono grave y sereno de estudio", 0.86f, 0.96f);

    companion object {
        fun fromRaw(raw: String?): VoiceProfile =
            entries.firstOrNull { it.name == raw } ?: SERENA
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val visualVariant: VisualVariant = VisualVariant.SERENE_SKY,
    val iconStyle: IconMonochromeStyle = IconMonochromeStyle.AUTO_CONTRAST,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.NOVIQ_NATIVE,
    val customBackgroundPath: String = "",
    val liquidGlassEnabled: Boolean = true,
    val liquidGlassBlur: Float = 0.65f,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val voiceSpeechRate: Float = 1.0f,
    val voiceProfile: VoiceProfile = VoiceProfile.SERENA,
    val voiceName: String = "",
    val externalWebUrl: String = DEFAULT_EXTERNAL_WEB_URL
) {
    val reduceMotion: Boolean
        get() = motionLevel == MotionLevel.REDUCED

    val moderateMotion: Boolean
        get() = motionLevel == MotionLevel.MODERATE

    companion object {
        const val DEFAULT_EXTERNAL_WEB_URL = "https://noviq-app.github.io/noviq"
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val VISUAL_VARIANT = stringPreferencesKey("visual_variant")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val CUSTOM_BACKGROUND_PATH = stringPreferencesKey("custom_background_path")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val LIQUID_GLASS_BLUR = floatPreferencesKey("liquid_glass_blur")
        val MOTION_LEVEL = stringPreferencesKey("motion_level")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val EXTERNAL_WEB_URL = stringPreferencesKey("external_web_url")
    }

    val preferences: Flow<AppPreferences> = context.noviqPreferencesDataStore.data.map { prefs ->
        val legacyReduce = prefs[Keys.REDUCE_MOTION] ?: false
        val motionLevel = MotionLevel.fromRaw(prefs[Keys.MOTION_LEVEL], legacyReduce)
        val savedBgPath = prefs[Keys.CUSTOM_BACKGROUND_PATH].orEmpty()
        val validBgPath = if (savedBgPath.isNotBlank() && File(savedBgPath).exists()) savedBgPath else ""
        val rawBgStyle = BackgroundStyle.fromRaw(prefs[Keys.BACKGROUND_STYLE])
        val resolvedBgStyle = if (rawBgStyle == BackgroundStyle.CUSTOM_IMAGE && validBgPath.isBlank()) {
            BackgroundStyle.NOVIQ_NATIVE
        } else {
            rawBgStyle
        }

        AppPreferences(
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            visualVariant = VisualVariant.fromRaw(prefs[Keys.VISUAL_VARIANT]),
            iconStyle = IconMonochromeStyle.fromRaw(prefs[Keys.ICON_STYLE]),
            backgroundStyle = resolvedBgStyle,
            customBackgroundPath = validBgPath,
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: true,
            liquidGlassBlur = (prefs[Keys.LIQUID_GLASS_BLUR] ?: 0.65f).coerceIn(0.15f, 1f),
            motionLevel = motionLevel,
            voiceSpeechRate = (prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            voiceProfile = VoiceProfile.fromRaw(prefs[Keys.VOICE_PROFILE]),
            voiceName = prefs[Keys.VOICE_NAME].orEmpty(),
            externalWebUrl = prefs[Keys.EXTERNAL_WEB_URL]
                ?.takeIf { it.isNotBlank() }
                ?: AppPreferences.DEFAULT_EXTERNAL_WEB_URL
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.noviqPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setVisualVariant(variant: VisualVariant) {
        context.noviqPreferencesDataStore.edit { it[Keys.VISUAL_VARIANT] = variant.name }
    }

    suspend fun setIconStyle(style: IconMonochromeStyle) {
        context.noviqPreferencesDataStore.edit { it[Keys.ICON_STYLE] = style.name }
    }

    suspend fun setBackgroundStyle(style: BackgroundStyle) {
        context.noviqPreferencesDataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
    }

    suspend fun setLiquidGlassBlur(intensity: Float) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIQUID_GLASS_BLUR] = intensity.coerceIn(0.15f, 1f)
        }
    }

    suspend fun setMotionLevel(level: MotionLevel) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.MOTION_LEVEL] = level.name
            it[Keys.REDUCE_MOTION] = (level == MotionLevel.REDUCED)
        }
    }

    suspend fun setReduceMotion(reduce: Boolean) {
        setMotionLevel(if (reduce) MotionLevel.REDUCED else MotionLevel.FULL)
    }

    suspend fun saveCustomBackgroundFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val decoded = decodeUriBitmap(uri) ?: return@withContext false
        val scaled = downscaleBitmap(decoded, maxDim = 1600)
        val bgDir = File(context.filesDir, "noviq_bg").apply { mkdirs() }
        val outFile = File(bgDir, "custom_background.jpg")
        val saved = runCatching {
            FileOutputStream(outFile).use { stream ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            }
            true
        }.getOrDefault(false)
        if (!saved) return@withContext false

        context.noviqPreferencesDataStore.edit {
            it[Keys.CUSTOM_BACKGROUND_PATH] = outFile.absolutePath
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.CUSTOM_IMAGE.name
        }
        true
    }

    suspend fun clearCustomBackground() = withContext(Dispatchers.IO) {
        val bgFile = File(context.filesDir, "noviq_bg/custom_background.jpg")
        runCatching { if (bgFile.exists()) bgFile.delete() }
        context.noviqPreferencesDataStore.edit {
            it[Keys.CUSTOM_BACKGROUND_PATH] = ""
            if (it[Keys.BACKGROUND_STYLE] == BackgroundStyle.CUSTOM_IMAGE.name) {
                it[Keys.BACKGROUND_STYLE] = BackgroundStyle.NOVIQ_NATIVE.name
            }
        }
    }

    suspend fun setVoiceSpeechRate(rate: Float) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.VOICE_SPEECH_RATE] = rate.coerceIn(0.8f, 1.25f)
        }
    }

    suspend fun setVoiceProfile(profile: VoiceProfile) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.VOICE_PROFILE] = profile.name
            it[Keys.VOICE_SPEECH_RATE] = profile.defaultRate
        }
    }

    suspend fun setVoiceName(name: String) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.VOICE_NAME] = name
        }
    }

    suspend fun setExternalWebUrl(url: String) {
        val normalized = url.trim().ifBlank { AppPreferences.DEFAULT_EXTERNAL_WEB_URL }
        context.noviqPreferencesDataStore.edit { it[Keys.EXTERNAL_WEB_URL] = normalized }
    }

    private fun decodeUriBitmap(uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        // Fallback through stream if needed
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
