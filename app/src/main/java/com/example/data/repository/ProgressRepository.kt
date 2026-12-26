package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.AchievementBadge
import com.example.data.model.DailyConsistencyPoint
import com.example.data.model.StudyDayStats
import com.example.data.model.StudyProgressSummary
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectProgressSlice
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProgressRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private companion object {
        val localStatsState = MutableStateFlow<Map<String, List<StudyDayStats>>>(emptyMap())
    }

    private fun isGuestOrOffline(userId: String): Boolean {
        val uid = auth?.currentUser?.uid
        return userId == "guest_local_user" || db == null || uid == null || uid != userId
    }

    fun todayDateKey(date: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    private fun requireAuthenticatedFirestore(expectedUserId: String): Pair<FirebaseFirestore, String> {
        val activeDb = db ?: throw IllegalStateException("Firestore no disponible en modo local.")
        val currentUid = auth?.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar tu progreso.")
        check(currentUid == expectedUserId) {
            "La sesión cambió; operación cancelada por seguridad."
        }
        return activeDb to currentUid
    }

    fun observeStudyStats(userId: String): Flow<List<StudyDayStats>> {
        if (isGuestOrOffline(userId)) {
            return localStatsState.map { it[userId].orEmpty() }
        }
        val activeDb = db!!
        val path = "users/$userId/study_stats"
        return activeDb.collection("users")
            .document(userId)
            .collection("study_stats")
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(366)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        StudyDayStats::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                emit(localStatsState.value[userId].orEmpty())
            }
    }

    suspend fun recordStudyActivity(
        userId: String,
        subject: SubjectArea,
        additionalSeconds: Long = 0L,
        messagesDelta: Long = 0L,
        voiceTurnsDelta: Long = 0L,
        diagramsDelta: Long = 0L
    ): Result<Unit> {
        val safeSec = additionalSeconds.coerceAtLeast(0L)
        val safeMsg = messagesDelta.coerceAtLeast(0L)
        val safeVoice = voiceTurnsDelta.coerceAtLeast(0L)
        val safeDiagrams = diagramsDelta.coerceAtLeast(0L)
        if (safeSec == 0L && safeMsg == 0L && safeVoice == 0L && safeDiagrams == 0L) {
            return Result.success(Unit)
        }

        val dateKey = todayDateKey()
        val addMath = if (subject == SubjectArea.MATEMATICA) safeSec else 0L
        val addScience = if (subject == SubjectArea.BIOLOGIA) safeSec else 0L
        val addChemistry = if (subject == SubjectArea.QUIMICA) safeSec else 0L
        val addPhysics = if (subject == SubjectArea.FISICA) safeSec else 0L
        val addComm = if (subject == SubjectArea.COMUNICACION) safeSec else 0L

        if (isGuestOrOffline(userId)) {
            val map = localStatsState.value.toMutableMap()
            val list = map[userId].orEmpty().toMutableList()
            val idx = list.indexOfFirst { it.dateKey == dateKey }
            if (idx >= 0) {
                val cur = list[idx]
                list[idx] = cur.copy(
                    mathSeconds = (cur.mathSeconds + addMath).coerceAtMost(86400L),
                    scienceSeconds = (cur.scienceSeconds + addScience).coerceAtMost(86400L),
                    chemistrySeconds = (cur.chemistrySeconds + addChemistry).coerceAtMost(86400L),
                    physicsSeconds = (cur.physicsSeconds + addPhysics).coerceAtMost(86400L),
                    communicationSeconds = (cur.communicationSeconds + addComm).coerceAtMost(86400L),
                    messagesCount = (cur.messagesCount + safeMsg).coerceAtMost(5000L),
                    voiceTurnsCount = (cur.voiceTurnsCount + safeVoice).coerceAtMost(2000L),
                    diagramsCreatedCount = (cur.diagramsCreatedCount + safeDiagrams).coerceAtMost(500L)
                )
            } else {
                list.add(
                    0,
                    StudyDayStats(
                        userId = userId,
                        dateKey = dateKey,
                        mathSeconds = addMath.coerceAtMost(86400L),
                        scienceSeconds = addScience.coerceAtMost(86400L),
                        chemistrySeconds = addChemistry.coerceAtMost(86400L),
                        physicsSeconds = addPhysics.coerceAtMost(86400L),
                        communicationSeconds = addComm.coerceAtMost(86400L),
                        messagesCount = safeMsg.coerceAtMost(5000L),
                        voiceTurnsCount = safeVoice.coerceAtMost(2000L),
                        diagramsCreatedCount = safeDiagrams.coerceAtMost(500L)
                    )
                )
            }
            map[userId] = list
            localStatsState.value = map
            return Result.success(Unit)
        }

        val activeDb = db!!
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("study_stats")
            .document(dateKey)

        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            activeDb.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    val payload = mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "mathSeconds" to addMath.coerceAtMost(86400L),
                        "scienceSeconds" to addScience.coerceAtMost(86400L),
                        "chemistrySeconds" to addChemistry.coerceAtMost(86400L),
                        "physicsSeconds" to addPhysics.coerceAtMost(86400L),
                        "communicationSeconds" to addComm.coerceAtMost(86400L),
                        "messagesCount" to safeMsg.coerceAtMost(5000L),
                        "voiceTurnsCount" to safeVoice.coerceAtMost(2000L),
                        "diagramsCreatedCount" to safeDiagrams.coerceAtMost(500L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.set(docRef, payload)
                } else {
                    val curMath = snapshot.getLong("mathSeconds") ?: 0L
                    val curScience = snapshot.getLong("scienceSeconds") ?: 0L
                    val curChemistry = snapshot.getLong("chemistrySeconds") ?: 0L
                    val curPhysics = snapshot.getLong("physicsSeconds") ?: 0L
                    val curComm = snapshot.getLong("communicationSeconds") ?: 0L
                    val curMsgs = snapshot.getLong("messagesCount") ?: 0L
                    val curVoice = snapshot.getLong("voiceTurnsCount") ?: 0L
                    val curDiagrams = snapshot.getLong("diagramsCreatedCount") ?: 0L

                    val updateMap = mapOf(
                        "mathSeconds" to (curMath + addMath).coerceAtMost(86400L),
                        "scienceSeconds" to (curScience + addScience).coerceAtMost(86400L),
                        "chemistrySeconds" to (curChemistry + addChemistry).coerceAtMost(86400L),
                        "physicsSeconds" to (curPhysics + addPhysics).coerceAtMost(86400L),
                        "communicationSeconds" to (curComm + addComm).coerceAtMost(86400L),
                        "messagesCount" to (curMsgs + safeMsg).coerceAtMost(5000L),
                        "voiceTurnsCount" to (curVoice + safeVoice).coerceAtMost(2000L),
                        "diagramsCreatedCount" to (curDiagrams + safeDiagrams).coerceAtMost(500L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.update(docRef, updateMap)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun migrateGuestProgressToUser(userId: String) {
        val guestId = "guest_local_user"
        val guestList = localStatsState.value[guestId].orEmpty()
        if (guestList.isEmpty() || isGuestOrOffline(userId)) return

        for (day in guestList) {
            if (day.mathSeconds > 0L) {
                recordStudyActivity(userId, SubjectArea.MATEMATICA, additionalSeconds = day.mathSeconds)
            }
            if (day.scienceSeconds > 0L) {
                recordStudyActivity(userId, SubjectArea.BIOLOGIA, additionalSeconds = day.scienceSeconds)
            }
            if (day.chemistrySeconds > 0L) {
                recordStudyActivity(userId, SubjectArea.QUIMICA, additionalSeconds = day.chemistrySeconds)
            }
            if (day.physicsSeconds > 0L) {
                recordStudyActivity(userId, SubjectArea.FISICA, additionalSeconds = day.physicsSeconds)
            }
            if (day.communicationSeconds > 0L) {
                recordStudyActivity(userId, SubjectArea.COMUNICACION, additionalSeconds = day.communicationSeconds)
            }
            if (day.messagesCount > 0L || day.voiceTurnsCount > 0L || day.diagramsCreatedCount > 0L) {
                recordStudyActivity(
                    userId = userId,
                    subject = SubjectArea.MATEMATICA,
                    messagesDelta = day.messagesCount,
                    voiceTurnsDelta = day.voiceTurnsCount,
                    diagramsDelta = day.diagramsCreatedCount
                )
            }
        }
        val map = localStatsState.value.toMutableMap()
        map.remove(guestId)
        localStatsState.value = map
    }

    fun buildSummary(stats: List<StudyDayStats>): StudyProgressSummary {
        val byDate = stats.associateBy { it.dateKey }
        val todayKey = todayDateKey()
        val todayStats = byDate[todayKey]

        val mathTotal = stats.sumOf { it.mathSeconds }
        val scienceTotal = stats.sumOf { it.scienceSeconds }
        val chemistryTotal = stats.sumOf { it.chemistrySeconds }
        val physicsTotal = stats.sumOf { it.physicsSeconds }
        val commTotal = stats.sumOf { it.communicationSeconds }
        val grandTotalSeconds = mathTotal + scienceTotal + chemistryTotal + physicsTotal + commTotal

        val totalMessages = stats.sumOf { it.messagesCount }
        val totalVoiceTurns = stats.sumOf { it.voiceTurnsCount }
        val totalDiagrams = stats.sumOf { it.diagramsCreatedCount }

        val denom = grandTotalSeconds.coerceAtLeast(1L).toFloat()
        val slices = listOf(
            SubjectProgressSlice(SubjectArea.MATEMATICA, mathTotal, mathTotal / denom),
            SubjectProgressSlice(SubjectArea.BIOLOGIA, scienceTotal, scienceTotal / denom),
            SubjectProgressSlice(SubjectArea.QUIMICA, chemistryTotal, chemistryTotal / denom),
            SubjectProgressSlice(SubjectArea.FISICA, physicsTotal, physicsTotal / denom),
            SubjectProgressSlice(SubjectArea.COMUNICACION, commTotal, commTotal / denom)
        )

        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayShortFmt = SimpleDateFormat("EEE", Locale.forLanguageTag("es-ES"))
        val last7Days = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dateFmt.format(cal.time)
            val label = dayShortFmt.format(cal.time)
                .replace(".", "")
                .take(3)
                .replaceFirstChar { it.uppercase() }
            val day = byDate[key]
            DailyConsistencyPoint(
                dateKey = key,
                shortDayLabel = label,
                mathMinutes = (day?.mathSeconds ?: 0L) / 60f,
                scienceMinutes = (day?.scienceSeconds ?: 0L) / 60f,
                chemistryMinutes = (day?.chemistrySeconds ?: 0L) / 60f,
                physicsMinutes = (day?.physicsSeconds ?: 0L) / 60f,
                communicationMinutes = (day?.communicationSeconds ?: 0L) / 60f
            )
        }

        val activeDates = stats.filter {
            it.totalSeconds > 0L || it.messagesCount > 0L || it.voiceTurnsCount > 0L || it.diagramsCreatedCount > 0L
        }.map { it.dateKey }.toSet()

        val (currentStreak, bestStreak) = computeStreaks(activeDates, dateFmt)
        val subjectsExplored = listOf(mathTotal, scienceTotal, chemistryTotal, physicsTotal, commTotal).count { it >= 60L }
        val totalMinutes = (grandTotalSeconds / 60L).toInt()

        val badges = listOf(
            AchievementBadge(
                id = "first_step",
                title = "Primer Paso",
                description = "Completa tu primera consulta guiada con Noviq.",
                unlocked = totalMessages >= 1L || grandTotalSeconds >= 30L,
                progressRatio = (totalMessages.toFloat() / 1f).coerceIn(0f, 1f),
                progressLabel = "${totalMessages.coerceAtMost(1L)}/1 consulta"
            ),
            AchievementBadge(
                id = "streak_3",
                title = "Constancia 3 Días",
                description = "Estudia al menos 3 días seguidos sin perder tu racha.",
                unlocked = bestStreak >= 3,
                progressRatio = (bestStreak.toFloat() / 3f).coerceIn(0f, 1f),
                progressLabel = "${bestStreak.coerceAtMost(3)}/3 días"
            ),
            AchievementBadge(
                id = "streak_7",
                title = "Semana Imparable",
                description = "Alcanza una racha de 7 días de estudio constante.",
                unlocked = bestStreak >= 7,
                progressRatio = (bestStreak.toFloat() / 7f).coerceIn(0f, 1f),
                progressLabel = "${bestStreak.coerceAtMost(7)}/7 días"
            ),
            AchievementBadge(
                id = "all_subjects",
                title = "Explorador Integral",
                description = "Dedica al menos 1 min a las 5 áreas de estudio.",
                unlocked = subjectsExplored >= 5,
                progressRatio = (subjectsExplored.toFloat() / 5f).coerceIn(0f, 1f),
                progressLabel = "$subjectsExplored/5 áreas"
            ),
            AchievementBadge(
                id = "marathon_60",
                title = "Maratón 60 min",
                description = "Acumula 60 minutos de estudio efectivo.",
                unlocked = totalMinutes >= 60,
                progressRatio = (totalMinutes.toFloat() / 60f).coerceIn(0f, 1f),
                progressLabel = "${totalMinutes.coerceAtMost(60)}/60 min"
            ),
            AchievementBadge(
                id = "voice_master",
                title = "Práctica Oral",
                description = "Realiza 5 turnos de conversación en Voz en vivo.",
                unlocked = totalVoiceTurns >= 5L,
                progressRatio = (totalVoiceTurns.toFloat() / 5f).coerceIn(0f, 1f),
                progressLabel = "${totalVoiceTurns.coerceAtMost(5L)}/5 turnos"
            ),
            AchievementBadge(
                id = "visual_creator",
                title = "Creador Visual",
                description = "Genera 3 esquemas educativos con Gemini.",
                unlocked = totalDiagrams >= 3L,
                progressRatio = (totalDiagrams.toFloat() / 3f).coerceIn(0f, 1f),
                progressLabel = "${totalDiagrams.coerceAtMost(3L)}/3 esquemas"
            ),
            AchievementBadge(
                id = "curious_mind",
                title = "Mente Curiosa",
                description = "Envía 25 consultas paso a paso o pistas.",
                unlocked = totalMessages >= 25L,
                progressRatio = (totalMessages.toFloat() / 25f).coerceIn(0f, 1f),
                progressLabel = "${totalMessages.coerceAtMost(25L)}/25 consultas"
            )
        )

        return StudyProgressSummary(
            totalStudySeconds = grandTotalSeconds,
            todayStudySeconds = todayStats?.totalSeconds ?: 0L,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            activeDaysCount = activeDates.size,
            totalMessages = totalMessages,
            totalVoiceTurns = totalVoiceTurns,
            totalDiagrams = totalDiagrams,
            subjectSlices = slices,
            last7Days = last7Days,
            badges = badges,
            dayStatsByDate = byDate
        )
    }

    private fun computeStreaks(activeDates: Set<String>, dateFmt: SimpleDateFormat): Pair<Int, Int> {
        if (activeDates.isEmpty()) return 0 to 0

        var current = 0
        val cal = Calendar.getInstance()
        val todayKey = dateFmt.format(cal.time)
        if (!activeDates.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (activeDates.contains(dateFmt.format(cal.time))) {
            current++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val sortedDays = activeDates.mapNotNull { key ->
            runCatching { dateFmt.parse(key)?.time }.getOrNull()
        }.sorted()
        var best = 0
        var run = 0
        var prevDay: Long? = null
        val dayMs = 24L * 60L * 60L * 1000L
        for (time in sortedDays) {
            if (prevDay != null && kotlin.math.abs((time - prevDay) - dayMs) <= 4 * 3600 * 1000L) {
                run++
            } else {
                run = 1
            }
            if (run > best) best = run
            prevDay = time
        }

        return current to maxOf(best, current)
    }
}
