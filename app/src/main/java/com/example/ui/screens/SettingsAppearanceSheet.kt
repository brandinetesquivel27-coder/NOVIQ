package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.remote.LiveDayWeatherRepository
import com.example.data.remote.LiveDayWeatherState
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.DownloadableFontPack
import com.example.data.repository.GlassmorphismPreset
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.LanguageBackdropStyle
import com.example.data.repository.MathBackdropStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.ScienceBackdropStyle
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.GlassNocheBackdropCanvas
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.LanguageGlassBackdropCanvas
import com.example.ui.components.LiveDayBackdropCanvas
import com.example.ui.components.MathGlassBackdropCanvas
import com.example.ui.components.NoviqWallpapersSection
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.PreloadedWallpaperCanvas
import com.example.ui.components.ScienceGlassBackdropCanvas
import com.example.ui.components.SystemAndroidInteractiveBackdrop
import com.example.ui.components.UniverseInteractiveBackdrop
import com.example.ui.components.currentLiveNightSkySummary
import com.example.ui.theme.LocalActiveSpecialEvent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.swatchColorsForVariant
import com.example.ui.viewmodel.SettingsViewModel
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceSheetContent(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val haptics = LocalNoviqHaptics.current
    val downloadedFontPacks by viewModel.downloadedFontPacks.collectAsStateWithLifecycle()
    val downloadingFontPackId by viewModel.downloadingFontPackId.collectAsStateWithLifecycle()

    val fontFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
            viewModel.importCustomFont(uri, fileName)
        }
    }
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

    val activeSpecialEvent = LocalActiveSpecialEvent.current
    val isSpecialEventLocked = activeSpecialEvent != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Apariencia, fondos y fuentes",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (activeSpecialEvent != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("special_event_lock_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Tema de evento especial bloqueado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeSpecialEvent.title} · ${activeSpecialEvent.badge}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${activeSpecialEvent.subtitle}. Tema e ícono bloqueados automáticamente hoy; al terminar el día volverán a tu estilo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Interface Style: Material 3 Expressive (default) vs Liquid Glass (full glassmorphism)
        Text(
            text = "Estilo de interfaz",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isM3Selected = !prefs.liquidGlassEnabled
            val m3Bg by animateColorAsState(
                targetValue = if (isM3Selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                animationSpec = tween(260),
                label = "ui_style_m3_bg"
            )
            val m3Border by animateColorAsState(
                targetValue = if (isM3Selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                },
                animationSpec = tween(260),
                label = "ui_style_m3_border"
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = m3Bg,
                border = BorderStroke(if (isM3Selected) 2.dp else 1.dp, m3Border),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        haptics.tap()
                        viewModel.setLiquidGlassEnabled(false)
                    }
                    .testTag("ui_style_m3_expressive")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = if (isM3Selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        if (isM3Selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Estilo activo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "Material 3 Expressive",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isM3Selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Limpio y sólido · Predeterminado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isM3Selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isGlassSelected = prefs.liquidGlassEnabled
            val glassBg by animateColorAsState(
                targetValue = if (isGlassSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                animationSpec = tween(260),
                label = "ui_style_glass_bg"
            )
            val glassBorder by animateColorAsState(
                targetValue = if (isGlassSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                },
                animationSpec = tween(260),
                label = "ui_style_glass_border"
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glassBg,
                border = BorderStroke(if (isGlassSelected) 2.dp else 1.dp, glassBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        haptics.tap()
                        viewModel.setLiquidGlassEnabled(true)
                    }
                    .testTag("ui_style_liquid_glass")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isGlassSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        if (isGlassSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Estilo activo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "Liquid Glass",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isGlassSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Glassmorphism en toda la app y ajustes",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGlassSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = prefs.liquidGlassEnabled,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BlurOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Intensidad de desenfoque glass",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${(prefs.liquidGlassBlur * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = prefs.liquidGlassBlur.coerceIn(0.15f, 1f),
                        onValueChange = { viewModel.setLiquidGlassBlur(it) },
                        valueRange = 0.15f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("liquid_glass_blur_slider")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Theme Mode + Ultra Dark + Dynamic Color
        Text(
            text = "Esquema Material 3",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 2
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    enabled = !isSpecialEventLocked,
                    onClick = {
                        haptics.tap()
                        viewModel.setThemeMode(mode)
                    },
                    label = {
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .testTag("theme_mode_${mode.name.lowercase()}")
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (prefs.themeMode == ThemeMode.ULTRA_DARK) {
                Color.Black
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                1.dp,
                if (prefs.themeMode == ThemeMode.ULTRA_DARK) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ultra_dark_amoled_note")
        ) {
            Text(
                text = "Ultra Oscuro: Solo recomendado para pantallas AMOLED o OLED",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (prefs.themeMode == ThemeMode.ULTRA_DARK) FontWeight.SemiBold else FontWeight.Normal,
                color = if (prefs.themeMode == ThemeMode.ULTRA_DARK) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Colores dinámicos del sistema", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Adapta los tonos al fondo del dispositivo manteniendo contraste blanco/negro en texto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.useDynamicColor,
                enabled = !isSpecialEventLocked,
                onCheckedChange = {
                    haptics.tap()
                    viewModel.setUseDynamicColor(it)
                },
                modifier = Modifier.testTag("dynamic_color_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contrast,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text("Modo alto contraste", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Refuerza bordes, fondos puros y lectura nítida en toda la app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = prefs.highContrastEnabled,
                onCheckedChange = {
                    haptics.tap()
                    viewModel.setHighContrastEnabled(it)
                },
                modifier = Modifier.testTag("settings_high_contrast_switch")
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatSize,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Tamaño de texto global",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        val textScaleOptions = listOf(
            0.90f to "Compacto",
            1.00f to "Normal",
            1.15f to "Grande",
            1.30f to "Extra"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            textScaleOptions.forEach { (scaleValue, label) ->
                FilterChip(
                    selected = kotlin.math.abs(prefs.fontScale - scaleValue) < 0.04f,
                    onClick = {
                        haptics.tap()
                        viewModel.setFontScale(scaleValue)
                    },
                    label = { Text(label, maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_font_scale_${label.lowercase()}")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 13 Icon Styles (actual launcher icon + in-app badge)
        Text(
            text = "Estilo de ícono Noviq (${IconMonochromeStyle.entries.size} estilos + evento automático)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isSpecialEventLocked) 0.62f else 1f)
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
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .scale(cardScale)
                        .clickable(enabled = !isSpecialEventLocked) {
                            haptics.tap()
                            viewModel.setIconStyle(iconOption)
                        }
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
                            cornerRadius = 11.dp,
                            respectSpecialEvent = false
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
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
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

        // 8 Palettes with Real Multi-Color Swatches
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
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isSpecialEventLocked) 0.62f else 1f)
        ) {
            VisualVariant.entries.forEach { variant ->
                val selected = prefs.visualVariant == variant && !prefs.useDynamicColor
                val swatches = remember(variant) { swatchColorsForVariant(variant) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .clickable(enabled = !isSpecialEventLocked) {
                            haptics.tap()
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
                        PaletteColorSwatchBadge(
                            background = swatches.background,
                            primary = swatches.primary,
                            secondary = swatches.secondary,
                            tertiary = swatches.tertiary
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
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Backgrounds + 44 Preloaded Wallpapers across 6 Categories
        Text(
            text = "Fondos y galería preinstalada (${WallpaperPreset.entries.size} estilos)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        val bgStyleScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = bgStyleScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(bgStyleScroll),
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
                        label = { Text(style.label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("bg_style_${style.name.lowercase()}")
                    )
                }
            }
        }
        Text(
            text = prefs.backgroundStyle.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val isDarkForPresets = LocalIsDarkTheme.current
        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.GLASS_NOCHE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Estilos Glassmorphism (6 diseños)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassmorphismPreset.entries.forEach { preset ->
                        val isSelected = prefs.glassmorphismPreset == preset
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (isSelected) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            },
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .widthIn(min = 96.dp)
                                .clickable {
                                    haptics.tap()
                                    viewModel.setGlassmorphismPreset(preset)
                                }
                                .testTag("glass_preset_${preset.name.lowercase()}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    GlassNocheBackdropCanvas(
                                        phase = 0.7f,
                                        isDark = isDarkForPresets,
                                        primary = Color(preset.primarySphereHex),
                                        tertiary = Color(preset.secondarySphereHex),
                                        preset = preset,
                                        isModerate = true
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Diseño Glassmorphism activo",
                                            tint = MaterialTheme.colorScheme.primary,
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
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.LIVE_DAY) {
            val weatherRepo = remember(context) { LiveDayWeatherRepository(context.applicationContext) }
            val weatherState by produceState(
                initialValue = weatherRepo.loadCachedOrFallback(),
                key1 = prefs.backgroundStyle
            ) {
                value = weatherRepo.fetchCurrentWeatherIfStale()
            }
            val currentHour = remember(prefs.backgroundStyle) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            val timePhaseLabel = when {
                currentHour in 5..7 -> "Amanecer en vivo"
                currentHour in 8..16 -> "Día oceánico en vivo"
                currentHour in 17..18 -> "Atardecer dorado en vivo"
                else -> "Noche estrellada con luna"
            }
            val tempSuffix = weatherState.temperatureCelsius?.let { " · ${it.toInt()}°C" }.orEmpty()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_day_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        LiveDayBackdropCanvas(
                            phase = 0.65f,
                            weather = weatherState,
                            isThumbnail = true,
                            isModerate = true
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$timePhaseLabel · ${weatherState.condition.label}$tempSuffix",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sincronizado con tu reloj (${weatherState.timezoneId}) y estado del clima local",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.MATHEMATICS) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ramas de Matemáticas (Glassmorphism · ${MathBackdropStyle.entries.size} diseños)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MathBackdropStyle.entries.forEach { mathStyle ->
                        val isSelected = prefs.mathBackdropStyle == mathStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .widthIn(min = 96.dp)
                                .clickable {
                                    haptics.tap()
                                    viewModel.setMathBackdropStyle(mathStyle)
                                }
                                .testTag("math_backdrop_${mathStyle.name.lowercase()}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    MathGlassBackdropCanvas(
                                        style = mathStyle,
                                        phase = 0.8f,
                                        isDark = isDarkForPresets,
                                        primary = MaterialTheme.colorScheme.primary,
                                        tertiary = MaterialTheme.colorScheme.tertiary,
                                        baseBackground = MaterialTheme.colorScheme.surface,
                                        isModerate = true,
                                        isThumbnail = true
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Estilo de Matemáticas activo",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(6.dp).size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = mathStyle.label,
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
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.SCIENCE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Especialidades de Ciencias (Glassmorphism · ${ScienceBackdropStyle.entries.size} diseños)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScienceBackdropStyle.entries.forEach { sciStyle ->
                        val isSelected = prefs.scienceBackdropStyle == sciStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .widthIn(min = 120.dp)
                                .clickable {
                                    haptics.tap()
                                    viewModel.setScienceBackdropStyle(sciStyle)
                                }
                                .testTag("science_backdrop_${sciStyle.name.lowercase()}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    ScienceGlassBackdropCanvas(
                                        style = sciStyle,
                                        phase = 0.8f,
                                        isDark = isDarkForPresets,
                                        primary = MaterialTheme.colorScheme.primary,
                                        tertiary = MaterialTheme.colorScheme.tertiary,
                                        baseBackground = MaterialTheme.colorScheme.surface,
                                        isModerate = true,
                                        isThumbnail = true
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Estilo de Ciencias activo",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(6.dp).size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = sciStyle.label,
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
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.LANGUAGE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Estilos de Lenguaje y Voz (Glassmorphism · ${LanguageBackdropStyle.entries.size} diseños)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LanguageBackdropStyle.entries.forEach { langStyle ->
                        val isSelected = prefs.languageBackdropStyle == langStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .widthIn(min = 96.dp)
                                .clickable {
                                    haptics.tap()
                                    viewModel.setLanguageBackdropStyle(langStyle)
                                }
                                .testTag("language_backdrop_${langStyle.name.lowercase()}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    LanguageGlassBackdropCanvas(
                                        style = langStyle,
                                        phase = 0.8f,
                                        isDark = isDarkForPresets,
                                        primary = MaterialTheme.colorScheme.primary,
                                        tertiary = MaterialTheme.colorScheme.tertiary,
                                        baseBackground = MaterialTheme.colorScheme.surface,
                                        isModerate = true,
                                        isThumbnail = true
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Estilo de Lenguaje activo",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(6.dp).size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = langStyle.label,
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
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.UNIVERSE) {
            val skySummary = remember(prefs.backgroundStyle) { currentLiveNightSkySummary() }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("universe_live_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        UniverseInteractiveBackdrop(
                            phase = 0.7f,
                            isDark = isDarkForPresets,
                            primary = MaterialTheme.colorScheme.primary,
                            baseBackground = MaterialTheme.colorScheme.surface,
                            panOffset = Offset.Zero,
                            isModerate = true,
                            isThumbnail = true
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = skySummary,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Arrastra en la pantalla para explorar estrellas, planetas, lluvia de meteoritos y la Vía Láctea.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = prefs.backgroundStyle == BackgroundStyle.SYSTEM_ANDROID) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("android_pixel_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        SystemAndroidInteractiveBackdrop(
                            phase = 0.7f,
                            isDark = isDarkForPresets,
                            primary = MaterialTheme.colorScheme.primary,
                            secondary = MaterialTheme.colorScheme.secondary,
                            tertiary = MaterialTheme.colorScheme.tertiary,
                            baseBackground = MaterialTheme.colorScheme.surface,
                            touchPos = null,
                            touchPulse = 0f,
                            isThumbnail = true
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Pixel Material 3 Expressive interactivo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Toca la pantalla para activar ondas de cristal y reacciones en las formas geométricas.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Category selector for the 44 preloaded wallpapers
        val catScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = catScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(catScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperCategory.entries.forEach { category ->
                    val count = WallpaperPreset.byCategory(category).size
                    FilterChip(
                        selected = selectedWallpaperCategory == category,
                        onClick = { selectedWallpaperCategory = category },
                        label = { Text("${category.label} ($count)", maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("wallpaper_cat_${category.name.lowercase()}")
                    )
                }
            }
        }
        Text(
            text = selectedWallpaperCategory.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val isDark = LocalIsDarkTheme.current
        val wallpaperThumbPhase = if (prefs.reduceMotion) {
            0.65f
        } else {
            val thumbTransition = rememberInfiniteTransition(label = "wallpaper_thumb_motion")
            val thumbPhase by thumbTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 7600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "wallpaper_thumb_phase"
            )
            thumbPhase
        }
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
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = if (isSelected) 2.dp else 0.dp,
                    shadowElevation = 0.dp,
                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(
                        0.85.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 96.dp)
                        .clickable {
                            haptics.tap()
                            viewModel.setWallpaperPreset(preset)
                        }
                        .testTag("wallpaper_preset_${preset.name.lowercase()}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            PreloadedWallpaperCanvas(
                                preset = preset,
                                phase = wallpaperThumbPhase,
                                isDark = isDark,
                                baseBackground = MaterialTheme.colorScheme.surface,
                                isThumbnail = true
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Fondo activo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(6.dp).size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = if (preset == WallpaperPreset.UNIVERSE_LIVE_EARTH) "Tierra Live · Luz solar" else preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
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
            Column(modifier = Modifier.fillMaxWidth()) {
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
                AnimatedVisibility(
                    visible = customThumb != null || prefs.backgroundStyle == BackgroundStyle.CUSTOM_IMAGE,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(180))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Efecto glassmorphism en tu foto",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Aplica vidrio esmerilado y brillo sutil sobre la imagen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.customImageGlassEnabled,
                                onCheckedChange = {
                                    haptics.tap()
                                    viewModel.setCustomImageGlassEnabled(it)
                                },
                                modifier = Modifier.testTag("custom_bg_glass_switch")
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        NoviqWallpapersSection(
            onDownloadNotice = { viewModel.postNotice(it) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Motion, animated text & animation speed controls
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Texto animado",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Aparición suave línea por línea en saludos, títulos y respuestas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.animatedTextEnabled,
                    onCheckedChange = {
                        haptics.tap()
                        viewModel.setAnimatedTextEnabled(it)
                    },
                    modifier = Modifier.testTag("animated_text_switch")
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
                    onClick = {
                        haptics.tap()
                        viewModel.setMotionLevel(level)
                    },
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Hardware-aware Tactile Vibration Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Vibración táctil en botones",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = haptics.motorDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = prefs.hapticFeedbackEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setHapticFeedbackEnabled(enabled)
                    if (enabled) haptics.confirm()
                },
                enabled = haptics.hasVibrator,
                modifier = Modifier.testTag("haptic_feedback_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Font Styles + Downloadable Google Fonts + Custom .ttf/.otf Picker
        Text(
            text = "Estilos de fuente y descargas",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Vista previa activa",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Te damos la bienvenida a Noviq",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Fórmulas claras: E = m·c² · f(x) = ax² + bx + c",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Text(
            text = "Estilos incluidos (sin conexión)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            BundledFontStyle.entries.forEach { fontOption ->
                val selected = prefs.fontStyleId == fontOption.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .clickable {
                            haptics.tap()
                            viewModel.setFontStyleId(fontOption.id)
                        }
                        .testTag("font_style_${fontOption.id.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fontOption.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Fuente activa",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = fontOption.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Text(
            text = "Descargar más estilos de fuente",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DownloadableFontPack.entries.forEach { pack ->
                val isDownloaded = pack.id in downloadedFontPacks
                val isDownloading = downloadingFontPackId == pack.id
                val isSelected = prefs.fontStyleId == pack.styleId

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
                    },
                    border = if (isSelected) BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isDownloading) {
                            haptics.tap()
                            if (isDownloaded) {
                                viewModel.setFontStyleId(pack.styleId)
                            } else {
                                viewModel.downloadAndApplyFontPack(pack)
                            }
                        }
                        .testTag("download_font_${pack.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FontDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${pack.displayName} · ${pack.categoryLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = pack.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        when {
                            isDownloading -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            isSelected -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Aplicada",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            isDownloaded -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Aplicar",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            viewModel.deleteFontPack(pack)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar fuente",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            else -> Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Descargar fuente",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Custom .ttf / .otf file import
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (prefs.fontStyleId == "CUSTOM_FILE" && prefs.customFontName.isNotBlank()) {
                            "Fuente importada: ${prefs.customFontName}"
                        } else {
                            "Importar fuente (.ttf / .otf)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Usa cualquier archivo tipográfico de tu dispositivo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (prefs.fontStyleId == "CUSTOM_FILE" && prefs.customFontPath.isNotBlank()) {
                    TextButton(onClick = {
                        haptics.tap()
                        viewModel.clearCustomFont()
                    }) {
                        Text("Quitar")
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        fontFilePickerLauncher.launch(
                            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*")
                        )
                    },
                    modifier = Modifier.testTag("import_custom_font_button")
                ) {
                    Text("Elegir")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PaletteColorSwatchBadge(
    background: Color,
    primary: Color,
    secondary: Color,
    tertiary: Color
) {
    Canvas(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(background)
            .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
    ) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = primary,
            radius = w * 0.27f,
            center = Offset(w * 0.34f, h * 0.36f)
        )
        drawCircle(
            color = secondary,
            radius = w * 0.22f,
            center = Offset(w * 0.68f, h * 0.42f)
        )
        drawCircle(
            color = tertiary,
            radius = w * 0.21f,
            center = Offset(w * 0.50f, h * 0.70f)
        )
    }
}

