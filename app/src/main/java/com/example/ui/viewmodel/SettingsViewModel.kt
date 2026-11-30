package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SubjectArea
import com.example.data.model.UserProfile
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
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
    private val preferencesRepository: PreferencesRepository,
    private val sessionRepository: StudySessionRepository,
    private val currentUserId: String
) : ViewModel() {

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

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setVisualVariant(variant: VisualVariant) {
        viewModelScope.launch { preferencesRepository.setVisualVariant(variant) }
    }

    fun setIconStyle(style: IconMonochromeStyle) {
        viewModelScope.launch { preferencesRepository.setIconStyle(style) }
    }

    fun setBackgroundStyle(style: BackgroundStyle) {
        viewModelScope.launch { preferencesRepository.setBackgroundStyle(style) }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLiquidGlassEnabled(enabled) }
    }

    fun setLiquidGlassBlur(intensity: Float) {
        viewModelScope.launch { preferencesRepository.setLiquidGlassBlur(intensity) }
    }

    fun setMotionLevel(level: MotionLevel) {
        viewModelScope.launch { preferencesRepository.setMotionLevel(level) }
    }

    fun setReduceMotion(reduce: Boolean) {
        viewModelScope.launch { preferencesRepository.setReduceMotion(reduce) }
    }

    fun uploadCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val ok = preferencesRepository.saveCustomBackgroundFromUri(uri)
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

    fun setExternalWebUrl(url: String) {
        viewModelScope.launch {
            preferencesRepository.setExternalWebUrl(url)
            _saveMessage.value = "Enlace web y código QR actualizados."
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
