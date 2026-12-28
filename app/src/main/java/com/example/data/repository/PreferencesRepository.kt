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
import com.example.data.model.PizarraSubject
import com.example.data.model.SubjectMasteryLevel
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
    DARK("Oscuro"),
    ULTRA_DARK("Ultra Oscuro");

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
    FAST_LITE("Rápido", "Respuestas ágiles y directas · Disponible para todos e Invitado"),
    AUTO_REASONING("Automático", "Balance inteligente para estudiar · Disponible para todos e Invitado"),
    DEEP_ARGON("Profundo", "Exclusivo con cuenta Google · Análisis avanzado paso a paso");

    companion object {
        fun fromRaw(raw: String?): AssistantEngineMode =
            entries.firstOrNull { it.name == raw } ?: FAST_LITE
    }
}

enum class StudyLanguage(
    val label: String,
    val promptHint: String,
    val localeTag: String
) {
    ES_LATAM("Español", "Español latinoamericano claro para secundaria", "es-419"),
    PT_BR("Português", "Português brasileiro claro para ensino médio", "pt-BR"),
    EN("English", "Clear high school English", "en-US");

    companion object {
        fun fromRaw(raw: String?): StudyLanguage = when (raw?.uppercase()) {
            "ES_ES", "ES_LATAM", "ES" -> ES_LATAM
            "PT_BR", "PT" -> PT_BR
            "BILINGUAL_EN", "EN" -> EN
            else -> entries.firstOrNull { it.name == raw } ?: ES_LATAM
        }
    }
}

enum class WallpaperCategory(val label: String, val subtitle: String) {
    NOVIQ("Noviq", "Fondos translúcidos y órbita atómica N·Q"),
    PAISAJES("Paisajes", "Escenarios naturales y atmósferas semirrealistas"),
    ARTE("Arte", "Composiciones dinámicas y trazos cinéticos"),
    ANIMALES("Animales", "Siluetas orgánicas semirrealistas en movimiento"),
    MUSICA("Música", "Ondas reactivas, vinilo y ritmo en vivo"),
    UNIVERSO("Universo", "Planetas, Marte, Sol, Nave Espacial y Tierra Live");
}

enum class MathBackdropStyle(val label: String, val subtitle: String) {
    GEOMETRIA("Geometría", "Sólidos, planos y trazos en cristal"),
    TRIGONOMETRIA("Trigonometría", "Círculo unitario y ondas senoidales"),
    ARITMETICA("Aritmética", "Proporciones, razones y sucesiones"),
    ESTADISTICA("Estadística", "Curvas de distribución y barras de vidrio"),
    CALCULO("Cálculo", "Derivadas tangentes e integrales luminosas"),
    NUMEROS("Números", "Espiral numérica, primos y constantes"),
    ALGEBRA("Álgebra", "Parábolas, ejes cartesianos y funciones");

    companion object {
        fun fromRaw(raw: String?): MathBackdropStyle =
            entries.firstOrNull { it.name == raw } ?: GEOMETRIA
    }
}

enum class ScienceBackdropStyle(val label: String, val subtitle: String) {
    ATOM_CORE("Átomo central", "Núcleo brillante con protones giratorios"),
    QUIMICA("Química", "Anillos moleculares y reacciones en cristal"),
    FISICA("Física", "Campos electromagnéticos y ondas en movimiento"),
    BIOLOGIA("Biología", "Doble hélice de ADN y células luminosas");

    companion object {
        fun fromRaw(raw: String?): ScienceBackdropStyle =
            entries.firstOrNull { it.name == raw } ?: ATOM_CORE
    }
}

enum class LanguageBackdropStyle(val label: String, val subtitle: String) {
    VOICE_WAVES("Ondas de voz", "Ondas acústicas de voz y dictado"),
    POETRY_LETTERS("Letras y poesía", "Estrofas flotantes y trazos literarios"),
    GRAMMAR_RHETORIC("Gramática", "Redes de ideas, conectores y oratoria");

    companion object {
        fun fromRaw(raw: String?): LanguageBackdropStyle =
            entries.firstOrNull { it.name == raw } ?: VOICE_WAVES
    }
}

/**
 * 44 preloaded procedural wallpapers across 6 categories.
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

    // 14 Universo (Sistema Solar, Tierra Live, Nave y Vía Láctea)
    UNIVERSE_LIVE_EARTH(WallpaperCategory.UNIVERSO, "Tierra Live", 0xFF0284C7, 0xFF10B981, 0xFFFDE047),
    UNIVERSE_EARTH(WallpaperCategory.UNIVERSO, "Tierra", 0xFF0284C7, 0xFF10B981, 0xFFE0F2FE),
    UNIVERSE_MOON(WallpaperCategory.UNIVERSO, "Luna", 0xFF94A3B8, 0xFF475569, 0xFFF8FAFC),
    UNIVERSE_MERCURY(WallpaperCategory.UNIVERSO, "Mercurio", 0xFF94A3B8, 0xFF475569, 0xFFCBD5E1),
    UNIVERSE_VENUS(WallpaperCategory.UNIVERSO, "Venus", 0xFFF59E0B, 0xFFB45309, 0xFFFEF08A),
    UNIVERSE_MARS(WallpaperCategory.UNIVERSO, "Marte", 0xFFDC2626, 0xFF7F1D1D, 0xFFFDBA74),
    UNIVERSE_JUPITER(WallpaperCategory.UNIVERSO, "Júpiter", 0xFFEA580C, 0xFF9A3412, 0xFFFED7AA),
    UNIVERSE_SATURN(WallpaperCategory.UNIVERSO, "Saturno", 0xFFEAB308, 0xFF92400E, 0xFFFEF08A),
    UNIVERSE_URANUS(WallpaperCategory.UNIVERSO, "Urano", 0xFF22D3EE, 0xFF0E7490, 0xFFCFFAFE),
    UNIVERSE_NEPTUNE(WallpaperCategory.UNIVERSO, "Neptuno", 0xFF2563EB, 0xFF1E3A8A, 0xFF93C5FD),
    UNIVERSE_PLUTO(WallpaperCategory.UNIVERSO, "Plutón", 0xFFA8A29E, 0xFF57534E, 0xFFE7E5E4),
    UNIVERSE_SUN(WallpaperCategory.UNIVERSO, "El Sol", 0xFFF97316, 0xFFEA580C, 0xFFFEF08A),
    UNIVERSE_SPACESHIP(WallpaperCategory.UNIVERSO, "Nave Espacial", 0xFF38BDF8, 0xFF1E293B, 0xFFF8FAFC),
    UNIVERSE_MILKY_WAY(WallpaperCategory.UNIVERSO, "Vía Láctea", 0xFF6366F1, 0xFFA855F7, 0xFF38BDF8);

    companion object {
        fun byCategory(category: WallpaperCategory): List<WallpaperPreset> =
            entries.filter { it.category == category }

        fun fromRaw(raw: String?): WallpaperPreset =
            entries.firstOrNull { it.name == raw } ?: NOVIQ_NEON_ORBIT
    }
}

enum class GlassmorphismPreset(
    val label: String,
    val subtitle: String,
    val baseHex: Long,
    val deepHex: Long,
    val primarySphereHex: Long,
    val secondarySphereHex: Long
) {
    GLASS_NOCHE(
        label = "Glass Noche",
        subtitle = "Azul noche, celeste y negro intenso con esferas de vidrio",
        baseHex = 0xFF030B1D,
        deepHex = 0xFF092A5E,
        primarySphereHex = 0xFF38BDF8,
        secondarySphereHex = 0xFF1D4ED8
    ),
    GLASS_CRISTAL_AURORA(
        label = "Cristal Aurora",
        subtitle = "Turquesa boreal, zafiro translúcido y reflejos polares",
        baseHex = 0xFF03131E,
        deepHex = 0xFF0E3A5C,
        primarySphereHex = 0xFF2DD4BF,
        secondarySphereHex = 0xFF6366F1
    ),
    GLASS_PRISMA_VIOLETA(
        label = "Prisma Violeta",
        subtitle = "Amatista profunda con órbitas lavanda y neón celeste",
        baseHex = 0xFF0D071E,
        deepHex = 0xFF2C1557,
        primarySphereHex = 0xFFC084FC,
        secondarySphereHex = 0xFF38BDF8
    ),
    GLASS_ESMERALDA_ABISAL(
        label = "Esmeralda Abisal",
        subtitle = "Verde jade sumergido con discos de vidrio esmerilado",
        baseHex = 0xFF02130F,
        deepHex = 0xFF0A3D30,
        primarySphereHex = 0xFF34D399,
        secondarySphereHex = 0xFF0EA5E9
    ),
    GLASS_AMBAR_SOLAR(
        label = "Ámbar Líquido",
        subtitle = "Obsidiana cálida con reflejos dorados y coral traslúcido",
        baseHex = 0xFF160B06,
        deepHex = 0xFF471F10,
        primarySphereHex = 0xFFF59E0B,
        secondarySphereHex = 0xFFFB7185
    ),
    GLASS_PLATINO_ARTICO(
        label = "Platino Ártico",
        subtitle = "Acero nocturno y perla helada de contraste sereno",
        baseHex = 0xFF09121F,
        deepHex = 0xFF1E324D,
        primarySphereHex = 0xFF93C5FD,
        secondarySphereHex = 0xFFE2E8F0
    );

    companion object {
        fun fromRaw(raw: String?): GlassmorphismPreset =
            entries.firstOrNull { it.name == raw } ?: GLASS_NOCHE
    }
}

enum class BackgroundStyle(val label: String, val description: String) {
    NOVIQ_NATIVE("Dinámico Noviq", "Iluminación dinámica suave acorde al tema claro u oscuro"),
    GLASS_NOCHE("Glass Noche", "6 diseños glassmorphism con profundidad y esferas de vidrio"),
    LIVE_DAY("Live Day", "Paisaje oceánico en vivo según la hora y el clima local"),
    PRELOADED_GALLERY("Galería Noviq", "44 fondos (Noviq, paisajes, arte, animales, música y universo)"),
    SYSTEM_ANDROID("Tema Android", "Geometrías Pixel M3 Expressive en vidrio reactivas al toque"),
    UNIVERSE("Universo", "Espacio profundo interactivo: cielo nocturno live, meteoritos, lluvia de estrellas y vía láctea"),
    MATHEMATICS("Matemáticas", "7 temáticas en cristal: Geometría, Trigonometría, Aritmética, Estadística, Cálculo, Números y Álgebra"),
    SCIENCE("Ciencias", "Átomo central con protones giratorios, Química, Física y Biología en glassmorphism"),
    LANGUAGE("Lenguaje", "Ondas de voz, dictado, letras poéticas y gramática en glassmorphism"),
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
 * 16 icon styles for Noviq launcher & badges, led by adaptive Automático.
 */
enum class IconMonochromeStyle(
    val label: String,
    val subtitle: String
) {
    AUTOMATICO("Automático", "Claro de día u oscuro de noche según tu dispositivo"),
    ICON_3D("3D", "Relieve tridimensional profundo"),
    CRISTAL("Cristal", "Prisma zafiro traslúcido facetado"),
    LIQUID_GLASS("Liquid glass", "Glassmorphism fluido con refracción"),
    NEON("Neón", "Brillo eléctrico cian y magenta"),
    GRADIENTE_NEGRO("Gradiente de negro", "Obsidiana cálida a bronce metálico"),
    GRADIENTE_LUZ("Gradiente de luz", "Aurora pastel crema y rosa dorado"),
    TREN_NEGRO("Tren negro", "Riel grafito con banda ámbar"),
    TREN_BLANCO("Tren blanco", "Riel platino con trazo azul"),
    CENIT_BLANCO("Cenit Blanco", "Marfil zen con acento esmeralda"),
    PERLA_AURORA("Perla Aurora", "Perla iridiscente con halo violeta"),
    ESTATICO("Estático", "Verde petróleo sólido de alto contraste"),
    CENIT_DARK("Cenit Dark", "Índigo nocturno de alta precisión"),
    SIMPLE("Simple", "Titanio neutro con sombreado 3D sutil"),
    NEGRO_PURO("Negro puro", "Fondo negro absoluto con emblema blanco"),
    BLANCO_PURO("Blanco puro", "Fondo blanco absoluto con emblema negro");

    companion object {
        fun fromRaw(raw: String?): IconMonochromeStyle = when (raw) {
            "AUTO", "AUTOMATIC", "AUTO_LIGHT_DARK" -> AUTOMATICO
            "BLACK", "OSCURO", "AZUL_NOCHE", "CHARCOAL", "ROYAL_INDIGO" -> CENIT_DARK
            "WHITE", "CLARO" -> CENIT_BLANCO
            "AUTO_CONTRAST", "CRYSTAL_GLASS" -> CRISTAL
            "NEON_NQ", "GRADIENTE" -> NEON
            "DEGRADADO", "EMERALD_STEM" -> GRADIENTE_LUZ
            "ELEGANTE" -> PERLA_AURORA
            else -> entries.firstOrNull { it.name == raw } ?: AUTOMATICO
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
    val iconStyle: IconMonochromeStyle = IconMonochromeStyle.AUTOMATICO,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.NOVIQ_NATIVE,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.NOVIQ_NEON_ORBIT,
    val glassmorphismPreset: GlassmorphismPreset = GlassmorphismPreset.GLASS_NOCHE,
    val mathBackdropStyle: MathBackdropStyle = MathBackdropStyle.GEOMETRIA,
    val scienceBackdropStyle: ScienceBackdropStyle = ScienceBackdropStyle.ATOM_CORE,
    val languageBackdropStyle: LanguageBackdropStyle = LanguageBackdropStyle.VOICE_WAVES,
    val customBackgroundPath: String = "",
    val customImageGlassEnabled: Boolean = true,
    val liquidGlassEnabled: Boolean = false,
    val liquidGlassBlur: Float = 0.65f,
    val animatedTextEnabled: Boolean = true,
    val motionLevel: MotionLevel = MotionLevel.FULL,
    val animationSpeed: AnimationSpeed = AnimationSpeed.FLUID,
    val assistantEngineMode: AssistantEngineMode = AssistantEngineMode.FAST_LITE,
    val studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    val showSourcesAndLinks: Boolean = true,
    val autoSvgEnabled: Boolean = true,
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
    val highContrastEnabled: Boolean = false,
    val studentGrade: String = "3° Secundaria",
    val studentSection: String = "A",
    val welcomeSetupCompleted: Boolean = false,
    val pizarraSelectedSubjects: Set<PizarraSubject> = PizarraSubject.entries.toSet(),
    val pizarraMasteryMap: Map<PizarraSubject, SubjectMasteryLevel> = PizarraSubject.entries.associateWith { SubjectMasteryLevel.NOVATO }
) {
    val reduceMotion: Boolean
        get() = motionLevel == MotionLevel.REDUCED

    val moderateMotion: Boolean
        get() = motionLevel == MotionLevel.MODERATE

    fun masteryFor(subject: PizarraSubject): SubjectMasteryLevel =
        pizarraMasteryMap[subject] ?: SubjectMasteryLevel.NOVATO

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
        val GLASS_PRESET = stringPreferencesKey("glassmorphism_preset")
        val MATH_BACKDROP_STYLE = stringPreferencesKey("math_backdrop_style")
        val SCIENCE_BACKDROP_STYLE = stringPreferencesKey("science_backdrop_style")
        val LANGUAGE_BACKDROP_STYLE = stringPreferencesKey("language_backdrop_style")
        val CUSTOM_BACKGROUND_PATH = stringPreferencesKey("custom_background_path")
        val CUSTOM_IMAGE_GLASS_ENABLED = booleanPreferencesKey("custom_image_glass_enabled")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val LIQUID_GLASS_BLUR = floatPreferencesKey("liquid_glass_blur")
        val ANIMATED_TEXT_ENABLED = booleanPreferencesKey("animated_text_enabled")
        val MOTION_LEVEL = stringPreferencesKey("motion_level")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val ASSISTANT_ENGINE_MODE = stringPreferencesKey("assistant_engine_mode")
        val STUDY_LANGUAGE = stringPreferencesKey("study_language")
        val SHOW_SOURCES_AND_LINKS = booleanPreferencesKey("show_sources_and_links")
        val AUTO_SVG_ENABLED = booleanPreferencesKey("auto_svg_enabled")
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
        val STUDENT_GRADE = stringPreferencesKey("student_grade")
        val STUDENT_SECTION = stringPreferencesKey("student_section")
        val WELCOME_SETUP_COMPLETED = booleanPreferencesKey("welcome_setup_completed")
        val PIZARRA_SUBJECTS = stringPreferencesKey("pizarra_subjects")
        val PIZARRA_MASTERY_MATH = stringPreferencesKey("pizarra_mastery_math")
        val PIZARRA_MASTERY_BIOLOGY = stringPreferencesKey("pizarra_mastery_biology")
        val PIZARRA_MASTERY_PHYSICS = stringPreferencesKey("pizarra_mastery_physics")
        val PIZARRA_MASTERY_CHEMISTRY = stringPreferencesKey("pizarra_mastery_chemistry")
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
            glassmorphismPreset = GlassmorphismPreset.fromRaw(prefs[Keys.GLASS_PRESET]),
            mathBackdropStyle = MathBackdropStyle.fromRaw(prefs[Keys.MATH_BACKDROP_STYLE]),
            scienceBackdropStyle = ScienceBackdropStyle.fromRaw(prefs[Keys.SCIENCE_BACKDROP_STYLE]),
            languageBackdropStyle = LanguageBackdropStyle.fromRaw(prefs[Keys.LANGUAGE_BACKDROP_STYLE]),
            customBackgroundPath = validBgPath,
            customImageGlassEnabled = prefs[Keys.CUSTOM_IMAGE_GLASS_ENABLED] ?: true,
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: false,
            liquidGlassBlur = (prefs[Keys.LIQUID_GLASS_BLUR] ?: 0.65f).coerceIn(0.15f, 1f),
            animatedTextEnabled = prefs[Keys.ANIMATED_TEXT_ENABLED] ?: true,
            motionLevel = motionLevel,
            animationSpeed = AnimationSpeed.fromRaw(prefs[Keys.ANIMATION_SPEED]),
            assistantEngineMode = AssistantEngineMode.fromRaw(prefs[Keys.ASSISTANT_ENGINE_MODE]),
            studyLanguage = StudyLanguage.fromRaw(prefs[Keys.STUDY_LANGUAGE]),
            showSourcesAndLinks = prefs[Keys.SHOW_SOURCES_AND_LINKS] ?: true,
            autoSvgEnabled = prefs[Keys.AUTO_SVG_ENABLED] ?: true,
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
            highContrastEnabled = prefs[Keys.HIGH_CONTRAST_ENABLED] ?: false,
            studentGrade = prefs[Keys.STUDENT_GRADE]?.takeIf { it.isNotBlank() } ?: "3° Secundaria",
            studentSection = prefs[Keys.STUDENT_SECTION]?.takeIf { it.isNotBlank() } ?: "A",
            welcomeSetupCompleted = prefs[Keys.WELCOME_SETUP_COMPLETED] ?: false,
            pizarraSelectedSubjects = parseSelectedPizarraSubjects(prefs[Keys.PIZARRA_SUBJECTS]),
            pizarraMasteryMap = mapOf(
                PizarraSubject.MATEMATICA to SubjectMasteryLevel.fromRaw(prefs[Keys.PIZARRA_MASTERY_MATH]),
                PizarraSubject.BIOLOGIA to SubjectMasteryLevel.fromRaw(prefs[Keys.PIZARRA_MASTERY_BIOLOGY]),
                PizarraSubject.QUIMICA to SubjectMasteryLevel.fromRaw(prefs[Keys.PIZARRA_MASTERY_CHEMISTRY]),
                PizarraSubject.FISICA to SubjectMasteryLevel.fromRaw(prefs[Keys.PIZARRA_MASTERY_PHYSICS])
            )
        )
    }

    private fun parseSelectedPizarraSubjects(raw: String?): Set<PizarraSubject> {
        if (raw.isNullOrBlank()) return PizarraSubject.entries.toSet()
        val parsed = raw.split(",")
            .mapNotNull { token -> PizarraSubject.entries.firstOrNull { it.name == token.trim() } }
            .toSet()
        return parsed.ifEmpty { PizarraSubject.entries.toSet() }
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

    suspend fun setGlassmorphismPreset(preset: GlassmorphismPreset) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.GLASS_PRESET] = preset.name
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.GLASS_NOCHE.name
        }
    }

    suspend fun setMathBackdropStyle(style: MathBackdropStyle) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.MATH_BACKDROP_STYLE] = style.name
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.MATHEMATICS.name
        }
    }

    suspend fun setScienceBackdropStyle(style: ScienceBackdropStyle) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.SCIENCE_BACKDROP_STYLE] = style.name
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.SCIENCE.name
        }
    }

    suspend fun setLanguageBackdropStyle(style: LanguageBackdropStyle) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LANGUAGE_BACKDROP_STYLE] = style.name
            it[Keys.BACKGROUND_STYLE] = BackgroundStyle.LANGUAGE.name
        }
    }

    suspend fun setCustomImageGlassEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.CUSTOM_IMAGE_GLASS_ENABLED] = enabled }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
    }

    suspend fun setLiquidGlassBlur(intensity: Float) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.LIQUID_GLASS_BLUR] = intensity.coerceIn(0.15f, 1f)
        }
    }

    suspend fun setAnimatedTextEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.ANIMATED_TEXT_ENABLED] = enabled }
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

    suspend fun setAutoSvgEnabled(enabled: Boolean) {
        context.noviqPreferencesDataStore.edit { it[Keys.AUTO_SVG_ENABLED] = enabled }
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

    suspend fun setStudentGradeAndSection(grade: String, section: String) {
        val safeGrade = grade.trim().ifBlank { "3° Secundaria" }
        val safeSection = section.trim().take(12).ifBlank { "A" }
        context.noviqPreferencesDataStore.edit {
            it[Keys.STUDENT_GRADE] = safeGrade
            it[Keys.STUDENT_SECTION] = safeSection
        }
    }

    suspend fun setWelcomeSetupCompleted(completed: Boolean) {
        context.noviqPreferencesDataStore.edit {
            it[Keys.WELCOME_SETUP_COMPLETED] = completed
        }
    }

    suspend fun setPizarraSelectedSubjects(subjects: Set<PizarraSubject>) {
        val valid = subjects.ifEmpty { setOf(PizarraSubject.MATEMATICA) }
        context.noviqPreferencesDataStore.edit {
            it[Keys.PIZARRA_SUBJECTS] = valid.joinToString(",") { s -> s.name }
        }
    }

    suspend fun setSubjectMastery(subject: PizarraSubject, level: SubjectMasteryLevel) {
        val key = when (subject) {
            PizarraSubject.MATEMATICA -> Keys.PIZARRA_MASTERY_MATH
            PizarraSubject.BIOLOGIA -> Keys.PIZARRA_MASTERY_BIOLOGY
            PizarraSubject.QUIMICA -> Keys.PIZARRA_MASTERY_CHEMISTRY
            PizarraSubject.FISICA -> Keys.PIZARRA_MASTERY_PHYSICS
        }
        context.noviqPreferencesDataStore.edit {
            it[key] = level.name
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
            put("glassmorphismPreset", p.glassmorphismPreset.name)
            put("mathBackdropStyle", p.mathBackdropStyle.name)
            put("scienceBackdropStyle", p.scienceBackdropStyle.name)
            put("languageBackdropStyle", p.languageBackdropStyle.name)
            put("customImageGlassEnabled", p.customImageGlassEnabled)
            put("liquidGlassEnabled", p.liquidGlassEnabled)
            put("liquidGlassBlur", p.liquidGlassBlur.toDouble())
            put("animatedTextEnabled", p.animatedTextEnabled)
            put("motionLevel", p.motionLevel.name)
            put("animationSpeed", p.animationSpeed.name)
            put("assistantEngineMode", p.assistantEngineMode.name)
            put("studyLanguage", p.studyLanguage.name)
            put("showSourcesAndLinks", p.showSourcesAndLinks)
            put("autoSvgEnabled", p.autoSvgEnabled)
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
            put("studentGrade", p.studentGrade)
            put("studentSection", p.studentSection)
            put("pizarraSubjects", p.pizarraSelectedSubjects.joinToString(",") { it.name })
            put("pizarraMasteryMath", p.masteryFor(PizarraSubject.MATEMATICA).name)
            put("pizarraMasteryBiology", p.masteryFor(PizarraSubject.BIOLOGIA).name)
            put("pizarraMasteryPhysics", p.masteryFor(PizarraSubject.FISICA).name)
            put("pizarraMasteryChemistry", p.masteryFor(PizarraSubject.QUIMICA).name)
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
            obj.optString("glassmorphismPreset").takeIf { it.isNotBlank() }?.let { prefs[Keys.GLASS_PRESET] = GlassmorphismPreset.fromRaw(it).name }
            obj.optString("mathBackdropStyle").takeIf { it.isNotBlank() }?.let { prefs[Keys.MATH_BACKDROP_STYLE] = MathBackdropStyle.fromRaw(it).name }
            obj.optString("scienceBackdropStyle").takeIf { it.isNotBlank() }?.let { prefs[Keys.SCIENCE_BACKDROP_STYLE] = ScienceBackdropStyle.fromRaw(it).name }
            obj.optString("languageBackdropStyle").takeIf { it.isNotBlank() }?.let { prefs[Keys.LANGUAGE_BACKDROP_STYLE] = LanguageBackdropStyle.fromRaw(it).name }
            if (obj.has("customImageGlassEnabled")) prefs[Keys.CUSTOM_IMAGE_GLASS_ENABLED] = obj.optBoolean("customImageGlassEnabled", true)
            if (obj.has("liquidGlassEnabled")) prefs[Keys.LIQUID_GLASS_ENABLED] = obj.optBoolean("liquidGlassEnabled", false)
            if (obj.has("liquidGlassBlur")) prefs[Keys.LIQUID_GLASS_BLUR] = obj.optDouble("liquidGlassBlur", 0.65).toFloat().coerceIn(0.15f, 1f)
            if (obj.has("animatedTextEnabled")) prefs[Keys.ANIMATED_TEXT_ENABLED] = obj.optBoolean("animatedTextEnabled", true)
            obj.optString("motionLevel").takeIf { it.isNotBlank() }?.let {
                val lvl = MotionLevel.fromRaw(it)
                prefs[Keys.MOTION_LEVEL] = lvl.name
                prefs[Keys.REDUCE_MOTION] = (lvl == MotionLevel.REDUCED)
            }
            obj.optString("animationSpeed").takeIf { it.isNotBlank() }?.let { prefs[Keys.ANIMATION_SPEED] = AnimationSpeed.fromRaw(it).name }
            obj.optString("assistantEngineMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.ASSISTANT_ENGINE_MODE] = AssistantEngineMode.fromRaw(it).name }
            obj.optString("studyLanguage").takeIf { it.isNotBlank() }?.let { prefs[Keys.STUDY_LANGUAGE] = StudyLanguage.fromRaw(it).name }
            if (obj.has("showSourcesAndLinks")) prefs[Keys.SHOW_SOURCES_AND_LINKS] = obj.optBoolean("showSourcesAndLinks", true)
            if (obj.has("autoSvgEnabled")) prefs[Keys.AUTO_SVG_ENABLED] = obj.optBoolean("autoSvgEnabled", true)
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
            obj.optString("studentGrade").takeIf { it.isNotBlank() }?.let { prefs[Keys.STUDENT_GRADE] = it }
            obj.optString("studentSection").takeIf { it.isNotBlank() }?.let { prefs[Keys.STUDENT_SECTION] = it }
            obj.optString("pizarraSubjects").takeIf { it.isNotBlank() }?.let { prefs[Keys.PIZARRA_SUBJECTS] = it }
            obj.optString("pizarraMasteryMath").takeIf { it.isNotBlank() }?.let { prefs[Keys.PIZARRA_MASTERY_MATH] = SubjectMasteryLevel.fromRaw(it).name }
            obj.optString("pizarraMasteryPhysics").takeIf { it.isNotBlank() }?.let { prefs[Keys.PIZARRA_MASTERY_PHYSICS] = SubjectMasteryLevel.fromRaw(it).name }
            obj.optString("pizarraMasteryChemistry").takeIf { it.isNotBlank() }?.let { prefs[Keys.PIZARRA_MASTERY_CHEMISTRY] = SubjectMasteryLevel.fromRaw(it).name }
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
