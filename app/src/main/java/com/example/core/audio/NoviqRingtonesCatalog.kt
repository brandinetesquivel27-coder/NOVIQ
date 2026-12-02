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
            id = "onyx_aurora",
            title = "Onyx Aurora",
            author = "Noviq Studio",
            subtitle = "Armonía cristalina para notificaciones de estudio",
            fileName = "Onyx Aurora.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_onyx_aurora,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:06",
            waveColors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFC084FC),
                Color(0xFF2DD4BF)
            ),
            coverSeed = 2
        ),
        NoviqRingtoneTrack(
            id = "pulso_cuantico",
            title = "Pulso Cuántico",
            author = "Noviq Studio",
            subtitle = "Secuencia dinámica de enfoque STEM",
            fileName = "Pulso Cuantico.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_pulso_cuantico,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFF06B6D4),
                Color(0xFF3B82F6),
                Color(0xFF22D3EE),
                Color(0xFF6366F1)
            ),
            coverSeed = 3
        ),
        NoviqRingtoneTrack(
            id = "estudio_cristal",
            title = "Estudio Cristal",
            author = "Noviq Studio",
            subtitle = "Campanas limpias con brillo vítreo M3",
            fileName = "Estudio Cristal.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_estudio_cristal,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFFA855F7),
                Color(0xFFF472B6),
                Color(0xFF67E8F9),
                Color(0xFFE879F9)
            ),
            coverSeed = 4
        ),
        NoviqRingtoneTrack(
            id = "brisa_andina",
            title = "Brisa Andina",
            author = "Noviq Studio",
            subtitle = "Notas serenas sobre colchón armónico cálido",
            fileName = "Brisa Andina.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_brisa_andina,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:06",
            waveColors = listOf(
                Color(0xFF10B981),
                Color(0xFF34D399),
                Color(0xFF38BDF8),
                Color(0xFFA7F3D0)
            ),
            coverSeed = 5
        ),
        NoviqRingtoneTrack(
            id = "eco_orbital",
            title = "Eco Orbital",
            author = "Noviq Studio",
            subtitle = "Sintetizador cósmico para alertas de repaso",
            fileName = "Eco Orbital.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_eco_orbital,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFF6366F1),
                Color(0xFF38BDF8),
                Color(0xFFD946EF),
                Color(0xFF1E40AF)
            ),
            coverSeed = 6
        ),
        NoviqRingtoneTrack(
            id = "sintetizador_ambar",
            title = "Sintetizador Ámbar",
            author = "Noviq Studio",
            subtitle = "Timbre cálido con pulso de marimba eléctrica",
            fileName = "Sintetizador Ambar.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_sintetizador_ambar,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFFF59E0B),
                Color(0xFFF97316),
                Color(0xFFFDE047),
                Color(0xFFEF4444)
            ),
            coverSeed = 7
        ),
        NoviqRingtoneTrack(
            id = "campana_pitagoras",
            title = "Campana Pitágoras",
            author = "Noviq Studio",
            subtitle = "Intervalos armónicos inspirados en proporciones",
            fileName = "Campana Pitagoras.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_campana_pitagoras,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFF14B8A6),
                Color(0xFFFBBF24),
                Color(0xFF0EA5E9),
                Color(0xFF5EEAD4)
            ),
            coverSeed = 8
        ),
        NoviqRingtoneTrack(
            id = "horizonte_lofi",
            title = "Horizonte Lo-Fi",
            author = "Noviq Studio",
            subtitle = "Tono suave y relajante para lectura nocturna",
            fileName = "Horizonte Lo-Fi.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_horizonte_lofi,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFFEC4899),
                Color(0xFFF97316),
                Color(0xFF8B5CF6),
                Color(0xFFFDA4AF)
            ),
            coverSeed = 9
        ),
        NoviqRingtoneTrack(
            id = "impulso_estelar",
            title = "Impulso Estelar",
            author = "Noviq Studio",
            subtitle = "Arpegio ascendente de logro desbloqueado",
            fileName = "Impulso Estelar.wav",
            mimeType = "audio/wav",
            rawResId = R.raw.tone_impulso_estelar,
            coverResId = null,
            isStarTrack = false,
            durationHintLabel = "0:05",
            waveColors = listOf(
                Color(0xFF22C55E),
                Color(0xFF06B6D4),
                Color(0xFFA855F7),
                Color(0xFF86EFAC)
            ),
            coverSeed = 10
        )
    )
}
