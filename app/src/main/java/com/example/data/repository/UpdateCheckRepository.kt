package com.example.data.repository

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersionName: String,
        val latestVersionCode: Int,
        val downloadUrl: String,
        val releaseNotes: String,
        val highlights: List<String> = emptyList(),
        val releaseTitle: String = "",
        val publishedDateLabel: String = "",
        val packageSizeLabel: String = ""
    ) : UpdateCheckResult
    data class Failed(val message: String, val fallbackWebUrl: String) : UpdateCheckResult
}

/**
 * Checks for the latest Noviq APK release metadata from official GitHub Releases
 * (`https://api.github.com/repos/<owner>/<repo>/releases/latest`) and falls back to
 * `<webUrl>/version.json`, `<webUrl>/api/version.json`, or `<webUrl>/updates.json`.
 */
class UpdateCheckRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun checkForUpdates(
        baseWebUrl: String,
        githubRepo: String = AppPreferences.DEFAULT_GITHUB_REPO
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanBase = baseWebUrl.trim().trimEnd('/').ifBlank {
            AppPreferences.DEFAULT_EXTERNAL_WEB_URL
        }
        val slug = extractGithubSlug(githubRepo)
        var serverRespondedWithoutNewPackage = false

        // 1. Check official GitHub Releases API when a real owner/repo is configured
        if (slug != null && !slug.equals(AppPreferences.DEFAULT_GITHUB_REPO, ignoreCase = true)) {
            val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
            val ghResult = runCatching {
                val request = Request.Builder()
                    .url(apiUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "NoviqAndroid/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.code == 404) {
                        serverRespondedWithoutNewPackage = true
                        return@runCatching null
                    }
                    if (!resp.isSuccessful) return@runCatching null
                    serverRespondedWithoutNewPackage = true
                    val body = resp.body?.string().orEmpty()
                    parseGithubReleaseJson(body, fallbackUrl = "https://github.com/$slug/releases/latest")
                }
            }.getOrNull()

            if (ghResult != null) {
                return@withContext ghResult
            }
        }

        if (!cleanBase.startsWith("http://") && !cleanBase.startsWith("https://")) {
            return@withContext UpdateCheckResult.Failed(
                message = "La URL oficial configurada no es válida.",
                fallbackWebUrl = AppPreferences.DEFAULT_EXTERNAL_WEB_URL
            )
        }

        // 2. Check official web manifest endpoints
        val candidates = listOf(
            "$cleanBase/version.json",
            "$cleanBase/api/version.json",
            "$cleanBase/updates.json"
        )

        for (manifestUrl in candidates) {
            val attempt = runCatching {
                val request = Request.Builder()
                    .url(manifestUrl)
                    .header("User-Agent", "NoviqAndroid/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                client.newCall(request).execute().use { resp ->
                    serverRespondedWithoutNewPackage = true
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string().orEmpty()
                    if (!body.trimStart().startsWith("{")) return@runCatching null
                    val json = JSONObject(body)
                    val remoteCode = json.optInt("versionCode", -1)
                    val remoteName = json.optString("versionName").trim()
                    val remoteTitle = json.optString("releaseTitle").trim()
                        .ifBlank { json.optString("title").trim() }
                    val publishedRaw = json.optString("publishedAt").trim()
                        .ifBlank { json.optString("date").trim() }
                    val sizeBytes = json.optLong("apkSizeBytes", -1L)
                        .takeIf { it > 0L } ?: json.optLong("sizeBytes", -1L)
                    val sizeText = if (sizeBytes > 0L) {
                        formatPackageSizeMb(sizeBytes)
                    } else {
                        json.optString("packageSize").trim().ifBlank { json.optString("size").trim() }
                    }
                    val apkUrl = json.optString("apkUrl").trim()
                        .ifBlank { json.optString("downloadUrl").trim() }
                        .ifBlank { cleanBase }
                    val notes = json.optString("notes").trim()
                        .ifBlank { json.optString("releaseNotes").trim() }
                    val highlightsArr = json.optJSONArray("highlights")
                        ?: json.optJSONArray("changelog")
                    val highlights = buildList {
                        if (highlightsArr != null) {
                            for (i in 0 until highlightsArr.length()) {
                                val line = highlightsArr.optString(i).trim()
                                if (line.isNotBlank()) add(line)
                            }
                        }
                    }

                    if (remoteName.isBlank() && remoteCode <= 0) return@runCatching null

                    val hasNewer = (remoteCode > BuildConfig.VERSION_CODE) ||
                        (remoteCode <= 0 && remoteName.isNotBlank() && compareSemVer(remoteName, BuildConfig.VERSION_NAME) > 0)

                    if (hasNewer) {
                        UpdateCheckResult.UpdateAvailable(
                            latestVersionName = remoteName.ifBlank { "v$remoteCode" },
                            latestVersionCode = if (remoteCode > 0) remoteCode else BuildConfig.VERSION_CODE + 1,
                            downloadUrl = apkUrl,
                            releaseNotes = notes,
                            highlights = highlights.ifEmpty { extractHighlightsFromNotes(notes) },
                            releaseTitle = remoteTitle,
                            publishedDateLabel = formatReleaseDateLabel(publishedRaw),
                            packageSizeLabel = sizeText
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

        // 3. Verify general connectivity to the official site: if reachable and no newer package manifest exists,
        //    confirm Noviq is up-to-date rather than showing an error banner.
        if (!serverRespondedWithoutNewPackage) {
            serverRespondedWithoutNewPackage = runCatching {
                val ping = Request.Builder()
                    .url(cleanBase)
                    .header("User-Agent", "NoviqAndroid/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()
                client.newCall(ping).execute().use { resp ->
                    resp.code in 200..499
                }
            }.getOrDefault(false)
        }

        if (serverRespondedWithoutNewPackage) {
            return@withContext UpdateCheckResult.UpToDate(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
        }

        return@withContext UpdateCheckResult.Failed(
            message = "No pudimos conectar con el servidor de actualizaciones. Revisa tu conexión o abre la Página Web oficial.",
            fallbackWebUrl = cleanBase
        )
    }

    fun extractGithubSlug(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("https://api.github.com/repos/")
            .removeSuffix("/releases/latest")
            .removeSuffix("/releases")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        return if (parts.size >= 2) "${parts[0]}/${parts[1]}" else null
    }

    fun parseGithubReleaseJson(
        body: String,
        fallbackUrl: String,
        localVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult? {
        if (!body.trimStart().startsWith("{")) return null
        val json = JSONObject(body)
        val tagName = json.optString("tag_name").trim()
        val releaseName = json.optString("name").trim()
        val displayVersion = tagName.ifBlank { releaseName }
        if (displayVersion.isBlank()) return null

        val htmlUrl = json.optString("html_url").trim().ifBlank { fallbackUrl }
        val notes = json.optString("body").trim()
        val publishedAt = json.optString("published_at").trim()
        val assets = json.optJSONArray("assets")
        var apkDownloadUrl = ""
        var apkSizeBytes = -1L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name").lowercase()
                val dl = asset.optString("browser_download_url").trim()
                if (assetName.endsWith(".apk") && dl.isNotBlank()) {
                    apkDownloadUrl = dl
                    apkSizeBytes = asset.optLong("size", -1L)
                    break
                }
            }
        }

        val isNewer = compareSemVer(displayVersion, localVersionName) > 0
        return if (isNewer) {
            UpdateCheckResult.UpdateAvailable(
                latestVersionName = displayVersion,
                latestVersionCode = BuildConfig.VERSION_CODE + 1,
                downloadUrl = apkDownloadUrl.ifBlank { htmlUrl },
                releaseNotes = notes,
                highlights = extractHighlightsFromNotes(notes),
                releaseTitle = releaseName.ifBlank { "Noviq $displayVersion" },
                publishedDateLabel = formatReleaseDateLabel(publishedAt),
                packageSizeLabel = formatPackageSizeMb(apkSizeBytes)
            )
        } else {
            UpdateCheckResult.UpToDate(
                currentVersionName = localVersionName,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
        }
    }

    internal fun formatPackageSizeMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    internal fun formatReleaseDateLabel(rawIso: String): String {
        val clean = rawIso.trim()
        if (clean.isBlank()) return ""
        val parserPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd"
        )
        val outFmt = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-ES"))
        for (pattern in parserPatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
                }.parse(clean)
            }.getOrNull()
            if (parsed != null) {
                return outFmt.format(parsed)
            }
        }
        return clean.take(10)
    }

    private fun extractHighlightsFromNotes(notes: String): List<String> {
        if (notes.isBlank()) return emptyList()
        return notes.lineSequence()
            .map { it.trim().trimStart('-', '*', '•', ' ').trim() }
            .filter { it.length >= 6 }
            .take(5)
            .toList()
    }

    internal fun compareSemVer(remote: String, local: String): Int {
        val rParts = extractVersionDigits(remote)
        val lParts = extractVersionDigits(local)
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun extractVersionDigits(raw: String): List<Int> {
        val token = Regex("""\d+(?:\.\d+)*""").find(raw)?.value.orEmpty()
        if (token.isBlank()) return listOf(0)
        return token.split('.').map { it.toIntOrNull() ?: 0 }
    }
}
