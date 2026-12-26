package com.example.core.audio

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Color
import com.example.R

data class NoviqRingtoneTrack(
    val id: String,
    val title: String,
    val author: String,
    val subtitle: String,
    val fileName: String,
    val mimeType: String,
    @RawRes val rawResId: Int,
    @DrawableRes val coverResId: Int? = null,
    val isStarTrack: Boolean = false,
    val isFeatured: Boolean = false,
    val durationHintLabel: String,
    val waveColors: List<Color>,
    val coverSeed: Int
)

object NoviqRingtonesCatalog {

    val tracks: List<NoviqRingtoneTrack> = listOf(
        NoviqRingtoneTrack(
            id = "over_the_horizon",
            title = "Over The Horizon",
            author = "BASSCUBE",
            subtitle = "Pista estrella · Horizonte neón sinfónico",
            fileName = "Over The Horizon.mp3",
            mimeType = "audio/mpeg",
            rawResId = R.raw.tone_over_the_horizon,
            coverResId = R.drawable.cover_over_the_horizon,
            isStarTrack = true,
            isFeatured = true,
            durationHintLabel = "3:44",
            waveColors = listOf(
                Color(0xFFFF2E93),
                Color(0xFF00E5FF),
                Color(0xFFFFB300),
                Color(0xFF7C3AED)
            ),
            coverSeed = 1
        ),
        NoviqRingtoneTrack(
            id = "orange_spyair",
            title = "Orange",
            author = "SPYAIR",
            subtitle = "Tono destacado · Energía luminosa de atardecer",
            fileName = "Orange - SPYAIR.mp3",
            mimeType = "audio/mpeg",
            rawResId = R.raw.tone_orange,
            coverResId = R.drawable.cover_orange,
            isStarTrack = false,
            isFeatured = true,
            durationHintLabel = "2:30",
            waveColors = listOf(
                Color(0xFFF97316),
                Color(0xFFFACC15),
                Color(0xFFFB7185),
                Color(0xFFEA580C)
            ),
            coverSeed = 2
        ),
        NoviqRingtoneTrack(
            id = "luz_roja_bxkq",
            title = "Luz Roja",
            author = "bxkq",
            subtitle = "Tono destacado · Melodía cálida de estudio",
            fileName = "Luz Roja - bxkq.mp3",
            mimeType = "audio/mpeg",
            rawResId = R.raw.tone_luz_roja,
            coverResId = R.drawable.cover_luz_roja,
            isStarTrack = false,
            isFeatured = true,
            durationHintLabel = "2:28",
            waveColors = listOf(
                Color(0xFFEC4899),
                Color(0xFF8B5CF6),
                Color(0xFF38BDF8),
                Color(0xFFF43F5E)
            ),
            coverSeed = 3
        ),
        NoviqRingtoneTrack(
            id = "beyond_the_sea_clear_sky",
            title = "Beyond the Sea is Freedom",
            author = "Clear Sky",
            subtitle = "Tono destacado · Horizonte abierto sobre las nubes",
            fileName = "Beyond the Sea is Freedom - Clear Sky.mp3",
            mimeType = "audio/mpeg",
            rawResId = R.raw.tone_beyond_the_sea,
            coverResId = R.drawable.cover_beyond_the_sea,
            isStarTrack = false,
            isFeatured = true,
            durationHintLabel = "4:38",
            waveColors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF34D399),
                Color(0xFF60A5FA),
                Color(0xFF818CF8)
            ),
            coverSeed = 4
        ),
        NoviqRingtoneTrack(
            id = "onyx_aurora",
            title = "Onyx Aurora",
            author = "Noviq Studio",
            subtitle = "Armonía cristalina para notificaciones de estudio",
            fileName = "Onyx Aurora.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_onyx_aurora,
            coverResId = null,
            isStarTrack = false,
            isFeatured = false,
            durationHintLabel = "0:06",
            waveColors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFC084FC),
                Color(0xFF2DD4BF)
            ),
            coverSeed = 5
        ),
        NoviqRingtoneTrack(
            id = "pixel_next_adventure",
            title = "Pixel · The Next Adventure",
            author = "Google Pixel Inspired",
            subtitle = "Marimba alegre y acordes cristalinos estilo Pixel",
            fileName = "Pixel The Next Adventure.mp3",
            mimeType = "audio/mpeg",
            rawResId = R.raw.tone_pixel_adventure,
            coverResId = null,
            isStarTrack = false,
            isFeatured = false,
            durationHintLabel = "0:25",
            waveColors = listOf(
                Color(0xFF4285F4),
                Color(0xFF34A853),
                Color(0xFFFBBC05),
                Color(0xFFEA4335)
            ),
            coverSeed = 6
        )
    )
}
