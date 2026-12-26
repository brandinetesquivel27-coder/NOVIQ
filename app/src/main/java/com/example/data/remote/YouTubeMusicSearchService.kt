package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FocusTrack(
    val id: String,
    val videoId: String,
    val title: String,
    val channel: String,
    val durationLabel: String = "",
    val thumbnailUrl: String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
)

data class ResolvedAudioStream(
    val url: String,
    val mimeType: String,
    val durationSeconds: Float = 0f,
    val requestHeaders: Map<String, String> = emptyMap(),
    val sourceLabel: String = "YouTube Music"
)

object YouTubeMusicSearchService {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val IOS_INNERTUBE_USER_AGENT =
        "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X)"
    private const val ANDROID_VR_USER_AGENT =
        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    private const val ANDROID_MUSIC_USER_AGENT =
        "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14; es_US) gzip"

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.in.projectsegfau.lt",
        "https://api.piped.private.coffee"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de"
    )

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(14, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    val curatedFocusTracks: List<FocusTrack> = listOf(
        FocusTrack(
            id = "curated_spyair_orange",
            videoId = "B0A0R19fA4I",
            title = "SPYAIR - Orange",
            channel = "SPYAIR Official",
            durationLabel = "3:56"
        ),
        FocusTrack(
            id = "curated_piano_focus",
            videoId = "5qap5aO4i9A",
            title = "Calm Study Piano & Ambient Focus",
            channel = "Chilled Study",
            durationLabel = "32:10"
        ),
        FocusTrack(
            id = "curated_ghibli_piano",
            videoId = "3NycM9lYdRI",
            title = "Studio Ghibli Relaxing Piano Collection",
            channel = "Piano Atelier",
            durationLabel = "45:20"
        ),
        FocusTrack(
            id = "curated_lofi_girl",
            videoId = "jfKfPfyJRdk",
            title = "lofi hip hop radio · beats to relax/study to",
            channel = "Lofi Girl",
            durationLabel = "En vivo"
        ),
        FocusTrack(
            id = "curated_synthwave_study",
            videoId = "4xDzrJKXOOY",
            title = "synthwave radio · chill synth / retro beats",
            channel = "Lofi Girl Synthwave",
            durationLabel = "En vivo"
        ),
        FocusTrack(
            id = "curated_anime_chill",
            videoId = "rUxyKA_-grg",
            title = "lofi hip hop radio · beats to sleep/chill to",
            channel = "Lofi Girl",
            durationLabel = "En vivo"
        )
    )

    private val watchRegex = Regex("[?&]v=([A-Za-z0-9_-]{11})")
    private val shortUrlRegex =
        Regex("(?:youtu\\.be/|(?:music\\.|m\\.|www\\.)?youtube\\.com/(?:embed|shorts|live|v)/)([A-Za-z0-9_-]{11})")
    private val rawIdRegex = Regex("^[A-Za-z0-9_-]{11}$")

    fun extractYouTubeVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (rawIdRegex.matches(trimmed)) return trimmed
        watchRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        shortUrlRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    suspend fun searchYouTube(rawQuery: String): Result<List<FocusTrack>> = withContext(Dispatchers.IO) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) {
            return@withContext Result.success(curatedFocusTracks)
        }

        val directId = extractYouTubeVideoId(clean)
        if (directId != null) {
            val resolved = fetchOEmbedTrack(directId)
            return@withContext Result.success(listOf(resolved))
        }

        var lastError: Throwable? = null

        // 1. YouTube Music InnerTube (songs & music tracks)
        runCatching { searchInnerTubeYouTubeMusic(clean) }
            .onSuccess { if (it.isNotEmpty()) return@withContext Result.success(it) }
            .onFailure { lastError = it }

        // 2. YouTube Main InnerTube WEB Search API
        runCatching { searchInnerTubeYouTubeWeb(clean) }
            .onSuccess { if (it.isNotEmpty()) return@withContext Result.success(it) }
            .onFailure { lastError = it }

        // 3. YouTube Desktop HTML results fallback (handles consent cookie + escaped/raw ytInitialData)
        runCatching { searchYouTubeDesktopHtml(clean) }
            .onSuccess { if (it.isNotEmpty()) return@withContext Result.success(it) }
            .onFailure { lastError = it }

        // 4. Public Piped / Invidious JSON search fallback
        runCatching { searchViaPipedOrInvidious(clean) }
            .onSuccess { if (it.isNotEmpty()) return@withContext Result.success(it) }
            .onFailure { lastError = it }

        // 5. Offline match against curated catalog ONLY if it genuinely matches the user query
        val matchedOffline = filterCuratedMatches(clean)
        if (matchedOffline.isNotEmpty()) {
            return@withContext Result.success(matchedOffline)
        }

        val message = lastError?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "No se encontraron canciones para «$clean». Verifica tu conexión o prueba otro título."
        Result.failure(IllegalStateException(message))
    }

    suspend fun resolvePlayableAudioStream(videoId: String): Result<ResolvedAudioStream> =
        withContext(Dispatchers.IO) {
            val cleanId = videoId.trim()
            if (!rawIdRegex.matches(cleanId)) {
                return@withContext Result.failure(IllegalArgumentException("Identificador de pista inválido"))
            }

            var lastError: Throwable? = null

            // 1. YouTube InnerTube iOS client (provides direct non-ciphered AAC/MP4/HLS audio URLs)
            runCatching { fetchInnerTubeIosStream(cleanId) }
                .onSuccess { if (it != null) return@withContext Result.success(it) }
                .onFailure { lastError = it }

            // 2. YouTube InnerTube Android VR client
            runCatching { fetchInnerTubeAndroidVrStream(cleanId) }
                .onSuccess { if (it != null) return@withContext Result.success(it) }
                .onFailure { lastError = it }

            // 3. YouTube InnerTube Android Music client
            runCatching { fetchInnerTubeAndroidMusicStream(cleanId) }
                .onSuccess { if (it != null) return@withContext Result.success(it) }
                .onFailure { lastError = it }

            // 4. Public Piped audio stream fallback
            runCatching { fetchPipedAudioStream(cleanId) }
                .onSuccess { if (it != null) return@withContext Result.success(it) }
                .onFailure { lastError = it }

            // 5. Public Invidious audio stream fallback
            runCatching { fetchInvidiousAudioStream(cleanId) }
                .onSuccess { if (it != null) return@withContext Result.success(it) }
                .onFailure { lastError = it }

            Result.failure(
                lastError ?: IllegalStateException("No se pudo obtener el flujo de audio de esta pista.")
            )
        }

    private fun searchInnerTubeYouTubeMusic(query: String): List<FocusTrack> {
        val bodyJson = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20241127.01.00")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
            put("query", query)
            // Focus on songs/music results in YouTube Music when possible
            put("params", "EgWKAQIIAWoMEAMQBBAJEAoQBRAREBA%3D")
        }.toString()

        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("YouTube Music API devolvió ${resp.code}")
            val text = resp.body?.string().orEmpty()
            val songResults = parseInnerTubeSearchJson(text)
            if (songResults.isNotEmpty()) return songResults
        }

        // Retry YouTube Music search without filter param so videos/remixes/covers also appear
        val broadBodyJson = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20241127.01.00")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
            put("query", query)
        }.toString()

        val broadReq = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
            .post(broadBodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
            .build()

        client.newCall(broadReq).execute().use { resp ->
            if (!resp.isSuccessful) error("YouTube Music API devolvió ${resp.code}")
            return parseInnerTubeSearchJson(resp.body?.string().orEmpty())
        }
    }

    private fun searchInnerTubeYouTubeWeb(query: String): List<FocusTrack> {
        val bodyJson = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", "2.20241126.01.00")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
            put("query", query)
            put("params", "EgIQAQ%3D%3D")
        }.toString()

        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .header("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("YouTube Web API devolvió ${resp.code}")
            return parseInnerTubeSearchJson(resp.body?.string().orEmpty())
        }
    }

    private fun searchYouTubeDesktopHtml(query: String): List<FocusTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://www.youtube.com/results?search_query=$encoded&sp=EgIQAQ%253D%253D&hl=es")
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
            .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+667; PREF=hl=es&gl=US")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("YouTube devolvió código ${resp.code}")
            val html = resp.body?.string().orEmpty()
            return parseYouTubeSearchHtml(html)
        }
    }

    private fun searchViaPipedOrInvidious(query: String): List<FocusTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        for (baseUrl in pipedInstances) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/search?q=$encoded&filter=music_songs")
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    parsePipedSearchJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return found
        }

        for (baseUrl in invidiousInstances) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/api/v1/search?q=$encoded&type=video")
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    parseInvidiousSearchJson(resp.body?.string().orEmpty())
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return found
        }
        return emptyList()
    }

    private fun fetchInnerTubeIosStream(videoId: String): ResolvedAudioStream? {
        val bodyJson = JSONObject().apply {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "IOS")
                    put("clientVersion", "19.45.4")
                    put("deviceMake", "Apple")
                    put("deviceModel", "iPhone16,2")
                    put("osName", "iOS")
                    put("osVersion", "18.1.0.22B83")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
        }.toString()

        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", IOS_INNERTUBE_USER_AGENT)
            .header("Content-Type", "application/json")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return parseInnerTubePlayerJson(
                jsonText = resp.body?.string().orEmpty(),
                headers = mapOf("User-Agent" to IOS_INNERTUBE_USER_AGENT)
            )
        }
    }

    private fun fetchInnerTubeAndroidVrStream(videoId: String): ResolvedAudioStream? {
        val bodyJson = JSONObject().apply {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID_VR")
                    put("clientVersion", "1.60.19")
                    put("deviceMake", "Oculus")
                    put("deviceModel", "Quest 3")
                    put("androidSdkVersion", 32)
                    put("osName", "Android")
                    put("osVersion", "12L")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
        }.toString()

        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", ANDROID_VR_USER_AGENT)
            .header("Content-Type", "application/json")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return parseInnerTubePlayerJson(
                jsonText = resp.body?.string().orEmpty(),
                headers = mapOf("User-Agent" to ANDROID_VR_USER_AGENT)
            )
        }
    }

    private fun fetchInnerTubeAndroidMusicStream(videoId: String): ResolvedAudioStream? {
        val bodyJson = JSONObject().apply {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "ANDROID_MUSIC")
                    put("clientVersion", "7.29.52")
                    put("androidSdkVersion", 34)
                    put("osName", "Android")
                    put("osVersion", "14")
                    put("hl", "es")
                    put("gl", "US")
                })
            })
        }.toString()

        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("User-Agent", ANDROID_MUSIC_USER_AGENT)
            .header("Origin", "https://music.youtube.com")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return parseInnerTubePlayerJson(
                jsonText = resp.body?.string().orEmpty(),
                headers = mapOf("User-Agent" to ANDROID_MUSIC_USER_AGENT)
            )
        }
    }

    private fun fetchPipedAudioStream(videoId: String): ResolvedAudioStream? {
        for (baseUrl in pipedInstances) {
            val resolved = runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/streams/$videoId")
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val dur = obj.optDouble("duration", 0.0).toFloat().coerceAtLeast(0f)
                    val audioArr = obj.optJSONArray("audioStreams") ?: JSONArray()
                    val bestAudio = selectBestStreamObject(audioArr, preferredMimePrefix = "audio/mp4")
                        ?: selectBestStreamObject(audioArr, preferredMimePrefix = "audio/")
                    val url = bestAudio?.optString("url").orEmpty().trim()
                    if (url.startsWith("http")) {
                        ResolvedAudioStream(
                            url = url,
                            mimeType = bestAudio?.optString("mimeType").orEmpty().ifBlank { "audio/mp4" },
                            durationSeconds = dur,
                            sourceLabel = "YouTube Music (Piped)"
                        )
                    } else {
                        val hls = obj.optString("hls").trim()
                        if (hls.startsWith("http")) {
                            ResolvedAudioStream(
                                url = hls,
                                mimeType = "application/x-mpegURL",
                                durationSeconds = dur,
                                sourceLabel = "YouTube Music Live"
                            )
                        } else null
                    }
                }
            }.getOrNull()
            if (resolved != null) return resolved
        }
        return null
    }

    private fun fetchInvidiousAudioStream(videoId: String): ResolvedAudioStream? {
        for (baseUrl in invidiousInstances) {
            val resolved = runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/api/v1/videos/$videoId")
                    .header("User-Agent", DESKTOP_USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val dur = obj.optDouble("lengthSeconds", 0.0).toFloat().coerceAtLeast(0f)
                    val adaptive = obj.optJSONArray("adaptiveFormats") ?: JSONArray()
                    val bestAudio = selectBestInvidiousAudio(adaptive)
                    val url = bestAudio?.optString("url").orEmpty().trim()
                    if (url.startsWith("http")) {
                        ResolvedAudioStream(
                            url = url,
                            mimeType = bestAudio?.optString("type").orEmpty().ifBlank { "audio/mp4" },
                            durationSeconds = dur,
                            sourceLabel = "YouTube Music"
                        )
                    } else null
                }
            }.getOrNull()
            if (resolved != null) return resolved
        }
        return null
    }

    internal fun parseInnerTubePlayerJson(
        jsonText: String,
        headers: Map<String, String> = emptyMap()
    ): ResolvedAudioStream? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val streamingData = root.optJSONObject("streamingData") ?: return null
        val durationSec = root.optJSONObject("videoDetails")
            ?.optString("lengthSeconds")
            ?.toFloatOrNull()
            ?.coerceAtLeast(0f)
            ?: 0f

        val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
        val formats = streamingData.optJSONArray("formats") ?: JSONArray()

        // Prefer direct AAC MP4 audio (most reliable with Android MediaPlayer), then WebM audio, then muxed MP4
        val candidate = selectBestStreamObject(adaptive, preferredMimePrefix = "audio/mp4")
            ?: selectBestStreamObject(adaptive, preferredMimePrefix = "audio/webm")
            ?: selectBestStreamObject(formats, preferredMimePrefix = "video/mp4")

        val directUrl = candidate?.optString("url").orEmpty().trim()
        if (directUrl.startsWith("http")) {
            val approxDur = candidate?.optString("approxDurationMs")?.toLongOrNull()
                ?.let { it / 1000f } ?: durationSec
            return ResolvedAudioStream(
                url = directUrl,
                mimeType = candidate?.optString("mimeType").orEmpty().ifBlank { "audio/mp4" },
                durationSeconds = maxOf(durationSec, approxDur),
                requestHeaders = headers
            )
        }

        val hlsUrl = streamingData.optString("hlsManifestUrl").trim()
        if (hlsUrl.startsWith("http")) {
            return ResolvedAudioStream(
                url = hlsUrl,
                mimeType = "application/x-mpegURL",
                durationSeconds = durationSec,
                requestHeaders = headers,
                sourceLabel = "YouTube Music En vivo"
            )
        }
        return null
    }

    private fun selectBestStreamObject(array: JSONArray, preferredMimePrefix: String): JSONObject? {
        var best: JSONObject? = null
        var bestBitrate = -1L
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            if (!url.startsWith("http")) continue
            val mime = obj.optString("mimeType").lowercase()
            if (!mime.startsWith(preferredMimePrefix)) continue
            val bitrate = obj.optLong("bitrate", obj.optLong("averageBitrate", 0L))
            if (bitrate >= bestBitrate) {
                bestBitrate = bitrate
                best = obj
            }
        }
        return best
    }

    private fun selectBestInvidiousAudio(array: JSONArray): JSONObject? {
        var best: JSONObject? = null
        var bestBitrate = -1L
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            val type = obj.optString("type").lowercase()
            if (!url.startsWith("http") || !type.startsWith("audio/")) continue
            val score = (if (type.startsWith("audio/mp4")) 10_000_000L else 0L) +
                obj.optString("bitrate").toLongOrNull().let { it ?: 0L }
            if (score > bestBitrate) {
                bestBitrate = score
                best = obj
            }
        }
        return best
    }

    private fun fetchOEmbedTrack(videoId: String): FocusTrack {
        return runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val title = obj.optString("title").trim().ifBlank { "Pista de YouTube Music ($videoId)" }
                    val author = obj.optString("author_name").trim().ifBlank { "YouTube Music" }
                    FocusTrack(
                        id = "yt_${videoId}_${System.currentTimeMillis()}",
                        videoId = videoId,
                        title = title,
                        channel = author,
                        durationLabel = "YouTube Music",
                        thumbnailUrl = obj.optString("thumbnail_url").trim()
                            .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                    )
                } else {
                    FocusTrack(
                        id = "yt_${videoId}_${System.currentTimeMillis()}",
                        videoId = videoId,
                        title = "Pista de YouTube Music ($videoId)",
                        channel = "YouTube Music",
                        durationLabel = "Enlace directo"
                    )
                }
            }
        }.getOrElse {
            FocusTrack(
                id = "yt_${videoId}_${System.currentTimeMillis()}",
                videoId = videoId,
                title = "Pista de YouTube Music ($videoId)",
                channel = "YouTube Music",
                durationLabel = "Enlace directo"
            )
        }
    }

    internal fun parseInnerTubeSearchJson(jsonText: String): List<FocusTrack> {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
        val tracks = mutableListOf<FocusTrack>()
        val seenIds = mutableSetOf<String>()
        collectVideoRenderers(root, tracks, seenIds, maxCount = 20)
        return tracks
    }

    internal fun parseYouTubeSearchHtml(html: String): List<FocusTrack> {
        val markerRegex = Regex("(?:var\\s+)?ytInitialData\\s*=\\s*")
        val match = markerRegex.find(html)
        if (match != null) {
            val valueStart = match.range.last + 1
            val trimmedStart = html.indexOfFirstNonWhitespace(valueStart)
            if (trimmedStart >= 0) {
                when (html[trimmedStart]) {
                    '{' -> {
                        val jsonText = extractBalancedJsonObject(html, trimmedStart)
                        if (jsonText != null) {
                            val fromJson = parseInnerTubeSearchJson(jsonText)
                            if (fromJson.isNotEmpty()) return fromJson
                        }
                    }
                    '\'', '"' -> {
                        val quote = html[trimmedStart]
                        val endQuote = findClosingJsQuote(html, trimmedStart + 1, quote)
                        if (endQuote > trimmedStart) {
                            val rawEscaped = html.substring(trimmedStart + 1, endQuote)
                            val decoded = unescapeJsLiteral(rawEscaped)
                            val fromJson = parseInnerTubeSearchJson(decoded)
                            if (fromJson.isNotEmpty()) return fromJson
                        }
                    }
                }
            }
        }
        return emptyList()
    }

    private fun parsePipedSearchJson(jsonText: String): List<FocusTrack> {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val results = mutableListOf<FocusTrack>()
        val seen = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val url = item.optString("url")
            val vid = extractYouTubeVideoId(url) ?: continue
            if (!seen.add(vid)) continue
            val title = item.optString("title").trim().ifBlank { continue }
            val uploader = item.optString("uploaderName").trim().ifBlank { "YouTube Music" }
            val durSec = item.optLong("duration", -1L)
            val durLabel = if (durSec > 0) formatDurationSeconds(durSec) else if (durSec == -1L) "En vivo" else ""
            val thumb = item.optString("thumbnail").trim()
                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
            results.add(
                FocusTrack(
                    id = "yt_${vid}_piped_$i",
                    videoId = vid,
                    title = title,
                    channel = uploader,
                    durationLabel = durLabel,
                    thumbnailUrl = thumb
                )
            )
            if (results.size >= 20) break
        }
        return results
    }

    private fun parseInvidiousSearchJson(jsonText: String): List<FocusTrack> {
        val items = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val results = mutableListOf<FocusTrack>()
        val seen = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val vid = item.optString("videoId").trim()
            if (!rawIdRegex.matches(vid) || !seen.add(vid)) continue
            val title = item.optString("title").trim().ifBlank { continue }
            val author = item.optString("author").trim().ifBlank { "YouTube" }
            val durSec = item.optLong("lengthSeconds", 0L)
            val durLabel = if (durSec > 0) formatDurationSeconds(durSec) else "En vivo"
            val thumbs = item.optJSONArray("videoThumbnails")
            val thumb = thumbs?.optJSONObject(0)?.optString("url").orEmpty()
                .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
            results.add(
                FocusTrack(
                    id = "yt_${vid}_inv_$i",
                    videoId = vid,
                    title = title,
                    channel = author,
                    durationLabel = durLabel,
                    thumbnailUrl = thumb
                )
            )
            if (results.size >= 20) break
        }
        return results
    }

    private fun String.indexOfFirstNonWhitespace(start: Int): Int {
        for (i in start until length) {
            if (!this[i].isWhitespace()) return i
        }
        return -1
    }

    private fun findClosingJsQuote(source: String, start: Int, quote: Char): Int {
        var escaped = false
        val limit = (start + 900_000).coerceAtMost(source.length)
        for (i in start until limit) {
            val c = source[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\') {
                escaped = true
                continue
            }
            if (c == quote) return i
        }
        return -1
    }

    private fun unescapeJsLiteral(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                val next = raw[i + 1]
                when (next) {
                    'x' -> {
                        if (i + 3 < raw.length) {
                            val code = raw.substring(i + 2, i + 4).toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 4
                                continue
                            }
                        }
                    }
                    'u' -> {
                        if (i + 5 < raw.length) {
                            val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                                continue
                            }
                        }
                    }
                    '\\' -> { sb.append('\\'); i += 2; continue }
                    '"' -> { sb.append('"'); i += 2; continue }
                    '\'' -> { sb.append('\''); i += 2; continue }
                    'n' -> { sb.append('\n'); i += 2; continue }
                    'r' -> { sb.append('\r'); i += 2; continue }
                    't' -> { sb.append('\t'); i += 2; continue }
                }
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }

    private fun extractBalancedJsonObject(source: String, startIndex: Int): String? {
        var depth = 0
        var inString = false
        var escaped = false
        val maxEnd = (startIndex + 1_200_000).coerceAtMost(source.length)
        for (i in startIndex until maxEnd) {
            val c = source[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{') depth++
                else if (c == '}') {
                    depth--
                    if (depth == 0) {
                        return source.substring(startIndex, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun collectVideoRenderers(
        node: Any?,
        out: MutableList<FocusTrack>,
        seenIds: MutableSet<String>,
        maxCount: Int
    ) {
        if (out.size >= maxCount || node == null) return
        when (node) {
            is JSONObject -> {
                // 1. Standard / Mobile YouTube video renderer
                val vr = node.optJSONObject("videoRenderer")
                    ?: node.optJSONObject("compactVideoRenderer")
                    ?: node.optJSONObject("videoWithContextRenderer")
                if (vr != null) {
                    val videoId = vr.optString("videoId").trim()
                    if (rawIdRegex.matches(videoId) && seenIds.add(videoId)) {
                        val title = extractTextField(
                            vr.optJSONObject("title") ?: vr.optJSONObject("headline")
                        ).ifBlank { "Pista $videoId" }
                        val channel = extractTextField(
                            vr.optJSONObject("ownerText")
                                ?: vr.optJSONObject("longBylineText")
                                ?: vr.optJSONObject("shortBylineText")
                        ).ifBlank { "YouTube" }
                        val duration = extractTextField(vr.optJSONObject("lengthText"))
                            .ifBlank { "En vivo" }
                        val thumb = extractBestThumbnailUrl(
                            vr.optJSONObject("thumbnail")
                                ?.optJSONArray("thumbnails")
                        ).ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                        out.add(
                            FocusTrack(
                                id = "yt_${videoId}_${out.size}",
                                videoId = videoId,
                                title = title,
                                channel = channel,
                                durationLabel = duration,
                                thumbnailUrl = thumb
                            )
                        )
                    }
                }

                // 2. YouTube Music InnerTube track renderer
                val musicItem = node.optJSONObject("musicResponsiveListItemRenderer")
                if (musicItem != null) {
                    parseMusicResponsiveItem(musicItem)?.let { parsed ->
                        if (seenIds.add(parsed.videoId)) {
                            out.add(parsed.copy(id = "ytm_${parsed.videoId}_${out.size}"))
                        }
                    }
                }

                val keys = node.keys()
                while (keys.hasNext() && out.size < maxCount) {
                    val key = keys.next()
                    collectVideoRenderers(node.opt(key), out, seenIds, maxCount)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= maxCount) break
                    collectVideoRenderers(node.opt(i), out, seenIds, maxCount)
                }
            }
        }
    }

    private fun parseMusicResponsiveItem(item: JSONObject): FocusTrack? {
        val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")?.trim()
            ?.takeIf { rawIdRegex.matches(it) }
            ?: findNestedVideoId(item)
            ?: return null

        val flexCols = item.optJSONArray("flexColumns") ?: JSONArray()
        val title = flexCols.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.let { extractTextField(it) }
            .orEmpty()
            .ifBlank { "Pista $videoId" }

        val secondaryRuns = flexCols.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")

        val metaParts = buildList {
            if (secondaryRuns != null) {
                for (i in 0 until secondaryRuns.length()) {
                    val part = secondaryRuns.optJSONObject(i)?.optString("text")?.trim().orEmpty()
                    if (part.isNotEmpty() && part != "•" && part != "·") {
                        add(part)
                    }
                }
            }
        }

        val durationRegex = Regex("^\\d{1,2}:\\d{2}(?::\\d{2})?$")
        val duration = metaParts.lastOrNull { durationRegex.matches(it) }.orEmpty()
        val channel = metaParts.firstOrNull {
            !durationRegex.matches(it) &&
                !it.equals("Canción", ignoreCase = true) &&
                !it.equals("Song", ignoreCase = true) &&
                !it.equals("Video", ignoreCase = true)
        } ?: "YouTube Music"

        val thumb = extractBestThumbnailUrl(
            item.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
        ).ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }

        return FocusTrack(
            id = "ytm_$videoId",
            videoId = videoId,
            title = title,
            channel = channel,
            durationLabel = duration,
            thumbnailUrl = thumb
        )
    }

    private fun findNestedVideoId(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                val direct = node.optString("videoId").trim()
                if (rawIdRegex.matches(direct)) return direct
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    findNestedVideoId(node.opt(key))?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    findNestedVideoId(node.opt(i))?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractBestThumbnailUrl(thumbnails: JSONArray?): String {
        if (thumbnails == null || thumbnails.length() == 0) return ""
        return thumbnails.optJSONObject(thumbnails.length() - 1)
            ?.optString("url")
            ?.trim()
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            .orEmpty()
    }

    private fun extractTextField(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText").trim()
        if (simple.isNotEmpty()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            val part = runs.optJSONObject(i)?.optString("text").orEmpty()
            sb.append(part)
        }
        return sb.toString().trim()
    }

    private fun formatDurationSeconds(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val mins = (s % 3600L) / 60L
        val secs = s % 60L
        return if (hours > 0) "%d:%02d:%02d".format(hours, mins, secs) else "%d:%02d".format(mins, secs)
    }

    private fun filterCuratedMatches(query: String): List<FocusTrack> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()
        return curatedFocusTracks.filter { track ->
            val hay = "${track.title} ${track.channel}".lowercase()
            tokens.any { hay.contains(it) }
        }
    }
}
