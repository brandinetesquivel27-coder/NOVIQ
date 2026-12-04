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
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
    FULL("Fluida", "60/120 Hz completos con ondas y brillo"),
    MODERATE("Moderada", "Transiciones suaves con menor carga"),
    REDUCED("Ahorro batería", "Reduce animaciones para ahorrar energía");

    companion object {
        fun fromRaw(raw: String?, legacyReduceMotion: Boolean = false): MotionLevel {
            val found = entries.firstOrNull { it.name == raw }
            if (found != null) return found
            return if (legacyReduceMotion) REDUCED else FULL
        }
    }
}

enum class AnimationSpeed(val label: String, val durationMultiplier: Float) {
    SLOW("Lenta", 1.55f),
    FLUID("Fluida", 1.0f),
    FAST("Rápida", 0.62f);

    companion object {
        fun fromRaw(raw: String?): AnimationSpeed =
            entries.firstOrNull { it.name == raw } ?: FLUID
    }
}

enum class AssistantEngineMode(val label: String, val subtitle: String) {
    FAST_LITE("Rápido (Flash Lite)", "Motor Gemini 3.5 Flash Lite · Disponible para todos e Invitado"),
    AUTO_REASONING("Automático (Flash Lite)", "Motor Gemini 3.5 Flash Lite · Disponible para todos e Invitado"),
    DEEP_ARGON("Razonamiento Profundo", "Exclusivo con cuenta · Gemini 3.8 Flash + Gemini Decision");

    companion object {
        fun fromRaw(raw: String?): AssistantEngineMode =
            entries.firstOrNull { it.name == raw } ?: FAST_LITE
    }
}

enum class StudyLanguage(val label: String, val promptHint: String) {
    ES_LATAM("Español (Latinoamérica)", "Español latinoamericano claro para secundaria"),
    ES_ES("Español (España)", "Español peninsular claro para secundaria"),
    BILINGUAL_EN("Bilingüe (ES + EN)", "Explica en español e incluye términos clave en inglés");

    companion object {
        fun fromRaw(raw: String?): StudyLanguage =
            entries.firstOrNull { it.name == raw } ?: ES_LATAM
    }
}

enum class WallpaperCategory(val label: String, val subtitle: String) {
    NOVIQ("Noviq", "Fondos geométricos y animados con sello N·Q"),
    PAISAJES("Paisajes", "Escenarios serenos con movimiento natural"),
    ARTE("Arte", "Composiciones abstractas y geometría 3D"),
    ANIMALES("Animales", "Figuras origami únicas en movimiento"),
    MUSICA("Música", "Ondas acústicas, vinilo y ritmo lo-fi"),
    UNIVERSO("Universo", "Planetas realistas y la Vía Láctea en órbita");
}

/**
 * 36 preloaded procedural wallpapers (6 per category across 6 categories).
 */
enum class WallpaperPreset(
    val category: WallpaperCategory,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long
) {
    // 6 Noviq
    NOVIQ_NEON_ORBIT(WallpaperCategory.NOVIQ, "Órbita NQ", 0xFF38BDF8, 0xFF6366F1, 0xFFA855F7),
    NOVIQ_GLASS_MONO(WallpaperCategory.NOVIQ, "Cristal N·Q", 0xFF94A3B8, 0xFF334155, 0xFF38BDF8),
    NOVIQ_CYBER_MINT(WallpaperCategory.NOVIQ, "Menta Neón", 0xFF2DD4BF, 0xFF0284C7, 0xFF6366F1),
    NOVIQ_AURORA_PULSE(WallpaperCategory.NOVIQ, "Pulso Aurora", 0xFF818CF8, 0xFF06B6D4, 0xFFC084FC),
    NOVIQ_PRISM_LIGHT(WallpaperCategory.NOVIQ, "Prisma Claro", 0xFF60A5FA, 0xFFE0F2FE, 0xFF38BDF8),
    NOVIQ_DEEP_INK(WallpaperCategory.NOVIQ, "Tinta Profunda", 0xFF1E293B, 0xFF0EA5E9, 0xFF4F46E5),

    // 6 Paisajes
    LANDSCAPE_ANDES_DAWN(WallpaperCategory.PAISAJES, "Amanecer Andino", 0xFFF59E0B, 0xFF0EA5E9, 0xFF1E3A8A),
    LANDSCAPE_TURQUOISE_LAKE(WallpaperCategory.PAISAJES, "Lago Turquesa", 0xFF06B6D4, 0xFF0F766E, 0xFFBAE6FD),
    LANDSCAPE_MIST_FOREST(WallpaperCategory.PAISAJES, "Bosque Neblina", 0xFF10B981, 0xFF064E3B, 0xFFA7F3D0),
    LANDSCAPE_NIGHT_SKY(WallpaperCategory.PAISAJES, "Cielo Nocturno", 0xFF312E81, 0xFF0F172A, 0xFF7DD3FC),
    LANDSCAPE_GOLDEN_VALLEY(WallpaperCategory.PAISAJES, "Valle Dorado", 0xFFD97706, 0xFF78350F, 0xFFFDE68A),
    LANDSCAPE_PACIFIC_COAST(WallpaperCategory.PAISAJES, "Costa Pacífica", 0xFF0284C7, 0xFF38BDF8, 0xFFFDBA74),

    // 6 Arte
    ART_INDIGO_WATERCOLOR(WallpaperCategory.ARTE, "Acuarela Índigo", 0xFF4F46E5, 0xFFEC4899, 0xFF38BDF8),
    ART_GEOMETRIC_VITRAL(WallpaperCategory.ARTE, "Vitral Geométrico", 0xFF7C3AED, 0xFF14B8A6, 0xFFF59E0B),
    ART_MINIMAL_INK(WallpaperCategory.ARTE, "Tinta Minimal", 0xFF475569, 0xFF94A3B8, 0xFF0F172A),
    ART_MODERN_TERRACOTTA(WallpaperCategory.ARTE, "Terracota Moderna", 0xFFEA580C, 0xFFF43F5E, 0xFFFDE047),
    ART_CELESTE_OIL(WallpaperCategory.ARTE, "Óleo Celeste", 0xFF0369A1, 0xFF6366F1, 0xFFE0F2FE),
    ART_PASTEL_PRISM(WallpaperCategory.ARTE, "Prisma Pastel", 0xFFA78BFA, 0xFFF472B6, 0xFF6EE7B7),

    // 6 Animales
    ANIMAL_NEON_HUMMINGBIRD(WallpaperCategory.ANIMALES, "Colibrí Neón", 0xFF14B8A6, 0xFF38BDF8, 0xFFA855F7),
    ANIMAL_ANDEAN_FOX(WallpaperCategory.ANIMALES, "Zorro Andino", 0xFFF97316, 0xFF9A3412, 0xFFFED7AA),
    ANIMAL_COSMIC_WHALE(WallpaperCategory.ANIMALES, "Ballena Cósmica", 0xFF1D4ED8, 0xFF38BDF8, 0xFF7C3AED),
    ANIMAL_WISE_OWL(WallpaperCategory.ANIMALES, "Búho Sabio", 0xFF6366F1, 0xFFFBBF24, 0xFF1E1B4B),
    ANIMAL_CRYSTAL_BUTTERFLY(WallpaperCategory.ANIMALES, "Mariposa Cristal", 0xFFEC4899, 0xFF8B5CF6, 0xFF67E8F9),
    ANIMAL_NIGHT_CONDOR(WallpaperCategory.ANIMALES, "Cóndor Nocturno", 0xFF334155, 0xFF64748B, 0xFF7DD3FC),

    // 6 Música
    MUSIC_LOFI_WAVES(WallpaperCategory.MUSICA, "Ondas Lo-Fi", 0xFF8B5CF6, 0xFFF43F5E, 0xFF38BDF8),
    MUSIC_NIGHT_VINYL(WallpaperCategory.MUSICA, "Vinilo Nocturno", 0xFF1E293B, 0xFFF59E0B, 0xFF94A3B8),
    MUSIC_WARM_ACOUSTIC(WallpaperCategory.MUSICA, "Acústica Cálida", 0xFFB45309, 0xFFFB923C, 0xFFFEF3C7),
    MUSIC_NEON_SYNTH(WallpaperCategory.MUSICA, "Sintetizador Neón", 0xFF06B6D4, 0xFFD946EF, 0xFF4F46E5),
    MUSIC_MINIMAL_PIANO(WallpaperCategory.MUSICA, "Piano Minimal", 0xFF334155, 0xFFCBD5E1, 0xFF0F172A),
    MUSIC_AMBIENT_ECHO(WallpaperCategory.MUSICA, "Eco Ambiental", 0xFF0D9488, 0xFF38BDF8, 0xFFA7F3D0),

    // 6 Universo (Planetas realistas y Vía Láctea)
    UNIVERSE_EARTH(WallpaperCategory.UNIVERSO, "Tierra", 0xFF0284C7, 0xFF10B981, 0xFFE0F2FE),
    UNIVERSE_MOON(WallpaperCategory.UNIVERSO, "Luna", 0xFF94A3B8, 0xFF475569, 0xFFF8FAFC),
    UNIVERSE_SATURN(WallpaperCategory.UNIVERSO, "Saturno", 0xFFEAB308, 0xFF92400E, 0xFFFEF08A),
    UNIVERSE_JUPITER(WallpaperCategory.UNIVERSO, "Júpiter", 0xFFEA580C, 0xFF9A3412, 0xFFFED7AA),
    UNIVERSE_URANUS(WallpaperCategory.UNIVERSO, "Urano", 0xFF22D3EE, 0xFF0E7490, 0xFFCFFAFE),
    UNIVERSE_MILKY_WAY(WallpaperCategory.UNIVERSO, "Vía Láctea", 0xFF6366F1, 0xFFA855F7, 0xFF38BDF8);

    companion object {
        fun byCategory(category: WallpaperCategory): List<WallpaperPreset> =
            entries.filter { it.category == category }

        fun fromRaw(raw: String?): WallpaperPreset =
            entries.firstOrNull { it.name == raw } ?: NOVIQ_NEON_ORBIT
    }
}

enum class BackgroundStyle(val label: String, val description: String) {
    NOVIQ_NATIVE("Nativo Noviq", "Resplandor neón sutil y ondas propias de Noviq"),
    PRELOADED_GALLERY("Galería Noviq", "36 fondos (Noviq, paisajes, arte, animales, música y universo)"),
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
 * 8 icon styles requested by the user.
 */
enum class IconMonochromeStyle(
    val label: String,
    val subtitle: String
) {
    CLARO("Claro", "Fondo claro con icono nítido"),
    OSCURO("Oscuro", "Fondo oscuro con icono blanco"),
    AZUL_NOCHE("Azul Noche", "Azul académico nocturno"),
    DEGRADADO("Degradado", "Degradado sutil M3"),
    GRADIENTE("Gradiente", "Gradiente neón brillante"),
    CRISTAL("Cristal", "Relieve 3D con brillo"),
    ELEGANTE("Elegante", "Estilo tipográfico serif"),
    SIMPLE("Simple", "Minimalista sin bordes");

    companion object {
        fun fromRaw(raw: String?): IconMonochromeStyle = when (raw) {
            "BLACK" -> OSCURO
            "WHITE" -> CLARO
            "AUTO_CONTRAST" -> CRISTAL
            "CHARCOAL" -> AZUL_NOCHE
            "NEON_NQ" -> GRADIENTE
            "CRYSTAL_GLASS" -> CRISTAL
            "ROYAL_INDIGO" -> AZUL_NOCHE
            "EMERALD_STEM" -> DEGRADADO
            else -> entries.firstOrNull { it.name == raw } ?: CRISTAL
        }
    }
}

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

enum class GeminiLiveVoice(
    val apiVoiceName: String,
    val label: String,
    val subtitle: String,
    val pitch: Float,
    val defaultRate: Float
) {
    KORE("Kore", "Kore (Natural)", "Voz cálida, clara y equilibrada estilo Gemini Live", 1.02f, 1.0f),
    ZEPHYR("Zephyr", "Zephyr (Brillante)", "Entonación fresca y amigable para dialogar", 1.08f, 1.04f),
    PUCK("Puck", "Puck (Dinámica)", "Ágil y expresiva para repaso rápido", 1.05f, 1.10f),
    CHARON("Charon", "Charon (Profunda)", "Timbre grave y sereno para explicaciones largas", 0.85f, 0.96f),
    AOEDE("Aoede", "Aoede (Melódica)", "Suave, didáctica y pausada en español", 1.00f, 0.94f);

    companion object {
        fun fromRaw(raw: String?): GeminiLiveVoice =
            entries.firstOrNull { it.name == raw || it.apiVoiceName.equals(raw, ignoreCase = true) } ?: KORE
    }
}

data class StorageUsageSummary(
    val imagesBytes: Long = 0L,
    val customBackgroundBytes: Long = 0L,
    val cacheBytes: Long = 0L
) {
    val totalBytes: Long
        get() = imagesBytes + customBackgroundBytes + cacheBytes

    fun formattedTotal(): String = formatBytes(totalBytes)
    fun formattedImages(): String = formatBytes(imagesBytes)
    fun formattedBackground(): String = formatBytes(customBackgroundBytes)
    fun formattedCache(): String = formatBytes(cacheBytes)

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${"%.1f".format(kb)} KB"
        val mb = kb / 1024.0
        return "${"%.2f".format(mb)} MB"
    }
}

enum class SoundPack(val label: String, val subtitle: String) {
    MODERN("Moderno (Marimba)", "Sonidos limpios tipo marimba y gota"),
    CLASSICAL("Clásico (Armónico)", "Acordes acústicos cálidos"),
    RELAXING("Relajante (Lo-Fi)", "Tonos suaves y calmados de estudio");

    companion object {
        fun fromRaw(raw: String?): SoundPack =
            entries.firstOrNull { it.name == raw } ?: MODERN
    }
}

enum class CalendarCellShape(val label: String) {
    CIRCLE("Círculo"),
    CAPSULE("Cápsula"),
    ROUNDED_SQUARE("Suave"),
    DIAMOND("Diamante");

    companion object {
        fun fromRaw(raw: String?): CalendarCellShape =
            entries.firstOrNull { it.name == raw } ?: ROUNDED_SQUARE
    }
}

enum class CalendarColorTheme(val label: String) {
    STREAK_FIRE("Fuego Racha"),
    ONYX_NEON("Onyx Neón"),
    HEATMAP_EMERALD("Esmeralda"),
    SUBJECT_COLOR("Por Materia");

    companion object {
        fun fromRaw(raw: String?): CalendarColorTheme =
            entries.firstOrNull { it.name == raw } ?: ONYX_NEON
    }
}

enum class CalendarDetailMode(val label: String) {
    CLEAN("Limpio"),
    MINUTES("Minutos"),
    BADGES("Insignias");

    companion object {
        fun fromRaw(raw: String?): CalendarDetailMode =
            entries.firstOrNull { it.name == raw } ?: MINUTES
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val visualVariant: VisualVariant = VisualVariant.SERENE_SKY,
    val iconStyle: IconMonochromeStyle = IconMonochromeStyle.CRISTAL,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.NOVIQ_NATIVE,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.NOVIQ_NEON_ORBIT,
    val customBackgroundPath: String = "",
    val liquidGlassEnabled: Boolean = false,
    val liquidGlassBlur: Float = 0.0f,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FLUID,
    val assistantEngineMode: AssistantEngineMode = AssistantEngineMode.FAST_LITE,
    val studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    val showSourcesAndLinks: Boolean = true,
    val responseRippleSoundEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val soundPack: SoundPack = SoundPack.MODERN,
    val fontStyleId: String = BundledFontStyle.NOVIQ_MODERNO.id,
    val customFontPath: String = "",
    val customFontName: String = "",
    val aiBillingActive: Boolean = false,
    val developerCredits: String = "",
    val lastBackupSummary: String = "",
    val voiceSpeechRate: Float = 1.0f,
    val voiceProfile: VoiceProfile = VoiceProfile.SERENA,
    val voiceName: String = "",
    val liveVoicePreset: GeminiLiveVoice = GeminiLiveVoice.KORE,
    val liveVoiceSpeechRate: Float = 1.0f,
    val liveVoiceName: String = "",
    val liveCaptionsEnabled: Boolean = true,
    val weeklyNotificationsEnabled: Boolean = true,
    val heyNoviqHotwordEnabled: Boolean = false,
    val externalWebUrl: String = DEFAULT_EXTERNAL_WEB_URL,
    val githubRepo: String = DEFAULT_GITHUB_REPO,
    val onboardingCompleted: Boolean = false,
    val calendarCellShape: CalendarCellShape = CalendarCellShape.ROUNDED_SQUARE,
    val calendarColorTheme: CalendarColorTheme = CalendarColorTheme.ONYX_NEON,
    val calendarDetailMode: CalendarDetailMode = CalendarDetailMode.MINUTES,
    val fontScale: Float = 1.0f,
    val highContrastEnabled: Boolean = false
) {
    val reduceMotion: Boolean
        get() = motionLevel == MotionLevel.REDUCED

    val moderateMotion: Boolean
        get() = motionLevel == MotionLevel.MODERATE

    companion object {
        const val DEFAULT_EXTERNAL_WEB_URL = "https://noviq-app-officialweb.ai.studio"
        const val DEFAULT_GITHUB_REPO = "TU_USUARIO/TU_REPO"
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val VISUAL_VARIANT = stringPreferencesKey("visual_variant")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_BACKGROUND_PATH = stringPreferencesKey("custom_background_path")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val LIQUID_GLASS_BLUR = floatPreferencesKey("liquid_glass_blur")
        val MOTION_LEVEL = stringPreferencesKey("motion_level")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val ASSISTANT_ENGINE_MODE = stringPreferencesKey("assistant_engine_mode")
        val STUDY_LANGUAGE = stringPreferencesKey("study_language")
        val SHOW_SOURCES_AND_LINKS = booleanPreferencesKey("show_sources_and_links")
        val RESPONSE_RIPPLE_SOUND = booleanPreferencesKey("response_ripple_sound")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val FONT_STYLE_ID = stringPreferencesKey("font_style_id")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val AI_BILLING_ACTIVE = booleanPreferencesKey("ai_billing_active")
        val DEVELOPER_CREDITS = stringPreferencesKey("developer_credits")
        val LAST_BACKUP_SUMMARY = stringPreferencesKey("last_backup_summary")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val LIVE_VOICE_PRESET = stringPreferencesKey("live_voice_preset")
        val LIVE_VOICE_SPEECH_RATE = floatPreferencesKey("live_voice_speech_rate")
        val LIVE_VOICE_NAME = stringPreferencesKey("live_voice_name")
        val LIVE_CAPTIONS_ENABLED = booleanPreferencesKey("live_captions_enabled")
        val WEEKLY_NOTIFICATIONS = booleanPreferencesKey("weekly_notifications")
        val HEY_NOVIQ_HOTWORD = booleanPreferencesKey("hey_noviq_hotword")
        val LEGACY_HEY_NOVIC_HOTWORD = booleanPreferencesKey("hey_novic_hotword")
        val EXTERNAL_WEB_URL = stringPreferencesKey("external_web_url")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CALENDAR_CELL_SHAPE = stringPreferencesKey("calendar_cell_shape")
        val CALENDAR_COLOR_THEME = stringPreferencesKey("calendar_color_theme")
        val CALENDAR_DETAIL_MODE = stringPreferencesKey("calendar_detail_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST_ENABLED = booleanPreferencesKey("high_contrast_enabled")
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

        val savedFontPath = prefs[Keys.CUSTOM_FONT_PATH].orEmpty()
        val validFontPath = if (savedFontPath.isNotBlank() && File(savedFontPath).exists()) savedFontPath else ""
        val rawFontStyleId = prefs[Keys.FONT_STYLE_ID].orEmpty().ifBlank { BundledFontStyle.NOVIQ_MODERNO.id }
        val resolvedFontStyleId = if (rawFontStyleId == "CUSTOM_FILE" && validFontPath.isBlank()) {
            BundledFontStyle.NOVIQ_MODERNO.id
        } else {
            rawFontStyleId
        }

        AppPreferences(
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            visualVariant = VisualVariant.fromRaw(prefs[Keys.VISUAL_VARIANT]),
            iconStyle = IconMonochromeStyle.fromRaw(prefs[Keys.ICON_STYLE]),
            backgroundStyle = resolvedBgStyle,
            wallpaperPreset = WallpaperPreset.fromRaw(prefs[Keys.WALLPAPER_PRESET]),
            customBackgroundPath = validBgPath,
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: true,
            liquidGlassBlur = (prefs[Keys.LIQUID_GLASS_BLUR] ?: 0.65f).coerceIn(0.15f, 1f),
            motionLevel = motionLevel,
            animationSpeed = AnimationSpeed.fromRaw(prefs[Keys.ANIMATION_SPEED]),
            assistantEngineMode = AssistantEngineMode.fromRaw(prefs[Keys.ASSISTANT_ENGINE_MODE]),
            studyLanguage = StudyLanguage.fromRaw(prefs[Keys.STUDY_LANGUAGE]),
            showSourcesAndLinks = prefs[Keys.SHOW_SOURCES_AND_LINKS] ?: true,
            responseRippleSoundEnabled = prefs[Keys.RESPONSE_RIPPLE_SOUND] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            soundPack = SoundPack.fromRaw(prefs[Keys.SOUND_PACK]),
            fontStyleId = resolvedFontStyleId,
            customFontPath = validFontPath,
            customFontName = prefs[Keys.CUSTOM_FONT_NAME].orEmpty(),
            aiBillingActive = prefs[Keys.AI_BILLING_ACTIVE] ?: false,
            developerCredits = prefs[Keys.DEVELOPER_CREDITS].orEmpty(),
            lastBackupSummary = prefs[Keys.LAST_BACKUP_SUMMARY].orEmpty(),
            voiceSpeechRate = (prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            voiceProfile = VoiceProfile.fromRaw(prefs[Keys.VOICE_PROFILE]),
            voiceName = prefs[Keys.VOICE_NAME].orEmpty(),
            liveVoicePreset = GeminiLiveVoice.fromRaw(prefs[Keys.LIVE_VOICE_PRESET]),
            liveVoiceSpeechRate = (prefs[Keys.LIVE_VOICE_SPEECH_RATE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            liveVoiceName = prefs[Keys.LIVE_VOICE_NAME].orEmpty(),
            liveCaptionsEnabled = prefs[Keys.LIVE_CAPTIONS_ENABLED] ?: true,
            weeklyNotificationsEnabled = prefs[Keys.WEEKLY_NOTIFICATIONS] ?: true,
            heyNoviqHotwordEnabled = prefs[Keys.HEY_NOVIQ_HOTWORD]
                ?: prefs[Keys.LEGACY_HEY_NOVIC_HOTWORD]
                ?: false,
            externalWebUrl = prefs[Keys.EXTERNAL_WEB_URL]
                ?.takeIf { it.isNotBlank() }
                ?: AppPreferences.DEFAULT_EXTERNAL_WEB_URL,
            githubRepo = prefs[Keys.GITHUB_REPO]
                ?.takeIf { it.isNotBlank() }
                ?: AppPreferences.DEFAULT_GITHUB_REPO,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            calendarCellShape = CalendarCellShape.fromRaw(prefs[Keys.CALENDAR_CELL_SHAPE]),
            calendarColorTheme = CalendarColorTheme.fromRaw(prefs[Keys.CALENDAR_COLOR_THEME]),
            calendarDetailMode = CalendarDetailMode.fromRaw(prefs[Keys.CALENDAR_DETAIL_MODE]),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            highContrastEnabled = prefs[Keys.HIGH_CONTRAST_ENABLED] ?: false
        )
    }

    suspend fun currentPreferences(): AppPreferences = preferences.first()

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

    suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.WALLPAPER_PRESET] = preset.name
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.PRELOADED_GALLERY.name
        }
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

    suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        context.noviqPreferencesDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.name }
    }

    suspend fun setAssistantEngineMode(mode: AssistantEngineMode) {
        context.noviqPreferencesDataStore.edit { it[Keys.ASSISTANT_ENGINE_MODE] = mode.name }
    }

    suspend fun setStudyLanguage(language: StudyLanguage) {
        context.noviqPreferencesDataStore.edit { it[Keys.STUDY_LANGUAGE] = language.name }
    }

    suspend fun setShowSourcesAndLinks(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.SHOW_SOURCES_AND_LINKS] = enabled }
    }

    suspend fun setResponseRippleSoundEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.RESPONSE_RIPPLE_SOUND] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setSoundPack(pack: SoundPack) {
        context.noviqPreferencesDataStore.edit { it[Keys.SOUND_PACK] = pack.name }
    }

    suspend fun setFontStyleId(fontStyleId: String) {
        context.noviqPreferencesDataStore.edit { it[Keys.FONT_STYLE_ID] = fontStyleId }
    }

    suspend fun setCustomFont(path: String, name: String) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.CUSTOM_FONT_PATH] = path
            it[Keys.CUSTOM_FONT_NAME] = name
            it[Keys.FONT_STYLE_ID] = "CUSTOM_FILE"
        }
    }

    suspend fun setAiBillingActive(active: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.AI_BILLING_ACTIVE] = active }
    }

    suspend fun setDeveloperCredits(credits: String) {
        context.noviqPreferencesDataStore.edit { it[Keys.DEVELOPER_CREDITS] = credits.trim().take(240) }
    }

    suspend fun setLastBackupSummary(summary: String) {
        context.noviqPreferencesDataStore.edit { it[Keys.LAST_BACKUP_SUMMARY] = summary }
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

    suspend fun setLiveVoicePreset(preset: GeminiLiveVoice) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIVE_VOICE_PRESET] = preset.name
            it[Keys.LIVE_VOICE_SPEECH_RATE] = preset.defaultRate
        }
    }

    suspend fun setLiveVoiceSpeechRate(rate: Float) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIVE_VOICE_SPEECH_RATE] = rate.coerceIn(0.8f, 1.25f)
        }
    }

    suspend fun setLiveVoiceName(name: String) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIVE_VOICE_NAME] = name
        }
    }

    suspend fun setLiveCaptionsEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIVE_CAPTIONS_ENABLED] = enabled
        }
    }

    suspend fun setWeeklyNotificationsEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.WEEKLY_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setHeyNoviqHotwordEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.HEY_NOVIQ_HOTWORD] = enabled
            it.remove(Keys.LEGACY_HEY_NOVIC_HOTWORD)
        }
    }

    suspend fun setExternalWebUrl(url: String) {
        val normalized = url.trim().ifBlank { AppPreferences.DEFAULT_EXTERNAL_WEB_URL }
        context.noviqPreferencesDataStore.edit { it[Keys.EXTERNAL_WEB_URL] = normalized }
    }

    suspend fun setGithubRepo(repo: String) {
        val normalized = normalizeGithubRepoInput(repo).ifBlank { AppPreferences.DEFAULT_GITHUB_REPO }
        context.noviqPreferencesDataStore.edit { it[Keys.GITHUB_REPO] = normalized }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setCalendarCellShape(shape: CalendarCellShape) {
        context.noviqPreferencesDataStore.edit { it[Keys.CALENDAR_CELL_SHAPE] = shape.name }
    }

    suspend fun setCalendarColorTheme(theme: CalendarColorTheme) {
        context.noviqPreferencesDataStore.edit { it[Keys.CALENDAR_COLOR_THEME] = theme.name }
    }

    suspend fun setCalendarDetailMode(mode: CalendarDetailMode) {
        context.noviqPreferencesDataStore.edit { it[Keys.CALENDAR_DETAIL_MODE] = mode.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f)
        }
    }

    suspend fun setHighContrastEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.HIGH_CONTRAST_ENABLED] = enabled
        }
    }

    private fun normalizeGithubRepoInput(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("https://api.github.com/repos/")
            .removeSuffix("/releases/latest")
            .removeSuffix(".git")
            .trim('/')
        return trimmed
    }

    suspend fun calculateStorageUsage(): StorageUsageSummary = withContext(Dispatchers.IO) {
        val imagesSize = dirSize(File(context.filesDir, "noviq_images"))
        val bgSize = dirSize(File(context.filesDir, "noviq_bg")) + dirSize(File(context.filesDir, "noviq_fonts"))
        val cacheSize = dirSize(context.cacheDir)
        StorageUsageSummary(
            imagesBytes = imagesSize,
            customBackgroundBytes = bgSize,
            cacheBytes = cacheSize
        )
    }

    suspend fun clearTemporaryCache(): StorageUsageSummary = withContext(Dispatchers.IO) {
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                child.deleteRecursively()
            }
        }
        calculateStorageUsage()
    }

    suspend fun exportPreferencesJson(): JSONObject {
        val p = currentPreferences()
        return JSONObject().apply {
            put("themeMode", p.themeMode.name)
            put("useDynamicColor", p.useDynamicColor)
            put("visualVariant", p.visualVariant.name)
            put("iconStyle", p.iconStyle.name)
            put("backgroundStyle", p.backgroundStyle.name)
            put("wallpaperPreset", p.wallpaperPreset.name)
            put("liquidGlassEnabled", p.liquidGlassEnabled)
            put("liquidGlassBlur", p.liquidGlassBlur.toDouble())
            put("motionLevel", p.motionLevel.name)
            put("animationSpeed", p.animationSpeed.name)
            put("assistantEngineMode", p.assistantEngineMode.name)
            put("studyLanguage", p.studyLanguage.name)
            put("showSourcesAndLinks", p.showSourcesAndLinks)
            put("responseRippleSoundEnabled", p.responseRippleSoundEnabled)
            put("hapticFeedbackEnabled", p.hapticFeedbackEnabled)
            put("fontStyleId", p.fontStyleId)
            put("developerCredits", p.developerCredits)
            put("voiceSpeechRate", p.voiceSpeechRate.toDouble())
            put("voiceProfile", p.voiceProfile.name)
            put("voiceName", p.voiceName)
            put("liveVoicePreset", p.liveVoicePreset.name)
            put("liveVoiceSpeechRate", p.liveVoiceSpeechRate.toDouble())
            put("liveVoiceName", p.liveVoiceName)
            put("liveCaptionsEnabled", p.liveCaptionsEnabled)
            put("weeklyNotificationsEnabled", p.weeklyNotificationsEnabled)
            put("heyNoviqHotwordEnabled", p.heyNoviqHotwordEnabled)
            put("externalWebUrl", p.externalWebUrl)
            put("githubRepo", p.githubRepo)
            put("fontScale", p.fontScale.toDouble())
            put("highContrastEnabled", p.highContrastEnabled)
        }
    }

    suspend fun importPreferencesJson(obj: JSONObject) {
        context.noviqPreferencesDataStore.edit { prefs ->
            obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.THEME_MODE] = ThemeMode.fromRaw(it).name }
            if (obj.has("useDynamicColor")) prefs[Keys.USE_DYNAMIC_COLOR] = obj.optBoolean("useDynamicColor", true)
            obj.optString("visualVariant").takeIf { it.isNotBlank() }?.let { prefs[Keys.VISUAL_VARIANT] = VisualVariant.fromRaw(it).name }
            obj.optString("iconStyle").takeIf { it.isNotBlank() }?.let { prefs[Keys.ICON_STYLE] = IconMonochromeStyle.fromRaw(it).name }
            obj.optString("backgroundStyle").takeIf { it.isNotBlank() }?.let {
                val style = BackgroundStyle.fromRaw(it)
                prefs[Keys.BACKGROUND_STYLE] = if (style == BackgroundStyle.CUSTOM_IMAGE) BackgroundStyle.PRELOADED_GALLERY.name else style.name
            }
            obj.optString("wallpaperPreset").takeIf { it.isNotBlank() }?.let { prefs[Keys.WALLPAPER_PRESET] = WallpaperPreset.fromRaw(it).name }
            if (obj.has("liquidGlassEnabled")) prefs[Keys.LIQUID_GLASS_ENABLED] = obj.optBoolean("liquidGlassEnabled", true)
            if (obj.has("liquidGlassBlur")) prefs[Keys.LIQUID_GLASS_BLUR] = obj.optDouble("liquidGlassBlur", 0.65).toFloat().coerceIn(0.15f, 1f)
            obj.optString("motionLevel").takeIf { it.isNotBlank() }?.let {
                val lvl = MotionLevel.fromRaw(it)
                prefs[Keys.MOTION_LEVEL] = lvl.name
                prefs[Keys.REDUCE_MOTION] = (lvl == MotionLevel.REDUCED)
            }
            obj.optString("animationSpeed").takeIf { it.isNotBlank() }?.let { prefs[Keys.ANIMATION_SPEED] = AnimationSpeed.fromRaw(it).name }
            obj.optString("assistantEngineMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.ASSISTANT_ENGINE_MODE] = AssistantEngineMode.fromRaw(it).name }
            obj.optString("studyLanguage").takeIf { it.isNotBlank() }?.let { prefs[Keys.STUDY_LANGUAGE] = StudyLanguage.fromRaw(it).name }
            if (obj.has("showSourcesAndLinks")) prefs[Keys.SHOW_SOURCES_AND_LINKS] = obj.optBoolean("showSourcesAndLinks", true)
            if (obj.has("responseRippleSoundEnabled")) prefs[Keys.RESPONSE_RIPPLE_SOUND] = obj.optBoolean("responseRippleSoundEnabled", false)
            if (obj.has("hapticFeedbackEnabled")) prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = obj.optBoolean("hapticFeedbackEnabled", true)
            obj.optString("fontStyleId").takeIf { it.isNotBlank() && it != "CUSTOM_FILE" }?.let { prefs[Keys.FONT_STYLE_ID] = it }
            if (obj.has("developerCredits")) prefs[Keys.DEVELOPER_CREDITS] = obj.optString("developerCredits").take(240)
            if (obj.has("voiceSpeechRate")) prefs[Keys.VOICE_SPEECH_RATE] = obj.optDouble("voiceSpeechRate", 1.0).toFloat().coerceIn(0.8f, 1.25f)
            obj.optString("voiceProfile").takeIf { it.isNotBlank() }?.let { prefs[Keys.VOICE_PROFILE] = VoiceProfile.fromRaw(it).name }
            if (obj.has("voiceName")) prefs[Keys.VOICE_NAME] = obj.optString("voiceName")
            obj.optString("liveVoicePreset").takeIf { it.isNotBlank() }?.let { prefs[Keys.LIVE_VOICE_PRESET] = GeminiLiveVoice.fromRaw(it).name }
            if (obj.has("liveVoiceSpeechRate")) prefs[Keys.LIVE_VOICE_SPEECH_RATE] = obj.optDouble("liveVoiceSpeechRate", 1.0).toFloat().coerceIn(0.8f, 1.25f)
            if (obj.has("liveVoiceName")) prefs[Keys.LIVE_VOICE_NAME] = obj.optString("liveVoiceName")
            if (obj.has("liveCaptionsEnabled")) prefs[Keys.LIVE_CAPTIONS_ENABLED] = obj.optBoolean("liveCaptionsEnabled", true)
            if (obj.has("weeklyNotificationsEnabled")) prefs[Keys.WEEKLY_NOTIFICATIONS] = obj.optBoolean("weeklyNotificationsEnabled", true)
            if (obj.has("heyNoviqHotwordEnabled")) {
                prefs[Keys.HEY_NOVIQ_HOTWORD] = obj.optBoolean("heyNoviqHotwordEnabled", false)
            } else if (obj.has("heyNovicHotwordEnabled")) {
                prefs[Keys.HEY_NOVIQ_HOTWORD] = obj.optBoolean("heyNovicHotwordEnabled", false)
            }
            obj.optString("externalWebUrl").takeIf { it.isNotBlank() }?.let { prefs[Keys.EXTERNAL_WEB_URL] = it }
            obj.optString("githubRepo").takeIf { it.isNotBlank() }?.let { prefs[Keys.GITHUB_REPO] = it }
            if (obj.has("fontScale")) prefs[Keys.FONT_SCALE] = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f)
            if (obj.has("highContrastEnabled")) prefs[Keys.HIGH_CONTRAST_ENABLED] = obj.optBoolean("highContrastEnabled", false)
        }
    }

    private fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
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
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return bitmap.scale(w, h)
    }
}
