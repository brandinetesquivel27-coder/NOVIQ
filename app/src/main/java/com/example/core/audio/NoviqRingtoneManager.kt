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
    private var isPrepared: Boolean = false
    private var isCompleted: Boolean = false
    private var startRequestedAfterSeek: Boolean = false
    private var lastSeekDispatchMs: Long = 0L
    private var sessionGeneration: Long = 0L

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
        val generation = ++sessionGeneration
        isPrepared = false
        isCompleted = false
        startRequestedAfterSeek = false

        _state.value = RingtonePlaybackState(
            activeTrack = track,
            isPlaying = false,
            positionMs = 0,
            durationMs = 0
        )

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            }
            mediaPlayer = mp

            mp.setOnErrorListener { player, _, _ ->
                if (generation != sessionGeneration || mediaPlayer !== player) {
                    return@setOnErrorListener true
                }
                isPrepared = false
                isCompleted = false
                startRequestedAfterSeek = false
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false, positionMs = 0) }
                true
            }

            mp.setOnPreparedListener { player ->
                if (generation != sessionGeneration || mediaPlayer !== player) {
                    return@setOnPreparedListener
                }
                isPrepared = true
                isCompleted = false
                val totalDur = runCatching { player.duration }.getOrDefault(1).coerceAtLeast(1)
                runCatching {
                    player.start()
                    _state.value = RingtonePlaybackState(
                        activeTrack = track,
                        isPlaying = true,
                        positionMs = 0,
                        durationMs = totalDur
                    )
                    startProgressTicker(generation)
                }.onFailure {
                    _state.update { it.copy(isPlaying = false, durationMs = totalDur) }
                }
            }

            mp.setOnSeekCompleteListener { player ->
                if (generation != sessionGeneration || mediaPlayer !== player || !isPrepared) {
                    return@setOnSeekCompleteListener
                }
                if (startRequestedAfterSeek) {
                    startRequestedAfterSeek = false
                    isCompleted = false
                    runCatching {
                        if (!player.isPlaying) {
                            player.start()
                        }
                        _state.update { it.copy(isPlaying = true) }
                        startProgressTicker(generation)
                    }
                }
            }

            mp.setOnCompletionListener { player ->
                if (generation != sessionGeneration || mediaPlayer !== player) {
                    return@setOnCompletionListener
                }
                isCompleted = true
                startRequestedAfterSeek = false
                progressJob?.cancel()
                val totalDur = runCatching { player.duration }.getOrDefault(_state.value.durationMs).coerceAtLeast(1)
                _state.update { s ->
                    s.copy(isPlaying = false, positionMs = totalDur, durationMs = totalDur)
                }
            }

            context.resources.openRawResourceFd(track.rawResId).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.prepareAsync()
        }.onFailure {
            releasePlayer()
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
        if (!isPrepared) return

        val generation = sessionGeneration
        runCatching {
            val currentlyPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
            if (currentlyPlaying) {
                startRequestedAfterSeek = false
                mp.pause()
                progressJob?.cancel()
                val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
                _state.update { it.copy(isPlaying = false, positionMs = pos) }
            } else if (isCompleted) {
                isCompleted = false
                startRequestedAfterSeek = true
                _state.update { it.copy(positionMs = 0) }
                mp.seekTo(0)
            } else {
                startRequestedAfterSeek = false
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                startProgressTicker(generation)
            }
        }
    }

    fun seekToFraction(fraction: Float) {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return

        val dur = _state.value.durationMs.coerceAtLeast(1)
        val clamped = fraction.coerceIn(0f, 1f)
        val targetMs = (clamped * dur).toInt()
        _state.update { it.copy(positionMs = targetMs, durationMs = dur) }

        val now = System.currentTimeMillis()
        if (now - lastSeekDispatchMs < 80L && clamped in 0.01f..0.99f) {
            return
        }
        lastSeekDispatchMs = now
        isCompleted = false
        runCatching {
            mp.seekTo(targetMs)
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

    private fun startProgressTicker(generation: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp == null || generation != sessionGeneration || !isPrepared || isCompleted) {
                    break
                }
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) {
                    break
                }
                val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
                val dur = runCatching { mp.duration }.getOrDefault(_state.value.durationMs).coerceAtLeast(1)
                _state.update { it.copy(positionMs = pos.coerceIn(0, dur), durationMs = dur, isPlaying = true) }
                delay(50L)
            }
        }
    }

    fun release() {
        releasePlayer()
        _state.value = RingtonePlaybackState()
    }

    private fun releasePlayer() {
        sessionGeneration++
        val mp = mediaPlayer
        mediaPlayer = null
        val wasPrepared = isPrepared
        isPrepared = false
        isCompleted = false
        startRequestedAfterSeek = false
        progressJob?.cancel()
        progressJob = null

        if (mp != null) {
            // Avoid calling stop() unconditionally (which triggers MediaPlayerNative state mismatch logs
            // when in Idle/Initialized/Preparing/PlaybackCompleted/Error states). release() is valid from all states.
            runCatching {
                mp.setOnPreparedListener(null)
                mp.setOnCompletionListener(null)
                mp.setOnSeekCompleteListener(null)
                mp.setOnErrorListener(null)
                if (wasPrepared && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    mp.pause()
                }
            }
            runCatching { mp.release() }
        }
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
