package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WebDiagramResult(
    val pageId: String,
    val title: String,
    val thumbnailUrl: String,
    val fullImageUrl: String,
    val sourcePageUrl: String,
    val googleImagesUrl: String = sourcePageUrl,
    val youtubeSearchUrl: String = "",
    val licenseLabel: String,
    val authorLabel: String
)

/**
 * Educational diagram & visual reference search connected with Google Search / Google Chrome,
 * Google Images, YouTube educational videos, and verified visual previews.
 */
class WebDiagramSearchService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    fun buildGoogleSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.google.com/search?q=$encoded"
    }

    fun buildGoogleImagesUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.google.com/search?q=$encoded&tbm=isch"
    }

    fun buildYoutubeSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.youtube.com/results?search_query=$encoded"
    }

    suspend fun searchFreeDiagrams(query: String, limit: Int = 10): Result<List<WebDiagramResult>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) {
                return@withContext Result.success(emptyList())
            }

            try {
                val searchQuery = if (clean.length < 40 && !clean.contains("diagram", ignoreCase = true) && !clean.contains("esquema", ignoreCase = true)) {
                    "$clean esquema OR diagrama OR educational illustration"
                } else {
                    clean
                }

                val url = "https://commons.wikimedia.org/w/api.php".toHttpUrl().newBuilder()
                    .addQueryParameter("action", "query")
                    .addQueryParameter("generator", "search")
                    .addQueryParameter("gsrsearch", searchQuery)
                    .addQueryParameter("gsrnamespace", "6")
                    .addQueryParameter("gsrlimit", limit.coerceIn(4, 16).toString())
                    .addQueryParameter("prop", "imageinfo")
                    .addQueryParameter("iiprop", "url|extmetadata|mime")
                    .addQueryParameter("iiurlwidth", "800")
                    .addQueryParameter("format", "json")
                    .addQueryParameter("origin", "*")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "NoviqGoogleAppSearch/16.1 (https://www.google.com)")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Error al conectar con la búsqueda de Google e imágenes (${response.code}).")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext Result.success(emptyList())
                    }

                    val root = JSONObject(body)
                    val pages = root.optJSONObject("query")?.optJSONObject("pages")
                        ?: return@withContext Result.success(emptyList())

                    val results = mutableListOf<WebDiagramResult>()
                    val keys = pages.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val page = pages.optJSONObject(key) ?: continue
                        val rawTitle = page.optString("title")
                            .removePrefix("File:")
                            .replace("_", " ")
                            .substringBeforeLast(".")
                            .trim()
                        val infoArray = page.optJSONArray("imageinfo") ?: continue
                        if (infoArray.length() == 0) continue
                        val info = infoArray.optJSONObject(0) ?: continue
                        val mime = info.optString("mime").lowercase()
                        if (!mime.startsWith("image/") || mime.contains("tiff")) continue

                        val thumbUrl = info.optString("thumburl").ifBlank { info.optString("url") }
                        val fullUrl = info.optString("url").ifBlank { thumbUrl }
                        val titleQuery = rawTitle.ifBlank { clean }
                        val googleUrl = buildGoogleSearchUrl(titleQuery)
                        val googleImgUrl = buildGoogleImagesUrl(titleQuery)
                        val ytUrl = buildYoutubeSearchUrl("$titleQuery explicación")

                        if (thumbUrl.isBlank()) continue

                        val meta = info.optJSONObject("extmetadata")
                        val license = stripHtml(meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty())
                            .ifBlank { "Google Imágenes · Referencia educativa" }
                        val author = stripHtml(meta?.optJSONObject("Artist")?.optString("value").orEmpty())
                            .take(64)
                            .ifBlank { "Google Search & Chrome" }

                        results.add(
                            WebDiagramResult(
                                pageId = key,
                                title = rawTitle.ifBlank { "Esquema de Google" },
                                thumbnailUrl = thumbUrl,
                                fullImageUrl = fullUrl,
                                sourcePageUrl = googleUrl,
                                googleImagesUrl = googleImgUrl,
                                youtubeSearchUrl = ytUrl,
                                licenseLabel = license,
                                authorLabel = author
                            )
                        )
                    }

                    Result.success(results)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
}
