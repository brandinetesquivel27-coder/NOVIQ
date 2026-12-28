package com.example.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.core.calendar.SpecialCalendarEvent
import com.example.core.calendar.SpecialCalendarEventManager
import com.example.data.repository.IconMonochromeStyle

/**
 * Switches the actual Android launcher icon by enabling the matching <activity-alias>
 * declared in AndroidManifest.xml and disabling the remaining aliases.
 * Automatically activates and reverts seasonal calendar event icons on exact matching dates.
 */
object LauncherIconManager {

    private const val SEASONAL_EVENT_ALIAS = "com.example.LauncherEventoFestivo"

    private val aliasSuffixByStyle: Map<IconMonochromeStyle, String> = mapOf(
        IconMonochromeStyle.AUTOMATICO to "com.example.LauncherAutomatico",
        IconMonochromeStyle.ICON_3D to "com.example.Launcher3D",
        IconMonochromeStyle.CRISTAL to "com.example.LauncherCristal",
        IconMonochromeStyle.LIQUID_GLASS to "com.example.LauncherLiquidGlass",
        IconMonochromeStyle.NEON to "com.example.LauncherNeon",
        IconMonochromeStyle.GRADIENTE_NEGRO to "com.example.LauncherGradienteNegro",
        IconMonochromeStyle.GRADIENTE_LUZ to "com.example.LauncherGradienteLuz",
        IconMonochromeStyle.TREN_NEGRO to "com.example.LauncherTrenNegro",
        IconMonochromeStyle.TREN_BLANCO to "com.example.LauncherTrenBlanco",
        IconMonochromeStyle.CENIT_BLANCO to "com.example.LauncherCenitBlanco",
        IconMonochromeStyle.PERLA_AURORA to "com.example.LauncherPerlaAurora",
        IconMonochromeStyle.ESTATICO to "com.example.LauncherEstatico",
        IconMonochromeStyle.CENIT_DARK to "com.example.LauncherCenitDark",
        IconMonochromeStyle.SIMPLE to "com.example.LauncherSimple",
        IconMonochromeStyle.NEGRO_PURO to "com.example.LauncherNegroPuro",
        IconMonochromeStyle.BLANCO_PURO to "com.example.LauncherBlancoPuro"
    )

    private val allManagedAliases: List<String> =
        aliasSuffixByStyle.values.toList() + SEASONAL_EVENT_ALIAS

    fun componentNameFor(context: Context, style: IconMonochromeStyle): ComponentName {
        val cls = aliasSuffixByStyle[style] ?: "com.example.LauncherAutomatico"
        return ComponentName(context.packageName, cls)
    }

    fun applyIconStyle(
        context: Context,
        style: IconMonochromeStyle,
        activeEvent: SpecialCalendarEvent? = SpecialCalendarEventManager.activeEventToday()
    ): Boolean {
        if (activeEvent != null) {
            return applyAlias(context, activeEvent.launcherAliasClass)
        }
        val targetClass = aliasSuffixByStyle[style] ?: "com.example.LauncherAutomatico"
        return applyAlias(context, targetClass)
    }

    fun syncForCalendarState(
        context: Context,
        userSavedStyle: IconMonochromeStyle,
        activeEvent: SpecialCalendarEvent? = SpecialCalendarEventManager.activeEventToday()
    ): Boolean {
        val targetClass = activeEvent?.launcherAliasClass
            ?: aliasSuffixByStyle[userSavedStyle]
            ?: "com.example.LauncherAutomatico"
        return applyAlias(context, targetClass)
    }

    private fun applyAlias(context: Context, targetClass: String): Boolean {
        return runCatching {
            val pm = context.packageManager
            val targetComponent = ComponentName(context.packageName, targetClass)

            val currentState = pm.getComponentEnabledSetting(targetComponent)
            if (currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            allManagedAliases
                .filter { it != targetClass }
                .forEach { otherClass ->
                    val otherComp = ComponentName(context.packageName, otherClass)
                    if (pm.getComponentEnabledSetting(otherComp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            otherComp,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            true
        }.getOrDefault(false)
    }
}
