package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.haptics.LocalNoviqHaptics
import java.nio.ByteBuffer

private const val CAMERA_TAG = "LiveCameraOverlay"

/**
 * Full-screen in-app CameraX preview overlay used inside Voice Tutor & Chat so students can
 * frame their notebook/problem directly, flip front/back lens, capture & send a photo immediately
 * to Google Gemini Live 1, or pick an image from the gallery as fallback.
 */
@Composable
fun LiveCameraCaptureOverlay(
    isLiveSessionActive: Boolean,
    subjectName: String,
    onCaptured: (Bitmap, Boolean) -> Unit,
    onPickFromGallery: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalNoviqHaptics.current

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(lensFacing) {
        cameraError = null
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                cameraProvider.unbindAll()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                val resolvedSelector = if (cameraProvider.hasCamera(selector)) {
                    selector
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    resolvedSelector,
                    preview,
                    imageCapture
                )
            }.onFailure { err ->
                Log.w(CAMERA_TAG, "Unable to bind CameraX preview", err)
                cameraError = "No se pudo iniciar la vista previa de cámara en este dispositivo."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050811))
            .testTag("live_camera_overlay")
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        if (cameraError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE6070B14))
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = cameraError.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onPickFromGallery()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Elegir desde Fotos")
                    }
                }
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptics.tap()
                    onDismiss()
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color(0x990A0F1C),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("camera_close_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Cerrar cámara")
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xAA0A0F1C),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isLiveSessionActive) Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = if (isLiveSessionActive) Color(0xFF38BDF8) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isLiveSessionActive) {
                            "Cámara Live · $subjectName"
                        } else {
                            "Enfoca tu cuaderno · $subjectName"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FilledTonalIconButton(
                onClick = {
                    haptics.tap()
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color(0x990A0F1C),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("camera_flip_button")
            ) {
                Icon(Icons.Rounded.Cameraswitch, contentDescription = "Cambiar cámara")
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color(0x99060A13))
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isLiveSessionActive) {
                    "Captura y envía al instante a tu sesión de Google Gemini Live 1"
                } else {
                    "Toma una foto clara del ejercicio o diagrama para analizarlo con Noviq"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onPickFromGallery()
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color(0x881E293B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(52.dp)
                        .testTag("camera_gallery_fallback_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Elegir foto de galería")
                }

                // Primary Shutter Button
                Surface(
                    shape = CircleShape,
                    color = if (isCapturing) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else Color.White,
                    border = BorderStroke(4.dp, if (isLiveSessionActive) Color(0xFF38BDF8) else MaterialTheme.colorScheme.primary),
                    onClick = {
                        if (isCapturing) return@Surface
                        isCapturing = true
                        haptics.confirm()
                        imageCapture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bmp = imageProxyToRotatedBitmap(
                                        image = image,
                                        mirror = lensFacing == CameraSelector.LENS_FACING_FRONT
                                    )
                                    image.close()
                                    isCapturing = false
                                    if (bmp != null) {
                                        onCaptured(bmp, isLiveSessionActive)
                                    } else {
                                        cameraError = "No se pudo procesar la foto capturada."
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.w(CAMERA_TAG, "Photo capture failed", exception)
                                    isCapturing = false
                                    cameraError = "No se pudo capturar la imagen. Intenta de nuevo o usa Fotos."
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .testTag("camera_shutter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Capturar y enviar imagen",
                            tint = Color(0xFF0A0F1C),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(52.dp))
            }
        }
    }
}

private fun imageProxyToRotatedBitmap(image: ImageProxy, mirror: Boolean): Bitmap? {
    return runCatching {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer: ByteBuffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

        val rotation = image.imageInfo.rotationDegrees.toFloat()
        val matrix = Matrix().apply {
            if (rotation != 0f) postRotate(rotation)
            if (mirror) postScale(-1f, 1f)
        }
        val transformed = if (rotation != 0f || mirror) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
        val maxSide = maxOf(transformed.width, transformed.height)
        if (maxSide > 1280) {
            val scale = 1280f / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                transformed,
                (transformed.width * scale).toInt().coerceAtLeast(1),
                (transformed.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            transformed
        }
    }.getOrNull()
}
