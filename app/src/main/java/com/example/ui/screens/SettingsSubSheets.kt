package com.example.ui.screens

import kotlinx.coroutines.launch

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.BuildConfig
import com.example.R
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.DailyUsage
import com.example.data.model.PizarraSubject
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectMasteryLevel
import com.example.data.model.UiState
import com.example.data.repository.AppPreferences
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.BackupRepository
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.StorageUsageSummary
import com.example.data.repository.StudyLanguage
import com.example.data.repository.UpdateCheckResult
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
import com.example.ui.components.ExpressiveWavyLinearProgressBar
import com.example.ui.components.GitHubLogoMark
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.SmoothStaggerReveal
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.UnifiedQuotaPercentageBar
import com.example.ui.components.noviqTactileClickable
import com.example.ui.viewmodel.SettingsViewModel
import com.example.voice.VoiceTutorController
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope

enum class SettingsSheetType {
    APPEARANCE,
    ASSISTANT_VOICES,
    RINGTONES,
    LIMITS,
    ACTIVITY,
    LANGUAGE_PROFILE,
    SOURCES_BILLING,
    PRIVACY,
    STORAGE,
    BACKUP,
    UPDATES,
    ABOUT
}

@Composable
fun SettingsAssistantVoicesSheet(
    prefs: AppPreferences,
    previewVoiceController: VoiceTutorController,
    viewModel: SettingsViewModel,
    totalSessions: Int = 0,
    totalMessages: Long = 0L
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val deviceVoices = remember { previewVoiceController.availableSpanishVoiceOptions().take(8) }
    var voiceMatchStep by remember { mutableIntStateOf(if (prefs.heyNoviqHotwordEnabled) 3 else 0) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val hotwordMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.setHeyNoviqHotwordEnabled(true)
            if (voiceMatchStep == 0) voiceMatchStep = 1
        } else {
            viewModel.setHeyNoviqHotwordEnabled(false)
            viewModel.postNotice("Necesitamos acceso al micrófono para detectar \"Hey Noviq\" en segundo plano.")
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            viewModel.setWeeklyNotificationsEnabled(true)
            viewModel.sendWeeklySummaryTestNotification(totalSessions, totalMessages)
        } else {
            viewModel.setWeeklyNotificationsEnabled(false)
            viewModel.postNotice("Activa el permiso de notificaciones en Ajustes para recibir tu resumen semanal.")
        }
    }

    val voiceMatchPhrases = remember {
        listOf(
            "\"Hey Noviq, explícame paso a paso\"",
            "\"Hey Noviq, abre voz en vivo\"",
            "\"Hey Noviq, resume mi progreso\""
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Asistente, voces y control", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Text(
            text = "Modo de respuesta por defecto",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        AssistantEngineMode.entries.forEach { mode ->
            val isLockedGuestDeep = viewModel.isGuestMode && mode == AssistantEngineMode.DEEP_ARGON
            val selected = !isLockedGuestDeep && prefs.assistantEngineMode == mode
            val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setAssistantEngineMode(mode) }
                    .testTag("engine_mode_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mode.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                        Text(
                            text = if (isLockedGuestDeep) {
                                "Bloqueado en Modo Invitado · Inicia sesión con Google para activar el modo Profundo"
                            } else {
                                mode.subtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = fg.copy(alpha = 0.85f)
                        )
                    }
                    if (isLockedGuestDeep) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Requiere cuenta Google", tint = MaterialTheme.colorScheme.outline)
                    } else if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Sonido sutil de onda (gota)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Reproduce un toque suave al llegar respuestas en chat o voz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.responseRippleSoundEnabled,
                onCheckedChange = { viewModel.setResponseRippleSoundEnabled(it) },
                modifier = Modifier.testTag("ripple_sound_switch")
            )
        }

        Spacer(Modifier.height(4.dp))
        Text("Tipo de sonidos para la interfaz", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        com.example.data.repository.SoundPack.entries.forEach { pack ->
            val selected = prefs.soundPack == pack
            val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setSoundPack(pack)
                        uiScope.launch { com.example.core.audio.NoviqAudioFeedback.playGentleWaterDropChime(pack) }
                    }
                    .testTag("sound_pack_${pack.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                        Text(pack.subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Unified Google Gemini Voices Configuration (shared by Chat & Live 1)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "Voces originales de Google Gemini",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = "Se usan las mismas voces de Google Gemini tanto en el Chat como en Voz en vivo (Gemini Live 1). Toca una para escucharla.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        GeminiLiveVoice.entries.forEach { preset ->
            val selected = prefs.liveVoicePreset == preset
            val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setLiveVoicePreset(preset)
                        viewModel.setLiveVoiceName("")
                        previewVoiceController.setGeminiVoicePreset(preset, enabled = true)
                        previewVoiceController.setVoiceConfig(preset.defaultRate, preset.pitch, "")
                        previewVoiceController.speakSample("Hola, soy Noviq con la voz original ${preset.apiVoiceName} de Google Gemini. ¿Qué estudiamos hoy?")
                    }
                    .testTag("live_voice_preset_${preset.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
                    }
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                        contentDescription = "Probar voz Gemini ${preset.apiVoiceName}",
                        tint = if (selected) MaterialTheme.colorScheme.primary else fg
                    )
                }
            }
        }

        val liveVoiceScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = liveVoiceScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(liveVoiceScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = prefs.liveVoiceName.isBlank(),
                    onClick = {
                        viewModel.setLiveVoiceName("")
                        previewVoiceController.setGeminiVoicePreset(prefs.liveVoicePreset, enabled = true)
                        previewVoiceController.setVoiceConfig(prefs.liveVoiceSpeechRate, prefs.liveVoicePreset.pitch, "")
                        previewVoiceController.speakSample("Voz original ${prefs.liveVoicePreset.apiVoiceName} de Google Gemini lista en español.")
                    },
                    label = { Text("Original Gemini (${prefs.liveVoicePreset.apiVoiceName})", maxLines = 1, softWrap = false) }
                )
                deviceVoices.forEach { option ->
                    FilterChip(
                        selected = prefs.liveVoiceName == option.id,
                        onClick = {
                            viewModel.setLiveVoiceName(option.id)
                            previewVoiceController.setVoiceConfig(prefs.liveVoiceSpeechRate, prefs.liveVoicePreset.pitch, option.id)
                            previewVoiceController.speakSample("Hola, así suena la voz en vivo en español.")
                        },
                        label = { Text(option.displayLabel, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        Text("Velocidad de Voz en vivo: ${"%.2f".format(prefs.liveVoiceSpeechRate)}x", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = prefs.liveVoiceSpeechRate,
            onValueChange = { viewModel.setLiveVoiceSpeechRate(it) },
            valueRange = 0.8f..1.25f
        )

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
                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Subtítulos automáticos en vivo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Muestra lo que dices y lo que responde Noviq en subtítulos limpios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = prefs.liveCaptionsEnabled,
                onCheckedChange = { viewModel.setLiveCaptionsEnabled(it) },
                modifier = Modifier.testTag("live_captions_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Text("Respaldo local sin conexión (opcional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            text = "Solo se usa si no hay conexión a Google Gemini al leer respuestas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        VoiceProfile.entries.forEach { profileOption ->
            val selected = prefs.voiceProfile == profileOption
            val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = fg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setVoiceProfile(profileOption)
                        previewVoiceController.setVoiceConfig(profileOption.defaultRate, profileOption.pitch, prefs.voiceName)
                        previewVoiceController.speakSample("Hola, soy Noviq en chat con voz ${profileOption.label}. Vamos a estudiar paso a paso.")
                    }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profileOption.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
                        Text(profileOption.subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Probar voz", tint = fg)
                }
            }
        }

        val chatVoiceScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = chatVoiceScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(chatVoiceScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = prefs.voiceName.isBlank(),
                    onClick = {
                        viewModel.setVoiceName("")
                        previewVoiceController.setVoiceConfig(prefs.voiceSpeechRate, prefs.voiceProfile.pitch, "")
                        previewVoiceController.speakSample()
                    },
                    label = { Text("Automática (Mejor español)", maxLines = 1, softWrap = false) }
                )
                deviceVoices.forEach { option ->
                    FilterChip(
                        selected = prefs.voiceName == option.id,
                        onClick = {
                            viewModel.setVoiceName(option.id)
                            previewVoiceController.setVoiceConfig(prefs.voiceSpeechRate, prefs.voiceProfile.pitch, option.id)
                            previewVoiceController.speakSample()
                        },
                        label = { Text(option.displayLabel, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        Text("Velocidad de lectura del chat: ${"%.2f".format(prefs.voiceSpeechRate)}x", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = prefs.voiceSpeechRate,
            onValueChange = { viewModel.setVoiceSpeechRate(it) },
            valueRange = 0.8f..1.25f
        )
        Button(onClick = { previewVoiceController.speakSample() }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Probar voz del chat")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Weekly Learning Notifications
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "Notificaciones de progreso semanal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Resumen semanal de aprendizaje", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Recibe tu resumen semanal de respuestas, sesiones y constancia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.weeklyNotificationsEnabled && hasNotifPermission,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setWeeklyNotificationsEnabled(false)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setWeeklyNotificationsEnabled(true)
                    }
                },
                modifier = Modifier.testTag("weekly_notifications_switch")
            )
        }
        OutlinedButton(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.sendWeeklySummaryTestNotification(totalSessions, totalMessages)
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("send_weekly_summary_now_button")
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Enviar resumen semanal ahora")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Device Control Mode ("Hey Noviq" & Voice Match)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "Modo control \"Hey Noviq\" y Voice Match",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Voice Match «Hey Noviq» inteligente", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Solo se activa cuando hablas con el comando «Hey Noviq». Si no detecta ninguna voz se apaga automáticamente y no se ejecuta continuamente en segundo plano.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.heyNoviqHotwordEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setHeyNoviqHotwordEnabled(false)
                    } else if (!hasMicPermission) {
                        hotwordMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.setHeyNoviqHotwordEnabled(true)
                        if (voiceMatchStep == 0) voiceMatchStep = 1
                    }
                },
                modifier = Modifier.testTag("hey_noviq_hotword_switch")
            )
        }

        SoftReliefSurface(shape = RoundedCornerShape(16.dp), elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (voiceMatchStep >= 3) {
                        "Voice Match listo (3/3 frases calibradas)"
                    } else {
                        "Entrena tu voz (${voiceMatchStep}/3): ${voiceMatchPhrases[voiceMatchStep.coerceIn(0, 2)]}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { (voiceMatchStep.coerceIn(0, 3) / 3f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            voiceMatchStep = if (voiceMatchStep >= 3) 1 else voiceMatchStep + 1
                            if (voiceMatchStep >= 3) {
                                if (!hasMicPermission) {
                                    hotwordMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.setHeyNoviqHotwordEnabled(true)
                                    viewModel.postNotice("Voice Match de \"Hey Noviq\" calibrado correctamente.")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("voice_match_train_button")
                    ) {
                        Text(if (voiceMatchStep >= 3) "Recalibrar" else "Registrar frase")
                    }
                    Button(
                        onClick = {
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                                true
                            }.getOrElse { false }
                            if (!opened) {
                                viewModel.postNotice("Abre Ajustes del sistema -> Asistente digital para activar Voice Match.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("open_google_voice_settings_button")
                    ) {
                        Text("Asistente Google")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsLimitsSheet(todayUsage: DailyUsage) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Límites de uso unificados (1–100%)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(
            text = "Todas tus consultas (chat, voz e imágenes) comparten una barra general del 1 al 100% con una duración máxima de 6 horas por ciclo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        UnifiedQuotaPercentageBar(todayUsage = todayUsage)

        SoftReliefSurface(shape = RoundedCornerShape(16.dp), elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tiempos de recarga por modo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "• Modo Rápido (Chat y Voz): recarga en 1 hora con 15 minutos (-2% por turno).",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Modo Automático: espera 1 hora con 40 minutos (-3% por turno).",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Modo Profundo: espera 2 horas con 45 minutos (-5% por turno).",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        UsageProgressCard("Energía acumulada hoy (global)", todayUsage.dailyUsedPercent.toInt(), todayUsage.dailyLimitPercent.toInt())
        UsageProgressCard("Energía acumulada esta semana (global)", todayUsage.weeklyUsedPercent.toInt(), todayUsage.weeklyLimitPercent.toInt())
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsActivitySheet(
    sessionsState: UiState<List<StudySession>>,
    libraryCount: Int
) {
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val totalMsgs = sessions.sumOf { it.messageCount }
    val topSubject = sessions.groupingBy { SubjectArea.fromRaw(it.subject) }.eachCount().maxByOrNull { it.value }?.key

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Actividad de estudio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActivityStatTile("Conversaciones", "${sessions.size}", Modifier.weight(1f))
            ActivityStatTile("Mensajes", "$totalMsgs", Modifier.weight(1f))
            ActivityStatTile("Biblioteca", "$libraryCount", Modifier.weight(1f))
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
        sessions.take(5).forEach { session ->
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
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsLanguageProfileSheet(
    prefs: AppPreferences,
    initialName: String,
    initialGrade: String,
    initialSubject: SubjectArea,
    viewModel: SettingsViewModel
) {
    val haptics = LocalNoviqHaptics.current
    var displayName by remember(initialName) { mutableStateOf(initialName) }
    var grade by remember(initialGrade, prefs.studentGrade) {
        mutableStateOf(prefs.studentGrade.ifBlank { initialGrade })
    }
    var section by remember(prefs.studentSection) {
        mutableStateOf(prefs.studentSection.ifBlank { "A" })
    }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Idioma, materias y Pizarra", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Idioma de tutoría", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        val languages = StudyLanguage.entries
        val activeLangIdx = languages.indexOf(prefs.studyLanguage).coerceAtLeast(0)
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(4.dp)
        ) {
            val pillWidth = maxWidth / languages.size
            val targetOffset = pillWidth * activeLangIdx
            val slideOffset by androidx.compose.animation.core.animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (prefs.reduceMotion) tween(0) else spring(
                    dampingRatio = 0.72f,
                    stiffness = 340f
                ),
                label = "settings_lang_slide"
            )
            val deltaFraction = if (pillWidth.value > 0f && !prefs.reduceMotion) {
                (kotlin.math.abs(targetOffset.value - slideOffset.value) / pillWidth.value).coerceIn(0f, 1.2f)
            } else 0f
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                modifier = Modifier
                    .offset(x = slideOffset)
                    .width(pillWidth)
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = 1f + deltaFraction * 0.14f
                        scaleY = 1f - deltaFraction * 0.08f
                    }
            ) {}
            Row(modifier = Modifier.fillMaxWidth()) {
                languages.forEach { lang ->
                    val isSelected = prefs.studyLanguage == lang
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.tap()
                                viewModel.setStudyLanguage(lang)
                            }
                            .testTag("settings_lang_${lang.name.lowercase()}")
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("Materias de Pizarra y nivel de dominio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            text = "Elige tus materias STEM para Pizarra (Matemática, Biología, Química y Física). Su visibilidad se ajusta automáticamente según tu grado (en Pre/UNI se habilitan todas).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PizarraSubject.entries.forEach { pizarraSubj ->
                val active = pizarraSubj in prefs.pizarraSelectedSubjects
                FilterChip(
                    selected = active,
                    onClick = {
                        haptics.tap()
                        viewModel.togglePizarraSubject(pizarraSubj)
                    },
                    label = { Text(pizarraSubj.displayName, maxLines = 1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_pizarra_subject_${pizarraSubj.name.lowercase()}")
                )
            }
        }

        prefs.pizarraSelectedSubjects.sortedBy { it.ordinal }.forEach { pizarraSubj ->
            val currentMastery = prefs.masteryFor(pizarraSubj)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${pizarraSubj.displayName} · Nivel actual: ${currentMastery.label}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(pizarraSubj.primaryHex)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SubjectMasteryLevel.entries.forEach { level ->
                            FilterChip(
                                selected = currentMastery == level,
                                onClick = {
                                    haptics.tap()
                                    viewModel.setSubjectMastery(pizarraSubj, level)
                                },
                                label = { Text(level.label, maxLines = 1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_mastery_${pizarraSubj.name.lowercase()}_${level.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("Grado o nivel académico (CNEB Perú / UNI)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        val gradeScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = gradeScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(gradeScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.example.data.model.AcademicTrack.ALL_GRADE_OPTIONS.forEach { g ->
                    FilterChip(
                        selected = grade == g,
                        onClick = {
                            haptics.tap()
                            grade = g
                        },
                        label = {
                            Text(
                                text = if (com.example.data.model.AcademicTrack.isUniAdmission(g)) "$g · Catedrático" else g,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("A", "B", "C", "D", "E", "F").forEach { sec ->
                FilterChip(
                    selected = section.equals(sec, ignoreCase = true),
                    onClick = {
                        haptics.tap()
                        section = sec
                    },
                    label = { Text("Sección $sec") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }
        OutlinedTextField(
            value = section,
            onValueChange = { if (it.length <= 10) section = it },
            label = { Text("Sección personalizada") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        val subjectProfileScroll = rememberScrollState()
        HorizontalScrollFadeRow(
            scrollState = subjectProfileScroll,
            fadeColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(subjectProfileScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubjectArea.entries.forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = {
                            haptics.tap()
                            subject = s
                        },
                        label = { Text(s.shortName, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }
        Button(
            onClick = {
                haptics.confirm()
                viewModel.setStudentGradeAndSection(grade, section)
                viewModel.updateProfile(displayName, grade, subject)
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Guardar idioma, grado y perfil", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SettingsSourcesBillingSheet(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    val haptics = LocalNoviqHaptics.current
    val svgIconBg by animateColorAsState(
        targetValue = if (prefs.autoSvgEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = if (prefs.reduceMotion) tween(0) else tween(260),
        label = "auto_svg_icon_bg"
    )
    val svgIconTint by animateColorAsState(
        targetValue = if (prefs.autoSvgEnabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = if (prefs.reduceMotion) tween(0) else tween(260),
        label = "auto_svg_icon_tint"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SmoothStaggerReveal(delayMillis = 0, reduceMotion = prefs.reduceMotion) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Esquemas y fuentes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "Controla cómo Noviq crea esquemas vectoriales SVG y consulta fuentes web verificadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Auto-SVG toggle strictly limited to Matemática and Física
        SmoothStaggerReveal(delayMillis = 60, reduceMotion = prefs.reduceMotion) {
            SoftReliefSurface(
                shape = RoundedCornerShape(28.dp),
                elevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = svgIconBg,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = svgIconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Esquemas SVG automáticos",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Exclusivo para Matemática y Física. Deshabilitado automáticamente en Ciencia y Tecnología y Comunicación.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.autoSvgEnabled,
                            onCheckedChange = {
                                haptics.tap()
                                viewModel.setAutoSvgEnabled(it)
                            },
                            modifier = Modifier.testTag("settings_auto_svg_switch")
                        )
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Matemática" to true,
                            "Física" to true,
                            "Ciencia y Tec." to false,
                            "Comunicación" to false
                        ).forEach { (label, supported) ->
                            val chipActive = supported && prefs.autoSvgEnabled
                            val chipBg by animateColorAsState(
                                targetValue = when {
                                    chipActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                    supported -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
                                },
                                animationSpec = if (prefs.reduceMotion) tween(0) else tween(220),
                                label = "svg_subject_badge_$label"
                            )
                            Surface(
                                shape = CircleShape,
                                color = chipBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (chipActive) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (chipActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (supported) 0.8f else 0.55f)
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (supported) label else "$label · no",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (chipActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (chipActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (supported) 0.9f else 0.65f)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = prefs.autoSvgEnabled,
                        enter = fadeIn(tween(200)) + expandVertically(spring(dampingRatio = 0.82f)),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        Text(
                            text = "Cuando una explicación geométrica o física lo necesite, Noviq añadirá un esquema SVG interactivo con texto anti-superposición y zoom táctil.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Google web search preview card
        SmoothStaggerReveal(delayMillis = 120, reduceMotion = prefs.reduceMotion) {
            SoftReliefSurface(
                shape = RoundedCornerShape(28.dp),
                elevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Búsqueda web en Google con previsualización", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Conexión directa con la app de Google y Google Chrome para obtener imágenes de referencia, esquemas y enlaces directos a YouTube.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.showSourcesAndLinks,
                        onCheckedChange = {
                            haptics.tap()
                            viewModel.setShowSourcesAndLinks(it)
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsPrivacySheet(
    viewModel: SettingsViewModel,
    onDismissSheet: () -> Unit
) {
    var confirmClearHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Privacidad y seguridad", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "• Tu cuenta Google aísla tus conversaciones, apuntes y cupo de uso.\n• La cámara y el micrófono solo se activan cuando los presionas.\n• Las imágenes desde galería usan el selector seguro de Android sin permisos amplios.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { confirmClearHistory = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("clear_all_chats_button")
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Borrar todo el historial de chats")
        }
        Spacer(Modifier.height(16.dp))
    }

    NoviqAnimatedDialog(
        visible = confirmClearHistory,
        onDismissRequest = { confirmClearHistory = false },
        title = { Text("¿Borrar todo el historial?") },
        text = { Text("Se eliminarán todas tus conversaciones de estudio en Noviq. Tus apuntes de Biblioteca permanecerán intactos.") },
        confirmButton = {
            TextButton(onClick = {
                confirmClearHistory = false
                viewModel.clearAllChatHistory()
                onDismissSheet()
            }) {
                Text("Eliminar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmClearHistory = false }) { Text("Cancelar") }
        }
    )
}

@Composable
fun SettingsStorageSheet(
    storage: StorageUsageSummary,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Almacenamiento local", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        SoftReliefSurface(shape = RoundedCornerShape(18.dp), elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StorageRow("Total ocupado en dispositivo", storage.formattedTotal(), bold = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                StorageRow("Esquemas e imágenes guardadas", storage.formattedImages())
                StorageRow("Fondo personalizado", storage.formattedBackground())
                StorageRow("Caché temporal (cámara y red)", storage.formattedCache())
            }
        }
        OutlinedButton(
            onClick = { viewModel.clearCache() },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("clear_cache_button")
        ) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Limpiar caché temporal")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StorageRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun SettingsBackupSheet(
    prefs: AppPreferences,
    isBusy: Boolean,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var pendingDriveAction by remember { mutableStateOf<String?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingDriveAction
        pendingDriveAction = null
        val authRes = if (activity != null && activityResult.data != null) {
            runCatching {
                Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(activityResult.data)
            }.getOrNull()
        } else null
        val token = authRes?.accessToken
        if (!token.isNullOrBlank()) {
            if (action == "upload") viewModel.exportBackupToDrive(token)
            else if (action == "restore") viewModel.restoreBackupFromDrive(token)
        } else {
            viewModel.postNotice("No se obtuvo permiso de Almacenamiento en la nube de Google. Puedes usar el respaldo JSON local.")
        }
    }

    val createLocalJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportLocalBackup(uri)
    }

    val openLocalJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.restoreLocalBackup(uri)
    }

    fun launchDriveAction(mode: String) {
        if (activity == null) {
            viewModel.postNotice("Usa el respaldo local JSON desde esta vista.")
            return
        }
        pendingDriveAction = mode
        val authReq = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(BackupRepository.DRIVE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(authReq)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pi = result.pendingIntent
                    if (pi != null) {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    } else {
                        pendingDriveAction = null
                        viewModel.postNotice("No se pudo abrir la autorización del Almacenamiento en la nube de Google.")
                    }
                } else {
                    val token = result.accessToken
                    pendingDriveAction = null
                    if (!token.isNullOrBlank()) {
                        if (mode == "upload") viewModel.exportBackupToDrive(token)
                        else viewModel.restoreBackupFromDrive(token)
                    } else {
                        viewModel.postNotice("El almacenamiento en la nube de Google no devolvió token. Usa el respaldo JSON local.")
                    }
                }
            }
            .addOnFailureListener {
                pendingDriveAction = null
                viewModel.postNotice("La copia en la nube de Google requiere Play Services autorizado. Puedes usar el respaldo JSON local.")
            }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Respaldo y restauración", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "Guarda o restaura tus chats, apuntes de biblioteca, perfil y preferencias visuales en el Almacenamiento en la nube de Google (copia de seguridad de tu cuenta de Google) o en un archivo JSON local.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (prefs.lastBackupSummary.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Último respaldo: ${prefs.lastBackupSummary}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        if (isBusy) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Empaquetando y subiendo copia a la nube de Google...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text("Almacenamiento en la nube de Google", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        val isGuest = viewModel.userEmail.isNullOrBlank()
        if (isGuest) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "La copia y sincronización en la nube de Google es exclusiva para cuentas de Google. (Actualmente en modo invitado local)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Button(
            onClick = { launchDriveAction("upload") },
            enabled = !isBusy && !isGuest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("drive_backup_upload_button")
        ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Subir copia a la nube de Google")
        }
        OutlinedButton(
            onClick = { launchDriveAction("restore") },
            enabled = !isBusy && !isGuest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("drive_backup_restore_button")
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Restaurar desde la nube de Google")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("Archivo JSON local (sin conexión a la nube)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { createLocalJsonLauncher.launch(BackupRepository.BACKUP_FILENAME) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Exportar JSON")
            }
            OutlinedButton(
                onClick = { openLocalJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Importar JSON")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsUpdatesSheet(
    prefs: AppPreferences,
    updateState: UpdateCheckResult,
    viewModel: SettingsViewModel
) {
    val uriHandler = LocalUriHandler.current
    val reduceMotion = prefs.reduceMotion

    val releaseHighlights = remember {
        listOf(
            "Guías visuales Nano Banana 2 Lite" to "Noviq genera automáticamente esquemas claros encima de explicaciones complejas de Química, Biología, Física y Matemática.",
            "Tonos modernizados + Google Pixel" to "Nueva biblioteca con 14 tonos cristalinos y marimbas Pixel sin modificar tu pista estrella Over The Horizon.",
            "Modo Ultra Oscuro OLED y 13 íconos" to "Fondo negro puro para pantallas AMOLED/OLED, ícono Simple 3D sombreado y temas festivos automáticos.",
            "Voz en vivo instantánea y subtítulos" to "Respuesta más rápida con interrupción fluida y subtítulos animados estilo video en la parte inferior.",
            "Buscador inteligente en historial y cupos" to "Encuentra cualquier sesión al instante desde el cajón lateral e indicador compacto con barra de llenado."
        )
    }

    val heroSweep = if (reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "updates_hero_sweep")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(4600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_sweep_phase"
        )
        anim
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Actualizaciones y Novedades",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.Start)
        )

        // Hero Banner v17.6.5 with animated orbital geometric artwork
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.42f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("updates_onyx_hero_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF090D18),
                                Color(0xFF151C36),
                                Color(0xFF1E293B)
                            ),
                            start = Offset(heroSweep * 240f, 0f),
                            end = Offset(720f + heroSweep * 240f, 360f)
                        )
                    )
            ) {
                UpdatesOrbitalArtwork(
                    phase = heroSweep,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            NoviqLogoBadge(
                                variant = VisualVariant.SOFT_AURORA,
                                iconStyle = IconMonochromeStyle.CENIT_DARK,
                                isSelected = updateState is UpdateCheckResult.Checking || updateState is UpdateCheckResult.UpdateAvailable,
                                reduceMotion = reduceMotion,
                                size = 46.dp,
                                cornerRadius = 14.dp
                            )
                            Column {
                                Text(
                                    text = "Noviq v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Edición educativa Android 11+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA5B4FC)
                                )
                            }
                        }

                        val statusChipText = when (updateState) {
                            UpdateCheckResult.Checking -> "Buscando…"
                            is UpdateCheckResult.UpToDate -> "Actualizado"
                            is UpdateCheckResult.UpdateAvailable -> "Nueva versión"
                            else -> "v${BuildConfig.VERSION_NAME}"
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when (updateState) {
                                is UpdateCheckResult.UpdateAvailable -> Color(0xFF4F46E5)
                                is UpdateCheckResult.UpToDate -> Color(0xFF065F46)
                                else -> Color(0xFF312E81).copy(alpha = 0.85f)
                            },
                            border = BorderStroke(0.75.dp, Color(0xFF818CF8).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = statusChipText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = "Guías visuales automáticas, tonos Pixel, modo Ultra Oscuro OLED, animaciones suaves y estudio integral para secundaria.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }

        // Fluid Animated Update Status & Release Theme Showcase
        AnimatedContent(
            targetState = updateState,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(300)) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    )) togetherWith fadeOut(tween(180))
                }
            },
            label = "update_state_animated_panel",
            modifier = Modifier.fillMaxWidth()
        ) { state ->
            when (state) {
                UpdateCheckResult.Idle -> Unit

                UpdateCheckResult.Checking -> {
                    UpdateCheckingRadarCard(reduceMotion = reduceMotion)
                }

                is UpdateCheckResult.UpToDate -> {
                    UpdateUpToDateCard(
                        versionName = state.currentVersionName,
                        reduceMotion = reduceMotion
                    )
                }

                is UpdateCheckResult.UpdateAvailable -> {
                    UpdateAvailableThemedCard(
                        update = state,
                        reduceMotion = reduceMotion,
                        onDownload = {
                            runCatching { uriHandler.openUri(state.downloadUrl) }
                        },
                        onOpenWeb = {
                            runCatching { uriHandler.openUri(AppPreferences.DEFAULT_EXTERNAL_WEB_URL) }
                        }
                    )
                }

                is UpdateCheckResult.Failed -> {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_status_failed")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.checkForUpdates() },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reintentar")
                                }
                                TextButton(onClick = { runCatching { uriHandler.openUri(state.fallbackWebUrl) } }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Página Web oficial")
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.checkForUpdates() },
            enabled = updateState !is UpdateCheckResult.Checking,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("check_updates_button")
        ) {
            if (updateState is UpdateCheckResult.Checking) {
                NoviqFluidLoader(
                    reduceMotion = reduceMotion,
                    size = 18.dp
                )
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (updateState is UpdateCheckResult.Checking) {
                    "Verificando paquetes…"
                } else {
                    "Buscar actualización ahora"
                },
                fontWeight = FontWeight.SemiBold
            )
        }

        // Release Highlights Card
        SoftReliefSurface(
            shape = RoundedCornerShape(18.dp),
            elevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Novedades de esta versión",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                releaseHighlights.forEach { (title, desc) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Fixed non-editable Official Website Card (no GitHub repo editor, no QR code)
        SoftReliefSurface(
            shape = RoundedCornerShape(18.dp),
            elevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                    runCatching { uriHandler.openUri(AppPreferences.DEFAULT_EXTERNAL_WEB_URL) }
                }
                .testTag("official_web_link_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Página Web: ${AppPreferences.DEFAULT_EXTERNAL_WEB_URL}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Toca para abrir el sitio oficial de Noviq y consultar novedades.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Abrir página web oficial",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun UpdateCheckingRadarCard(reduceMotion: Boolean) {
    val angle = if (reduceMotion) {
        45f
    } else {
        val transition = rememberInfiniteTransition(label = "update_radar_spin")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "radar_angle"
        )
        value
    }
    val pulse = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "update_radar_pulse")
        val value by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "radar_pulse"
        )
        value
    }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    SoftReliefSurface(
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_status_checking")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp)
                ) {
                    Canvas(modifier = Modifier.size(48.dp)) {
                        val r = size.minDimension / 2f
                        drawCircle(
                            color = primary.copy(alpha = 0.16f + pulse * 0.14f),
                            radius = r * (0.68f + pulse * 0.24f)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(Color.Transparent, primary, tertiary, Color.Transparent)
                            ),
                            startAngle = angle,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buscando paquetes nuevos…",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Comprobando lanzamientos y manifiestos de versión de Noviq",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ExpressiveWavyLinearProgressBar(
                progress = 0.72f,
                animateWave = true,
                reduceMotion = reduceMotion,
                height = 12.dp
            )
        }
    }
}

@Composable
private fun UpdateUpToDateCard(
    versionName: String,
    reduceMotion: Boolean
) {
    val glow = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "uptodate_glow")
        val value by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "uptodate_glow_alpha"
        )
        value
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f + glow * 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_status_uptodate")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Actualizado",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Tu Noviq está actualizado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Versión instalada: v$versionName · No hay actualizaciones ni nuevos paquetes publicados por ahora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateAvailableThemedCard(
    update: UpdateCheckResult.UpdateAvailable,
    reduceMotion: Boolean,
    onDownload: () -> Unit,
    onOpenWeb: () -> Unit
) {
    val sweep = if (reduceMotion) {
        0.4f
    } else {
        val transition = rememberInfiniteTransition(label = "new_update_shimmer")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "new_update_sweep"
        )
        value
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFC084FC)),
                start = Offset(sweep * 200f, 0f),
                end = Offset(480f + sweep * 200f, 260f)
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_available_themed_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF1E1B4B),
                            Color(0xFF312E81)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF38BDF8).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "¡Nueva actualización de Noviq!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (update.releaseTitle.isNotBlank()) {
                            Text(
                                text = update.releaseTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF93C5FD),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(14.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF4F46E5)
                            ) {
                                Text(
                                    text = update.latestVersionName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (update.publishedDateLabel.isNotBlank() || update.packageSizeLabel.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("update_metadata_chips")
                    ) {
                        if (update.publishedDateLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.75.dp, Color(0xFF818CF8).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Publicado: ${update.publishedDateLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE2E8F0),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (update.packageSizeLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF38BDF8).copy(alpha = 0.18f),
                                border = BorderStroke(0.75.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Tamaño APK: ${update.packageSizeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFBAE6FD),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (update.highlights.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Lo nuevo en este lanzamiento",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA5B4FC)
                        )
                        update.highlights.forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.padding(top = 2.dp).size(14.dp)
                                )
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                } else if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDownload,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF38BDF8),
                            contentColor = Color(0xFF061224)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("download_new_update_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Descargar e instalar", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenWeb,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Ver detalles en web", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatesOrbitalArtwork(
    phase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val angleRad = phase * 2f * PI.toFloat()
        val cx = w * 0.86f
        val cy = h * 0.36f
        val orbitR = minOf(w, h) * 0.38f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.22f),
                    Color(0xFF818CF8).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = orbitR * 1.45f
            ),
            center = Offset(cx, cy),
            radius = orbitR * 1.45f
        )

        drawCircle(
            color = Color(0xFF818CF8).copy(alpha = 0.24f),
            radius = orbitR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.20f),
            radius = orbitR * 0.64f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.1.dp.toPx())
        )

        val orbX = cx + cos(angleRad) * orbitR
        val orbY = cy + sin(angleRad) * orbitR
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.82f),
            radius = 4.dp.toPx(),
            center = Offset(orbX, orbY)
        )
        val orb2X = cx + cos(-angleRad * 1.4f) * (orbitR * 0.64f)
        val orb2Y = cy + sin(-angleRad * 1.4f) * (orbitR * 0.64f)
        drawCircle(
            color = Color(0xFFC084FC).copy(alpha = 0.78f),
            radius = 3.2.dp.toPx(),
            center = Offset(orb2X, orb2Y)
        )
    }
}

private data class NoviqTeamMember(
    val name: String,
    val role: String,
    val photoResId: Int? = null
)

@Composable
fun SettingsAboutSheet(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    var creditsInput by remember(prefs.developerCredits) { mutableStateOf(prefs.developerCredits) }
    val teamMembers = remember {
        listOf(
            NoviqTeamMember("BNT X", "Desarrollador principal", R.drawable.dev_bnt_x),
            NoviqTeamMember("Apple 2", "Asistente de desarrollo", R.drawable.dev_apple_2),
            NoviqTeamMember("FranuRJ", "Verificador", R.drawable.dev_franu_rj),
            NoviqTeamMember("CarolMA", "Colaboradora", null),
            NoviqTeamMember("Gelin", "Colaborador", null)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Acerca de Noviq", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        GitHubLogoMark(
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "GitHub",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        SoftReliefSurface(shape = RoundedCornerShape(18.dp), elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Noviq · Versión ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tutor educativo diseñado para apoyar a estudiantes de secundaria paso a paso en Matemática, Física, Ciencia y Tecnología, y Comunicación, priorizando la comprensión y el razonamiento guiado.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Tecnología de Google · Búsqueda visual en Google / Chrome, videos en YouTube e infraestructura compatible con GitHub.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        SoftReliefSurface(
            shape = RoundedCornerShape(18.dp),
            elevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_team_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Equipo detrás de Noviq",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                teamMembers.forEach { member ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (member.photoResId != null) {
                            Image(
                                painter = painterResource(id = member.photoResId),
                                contentDescription = "Foto de ${member.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Avatar genérico de ${member.name}",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = member.role,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsGroupCard(
    title: String,
    subtitle: String? = null,
    delayMillis: Int = 0,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    SmoothStaggerReveal(
        delayMillis = delayMillis,
        reduceMotion = reduceMotion,
        modifier = Modifier.fillMaxWidth()
    ) {
        SoftReliefSurface(
            shape = RoundedCornerShape(28.dp),
            elevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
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
}

@Composable
fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    reduceMotion: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .noviqTactileClickable(reduceMotion = reduceMotion, pressedScale = 0.975f, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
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
private fun UsageProgressCard(title: String, used: Int, limit: Int) {
    val ratio = (used.toFloat() / limit.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    SoftReliefSurface(shape = RoundedCornerShape(16.dp), elevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text("$used / $limit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun ActivityStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    SoftReliefSurface(shape = RoundedCornerShape(16.dp), elevation = 2.dp, modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
