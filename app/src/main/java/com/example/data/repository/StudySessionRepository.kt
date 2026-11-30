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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudySessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAuthenticatedUser(expectedUserId: String): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a tus datos.")
        check(currentUid == expectedUserId) {
            "Sesión de usuario distinta; operación bloqueada."
        }
        return currentUid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users")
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
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        gradeLevel: String = "3° Secundaria",
        preferredSubject: SubjectArea = SubjectArea.MATEMATICA
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireAuthenticatedUser(userId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Estudiante" }.take(60)
                val safeGrade = gradeLevel.trim().ifBlank { "3° Secundaria" }.take(40)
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

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        gradeLevel: String,
        preferredSubject: SubjectArea
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            requireAuthenticatedUser(userId)
            val safeName = displayName.trim().ifBlank { "Estudiante" }.take(60)
            val safeGrade = gradeLevel.trim().ifBlank { "3° Secundaria" }.take(40)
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
        val path = "users/$userId/study_sessions"
        return db.collection("users")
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
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<StudyMessage>> {
        val path = "users/$userId/study_sessions/$sessionId/messages"
        return db.collection("users")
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
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun createSession(
        userId: String,
        title: String,
        subject: SubjectArea,
        mode: SessionMode
    ): Result<String> {
        val sessionsCol = db.collection("users").document(userId).collection("study_sessions")
        val docRef = sessionsCol.document()
        return try {
            val uid = requireAuthenticatedUser(userId)
            val safeTitle = title.trim().ifBlank { "Sesión de ${subject.shortName}" }.take(80)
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
        updatedTitle: String? = null,
        updatedSubject: SubjectArea? = null
    ): Result<Unit> {
        val sessionRef = db.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
        val messageRef = sessionRef.collection("messages").document()

        return try {
            val uid = requireAuthenticatedUser(userId)
            require(sessionId.isNotBlank()) { "El ID de sesión no puede estar vacío." }
            val safeContent = content.trim().ifBlank { "Consulta adjunta" }.take(8000)
            val safePreview = safeContent.replace("\n", " ").take(240)

            val batch = db.batch()
            val messagePayload = mapOf(
                "userId" to uid,
                "sender" to sender.name,
                "content" to safeContent,
                "pedagogicalMode" to pedagogicalMode.name,
                "hasImageAttachment" to hasImageAttachment,
                "createdAt" to FieldValue.serverTimestamp()
            )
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
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messageRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val sessionRef = db.collection("users")
            .document(userId)
            .collection("study_sessions")
            .document(sessionId)
        return try {
            requireAuthenticatedUser(userId)
            val messages = sessionRef.collection("messages").get().await()
            val batch = db.batch()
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
        val path = "users/$userId/library_items"
        return db.collection("users")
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
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun saveToLibrary(
        userId: String,
        title: String,
        content: String,
        subject: SubjectArea,
        sourceSessionId: String
    ): Result<String> {
        val colRef = db.collection("users").document(userId).collection("library_items")
        val docRef = colRef.document()
        return try {
            val uid = requireAuthenticatedUser(userId)
            val safeTitle = title.trim().ifBlank { "Apunte de ${subject.shortName}" }.take(100)
            val safeContent = content.trim().ifBlank { "Explicación guardada" }.take(4000)
            val safeSessionId = sourceSessionId.take(128)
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
        val docRef = db.collection("users")
            .document(userId)
            .collection("library_items")
            .document(itemId)
        return try {
            requireAuthenticatedUser(userId)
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
        val sessionsCol = db.collection("users").document(userId).collection("study_sessions")
        return try {
            requireAuthenticatedUser(userId)
            val sessions = sessionsCol.get().await()
            var deletedCount = 0
            for (sessionDoc in sessions.documents) {
                val msgs = sessionDoc.reference.collection("messages").get().await()
                val batch = db.batch()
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
        val userDoc = db.collection("users").document(userId)
        return try {
            requireAuthenticatedUser(userId)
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
