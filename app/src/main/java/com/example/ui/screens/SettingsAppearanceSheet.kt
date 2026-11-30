package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceSheetContent(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadCustomBackground(uri)
        }
    }

    var selectedWallpaperCategory by remember(prefs.wallpaperPreset) {
        mutableStateOf(prefs.wallpaperPreset.category)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Apariencia y Liquid Glass",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Theme Mode + Dynamic Color
        Text(
            text = "Esquema Material 3",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_${mode.name.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Colores dinámicos del sistema", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Adapta los tonos al fondo del dispositivo en Android 12+.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.useDynamicColor,
                onCheckedChange = { viewModel.setUseDynamicColor(it) },
                modifier = Modifier.testTag("dynamic_color_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 8 Icon Styles (including classic B/W options)
        Text(
            text = "Estilo de ícono Noviq (8 variantes)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconMonochromeStyle.entries.forEach { iconOption ->
                val selected = prefs.iconStyle == iconOption
                val cardScale by animateFloatAsState(
                    targetValue = if (selected && !prefs.reduceMotion) 1.03f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "icon_scale"
                )
                val cardBg by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    animationSpec = if (prefs.reduceMotion) tween(0) else tween(220),
                    label = "icon_bg"
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .scale(cardScale)
                        .clickable { viewModel.setIconStyle(iconOption) }
                        .testTag("icon_style_${iconOption.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoviqLogoBadge(
                            variant = prefs.visualVariant,
                            iconStyle = iconOption,
                            isSelected = selected,
                            reduceMotion = prefs.reduceMotion,
                            size = 40.dp,
                            cornerRadius = 11.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = iconOption.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = iconOption.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AnimatedVisibility(
                            visible = selected,
                            enter = scaleIn() + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 8 Palettes
        Text(
            text = "Paletas educativas (8 estilos)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            VisualVariant.entries.forEach { variant ->
                val selected = prefs.visualVariant == variant && !prefs.useDynamicColor
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .clickable {
                            viewModel.setVisualVariant(variant)
                            viewModel.setUseDynamicColor(false)
                        }
                        .testTag("variant_${variant.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoviqLogoBadge(
                            variant = variant,
                            iconStyle = prefs.iconStyle,
                            isSelected = selected,
                            reduceMotion = prefs.reduceMotion,
                            size = 36.dp,
                            cornerRadius = 10.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = variant.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = variant.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Backgrounds + 30 Preloaded Wallpapers across 5 Categories
        Text(
            text = "Fondos y galería preinstalada (30 estilos)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackgroundStyle.entries.forEach { style ->
                val isCustom = style == BackgroundStyle.CUSTOM_IMAGE
                FilterChip(
                    selected = prefs.backgroundStyle == style,
                    onClick = {
                        if (isCustom && prefs.customBackgroundPath.isBlank()) {
                            bgPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            viewModel.setBackgroundStyle(style)
                        }
                    },
                    label = { Text(style.label) },
                    modifier = Modifier.testTag("bg_style_${style.name.lowercase()}")
                )
            }
        }
        Text(
            text = prefs.backgroundStyle.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Category selector for the 30 preloaded wallpapers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WallpaperCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedWallpaperCategory == category,
                    onClick = { selectedWallpaperCategory = category },
                    label = { Text("${category.label} (6)") },
                    modifier = Modifier.testTag("wallpaper_cat_${category.name.lowercase()}")
                )
            }
        }
        Text(
            text = selectedWallpaperCategory.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 3,
            modifier = Modifier.fillMaxWidth()
        ) {
            WallpaperPreset.byCategory(selectedWallpaperCategory).forEach { preset ->
                val isSelected = prefs.backgroundStyle == BackgroundStyle.PRELOADED_GALLERY &&
                    prefs.wallpaperPreset == preset
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = if (isSelected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 96.dp)
                        .clickable { viewModel.setWallpaperPreset(preset) }
                        .testTag("wallpaper_preset_${preset.name.lowercase()}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(preset.primaryHex),
                                            Color(preset.secondaryHex),
                                            Color(preset.accentHex)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Fondo activo",
                                    tint = Color.White,
                                    modifier = Modifier.padding(6.dp).size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Custom wallpaper uploader
        val customThumb = remember(prefs.customBackgroundPath) {
            if (prefs.customBackgroundPath.isNotBlank()) {
                runCatching { BitmapFactory.decodeFile(prefs.customBackgroundPath) }.getOrNull()
            } else null
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (customThumb != null) {
                    Image(
                        bitmap = customThumb.asImageBitmap(),
                        contentDescription = "Fondo personalizado actual",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (customThumb != null) "Imagen propia activa" else "Foto propia desde galería",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Selector sin permisos amplios",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (customThumb != null) {
                    TextButton(onClick = { viewModel.clearCustomBackground() }) {
                        Text("Quitar")
                    }
                }
                OutlinedButton(
                    onClick = {
                        bgPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("pick_custom_background_button")
                ) {
                    Text(if (customThumb != null) "Cambiar" else "Elegir")
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Liquid Glass + Animation Speed + Battery Saver
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Efecto Liquid Glass", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Superficies translúcidas con brillo especular y desenfoque.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.liquidGlassEnabled,
                onCheckedChange = { viewModel.setLiquidGlassEnabled(it) },
                modifier = Modifier.testTag("liquid_glass_switch")
            )
        }

        AnimatedVisibility(visible = prefs.liquidGlassEnabled) {
            Column {
                Text(
                    text = "Intensidad de desenfoque: ${(prefs.liquidGlassBlur * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = prefs.liquidGlassBlur,
                    onValueChange = { viewModel.setLiquidGlassBlur(it) },
                    valueRange = 0.15f..1f
                )
            }
        }

        Text("Velocidad de animaciones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimationSpeed.entries.forEach { speed ->
                FilterChip(
                    selected = prefs.animationSpeed == speed,
                    onClick = { viewModel.setAnimationSpeed(speed) },
                    label = { Text(speed.label) },
                    modifier = Modifier.weight(1f).testTag("anim_speed_${speed.name.lowercase()}")
                )
            }
        }

        Text("Nivel de animación y batería", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotionLevel.entries.forEach { level ->
                FilterChip(
                    selected = prefs.motionLevel == level,
                    onClick = { viewModel.setMotionLevel(level) },
                    label = {
                        Text(level.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    modifier = Modifier.weight(1f).testTag("motion_level_${level.name.lowercase()}")
                )
            }
        }
        Text(
            text = prefs.motionLevel.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
    }
}
