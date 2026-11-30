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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.auth.signOutUser
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
import com.example.ui.components.GeminiAttributionPill
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.QrCodeCard
import com.example.ui.components.SoftReliefSurface
import com.example.ui.viewmodel.SettingsViewModel
import com.example.voice.VoiceTutorController

private enum class SettingsSheetType {
    VOICES,
    LIMITS,
    ACTIVITY
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    viewModel: SettingsViewModel,
    userEmail: String?,
    todayUsage: DailyUsage,
    sessionsState: UiState<List<StudySession>>,
    libraryCount: Int,
    savedImagesCount: Int,
    onOpenDrawer: () -> Unit = {},
    onAskNoviq: () -> Unit,
    onNewChat: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenImages: () -> Unit,
    onOpenProgress: () -> Unit = {},
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadCustomBackground(uri)
        }
    }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val saveMessage by viewModel.saveMessage.collectAsStateWithLifecycle()

    var displayNameInput by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Estudiante")
    }
    var gradeInput by remember(profile?.gradeLevel) {
        mutableStateOf(profile?.gradeLevel ?: "3° Secundaria")
    }
    var preferredSubject by remember(profile?.preferredSubject) {
        mutableStateOf(SubjectArea.fromRaw(profile?.preferredSubject))
    }
    var webUrlInput by remember(prefs.externalWebUrl) {
        mutableStateOf(prefs.externalWebUrl)
    }
    var qrCopiedNotice by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<SettingsSheetType?>(null) }

    // Voice preview controller for testing voices directly in Configuración -> Voces
    val previewVoiceController = remember(context) {
        VoiceTutorController(
            context = context,
            onPartialTranscript = {},
            onFinalTranscript = {},
            onListeningStateChanged = {},
            onAmplitudeChanged = {},
            onSpeakingStarted = {},
            onSpeakingFinished = {},
            onSpeechError = {}
        )
    }

    LaunchedEffect(prefs.voiceSpeechRate, prefs.voiceProfile, prefs.voiceName) {
        previewVoiceController.setVoiceConfig(
            rate = prefs.voiceSpeechRate,
            pitch = prefs.voiceProfile.pitch,
            voiceName = prefs.voiceName
        )
    }

    DisposableEffect(previewVoiceController) {
        onDispose {
            previewVoiceController.release()
        }
    }

    LaunchedEffect(saveMessage) {
        if (saveMessage != null) {
            kotlinx.coroutines.delay(2500)
            viewModel.clearSaveMessage()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Abrir menú lateral"
                            )
                        }
                        Column {
                            Text(
                                text = "Configuración",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cuenta, voces en español, fondos y Liquid Glass.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    GeminiAttributionPill()
                }
            }

            item {
                AnimatedVisibility(
                    visible = saveMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = saveMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 1. Active Student Account Card
            item {
                SoftReliefSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayNameInput.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayNameInput,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userEmail ?: "Sesión activa con Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$gradeInput · ${preferredSubject.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2. Modern Assistant Menu Group: Preguntar a Noviq, Voces, Límites de uso, Actividad
            item {
                SectionCard(
                    title = "Asistente Noviq",
                    subtitle = "Accesos rápidos, configuración de voz y control de actividad."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AssistantMenuRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Preguntar a Noviq",
                            subtitle = "Inicia una consulta rápida sobre cómo estudiar o usar la app",
                            onClick = onAskNoviq,
                            testTag = "settings_ask_noviq"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        AssistantMenuRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Voces",
                            subtitle = "Voz actual: ${prefs.voiceProfile.label} (${"%.2f".format(prefs.voiceSpeechRate)}x)",
                            onClick = { activeSheet = SettingsSheetType.VOICES },
                            testTag = "settings_voices"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        AssistantMenuRow(
                            icon = Icons.Rounded.DataUsage,
                            title = "Límites de uso",
                            subtitle = "5 h: ${todayUsage.windowTextUsed}/${todayUsage.windowTextLimit} · Día: ${todayUsage.textMessagesUsed}/${todayUsage.dailyTextLimit} · Sem: ${todayUsage.weeklyTextUsed}/${todayUsage.weeklyTextLimit}",
                            onClick = { activeSheet = SettingsSheetType.LIMITS },
                            testTag = "settings_limits"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        val sessionCount = (sessionsState as? UiState.Success)?.data?.size ?: 0
                        AssistantMenuRow(
                            icon = Icons.Rounded.BarChart,
                            title = "Actividad",
                            subtitle = "$sessionCount chats guardados · $libraryCount apuntes · $savedImagesCount imágenes",
                            onClick = { activeSheet = SettingsSheetType.ACTIVITY },
                            testTag = "settings_activity"
                        )
                    }
                }
            }

            // 3. Study Workspace Shortcuts: Nuevo chat, Biblioteca, Imágenes, Logros
            item {
                SectionCard(
                    title = "Espacio de estudio",
                    subtitle = "Navega directamente a tus herramientas principales."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AssistantMenuRow(
                            icon = Icons.Rounded.AddComment,
                            title = "Nuevo chat",
                            subtitle = "Comienza una conversación limpia paso a paso",
                            onClick = onNewChat,
                            testTag = "settings_new_chat"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        AssistantMenuRow(
                            icon = Icons.Rounded.AutoStories,
                            title = "Biblioteca",
                            subtitle = "Tus apuntes guardados ($libraryCount) y guías de secundaria",
                            onClick = onOpenLibrary,
                            testTag = "settings_library"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        AssistantMenuRow(
                            icon = Icons.Rounded.Image,
                            title = "Imágenes",
                            subtitle = "Crea, edita y administra diagramas visuales ($savedImagesCount)",
                            onClick = onOpenImages,
                            testTag = "settings_images"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        AssistantMenuRow(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "Logros y progreso",
                            subtitle = "Gráficos de tiempo por materia, racha e insignias",
                            onClick = onOpenProgress,
                            testTag = "settings_progress"
                        )
                    }
                }
            }

            // 4. Theme Mode + Dynamic Color (Material 3)
            item {
                SectionCard(title = "Esquema de color Material 3 (Claro / Oscuro)") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = prefs.themeMode == mode
                                val scale by animateFloatAsState(
                                    targetValue = if (selected && !prefs.reduceMotion) 1.03f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "theme_chip_scale"
                                )
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .scale(scale)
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
                                Text(
                                    text = "Colores dinámicos del sistema",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Adapta los tonos al fondo de pantalla en Android 12+.",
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
                    }
                }
            }

            // 5. Monochrome Black & White Icon Selector
            item {
                SectionCard(
                    title = "Selección de ícono en Blanco y Negro",
                    subtitle = "Elige cómo se ve el logotipo de Noviq en monocromo con contraste limpio."
                ) {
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
                                label = "bw_icon_scale"
                            )
                            val cardBg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                animationSpec = if (prefs.reduceMotion) tween(0) else tween(220),
                                label = "bw_icon_bg"
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cardBg,
                                border = if (selected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f, fill = true)
                                    .widthIn(min = 148.dp)
                                    .scale(cardScale)
                                    .clickable { viewModel.setIconStyle(iconOption) }
                                    .testTag("icon_bw_${iconOption.name.lowercase()}")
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
                                        size = 44.dp,
                                        cornerRadius = 12.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = iconOption.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = iconOption.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. 8 Harmonious Palette Variants
            item {
                SectionCard(
                    title = "Paletas educativas (${VisualVariant.entries.size} estilos)",
                    subtitle = "Paletas claras, oscuras y tonos serenos cuando los colores dinámicos están desactivados."
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VisualVariant.entries.forEach { variant ->
                            val selected = prefs.visualVariant == variant
                            val cardScale by animateFloatAsState(
                                targetValue = if (selected && !prefs.reduceMotion) 1.02f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "variant_scale"
                            )
                            val cardBg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                animationSpec = if (prefs.reduceMotion) tween(0) else tween(220),
                                label = "variant_bg"
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cardBg,
                                border = if (selected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f, fill = true)
                                    .widthIn(min = 148.dp)
                                    .scale(cardScale)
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
                                        size = 40.dp,
                                        cornerRadius = 11.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = variant.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = variant.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Dynamic Backgrounds, Custom Wallpaper, Liquid Glass & Performance Motion
            item {
                SectionCard(
                    title = "Fondos, Liquid Glass y animaciones",
                    subtitle = "Elige fondos animados temáticos, sube tu propia foto y regula el desenfoque o movimiento."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                        // Custom wallpaper uploader / preview
                        val customThumb = remember(prefs.customBackgroundPath) {
                            if (prefs.customBackgroundPath.isNotBlank()) {
                                runCatching { BitmapFactory.decodeFile(prefs.customBackgroundPath) }.getOrNull()
                            } else {
                                null
                            }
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
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (customThumb != null) "Imagen de fondo lista" else "Subir imagen de fondo",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Elige una foto de tu galería para usarla como fondo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Liquid Glass Toggle + Blur Intensity
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Efecto Liquid Glass",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tarjetas translúcidas con brillo especular y desenfoque moderno.",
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 3-Tier MotionLevel selector for performance & battery control
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Nivel de animación y rendimiento",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MotionLevel.entries.forEach { level ->
                                    FilterChip(
                                        selected = prefs.motionLevel == level,
                                        onClick = { viewModel.setMotionLevel(level) },
                                        label = {
                                            Text(
                                                text = level.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("motion_level_${level.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = prefs.motionLevel.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 8. Student Profile Edit
            item {
                SectionCard(
                    title = "Perfil del estudiante",
                    subtitle = "Personaliza tu nombre y grado escolar para adaptar las explicaciones."
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = displayNameInput,
                            onValueChange = { displayNameInput = it },
                            label = { Text("Nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "1° Secundaria",
                                "2° Secundaria",
                                "3° Secundaria",
                                "4° Secundaria",
                                "5° Secundaria"
                            ).forEach { grade ->
                                FilterChip(
                                    selected = gradeInput == grade,
                                    onClick = { gradeInput = grade },
                                    label = { Text(grade) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SubjectArea.entries.forEach { subj ->
                                FilterChip(
                                    selected = preferredSubject == subj,
                                    onClick = { preferredSubject = subj },
                                    label = { Text(subj.shortName) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.updateProfile(displayNameInput, gradeInput, preferredSubject)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar perfil")
                        }
                    }
                }
            }

            // 9. External Web, APK Distribution & QR Code
            item {
                SectionCard(
                    title = "Web externa, descarga APK y código QR",
                    subtitle = "Comparte la página web de Noviq para descargas, actualizaciones y fuentes pedagógicas."
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QrCodeCard(url = prefs.externalWebUrl)

                        OutlinedTextField(
                            value = webUrlInput,
                            onValueChange = { webUrlInput = it },
                            label = { Text("URL de tu web externa") },
                            leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(prefs.externalWebUrl))
                                    qrCopiedNotice = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (qrCopiedNotice) "Copiado" else "Copiar URL")
                            }
                            Button(
                                onClick = { viewModel.setExternalWebUrl(webUrlInput) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Actualizar QR")
                            }
                        }
                    }
                }
            }

            // 10. Sign Out
            item {
                OutlinedButton(
                    onClick = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut
                        )
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión")
                }
            }
        }
    }

    // Sub-sheets for Voces, Límites de uso, and Actividad
    activeSheet?.let { sheet ->
        ModalBottomSheet(onDismissRequest = { activeSheet = null }) {
            when (sheet) {
                SettingsSheetType.VOICES -> {
                    val deviceVoices = remember(activeSheet) {
                        previewVoiceController.availableSpanishVoiceOptions().take(8)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Voces en español", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Configura la voz en español y pruébala antes de usar Voz en vivo o leer respuestas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        VoiceProfile.entries.forEach { profileOption ->
                            val selected = prefs.voiceProfile == profileOption
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setVoiceProfile(profileOption)
                                        previewVoiceController.setVoiceConfig(
                                            rate = profileOption.defaultRate,
                                            pitch = profileOption.pitch,
                                            voiceName = prefs.voiceName
                                        )
                                        previewVoiceController.speakSample(
                                            "Hola, soy Noviq con voz ${profileOption.label}. Vamos a estudiar paso a paso."
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(profileOption.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(profileOption.subtitle, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Probar voz")
                                }
                            }
                        }

                        Text("Variantes regionales en español", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = prefs.voiceName.isBlank(),
                                onClick = {
                                    viewModel.setVoiceName("")
                                    previewVoiceController.setVoiceConfig(
                                        rate = prefs.voiceSpeechRate,
                                        pitch = prefs.voiceProfile.pitch,
                                        voiceName = ""
                                    )
                                    previewVoiceController.speakSample()
                                },
                                label = { Text("Automática (Mejor español)") }
                            )
                            deviceVoices.forEach { option ->
                                FilterChip(
                                    selected = prefs.voiceName == option.id,
                                    onClick = {
                                        viewModel.setVoiceName(option.id)
                                        previewVoiceController.setVoiceConfig(
                                            rate = prefs.voiceSpeechRate,
                                            pitch = prefs.voiceProfile.pitch,
                                            voiceName = option.id
                                        )
                                        previewVoiceController.speakSample()
                                    },
                                    label = { Text(option.displayLabel) }
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Velocidad de lectura: ${"%.2f".format(prefs.voiceSpeechRate)}x",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Slider(
                                value = prefs.voiceSpeechRate,
                                onValueChange = { viewModel.setVoiceSpeechRate(it) },
                                valueRange = 0.8f..1.25f
                            )
                        }

                        Button(
                            onClick = { previewVoiceController.speakSample() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Probar voz en español")
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.LIMITS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Límites recargables y Gemini", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Noviq administra tus cupos cada 5 horas, por día y por semana con escalado automático entre modelos Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SoftReliefSurface(
                            shape = RoundedCornerShape(16.dp),
                            elevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Motor activo: ${todayUsage.recommendedTextTier.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = todayUsage.formatWindowCountdown(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "Capacidades listas: Gemini 3.8 Flash (chat/cámara), Gemini 3.5 Flash-Lite (escala rápida), Gemini 4 Argon (razonamiento profundo) y esquemas visuales (Nano Banana 2.1 / 3 Pro / Flash-Lite Image).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Nota Firebase: las funciones premium como Argon e imagen avanzada utilizan facturación Blaze configurada en la consola de Firebase.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        UsageProgressCard(
                            title = "Ventana 5 h · Chat y esquemas",
                            used = todayUsage.windowTextUsed.toInt(),
                            limit = todayUsage.windowTextLimit.toInt()
                        )
                        UsageProgressCard(
                            title = "Ventana 5 h · Voz en vivo",
                            used = todayUsage.windowVoiceUsed.toInt(),
                            limit = todayUsage.windowVoiceLimit.toInt()
                        )
                        UsageProgressCard(
                            title = "Cupo diario · Chat y esquemas",
                            used = todayUsage.textMessagesUsed.toInt(),
                            limit = todayUsage.dailyTextLimit.toInt()
                        )
                        UsageProgressCard(
                            title = "Cupo diario · Voz en vivo",
                            used = todayUsage.voiceTurnsUsed.toInt(),
                            limit = todayUsage.dailyVoiceLimit.toInt()
                        )
                        UsageProgressCard(
                            title = "Cupo semanal · Chat y esquemas",
                            used = todayUsage.weeklyTextUsed.toInt(),
                            limit = todayUsage.weeklyTextLimit.toInt()
                        )
                        UsageProgressCard(
                            title = "Cupo semanal · Voz en vivo",
                            used = todayUsage.weeklyVoiceUsed.toInt(),
                            limit = todayUsage.weeklyVoiceLimit.toInt()
                        )

                        Text(
                            text = "Tu bloque de 5 horas se recarga automáticamente para estudiar por sesiones cortas; al llegar al 75% Noviq escala al motor ligero para no trabarse.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                SettingsSheetType.ACTIVITY -> {
                    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
                    val totalMsgs = sessions.sumOf { it.messageCount }
                    val topSubject = sessions
                        .groupingBy { SubjectArea.fromRaw(it.subject) }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tu actividad de estudio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActivityStatTile(
                                label = "Conversaciones",
                                value = "${sessions.size}",
                                modifier = Modifier.weight(1f)
                            )
                            ActivityStatTile(
                                label = "Mensajes",
                                value = "$totalMsgs",
                                modifier = Modifier.weight(1f)
                            )
                            ActivityStatTile(
                                label = "Biblioteca",
                                value = "$libraryCount",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (topSubject != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Área más practicada: ${topSubject.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (sessions.isNotEmpty()) {
                            Text("Sesiones recientes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            sessions.take(4).forEach { session ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(session.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(SubjectArea.fromRaw(session.subject).displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${session.messageCount} msgs", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UsageProgressCard(
    title: String,
    used: Int,
    limit: Int
) {
    val progress = if (limit > 0) (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f) else 0f
    SoftReliefSurface(
        shape = RoundedCornerShape(16.dp),
        elevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("$used / $limit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun ActivityStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(22.dp),
        elevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
