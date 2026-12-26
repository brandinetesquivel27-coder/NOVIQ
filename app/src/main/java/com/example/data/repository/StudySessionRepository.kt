package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.LibraryItem
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.SessionMode
import com.example.data.model.StudyMessage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudySessionRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private companion object {
        val guestProfiles = MutableStateFlow<Map<String, UserProfile>>(emptyMap())
        val guestSessions = MutableStateFlow<Map<String, List<StudySession>>>(emptyMap())
        val guestMessages = MutableStateFlow<Map<String, List<StudyMessage>>>(emptyMap())
        val guestLibrary = MutableStateFlow<Map<String, List<LibraryItem>>>(emptyMap())
    }

    private fun isGuestOrOffline(userId: String): Boolean {
        val uid = auth?.currentUser?.uid
        return userId == "guest_local_user" || db == null || uid == null || uid != userId
    }

    private fun requireAuthenticatedFirestore(expectedUserId: String): Pair<FirebaseFirestore, String> {
        val activeDb = db ?: throw IllegalStateException("Firestore no disponible en modo local.")
        val currentUid = auth?.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a tus datos.")
        check(currentUid == expectedUserId) {
            "Sesión de usuario distinta; operación bloqueada."
        }
        return activeDb to currentUid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        if (isGuestOrOffline(userId)) {
            return guestProfiles.map { map ->
                map[userId] ?: UserProfile(
                    userId = userId,
                    displayName = if (userId == "guest_local_user") "Estudiante Invitado" else "Estudiante",
                    gradeLevel = "3° Secundaria",
                    preferredSubject = SubjectArea.MATEMATICA.name
                )
            }
        }
        val activeDb = db!!
        val path = "users/$userId"
        return activeDb.collection("users")
            .document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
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
                emit(guestProfiles.value[userId])
            }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        gradeLevel: String = "3° Secundaria",
        preferredSubject: SubjectArea = SubjectArea.MATEMATICA
    ): Result<Unit> {
        val safeName = displayName.trim().ifBlank { "Estudiante" }.take(60)
        val safeGrade = gradeLevel.trim().ifBlank { "3° Secundaria" }.take(40)
        if (isGuestOrOffline(userId)) {
            val current = guestProfiles.value.toMutableMap()
            if (!current.containsKey(userId)) {
                current[userId] = UserProfile(
                    userId = userId,
                    displayName = safeName,
                    gradeLevel = safeGrade,
                    preferredSubject = preferredSubject.name,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                guestProfiles.value = current
            }
            return Result.success(Unit)
        }
        val activeDb = db!!
        val docRef = activeDb.collection("users").document(userId)
        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gradeLevel" to safeGrade,
                    "preferredSubject" to preferredSubject.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Connects to a pre-existing user profile by UID without overwriting or duplicating it.
     * If this is the user's first sign-in on Noviq (document does not exist), initializes their
     * Firestore profile once and migrates any local guest sessions, messages, and library notes.
     *
     * @return Result(true) if an existing cloud profile was loaded, Result(false) if newly initialized.
     */
    suspend fun connectAuthenticatedAccount(
        userId: String,
        googleDisplayName: String,
        gradeLevel: String = "3° Secundaria",
        preferredSubject: SubjectArea = SubjectArea.MATEMATICA
    ): Result<Boolean> {
        val guestId = "guest_local_user"
        val guestProfile = guestProfiles.value[guestId]
        val safeName = googleDisplayName.trim()
            .ifBlank { guestProfile?.displayName?.takeIf { it != "Estudiante Invitado" }.orEmpty() }
            .ifBlank { "Estudiante" }
            .take(60)
        val safeGrade = (guestProfile?.gradeLevel?.takeIf { it.isNotBlank() } ?: gradeLevel).take(40)
        val safeSubject = SubjectArea.fromRaw(guestProfile?.preferredSubject ?: preferredSubject.name)

        if (isGuestOrOffline(userId)) {
            ensureUserProfile(userId, safeName, safeGrade, safeSubject)
            return Result.success(false)
        }

        val activeDb = db!!
        val docRef = activeDb.collection("users").document(userId)
        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                // Pre-existing Noviq account: load cloud data cleanly without overwriting or duplicating
                Result.success(true)
            } else {
                // First time in Noviq: create profile once and migrate local guest sessions/library
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gradeLevel" to safeGrade,
                    "preferredSubject" to safeSubject.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                val localGuestSessions = guestSessions.value[guestId].orEmpty()
                localGuestSessions.asReversed().forEach { localSession ->
                    val localMsgs = guestMessages.value["$guestId:${localSession.id}"].orEmpty()
                    val newSessionId = createSession(
                        userId = uid,
                        title = localSession.title,
                        subject = SubjectArea.fromRaw(localSession.subject),
                        mode = SessionMode.fromRaw(localSession.mode)
                    ).getOrNull()
                    if (!newSessionId.isNullOrBlank()) {
                        localMsgs.forEach { msg ->
                            appendMessage(
                                userId = uid,
                                sessionId = newSessionId,
                                sender = MessageSender.fromRaw(msg.sender),
                                content = msg.content,
                                pedagogicalMode = PedagogicalMode.fromRaw(msg.pedagogicalMode),
                                hasImageAttachment = msg.hasImageAttachment
                            )
                        }
                    }
                }

                val localGuestLibrary = guestLibrary.value[guestId].orEmpty()
                localGuestLibrary.asReversed().forEach { item ->
                    saveToLibrary(
                        userId = uid,
                        title = item.title,
                        content = item.content,
                        subject = SubjectArea.fromRaw(item.subject),
                        sourceSessionId = ""
                    )
                }

                // Clear temporary guest bucket after successful migration
                val sMap = guestSessions.value.toMutableMap()
                sMap.remove(guestId)
                guestSessions.value = sMap
                val mMap = guestMessages.value.toMutableMap()
                mMap.keys.filter { it.startsWith("$guestId:") }.forEach { mMap.remove(it) }
                guestMessages.value = mMap
                val lMap = guestLibrary.value.toMutableMap()
                lMap.remove(guestId)
                guestLibrary.value = lMap
                val pMap = guestProfiles.value.toMutableMap()
                pMap.remove(guestId)
                guestProfiles.value = pMap

                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        gradeLevel: String,
        preferredSubject: SubjectArea
    ): Result<Unit> {
        val safeName = displayName.trim().ifBlank { "Estudiante" }.take(60)
        val safeGrade = gradeLevel.trim().ifBlank { "3° Secundaria" }.take(40)
        if (isGuestOrOffline(userId)) {
            val current = guestProfiles.value.toMutableMap()
            val prev = current[userId] ?: UserProfile(userId = userId)
            current[userId] = prev.copy(
                userId = userId,
                displayName = safeName,
                gradeLevel = safeGrade,
                preferredSubject = preferredSubject.name,
                updatedAt = Timestamp.now()
            )
            guestProfiles.value = current
            return Result.success(Unit)
        }
        val activeDb = db!!
        val docRef = activeDb.collection("users").document(userId)
        return try {
            requireAuthenticatedFirestore(userId)
            docRef.update(
                mapOf(
                    "displayName" to safeName,
                    "gradeLevel" to safeGrade,
                    "preferredSubject" to preferredSubject.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeSessions(userId: String): Flow<List<StudySession>> {
        if (isGuestOrOffline(userId)) {
            return guestSessions.map { it[userId].orEmpty() }
        }
        val activeDb = db!!
        val path = "users/$userId/study_sessions"
        return activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StudySession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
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
                emit(guestSessions.value[userId].orEmpty())
            }
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<StudyMessage>> {
        if (isGuestOrOffline(userId)) {
            val key = "$userId:$sessionId"
            return guestMessages.map { it[key].orEmpty() }
        }
        val activeDb = db!!
        val path = "users/$userId/study_sessions/$sessionId/messages"
        return activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StudyMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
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
                emit(guestMessages.value["$userId:$sessionId"].orEmpty())
            }
    }

    suspend fun createSession(
        userId: String,
        title: String,
        subject: SubjectArea,
        mode: SessionMode
    ): Result<String> {
        val safeTitle = title.trim().ifBlank { "Sesión de ${subject.shortName}" }.take(80)
        if (isGuestOrOffline(userId)) {
            val newId = "local_${UUID.randomUUID().toString().take(12)}"
            val now = Timestamp.now()
            val newSession = StudySession(
                id = newId,
                userId = userId,
                title = safeTitle,
                subject = subject.name,
                mode = mode.name,
                messageCount = 0L,
                lastPreview = "",
                createdAt = now,
                updatedAt = now
            )
            val currentMap = guestSessions.value.toMutableMap()
            val list = currentMap[userId].orEmpty().toMutableList()
            list.add(0, newSession)
            currentMap[userId] = list
            guestSessions.value = currentMap
            return Result.success(newId)
        }
        val activeDb = db!!
        val sessionsCol = activeDb.collection("users").document(userId).collection("study_sessions")
        val docRef = sessionsCol.document()
        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "subject" to subject.name,
                "mode" to mode.name,
                "messageCount" to 0L,
                "lastPreview" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        userId: String,
        sessionId: String,
        sender: MessageSender,
        content: String,
        pedagogicalMode: PedagogicalMode,
        hasImageAttachment: Boolean = false,
        isEdited: Boolean = false,
        wasVoiceInput: Boolean = false,
        visualGuidePath: String = "",
        visualGuideCaption: String = "",
        visualGuideError: String = "",
        visualGuideSvg: String = "",
        updatedTitle: String? = null,
        updatedSubject: SubjectArea? = null
    ): Result<Unit> = appendMessageWithId(
        userId = userId,
        sessionId = sessionId,
        sender = sender,
        content = content,
        pedagogicalMode = pedagogicalMode,
        hasImageAttachment = hasImageAttachment,
        isEdited = isEdited,
        wasVoiceInput = wasVoiceInput,
        visualGuidePath = visualGuidePath,
        visualGuideCaption = visualGuideCaption,
        visualGuideError = visualGuideError,
        visualGuideSvg = visualGuideSvg,
        updatedTitle = updatedTitle,
        updatedSubject = updatedSubject
    ).map { }

    suspend fun appendMessageWithId(
        userId: String,
        sessionId: String,
        sender: MessageSender,
        content: String,
        pedagogicalMode: PedagogicalMode,
        hasImageAttachment: Boolean = false,
        isEdited: Boolean = false,
        wasVoiceInput: Boolean = false,
        visualGuidePath: String = "",
        visualGuideCaption: String = "",
        visualGuideError: String = "",
        visualGuideSvg: String = "",
        updatedTitle: String? = null,
        updatedSubject: SubjectArea? = null
    ): Result<String> {
        val safeContent = content.trim().ifBlank { "Consulta adjunta" }.take(8000)
        val safePreview = safeContent.replace("\n", " ").take(240)
        val safeGuidePath = visualGuidePath.trim().take(512)
        val safeGuideCaption = visualGuideCaption.trim().take(240)
        val safeGuideError = visualGuideError.trim().take(400)
        val safeGuideSvg = visualGuideSvg.trim().take(16000)
        if (isGuestOrOffline(userId)) {
            val key = "$userId:$sessionId"
            val now = Timestamp.now()
            val msgId = "msg_${UUID.randomUUID().toString().take(10)}"
            val msg = StudyMessage(
                id = msgId,
                userId = userId,
                sender = sender.name,
                content = safeContent,
                pedagogicalMode = pedagogicalMode.name,
                hasImageAttachment = hasImageAttachment,
                isEdited = isEdited,
                wasVoiceInput = wasVoiceInput,
                visualGuidePath = safeGuidePath,
                visualGuideCaption = safeGuideCaption,
                visualGuideError = safeGuideError,
                visualGuideSvg = safeGuideSvg,
                createdAt = now
            )
            val msgMap = guestMessages.value.toMutableMap()
            msgMap[key] = msgMap[key].orEmpty() + msg
            guestMessages.value = msgMap

            val sesMap = guestSessions.value.toMutableMap()
            val updatedList = sesMap[userId].orEmpty().map { s ->
                if (s.id == sessionId) {
                    s.copy(
                        messageCount = s.messageCount + 1L,
                        lastPreview = safePreview,
                        updatedAt = now,
                        title = if (!updatedTitle.isNullOrBlank()) updatedTitle.trim().take(80) else s.title,
                        subject = updatedSubject?.name ?: s.subject
                    )
                } else s
            }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            sesMap[userId] = updatedList
            guestSessions.value = sesMap
            return Result.success(msgId)
        }

        val activeDb = db!!
        val sessionRef = activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
        val messageRef = sessionRef.collection("messages").document()

        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            require(sessionId.isNotBlank()) { "El ID de sesión no puede estar vacío." }

            val batch = activeDb.batch()
            val messagePayload = buildMap<String, Any> {
                put("userId", uid)
                put("sender", sender.name)
                put("content", safeContent)
                put("pedagogicalMode", pedagogicalMode.name)
                put("hasImageAttachment", hasImageAttachment)
                if (isEdited) put("isEdited", true)
                if (wasVoiceInput) put("wasVoiceInput", true)
                if (safeGuidePath.isNotBlank()) put("visualGuidePath", safeGuidePath)
                if (safeGuideCaption.isNotBlank()) put("visualGuideCaption", safeGuideCaption)
                if (safeGuideError.isNotBlank()) put("visualGuideError", safeGuideError)
                if (safeGuideSvg.isNotBlank()) put("visualGuideSvg", safeGuideSvg)
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(messageRef, messagePayload)

            val sessionUpdate = buildMap<String, Any> {
                put("messageCount", FieldValue.increment(1L))
                put("lastPreview", safePreview)
                put("updatedAt", FieldValue.serverTimestamp())
                if (!updatedTitle.isNullOrBlank()) {
                    put("title", updatedTitle.trim().take(80))
                }
                if (updatedSubject != null) {
                    put("subject", updatedSubject.name)
                }
            }
            batch.update(sessionRef, sessionUpdate)
            batch.commit().await()
            Result.success(messageRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messageRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageVisualGuide(
        userId: String,
        sessionId: String,
        messageId: String,
        visualGuidePath: String = "",
        visualGuideCaption: String = "",
        visualGuideError: String = "",
        visualGuideSvg: String = ""
    ): Result<Unit> {
        val safeGuidePath = visualGuidePath.trim().take(512)
        val safeGuideCaption = visualGuideCaption.trim().take(240)
        val safeGuideError = visualGuideError.trim().take(400)
        val safeGuideSvg = visualGuideSvg.trim().take(16000)
        if (isGuestOrOffline(userId)) {
            val key = "$userId:$sessionId"
            val msgMap = guestMessages.value.toMutableMap()
            val updated = msgMap[key].orEmpty().map { m ->
                if (m.id == messageId) {
                    m.copy(
                        visualGuidePath = safeGuidePath,
                        visualGuideCaption = safeGuideCaption,
                        visualGuideError = safeGuideError,
                        visualGuideSvg = safeGuideSvg
                    )
                } else {
                    m
                }
            }
            msgMap[key] = updated
            guestMessages.value = msgMap
            return Result.success(Unit)
        }

        val activeDb = db!!
        val msgRef = activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
            .collection("messages")
            .document(messageId)
        return try {
            requireAuthenticatedFirestore(userId)
            msgRef.update(
                mapOf(
                    "visualGuidePath" to safeGuidePath,
                    "visualGuideCaption" to safeGuideCaption,
                    "visualGuideError" to safeGuideError,
                    "visualGuideSvg" to safeGuideSvg
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserMessageContent(
        userId: String,
        sessionId: String,
        messageId: String,
        newContent: String,
        markEdited: Boolean = true
    ): Result<Unit> {
        val safeContent = newContent.trim().ifBlank { "Consulta adjunta" }.take(8000)
        if (isGuestOrOffline(userId)) {
            val key = "$userId:$sessionId"
            val msgMap = guestMessages.value.toMutableMap()
            val updated = msgMap[key].orEmpty().map { m ->
                if (m.id == messageId) {
                    m.copy(content = safeContent, isEdited = markEdited)
                } else {
                    m
                }
            }
            msgMap[key] = updated
            guestMessages.value = msgMap
            return Result.success(Unit)
        }
        val activeDb = db!!
        val msgRef = activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
            .collection("messages")
            .document(messageId)
        return try {
            requireAuthenticatedFirestore(userId)
            msgRef.update(
                mapOf(
                    "content" to safeContent,
                    "isEdited" to markEdited
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun replaceOrAppendTutorReply(
        userId: String,
        sessionId: String,
        userMessageId: String,
        content: String,
        pedagogicalMode: PedagogicalMode,
        visualGuidePath: String = "",
        visualGuideCaption: String = "",
        visualGuideError: String = ""
    ): Result<Unit> = replaceOrAppendTutorReplyWithId(
        userId = userId,
        sessionId = sessionId,
        userMessageId = userMessageId,
        content = content,
        pedagogicalMode = pedagogicalMode,
        visualGuidePath = visualGuidePath,
        visualGuideCaption = visualGuideCaption,
        visualGuideError = visualGuideError
    ).map { }

    suspend fun replaceOrAppendTutorReplyWithId(
        userId: String,
        sessionId: String,
        userMessageId: String,
        content: String,
        pedagogicalMode: PedagogicalMode,
        visualGuidePath: String = "",
        visualGuideCaption: String = "",
        visualGuideError: String = ""
    ): Result<String> {
        val safeContent = content.trim().ifBlank { "Explicación actualizada" }.take(8000)
        val safePreview = safeContent.replace("\n", " ").take(240)
        val safeGuidePath = visualGuidePath.trim().take(512)
        val safeGuideCaption = visualGuideCaption.trim().take(240)
        val safeGuideError = visualGuideError.trim().take(400)
        if (isGuestOrOffline(userId)) {
            val key = "$userId:$sessionId"
            val msgMap = guestMessages.value.toMutableMap()
            val list = msgMap[key].orEmpty().toMutableList()
            val userIdx = list.indexOfFirst { it.id == userMessageId }
            val now = Timestamp.now()
            val nextIdx = if (userIdx >= 0) userIdx + 1 else -1
            if (nextIdx in list.indices && MessageSender.fromRaw(list[nextIdx].sender) == MessageSender.TUTOR) {
                val targetId = list[nextIdx].id
                list[nextIdx] = list[nextIdx].copy(
                    content = safeContent,
                    pedagogicalMode = pedagogicalMode.name,
                    isEdited = true,
                    visualGuidePath = safeGuidePath,
                    visualGuideCaption = safeGuideCaption,
                    visualGuideError = safeGuideError
                )
                msgMap[key] = list
                guestMessages.value = msgMap

                val sesMap = guestSessions.value.toMutableMap()
                sesMap[userId] = sesMap[userId].orEmpty().map { s ->
                    if (s.id == sessionId) s.copy(lastPreview = safePreview, updatedAt = now) else s
                }
                guestSessions.value = sesMap
                return Result.success(targetId)
            }
            return appendMessageWithId(
                userId = userId,
                sessionId = sessionId,
                sender = MessageSender.TUTOR,
                content = safeContent,
                pedagogicalMode = pedagogicalMode,
                isEdited = true,
                visualGuidePath = safeGuidePath,
                visualGuideCaption = safeGuideCaption,
                visualGuideError = safeGuideError
            )
        }

        val activeDb = db!!
        val sessionRef = activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
        return try {
            requireAuthenticatedFirestore(userId)
            val ordered = sessionRef.collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .await()
            val docs = ordered.documents
            val userIdx = docs.indexOfFirst { it.id == userMessageId }
            val nextDoc = if (userIdx >= 0 && userIdx + 1 < docs.size) docs[userIdx + 1] else null
            val isNextTutor = nextDoc?.getString("sender") == MessageSender.TUTOR.name
            if (nextDoc != null && isNextTutor) {
                val batch = activeDb.batch()
                val updatePayload = buildMap<String, Any> {
                    put("content", safeContent)
                    put("pedagogicalMode", pedagogicalMode.name)
                    put("isEdited", true)
                    put("visualGuidePath", safeGuidePath)
                    put("visualGuideCaption", safeGuideCaption)
                    put("visualGuideError", safeGuideError)
                }
                batch.update(nextDoc.reference, updatePayload)
                batch.update(
                    sessionRef,
                    mapOf(
                        "lastPreview" to safePreview,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(nextDoc.id)
            } else {
                appendMessageWithId(
                    userId = userId,
                    sessionId = sessionId,
                    sender = MessageSender.TUTOR,
                    content = safeContent,
                    pedagogicalMode = pedagogicalMode,
                    isEdited = true,
                    visualGuidePath = safeGuidePath,
                    visualGuideCaption = safeGuideCaption,
                    visualGuideError = safeGuideError
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, sessionRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        if (isGuestOrOffline(userId)) {
            val sesMap = guestSessions.value.toMutableMap()
            sesMap[userId] = sesMap[userId].orEmpty().filterNot { it.id == sessionId }
            guestSessions.value = sesMap
            val msgMap = guestMessages.value.toMutableMap()
            msgMap.remove("$userId:$sessionId")
            guestMessages.value = msgMap
            return Result.success(Unit)
        }
        val activeDb = db!!
        val sessionRef = activeDb.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
        return try {
            requireAuthenticatedFirestore(userId)
            val messages = sessionRef.collection("messages").get().await()
            val batch = activeDb.batch()
            messages.documents.forEach { batch.delete(it.reference) }
            batch.delete(sessionRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, sessionRef.path)
            Result.failure(e)
        }
    }

    fun observeLibraryItems(userId: String): Flow<List<LibraryItem>> {
        if (isGuestOrOffline(userId)) {
            return guestLibrary.map { it[userId].orEmpty() }
        }
        val activeDb = db!!
        val path = "users/$userId/library_items"
        return activeDb.collection("users")
            .document(userId)
            .collection("library_items")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LibraryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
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
                emit(guestLibrary.value[userId].orEmpty())
            }
    }

    suspend fun saveToLibrary(
        userId: String,
        title: String,
        content: String,
        subject: SubjectArea,
        sourceSessionId: String
    ): Result<String> {
        val safeTitle = title.trim().ifBlank { "Apunte de ${subject.shortName}" }.take(100)
        val safeContent = content.trim().ifBlank { "Explicación guardada" }.take(4000)
        val safeSessionId = sourceSessionId.take(128)
        if (isGuestOrOffline(userId)) {
            val newId = "lib_${UUID.randomUUID().toString().take(10)}"
            val item = LibraryItem(
                id = newId,
                userId = userId,
                title = safeTitle,
                content = safeContent,
                subject = subject.name,
                sourceSessionId = safeSessionId,
                createdAt = Timestamp.now()
            )
            val libMap = guestLibrary.value.toMutableMap()
            libMap[userId] = listOf(item) + libMap[userId].orEmpty()
            guestLibrary.value = libMap
            return Result.success(newId)
        }
        val activeDb = db!!
        val colRef = activeDb.collection("users").document(userId).collection("library_items")
        val docRef = colRef.document()
        return try {
            val (_, uid) = requireAuthenticatedFirestore(userId)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "content" to safeContent,
                "subject" to subject.name,
                "sourceSessionId" to safeSessionId,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryItem(userId: String, itemId: String): Result<Unit> {
        if (isGuestOrOffline(userId)) {
            val libMap = guestLibrary.value.toMutableMap()
            libMap[userId] = libMap[userId].orEmpty().filterNot { it.id == itemId }
            guestLibrary.value = libMap
            return Result.success(Unit)
        }
        val activeDb = db!!
        val docRef = activeDb.collection("users")
            .document(userId)
            .collection("library_items")
            .document(itemId)
        return try {
            requireAuthenticatedFirestore(userId)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearAllSessions(userId: String): Result<Int> {
        if (isGuestOrOffline(userId)) {
            val sesMap = guestSessions.value.toMutableMap()
            val count = sesMap[userId].orEmpty().size
            sesMap[userId] = emptyList()
            guestSessions.value = sesMap
            val msgMap = guestMessages.value.toMutableMap()
            msgMap.keys.filter { it.startsWith("$userId:") }.forEach { msgMap.remove(it) }
            guestMessages.value = msgMap
            return Result.success(count)
        }
        val activeDb = db!!
        val sessionsCol = activeDb.collection("users").document(userId).collection("study_sessions")
        return try {
            requireAuthenticatedFirestore(userId)
            val sessions = sessionsCol.get().await()
            var deletedCount = 0
            for (sessionDoc in sessions.documents) {
                val msgs = sessionDoc.reference.collection("messages").get().await()
                val batch = activeDb.batch()
                msgs.documents.forEach { batch.delete(it.reference) }
                batch.delete(sessionDoc.reference)
                batch.commit().await()
                deletedCount++
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, sessionsCol.path)
            Result.failure(e)
        }
    }

    suspend fun fetchBackupSnapshot(userId: String): Result<Pair<List<Pair<StudySession, List<StudyMessage>>>, List<LibraryItem>>> {
        if (isGuestOrOffline(userId)) {
            val sessionsWithMessages = guestSessions.value[userId].orEmpty().map { s ->
                s to guestMessages.value["$userId:${s.id}"].orEmpty()
            }
            val libItems = guestLibrary.value[userId].orEmpty()
            return Result.success(sessionsWithMessages to libItems)
        }
        val activeDb = db!!
        val userDoc = activeDb.collection("users").document(userId)
        return try {
            requireAuthenticatedFirestore(userId)
            val sessionsSnap = userDoc.collection("study_sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val sessionsWithMessages = sessionsSnap.documents.mapNotNull { doc ->
                val session = doc.toObject(StudySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@mapNotNull null
                val msgSnap = doc.reference.collection("messages")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .get()
                    .await()
                val msgs = msgSnap.toObjects(StudyMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                session to msgs
            }
            val libSnap = userDoc.collection("library_items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            val libItems = libSnap.toObjects(LibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(sessionsWithMessages to libItems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, userDoc.path)
            Result.failure(e)
        }
    }

    suspend fun restoreSessionWithMessages(
        userId: String,
        title: String,
        subject: SubjectArea,
        mode: SessionMode,
        messages: List<Triple<MessageSender, String, PedagogicalMode>>
    ): Result<String> {
        val created = createSession(userId, title, subject, mode)
        val sessionId = created.getOrNull() ?: return Result.failure(created.exceptionOrNull() ?: IllegalStateException("No se pudo restaurar sesión"))
        for ((sender, text, pMode) in messages) {
            appendMessage(
                userId = userId,
                sessionId = sessionId,
                sender = sender,
                content = text,
                pedagogicalMode = pMode
            )
        }
        return Result.success(sessionId)
    }
}
