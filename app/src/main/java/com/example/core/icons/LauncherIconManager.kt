package com.example.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.repository.IconMonochromeStyle

/**
 * Switches the actual Android launcher icon by enabling the matching <activity-alias>
 * declared in AndroidManifest.xml and disabling the remaining aliases.
 */
object LauncherIconManager {

    private val aliasSuffixByStyle: Map<IconMonochromeStyle, String> = mapOf(
        IconMonochromeStyle.CLARO to "com.example.LauncherClaro",
        IconMonochromeStyle.OSCURO to "com.example.LauncherOscuro",
        IconMonochromeStyle.AZUL_NOCHE to "com.example.LauncherAzulNoche",
        IconMonochromeStyle.DEGRADADO to "com.example.LauncherDegradado",
        IconMonochromeStyle.GRADIENTE to "com.example.LauncherGradiente",
        IconMonochromeStyle.CRISTAL to "com.example.LauncherCristal",
        IconMonochromeStyle.ELEGANTE to "com.example.LauncherElegante",
        IconMonochromeStyle.SIMPLE to "com.example.LauncherSimple"
    )

    fun componentNameFor(context: Context, style: IconMonochromeStyle): ComponentName {
        val cls = aliasSuffixByStyle[style] ?: "com.example.LauncherCristal"
        return ComponentName(context.packageName, cls)
    }

    fun applyIconStyle(context: Context, style: IconMonochromeStyle): Boolean {
        return runCatching {
            val pm = context.packageManager
            val targetClass = aliasSuffixByStyle[style] ?: "com.example.LauncherCristal"
            val targetComponent = ComponentName(context.packageName, targetClass)

            // Enable target alias first so there is always an active launcher icon
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            aliasSuffixByStyle.values
                .filter { it != targetClass }
                .forEach { otherClass ->
                    pm.setComponentEnabledSetting(
                        ComponentName(context.packageName, otherClass),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            true
        }.getOrDefault(false)
    }
}
