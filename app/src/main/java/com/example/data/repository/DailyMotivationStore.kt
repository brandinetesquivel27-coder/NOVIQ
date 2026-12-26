package com.example.data.repository

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.remote.MotivationMood
import com.example.data.remote.MotivationalMessageResult
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class AnimeCompanionGender {
    MALE,
    FEMALE
}

enum class AnimeCompanionPose(val label: String) {
    WARM_GREETING("Saludo cálido"),
    PLAYFUL_WINK("Guiño cómplice"),
    ENCOURAGING_FIST("Impulso firme"),
    HAND_OVER_HEART("Apoyo sincero"),
    SERENE_FOCUS("Calma serena")
}

enum class AnimeSceneStyle(
    val label: String,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val backdropTop: Color,
    val backdropBottom: Color
) {
    AURORA_NOCTURNA(
        label = "Aurora Nocturna",
        primaryGlow = Color(0xFF60A5FA),
        secondaryGlow = Color(0xFFA78BFA),
        backdropTop = Color(0xFF0D1324),
        backdropBottom = Color(0xFF17213A)
    ),
    BRISA_CIAN(
        label = "Brisa Cian",
        primaryGlow = Color(0xFF38BDF8),
        secondaryGlow = Color(0xFF2DD4BF),
        backdropTop = Color(0xFF0A192A),
        backdropBottom = Color(0xFF122C42)
    ),
    ESTUDIO_DORADO(
        label = "Luz Dorada",
        primaryGlow = Color(0xFFFBBF24),
        secondaryGlow = Color(0xFFF97316),
        backdropTop = Color(0xFF191526),
        backdropBottom = Color(0xFF2A2037)
    ),
    LUMINOSO_ROSE(
        label = "Destello Rose",
        primaryGlow = Color(0xFFF472B6),
        secondaryGlow = Color(0xFFC084FC),
        backdropTop = Color(0xFF1A1128),
        backdropBottom = Color(0xFF2D1B3F)
    )
}

/**
 * Calibrated normalized bitmap coordinates (0f..1f across the 896x1200 portrait)
 * for subtle feathered eyelid blinks and occasional winks over high-detail anime illustrations.
 */
data class AnimeEyeCalibration(
    val leftEyeX: Float,
    val leftEyeY: Float,
    val rightEyeX: Float,
    val rightEyeY: Float,
    val eyeWidthNorm: Float,
    val eyelidSkinColor: Color,
    val lashColor: Color = Color(0xFF1B2030)
)

data class DailyAnimeCompanion(
    val id: String,
    val displayName: String,
    val roleLabel: String,
    val personalityHint: String,
    val gender: AnimeCompanionGender,
    @DrawableRes val portraitRes: Int,
    val portraitAspectRatio: Float,
    val defaultPose: AnimeCompanionPose,
    val defaultSceneStyle: AnimeSceneStyle,
    val eyeCalibration: AnimeEyeCalibration
)

data class DailyMotivationRecord(
    val dateKey: String,
    val companionId: String,
    val phrase: String,
    val encouragementTip: String,
    val companionCue: String,
    val resolvedMood: MotivationMood,
    val isAiGenerated: Boolean,
    val deliveredToday: Boolean = false
) {
    fun toMessageResult(): MotivationalMessageResult = MotivationalMessageResult(
        phrase = phrase,
        encouragementTip = encouragementTip,
        companionCue = companionCue,
        resolvedMood = resolvedMood,
        isAiGenerated = isAiGenerated
    )
}

object DailyAnimeCompanionCatalog {

    private const val PORTRAIT_ASPECT_3_4 = 896f / 1200f

    val all: List<DailyAnimeCompanion> = listOf(
        DailyAnimeCompanion(
            id = "sora_m",
            displayName = "Sora",
            roleLabel = "Impulso firme",
            personalityHint = "cercano, energético y positivo",
            gender = AnimeCompanionGender.MALE,
            portraitRes = R.drawable.img_anime_sora,
            portraitAspectRatio = PORTRAIT_ASPECT_3_4,
            defaultPose = AnimeCompanionPose.PLAYFUL_WINK,
            defaultSceneStyle = AnimeSceneStyle.AURORA_NOCTURNA,
            eyeCalibration = AnimeEyeCalibration(
                leftEyeX = 0.4007f,
                leftEyeY = 0.3452f,
                rightEyeX = 0.6077f,
                rightEyeY = 0.3393f,
                eyeWidthNorm = 0.098f,
                eyelidSkinColor = Color(0xFFFCDABE)
            )
        ),
        DailyAnimeCompanion(
            id = "kaito_m",
            displayName = "Kaito",
            roleLabel = "Brisa constante",
            personalityHint = "alegre, protector y motivador",
            gender = AnimeCompanionGender.MALE,
            portraitRes = R.drawable.img_anime_kaito,
            portraitAspectRatio = PORTRAIT_ASPECT_3_4,
            defaultPose = AnimeCompanionPose.WARM_GREETING,
            defaultSceneStyle = AnimeSceneStyle.BRISA_CIAN,
            eyeCalibration = AnimeEyeCalibration(
                leftEyeX = 0.3940f,
                leftEyeY = 0.3743f,
                rightEyeX = 0.6027f,
                rightEyeY = 0.3727f,
                eyeWidthNorm = 0.099f,
                eyelidSkinColor = Color(0xFFFEE3D0)
            )
        ),
        DailyAnimeCompanion(
            id = "ren_m",
            displayName = "Ren",
            roleLabel = "Calma y foco",
            personalityHint = "sereno, analítico y confiable",
            gender = AnimeCompanionGender.MALE,
            portraitRes = R.drawable.img_anime_ren,
            portraitAspectRatio = PORTRAIT_ASPECT_3_4,
            defaultPose = AnimeCompanionPose.SERENE_FOCUS,
            defaultSceneStyle = AnimeSceneStyle.AURORA_NOCTURNA,
            eyeCalibration = AnimeEyeCalibration(
                leftEyeX = 0.3923f,
                leftEyeY = 0.3410f,
                rightEyeX = 0.5988f,
                rightEyeY = 0.3368f,
                eyeWidthNorm = 0.090f,
                eyelidSkinColor = Color(0xFFD2BCC9)
            )
        ),
        DailyAnimeCompanion(
            id = "hina_f",
            displayName = "Hina",
            roleLabel = "Apoyo cálido",
            personalityHint = "dulce, empática y tierna",
            gender = AnimeCompanionGender.FEMALE,
            portraitRes = R.drawable.img_anime_hina,
            portraitAspectRatio = PORTRAIT_ASPECT_3_4,
            defaultPose = AnimeCompanionPose.HAND_OVER_HEART,
            defaultSceneStyle = AnimeSceneStyle.ESTUDIO_DORADO,
            eyeCalibration = AnimeEyeCalibration(
                leftEyeX = 0.3850f,
                leftEyeY = 0.3635f,
                rightEyeX = 0.6138f,
                rightEyeY = 0.3635f,
                eyeWidthNorm = 0.082f,
                eyelidSkinColor = Color(0xFFFDE3CA)
            )
        ),
        DailyAnimeCompanion(
            id = "aoi_f",
            displayName = "Aoi",
            roleLabel = "Energía viva",
            personalityHint = "chispeante, entusiasta y tierna",
            gender = AnimeCompanionGender.FEMALE,
            portraitRes = R.drawable.img_anime_aoi,
            portraitAspectRatio = PORTRAIT_ASPECT_3_4,
            defaultPose = AnimeCompanionPose.ENCOURAGING_FIST,
            defaultSceneStyle = AnimeSceneStyle.BRISA_CIAN,
            eyeCalibration = AnimeEyeCalibration(
                leftEyeX = 0.3912f,
                leftEyeY = 0.3360f,
                rightEyeX = 0.6071f,
                rightEyeY = 0.3360f,
                eyeWidthNorm = 0.092f,
                eyelidSkinColor = Color(0xFFFFEAD7)
            )
        )
    )

    fun findById(id: String?): DailyAnimeCompanion =
        all.firstOrNull { it.id == id } ?: all.first()

    fun pickForDate(dateKey: String, userId: String): DailyAnimeCompanion {
        val combined = "$dateKey|$userId"
        var hash = 17
        for (ch in combined) {
            hash = hash * 31 + ch.code
        }
        val idx = abs(hash) % all.size
        return all[idx]
    }
}

class DailyMotivationStore(context: Context) {
    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences("noviq_daily_motivation_v2", Context.MODE_PRIVATE)

    fun loadForDate(userId: String, dateKey: String): DailyMotivationRecord? {
        val safeUid = sanitizeUid(userId)
        val raw = prefs.getString("daily_$safeUid", null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            if (obj.optString("dateKey") != dateKey) return null
            val companionId = obj.optString("companionId").trim()
            val phrase = obj.optString("phrase").trim()
            if (companionId.isBlank() || phrase.isBlank()) return null
            val mood = runCatching {
                MotivationMood.valueOf(obj.optString("resolvedMood", MotivationMood.ON_STREAK.name))
            }.getOrDefault(MotivationMood.ON_STREAK)
            DailyMotivationRecord(
                dateKey = dateKey,
                companionId = companionId,
                phrase = phrase,
                encouragementTip = obj.optString("encouragementTip"),
                companionCue = obj.optString("companionCue"),
                resolvedMood = mood,
                isAiGenerated = obj.optBoolean("isAiGenerated", false),
                deliveredToday = obj.optBoolean("deliveredToday", false)
            )
        }.getOrNull()
    }

    fun saveForDate(userId: String, record: DailyMotivationRecord) {
        val safeUid = sanitizeUid(userId)
        val obj = JSONObject().apply {
            put("dateKey", record.dateKey)
            put("companionId", record.companionId)
            put("phrase", record.phrase)
            put("encouragementTip", record.encouragementTip)
            put("companionCue", record.companionCue)
            put("resolvedMood", record.resolvedMood.name)
            put("isAiGenerated", record.isAiGenerated)
            put("deliveredToday", record.deliveredToday)
        }
        prefs.edit().putString("daily_$safeUid", obj.toString()).apply()
    }

    fun markDeliveredToday(userId: String, dateKey: String) {
        val existing = loadForDate(userId, dateKey) ?: return
        if (!existing.deliveredToday) {
            saveForDate(userId, existing.copy(deliveredToday = true))
        }
    }

    private fun sanitizeUid(uid: String): String =
        uid.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "guest" }

    companion object {
        fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun remainingUntilTomorrowLabel(nowMillis: Long = System.currentTimeMillis()): String {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val nextMidnight = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val diffMin = ((nextMidnight.timeInMillis - cal.timeInMillis) / 60_000L).coerceAtLeast(1L)
            val hours = diffMin / 60L
            val mins = diffMin % 60L
            return "${hours}h ${mins}m"
        }
    }
}
