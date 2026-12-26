package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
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
import com.example.core.i18n.NoviqCopy
import com.example.data.auth.signOutUser
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SmoothStaggerReveal
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.components.rememberRetainedValue
import com.example.ui.theme.LocalIsDarkTheme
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
    onOpenMotivation: () -> Unit = {},
    onOpenWhiteboard: () -> Unit = {},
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
    var guestFeatureBlockedNotice by remember { mutableStateOf<String?>(null) }
    val isGuest = viewModel.isGuestMode || userEmail.isNullOrBlank()
    val settingsListState = rememberLazyListState()
    val isDarkSurface = LocalIsDarkTheme.current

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
            subtitle = "Tema ${prefs.themeMode.label}, ícono ${prefs.iconStyle.label}, fuentes y ${WallpaperPreset.entries.size} fondos",
            keywords = "tema oscuro ultra amoled oled claro fuente tipografia descargar vibracion haptica relieve 3d fondos paisajes arte animales musica universo planetas saturno urano tierra luna jupiter via lactea icono blanco negro noviq v17.6.5 descargar hd",
            icon = Icons.Rounded.Palette,
            testTag = "settings_appearance",
            onClick = {
                haptics.tap()
                activeSheet = SettingsSheetType.APPEARANCE
            }
        ),
        SettingsEntrySpec(
            title = "Asistente y voces",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Motor ${prefs.assistantEngineMode.label} · En vivo: ${prefs.liveVoicePreset.label}",
            keywords = "lite automatico argon voz español vivo gemini kore zephyr puck charon aoede subtitulos notificaciones resumen hey noviq voice match",
            icon = Icons.Rounded.GraphicEq,
            testTag = "settings_voices",
            onClick = {
                haptics.tap()
                if (isGuest) guestFeatureBlockedNotice = "Asistente y voces"
                else activeSheet = SettingsSheetType.ASSISTANT_VOICES
            }
        ),
        SettingsEntrySpec(
            title = "Tonos de Noviq",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "6 tonos destacados y Pixel · Estrella: Over The Horizon — BASSCUBE",
            keywords = "tonos llamada musica audio pixel google spyair orange bxkq luz roja clear sky beyond the sea basscube over the horizon portada noviq",
            icon = Icons.Rounded.MusicNote,
            testTag = "settings_ringtones",
            onClick = {
                haptics.tap()
                if (isGuest) guestFeatureBlockedNotice = "Tonos de Noviq"
                else activeSheet = SettingsSheetType.RINGTONES
            }
        ),
        SettingsEntrySpec(
            title = "Límites de uso",
            subtitle = if (isGuest) "Modo Invitado: 35/100 · Acceso extendido x3 con cuenta Google" else "Uso general: ${todayUsage.displayedUsedPercent()}% (1–100%) · ${todayUsage.formatWindowCountdown()}",
            keywords = "cuota cupo porcentaje recarga horas diario semanal gemini rapido automatico profundo",
            icon = Icons.Rounded.DataUsage,
            testTag = "settings_limits",
            onClick = {
                haptics.tap()
                if (isGuest) guestFeatureBlockedNotice = "Límites de uso extendidos"
                else activeSheet = SettingsSheetType.LIMITS
            }
        ),
        SettingsEntrySpec(
            title = "Actividad",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "$sessionCount chats guardados · $libraryCount apuntes · $savedImagesCount imágenes",
            keywords = "actividad historial estadisticas sesiones",
            icon = Icons.Rounded.BarChart,
            testTag = "settings_activity",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Actividad y estadísticas"
                else activeSheet = SettingsSheetType.ACTIVITY
            }
        )
    ).filter(::matchesSearch)

    val studyEntries = listOf(
        SettingsEntrySpec(
            title = "Idioma, materias y Pizarra",
            subtitle = "${prefs.studyLanguage.label} · ${prefs.studentGrade} (${prefs.studentSection}) · ${prefs.pizarraSelectedSubjects.size} materias Pizarra",
            keywords = "idioma español portugues ingles grado secundaria seccion perfil pizarra matematica fisica quimica novato principiante veterano",
            icon = Icons.Rounded.Translate,
            testTag = "settings_language_profile",
            onClick = {
                haptics.pageFlip()
                activeSheet = SettingsSheetType.LANGUAGE_PROFILE
            }
        ),
        SettingsEntrySpec(
            title = "Esquemas y fuentes",
            subtitle = if (isGuest) {
                "Bloqueado en Modo Invitado · Requiere cuenta Google"
            } else {
                val svgStatus = if (prefs.autoSvgEnabled) "SVG auto ON (Mat · Fís)" else "SVG auto OFF"
                if (prefs.aiBillingActive) {
                    "$svgStatus · Google Search, Imágenes y YouTube"
                } else {
                    "$svgStatus · Fuentes web activas"
                }
            },
            keywords = "esquemas svg diagrama vector matematica fisica imagenes google chrome youtube fuentes enlaces facturacion",
            icon = Icons.Rounded.Link,
            testTag = "settings_sources_billing",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Esquemas y fuentes de facturación"
                else activeSheet = SettingsSheetType.SOURCES_BILLING
            }
        ),
        SettingsEntrySpec(
            title = "Espacio de estudio",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Nuevo chat, Biblioteca ($libraryCount), Imágenes ($savedImagesCount) y Logros",
            keywords = "biblioteca imagenes logros progreso nuevo chat",
            icon = Icons.Rounded.AutoStories,
            testTag = "settings_library",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Espacio de estudio y biblioteca"
                else onOpenLibrary()
            }
        )
    ).filter(::matchesSearch)

    val privacyEntries = listOf(
        SettingsEntrySpec(
            title = "Privacidad y seguridad",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Borrar historial de chats, permisos de cámara, micrófono y selector seguro",
            keywords = "privacidad borrar historial chats permisos camara microfono",
            icon = Icons.Rounded.Shield,
            testTag = "settings_privacy",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Privacidad y seguridad"
                else activeSheet = SettingsSheetType.PRIVACY
            }
        )
    ).filter(::matchesSearch)

    val storageEntries = listOf(
        SettingsEntrySpec(
            title = "Almacenamiento",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Espacio ocupado en dispositivo: ${storageSummary.formattedTotal()} (caché ${storageSummary.formattedCache()})",
            keywords = "almacenamiento cache limpiar espacio bytes imagenes fondo",
            icon = Icons.Rounded.Storage,
            testTag = "settings_storage",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Almacenamiento y caché"
                else activeSheet = SettingsSheetType.STORAGE
            }
        ),
        SettingsEntrySpec(
            title = "Respaldo y restauración",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else prefs.lastBackupSummary.ifBlank { "Guarda y restaura tus datos en el almacenamiento en la nube de Google o JSON local" },
            keywords = "respaldo copia nube almacenamiento google cuenta restaurar json exportar importar",
            icon = Icons.Rounded.Backup,
            testTag = "settings_backup",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Respaldo y restauración"
                else activeSheet = SettingsSheetType.BACKUP
            }
        )
    ).filter(::matchesSearch)

    val aboutEntries = listOf(
        SettingsEntrySpec(
            title = "Actualizaciones y Novedades",
            subtitle = "Noviq v${BuildConfig.VERSION_NAME} · Novedades, versión y página web oficial",
            keywords = "actualizacion version v17.6.5 novedades apk web descargar",
            icon = Icons.Rounded.SystemUpdate,
            testTag = "settings_updates",
            onClick = { activeSheet = SettingsSheetType.UPDATES }
        ),
        SettingsEntrySpec(
            title = "Preguntar a Noviq",
            subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Consulta guiada sobre cómo aprovechar todas las herramientas",
            keywords = "ayuda preguntar tutor noviq guia refuerzo pizarra",
            icon = Icons.Rounded.AutoAwesome,
            testTag = "settings_ask_noviq",
            onClick = {
                if (isGuest) guestFeatureBlockedNotice = "Preguntar a Noviq"
                else onAskNoviq()
            }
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

    BackHandler(enabled = activeSheet != null) {
        haptics.pageFlip()
        activeSheet = null
    }

    // Single mutually-exclusive AnimatedContent so the main Settings list never bleeds through
    // translucent Liquid Glass detail pages (applies to all 12 Settings sub-pages).
    AnimatedContent(
        targetState = activeSheet,
        transitionSpec = {
            if (prefs.reduceMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else if (targetState != null) {
                (slideInHorizontally(
                    initialOffsetX = { (it * 0.24f).toInt() },
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 260f)
                ) + fadeIn(tween(300, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { (-it * 0.10f).toInt() },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    ) + fadeOut(tween(150)))
            } else {
                (slideInHorizontally(
                    initialOffsetX = { (-it * 0.10f).toInt() },
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 260f)
                ) + fadeIn(tween(280, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { (it * 0.24f).toInt() },
                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                    ) + fadeOut(tween(150)))
            }
        },
        label = "settings_book_page_transition",
        modifier = modifier.fillMaxSize()
    ) { sheet ->
        if (sheet == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveFloatingPillBar(
                        modifier = Modifier.fillMaxWidth()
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
                                title = NoviqCopy.forLanguage(prefs.studyLanguage).settingsTitle
                            )
                        }
                    }

                    SmoothStaggerReveal(
                        delayMillis = 0,
                        reduceMotion = prefs.reduceMotion
                    ) {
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
                            shape = RoundedCornerShape(28.dp),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = if (prefs.liquidGlassEnabled) {
                                    if (isDarkSurface) androidx.compose.ui.graphics.Color(0xFF0B1C3D).copy(alpha = 0.62f)
                                    else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                unfocusedContainerColor = if (prefs.liquidGlassEnabled) {
                                    if (isDarkSurface) androidx.compose.ui.graphics.Color(0xFF0B1C3D).copy(alpha = 0.48f)
                                    else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
                                },
                                focusedBorderColor = if (prefs.liquidGlassEnabled && isDarkSurface) {
                                    androidx.compose.ui.graphics.Color(0xFF7DD3FC).copy(alpha = 0.62f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                unfocusedBorderColor = if (prefs.liquidGlassEnabled) {
                                    if (isDarkSurface) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.24f)
                                    else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_field")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = settingsListState,
                        contentPadding = PaddingValues(top = 18.dp, bottom = 44.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .progressiveEdgeMask(topFadeDp = 36.dp, bottomFadeDp = 34.dp)
                    ) {

            item {
                androidx.compose.animation.AnimatedVisibility(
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
                item(key = "settings_account_card") {
                    SmoothStaggerReveal(
                        delayMillis = 40,
                        reduceMotion = prefs.reduceMotion,
                        modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()
                    ) {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(28.dp),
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (viewModel.isGuestMode) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = if (viewModel.isGuestMode) "Invitado" else "Cuenta Google",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (viewModel.isGuestMode) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (viewModel.isGuestMode) {
                                        "Modo Invitado · Solo almacenamiento local"
                                    } else {
                                        userEmail ?: "Sesión activa con Google"
                                    },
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
            }

            if (interfaceEntries.isNotEmpty()) {
                item(key = "settings_section_interface") {
                    Box(modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()) {
                        SettingsSectionCard(
                            title = "Interfaz",
                            subtitle = "${if (prefs.liquidGlassEnabled) "Liquid Glass" else "Material 3 Expressive"} · ${WallpaperPreset.entries.size} fondos, voces y cupos",
                            entries = interfaceEntries,
                            delayMillis = 45,
                            reduceMotion = prefs.reduceMotion
                        )
                    }
                }
            }

            if (studyEntries.isNotEmpty()) {
                item(key = "settings_section_study") {
                    Box(modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()) {
                        SettingsSectionCard(
                            title = "Estudio y contenido",
                            subtitle = "Idioma, materias, esquemas SVG, Google e Imágenes y fuentes",
                            entries = studyEntries,
                            delayMillis = 90,
                            reduceMotion = prefs.reduceMotion
                        )
                    }
                }
            }

            if (privacyEntries.isNotEmpty()) {
                item(key = "settings_section_privacy") {
                    Box(modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()) {
                        SettingsSectionCard(
                            title = "Privacidad y seguridad",
                            subtitle = "Control de historial y permisos del dispositivo",
                            entries = privacyEntries,
                            delayMillis = 130,
                            reduceMotion = prefs.reduceMotion
                        )
                    }
                }
            }

            if (storageEntries.isNotEmpty()) {
                item(key = "settings_section_storage") {
                    Box(modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()) {
                        SettingsSectionCard(
                            title = "Almacenamiento y datos",
                            subtitle = "Uso de memoria local y respaldo en la nube de Google",
                            entries = storageEntries,
                            delayMillis = 170,
                            reduceMotion = prefs.reduceMotion
                        )
                    }
                }
            }

            if (aboutEntries.isNotEmpty()) {
                item(key = "settings_section_about") {
                    Box(modifier = if (prefs.reduceMotion) Modifier else Modifier.animateItem()) {
                        SettingsSectionCard(
                            title = "Aplicación y acerca de",
                            subtitle = "Actualizaciones v${BuildConfig.VERSION_NAME}, ayuda y créditos",
                            entries = aboutEntries,
                            delayMillis = 205,
                            reduceMotion = prefs.reduceMotion
                        )
                    }
                }
            }

            if (normalizedQuery.isEmpty()) {
                item(key = "settings_section_shortcuts") {
                    SettingsGroupCard(
                        title = "Accesos directos",
                        subtitle = "Ir directamente a una sección de estudio",
                        delayMillis = 230,
                        reduceMotion = prefs.reduceMotion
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
                                subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Resúmenes y esquemas, tareas con recordatorios y fichas",
                                onClick = {
                                    if (isGuest) guestFeatureBlockedNotice = "Herramientas de estudio"
                                    else onOpenStudentTools()
                                },
                                testTag = "settings_student_tools"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "Logros y progreso",
                                subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Gráficos de tiempo por materia, racha e insignias",
                                onClick = {
                                    if (isGuest) guestFeatureBlockedNotice = "Logros y progreso"
                                    else onOpenProgress()
                                },
                                testTag = "settings_progress"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.Favorite,
                                title = "Motivación del día",
                                subtitle = if (isGuest) "Bloqueado en Modo Invitado · Requiere cuenta Google" else "Frase motivadora diaria con voz expresiva y tipografía animada",
                                onClick = {
                                    if (isGuest) guestFeatureBlockedNotice = "Motivación del día"
                                    else onOpenMotivation()
                                },
                                testTag = "settings_motivation"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            SettingsMenuRow(
                                icon = Icons.Rounded.Calculate,
                                title = "Pizarra interactiva",
                                subtitle = "Matemática, Física y Química con calculadora y revisión IA",
                                onClick = onOpenWhiteboard,
                                testTag = "settings_whiteboard"
                            )
                        }
                    }
                }

                item(key = "settings_sign_out") {
                    SmoothStaggerReveal(
                        delayMillis = 260,
                        reduceMotion = prefs.reduceMotion
                    ) {
                        OutlinedButton(
                            onClick = {
                                signOutUser(
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = CircleShape,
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
        }

                    // Soft edge blur scrims positioned right below the search bar and at the bottom of the scroll viewport
                    ProgressiveBlurScrim(
                        isTop = true,
                        height = 40.dp,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    ProgressiveBlurScrim(
                        isTop = false,
                        height = 48.dp,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        } else {
            // Frosted Liquid Glass veil tinted to match Glass Noche / light frost strictly over the wallpaper
            val detailVeil = if (prefs.liquidGlassEnabled) {
                if (isDarkSurface) {
                    androidx.compose.ui.graphics.Color(0xFF061229).copy(alpha = 0.62f)
                } else {
                    androidx.compose.ui.graphics.Color(0xFFF0F6FF).copy(alpha = 0.68f)
                }
            } else {
                MaterialTheme.colorScheme.background
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(detailVeil)
                    .testTag("settings_book_detail_container")
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(top = 74.dp)
                        .progressiveEdgeMask(topFadeDp = 24.dp, bottomFadeDp = 28.dp)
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
                                totalMessages = sessionsList.sumOf { it.messageCount }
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
                            onDismissSheet = {
                                haptics.pageFlip()
                                activeSheet = null
                            }
                        )
                        SettingsSheetType.STORAGE -> SettingsStorageSheet(storage = storageSummary, viewModel = viewModel)
                        SettingsSheetType.BACKUP -> SettingsBackupSheet(prefs = prefs, isBusy = isBackupBusy, viewModel = viewModel)
                        SettingsSheetType.UPDATES -> SettingsUpdatesSheet(prefs = prefs, updateState = updateState, viewModel = viewModel)
                        SettingsSheetType.ABOUT -> SettingsAboutSheet(prefs = prefs, viewModel = viewModel)
                    }
                }

                ProgressiveBlurScrim(
                    isTop = true,
                    height = 84.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                ProgressiveBlurScrim(
                    isTop = false,
                    height = 44.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                ExpressiveFloatingPillBar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 780.dp)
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
                                haptics.pageFlip()
                                activeSheet = null
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_book_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver a Configuración",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        NoviqHighlightedTitle(
                            title = settingsSheetTitle(sheet)
                        )
                    }
                }
            }
        }
    }

    val retainedGuestFeature = rememberRetainedValue(guestFeatureBlockedNotice) ?: ""
    NoviqAnimatedDialog(
        visible = guestFeatureBlockedNotice != null,
        onDismissRequest = { guestFeatureBlockedNotice = null },
        reduceMotion = prefs.reduceMotion,
        icon = {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Función exclusiva de cuenta Google")
        },
        text = {
            Text(
                text = "La opción '$retainedGuestFeature' está bloqueada en Modo Invitado por motivos de seguridad y claves avanzadas de Google. Inicia sesión con tu cuenta de Google para desbloquear todas las opciones.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            androidx.compose.material3.FilledTonalButton(
                onClick = {
                    guestFeatureBlockedNotice = null
                    onSignedOut()
                }
            ) {
                Text("Iniciar sesión con Google")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = { guestFeatureBlockedNotice = null }) {
                Text("Entendido")
            }
        }
    )
}

private fun settingsSheetTitle(sheet: SettingsSheetType): String = when (sheet) {
    SettingsSheetType.APPEARANCE -> "Apariencia y fuentes"
    SettingsSheetType.ASSISTANT_VOICES -> "Asistente y voces"
    SettingsSheetType.RINGTONES -> "Tonos de Noviq"
    SettingsSheetType.LIMITS -> "Límites de uso"
    SettingsSheetType.ACTIVITY -> "Actividad"
    SettingsSheetType.LANGUAGE_PROFILE -> "Idioma, materias y Pizarra"
    SettingsSheetType.SOURCES_BILLING -> "Esquemas y fuentes"
    SettingsSheetType.PRIVACY -> "Privacidad y seguridad"
    SettingsSheetType.STORAGE -> "Almacenamiento"
    SettingsSheetType.BACKUP -> "Respaldo y restauración"
    SettingsSheetType.UPDATES -> "Actualizaciones"
    SettingsSheetType.ABOUT -> "Acerca de Noviq"
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    entries: List<SettingsEntrySpec>,
    delayMillis: Int = 0,
    reduceMotion: Boolean = false
) {
    SettingsGroupCard(
        title = title,
        subtitle = subtitle,
        delayMillis = delayMillis,
        reduceMotion = reduceMotion
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.forEachIndexed { index, entry ->
                SettingsMenuRow(
                    icon = entry.icon,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    onClick = entry.onClick,
                    testTag = entry.testTag,
                    reduceMotion = reduceMotion
                )
                if (index < entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
}
