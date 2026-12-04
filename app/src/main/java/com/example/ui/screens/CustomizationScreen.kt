package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.auth.signOutUser
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.SettingsViewModel
import com.example.voice.VoiceTutorController

private data class SettingsEntrySpec(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    viewModel: SettingsViewModel,
    userEmail: String?,
    userPhotoUrl: String? = null,
    todayUsage: DailyUsage,
    sessionsState: UiState<List<StudySession>>,
    libraryCount: Int,
    savedImagesCount: Int,
    initialSheet: SettingsSheetType? = null,
    onConsumeInitialSheet: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onAskNoviq: () -> Unit,
    onNewChat: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenImages: () -> Unit,
    onOpenProgress: () -> Unit = {},
    onOpenStudentTools: () -> Unit = {},
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalNoviqHaptics.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val saveMessage by viewModel.saveMessage.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val updateState by viewModel.updateCheckState.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeSheet by remember { mutableStateOf<SettingsSheetType?>(null) }

    LaunchedEffect(initialSheet) {
        if (initialSheet != null) {
            activeSheet = initialSheet
            onConsumeInitialSheet()
        }
    }

    LaunchedEffect(activeSheet) {
        if (activeSheet == SettingsSheetType.STORAGE) {
            viewModel.refreshStorageStats()
        }
    }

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
        onDispose { previewVoiceController.release() }
    }

    LaunchedEffect(saveMessage) {
        if (saveMessage != null) {
            kotlinx.coroutines.delay(2800)
            viewModel.clearSaveMessage()
        }
    }

    val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante"
    val gradeLevel = profile?.gradeLevel ?: "3° Secundaria"
    val preferredSubject = SubjectArea.fromRaw(profile?.preferredSubject)
    val sessionCount = (sessionsState as? UiState.Success)?.data?.size ?: 0
    val normalizedQuery = searchQuery.trim().lowercase()

    fun matchesSearch(entry: SettingsEntrySpec): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return entry.title.lowercase().contains(normalizedQuery) ||
            entry.subtitle.lowercase().contains(normalizedQuery) ||
            entry.keywords.lowercase().contains(normalizedQuery)
    }

    val interfaceEntries = listOf(
        SettingsEntrySpec(
            title = "Apariencia y fuentes",
            subtitle = "Tema ${prefs.themeMode.label}, ícono ${prefs.iconStyle.label}, fuentes y 36 fondos",
            keywords = "tema oscuro claro fuente tipografia descargar vibracion haptica relieve 3d fondos paisajes arte animales musica universo planetas saturno urano tierra luna jupiter via lactea icono blanco negro noviq v17.6.4 onyx descargar hd",
            icon = Icons.Rounded.Palette,
            testTag = "settings_appearance",
            onClick = {
                haptics.tap()
                activeSheet = SettingsSheetType.APPEARANCE
            }
        ),
        SettingsEntrySpec(
            title = "Asistente y voces",
            subtitle = "Motor ${prefs.assistantEngineMode.label} · En vivo: ${prefs.liveVoicePreset.label}",
            keywords = "lite automatico argon voz español vivo gemini kore zephyr puck charon aoede subtitulos notificaciones resumen hey noviq voice match",
            icon = Icons.Rounded.GraphicEq,
            testTag = "settings_voices",
            onClick = {
                haptics.tap()
                activeSheet = SettingsSheetType.ASSISTANT_VOICES
            }
        ),
        SettingsEntrySpec(
            title = "Tonos de Noviq",
            subtitle = "10 tonos descargables · Estrella: Over The Horizon — BASSCUBE",
            keywords = "tonos llamada musica audio descargar reproductor ondas basscube over the horizon portada noviq",
            icon = Icons.Rounded.MusicNote,
            testTag = "settings_ringtones",
            onClick = {
                haptics.tap()
                activeSheet = SettingsSheetType.RINGTONES
            }
        ),
        SettingsEntrySpec(
            title = "Límites de uso",
            subtitle = "Uso general: ${todayUsage.displayedUsedPercent()}% (1–100%) · ${todayUsage.formatWindowCountdown()}",
            keywords = "cuota cupo porcentaje recarga horas diario semanal gemini rapido automatico profundo",
            icon = Icons.Rounded.DataUsage,
            testTag = "settings_limits",
            onClick = {
                haptics.tap()
                activeSheet = SettingsSheetType.LIMITS
            }
        ),
        SettingsEntrySpec(
            title = "Actividad",
            subtitle = "$sessionCount chats guardados · $libraryCount apuntes · $savedImagesCount imágenes",
            keywords = "actividad historial estadisticas sesiones",
            icon = Icons.Rounded.BarChart,
            testTag = "settings_activity",
            onClick = { activeSheet = SettingsSheetType.ACTIVITY }
        )
    ).filter(::matchesSearch)

    val studyEntries = listOf(
        SettingsEntrySpec(
            title = "Idioma y materias",
            subtitle = "${prefs.studyLanguage.label} · $gradeLevel · ${preferredSubject.shortName}",
            keywords = "idioma español bilingue grado secundaria perfil materia",
            icon = Icons.Rounded.Translate,
            testTag = "settings_language_profile",
            onClick = { activeSheet = SettingsSheetType.LANGUAGE_PROFILE }
        ),
        SettingsEntrySpec(
            title = "Esquemas y fuentes",
            subtitle = if (prefs.aiBillingActive) {
                "Google Search, Imágenes y YouTube · Modo ampliado activo"
            } else {
                "Google Search, Imágenes y YouTube activos en la app"
            },
            keywords = "esquemas imagenes google chrome youtube fuentes enlaces facturacion",
            icon = Icons.Rounded.Link,
            testTag = "settings_sources_billing",
            onClick = { activeSheet = SettingsSheetType.SOURCES_BILLING }
        ),
        SettingsEntrySpec(
            title = "Espacio de estudio",
            subtitle = "Nuevo chat, Biblioteca ($libraryCount), Imágenes ($savedImagesCount) y Logros",
            keywords = "biblioteca imagenes logros progreso nuevo chat",
            icon = Icons.Rounded.AutoStories,
            testTag = "settings_library",
            onClick = onOpenLibrary
        )
    ).filter(::matchesSearch)

    val privacyEntries = listOf(
        SettingsEntrySpec(
            title = "Privacidad y seguridad",
            subtitle = "Borrar historial de chats, permisos de cámara, micrófono y selector seguro",
            keywords = "privacidad borrar historial chats permisos camara microfono",
            icon = Icons.Rounded.Shield,
            testTag = "settings_privacy",
            onClick = { activeSheet = SettingsSheetType.PRIVACY }
        )
    ).filter(::matchesSearch)

    val storageEntries = listOf(
        SettingsEntrySpec(
            title = "Almacenamiento",
            subtitle = "Espacio ocupado en dispositivo: ${storageSummary.formattedTotal()} (caché ${storageSummary.formattedCache()})",
            keywords = "almacenamiento cache limpiar espacio bytes imagenes fondo",
            icon = Icons.Rounded.Storage,
            testTag = "settings_storage",
            onClick = { activeSheet = SettingsSheetType.STORAGE }
        ),
        SettingsEntrySpec(
            title = "Respaldo y restauración",
            subtitle = prefs.lastBackupSummary.ifBlank { "Guarda y restaura tus datos en Google Drive o JSON local" },
            keywords = "respaldo copia drive google restaurar json exportar importar",
            icon = Icons.Rounded.Backup,
            testTag = "settings_backup",
            onClick = { activeSheet = SettingsSheetType.BACKUP }
        )
    ).filter(::matchesSearch)

    val aboutEntries = listOf(
        SettingsEntrySpec(
            title = "Actualizaciones y Novedades",
            subtitle = "Noviq v${BuildConfig.VERSION_NAME} · Novedades, versión y página web oficial",
            keywords = "actualizacion version v17.6.4 onyx novedades apk web descargar",
            icon = Icons.Rounded.SystemUpdate,
            testTag = "settings_updates",
            onClick = { activeSheet = SettingsSheetType.UPDATES }
        ),
        SettingsEntrySpec(
            title = "Preguntar a Noviq",
            subtitle = "Consulta guiada sobre cómo aprovechar todas las herramientas",
            keywords = "ayuda preguntar tutor noviq guia refuerzo pizarra",
            icon = Icons.Rounded.AutoAwesome,
            testTag = "settings_ask_noviq",
            onClick = onAskNoviq
        ),
        SettingsEntrySpec(
            title = "Acerca de Noviq",
            subtitle = "Equipo Noviq · Google, GitHub y propósito",
            keywords = "acerca creditos desarrollador bnt x apple 2 franurj carolma gelin google github secundaria",
            icon = Icons.Rounded.Info,
            testTag = "settings_about",
            onClick = { activeSheet = SettingsSheetType.ABOUT }
        )
    ).filter(::matchesSearch)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 86.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .progressiveEdgeMask(topFadeDp = 34.dp, bottomFadeDp = 32.dp)
        ) {

            // Top Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar en Configuración…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_field")
                )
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

            // Active Google Student Account Card (hidden while actively filtering unrelated text)
            if (normalizedQuery.isEmpty()) {
                item {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(24.dp),
                        elevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = displayName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    if (!userPhotoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = userPhotoUrl,
                                            contentDescription = "Avatar de $displayName",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = userEmail ?: "Sesión activa con Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$gradeLevel · ${preferredSubject.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (interfaceEntries.isNotEmpty()) {
                item {
                    SettingsSectionCard(
                        title = "Interfaz",
                        subtitle = "Apariencia 3D limpia, 36 fondos animados, voces y cupos",
                        entries = interfaceEntries
                    )
                }
            }

            if (studyEntries.isNotEmpty()) {
                item {
                    SettingsSectionCard(
                        title = "Estudio y contenido",
                        subtitle = "Idioma, materias, Google e Imágenes, YouTube y fuentes",
                        entries = studyEntries
                    )
                }
            }

            if (privacyEntries.isNotEmpty()) {
                item {
                    SettingsSectionCard(
                        title = "Privacidad y seguridad",
                        subtitle = "Control de historial y permisos del dispositivo",
                        entries = privacyEntries
                    )
                }
            }

            if (storageEntries.isNotEmpty()) {
                item {
                    SettingsSectionCard(
                        title = "Almacenamiento y datos",
                        subtitle = "Uso de memoria local y respaldo en Google Drive",
                        entries = storageEntries
                    )
                }
            }

            if (aboutEntries.isNotEmpty()) {
                item {
                    SettingsSectionCard(
                        title = "Aplicación y acerca de",
                        subtitle = "Actualizaciones v${BuildConfig.VERSION_NAME}, ayuda y créditos",
                        entries = aboutEntries
                    )
                }
            }

            if (normalizedQuery.isEmpty()) {
                item {
                    SettingsGroupCard(
                        title = "Accesos directos",
                        subtitle = "Ir directamente a una sección de estudio"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SettingsMenuRow(
                                icon = Icons.Rounded.AddComment,
                                title = "Nuevo chat",
                                subtitle = "Comienza una conversación limpia paso a paso",
                                onClick = onNewChat,
                                testTag = "settings_new_chat"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.Image,
                                title = "Esquemas e imágenes",
                                subtitle = "Buscar gratis en web o estudio con IA ($savedImagesCount guardadas)",
                                onClick = onOpenImages,
                                testTag = "settings_images"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.Style,
                                title = "Herramientas de estudio",
                                subtitle = "Resúmenes y esquemas, tareas con recordatorios y fichas",
                                onClick = onOpenStudentTools,
                                testTag = "settings_student_tools"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "Logros y progreso",
                                subtitle = "Gráficos de tiempo por materia, racha e insignias",
                                onClick = onOpenProgress,
                                testTag = "settings_progress"
                            )
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            signOutUser(
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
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

        // Top & Bottom Progressive Blur Scrims + Floating M3 Expressive Header Pill
        ProgressiveBlurScrim(
            isTop = true,
            height = 92.dp,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 48.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        ExpressiveFloatingPillBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onOpenDrawer()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Abrir menú lateral",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                NoviqHighlightedTitle(
                    title = "Configuración"
                )
            }
        }
    }

    activeSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState
        ) {
            when (sheet) {
                SettingsSheetType.APPEARANCE -> SettingsAppearanceSheetContent(prefs = prefs, viewModel = viewModel)
                SettingsSheetType.ASSISTANT_VOICES -> {
                    val sessionsList = (sessionsState as? UiState.Success)?.data.orEmpty()
                    SettingsAssistantVoicesSheet(
                        prefs = prefs,
                        previewVoiceController = previewVoiceController,
                        viewModel = viewModel,
                        totalSessions = sessionsList.size,
                        totalMessages = sessionsList.sumOf { it.messageCount }.toLong()
                    )
                }
                SettingsSheetType.RINGTONES -> SettingsRingtonesSheet(
                    reduceMotion = prefs.reduceMotion,
                    viewModel = viewModel
                )
                SettingsSheetType.LIMITS -> SettingsLimitsSheet(todayUsage = todayUsage)
                SettingsSheetType.ACTIVITY -> SettingsActivitySheet(
                    sessionsState = sessionsState,
                    libraryCount = libraryCount
                )
                SettingsSheetType.LANGUAGE_PROFILE -> SettingsLanguageProfileSheet(
                    prefs = prefs,
                    initialName = displayName,
                    initialGrade = gradeLevel,
                    initialSubject = preferredSubject,
                    viewModel = viewModel
                )
                SettingsSheetType.SOURCES_BILLING -> SettingsSourcesBillingSheet(prefs = prefs, viewModel = viewModel)
                SettingsSheetType.PRIVACY -> SettingsPrivacySheet(
                    viewModel = viewModel,
                    onDismissSheet = { activeSheet = null }
                )
                SettingsSheetType.STORAGE -> SettingsStorageSheet(storage = storageSummary, viewModel = viewModel)
                SettingsSheetType.BACKUP -> SettingsBackupSheet(prefs = prefs, isBusy = isBackupBusy, viewModel = viewModel)
                SettingsSheetType.UPDATES -> SettingsUpdatesSheet(prefs = prefs, updateState = updateState, viewModel = viewModel)
                SettingsSheetType.ABOUT -> SettingsAboutSheet(prefs = prefs, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    entries: List<SettingsEntrySpec>
) {
    SettingsGroupCard(title = title, subtitle = subtitle) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.forEachIndexed { index, entry ->
                SettingsMenuRow(
                    icon = entry.icon,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    onClick = entry.onClick,
                    testTag = entry.testTag
                )
                if (index < entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
}
