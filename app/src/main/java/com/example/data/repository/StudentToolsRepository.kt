package com.example.data.repository

import android.content.Context
import com.example.data.model.FlashcardDraft
import com.example.data.model.FlashcardItem
import com.example.data.model.StudentToolsState
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.StudyTaskCategory
import com.example.data.model.StudyTaskItem
import com.example.data.model.SubjectArea
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class StudentToolsRepository(
    private val context: Context
) {
    private companion object {
        val stateMap = ConcurrentHashMap<String, MutableStateFlow<StudentToolsState>>()
    }

    private fun safeUserKey(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "guest_local_user" }

    private fun storageFile(userId: String): File =
        File(context.filesDir, "noviq_student_tools_${safeUserKey(userId)}.json")

    private fun getOrCreateStateFlow(userId: String): MutableStateFlow<StudentToolsState> {
        return stateMap.getOrPut(userId) {
            MutableStateFlow(readFromDisk(userId))
        }
    }

    fun observeState(userId: String): Flow<StudentToolsState> =
        getOrCreateStateFlow(userId).asStateFlow()

    fun currentState(userId: String): StudentToolsState =
        getOrCreateStateFlow(userId).value

    suspend fun addTask(
        userId: String,
        title: String,
        subject: SubjectArea,
        category: StudyTaskCategory,
        dueLabel: String,
        notes: String = "",
        reminderEnabled: Boolean = false
    ): StudyTaskItem {
        val safeTitle = title.trim().take(120)
        require(safeTitle.isNotBlank()) { "El título de la tarea no puede estar vacío." }
        val newItem = StudyTaskItem(
            id = "task_${UUID.randomUUID().toString().take(10)}",
            title = safeTitle,
            subject = subject,
            category = category,
            dueLabel = dueLabel.trim().ifBlank { "Hoy" }.take(40),
            notes = notes.trim().take(400),
            reminderEnabled = reminderEnabled,
            isCompleted = false,
            createdAtMillis = System.currentTimeMillis()
        )
        updateState(userId) { prev ->
            prev.copy(tasks = listOf(newItem) + prev.tasks)
        }
        return newItem
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String) {
        updateState(userId) { prev ->
            prev.copy(
                tasks = prev.tasks.map { task ->
                    if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
                }
            )
        }
    }

    suspend fun toggleTaskReminder(userId: String, taskId: String, enabled: Boolean) {
        updateState(userId) { prev ->
            prev.copy(
                tasks = prev.tasks.map { task ->
                    if (task.id == taskId) task.copy(reminderEnabled = enabled) else task
                }
            )
        }
    }

    suspend fun deleteTask(userId: String, taskId: String) {
        updateState(userId) { prev ->
            prev.copy(tasks = prev.tasks.filterNot { it.id == taskId })
        }
    }

    suspend fun addFlashcard(
        userId: String,
        term: String,
        definition: String,
        example: String = "",
        subject: SubjectArea
    ): FlashcardItem {
        val safeTerm = term.trim().take(100)
        val safeDef = definition.trim().take(500)
        require(safeTerm.isNotBlank() && safeDef.isNotBlank()) {
            "El concepto y su definición son obligatorios."
        }
        val flow = getOrCreateStateFlow(userId)
        val existing = flow.value.flashcards.firstOrNull {
            it.term.equals(safeTerm, ignoreCase = true) && it.subject == subject
        }
        if (existing != null) {
            return existing
        }
        val card = FlashcardItem(
            id = "card_${UUID.randomUUID().toString().take(10)}",
            term = safeTerm,
            definition = safeDef,
            example = example.trim().take(240),
            subject = subject,
            isMastered = false,
            reviewCount = 0,
            createdAtMillis = System.currentTimeMillis()
        )
        updateState(userId) { prev ->
            prev.copy(flashcards = listOf(card) + prev.flashcards)
        }
        return card
    }

    suspend fun addFlashcardsBatch(
        userId: String,
        drafts: List<FlashcardDraft>,
        subject: SubjectArea
    ): Int {
        if (drafts.isEmpty()) return 0
        var addedCount = 0
        updateState(userId) { prev ->
            val currentList = prev.flashcards.toMutableList()
            drafts.forEach { draft ->
                val safeTerm = draft.term.trim().take(100)
                val safeDef = draft.definition.trim().take(500)
                if (safeTerm.isNotBlank() && safeDef.isNotBlank()) {
                    val alreadyExists = currentList.any {
                        it.term.equals(safeTerm, ignoreCase = true) && it.subject == subject
                    }
                    if (!alreadyExists) {
                        currentList.add(
                            0,
                            FlashcardItem(
                                id = "card_${UUID.randomUUID().toString().take(10)}",
                                term = safeTerm,
                                definition = safeDef,
                                example = draft.example.trim().take(240),
                                subject = subject
                            )
                        )
                        addedCount++
                    }
                }
            }
            prev.copy(flashcards = currentList)
        }
        return addedCount
    }

    suspend fun toggleFlashcardMastered(userId: String, cardId: String) {
        updateState(userId) { prev ->
            prev.copy(
                flashcards = prev.flashcards.map { card ->
                    if (card.id == cardId) {
                        card.copy(
                            isMastered = !card.isMastered,
                            reviewCount = card.reviewCount + 1
                        )
                    } else {
                        card
                    }
                }
            )
        }
    }

    suspend fun recordFlashcardReview(userId: String, cardId: String) {
        updateState(userId) { prev ->
            prev.copy(
                flashcards = prev.flashcards.map { card ->
                    if (card.id == cardId) card.copy(reviewCount = card.reviewCount + 1) else card
                }
            )
        }
    }

    suspend fun deleteFlashcard(userId: String, cardId: String) {
        updateState(userId) { prev ->
            prev.copy(flashcards = prev.flashcards.filterNot { it.id == cardId })
        }
    }

    suspend fun saveSummary(userId: String, summary: StudySummaryResult) {
        updateState(userId) { prev ->
            val filtered = prev.summaries.filterNot { it.id == summary.id }
            prev.copy(summaries = (listOf(summary) + filtered).take(20))
        }
    }

    suspend fun deleteSummary(userId: String, summaryId: String) {
        updateState(userId) { prev ->
            prev.copy(summaries = prev.summaries.filterNot { it.id == summaryId })
        }
    }

    fun exportToJsonObject(userId: String): JSONObject {
        return serializeState(currentState(userId))
    }

    suspend fun importFromJsonObject(userId: String, obj: JSONObject): Pair<Int, Int> {
        val imported = parseState(obj)
        var addedTasks = 0
        var addedCards = 0
        updateState(userId) { prev ->
            val mergedTasks = prev.tasks.toMutableList()
            imported.tasks.forEach { t ->
                if (mergedTasks.none { it.id == t.id || (it.title.equals(t.title, true) && it.subject == t.subject) }) {
                    mergedTasks.add(t)
                    addedTasks++
                }
            }
            val mergedCards = prev.flashcards.toMutableList()
            imported.flashcards.forEach { c ->
                if (mergedCards.none { it.id == c.id || (it.term.equals(c.term, true) && it.subject == c.subject) }) {
                    mergedCards.add(c)
                    addedCards++
                }
            }
            val mergedSummaries = (prev.summaries + imported.summaries)
                .distinctBy { it.id }
                .take(20)
            prev.copy(
                tasks = mergedTasks,
                flashcards = mergedCards,
                summaries = mergedSummaries
            )
        }
        return addedTasks to addedCards
    }

    private suspend fun updateState(
        userId: String,
        transform: (StudentToolsState) -> StudentToolsState
    ) {
        val flow = getOrCreateStateFlow(userId)
        val updated = transform(flow.value)
        flow.value = updated
        withContext(Dispatchers.IO) {
            writeToDisk(userId, updated)
        }
    }

    private fun readFromDisk(userId: String): StudentToolsState {
        return runCatching {
            val file = storageFile(userId)
            if (!file.exists()) return StudentToolsState()
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return StudentToolsState()
            parseState(JSONObject(raw))
        }.getOrDefault(StudentToolsState())
    }

    private fun writeToDisk(userId: String, state: StudentToolsState) {
        runCatching {
            val file = storageFile(userId)
            file.parentFile?.mkdirs()
            file.writeText(serializeState(state).toString(), Charsets.UTF_8)
        }
    }

    private fun serializeState(state: StudentToolsState): JSONObject {
        val tasksArr = JSONArray().apply {
            state.tasks.forEach { task ->
                put(
                    JSONObject().apply {
                        put("id", task.id)
                        put("title", task.title)
                        put("subject", task.subject.name)
                        put("category", task.category.name)
                        put("dueLabel", task.dueLabel)
                        put("notes", task.notes)
                        put("reminderEnabled", task.reminderEnabled)
                        put("isCompleted", task.isCompleted)
                        put("createdAtMillis", task.createdAtMillis)
                    }
                )
            }
        }

        val cardsArr = JSONArray().apply {
            state.flashcards.forEach { card ->
                put(
                    JSONObject().apply {
                        put("id", card.id)
                        put("term", card.term)
                        put("definition", card.definition)
                        put("example", card.example)
                        put("subject", card.subject.name)
                        put("isMastered", card.isMastered)
                        put("reviewCount", card.reviewCount)
                        put("createdAtMillis", card.createdAtMillis)
                    }
                )
            }
        }

        val summariesArr = JSONArray().apply {
            state.summaries.forEach { summary ->
                put(
                    JSONObject().apply {
                        put("id", summary.id)
                        put("title", summary.title)
                        put("subject", summary.subject.name)
                        put("format", summary.format.name)
                        put("sourceText", summary.sourceText)
                        put("keyPoints", JSONArray(summary.keyPoints))
                        put(
                            "definitions",
                            JSONArray().apply {
                                summary.definitions.forEach { (term, def) ->
                                    put(JSONObject().apply {
                                        put("term", term)
                                        put("definition", def)
                                    })
                                }
                            }
                        )
                        put("examOutline", JSONArray(summary.examOutline))
                        put("quickTip", summary.quickTip)
                        put(
                            "flashcardSuggestions",
                            JSONArray().apply {
                                summary.flashcardSuggestions.forEach { d ->
                                    put(JSONObject().apply {
                                        put("term", d.term)
                                        put("definition", d.definition)
                                        put("example", d.example)
                                    })
                                }
                            }
                        )
                        put("createdAtMillis", summary.createdAtMillis)
                        put("isAiGenerated", summary.isAiGenerated)
                    }
                )
            }
        }

        return JSONObject().apply {
            put("tasks", tasksArr)
            put("flashcards", cardsArr)
            put("summaries", summariesArr)
        }
    }

    private fun parseState(root: JSONObject): StudentToolsState {
        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        val tasks = buildList {
            for (i in 0 until tasksArr.length()) {
                val obj = tasksArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                add(
                    StudyTaskItem(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        subject = SubjectArea.fromRaw(obj.optString("subject")),
                        category = StudyTaskCategory.fromRaw(obj.optString("category")),
                        dueLabel = obj.optString("dueLabel").ifBlank { "Hoy" },
                        notes = obj.optString("notes"),
                        reminderEnabled = obj.optBoolean("reminderEnabled", false),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val cardsArr = root.optJSONArray("flashcards") ?: JSONArray()
        val cards = buildList {
            for (i in 0 until cardsArr.length()) {
                val obj = cardsArr.optJSONObject(i) ?: continue
                val term = obj.optString("term").trim()
                val def = obj.optString("definition").trim()
                if (term.isBlank() || def.isBlank()) continue
                add(
                    FlashcardItem(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        term = term,
                        definition = def,
                        example = obj.optString("example"),
                        subject = SubjectArea.fromRaw(obj.optString("subject")),
                        isMastered = obj.optBoolean("isMastered", false),
                        reviewCount = obj.optInt("reviewCount", 0),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val summariesArr = root.optJSONArray("summaries") ?: JSONArray()
        val summaries = buildList {
            for (i in 0 until summariesArr.length()) {
                val obj = summariesArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val kpArr = obj.optJSONArray("keyPoints") ?: JSONArray()
                val keyPoints = buildList {
                    for (j in 0 until kpArr.length()) {
                        val s = kpArr.optString(j).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
                val defArr = obj.optJSONArray("definitions") ?: JSONArray()
                val defs = buildList {
                    for (j in 0 until defArr.length()) {
                        val dObj = defArr.optJSONObject(j) ?: continue
                        val t = dObj.optString("term").trim()
                        val d = dObj.optString("definition").trim()
                        if (t.isNotBlank() && d.isNotBlank()) add(t to d)
                    }
                }
                val outArr = obj.optJSONArray("examOutline") ?: JSONArray()
                val outline = buildList {
                    for (j in 0 until outArr.length()) {
                        val s = outArr.optString(j).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
                val sugArr = obj.optJSONArray("flashcardSuggestions") ?: JSONArray()
                val drafts = buildList {
                    for (j in 0 until sugArr.length()) {
                        val sObj = sugArr.optJSONObject(j) ?: continue
                        val t = sObj.optString("term").trim()
                        val d = sObj.optString("definition").trim()
                        val ex = sObj.optString("example").trim()
                        if (t.isNotBlank() && d.isNotBlank()) add(FlashcardDraft(t, d, ex))
                    }
                }
                add(
                    StudySummaryResult(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        subject = SubjectArea.fromRaw(obj.optString("subject")),
                        format = StudySummaryFormat.fromRaw(obj.optString("format")),
                        sourceText = obj.optString("sourceText"),
                        keyPoints = keyPoints,
                        definitions = defs,
                        examOutline = outline,
                        quickTip = obj.optString("quickTip"),
                        flashcardSuggestions = drafts,
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        isAiGenerated = obj.optBoolean("isAiGenerated", false)
                    )
                )
            }
        }

        return StudentToolsState(
            tasks = tasks,
            flashcards = cards,
            summaries = summaries
        )
    }
}
