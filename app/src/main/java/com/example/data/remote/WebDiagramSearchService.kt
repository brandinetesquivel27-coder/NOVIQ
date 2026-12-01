package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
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
 * Educational diagram & visual reference search powered exclusively by Google Search,
 * Google Imágenes, Chrome and YouTube educational links.
 */
class WebDiagramSearchService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(14, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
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

    suspend fun searchGoogleImages(
        query: String,
        variationIndex: Int = 0
    ): Result<List<WebDiagramResult>> = withContext(Dispatchers.IO) {
        val clean = normalizeSchemeQuery(query)
        if (clean.isEmpty()) {
            return@withContext Result.success(emptyList())
        }

        try {
            val effectiveQuery = when (variationIndex % 4) {
                0 -> clean
                1 -> "$clean esquema educativo"
                2 -> "$clean diagrama partes"
                else -> "$clean infografía secundaria"
            }

            val candidates = mutableListOf<String>()
            candidates += fetchGoogleImageUrls(effectiveQuery, udmMode = true)
            if (candidates.size < 6) {
                candidates += fetchGoogleImageUrls(effectiveQuery, udmMode = false)
            }

            val distinctUrls = candidates.distinct().take(18)
            val googleUrl = buildGoogleSearchUrl(clean)
            val googleImgUrl = buildGoogleImagesUrl(clean)
            val ytUrl = buildYoutubeSearchUrl("$clean explicacion")

            val results = distinctUrls.mapIndexed { idx, imgUrl ->
                WebDiagramResult(
                    pageId = "gimg_${variationIndex}_${idx}_${imgUrl.hashCode()}",
                    title = "$clean · Imagen ${idx + 1}",
                    thumbnailUrl = imgUrl,
                    fullImageUrl = imgUrl,
                    sourcePageUrl = googleUrl,
                    googleImagesUrl = googleImgUrl,
                    youtubeSearchUrl = ytUrl,
                    licenseLabel = "Google Imágenes",
                    authorLabel = "Búsqueda en Google"
                )
            }

            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeSchemeQuery(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.replace(Regex("\\s+"), " ")
    }

    private fun fetchGoogleImageUrls(query: String, udmMode: Boolean): List<String> {
        val urlBuilder = "https://www.google.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("hl", "es")
            .addQueryParameter("safe", "active")

        if (udmMode) {
            urlBuilder.addQueryParameter("udm", "2")
        } else {
            urlBuilder.addQueryParameter("tbm", "isch")
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
            .header("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("No pudimos conectar con Google Imágenes (${response.code}).")
            }
            val rawHtml = response.body?.string().orEmpty()
            if (rawHtml.isBlank()) return emptyList()
            return extractImageUrlsFromGoogleHtml(rawHtml)
        }
    }

    private fun extractImageUrlsFromGoogleHtml(rawHtml: String): List<String> {
        val normalized = rawHtml
            .replace("\\u003d", "=")
            .replace("\\u0026", "&")
            .replace("\\/", "/")
            .replace("&amp;", "&")

        val collected = LinkedHashSet<String>()

        // 1) Primary Google Images thumbnail URLs (reliable & fast-loading inside Coil)
        val tbnRegex = Regex("""https://encrypted-tbn0\.gstatic\.com/images\?q=tbn:[^"'\s<>\\)]+""")
        tbnRegex.findAll(normalized).forEach { match ->
            val url = match.value.trimEnd(',', '.', ';')
            if (url.length > 48) {
                collected.add(url)
            }
        }

        // 2) Direct external image URLs embedded in Google payload if fewer than 9 thumbnails
        if (collected.size < 9) {
            val directRegex = Regex(
                """https://[^"'\s<>\\]+\.(?:jpg|jpeg|png|webp)(?:\?[^"'\s<>\\]*)?""",
                RegexOption.IGNORE_CASE
            )
            directRegex.findAll(normalized).forEach { match ->
                val url = match.value.trimEnd(',', '.', ';')
                val lower = url.lowercase()
                val isGoogleUiAsset = lower.contains("google.com") ||
                    lower.contains("gstatic.com/images/branding") ||
                    lower.contains("googleusercontent.com/ogw") ||
                    lower.contains("favicon") ||
                    lower.contains("/logos/") ||
                    lower.contains("wikimedia") ||
                    lower.contains("wikipedia")
                if (!isGoogleUiAsset && url.length in 24..420) {
                    collected.add(url)
                }
            }
        }

        return collected.toList()
    }
}
