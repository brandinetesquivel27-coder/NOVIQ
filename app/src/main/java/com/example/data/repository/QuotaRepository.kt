package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.DailyUsage
import com.example.data.model.QuotaUsageMode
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class QuotaExceededException(message: String) : Exception(message)

class QuotaRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private val localQuotaState = MutableStateFlow<Map<String, DailyUsage>>(emptyMap())

    private fun isGuestOrOffline(userId: String): Boolean {
        val uid = auth?.currentUser?.uid
        return userId == "guest_local_user" || db == null || uid == null || uid != userId
    }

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

    private fun requireAuthenticatedFirestore(expectedUserId: String): Pair<FirebaseFirestore, String> {
        val activeDb = db ?: throw IllegalStateException("Firestore no disponible en modo local.")
        val currentUid = auth?.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de consultar tu cupo.")
        check(currentUid == expectedUserId) {
            "La sesión cambió; operación cancelada por seguridad."
        }
        return activeDb to currentUid
    }

    fun observeTodayUsage(userId: String): Flow<DailyUsage> {
        if (isGuestOrOffline(userId)) {
            return localQuotaState.map { it[userId] ?: defaultUsage(userId) }
        }
        val activeDb = db!!
        val path = "users/$userId/quota_windows/unified"
        return activeDb.collection("users")
            .document(userId)
            .collection("quota_windows")
            .document("unified")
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
                if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                emit(localQuotaState.value[userId] ?: defaultUsage(userId))
            }
    }

    suspend fun consumeTextTurn(
        userId: String,
        mode: QuotaUsageMode = QuotaUsageMode.FAST
    ): Result<DailyUsage> = consumeTurn(userId = userId, mode = mode, isVoice = false)

    suspend fun consumeVoiceTurn(
        userId: String,
        mode: QuotaUsageMode = QuotaUsageMode.VOICE
    ): Result<DailyUsage> = consumeTurn(userId = userId, mode = mode, isVoice = true)

    suspend fun consumeExtraPercent(
        userId: String,
        extraPercent: Long,
        mode: QuotaUsageMode = QuotaUsageMode.FAST
    ): Result<DailyUsage> {
        val safeExtra = extraPercent.coerceIn(1L, 3L)
        if (isGuestOrOffline(userId)) {
            val nowMillis = System.currentTimeMillis()
            val todayKey = todayDateKey(Date(nowMillis))
            val weekKey = currentWeekKey(Date(nowMillis))
            val existing = localQuotaState.value[userId] ?: defaultUsage(userId)
            val baseDaily = if (existing.dateKey != todayKey) 0L else existing.dailyUsedPercent
            val baseWeekly = if (existing.weekKey != weekKey) 0L else existing.weeklyUsedPercent
            val isGuest = userId == "guest_local_user" || userId.startsWith("guest_")
            val cap = if (isGuest) 35L else existing.maxPercent
            if (existing.usedPercent >= cap) {
                return Result.failure(QuotaExceededException("Cupo alcanzado; no se descontó energía extra por el esquema SVG."))
            }
            val nextUsed = (existing.usedPercent + safeExtra).coerceAtMost(existing.maxPercent)
            val delta = (nextUsed - existing.usedPercent).coerceAtLeast(0L)
            val updated = existing.copy(
                usedPercent = nextUsed,
                dateKey = todayKey,
                dailyUsedPercent = (baseDaily + delta).coerceAtMost(existing.dailyLimitPercent),
                weekKey = weekKey,
                weeklyUsedPercent = (baseWeekly + delta).coerceAtMost(existing.weeklyLimitPercent)
            )
            val map = localQuotaState.value.toMutableMap()
            map[userId] = updated
            localQuotaState.value = map
            return Result.success(updated)
        }
        val activeDb = db!!
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("quota_windows")
            .document("unified")
        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val nowMillis = System.currentTimeMillis()
            val todayKey = todayDateKey(Date(nowMillis))
            val weekKey = currentWeekKey(Date(nowMillis))
            val updatedUsage = activeDb.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    throw QuotaExceededException("No hay ventana de cupo activa para el cargo adicional.")
                }
                val existingWinStart = snapshot.getLong("windowStartMillis") ?: 0L
                val existingUsed = snapshot.getLong("usedPercent") ?: 0L
                val maxPercent = snapshot.getLong("maxPercent") ?: 300L
                if (existingUsed >= maxPercent) {
                    throw QuotaExceededException("Ventana de energía completa.")
                }
                val existingDateKey = snapshot.getString("dateKey").orEmpty()
                val baseDaily = if (existingDateKey != todayKey) 0L else (snapshot.getLong("dailyUsedPercent") ?: 0L)
                val dailyLimit = snapshot.getLong("dailyLimitPercent") ?: DailyUsage.DEFAULT_DAILY_LIMIT_PERCENT
                val existingWeekKey = snapshot.getString("weekKey").orEmpty()
                val baseWeekly = if (existingWeekKey != weekKey) 0L else (snapshot.getLong("weeklyUsedPercent") ?: 0L)
                val weeklyLimit = snapshot.getLong("weeklyLimitPercent") ?: DailyUsage.DEFAULT_WEEKLY_LIMIT_PERCENT

                val nextUsed = (existingUsed + safeExtra).coerceAtMost(maxPercent)
                val delta = (nextUsed - existingUsed).coerceAtLeast(1L)
                val nextDaily = (baseDaily + delta).coerceAtMost(dailyLimit)
                val nextWeekly = (baseWeekly + delta).coerceAtMost(weeklyLimit)

                val existingCooldown = snapshot.getLong("cooldownStartMillis") ?: 0L
                val existingFastB = snapshot.getLong("fastBlockedUntilMillis") ?: 0L
                val existingAutoB = snapshot.getLong("autoBlockedUntilMillis") ?: 0L
                val existingDeepB = snapshot.getLong("deepBlockedUntilMillis") ?: 0L
                val nextCooldown = if (nextUsed >= maxPercent) nowMillis else existingCooldown
                val nextFastB = if (nextUsed >= maxPercent) maxOf(existingFastB, nowMillis + QuotaUsageMode.FAST.rechargeMillis) else existingFastB
                val nextAutoB = if (nextUsed >= maxPercent) maxOf(existingAutoB, nowMillis + QuotaUsageMode.AUTO.rechargeMillis) else existingAutoB
                val nextDeepB = if (nextUsed >= maxPercent) maxOf(existingDeepB, nowMillis + QuotaUsageMode.DEEP.rechargeMillis) else existingDeepB

                transaction.update(
                    docRef,
                    mapOf(
                        "usedPercent" to nextUsed,
                        "cooldownStartMillis" to nextCooldown,
                        "fastBlockedUntilMillis" to nextFastB,
                        "autoBlockedUntilMillis" to nextAutoB,
                        "deepBlockedUntilMillis" to nextDeepB,
                        "dateKey" to todayKey,
                        "dailyUsedPercent" to nextDaily,
                        "weekKey" to weekKey,
                        "weeklyUsedPercent" to nextWeekly,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                DailyUsage(
                    id = "unified",
                    userId = uid,
                    windowStartMillis = existingWinStart,
                    usedPercent = nextUsed,
                    maxPercent = maxPercent,
                    cooldownStartMillis = nextCooldown,
                    fastBlockedUntilMillis = nextFastB,
                    autoBlockedUntilMillis = nextAutoB,
                    deepBlockedUntilMillis = nextDeepB,
                    dateKey = todayKey,
                    dailyUsedPercent = nextDaily,
                    dailyLimitPercent = dailyLimit,
                    weekKey = weekKey,
                    weeklyUsedPercent = nextWeekly,
                    weeklyLimitPercent = weeklyLimit,
                    textTurnsUsed = snapshot.getLong("textTurnsUsed") ?: 0L,
                    voiceTurnsUsed = snapshot.getLong("voiceTurnsUsed") ?: 0L
                )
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

    private fun consumeLocalTurn(
        userId: String,
        mode: QuotaUsageMode,
        isVoice: Boolean
    ): Result<DailyUsage> {
        val nowMillis = System.currentTimeMillis()
        val todayKey = todayDateKey(Date(nowMillis))
        val weekKey = currentWeekKey(Date(nowMillis))
        val existing = localQuotaState.value[userId] ?: defaultUsage(userId)

        val baseDaily = if (existing.dateKey != todayKey) 0L else existing.dailyUsedPercent
        val baseWeekly = if (existing.weekKey != weekKey) 0L else existing.weeklyUsedPercent
        val currentPreview = existing.copy(
            dateKey = todayKey,
            dailyUsedPercent = baseDaily,
            weekKey = weekKey,
            weeklyUsedPercent = baseWeekly
        )

        val isGuest = userId == "guest_local_user" || userId.startsWith("guest_")
        if (isGuest && mode == QuotaUsageMode.DEEP) {
            return Result.failure(
                QuotaExceededException("El razonamiento profundo está bloqueado en el Modo Invitado por seguridad. Inicia sesión con Google para desbloquearlo.")
            )
        }
        if (isGuest && (isVoice || mode == QuotaUsageMode.VOICE)) {
            return Result.failure(
                QuotaExceededException("La voz en vivo está bloqueada en el Modo Invitado por seguridad. Inicia sesión con Google para desbloquearla.")
            )
        }
        if (isGuest && currentPreview.usedPercent >= 35L) {
            return Result.failure(
                QuotaExceededException("Has alcanzado el límite gratuito del Modo Invitado (35/100). Inicia sesión con Google para disfrutar del triple de capacidad.")
            )
        }
        if (!currentPreview.isModeAvailable(mode, nowMillis)) {
            return Result.failure(QuotaExceededException(currentPreview.friendlyLimitMessageFor(mode, nowMillis)))
        }

        val maxPercent = currentPreview.maxPercent
        val startingFreshCycle = currentPreview.usedPercent <= 0L || currentPreview.isInRechargePhase(nowMillis)
        val nextWindowStart = if (startingFreshCycle) nowMillis else currentPreview.windowStartMillis
        val nextUsedPercent = if (startingFreshCycle) {
            mode.costPercent.coerceAtMost(maxPercent)
        } else {
            (currentPreview.usedPercent + mode.costPercent).coerceAtMost(maxPercent)
        }

        val nextCooldownStart = if (!startingFreshCycle && nextUsedPercent >= maxPercent) nowMillis else 0L
        val nextFastBlocked = if (nextUsedPercent >= maxPercent) {
            maxOf(currentPreview.fastBlockedUntilMillis, nowMillis + QuotaUsageMode.FAST.rechargeMillis)
        } else {
            currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.FAST, nowMillis)
        }
        val nextAutoBlocked = if (nextUsedPercent >= maxPercent) {
            maxOf(currentPreview.autoBlockedUntilMillis, nowMillis + QuotaUsageMode.AUTO.rechargeMillis)
        } else {
            currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.AUTO, nowMillis)
        }
        val nextDeepBlocked = if (nextUsedPercent >= maxPercent) {
            maxOf(currentPreview.deepBlockedUntilMillis, nowMillis + QuotaUsageMode.DEEP.rechargeMillis)
        } else {
            currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.DEEP, nowMillis)
        }

        val delta = if (startingFreshCycle) nextUsedPercent else (nextUsedPercent - currentPreview.usedPercent).coerceAtLeast(1L)
        val updated = currentPreview.copy(
            windowStartMillis = nextWindowStart,
            usedPercent = nextUsedPercent,
            cooldownStartMillis = nextCooldownStart,
            fastBlockedUntilMillis = nextFastBlocked,
            autoBlockedUntilMillis = nextAutoBlocked,
            deepBlockedUntilMillis = nextDeepBlocked,
            dailyUsedPercent = (baseDaily + delta).coerceAtMost(currentPreview.dailyLimitPercent),
            weeklyUsedPercent = (baseWeekly + delta).coerceAtMost(currentPreview.weeklyLimitPercent),
            textTurnsUsed = if (isVoice) currentPreview.textTurnsUsed else currentPreview.textTurnsUsed + 1L,
            voiceTurnsUsed = if (isVoice) currentPreview.voiceTurnsUsed + 1L else currentPreview.voiceTurnsUsed
        )
        val map = localQuotaState.value.toMutableMap()
        map[userId] = updated
        localQuotaState.value = map
        return Result.success(updated)
    }

    private suspend fun consumeTurn(
        userId: String,
        mode: QuotaUsageMode,
        isVoice: Boolean
    ): Result<DailyUsage> {
        if (isGuestOrOffline(userId)) {
            return consumeLocalTurn(userId, mode, isVoice)
        }
        val activeDb = db!!
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("quota_windows")
            .document("unified")

        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val nowMillis = System.currentTimeMillis()
            val todayKey = todayDateKey(Date(nowMillis))
            val weekKey = currentWeekKey(Date(nowMillis))

            val updatedUsage = activeDb.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    val initCost = mode.costPercent
                    val initTextTurns = if (isVoice) 0L else 1L
                    val initVoiceTurns = if (isVoice) 1L else 0L
                    val payload = mapOf(
                        "userId" to uid,
                        "windowStartMillis" to nowMillis,
                        "usedPercent" to initCost,
                        "maxPercent" to if (uid == "guest_local_user") 35L else 300L,
                        "cooldownStartMillis" to 0L,
                        "fastBlockedUntilMillis" to 0L,
                        "autoBlockedUntilMillis" to 0L,
                        "deepBlockedUntilMillis" to 0L,
                        "dateKey" to todayKey,
                        "dailyUsedPercent" to initCost,
                        "dailyLimitPercent" to DailyUsage.DEFAULT_DAILY_LIMIT_PERCENT,
                        "weekKey" to weekKey,
                        "weeklyUsedPercent" to initCost,
                        "weeklyLimitPercent" to DailyUsage.DEFAULT_WEEKLY_LIMIT_PERCENT,
                        "textTurnsUsed" to initTextTurns,
                        "voiceTurnsUsed" to initVoiceTurns,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.set(docRef, payload)
                    DailyUsage(
                        id = "unified",
                        userId = uid,
                        windowStartMillis = nowMillis,
                        usedPercent = initCost,
                        maxPercent = if (uid == "guest_local_user") 35L else 300L,
                        dateKey = todayKey,
                        dailyUsedPercent = initCost,
                        weekKey = weekKey,
                        weeklyUsedPercent = initCost,
                        textTurnsUsed = initTextTurns,
                        voiceTurnsUsed = initVoiceTurns
                    )
                } else {
                    val existingWinStart = snapshot.getLong("windowStartMillis") ?: 0L
                    val existingUsedPercent = snapshot.getLong("usedPercent") ?: 0L
                    val maxPercent = snapshot.getLong("maxPercent") ?: DailyUsage.DEFAULT_MAX_PERCENT
                    val existingCooldownStart = snapshot.getLong("cooldownStartMillis") ?: 0L
                    val existingFastBlocked = snapshot.getLong("fastBlockedUntilMillis") ?: 0L
                    val existingAutoBlocked = snapshot.getLong("autoBlockedUntilMillis") ?: 0L
                    val existingDeepBlocked = snapshot.getLong("deepBlockedUntilMillis") ?: 0L

                    val existingDateKey = snapshot.getString("dateKey").orEmpty()
                    val isNewDay = existingDateKey != todayKey
                    val baseDailyUsed = if (isNewDay) 0L else (snapshot.getLong("dailyUsedPercent") ?: 0L)
                    val dailyLimitPercent = snapshot.getLong("dailyLimitPercent") ?: DailyUsage.DEFAULT_DAILY_LIMIT_PERCENT

                    val existingWeekKey = snapshot.getString("weekKey").orEmpty()
                    val isNewWeek = existingWeekKey != weekKey
                    val baseWeeklyUsed = if (isNewWeek) 0L else (snapshot.getLong("weeklyUsedPercent") ?: 0L)
                    val weeklyLimitPercent = snapshot.getLong("weeklyLimitPercent") ?: DailyUsage.DEFAULT_WEEKLY_LIMIT_PERCENT

                    val baseTextTurns = snapshot.getLong("textTurnsUsed") ?: 0L
                    val baseVoiceTurns = snapshot.getLong("voiceTurnsUsed") ?: 0L

                    val currentPreview = DailyUsage(
                        id = "unified",
                        userId = uid,
                        windowStartMillis = existingWinStart,
                        usedPercent = existingUsedPercent,
                        maxPercent = maxPercent,
                        cooldownStartMillis = existingCooldownStart,
                        fastBlockedUntilMillis = existingFastBlocked,
                        autoBlockedUntilMillis = existingAutoBlocked,
                        deepBlockedUntilMillis = existingDeepBlocked,
                        dateKey = todayKey,
                        dailyUsedPercent = baseDailyUsed,
                        dailyLimitPercent = dailyLimitPercent,
                        weekKey = weekKey,
                        weeklyUsedPercent = baseWeeklyUsed,
                        weeklyLimitPercent = weeklyLimitPercent,
                        textTurnsUsed = baseTextTurns,
                        voiceTurnsUsed = baseVoiceTurns
                    )

                    if (!currentPreview.isModeAvailable(mode, nowMillis)) {
                        throw QuotaExceededException(currentPreview.friendlyLimitMessageFor(mode, nowMillis))
                    }

                    val startingFreshCycle = existingUsedPercent <= 0L || currentPreview.isInRechargePhase(nowMillis)
                    val nextWindowStart: Long
                    val nextUsedPercent: Long
                    val nextCooldownStart: Long
                    val nextFastBlocked: Long
                    val nextAutoBlocked: Long
                    val nextDeepBlocked: Long

                    if (startingFreshCycle) {
                        val carriedFast = currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.FAST, nowMillis)
                        val carriedAuto = currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.AUTO, nowMillis)
                        val carriedDeep = currentPreview.effectiveBlockedUntilFor(QuotaUsageMode.DEEP, nowMillis)

                        nextWindowStart = nowMillis
                        nextUsedPercent = mode.costPercent.coerceAtMost(maxPercent)
                        nextCooldownStart = 0L
                        nextFastBlocked = if (carriedFast > nowMillis) carriedFast else 0L
                        nextAutoBlocked = if (carriedAuto > nowMillis) carriedAuto else 0L
                        nextDeepBlocked = if (carriedDeep > nowMillis) carriedDeep else 0L
                    } else {
                        nextWindowStart = existingWinStart
                        nextUsedPercent = (existingUsedPercent + mode.costPercent).coerceAtMost(maxPercent)
                        if (nextUsedPercent >= maxPercent) {
                            nextCooldownStart = nowMillis
                            nextFastBlocked = maxOf(existingFastBlocked, nowMillis + QuotaUsageMode.FAST.rechargeMillis)
                            nextAutoBlocked = maxOf(existingAutoBlocked, nowMillis + QuotaUsageMode.AUTO.rechargeMillis)
                            nextDeepBlocked = maxOf(existingDeepBlocked, nowMillis + QuotaUsageMode.DEEP.rechargeMillis)
                        } else {
                            nextCooldownStart = 0L
                            nextFastBlocked = if (existingFastBlocked > nowMillis) existingFastBlocked else 0L
                            nextAutoBlocked = if (existingAutoBlocked > nowMillis) existingAutoBlocked else 0L
                            nextDeepBlocked = if (existingDeepBlocked > nowMillis) existingDeepBlocked else 0L
                        }
                    }

                    val consumedDelta = if (startingFreshCycle) {
                        nextUsedPercent
                    } else {
                        (nextUsedPercent - existingUsedPercent).coerceAtLeast(1L)
                    }
                    val nextDailyUsed = (baseDailyUsed + consumedDelta).coerceAtMost(dailyLimitPercent)
                    val nextWeeklyUsed = (baseWeeklyUsed + consumedDelta).coerceAtMost(weeklyLimitPercent)
                    val nextTextTurns = if (isVoice) baseTextTurns else baseTextTurns + 1L
                    val nextVoiceTurns = if (isVoice) baseVoiceTurns + 1L else baseVoiceTurns

                    val updateMap = mapOf(
                        "windowStartMillis" to nextWindowStart,
                        "usedPercent" to nextUsedPercent,
                        "cooldownStartMillis" to nextCooldownStart,
                        "fastBlockedUntilMillis" to nextFastBlocked,
                        "autoBlockedUntilMillis" to nextAutoBlocked,
                        "deepBlockedUntilMillis" to nextDeepBlocked,
                        "dateKey" to todayKey,
                        "dailyUsedPercent" to nextDailyUsed,
                        "weekKey" to weekKey,
                        "weeklyUsedPercent" to nextWeeklyUsed,
                        "textTurnsUsed" to nextTextTurns,
                        "voiceTurnsUsed" to nextVoiceTurns,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    transaction.update(docRef, updateMap)

                    currentPreview.copy(
                        windowStartMillis = nextWindowStart,
                        usedPercent = nextUsedPercent,
                        cooldownStartMillis = nextCooldownStart,
                        fastBlockedUntilMillis = nextFastBlocked,
                        autoBlockedUntilMillis = nextAutoBlocked,
                        deepBlockedUntilMillis = nextDeepBlocked,
                        dailyUsedPercent = nextDailyUsed,
                        weeklyUsedPercent = nextWeeklyUsed,
                        textTurnsUsed = nextTextTurns,
                        voiceTurnsUsed = nextVoiceTurns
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

        val storedDate = snapshot.getString("dateKey").orEmpty()
        val isNewDay = storedDate != todayKey
        val storedWeek = snapshot.getString("weekKey").orEmpty()
        val isNewWeek = storedWeek != weekKey

        return DailyUsage(
            id = snapshot.id,
            userId = snapshot.getString("userId") ?: userId,
            windowStartMillis = snapshot.getLong("windowStartMillis") ?: 0L,
            usedPercent = snapshot.getLong("usedPercent") ?: 0L,
            maxPercent = snapshot.getLong("maxPercent") ?: if (userId == "guest_local_user") 35L else 300L,
            cooldownStartMillis = snapshot.getLong("cooldownStartMillis") ?: 0L,
            fastBlockedUntilMillis = snapshot.getLong("fastBlockedUntilMillis") ?: 0L,
            autoBlockedUntilMillis = snapshot.getLong("autoBlockedUntilMillis") ?: 0L,
            deepBlockedUntilMillis = snapshot.getLong("deepBlockedUntilMillis") ?: 0L,
            dateKey = todayKey,
            dailyUsedPercent = if (isNewDay) 0L else (snapshot.getLong("dailyUsedPercent") ?: 0L),
            dailyLimitPercent = snapshot.getLong("dailyLimitPercent") ?: DailyUsage.DEFAULT_DAILY_LIMIT_PERCENT,
            weekKey = weekKey,
            weeklyUsedPercent = if (isNewWeek) 0L else (snapshot.getLong("weeklyUsedPercent") ?: 0L),
            weeklyLimitPercent = snapshot.getLong("weeklyLimitPercent") ?: DailyUsage.DEFAULT_WEEKLY_LIMIT_PERCENT,
            textTurnsUsed = snapshot.getLong("textTurnsUsed") ?: 0L,
            voiceTurnsUsed = snapshot.getLong("voiceTurnsUsed") ?: 0L
        )
    }

    private fun defaultUsage(userId: String): DailyUsage {
        val now = System.currentTimeMillis()
        val isGuest = userId == "guest_local_user" || userId.startsWith("guest_")
        return DailyUsage(
            id = "unified",
            userId = userId,
            windowStartMillis = now,
            usedPercent = 0L,
            maxPercent = if (isGuest) 35L else 300L,
            dateKey = todayDateKey(Date(now)),
            weekKey = currentWeekKey(Date(now))
        )
    }
}
