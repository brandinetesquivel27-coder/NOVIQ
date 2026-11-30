package com.example.data.repository

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class BundledFontStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val previewSample: String
) {
    NOVIQ_MODERNO(
        id = "NOVIQ_MODERNO",
        label = "Noviq Moderno",
        subtitle = "Space Grotesk + Plus Jakarta Sans",
        previewSample = "Ecuación y análisis claro"
    ),
    PIXEL_GEOMETRIC(
        id = "PIXEL_GEOMETRIC",
        label = "Pixel Geométrico",
        subtitle = "Outfit limpio estilo Google Pixel",
        previewSample = "Te damos la bienvenida"
    ),
    POPPINS_PRO(
        id = "POPPINS_PRO",
        label = "Poppins Pro",
        subtitle = "Trazos geométricos de alto contraste",
        previewSample = "Física y Matemática"
    ),
    EDITORIAL_SERIF(
        id = "EDITORIAL_SERIF",
        label = "Editorial Académico",
        subtitle = "Playfair Display + Lora clásico",
        previewSample = "Ensayo y comprensión"
    ),
    TECH_MONO(
        id = "TECH_MONO",
        label = "Técnico STEM",
        subtitle = "Roboto Mono para fórmulas y código",
        previewSample = "E = m·c² · f(x) = x²"
    ),
    FRIENDLY_ROUNDED(
        id = "FRIENDLY_ROUNDED",
        label = "Lectura Amigable",
        subtitle = "Nunito suave para estudio largo",
        previewSample = "Paso a paso sin fatiga"
    );

    companion object {
        fun fromId(id: String?): BundledFontStyle =
            entries.firstOrNull { it.id == id } ?: NOVIQ_MODERNO
    }
}

enum class DownloadableFontPack(
    val id: String,
    val googleFamilyName: String,
    val displayName: String,
    val subtitle: String,
    val categoryLabel: String
) {
    LEXEND(
        id = "lexend",
        googleFamilyName = "Lexend",
        displayName = "Lexend Lectura Rápida",
        subtitle = "Diseñada para mejorar fluidez y comprensión lectora",
        categoryLabel = "Lectura"
    ),
    MERRIWEATHER(
        id = "merriweather",
        googleFamilyName = "Merriweather",
        displayName = "Merriweather Clásica",
        subtitle = "Serif elegante de libro académico",
        categoryLabel = "Editorial"
    ),
    FREDOKA(
        id = "fredoka",
        googleFamilyName = "Fredoka",
        displayName = "Fredoka Creativa",
        subtitle = "Redondeada, amigable y expresiva",
        categoryLabel = "Creativa"
    ),
    RUBIK(
        id = "rubik",
        googleFamilyName = "Rubik",
        displayName = "Rubik Geométrica",
        subtitle = "Moderna con esquinas suavizadas",
        categoryLabel = "Moderna"
    ),
    COMFORTAA(
        id = "comfortaa",
        googleFamilyName = "Comfortaa",
        displayName = "Comfortaa Suave",
        subtitle = "Trazos circulares minimalistas",
        categoryLabel = "Minimal"
    ),
    JETBRAINS_MONO(
        id = "jetbrains_mono",
        googleFamilyName = "JetBrains Mono",
        displayName = "JetBrains Mono STEM",
        subtitle = "Monoespaciada nítida para ecuaciones y código",
        categoryLabel = "STEM"
    );

    val styleId: String
        get() = "downloaded:$id"
}

class FontDownloadManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun fontsDir(): File = File(context.filesDir, "noviq_fonts").apply { mkdirs() }

    fun fontFileForPack(pack: DownloadableFontPack): File =
        File(fontsDir(), "${pack.id}.ttf")

    fun isPackDownloaded(pack: DownloadableFontPack): Boolean {
        val file = fontFileForPack(pack)
        return file.exists() && file.length() > 8_192L
    }

    fun downloadedPackIds(): Set<String> =
        DownloadableFontPack.entries.filter { isPackDownloaded(it) }.map { it.id }.toSet()

    fun resolveDownloadedFile(fontStyleId: String): File? {
        if (!fontStyleId.startsWith("downloaded:")) return null
        val packId = fontStyleId.removePrefix("downloaded:")
        val pack = DownloadableFontPack.entries.firstOrNull { it.id == packId } ?: return null
        val f = fontFileForPack(pack)
        return if (f.exists() && f.length() > 8_192L) f else null
    }

    suspend fun downloadFontPack(pack: DownloadableFontPack): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedFamily = URLEncoder.encode(pack.googleFamilyName, "UTF-8").replace("+", "%20")
            val cssUrl = "https://fonts.googleapis.com/css2?family=$encodedFamily:wght@400;600;700"
            // Non-browser User-Agent prompts Google Fonts CSS2 to serve direct .ttf URLs.
            val cssRequest = Request.Builder()
                .url(cssUrl)
                .header("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 14)")
                .build()

            val cssBody = client.newCall(cssRequest).execute().use { resp ->
                check(resp.isSuccessful) { "No se pudo consultar el catálogo de fuentes (${resp.code})." }
                resp.body?.string().orEmpty()
            }

            val ttfRegex = Regex("""url\((https://[^)]+\.(?:ttf|otf))\)""", RegexOption.IGNORE_CASE)
            val matches = ttfRegex.findAll(cssBody).map { it.groupValues[1] }.toList()
            val ttfUrl = matches.firstOrNull()
                ?: error("No se encontró un archivo TTF compatible para ${pack.displayName}.")

            val targetFile = fontFileForPack(pack)
            val tempFile = File(fontsDir(), "${pack.id}.tmp")

            val fontRequest = Request.Builder()
                .url(ttfUrl)
                .header("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 14)")
                .build()

            client.newCall(fontRequest).execute().use { fontResp ->
                check(fontResp.isSuccessful) { "Falló la descarga de la fuente (${fontResp.code})." }
                val bytes = fontResp.body?.bytes() ?: error("Archivo de fuente vacío.")
                check(bytes.size > 4_096) { "El archivo descargado no es una fuente válida." }
                FileOutputStream(tempFile).use { it.write(bytes) }
            }

            // Verify Android can parse the typeface before committing it.
            val verified = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
            check(verified != null) { "La fuente descargada no es compatible con este dispositivo." }

            if (targetFile.exists()) targetFile.delete()
            check(tempFile.renameTo(targetFile)) { "No se pudo guardar la fuente en almacenamiento local." }
            targetFile
        }
    }

    suspend fun deleteFontPack(pack: DownloadableFontPack): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = fontFileForPack(pack)
            if (file.exists()) file.delete() else true
        }.getOrDefault(false)
    }

    suspend fun importCustomFontFromUri(uri: Uri, rawFileName: String?): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = (rawFileName ?: "Fuente personalizada")
                    .substringAfterLast('/')
                    .substringBeforeLast('.')
                    .take(40)
                    .ifBlank { "Fuente personalizada" }
                val ext = if (rawFileName?.endsWith(".otf", ignoreCase = true) == true) "otf" else "ttf"
                val destFile = File(fontsDir(), "custom_user_font.$ext")
                val tempFile = File(fontsDir(), "custom_user_font.tmp")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("No se pudo abrir el archivo de fuente seleccionado.")

                check(tempFile.length() > 4_096L) { "El archivo seleccionado es demasiado pequeño o inválido." }
                val verified = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
                check(verified != null) { "Selecciona un archivo .ttf o .otf válido." }

                if (destFile.exists()) destFile.delete()
                check(tempFile.renameTo(destFile)) { "No se pudo guardar la fuente importada." }
                destFile.absolutePath to safeName
            }
        }
}
