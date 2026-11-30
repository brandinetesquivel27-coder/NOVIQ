package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.StudyProgressSummary
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.repository.ProgressRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ProgressViewModel"

class ProgressViewModel(
    private val progressRepository: ProgressRepository,
    private val currentUserId: String
) : ViewModel() {

    val progressState: StateFlow<UiState<StudyProgressSummary>> =
        progressRepository.observeStudyStats(currentUserId)
            .map<_, UiState<StudyProgressSummary>> { stats ->
                UiState.Success(progressRepository.buildSummary(stats))
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing study progress", root)
                emit(UiState.Error(root.localizedMessage ?: "No se pudieron cargar tus logros y progreso."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    fun recordStudySeconds(subject: SubjectArea, seconds: Long) {
        if (seconds <= 0L) return
        viewModelScope.launch {
            progressRepository.recordStudyActivity(
                userId = currentUserId,
                subject = subject,
                additionalSeconds = seconds
            )
        }
    }
}
