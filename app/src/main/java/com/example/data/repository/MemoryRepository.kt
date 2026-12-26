package com.example.data.repository

import android.content.Context
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.SubjectArea
import com.example.data.model.TutorMemoryItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.UUID

class MemoryRepository(
    context: Context? = null,
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private val prefs = context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val localMemoriesByUser = MutableStateFlow<Map<String, List<TutorMemoryItem>>>(emptyMap())

    private fun isGuestOrOffline(userId: String): Boolean {
        val uid = auth?.currentUser?.uid
        return userId == "guest_local_user" || db == null || uid == null || uid != userId
    }

    private fun loadLocal(userId: String): List<TutorMemoryItem> {
        val cached = localMemoriesByUser.value[userId]
        if (cached != null) return cached
        val raw = prefs?.getString("memories_$userId", null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else decodeMemoriesJson(raw, userId)
        val map = localMemoriesByUser.value.toMutableMap()
        map[userId] = parsed
        localMemoriesByUser.value = map
        return parsed
    }

    private fun saveLocal(userId: String, items: List<TutorMemoryItem>) {
        val sorted = items.sortedWith(
            compareByDescending<TutorMemoryItem> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
        ).take(MAX_MEMORIES_PER_USER)
        val map = localMemoriesByUser.value.toMutableMap()
        map[userId] = sorted
        localMemoriesByUser.value = map
        prefs?.edit()?.putString("memories_$userId", encodeMemoriesJson(sorted))?.apply()
    }

    fun observeMemories(userId: String): Flow<List<TutorMemoryItem>> {
        val initialLocal = loadLocal(userId)
        if (isGuestOrOffline(userId)) {
            return localMemoriesByUser.map { it[userId] ?: initialLocal }
        }
        val activeDb = db!!
        val path = "users/$userId/tutor_memories"
        val cloudFlow = activeDb.collection("users")
            .document(userId)
            .collection("tutor_memories")
            .orderBy("updatedAtMillis", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snapshot ->
                val remoteItems = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        TutorMemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                val merged = mergeMemories(remoteItems, loadLocal(userId))
                saveLocal(userId, merged)
                merged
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
                emit(loadLocal(userId))
            }

        return combine(
            localMemoriesByUser.map { it[userId] ?: initialLocal },
            cloudFlow
        ) { local, remote ->
            mergeMemories(remote, local)
        }
    }

    fun currentMemoriesSnapshot(userId: String): List<TutorMemoryItem> = loadLocal(userId)

    suspend fun upsertMemory(
        userId: String,
        topic: String,
        summary: String,
        subject: SubjectArea,
        masteryHint: String = "",
        isPinned: Boolean = false,
        sourceSessionId: String = ""
    ): Result<TutorMemoryItem> {
        val cleanTopic = topic.trim().ifBlank { "Tema de ${subject.shortName}" }.take(80)
        val cleanSummary = summary.trim().ifBlank { cleanTopic }.take(280)
        val cleanHint = masteryHint.trim().take(120)
        val now = System.currentTimeMillis()
        val existingList = loadLocal(userId)
        val existingMatch = existingList.firstOrNull {
            it.subject == subject.name &&
                normalizeText(it.topic) == normalizeText(cleanTopic)
        }
        val itemId = existingMatch?.id ?: "mem_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val item = TutorMemoryItem(
            id = itemId,
            userId = userId,
            topic = cleanTopic,
            summary = cleanSummary,
            subject = subject.name,
            masteryHint = cleanHint.ifBlank { existingMatch?.masteryHint.orEmpty() },
            isPinned = isPinned || (existingMatch?.isPinned == true),
            sourceSessionId = sourceSessionId.ifBlank { existingMatch?.sourceSessionId.orEmpty() }.take(128),
            updatedAtMillis = now,
            createdAt = existingMatch?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updatedList = listOf(item) + existingList.filterNot { it.id == itemId }
        saveLocal(userId, updatedList)

        if (isGuestOrOffline(userId)) {
            return Result.success(item)
        }
        return writeMemoryToFirestore(userId, item).map { item }
    }

    suspend fun togglePin(userId: String, memoryId: String): Result<Unit> {
        val list = loadLocal(userId)
        val target = list.firstOrNull { it.id == memoryId } ?: return Result.success(Unit)
        val now = System.currentTimeMillis()
        val updated = target.copy(isPinned = !target.isPinned, updatedAtMillis = now, updatedAt = Timestamp.now())
        saveLocal(userId, list.map { if (it.id == memoryId) updated else it })
        if (isGuestOrOffline(userId)) return Result.success(Unit)
        return writeMemoryToFirestore(userId, updated)
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val list = loadLocal(userId).filterNot { it.id == memoryId }
        saveLocal(userId, list)
        if (isGuestOrOffline(userId)) return Result.success(Unit)
        val activeDb = db!!
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("tutor_memories")
            .document(memoryId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun extractAndSaveFromTurn(
        userId: String,
        subject: SubjectArea,
        userPrompt: String,
        tutorReply: String,
        sessionId: String
    ): TutorMemoryItem? {
        val extracted = extractMemoryCandidate(
            subject = subject,
            userPrompt = userPrompt,
            tutorReply = tutorReply
        ) ?: return null
        return upsertMemory(
            userId = userId,
            topic = extracted.topic,
            summary = extracted.summary,
            subject = subject,
            masteryHint = extracted.masteryHint,
            sourceSessionId = sessionId
        ).getOrNull()
    }

    suspend fun syncLocalMemoriesToCloud(userId: String): Result<Int> {
        if (isGuestOrOffline(userId)) return Result.success(0)
        val localItems = loadLocal(userId)
        val guestItems = if (userId != "guest_local_user") loadLocal("guest_local_user") else emptyList()
        val combined = mergeMemories(localItems, guestItems.map { it.copy(userId = userId) })
        if (guestItems.isNotEmpty() && userId != "guest_local_user") {
            saveLocal("guest_local_user", emptyList())
        }
        saveLocal(userId, combined)
        var syncedCount = 0
        for (item in combined.take(40)) {
            if (writeMemoryToFirestore(userId, item.copy(userId = userId)).isSuccess) {
                syncedCount++
            }
        }
        return Result.success(syncedCount)
    }

    private suspend fun writeMemoryToFirestore(userId: String, item: TutorMemoryItem): Result<Unit> {
        val activeDb = db ?: return Result.success(Unit)
        val currentUid = auth?.currentUser?.uid
        if (currentUid == null || currentUid != userId) {
            return Result.failure(IllegalStateException("Sesión no autenticada para guardar memoria."))
        }
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("tutor_memories")
            .document(item.id)
        return try {
            val payload = mapOf(
                "userId" to currentUid,
                "topic" to item.topic.take(80),
                "summary" to item.summary.take(280),
                "subject" to item.subject,
                "masteryHint" to item.masteryHint.take(120),
                "isPinned" to item.isPinned,
                "sourceSessionId" to item.sourceSessionId.take(128),
                "updatedAtMillis" to item.updatedAtMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        private const val PREFS_NAME = "noviq_tutor_memory_store"
        private const val MAX_MEMORIES_PER_USER = 80

        private val CASUAL_PATTERNS = setOf(
            "hola", "hola como estas", "como estas", "buenos dias", "buenas tardes",
            "buenas noches", "gracias", "muchas gracias", "ok", "okay", "vale",
            "listo", "perfecto", "genial", "que tal", "saludos", "si", "no", "claro"
        )

        internal data class MemoryCandidate(
            val topic: String,
            val summary: String,
            val masteryHint: String
        )

        internal fun extractMemoryCandidate(
            subject: SubjectArea,
            userPrompt: String,
            tutorReply: String
        ): MemoryCandidate? {
            val cleanPrompt = userPrompt.trim()
            if (cleanPrompt.length < 14) return null
            val normalized = normalizeText(cleanPrompt)
            if (normalized in CASUAL_PATTERNS || normalized.split(' ').size < 3) {
                return null
            }
            val cleanedTopic = cleanPrompt
                .replace(Regex("^(expl[ií]came|resuelve|ay[uú]dame con|qu[eé] es|c[oó]mo se hace|por favor)\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("[¿?¡!]+"), "")
                .trim()
                .replaceFirstChar { it.uppercase() }
                .take(72)
                .ifBlank { cleanPrompt.take(72) }

            val firstUsefulLine = tutorReply
                .lineSequence()
                .map { it.replace("*", "").replace("#", "").trim() }
                .firstOrNull { line ->
                    line.length >= 20 &&
                        !normalizeText(line).startsWith("hola")
                }
                ?.take(220)
                ?: cleanPrompt.take(200)

            val mastery = when {
                "paso a paso" in normalized || "explica" in normalized -> "Concepto explicado en desarrollo"
                "formula" in normalized || "ecuacion" in normalized || "teorema" in normalized -> "Fórmula y procedimiento clave"
                "repaso" in normalized || "practica" in normalized || "examen" in normalized -> "Objetivo de práctica y examen"
                else -> "Tema estudiado en ${subject.shortName}"
            }
            return MemoryCandidate(
                topic = cleanedTopic,
                summary = firstUsefulLine,
                masteryHint = mastery
            )
        }

        fun filterMemories(
            items: List<TutorMemoryItem>,
            query: String,
            subjectFilter: SubjectArea?
        ): List<TutorMemoryItem> {
            val cleanQuery = normalizeText(query)
            return items.filter { item ->
                val matchesSubject = subjectFilter == null || item.subject == subjectFilter.name
                val matchesQuery = cleanQuery.isBlank() ||
                    normalizeText("${item.topic} ${item.summary} ${item.masteryHint}")
                        .contains(cleanQuery)
                matchesSubject && matchesQuery
            }
        }

        internal fun mergeMemories(
            primary: List<TutorMemoryItem>,
            secondary: List<TutorMemoryItem>
        ): List<TutorMemoryItem> {
            val byId = linkedMapOf<String, TutorMemoryItem>()
            (primary + secondary).forEach { item ->
                val existing = byId[item.id]
                if (existing == null || item.updatedAtMillis >= existing.updatedAtMillis) {
                    byId[item.id] = item
                }
            }
            return byId.values.sortedWith(
                compareByDescending<TutorMemoryItem> { it.isPinned }
                    .thenByDescending { it.updatedAtMillis }
            ).take(MAX_MEMORIES_PER_USER)
        }

        private fun encodeMemoriesJson(items: List<TutorMemoryItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("id", item.id)
                obj.put("userId", item.userId)
                obj.put("topic", item.topic)
                obj.put("summary", item.summary)
                obj.put("subject", item.subject)
                obj.put("masteryHint", item.masteryHint)
                obj.put("isPinned", item.isPinned)
                obj.put("sourceSessionId", item.sourceSessionId)
                obj.put("updatedAtMillis", item.updatedAtMillis)
                arr.put(obj)
            }
            return arr.toString()
        }

        private fun decodeMemoriesJson(raw: String, fallbackUid: String): List<TutorMemoryItem> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    add(
                        TutorMemoryItem(
                            id = id,
                            userId = obj.optString("userId", fallbackUid),
                            topic = obj.optString("topic"),
                            summary = obj.optString("summary"),
                            subject = obj.optString("subject", SubjectArea.MATEMATICA.name),
                            masteryHint = obj.optString("masteryHint"),
                            isPinned = obj.optBoolean("isPinned", false),
                            sourceSessionId = obj.optString("sourceSessionId"),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        private fun normalizeText(input: String): String {
            val norm = Normalizer.normalize(input, Normalizer.Form.NFD)
            return Regex("\\p{InCombiningDiacriticalMarks}+")
                .replace(norm, "")
                .lowercase()
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}
