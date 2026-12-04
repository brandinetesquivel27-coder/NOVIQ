package com.example.core.wallpapers

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class NoviqWallpaperDesign(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val isLightVariant: Boolean
) {
    ONYX_ONDAS(
        id = "onyx_ondas",
        title = "Onyx Ondas Nocturnas",
        subtitle = "Ondas sonoras luminosas sobre negro profundo",
        badge = "Onyx 17.6.4",
        isLightVariant = false
    ),
    GEOMETRIA_CUANTICA(
        id = "geometria_cuantica",
        title = "Geometría Cuántica",
        subtitle = "Polígonos y retícula matemática de precisión",
        badge = "Matemática",
        isLightVariant = false
    ),
    FISICA_ONDAS(
        id = "fisica_ondas",
        title = "Física · Campos & Energía",
        subtitle = "Vectores electromagnéticos y ondas armónicas",
        badge = "Física",
        isLightVariant = false
    ),
    COMUNICACION_ORATORIA(
        id = "comunicacion_oratoria",
        title = "Comunicación · Letras",
        subtitle = "Arcos narrativos, ideas en diálogo y luz cálida",
        badge = "Comunicación",
        isLightVariant = false
    ),
    ORBITA_CIENCIA(
        id = "orbita_ciencia",
        title = "Órbita Ciencia",
        subtitle = "Anillos atómicos y trayectorias orbitales",
        badge = "Ciencia",
        isLightVariant = false
    ),
    PRISMA_CLARO(
        id = "prisma_claro",
        title = "Prisma Claro",
        subtitle = "Estética luminosa minimal para pantalla limpia",
        badge = "Claro HD",
        isLightVariant = true
    ),
    AURORA_ONYX(
        id = "aurora_onyx",
        title = "Aurora 17.6.4 Onyx",
        subtitle = "Gradiente cian–índigo con destello emblemático",
        badge = "Edición Especial",
        isLightVariant = false
    ),
    PIZARRA_MINIMAL(
        id = "pizarra_minimal",
        title = "Pizarra Minimal",
        subtitle = "Gráfica parabólica sutil sobre fondo pizarra",
        badge = "Estudio",
        isLightVariant = false
    )
}

/**
 * Generates high-resolution (1080x2400) Noviq wallpapers and saves them directly to
 * the device Gallery (Pictures/Noviq) via MediaStore so they are immediately visible in Photos/Gallery.
 */
object WallpaperDownloader {

    suspend fun downloadWallpaperHd(
        context: Context,
        design: NoviqWallpaperDesign
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderWallpaperBitmap(design, width = 1080, height = 2400)
            val fileName = "Noviq_${design.id}_v17_6_4_Onyx.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Noviq")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("No se pudo crear la imagen en la Galería (Pictures/Noviq).")
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: error("No se pudo escribir el fondo en la Galería.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Guardado en tu Galería · Pictures/Noviq/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val publicPictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val noviqDir = File(publicPictures, "Noviq").apply { mkdirs() }
                val target = File(noviqDir, fileName)
                FileOutputStream(target).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    arrayOf(target.absolutePath),
                    arrayOf("image/png"),
                    null
                )
                "Guardado en tu Galería · Pictures/Noviq/$fileName"
            }
        }
    }

    fun renderWallpaperBitmap(
        design: NoviqWallpaperDesign,
        width: Int = 1080,
        height: Int = 2400
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()

        val bgColors = when (design) {
            NoviqWallpaperDesign.ONYX_ONDAS -> intArrayOf(0xFF060913.toInt(), 0xFF0E172A.toInt(), 0xFF071124.toInt())
            NoviqWallpaperDesign.GEOMETRIA_CUANTICA -> intArrayOf(0xFF0B1020.toInt(), 0xFF151E3A.toInt(), 0xFF090D18.toInt())
            NoviqWallpaperDesign.FISICA_ONDAS -> intArrayOf(0xFF070B1E.toInt(), 0xFF111C44.toInt(), 0xFF0B1F3A.toInt())
            NoviqWallpaperDesign.COMUNICACION_ORATORIA -> intArrayOf(0xFF190C1E.toInt(), 0xFF321338.toInt(), 0xFF141028.toInt())
            NoviqWallpaperDesign.ORBITA_CIENCIA -> intArrayOf(0xFF07131B.toInt(), 0xFF0D2538.toInt(), 0xFF060D17.toInt())
            NoviqWallpaperDesign.PRISMA_CLARO -> intArrayOf(0xFFF6F9FF.toInt(), 0xFFE7F1FF.toInt(), 0xFFF2EFFF.toInt())
            NoviqWallpaperDesign.AURORA_ONYX -> intArrayOf(0xFF070A16.toInt(), 0xFF161538.toInt(), 0xFF0B2336.toInt())
            NoviqWallpaperDesign.PIZARRA_MINIMAL -> intArrayOf(0xFF0E1722.toInt(), 0xFF152230.toInt(), 0xFF0B121B.toInt())
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, bgColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val accentA = when {
            design.isLightVariant -> 0xFF2563EB.toInt()
            design == NoviqWallpaperDesign.FISICA_ONDAS -> 0xFF22D3EE.toInt()
            design == NoviqWallpaperDesign.COMUNICACION_ORATORIA -> 0xFFF472B6.toInt()
            else -> 0xFF38BDF8.toInt()
        }
        val accentB = when {
            design.isLightVariant -> 0xFF7C3AED.toInt()
            design == NoviqWallpaperDesign.FISICA_ONDAS -> 0xFFA855F7.toInt()
            design == NoviqWallpaperDesign.COMUNICACION_ORATORIA -> 0xFFFBBF24.toInt()
            else -> 0xFF818CF8.toInt()
        }

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.42f,
                w * 0.65f,
                intArrayOf(
                    (accentA and 0x00FFFFFF) or 0x48000000,
                    (accentB and 0x00FFFFFF) or 0x1E000000,
                    0x00000000
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.42f, w * 0.65f, glowPaint)

        when (design) {
            NoviqWallpaperDesign.ONYX_ONDAS, NoviqWallpaperDesign.AURORA_ONYX -> {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    strokeCap = Paint.Cap.ROUND
                }
                for (wave in 0..3) {
                    val path = Path()
                    val cy = h * (0.48f + wave * 0.06f)
                    for (step in 0..80) {
                        val u = step / 80f
                        val x = u * w
                        val env = sin(u * PI).toFloat()
                        val y = cy + sin((u * 3.4f + wave * 0.4f) * 2f * PI).toFloat() * (130f * env)
                        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    strokePaint.color = if (wave % 2 == 0) (accentA and 0x00FFFFFF) or 0xAA000000.toInt() else (accentB and 0x00FFFFFF) or 0x88000000.toInt()
                    canvas.drawPath(path, strokePaint)
                }
            }

            NoviqWallpaperDesign.FISICA_ONDAS -> {
                val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    strokeCap = Paint.Cap.ROUND
                }
                val cy = h * 0.44f
                for (harmonic in 1..3) {
                    val path = Path()
                    for (step in 0..90) {
                        val u = step / 90f
                        val x = u * w
                        val env = sin(u * PI).toFloat()
                        val y = cy + sin(u * harmonic * 2.5f * PI).toFloat() * (220f / harmonic * env)
                        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    wavePaint.color = if (harmonic % 2 == 1) (accentA and 0x00FFFFFF) or 0xB8000000.toInt() else (accentB and 0x00FFFFFF) or 0x99000000.toInt()
                    canvas.drawPath(path, wavePaint)
                }
                val vectorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    color = (accentB and 0x00FFFFFF) or 0xCC000000.toInt()
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(w * 0.24f, h * 0.55f, w * 0.76f, h * 0.33f, vectorPaint)
                canvas.drawCircle(w * 0.76f, h * 0.33f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentA })
            }

            NoviqWallpaperDesign.COMUNICACION_ORATORIA -> {
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 5.5f
                    strokeCap = Paint.Cap.ROUND
                }
                val cx = w * 0.5f
                val cy = h * 0.44f
                for (ring in 1..4) {
                    arcPaint.color = if (ring % 2 == 1) (accentA and 0x00FFFFFF) or 0xAA000000.toInt() else (accentB and 0x00FFFFFF) or 0x99000000.toInt()
                    val r = w * (0.11f * ring)
                    canvas.drawArc(cx - r, cy - r * 0.78f, cx + r, cy + r * 0.78f, -150f + ring * 18f, 240f, false, arcPaint)
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentB }
                for (i in -1..1) {
                    canvas.drawCircle(cx + i * 52f, cy, 16f, dotPaint)
                }
            }

            NoviqWallpaperDesign.GEOMETRIA_CUANTICA, NoviqWallpaperDesign.PRISMA_CLARO -> {
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = if (design.isLightVariant) 0x1F1E3A8A else 0x1F93C5FD
                }
                val cell = w / 9f
                var gx = cell
                while (gx < w) {
                    canvas.drawLine(gx, 0f, gx, h, gridPaint)
                    gx += cell
                }
                var gy = cell
                while (gy < h) {
                    canvas.drawLine(0f, gy, w, gy, gridPaint)
                    gy += cell
                }
                val polyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    color = (accentA and 0x00FFFFFF) or 0xAA000000.toInt()
                }
                val cx = w * 0.5f
                val cy = h * 0.44f
                for (ring in 1..3) {
                    val path = Path()
                    val r = w * (0.14f + ring * 0.09f)
                    for (k in 0..6) {
                        val ang = (k * 60f - 30f) * PI / 180.0
                        val px = cx + r * cos(ang).toFloat()
                        val py = cy + r * sin(ang).toFloat()
                        if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    canvas.drawPath(path, polyPaint)
                }
            }

            NoviqWallpaperDesign.ORBITA_CIENCIA, NoviqWallpaperDesign.PIZARRA_MINIMAL -> {
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = (accentA and 0x00FFFFFF) or 0x99000000.toInt()
                }
                val cx = w * 0.5f
                val cy = h * 0.44f
                for (r in 1..4) {
                    canvas.drawCircle(cx, cy, w * (0.12f * r), ringPaint)
                }
                val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentB }
                for (k in 0 until 6) {
                    val ang = k * PI / 3.0
                    val r = w * (0.12f * ((k % 3) + 2))
                    canvas.drawCircle(cx + r * cos(ang).toFloat(), cy + r * sin(ang).toFloat(), 14f, nodePaint)
                }
            }
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (design.isLightVariant) 0x660F172A else 0x66E2E8F0
            textSize = 36f
            letterSpacing = 0.25f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("NOVIQ · 17.6.4 ONYX", w * 0.5f, h * 0.92f, brandPaint)
        return bmp
    }
}
