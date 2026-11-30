package com.example.data.repository

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersionName: String,
        val latestVersionCode: Int,
        val downloadUrl: String,
        val releaseNotes: String
    ) : UpdateCheckResult
    data class Failed(val message: String, val fallbackWebUrl: String) : UpdateCheckResult
}

/**
 * Checks for the latest Noviq APK release metadata published on the configured official website
 * (expects `<webUrl>/version.json` or `<webUrl>/api/version.json`).
 */
class UpdateCheckRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun checkForUpdates(baseWebUrl: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanBase = baseWebUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("http://") && !cleanBase.startsWith("https://")) {
            return@withContext UpdateCheckResult.Failed(
                message = "La URL oficial configurada no es válida.",
                fallbackWebUrl = AppPreferences.DEFAULT_EXTERNAL_WEB_URL
            )
        }

        val candidates = listOf(
            "$cleanBase/version.json",
            "$cleanBase/api/version.json"
        )

        for (manifestUrl in candidates) {
            val attempt = runCatching {
                val request = Request.Builder()
                    .url(manifestUrl)
                    .header("User-Agent", "NoviqAndroid/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string().orEmpty()
                    if (!body.trimStart().startsWith("{")) return@runCatching null
                    val json = JSONObject(body)
                    val remoteCode = json.optInt("versionCode", -1)
                    val remoteName = json.optString("versionName").trim()
                    val apkUrl = json.optString("apkUrl").trim()
                        .ifBlank { json.optString("downloadUrl").trim() }
                        .ifBlank { cleanBase }
                    val notes = json.optString("notes").trim()
                        .ifBlank { json.optString("releaseNotes").trim() }

                    if (remoteName.isBlank() && remoteCode <= 0) return@runCatching null

                    val hasNewer = (remoteCode > BuildConfig.VERSION_CODE) ||
                        (remoteCode <= 0 && remoteName.isNotBlank() && compareSemVer(remoteName, BuildConfig.VERSION_NAME) > 0)

                    if (hasNewer) {
                        UpdateCheckResult.UpdateAvailable(
                            latestVersionName = remoteName.ifBlank { "v$remoteCode" },
                            latestVersionCode = if (remoteCode > 0) remoteCode else BuildConfig.VERSION_CODE + 1,
                            downloadUrl = apkUrl,
                            releaseNotes = notes
                        )
                    } else {
                        UpdateCheckResult.UpToDate(
                            currentVersionName = BuildConfig.VERSION_NAME,
                            currentVersionCode = BuildConfig.VERSION_CODE
                        )
                    }
                }
            }.getOrNull()

            if (attempt != null) {
                return@withContext attempt
            }
        }

        return@withContext UpdateCheckResult.Failed(
            message = "No se encontró manifiesto automático en la web oficial; puedes abrir el sitio para verificar manualmente.",
            fallbackWebUrl = cleanBase
        )
    }

    private fun compareSemVer(remote: String, local: String): Int {
        val rParts = remote.trimStart('v', 'V').split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = local.trimStart('v', 'V').split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
