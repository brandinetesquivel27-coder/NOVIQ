package com.example.core.audio

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class RingtonePlaybackState(
    val activeTrack: NoviqRingtoneTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
) {
    val progressFraction: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class NoviqRingtonePlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(RingtonePlaybackState())
    val state: StateFlow<RingtonePlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    fun playOrToggle(track: NoviqRingtoneTrack) {
        val current = _state.value.activeTrack
        if (current?.id == track.id && mediaPlayer != null) {
            togglePlayPause()
            return
        }
        startTrack(track)
    }

    fun startTrack(track: NoviqRingtoneTrack) {
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            }
            val afd = context.resources.openRawResourceFd(track.rawResId)
            afd.use {
                mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            mp.prepare()
            val totalDur = mp.duration.coerceAtLeast(1)
            mp.setOnCompletionListener {
                progressJob?.cancel()
                _state.update { s ->
                    s.copy(isPlaying = false, positionMs = totalDur)
                }
            }
            mp.start()
            mediaPlayer = mp
            _state.value = RingtonePlaybackState(
                activeTrack = track,
                isPlaying = true,
                positionMs = 0,
                durationMs = totalDur
            )
            startProgressTicker()
        }.onFailure {
            _state.value = RingtonePlaybackState(
                activeTrack = track,
                isPlaying = false,
                positionMs = 0,
                durationMs = 0
            )
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: run {
            _state.value.activeTrack?.let { startTrack(it) }
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false, positionMs = mp.currentPosition) }
            } else {
                if (mp.currentPosition >= (mp.duration - 150).coerceAtLeast(0)) {
                    mp.seekTo(0)
                }
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                startProgressTicker()
            }
        }
    }

    fun seekToFraction(fraction: Float) {
        val mp = mediaPlayer ?: return
        val dur = mp.duration.coerceAtLeast(1)
        val targetMs = (fraction.coerceIn(0f, 1f) * dur).toInt()
        runCatching {
            mp.seekTo(targetMs)
            _state.update { it.copy(positionMs = targetMs, durationMs = dur) }
        }
    }

    fun playNext() {
        val list = NoviqRingtonesCatalog.tracks
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _state.value.activeTrack?.id }
        val next = list[(currentIdx + 1) % list.size]
        startTrack(next)
    }

    fun playPrevious() {
        val list = NoviqRingtonesCatalog.tracks
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _state.value.activeTrack?.id }.coerceAtLeast(0)
        val prev = list[(currentIdx - 1 + list.size) % list.size]
        startTrack(prev)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(1).coerceAtLeast(1)
                    _state.update { it.copy(positionMs = pos, durationMs = dur, isPlaying = true) }
                } else {
                    break
                }
                delay(45L)
            }
        }
    }

    fun release() {
        releasePlayer()
        _state.value = RingtonePlaybackState()
    }

    private fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}

object NoviqRingtoneStorage {

    /**
     * Saves any bundled Noviq ringtone to scoped device storage (Ringtones/Noviq)
     * without requiring broad storage permissions (Google Play Policy compliant).
     */
    suspend fun saveRingtoneToDevice(
        context: Context,
        track: NoviqRingtoneTrack
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, track.fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, track.mimeType)
                    put(MediaStore.Audio.Media.TITLE, track.title)
                    put(MediaStore.Audio.Media.ARTIST, track.author)
                    put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_RINGTONES}/Noviq")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("No se pudo crear el archivo de audio en el almacenamiento.")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        context.resources.openRawResource(track.rawResId).use { input ->
                            input.copyTo(out)
                        }
                    } ?: throw IllegalStateException("No se pudo abrir el flujo de escritura.")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
                "Guardado en Tonos/Noviq/${track.fileName}"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_RINGTONES)
                    ?: File(context.filesDir, "ringtones")
                val targetDir = File(dir, "Noviq").apply { mkdirs() }
                val outFile = File(targetDir, track.fileName)
                FileOutputStream(outFile).use { out ->
                    context.resources.openRawResource(track.rawResId).use { input ->
                        input.copyTo(out)
                    }
                }
                "Guardado: ${outFile.name}"
            }
        }
    }
}
