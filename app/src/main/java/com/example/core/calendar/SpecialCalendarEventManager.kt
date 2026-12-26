package com.example.core.calendar

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import java.util.Calendar

data class SpecialCalendarEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val darkBackgroundHex: Long,
    val lightBackgroundHex: Long,
    val iconLabel: String,
    val launcherAliasClass: String = "com.example.LauncherEventoFestivo"
) {
    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val tertiaryColor: Color get() = Color(tertiaryHex)
    val darkBackgroundColor: Color get() = Color(darkBackgroundHex)
    val lightBackgroundColor: Color get() = Color(lightBackgroundHex)
}

/**
 * Automatic calendar-aware theme & launcher icon lock for major holidays and educational dates.
 * Only activates on exact matching calendar dates and restores user preferences automatically
 * as soon as the special date ends.
 */
object SpecialCalendarEventManager {

    private val eventsByMonthDay: Map<Pair<Int, Int>, SpecialCalendarEvent> = mapOf(
        (1 to 1) to SpecialCalendarEvent(
            id = "new_year",
            title = "Año Nuevo",
            subtitle = "Tema e ícono festivo dorado activos automáticamente por hoy",
            badge = "1 de enero · Edición Año Nuevo",
            primaryHex = 0xFFF59E0B,
            secondaryHex = 0xFF38BDF8,
            tertiaryHex = 0xFFFDE68A,
            darkBackgroundHex = 0xFF0A0D16,
            lightBackgroundHex = 0xFFFFFBEB,
            iconLabel = "Año Nuevo"
        ),
        (2 to 14) to SpecialCalendarEvent(
            id = "friendship_day",
            title = "Día de la Amistad",
            subtitle = "Paleta e ícono conmemorativo activos automáticamente por hoy",
            badge = "14 de febrero · Edición Amistad",
            primaryHex = 0xFFE11D48,
            secondaryHex = 0xFFF472B6,
            tertiaryHex = 0xFFFB7185,
            darkBackgroundHex = 0xFF170B12,
            lightBackgroundHex = 0xFFFFF1F5,
            iconLabel = "Amistad"
        ),
        (3 to 14) to SpecialCalendarEvent(
            id = "pi_day",
            title = "Día de Pi (π)",
            subtitle = "Edición matemática especial activa automáticamente por hoy",
            badge = "14 de marzo · Día de π",
            primaryHex = 0xFF06B6D4,
            secondaryHex = 0xFF6366F1,
            tertiaryHex = 0xFF38BDF8,
            darkBackgroundHex = 0xFF07131D,
            lightBackgroundHex = 0xFFF0FDFF,
            iconLabel = "Día de π"
        ),
        (4 to 22) to SpecialCalendarEvent(
            id = "earth_day",
            title = "Día de la Tierra",
            subtitle = "Paleta ecológica e ícono especial activos por hoy",
            badge = "22 de abril · Día de la Tierra",
            primaryHex = 0xFF10B981,
            secondaryHex = 0xFF0284C7,
            tertiaryHex = 0xFF34D399,
            darkBackgroundHex = 0xFF071612,
            lightBackgroundHex = 0xFFECFDF5,
            iconLabel = "Tierra"
        ),
        (4 to 23) to SpecialCalendarEvent(
            id = "book_day",
            title = "Día del Libro",
            subtitle = "Edición literaria especial activa automáticamente por hoy",
            badge = "23 de abril · Día del Libro",
            primaryHex = 0xFFD97706,
            secondaryHex = 0xFF7C3AED,
            tertiaryHex = 0xFFFBBF24,
            darkBackgroundHex = 0xFF14100B,
            lightBackgroundHex = 0xFFFFF8EB,
            iconLabel = "Libro"
        ),
        (7 to 28) to fiestasPatriasEvent("28 de julio · Fiestas Patrias"),
        (7 to 29) to fiestasPatriasEvent("29 de julio · Fiestas Patrias"),
        (9 to 23) to SpecialCalendarEvent(
            id = "spring_student_day",
            title = "Día del Estudiante y la Primavera",
            subtitle = "Colores e ícono especial estudiantil activos por hoy",
            badge = "23 de septiembre · Día del Estudiante",
            primaryHex = 0xFF0D9488,
            secondaryHex = 0xFFF59E0B,
            tertiaryHex = 0xFF34D399,
            darkBackgroundHex = 0xFF081715,
            lightBackgroundHex = 0xFFF0FDFA,
            iconLabel = "Estudiante"
        ),
        (10 to 8) to SpecialCalendarEvent(
            id = "angamos_day",
            title = "Combate de Angamos",
            subtitle = "Paleta naval conmemorativa e ícono especial activos por hoy",
            badge = "8 de octubre · Combate de Angamos",
            primaryHex = 0xFF1D4ED8,
            secondaryHex = 0xFFF59E0B,
            tertiaryHex = 0xFF60A5FA,
            darkBackgroundHex = 0xFF081020,
            lightBackgroundHex = 0xFFEFF6FF,
            iconLabel = "Angamos"
        ),
        (10 to 31) to SpecialCalendarEvent(
            id = "criolla_halloween",
            title = "Canción Criolla y Halloween",
            subtitle = "Paleta e ícono nocturno festivo activos automáticamente por hoy",
            badge = "31 de octubre · Edición Especial",
            primaryHex = 0xFFF97316,
            secondaryHex = 0xFF9333EA,
            tertiaryHex = 0xFFFBBF24,
            darkBackgroundHex = 0xFF140B1A,
            lightBackgroundHex = 0xFFFFF7ED,
            iconLabel = "31 Oct"
        ),
        (12 to 24) to christmasEvent("24 de diciembre · Nochebuena"),
        (12 to 25) to christmasEvent("25 de diciembre · Navidad")
    )

    private fun fiestasPatriasEvent(badge: String) = SpecialCalendarEvent(
        id = "fiestas_patrias",
        title = "Fiestas Patrias del Perú",
        subtitle = "Tema bicolor rojo y blanco e ícono patrio bloqueados automáticamente por hoy",
        badge = badge,
        primaryHex = 0xFFDC2626,
        secondaryHex = 0xFFE11D48,
        tertiaryHex = 0xFFF8FAFC,
        darkBackgroundHex = 0xFF18090B,
        lightBackgroundHex = 0xFFFFF5F5,
        iconLabel = "Perú"
    )

    private fun christmasEvent(badge: String) = SpecialCalendarEvent(
        id = "christmas",
        title = "Navidad en Noviq",
        subtitle = "Paleta navideña e ícono festivo activos automáticamente por hoy",
        badge = badge,
        primaryHex = 0xFFDC2626,
        secondaryHex = 0xFF15803D,
        tertiaryHex = 0xFFFBBF24,
        darkBackgroundHex = 0xFF0A1410,
        lightBackgroundHex = 0xFFFEF7F7,
        iconLabel = "Navidad"
    )

    fun activeEventForDate(monthOneBased: Int, dayOfMonth: Int): SpecialCalendarEvent? {
        return eventsByMonthDay[monthOneBased to dayOfMonth]
    }

    fun activeEventToday(calendar: Calendar = Calendar.getInstance()): SpecialCalendarEvent? {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return activeEventForDate(month, day)
    }

    fun applySpecialEventOverrides(
        baseScheme: ColorScheme,
        useDark: Boolean,
        isUltraDark: Boolean,
        event: SpecialCalendarEvent
    ): ColorScheme {
        val primary = if (useDark) {
            event.primaryColor.copy(alpha = 0.96f)
        } else {
            event.primaryColor
        }
        val bg = when {
            isUltraDark -> Color.Black
            useDark -> event.darkBackgroundColor
            else -> event.lightBackgroundColor
        }
        val surface = when {
            isUltraDark -> Color(0xFF06080B)
            useDark -> event.darkBackgroundColor.copy(
                red = (event.darkBackgroundColor.red + 0.04f).coerceAtMost(1f),
                green = (event.darkBackgroundColor.green + 0.04f).coerceAtMost(1f),
                blue = (event.darkBackgroundColor.blue + 0.05f).coerceAtMost(1f)
            )
            else -> Color.White
        }
        val surfaceVar = when {
            isUltraDark -> Color(0xFF0D1117)
            useDark -> event.darkBackgroundColor.copy(
                red = (event.darkBackgroundColor.red + 0.08f).coerceAtMost(1f),
                green = (event.darkBackgroundColor.green + 0.08f).coerceAtMost(1f),
                blue = (event.darkBackgroundColor.blue + 0.10f).coerceAtMost(1f)
            )
            else -> event.primaryColor.copy(alpha = 0.10f)
        }
        val primaryContainer = if (useDark) {
            event.primaryColor.copy(alpha = 0.24f)
        } else {
            event.primaryColor.copy(alpha = 0.16f)
        }
        return baseScheme.copy(
            primary = primary,
            onPrimary = if (useDark) Color.White else Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = if (useDark) Color.White else Color(0xFF111827),
            secondary = event.secondaryColor,
            tertiary = event.tertiaryColor,
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVar,
            onBackground = if (useDark) Color.White else Color(0xFF111827),
            onSurface = if (useDark) Color.White else Color(0xFF111827),
            onSurfaceVariant = if (useDark) Color(0xFFE5E7EB) else Color(0xFF374151)
        )
    }
}
