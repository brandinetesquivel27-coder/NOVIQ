package com.example.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

class NoviqHaptics(
    context: Context?,
    private val composeHaptic: HapticFeedback?,
    var enabled: Boolean = true
) {
    private val vibrator: Vibrator? = if (context != null) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    } else {
        null
    }

    val hasVibrator: Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    private val supportsRichPrimitives: Boolean = run {
        val vib = vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib != null) {
            runCatching {
                vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK
                )
            }.getOrDefault(false)
        } else {
            false
        }
    }

    private val supportsAmplitudeControl: Boolean = run {
        val vib = vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vib != null) {
            runCatching { vib.hasAmplitudeControl() }.getOrDefault(false)
        } else {
            false
        }
    }

    val isHighQualityMotor: Boolean = hasVibrator && (supportsRichPrimitives || supportsAmplitudeControl)

    val motorDescription: String = when {
        !hasVibrator -> "Vibración estándar del sistema"
        supportsRichPrimitives -> "Motor háptico HD de precisión detectado"
        supportsAmplitudeControl -> "Motor háptico con control de amplitud detectado"
        else -> "Motor de vibración básico detectado"
    }

    fun tap() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amp = if (supportsAmplitudeControl) 135 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(14L, amp))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(14L)
                }
            }
        }
    }

    fun tick() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.52f)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amp = if (supportsAmplitudeControl) 88 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(9L, amp))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(9L)
                }
            }
        }
    }

    fun confirm() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f, 36)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val amp = if (supportsAmplitudeControl) 175 else VibrationEffect.DEFAULT_AMPLITUDE
                    vib.vibrate(VibrationEffect.createOneShot(20L, amp))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(20L)
                }
            }
        }
    }

    fun error() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 18L, 45L, 22L),
                            intArrayOf(0, 140, 0, 180),
                            -1
                        )
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(32L)
                }
            }
        }
    }

    fun pageFlip() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.58f, 22)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 10L, 22L, 14L),
                            intArrayOf(0, 85, 0, 125),
                            -1
                        )
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(16L)
                }
            }
        }
    }

    fun formulaSolve() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.92f, 45)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 14L, 38L, 22L),
                            intArrayOf(0, 130, 0, 195),
                            -1
                        )
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(24L)
                }
            }
        }
    }

    fun celebrate() {
        if (!enabled) return
        val vib = vibrator
        if (!hasVibrator || vib == null) {
            runCatching { composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress) }
            return
        }
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsRichPrimitives -> {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f, 42)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 55)
                        .compose()
                    vib.vibrate(effect)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 14L, 36L, 18L, 45L, 28L),
                            intArrayOf(0, 120, 0, 165, 0, 220),
                            -1
                        )
                    )
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vib.vibrate(36L)
                }
            }
        }
    }

    fun errorBuzz() = error()
}

val LocalNoviqHaptics = staticCompositionLocalOf {
    NoviqHaptics(context = null, composeHaptic = null, enabled = false)
}

@Composable
fun rememberNoviqHaptics(enabled: Boolean): NoviqHaptics {
    val context = LocalContext.current
    val composeHaptic = LocalHapticFeedback.current
    return remember(context, composeHaptic) {
        NoviqHaptics(context.applicationContext, composeHaptic, enabled)
    }.apply {
        this.enabled = enabled
    }
}
