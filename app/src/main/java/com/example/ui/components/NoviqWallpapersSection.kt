package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.wallpapers.NoviqWallpaperDesign
import com.example.core.wallpapers.WallpaperDownloader
import com.example.data.repository.MotionLevel
import com.example.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NoviqWallpapersSection(
    onDownloadNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalNoviqHaptics.current
    val scope = rememberCoroutineScope()

    var selectedDesign by rememberSaveable { mutableStateOf(NoviqWallpaperDesign.ONYX_ONDAS) }
    var isLockScreenPreview by rememberSaveable { mutableStateOf(true) }
    var isDownloading by remember { mutableStateOf(false) }
    var lastSavedLabel by remember { mutableStateOf<String?>(null) }

    val carouselScroll = rememberScrollState()

    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("noviq_wallpapers_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fondos Noviq descargables",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Diseños originales en HD (1080×2400) guardados directo en tu Galería.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Noviq HD",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Lockscreen vs Homescreen mockup toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isLockScreenPreview,
                    onClick = {
                        haptics.tap()
                        isLockScreenPreview = true
                    },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Bloqueo", maxLines = 1, softWrap = false) },
                    modifier = Modifier.weight(1f).testTag("noviq_wallpaper_preview_lock")
                )
                FilterChip(
                    selected = !isLockScreenPreview,
                    onClick = {
                        haptics.tap()
                        isLockScreenPreview = false
                    },
                    leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Inicio", maxLines = 1, softWrap = false) },
                    modifier = Modifier.weight(1f).testTag("noviq_wallpaper_preview_home")
                )
            }

            // Interactive phone mockup
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                NoviqWallpaperPhoneMockup(
                    design = selectedDesign,
                    isLockScreen = isLockScreenPreview
                )
            }

            // Carousel of 6 designs with scroll fade cue
            HorizontalScrollFadeRow(
                scrollState = carouselScroll,
                fadeColor = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(carouselScroll),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoviqWallpaperDesign.entries.forEach { design ->
                        val selected = design == selectedDesign
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 0.85.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .width(134.dp)
                                .clickable {
                                    haptics.tap()
                                    selectedDesign = design
                                    lastSavedLabel = null
                                }
                                .testTag("noviq_wallpaper_card_${design.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NoviqWallpaperArtwork(
                                    design = design,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(
                                    text = design.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = design.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (lastSavedLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = lastSavedLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = {
                    if (isDownloading) return@Button
                    haptics.confirm()
                    isDownloading = true
                    scope.launch {
                        val result = WallpaperDownloader.downloadWallpaperHd(context, selectedDesign)
                        isDownloading = false
                        result.fold(
                            onSuccess = { msg ->
                                lastSavedLabel = msg
                                onDownloadNotice("Fondo '${selectedDesign.title}' guardado en tu Galería.")
                            },
                            onFailure = { err ->
                                onDownloadNotice(err.localizedMessage ?: "No se pudo guardar el fondo.")
                            }
                        )
                    }
                },
                enabled = !isDownloading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("noviq_wallpaper_download_button")
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Generando PNG HD…")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Descargar fondo en HD", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun NoviqWallpaperPhoneMockup(
    design: NoviqWallpaperDesign,
    isLockScreen: Boolean
) {
    val contentTint = if (design.isLightVariant) Color(0xFF0F172A) else Color.White

    Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(172.dp)
            .height(312.dp)
            .testTag("noviq_wallpaper_phone_mockup")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NoviqWallpaperArtwork(
                design = design,
                modifier = Modifier.fillMaxSize()
            )

            // Camera punch-hole pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(10.dp)
                    .background(Color.Black.copy(alpha = 0.72f), CircleShape)
            )

            if (isLockScreen) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "09:41",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentTint
                    )
                    Text(
                        text = "Miércoles · Noviq 17.6.5",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentTint.copy(alpha = 0.85f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = contentTint.copy(alpha = 0.14f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 22.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "Meta diaria · Listo para estudiar",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                // Homescreen widget + 4x2 app icon grid + dock
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = contentTint.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Consultar a Noviq…",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentTint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(4) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(
                                                if (idx == 0) Color(0xFF38BDF8) else contentTint.copy(alpha = 0.25f),
                                                RoundedCornerShape(8.dp)
                                            )
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = contentTint.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun NoviqWallpaperArtwork(
    design: NoviqWallpaperDesign,
    modifier: Modifier = Modifier
) {
    val wavePath = remember { Path() }
    val reduceMotion = LocalLiquidGlassConfig.current.motionLevel == MotionLevel.REDUCED
    val phase = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "noviq_wallpaper_art_${design.id}")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wallpaper_art_phase"
        )
        animated
    }

    val bgColors = when (design) {
        NoviqWallpaperDesign.ONYX_ONDAS -> listOf(Color(0xFF060913), Color(0xFF0E172A), Color(0xFF071124))
        NoviqWallpaperDesign.GEOMETRIA_CUANTICA -> listOf(Color(0xFF0B1020), Color(0xFF151E3A), Color(0xFF090D18))
        NoviqWallpaperDesign.FISICA_ONDAS -> listOf(Color(0xFF070B1E), Color(0xFF111C44), Color(0xFF0B1F3A))
        NoviqWallpaperDesign.COMUNICACION_ORATORIA -> listOf(Color(0xFF190C1E), Color(0xFF321338), Color(0xFF141028))
        NoviqWallpaperDesign.ORBITA_CIENCIA -> listOf(Color(0xFF07131B), Color(0xFF0D2538), Color(0xFF060D17))
        NoviqWallpaperDesign.PRISMA_CLARO -> listOf(Color(0xFFF6F9FF), Color(0xFFE7F1FF), Color(0xFFF2EFFF))
        NoviqWallpaperDesign.AURORA_ONYX -> listOf(Color(0xFF070A16), Color(0xFF161538), Color(0xFF0B2336))
        NoviqWallpaperDesign.PIZARRA_MINIMAL -> listOf(Color(0xFF0E1722), Color(0xFF152230), Color(0xFF0B121B))
    }
    val accentA = when {
        design.isLightVariant -> Color(0xFF2563EB)
        design == NoviqWallpaperDesign.FISICA_ONDAS -> Color(0xFF22D3EE)
        design == NoviqWallpaperDesign.COMUNICACION_ORATORIA -> Color(0xFFF472B6)
        else -> Color(0xFF38BDF8)
    }
    val accentB = when {
        design.isLightVariant -> Color(0xFF7C3AED)
        design == NoviqWallpaperDesign.FISICA_ONDAS -> Color(0xFFA855F7)
        design == NoviqWallpaperDesign.COMUNICACION_ORATORIA -> Color(0xFFFBBF24)
        else -> Color(0xFF818CF8)
    }

    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(bgColors))
        val w = size.width
        val h = size.height
        val cx = w * (0.5f + 0.04f * cos(phase))
        val cy = h * (0.45f + 0.04f * sin(phase))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentA.copy(alpha = 0.28f), accentB.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.72f
            ),
            center = Offset(cx, cy),
            radius = size.minDimension * 0.72f
        )

        when (design) {
            NoviqWallpaperDesign.ONYX_ONDAS, NoviqWallpaperDesign.AURORA_ONYX -> {
                for (wave in 0..2) {
                    wavePath.reset()
                    val wy = h * (0.48f + wave * 0.08f)
                    for (s in 0..40) {
                        val u = s / 40f
                        val x = u * w
                        val env = sin(u * PI).toFloat()
                        val y = wy + sin(((u * 3.2f + wave * 0.5f) * 2f * PI) + phase).toFloat() * (h * 0.08f * env)
                        if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = if (wave % 2 == 0) accentA.copy(alpha = 0.72f) else accentB.copy(alpha = 0.62f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            NoviqWallpaperDesign.FISICA_ONDAS -> {
                for (harmonic in 1..2) {
                    wavePath.reset()
                    for (s in 0..45) {
                        val u = s / 45f
                        val x = u * w
                        val env = sin(u * PI).toFloat()
                        val y = cy + sin((u * harmonic * 2.4f * PI) + phase * harmonic).toFloat() * (h * 0.12f / harmonic * env)
                        if (s == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = if (harmonic == 1) accentA.copy(alpha = 0.80f) else accentB.copy(alpha = 0.65f),
                        style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawLine(
                    color = accentB.copy(alpha = 0.8f),
                    start = Offset(w * 0.22f, h * 0.56f),
                    end = Offset(w * 0.78f, h * 0.34f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            NoviqWallpaperDesign.COMUNICACION_ORATORIA -> {
                for (ring in 1..3) {
                    val r = size.minDimension * (0.12f * ring)
                    val angleShift = (phase * (180.0 / PI)).toFloat() * if (ring % 2 == 0) 0.5f else -0.4f
                    drawArc(
                        color = if (ring % 2 == 1) accentA.copy(alpha = 0.72f) else accentB.copy(alpha = 0.62f),
                        startAngle = -150f + ring * 20f + angleShift,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r * 0.78f),
                        size = Size(r * 2f, r * 1.56f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                for (i in -1..1) {
                    drawCircle(
                        color = accentB.copy(alpha = 0.85f),
                        radius = (3f + 0.6f * sin(phase + i)).dp.toPx(),
                        center = Offset(cx + i * 8.dp.toPx(), cy)
                    )
                }
            }

            NoviqWallpaperDesign.GEOMETRIA_CUANTICA, NoviqWallpaperDesign.PRISMA_CLARO -> {
                for (r in 1..2) {
                    val radius = size.minDimension * (0.20f * r)
                    wavePath.reset()
                    val rot = phase * (if (r == 1) 0.25f else -0.2f)
                    for (k in 0..6) {
                        val ang = ((k * 60f - 30f) * PI / 180.0) + rot
                        val px = cx + radius * cos(ang).toFloat()
                        val py = cy + radius * sin(ang).toFloat()
                        if (k == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                    }
                    drawPath(wavePath, color = accentA.copy(alpha = 0.65f), style = Stroke(width = 2.dp.toPx()))
                }
            }

            NoviqWallpaperDesign.ORBITA_CIENCIA, NoviqWallpaperDesign.PIZARRA_MINIMAL -> {
                for (r in 1..3) {
                    val ringRadius = size.minDimension * (0.14f * r)
                    drawCircle(
                        color = accentA.copy(alpha = 0.50f),
                        radius = ringRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val satAngle = phase * (0.8f + r * 0.35f)
                    drawCircle(
                        color = accentB.copy(alpha = 0.85f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(cx + ringRadius * cos(satAngle), cy + ringRadius * sin(satAngle))
                    )
                }
                drawRoundRect(
                    color = accentB.copy(alpha = 0.65f),
                    topLeft = Offset(cx - 5.dp.toPx(), cy - 5.dp.toPx()),
                    size = Size(10.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
        }
    }
}
