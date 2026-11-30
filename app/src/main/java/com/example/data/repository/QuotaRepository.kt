package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.DailyUsage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class QuotaExceededException(message: String) : Exception(message)

class QuotaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun todayDateKey(date: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun currentWeekKey(date: Date = Date()): String {
        val cal = Calendar.getInstance(Locale.US).apply {
            time = date
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val calYear = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val isoYear = when {
            week >= 52 && month == Calendar.JANUARY -> calYear - 1
            week == 1 && month == Calendar.DECEMBER -> calYear + 1
            else -> calYear
        }
        return String.format(Locale.US, "%04d-W%02d", isoYear, week)
    }

    private fun requireAuthenticatedUser(expectedUserId: String): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de consultar tu cupo.")
        check(currentUid == expectedUserId) {
            "La sesión cambió; operación cancelada por seguridad."
        }
        return currentUid
    }

    fun observeTodayUsage(userId: String): Flow<DailyUsage> {
        val path = "users/$userId/quota_windows/active"
        return db.collection("users")
            .document(userId)
            .collection("quota_windows")
            .document("active")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    parseAndNormalize(snapshot, userId)
                } else {
                    defaultUsage(userId)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun consumeTextTurn(userId: String): Result<DailyUsage> =
        consumeTurn(userId = userId, isVoice = false)

    suspend fun consumeVoiceTurn(userId: String): Result<DailyUsage> =
        consumeTurn(userId = userId, isVoice = true)

    private suspend fun consumeTurn(userId: String, isVoice: Boolean): Result<DailyUsage> {
        val docRef = db.collection("users")
            .document(userId)
            .collection("quota_windows")
            .document("active")

        return try {
            val uid = requireAuthenticatedUser(userId)
            val nowMillis = System.currentTimeMillis()
            val todayKey = todayDateKey(Date(nowMillis))
            val weekKey = currentWeekKey(Date(nowMillis))

            val updatedUsage = db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    val initWinText = if (isVoice) 0L else 1L
                    val initWinVoice = if (isVoice) 1L else 0L
                    val payload = mapOf(
                        "userId" to uid,
                        "windowStartMillis" to nowMillis,
                        "windowTextUsed" to initWinText,
                        "windowVoiceUsed" to initWinVoice,
                        "windowTextLimit" to DailyUsage.DEFAULT_WINDOW_TEXT_LIMIT,
                        "windowVoiceLimit" to DailyUsage.DEFAULT_WINDOW_VOICE_LIMIT,
                        "dateKey" to todayKey,
                        "dailyTextUsed" to initWinText,
                        "dailyVoiceUsed" to initWinVoice,
                        "dailyTextLimit" to DailyUsage.DEFAULT_DAILY_TEXT_LIMIT,
                        "dailyVoiceLimit" to DailyUsage.DEFAULT_DAILY_VOICE_LIMIT,
                        "weekKey" to weekKey,
                        "weeklyTextUsed" to initWinText,
                        "weeklyVoiceUsed" to initWinVoice,
                        "weeklyTextLimit" to DailyUsage.DEFAULT_WEEKLY_TEXT_LIMIT,
                        "weeklyVoiceLimit" to DailyUsage.DEFAULT_WEEKLY_VOICE_LIMIT,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.set(docRef, payload)
                    DailyUsage(
                        id = "active",
                        userId = uid,
                        windowStartMillis = nowMillis,
                        windowTextUsed = initWinText,
                        windowVoiceUsed = initWinVoice,
                        dateKey = todayKey,
                        textMessagesUsed = initWinText,
                        voiceTurnsUsed = initWinVoice,
                        weekKey = weekKey,
                        weeklyTextUsed = initWinText,
                        weeklyVoiceUsed = initWinVoice
                    )
                } else {
                    val existingWinStart = snapshot.getLong("windowStartMillis") ?: 0L
                    val windowExpired = existingWinStart <= 0L ||
                        (nowMillis - existingWinStart) >= DailyUsage.FIVE_HOUR_WINDOW_MS

                    val windowTextLimit = snapshot.getLong("windowTextLimit") ?: DailyUsage.DEFAULT_WINDOW_TEXT_LIMIT
                    val windowVoiceLimit = snapshot.getLong("windowVoiceLimit") ?: DailyUsage.DEFAULT_WINDOW_VOICE_LIMIT
                    val dailyTextLimit = snapshot.getLong("dailyTextLimit") ?: DailyUsage.DEFAULT_DAILY_TEXT_LIMIT
                    val dailyVoiceLimit = snapshot.getLong("dailyVoiceLimit") ?: DailyUsage.DEFAULT_DAILY_VOICE_LIMIT
                    val weeklyTextLimit = snapshot.getLong("weeklyTextLimit") ?: DailyUsage.DEFAULT_WEEKLY_TEXT_LIMIT
                    val weeklyVoiceLimit = snapshot.getLong("weeklyVoiceLimit") ?: DailyUsage.DEFAULT_WEEKLY_VOICE_LIMIT

                    val nextWindowStart = if (windowExpired) nowMillis else existingWinStart
                    val baseWinText = if (windowExpired) 0L else (snapshot.getLong("windowTextUsed") ?: 0L)
                    val baseWinVoice = if (windowExpired) 0L else (snapshot.getLong("windowVoiceUsed") ?: 0L)

                    val existingDateKey = snapshot.getString("dateKey").orEmpty()
                    val isNewDay = existingDateKey != todayKey
                    val baseDailyText = if (isNewDay) 0L else (snapshot.getLong("dailyTextUsed") ?: 0L)
                    val baseDailyVoice = if (isNewDay) 0L else (snapshot.getLong("dailyVoiceUsed") ?: 0L)

                    val existingWeekKey = snapshot.getString("weekKey").orEmpty()
                    val isNewWeek = existingWeekKey != weekKey
                    val baseWeeklyText = if (isNewWeek) 0L else (snapshot.getLong("weeklyTextUsed") ?: 0L)
                    val baseWeeklyVoice = if (isNewWeek) 0L else (snapshot.getLong("weeklyVoiceUsed") ?: 0L)

                    val currentPreview = DailyUsage(
                        id = "active",
                        userId = uid,
                        windowStartMillis = nextWindowStart,
                        windowTextUsed = baseWinText,
                        windowVoiceUsed = baseWinVoice,
                        windowTextLimit = windowTextLimit,
                        windowVoiceLimit = windowVoiceLimit,
                        dateKey = todayKey,
                        textMessagesUsed = baseDailyText,
                        voiceTurnsUsed = baseDailyVoice,
                        dailyTextLimit = dailyTextLimit,
                        dailyVoiceLimit = dailyVoiceLimit,
                        weekKey = weekKey,
                        weeklyTextUsed = baseWeeklyText,
                        weeklyVoiceUsed = baseWeeklyVoice,
                        weeklyTextLimit = weeklyTextLimit,
                        weeklyVoiceLimit = weeklyVoiceLimit
                    )

                    if (!isVoice && currentPreview.isTextLimitReached) {
                        throw QuotaExceededException(currentPreview.friendlyTextLimitMessage(nowMillis))
                    }
                    if (isVoice && currentPreview.isVoiceLimitReached) {
                        throw QuotaExceededException(currentPreview.friendlyVoiceLimitMessage(nowMillis))
                    }

                    val nextWinText = if (isVoice) baseWinText else baseWinText + 1L
                    val nextWinVoice = if (isVoice) baseWinVoice + 1L else baseWinVoice
                    val nextDailyText = if (isVoice) baseDailyText else baseDailyText + 1L
                    val nextDailyVoice = if (isVoice) baseDailyVoice + 1L else baseDailyVoice
                    val nextWeeklyText = if (isVoice) baseWeeklyText else baseWeeklyText + 1L
                    val nextWeeklyVoice = if (isVoice) baseWeeklyVoice + 1L else baseWeeklyVoice

                    val updateMap = mapOf(
                        "windowStartMillis" to nextWindowStart,
                        "windowTextUsed" to nextWinText,
                        "windowVoiceUsed" to nextWinVoice,
                        "dateKey" to todayKey,
                        "dailyTextUsed" to nextDailyText,
                        "dailyVoiceUsed" to nextDailyVoice,
                        "weekKey" to weekKey,
                        "weeklyTextUsed" to nextWeeklyText,
                        "weeklyVoiceUsed" to nextWeeklyVoice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.update(docRef, updateMap)

                    currentPreview.copy(
                        windowTextUsed = nextWinText,
                        windowVoiceUsed = nextWinVoice,
                        textMessagesUsed = nextDailyText,
                        voiceTurnsUsed = nextDailyVoice,
                        weeklyTextUsed = nextWeeklyText,
                        weeklyVoiceUsed = nextWeeklyVoice
                    )
                }
            }.await()
            Result.success(updatedUsage)
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private fun parseAndNormalize(snapshot: DocumentSnapshot, userId: String): DailyUsage {
        val nowMillis = System.currentTimeMillis()
        val todayKey = todayDateKey(Date(nowMillis))
        val weekKey = currentWeekKey(Date(nowMillis))

        val storedWinStart = snapshot.getLong("windowStartMillis") ?: nowMillis
        val windowExpired = storedWinStart <= 0L || (nowMillis - storedWinStart) >= DailyUsage.FIVE_HOUR_WINDOW_MS
        val storedDate = snapshot.getString("dateKey").orEmpty()
        val isNewDay = storedDate != todayKey
        val storedWeek = snapshot.getString("weekKey").orEmpty()
        val isNewWeek = storedWeek != weekKey

        return DailyUsage(
            id = snapshot.id,
            userId = snapshot.getString("userId") ?: userId,
            windowStartMillis = if (windowExpired) nowMillis else storedWinStart,
            windowTextUsed = if (windowExpired) 0L else (snapshot.getLong("windowTextUsed") ?: 0L),
            windowVoiceUsed = if (windowExpired) 0L else (snapshot.getLong("windowVoiceUsed") ?: 0L),
            windowTextLimit = snapshot.getLong("windowTextLimit") ?: DailyUsage.DEFAULT_WINDOW_TEXT_LIMIT,
            windowVoiceLimit = snapshot.getLong("windowVoiceLimit") ?: DailyUsage.DEFAULT_WINDOW_VOICE_LIMIT,
            dateKey = todayKey,
            textMessagesUsed = if (isNewDay) 0L else (snapshot.getLong("dailyTextUsed") ?: 0L),
            voiceTurnsUsed = if (isNewDay) 0L else (snapshot.getLong("dailyVoiceUsed") ?: 0L),
            dailyTextLimit = snapshot.getLong("dailyTextLimit") ?: DailyUsage.DEFAULT_DAILY_TEXT_LIMIT,
            dailyVoiceLimit = snapshot.getLong("dailyVoiceLimit") ?: DailyUsage.DEFAULT_DAILY_VOICE_LIMIT,
            weekKey = weekKey,
            weeklyTextUsed = if (isNewWeek) 0L else (snapshot.getLong("weeklyTextUsed") ?: 0L),
            weeklyVoiceUsed = if (isNewWeek) 0L else (snapshot.getLong("weeklyVoiceUsed") ?: 0L),
            weeklyTextLimit = snapshot.getLong("weeklyTextLimit") ?: DailyUsage.DEFAULT_WEEKLY_TEXT_LIMIT,
            weeklyVoiceLimit = snapshot.getLong("weeklyVoiceLimit") ?: DailyUsage.DEFAULT_WEEKLY_VOICE_LIMIT
        )
    }

    private fun defaultUsage(userId: String): DailyUsage {
        val now = System.currentTimeMillis()
        return DailyUsage(
            id = "active",
            userId = userId,
            windowStartMillis = now,
            dateKey = todayDateKey(Date(now)),
            weekKey = currentWeekKey(Date(now))
        )
    }
}
