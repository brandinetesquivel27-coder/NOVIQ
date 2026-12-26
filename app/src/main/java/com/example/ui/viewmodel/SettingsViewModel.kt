package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.calendar.SpecialCalendarEventManager
import com.example.core.icons.LauncherIconManager
import com.example.core.notifications.StudyNotificationManager
import com.example.voice.HeyNoviqWakeService
import com.example.data.model.PizarraSubject
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectMasteryLevel
import com.example.data.model.UserProfile
import com.example.data.repository.AnimationSpeed
import com.example.data.repository.AppPreferences
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.BackupRepository
import com.example.data.repository.DownloadableFontPack
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.GlassmorphismPreset
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.LanguageBackdropStyle
import com.example.data.repository.MathBackdropStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ScienceBackdropStyle
import com.example.data.repository.StorageUsageSummary
import com.example.data.repository.StudyLanguage
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.ThemeMode
import com.example.data.repository.UpdateCheckRepository
import com.example.data.repository.UpdateCheckResult
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
import com.example.data.repository.WallpaperPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: PreferencesRepository,
    private val sessionRepository: StudySessionRepository,
    private val backupRepository: BackupRepository,
    private val updateCheckRepository: UpdateCheckRepository,
    private val fontDownloadManager: FontDownloadManager,
    private val currentUserId: String,
    val userEmail: String?
) : ViewModel() {

    val isGuestMode: Boolean
        get() = currentUserId == "guest_local_user"

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    val userProfile: StateFlow<UserProfile?> = sessionRepository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    private val _saveMessage = MutableStateFlow<String?>(null)
    val saveMessage: StateFlow<String?> = _saveMessage.asStateFlow()

    private val _storageSummary = MutableStateFlow(StorageUsageSummary())
    val storageSummary: StateFlow<StorageUsageSummary> = _storageSummary.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateCheckState: StateFlow<UpdateCheckResult> = _updateCheckState.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _downloadedFontPacks = MutableStateFlow(fontDownloadManager.downloadedPackIds())
    val downloadedFontPacks: StateFlow<Set<String>> = _downloadedFontPacks.asStateFlow()

    private val _downloadingFontPackId = MutableStateFlow<String?>(null)
    val downloadingFontPackId: StateFlow<String?> = _downloadingFontPackId.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageSummary.value = preferencesRepository.calculateStorageUsage()
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            _storageSummary.value = preferencesRepository.clearTemporaryCache()
            _saveMessage.value = "Caché temporal liberada."
        }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch {
            val result = sessionRepository.clearAllSessions(currentUserId)
            _saveMessage.value = result.fold(
                onSuccess = { count ->
                    if (count == 0) "Tu historial ya estaba limpio."
                    else "Se eliminaron $count conversaciones."
                },
                onFailure = { "No se pudo borrar el historial. Intenta nuevamente." }
            )
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _updateCheckState.value = UpdateCheckResult.Checking
            val startedAt = System.currentTimeMillis()
            val prefs = preferences.value
            val result = updateCheckRepository.checkForUpdates(
                baseWebUrl = prefs.externalWebUrl,
                githubRepo = prefs.githubRepo
            )
            val elapsed = System.currentTimeMillis() - startedAt
            val remaining = 700L - elapsed
            if (remaining > 0L) {
                kotlinx.coroutines.delay(remaining)
            }
            _updateCheckState.value = result
        }
    }

    fun resetUpdateCheck() {
        _updateCheckState.value = UpdateCheckResult.Idle
    }

    fun exportBackupToDrive(accessToken: String) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = backupRepository.uploadToGoogleDrive(accessToken, currentUserId, userEmail)
            _saveMessage.value = result.fold(
                onSuccess = { stats ->
                    "Copia subida al almacenamiento en la nube de Google (${stats.sessionsCount} chats, ${stats.libraryCount} apuntes)."
                },
                onFailure = { err ->
                    err.localizedMessage ?: "No se pudo subir la copia al almacenamiento en la nube de Google."
                }
            )
            _isBackupBusy.value = false
        }
    }

    fun restoreBackupFromDrive(accessToken: String) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = backupRepository.downloadAndRestoreFromDrive(accessToken, currentUserId)
            _saveMessage.value = result.fold(
                onSuccess = { stats ->
                    "Copia restaurada desde el almacenamiento en la nube de Google (${stats.sessionsCount} chats, ${stats.libraryCount} apuntes)."
                },
                onFailure = { err ->
                    err.localizedMessage ?: "No se pudo restaurar desde el almacenamiento en la nube de Google."
                }
            )
            _isBackupBusy.value = false
        }
    }

    fun exportLocalBackup(uri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val built = backupRepository.buildBackupJson(currentUserId, userEmail)
            if (built.isFailure) {
                _saveMessage.value = built.exceptionOrNull()?.localizedMessage ?: "Error al preparar copia."
                _isBackupBusy.value = false
                return@launch
            }
            val (json, stats) = built.getOrThrow()
            val writeRes = backupRepository.writeLocalBackupUri(uri, json)
            _saveMessage.value = writeRes.fold(
                onSuccess = {
                    preferencesRepository.setLastBackupSummary(
                        "Archivo local (${stats.timestampLabel}): ${stats.sessionsCount} chats, ${stats.libraryCount} apuntes"
                    )
                    "Copia guardada localmente (${stats.sessionsCount} chats, ${stats.libraryCount} apuntes)."
                },
                onFailure = { err ->
                    err.localizedMessage ?: "No se pudo escribir el archivo local."
                }
            )
            _isBackupBusy.value = false
        }
    }

    fun restoreLocalBackup(uri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val readRes = backupRepository.readLocalBackupUri(uri)
            if (readRes.isFailure) {
                _saveMessage.value = readRes.exceptionOrNull()?.localizedMessage ?: "No se pudo leer el archivo."
                _isBackupBusy.value = false
                return@launch
            }
            val restoreRes = backupRepository.restoreFromJson(currentUserId, readRes.getOrThrow())
            _saveMessage.value = restoreRes.fold(
                onSuccess = { stats ->
                    "Copia local restaurada (${stats.sessionsCount} chats, ${stats.libraryCount} apuntes)."
                },
                onFailure = { err ->
                    err.localizedMessage ?: "Archivo de copia inválido."
                }
            )
            _isBackupBusy.value = false
        }
    }

    fun postNotice(message: String) {
        _saveMessage.value = message
    }

    fun setThemeMode(mode: ThemeMode) {
        val activeEvent = SpecialCalendarEventManager.activeEventToday()
        if (activeEvent != null) {
            _saveMessage.value = "Tema e ícono bloqueados hoy automáticamente por: ${activeEvent.title}."
            return
        }
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        val activeEvent = SpecialCalendarEventManager.activeEventToday()
        if (activeEvent != null) {
            _saveMessage.value = "Colores automáticos bloqueados hoy por: ${activeEvent.title}."
            return
        }
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setVisualVariant(variant: VisualVariant) {
        val activeEvent = SpecialCalendarEventManager.activeEventToday()
        if (activeEvent != null) {
            _saveMessage.value = "Paleta bloqueada hoy automáticamente por: ${activeEvent.title}."
            return
        }
        viewModelScope.launch { preferencesRepository.setVisualVariant(variant) }
    }

    fun setIconStyle(style: IconMonochromeStyle) {
        val activeEvent = SpecialCalendarEventManager.activeEventToday()
        if (activeEvent != null) {
            _saveMessage.value = "Ícono bloqueado hoy automáticamente por: ${activeEvent.title}."
            return
        }
        viewModelScope.launch {
            preferencesRepository.setIconStyle(style)
            val changed = LauncherIconManager.applyIconStyle(appContext, style, activeEvent = null)
            _saveMessage.value = if (changed) {
                "Ícono '${style.label}' aplicado en la app y en el launcher."
            } else {
                "Estilo de ícono '${style.label}' actualizado."
            }
        }
    }

    fun setBackgroundStyle(style: BackgroundStyle) {
        viewModelScope.launch { preferencesRepository.setBackgroundStyle(style) }
    }

    fun setSoundPack(pack: com.example.data.repository.SoundPack) {
        viewModelScope.launch { preferencesRepository.setSoundPack(pack) }
    }

    fun setWallpaperPreset(preset: WallpaperPreset) {
        viewModelScope.launch {
            preferencesRepository.setWallpaperPreset(preset)
            _saveMessage.value = "Fondo '${preset.label}' aplicado."
        }
    }

    fun setGlassmorphismPreset(preset: GlassmorphismPreset) {
        viewModelScope.launch {
            preferencesRepository.setGlassmorphismPreset(preset)
            _saveMessage.value = "Fondo glassmorphism '${preset.label}' aplicado."
        }
    }

    fun setMathBackdropStyle(style: MathBackdropStyle) {
        viewModelScope.launch {
            preferencesRepository.setMathBackdropStyle(style)
            _saveMessage.value = "Fondo de Matemática '${style.label}' aplicado."
        }
    }

    fun setScienceBackdropStyle(style: ScienceBackdropStyle) {
        viewModelScope.launch {
            preferencesRepository.setScienceBackdropStyle(style)
            _saveMessage.value = "Fondo de Ciencias '${style.label}' aplicado."
        }
    }

    fun setLanguageBackdropStyle(style: LanguageBackdropStyle) {
        viewModelScope.launch {
            preferencesRepository.setLanguageBackdropStyle(style)
            _saveMessage.value = "Fondo de Lenguaje '${style.label}' aplicado."
        }
    }

    fun setCustomImageGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCustomImageGlassEnabled(enabled)
            _saveMessage.value = if (enabled) {
                "Efecto glassmorphism activado en tu foto personalizada."
            } else {
                "Efecto glassmorphism desactivado en tu foto personalizada."
            }
        }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLiquidGlassEnabled(enabled)
            _saveMessage.value = if (enabled) {
                "Estilo Liquid Glass activado en toda la interfaz y ajustes."
            } else {
                "Estilo Material 3 Expressive activado."
            }
        }
    }

    fun setLiquidGlassBlur(intensity: Float) {
        viewModelScope.launch { preferencesRepository.setLiquidGlassBlur(intensity) }
    }

    fun setAnimatedTextEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAnimatedTextEnabled(enabled)
            _saveMessage.value = if (enabled) {
                "Texto animado activado en respuestas, saludos y títulos."
            } else {
                "Texto animado desactivado."
            }
        }
    }

    fun setMotionLevel(level: MotionLevel) {
        viewModelScope.launch { preferencesRepository.setMotionLevel(level) }
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        viewModelScope.launch { preferencesRepository.setAnimationSpeed(speed) }
    }

    fun setAssistantEngineMode(mode: AssistantEngineMode) {
        if (isGuestMode && mode == AssistantEngineMode.DEEP_ARGON) {
            _saveMessage.value = "El modo Profundo requiere iniciar sesión con Google."
            return
        }
        viewModelScope.launch { preferencesRepository.setAssistantEngineMode(mode) }
    }

    fun setStudyLanguage(language: StudyLanguage) {
        viewModelScope.launch { preferencesRepository.setStudyLanguage(language) }
    }

    fun setStudentGradeAndSection(grade: String, section: String) {
        viewModelScope.launch {
            preferencesRepository.setStudentGradeAndSection(grade, section)
            _saveMessage.value = "Grado y sección actualizados ($grade · $section)."
        }
    }

    fun togglePizarraSubject(subject: PizarraSubject) {
        viewModelScope.launch {
            val current = preferences.value.pizarraSelectedSubjects
            val next = if (subject in current) {
                if (current.size <= 1) {
                    _saveMessage.value = "Mantén al menos 1 materia activa en Pizarra."
                    return@launch
                }
                current - subject
            } else {
                current + subject
            }
            preferencesRepository.setPizarraSelectedSubjects(next)
        }
    }

    fun setSubjectMastery(subject: PizarraSubject, level: SubjectMasteryLevel) {
        viewModelScope.launch {
            preferencesRepository.setSubjectMastery(subject, level)
        }
    }

    fun setShowSourcesAndLinks(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowSourcesAndLinks(enabled) }
    }

    fun setAutoSvgEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSvgEnabled(enabled)
            _saveMessage.value = if (enabled) {
                "Esquemas SVG activados para Matemática, Física, Química y Biología."
            } else {
                "Esquemas SVG automáticos desactivados."
            }
        }
    }

    fun setResponseRippleSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setResponseRippleSoundEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setFontStyleId(styleId: String) {
        viewModelScope.launch {
            preferencesRepository.setFontStyleId(styleId)
            _saveMessage.value = "Estilo tipográfico actualizado."
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            preferencesRepository.setFontScale(scale)
        }
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHighContrastEnabled(enabled)
        }
    }

    fun downloadAndApplyFontPack(pack: DownloadableFontPack) {
        if (_downloadingFontPackId.value != null) return
        viewModelScope.launch {
            _downloadingFontPackId.value = pack.id
            val res = fontDownloadManager.downloadFontPack(pack)
            _downloadedFontPacks.value = fontDownloadManager.downloadedPackIds()
            _downloadingFontPackId.value = null
            res.fold(
                onSuccess = {
                    preferencesRepository.setFontStyleId(pack.styleId)
                    refreshStorageStats()
                    _saveMessage.value = "Fuente '${pack.displayName}' descargada y aplicada."
                },
                onFailure = { err ->
                    _saveMessage.value = err.localizedMessage ?: "No se pudo descargar '${pack.displayName}'."
                }
            )
        }
    }

    fun deleteFontPack(pack: DownloadableFontPack) {
        viewModelScope.launch {
            val activeId = preferences.value.fontStyleId
            fontDownloadManager.deleteFontPack(pack)
            _downloadedFontPacks.value = fontDownloadManager.downloadedPackIds()
            if (activeId == pack.styleId) {
                preferencesRepository.setFontStyleId("NOVIQ_MODERNO")
            }
            refreshStorageStats()
            _saveMessage.value = "Fuente '${pack.displayName}' eliminada."
        }
    }

    fun importCustomFont(uri: Uri, rawFileName: String?) {
        viewModelScope.launch {
            val res = fontDownloadManager.importCustomFontFromUri(uri, rawFileName)
            res.fold(
                onSuccess = { (path, label) ->
                    preferencesRepository.setCustomFont(path = path, name = label)
                    refreshStorageStats()
                    _saveMessage.value = "Fuente '$label' importada y aplicada."
                },
                onFailure = { err ->
                    _saveMessage.value = err.localizedMessage ?: "No se pudo importar ese archivo de fuente."
                }
            )
        }
    }

    fun clearCustomFont() {
        viewModelScope.launch {
            preferencesRepository.setCustomFont(path = "", name = "")
            _saveMessage.value = "Fuente personalizada restablecida."
        }
    }

    fun setAiBillingActive(active: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAiBillingActive(active)
            _saveMessage.value = "Esquemas web en Google activos sin costo adicional."
        }
    }

    fun setDeveloperCredits(credits: String) {
        viewModelScope.launch {
            preferencesRepository.setDeveloperCredits(credits)
            _saveMessage.value = "Créditos de desarrollador guardados."
        }
    }

    fun uploadCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val ok = preferencesRepository.saveCustomBackgroundFromUri(uri)
            refreshStorageStats()
            _saveMessage.value = if (ok) {
                "Fondo personalizado aplicado."
            } else {
                "No se pudo cargar esa imagen. Prueba con otra foto."
            }
        }
    }

    fun clearCustomBackground() {
        viewModelScope.launch {
            preferencesRepository.clearCustomBackground()
            refreshStorageStats()
            _saveMessage.value = "Se quitó el fondo personalizado."
        }
    }

    fun setVoiceSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setVoiceSpeechRate(rate) }
    }

    fun setVoiceProfile(profile: VoiceProfile) {
        viewModelScope.launch { preferencesRepository.setVoiceProfile(profile) }
    }

    fun setVoiceName(name: String) {
        viewModelScope.launch { preferencesRepository.setVoiceName(name) }
    }

    fun setLiveVoicePreset(preset: GeminiLiveVoice) {
        viewModelScope.launch {
            preferencesRepository.setLiveVoicePreset(preset)
            _saveMessage.value = "Voz en vivo cambiada a ${preset.label}."
        }
    }

    fun setLiveVoiceSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setLiveVoiceSpeechRate(rate) }
    }

    fun setLiveVoiceName(name: String) {
        viewModelScope.launch { preferencesRepository.setLiveVoiceName(name) }
    }

    fun setLiveCaptionsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLiveCaptionsEnabled(enabled) }
    }

    fun setWeeklyNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWeeklyNotificationsEnabled(enabled)
            _saveMessage.value = if (enabled) {
                "Resumen semanal de estudio activado."
            } else {
                "Notificaciones de resumen semanal desactivadas."
            }
        }
    }

    fun setHeyNoviqHotwordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHeyNoviqHotwordEnabled(enabled)
            if (enabled) {
                _saveMessage.value = "Voice Match 'Hey Noviq' activado: solo se activará al hablar y se apagará en silencio."
            } else {
                HeyNoviqWakeService.stop(appContext)
                _saveMessage.value = "Voice Match 'Hey Noviq' desactivado."
            }
        }
    }

    fun sendWeeklySummaryTestNotification(totalSessions: Int, totalMessages: Long) {
        val sent = StudyNotificationManager.showWeeklySummaryNotification(
            context = appContext,
            summary = null,
            totalSessions = totalSessions,
            totalMessages = totalMessages
        )
        _saveMessage.value = if (sent) {
            "Notificación semanal enviada a tu barra de estado."
        } else {
            "Concede el permiso de notificaciones para mostrar el resumen semanal."
        }
    }

    fun setExternalWebUrl(url: String) {
        viewModelScope.launch {
            preferencesRepository.setExternalWebUrl(url)
            _saveMessage.value = "Enlace web y código QR actualizados."
        }
    }

    fun setGithubRepo(repo: String) {
        viewModelScope.launch {
            preferencesRepository.setGithubRepo(repo)
            _saveMessage.value = "Repositorio GitHub de Releases actualizado."
        }
    }

    fun updateProfile(displayName: String, gradeLevel: String, preferredSubject: SubjectArea) {
        viewModelScope.launch {
            val result = sessionRepository.updateUserProfile(
                userId = currentUserId,
                displayName = displayName,
                gradeLevel = gradeLevel,
                preferredSubject = preferredSubject
            )
            _saveMessage.value = if (result.isSuccess) {
                "Perfil de estudiante guardado."
            } else {
                "No se pudo actualizar tu perfil."
            }
        }
    }

    fun clearSaveMessage() {
        _saveMessage.value = null
    }
}
