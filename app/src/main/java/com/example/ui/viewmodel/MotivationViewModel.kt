package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.MotivationMood
import com.example.data.remote.MotivationalMessageResult
import com.example.data.remote.TutorGateway
import com.example.data.remote.buildFallbackMotivation
import com.example.data.repository.DailyMotivationRecord
import com.example.data.repository.DailyMotivationStore
import com.example.data.repository.ProgressRepository
import com.example.data.repository.StudyLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MotivationSpeechPhase {
    LOADING,
    REVEALING_AND_SPEAKING,
    DISSOLVING,
    DONE_COME_BACK_LATER
}

data class MotivationUiState(
    val assignedDateKey: String = "",
    val studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    val speechPhase: MotivationSpeechPhase = MotivationSpeechPhase.LOADING,
    val isSpeakingAudio: Boolean = false,
    val resolvedMood: MotivationMood = MotivationMood.ON_STREAK,
    val currentMessage: MotivationalMessageResult = buildFallbackMotivation(
        studentName = "Estudiante",
        mood = MotivationMood.ON_STREAK,
        streakDays = 1,
        todayMinutes = 10,
        studyLanguage = StudyLanguage.ES_LATAM
    ),
    val streakDays: Int = 0,
    val todayMinutes: Int = 0,
    val totalMessages: Long = 0L,
    val isGenerating: Boolean = false,
    val isDailyLocked: Boolean = true,
    val nextAvailabilityRemaining: String = ""
)

class MotivationViewModel(
    private val tutorGateway: TutorGateway,
    private val progressRepository: ProgressRepository,
    private val currentUserId: String,
    private val studentName: String,
    private val dailyStore: DailyMotivationStore? = null,
    initialLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val initialNow = nowProvider()
    private val initialDateKey = DailyMotivationStore.todayDateKey(initialNow)
    private val initialStored = dailyStore?.loadForDate(currentUserId, initialDateKey)

    private val initialPhase = when {
        initialStored == null -> MotivationSpeechPhase.LOADING
        initialStored.deliveredToday -> MotivationSpeechPhase.DONE_COME_BACK_LATER
        else -> MotivationSpeechPhase.REVEALING_AND_SPEAKING
    }

    private val _uiState = MutableStateFlow(
        MotivationUiState(
            assignedDateKey = initialDateKey,
            studyLanguage = initialLanguage,
            speechPhase = initialPhase,
            resolvedMood = initialStored?.resolvedMood ?: MotivationMood.ON_STREAK,
            currentMessage = initialStored?.toMessageResult() ?: buildFallbackMotivation(
                studentName = studentName,
                mood = MotivationMood.AUTO,
                streakDays = 0,
                todayMinutes = 0,
                studyLanguage = initialLanguage
            ),
            isDailyLocked = initialStored != null,
            nextAvailabilityRemaining = DailyMotivationStore.remainingUntilTomorrowLabel(initialNow)
        )
    )
    val uiState: StateFlow<MotivationUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            progressRepository.observeStudyStats(currentUserId).collectLatest { stats ->
                val summary = progressRepository.buildSummary(stats)
                val todayMins = (summary.todayStudySeconds / 60L).toInt()
                _uiState.value = _uiState.value.copy(
                    streakDays = summary.currentStreakDays,
                    todayMinutes = todayMins,
                    totalMessages = summary.totalMessages
                )
            }
        }

        if (initialStored == null) {
            generateAndLockDailyMotivation(initialDateKey)
        }

        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                val now = nowProvider()
                val latestDate = DailyMotivationStore.todayDateKey(now)
                val countdown = DailyMotivationStore.remainingUntilTomorrowLabel(now)
                if (latestDate != _uiState.value.assignedDateKey) {
                    val savedForNewDay = dailyStore?.loadForDate(currentUserId, latestDate)
                    if (savedForNewDay != null) {
                        _uiState.value = _uiState.value.copy(
                            assignedDateKey = latestDate,
                            speechPhase = if (savedForNewDay.deliveredToday) {
                                MotivationSpeechPhase.DONE_COME_BACK_LATER
                            } else {
                                MotivationSpeechPhase.REVEALING_AND_SPEAKING
                            },
                            isSpeakingAudio = false,
                            resolvedMood = savedForNewDay.resolvedMood,
                            currentMessage = savedForNewDay.toMessageResult(),
                            isDailyLocked = true,
                            nextAvailabilityRemaining = countdown
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            assignedDateKey = latestDate,
                            speechPhase = MotivationSpeechPhase.LOADING,
                            isSpeakingAudio = false,
                            nextAvailabilityRemaining = countdown
                        )
                        generateAndLockDailyMotivation(latestDate)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(nextAvailabilityRemaining = countdown)
                }
            }
        }
    }

    private fun generateAndLockDailyMotivation(dateKey: String) {
        if (_uiState.value.isGenerating) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGenerating = true,
                speechPhase = MotivationSpeechPhase.LOADING
            )
            val statsSnapshot = runCatching {
                progressRepository.observeStudyStats(currentUserId).firstOrNull()
            }.getOrNull()
            val summary = statsSnapshot?.let { progressRepository.buildSummary(it) }
            val streak = summary?.currentStreakDays ?: _uiState.value.streakDays
            val todayMins = summary?.let { (it.todayStudySeconds / 60L).toInt() } ?: _uiState.value.todayMinutes
            val totalMsgs = summary?.totalMessages ?: _uiState.value.totalMessages
            val lang = _uiState.value.studyLanguage

            val generated = runCatching {
                tutorGateway.generateMotivationalMessage(
                    studentName = studentName,
                    mood = MotivationMood.AUTO,
                    streakDays = streak,
                    todayMinutes = todayMins,
                    totalMessages = totalMsgs,
                    studyLanguage = lang
                )
            }.getOrElse {
                buildFallbackMotivation(
                    studentName = studentName,
                    mood = MotivationMood.AUTO,
                    streakDays = streak,
                    todayMinutes = todayMins,
                    seedOffset = dateKey.hashCode(),
                    studyLanguage = lang
                )
            }

            val formattedPhrase = ensureMaxOneTrailingEmoji(
                rawPhrase = generated.phrase,
                mood = generated.resolvedMood
            )

            val record = DailyMotivationRecord(
                dateKey = dateKey,
                companionId = "noviq_voice",
                phrase = formattedPhrase,
                encouragementTip = generated.encouragementTip,
                companionCue = generated.companionCue,
                resolvedMood = generated.resolvedMood,
                isAiGenerated = generated.isAiGenerated,
                deliveredToday = false
            )
            dailyStore?.saveForDate(currentUserId, record)

            _uiState.value = _uiState.value.copy(
                assignedDateKey = dateKey,
                currentMessage = record.toMessageResult(),
                resolvedMood = generated.resolvedMood,
                isGenerating = false,
                isDailyLocked = true,
                speechPhase = MotivationSpeechPhase.REVEALING_AND_SPEAKING,
                nextAvailabilityRemaining = DailyMotivationStore.remainingUntilTomorrowLabel(nowProvider())
            )
        }
    }

    fun setStudyLanguage(language: StudyLanguage) {
        if (_uiState.value.studyLanguage != language) {
            _uiState.value = _uiState.value.copy(studyLanguage = language)
        }
    }

    fun onSpeechStarted() {
        if (_uiState.value.speechPhase == MotivationSpeechPhase.REVEALING_AND_SPEAKING) {
            _uiState.value = _uiState.value.copy(isSpeakingAudio = true)
        }
    }

    fun onSpeechPlaybackFinished() {
        if (_uiState.value.speechPhase == MotivationSpeechPhase.REVEALING_AND_SPEAKING) {
            _uiState.value = _uiState.value.copy(
                isSpeakingAudio = false,
                speechPhase = MotivationSpeechPhase.DISSOLVING
            )
        }
    }

    fun finalizeDissolvedState() {
        if (_uiState.value.speechPhase != MotivationSpeechPhase.DONE_COME_BACK_LATER) {
            dailyStore?.markDeliveredToday(currentUserId, _uiState.value.assignedDateKey)
            _uiState.value = _uiState.value.copy(
                isSpeakingAudio = false,
                speechPhase = MotivationSpeechPhase.DONE_COME_BACK_LATER
            )
        }
    }

    companion object {
        private fun ensureMaxOneTrailingEmoji(rawPhrase: String, mood: MotivationMood): String {
            val cleaned = rawPhrase.trim()
            if (cleaned.isBlank()) return "Hoy es un gran día para aprender algo nuevo. ✨"
            var emojiCount = 0
            val sb = StringBuilder(cleaned.length)
            var i = 0
            while (i < cleaned.length) {
                val cp = cleaned.codePointAt(i)
                val charCount = Character.charCount(cp)
                val isEmoji = isEmojiCodePoint(cp)
                if (isEmoji) {
                    if (emojiCount == 0) {
                        emojiCount = 1
                        sb.appendCodePoint(cp)
                    }
                } else {
                    sb.appendCodePoint(cp)
                }
                i += charCount
            }
            val result = sb.toString().trim()
            if (emojiCount > 0) return result
            val defaultEmoji = when (mood) {
                MotivationMood.ON_STREAK -> "✨"
                MotivationMood.TIRED -> "🌙"
                MotivationMood.STRUGGLING -> "🚀"
                MotivationMood.AUTO -> "⚡"
            }
            return "$result $defaultEmoji"
        }

        private fun isEmojiCodePoint(cp: Int): Boolean {
            return (cp in 0x1F300..0x1FAFF) ||
                (cp in 0x2600..0x27BF) ||
                cp == 0x2728 ||
                cp == 0x26A1
        }
    }
}
