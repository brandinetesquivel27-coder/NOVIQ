package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.SessionMode
import com.example.data.model.SubjectArea
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class BackupStats(
    val sessionsCount: Int,
    val libraryCount: Int,
    val timestampLabel: String
)

/**
 * Exports & restores full Noviq v15.1 student study backups (chats, library notes,
 * profile, and Liquid Glass / customization preferences) to/from:
 * 1) Student's Google Drive AppData folder (drive.appdata REST API v3)
 * 2) Local JSON document via Android Storage Access Framework
 */
class BackupRepository(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val sessionRepository: StudySessionRepository,
    private val studentToolsRepository: StudentToolsRepository? = null,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        const val BACKUP_FILENAME = "noviq_backup_v14_5.json"
    }

    suspend fun buildBackupJson(userId: String, userEmail: String?): Result<Pair<String, BackupStats>> {
        val snapshotResult = sessionRepository.fetchBackupSnapshot(userId)
        if (snapshotResult.isFailure) {
            return Result.failure(snapshotResult.exceptionOrNull() ?: IllegalStateException("Error leyendo historial"))
        }
        val (sessions, libraryItems) = snapshotResult.getOrThrow()
        val prefsJson = preferencesRepository.exportPreferencesJson()
        val now = System.currentTimeMillis()

        val sessionsArray = JSONArray()
        sessions.forEach { (session, msgs) ->
            val msgArray = JSONArray()
            msgs.forEach { msg ->
                msgArray.put(
                    JSONObject().apply {
                        put("sender", msg.sender)
                        put("content", msg.content)
                        put("pedagogicalMode", msg.pedagogicalMode)
                    }
                )
            }
            sessionsArray.put(
                JSONObject().apply {
                    put("title", session.title)
                    put("subject", session.subject)
                    put("mode", session.mode)
                    put("messages", msgArray)
                }
            )
        }

        val libraryArray = JSONArray()
        libraryItems.forEach { item ->
            libraryArray.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("content", item.content)
                    put("subject", item.subject)
                    put("sourceSessionId", item.sourceSessionId)
                }
            )
        }

        val root = JSONObject().apply {
            put("schema", "noviq_backup_v1")
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAtMillis", now)
            put("userEmail", userEmail.orEmpty())
            put("preferences", prefsJson)
            put("sessions", sessionsArray)
            put("libraryItems", libraryArray)
            studentToolsRepository?.let { repo ->
                put("studentTools", repo.exportToJsonObject(userId))
            }
        }

        val label = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(now))
        return Result.success(
            root.toString(2) to BackupStats(
                sessionsCount = sessions.size,
                libraryCount = libraryItems.size,
                timestampLabel = label
            )
        )
    }

    suspend fun restoreFromJson(userId: String, rawJson: String): Result<BackupStats> {
        return try {
            val root = JSONObject(rawJson)
            root.optJSONObject("preferences")?.let { prefsObj ->
                preferencesRepository.importPreferencesJson(prefsObj)
            }

            val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
            var restoredSessions = 0
            for (i in 0 until sessionsArr.length().coerceAtMost(25)) {
                val sObj = sessionsArr.optJSONObject(i) ?: continue
                val title = sObj.optString("title", "Sesión restaurada")
                val subject = SubjectArea.fromRaw(sObj.optString("subject"))
                val mode = SessionMode.fromRaw(sObj.optString("mode"))
                val msgArr = sObj.optJSONArray("messages") ?: JSONArray()
                val parsedMsgs = buildList {
                    for (j in 0 until msgArr.length().coerceAtMost(40)) {
                        val mObj = msgArr.optJSONObject(j) ?: continue
                        val sender = MessageSender.fromRaw(mObj.optString("sender"))
                        val content = mObj.optString("content").trim()
                        val pMode = PedagogicalMode.fromRaw(mObj.optString("pedagogicalMode"))
                        if (content.isNotBlank()) {
                            add(Triple(sender, content, pMode))
                        }
                    }
                }
                if (parsedMsgs.isNotEmpty()) {
                    sessionRepository.restoreSessionWithMessages(userId, title, subject, mode, parsedMsgs)
                    restoredSessions++
                }
            }

            val libArr = root.optJSONArray("libraryItems") ?: JSONArray()
            var restoredLib = 0
            for (i in 0 until libArr.length().coerceAtMost(40)) {
                val lObj = libArr.optJSONObject(i) ?: continue
                val title = lObj.optString("title").trim()
                val content = lObj.optString("content").trim()
                val subject = SubjectArea.fromRaw(lObj.optString("subject"))
                if (title.isNotBlank() && content.isNotBlank()) {
                    sessionRepository.saveToLibrary(
                        userId = userId,
                        title = title,
                        content = content,
                        subject = subject,
                        sourceSessionId = lObj.optString("sourceSessionId")
                    )
                    restoredLib++
                }
            }

            root.optJSONObject("studentTools")?.let { toolsObj ->
                studentToolsRepository?.importFromJsonObject(userId, toolsObj)
            }

            val label = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            preferencesRepository.setLastBackupSummary("Restaurado ($label): $restoredSessions chats, $restoredLib apuntes")
            Result.success(
                BackupStats(
                    sessionsCount = restoredSessions,
                    libraryCount = restoredLib,
                    timestampLabel = label
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("El archivo de respaldo no tiene un formato válido de Noviq."))
        }
    }

    suspend fun writeLocalBackupUri(uri: Uri, rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(rawJson.toByteArray(Charsets.UTF_8))
            } ?: error("No se pudo abrir el archivo de destino.")
        }
    }

    suspend fun readLocalBackupUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("No se pudo leer el archivo seleccionado.")
        }
    }

    suspend fun uploadToGoogleDrive(
        accessToken: String,
        userId: String,
        userEmail: String?
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        val built = buildBackupJson(userId, userEmail)
        if (built.isFailure) {
            return@withContext Result.failure(built.exceptionOrNull() ?: IllegalStateException("No se pudo preparar la copia."))
        }
        val (jsonPayload, stats) = built.getOrThrow()

        return@withContext try {
            val existingFileId = findExistingDriveBackupId(accessToken)
            val metadataJson = JSONObject().apply {
                put("name", BACKUP_FILENAME)
                if (existingFileId == null) {
                    put("parents", JSONArray().put("appDataFolder"))
                }
            }.toString()

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addPart(
                    metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                )
                .addPart(
                    jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType())
                )
                .build()

            val url = if (existingFileId != null) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")

            val req = if (existingFileId != null) {
                reqBuilder.patch(multipart).build()
            } else {
                reqBuilder.post(multipart).build()
            }

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Drive respondió con código ${resp.code}. Verifica los permisos de Drive.")
                    )
                }
            }
            preferencesRepository.setLastBackupSummary(
                "Nube de Google (${stats.timestampLabel}): ${stats.sessionsCount} chats, ${stats.libraryCount} apuntes"
            )
            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadAndRestoreFromDrive(
        accessToken: String,
        userId: String
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        try {
            val fileId = findExistingDriveBackupId(accessToken)
                ?: return@withContext Result.failure(
                    IllegalStateException("No encontramos una copia previa de Noviq en el almacenamiento en la nube de tu cuenta de Google.")
                )

            val downloadReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val jsonBody = client.newCall(downloadReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("No se pudo descargar el respaldo desde Drive (${resp.code}).")
                    )
                }
                resp.body?.string().orEmpty()
            }

            restoreFromJson(userId, jsonBody)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findExistingDriveBackupId(accessToken: String): String? {
        val listReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,name,modifiedTime)&q=name%3D%27$BACKUP_FILENAME%27")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(listReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        }
    }
}
