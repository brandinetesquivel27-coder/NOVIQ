package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.repository.AppPreferences
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.BackupRepository
import com.example.data.repository.StorageUsageSummary
import com.example.data.repository.StudyLanguage
import com.example.data.repository.UpdateCheckResult
import com.example.data.repository.VoiceProfile
import com.example.ui.components.GeminiAttributionPill
import com.example.ui.components.QrCodeCard
import com.example.ui.components.SoftReliefSurface
import com.example.ui.viewmodel.SettingsViewModel
import com.example.voice.VoiceTutorController
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope

enum class SettingsSheetType {
    APPEARANCE,
    ASSISTANT_VOICES,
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
    viewModel: SettingsViewModel
) {
    val deviceVoices = remember { previewVoiceController.availableSpanishVoiceOptions().take(8) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Asistente, motor y voces", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Text(
            text = "Modo de respuesta por defecto",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        AssistantEngineMode.entries.forEach { mode ->
            val selected = prefs.assistantEngineMode == mode
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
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
                        Text(mode.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    if (selected) {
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Text("Voces en español", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        VoiceProfile.entries.forEach { profileOption ->
            val selected = prefs.voiceProfile == profileOption
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.setVoiceProfile(profileOption)
                        previewVoiceController.setVoiceConfig(profileOption.defaultRate, profileOption.pitch, prefs.voiceName)
                        previewVoiceController.speakSample("Hola, soy Noviq con voz ${profileOption.label}. Vamos a estudiar paso a paso.")
                    }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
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

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = prefs.voiceName.isBlank(),
                onClick = {
                    viewModel.setVoiceName("")
                    previewVoiceController.setVoiceConfig(prefs.voiceSpeechRate, prefs.voiceProfile.pitch, "")
                    previewVoiceController.speakSample()
                },
                label = { Text("Automática (Mejor español)") }
            )
            deviceVoices.forEach { option ->
                FilterChip(
                    selected = prefs.voiceName == option.id,
                    onClick = {
                        viewModel.setVoiceName(option.id)
                        previewVoiceController.setVoiceConfig(prefs.voiceSpeechRate, prefs.voiceProfile.pitch, option.id)
                        previewVoiceController.speakSample()
                    },
                    label = { Text(option.displayLabel) }
                )
            }
        }

        Text("Velocidad de lectura: ${"%.2f".format(prefs.voiceSpeechRate)}x", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = prefs.voiceSpeechRate,
            onValueChange = { viewModel.setVoiceSpeechRate(it) },
            valueRange = 0.8f..1.25f
        )
        Button(onClick = { previewVoiceController.speakSample() }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Probar voz en español")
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
        Text("Límites recargables y Gemini", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "Noviq administra tus cupos cada 5 horas, por día y por semana para mantener estabilidad gratuita.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SoftReliefSurface(shape = RoundedCornerShape(16.dp), elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                    text = "Capacidades activas: Gemini 3.5 Flash-Lite (rápido predeterminado), Gemini 3.8 Flash (cámara/texto) y Gemini 4 Argon (razonamiento profundo).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        UsageProgressCard("Ventana 5 h · Chat y esquemas", todayUsage.windowTextUsed.toInt(), todayUsage.windowTextLimit.toInt())
        UsageProgressCard("Ventana 5 h · Voz en vivo", todayUsage.windowVoiceUsed.toInt(), todayUsage.windowVoiceLimit.toInt())
        UsageProgressCard("Cupo diario · Chat", todayUsage.textMessagesUsed.toInt(), todayUsage.dailyTextLimit.toInt())
        UsageProgressCard("Cupo diario · Voz", todayUsage.voiceTurnsUsed.toInt(), todayUsage.dailyVoiceLimit.toInt())
        UsageProgressCard("Cupo semanal · Chat", todayUsage.weeklyTextUsed.toInt(), todayUsage.weeklyTextLimit.toInt())
        UsageProgressCard("Cupo semanal · Voz", todayUsage.weeklyVoiceUsed.toInt(), todayUsage.weeklyVoiceLimit.toInt())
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

@Composable
fun SettingsLanguageProfileSheet(
    prefs: AppPreferences,
    initialName: String,
    initialGrade: String,
    initialSubject: SubjectArea,
    viewModel: SettingsViewModel
) {
    var displayName by remember(initialName) { mutableStateOf(initialName) }
    var grade by remember(initialGrade) { mutableStateOf(initialGrade) }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Idioma y perfil escolar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Idioma de tutoría", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        StudyLanguage.entries.forEach { lang ->
            FilterChip(
                selected = prefs.studyLanguage == lang,
                onClick = { viewModel.setStudyLanguage(lang) },
                label = { Text(lang.label) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("Datos del estudiante", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1° Secundaria", "2° Secundaria", "3° Secundaria", "4° Secundaria", "5° Secundaria").forEach { g ->
                FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubjectArea.entries.forEach { s ->
                FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.shortName) })
            }
        }
        Button(
            onClick = { viewModel.updateProfile(displayName, grade, subject) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Guardar idioma y perfil")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsSourcesBillingSheet(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Esquemas y fuentes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Fuentes y conceptos interactivos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Incluye enlaces tocables en conceptos clave y sección de fuentes al final.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.showSourcesAndLinks,
                onCheckedChange = { viewModel.setShowSourcesAndLinks(it) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Habilitar creación con IA (Blaze)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Actívalo solo si tu proyecto Firebase ya tiene facturación Blaze con método de pago. De lo contrario usa la búsqueda gratuita en la web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.aiBillingActive,
                onCheckedChange = { viewModel.setAiBillingActive(it) },
                modifier = Modifier.testTag("ai_billing_switch")
            )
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

    if (confirmClearHistory) {
        AlertDialog(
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
            viewModel.postNotice("No se obtuvo permiso de Google Drive. Puedes usar el respaldo JSON local.")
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
                        viewModel.postNotice("No se pudo abrir la autorización de Google Drive.")
                    }
                } else {
                    val token = result.accessToken
                    pendingDriveAction = null
                    if (!token.isNullOrBlank()) {
                        if (mode == "upload") viewModel.exportBackupToDrive(token)
                        else viewModel.restoreBackupFromDrive(token)
                    } else {
                        viewModel.postNotice("Google Drive no devolvió token. Usa el respaldo JSON local.")
                    }
                }
            }
            .addOnFailureListener {
                pendingDriveAction = null
                viewModel.postNotice("Google Drive requiere Play Services autorizado. Puedes usar el respaldo JSON local.")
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
            text = "Guarda o restaura tus chats, apuntes de biblioteca, perfil y preferencias visuales en tu Google Drive (appDataFolder) o en un archivo JSON.",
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
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Text("Google Drive del estudiante", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Button(
            onClick = { launchDriveAction("upload") },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("drive_backup_upload_button")
        ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Subir copia a Google Drive")
        }
        OutlinedButton(
            onClick = { launchDriveAction("restore") },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("drive_backup_restore_button")
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Restaurar desde Google Drive")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Text("Archivo JSON local (sin conexión a Drive)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var webUrlInput by remember(prefs.externalWebUrl) { mutableStateOf(prefs.externalWebUrl) }
    var copiedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Actualizaciones · Noviq v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        Button(
            onClick = { viewModel.checkForUpdates() },
            enabled = updateState !is UpdateCheckResult.Checking,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("check_updates_button")
        ) {
            if (updateState is UpdateCheckResult.Checking) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("Buscar actualización ahora")
        }

        when (updateState) {
            UpdateCheckResult.Idle, UpdateCheckResult.Checking -> Unit
            is UpdateCheckResult.UpToDate -> {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tienes la última versión instalada (v${updateState.currentVersionName}).",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            is UpdateCheckResult.UpdateAvailable -> {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Nueva versión disponible: ${updateState.latestVersionName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (updateState.releaseNotes.isNotBlank()) {
                            Text(updateState.releaseNotes, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { runCatching { uriHandler.openUri(updateState.downloadUrl) } }) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Descargar APK oficial")
                        }
                    }
                }
            }
            is UpdateCheckResult.Failed -> {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(updateState.message, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { runCatching { uriHandler.openUri(updateState.fallbackWebUrl) } }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Abrir web oficial de Noviq")
                        }
                    }
                }
            }
        }

        QrCodeCard(url = prefs.externalWebUrl)

        OutlinedTextField(
            value = webUrlInput,
            onValueChange = { webUrlInput = it },
            label = { Text("URL de la web oficial") },
            leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(prefs.externalWebUrl))
                    copiedNotice = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (copiedNotice) "Copiado" else "Copiar URL")
            }
            Button(
                onClick = { viewModel.setExternalWebUrl(webUrlInput) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Actualizar QR")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsAboutSheet(
    prefs: AppPreferences,
    viewModel: SettingsViewModel
) {
    var creditsInput by remember(prefs.developerCredits) { mutableStateOf(prefs.developerCredits) }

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
            GeminiAttributionPill()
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
                    text = "Motor de IA: Powered by Google Gemini · Esquemas web con fuentes abiertas verificadas.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
        OutlinedTextField(
            value = creditsInput,
            onValueChange = { creditsInput = it },
            label = { Text("Créditos del desarrollador / equipo") },
            placeholder = { Text("Ej. Desarrollado por tu nombre o equipo escolar") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("developer_credits_field")
        )
        Button(
            onClick = { viewModel.setDeveloperCredits(creditsInput) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_developer_credits_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Guardar créditos")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SettingsGroupCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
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

@Composable
fun SettingsMenuRow(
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
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
