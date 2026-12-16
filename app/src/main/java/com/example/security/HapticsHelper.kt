package com.example.security

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.roundToInt

enum class HapticSensitivity(val amplitudeScale: Float, val label: String, val description: String) {
    LIGHT(0.45f, "Light", "Subtle, gentle micro-ticks"),
    MEDIUM(1.0f, "Medium", "Balanced tactile feedback"),
    STRONG(1.6f, "Strong", "Pronounced physical feel")
}

class HapticsHelper(private val context: Context) {

    companion object {
        const val MIN_HAPTIC_LEVEL = 1
        const val MAX_HAPTIC_LEVEL = 5
        const val DEFAULT_HAPTIC_LEVEL = 3

        fun clampLevel(level: Int): Int = level.coerceIn(MIN_HAPTIC_LEVEL, MAX_HAPTIC_LEVEL)

        fun levelLabel(level: Int): String = when (clampLevel(level)) {
            1 -> "Subtle"
            2 -> "Light"
            3 -> "Balanced"
            4 -> "Crisp"
            else -> "Strong"
        }

        fun levelToSensitivity(level: Int): HapticSensitivity = when (clampLevel(level)) {
            1, 2 -> HapticSensitivity.LIGHT
            3 -> HapticSensitivity.MEDIUM
            else -> HapticSensitivity.STRONG
        }

        fun sensitivityToLevel(sensitivity: HapticSensitivity): Int = when (sensitivity) {
            HapticSensitivity.LIGHT -> 1
            HapticSensitivity.MEDIUM -> 3
            HapticSensitivity.STRONG -> 5
        }
    }

    var hapticLevel: Int = DEFAULT_HAPTIC_LEVEL
        set(value) {
            val clamped = clampLevel(value)
            field = clamped
            sensitivityField = levelToSensitivity(clamped)
        }

    private var sensitivityField: HapticSensitivity = HapticSensitivity.MEDIUM

    var sensitivity: HapticSensitivity
        get() = sensitivityField
        set(value) {
            sensitivityField = value
            hapticLevel = sensitivityToLevel(value)
        }

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private fun levelAmplitudeScale(): Float = when (hapticLevel) {
        1 -> 0.35f
        2 -> 0.65f
        3 -> 1.00f
        4 -> 1.35f
        else -> 1.75f
    }

    private fun levelDurationScale(): Float = when (hapticLevel) {
        1 -> 0.65f
        2 -> 0.80f
        3 -> 1.00f
        4 -> 1.15f
        else -> 1.30f
    }

    private fun scaleAmplitude(amp: Int): Int {
        if (amp <= 0) return 0
        return (amp * levelAmplitudeScale()).roundToInt().coerceIn(1, 255)
    }

    private fun scaleDuration(ms: Long): Long {
        return (ms * levelDurationScale()).roundToInt().toLong().coerceAtLeast(4L)
    }

    fun cardSlide() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(90)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(10), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(12))
            }
        }
    }

    /**
     * Subtle micro-tick during active finger dragging to simulate physical resistance
     */
    fun cardDragTick() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(60)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(8), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(8))
            }
        }
    }

    /**
     * Crisp physical lift pulse when holding a card engages drag-to-reorder mode
     */
    fun cardPickUp() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(12), 18, scaleDuration(22))
                val amplitudes = intArrayOf(0, scaleAmplitude(115), 0, scaleAmplitude(225))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(28))
            }
        }
    }

    /**
     * Distinct mechanical detent click fired each time a dragged card crosses over another card
     */
    fun cardReorderTick() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(155)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(12), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(14))
            }
        }
    }

    /**
     * Solid damped settle thud when releasing a reordered card into its new slot
     */
    fun cardDropSettle() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(14), 20, scaleDuration(16))
                val amplitudes = intArrayOf(0, scaleAmplitude(195), 0, scaleAmplitude(105))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(24))
            }
        }
    }

    /**
     * Tactile cascading cards-ruffle effect when cards fan out into the stack
     */
    fun stackExpand() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(10), 22, scaleDuration(14), 25, scaleDuration(20))
                val amplitudes = intArrayOf(0, scaleAmplitude(75), 0, scaleAmplitude(140), 0, scaleAmplitude(220))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, scaleDuration(12), 20, scaleDuration(18)), -1)
            }
        }
    }

    /**
     * Firm, damped thud when the card stack collapses flush back into the slot
     */
    fun stackCollapse() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(14), 26, scaleDuration(30))
                val amplitudes = intArrayOf(0, scaleAmplitude(110), 0, scaleAmplitude(190))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(35))
            }
        }
    }

    /**
     * Snappy "drawn from wallet" sensation when picking an individual card
     */
    fun cardDraw() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(10), 20, scaleDuration(22))
                val amplitudes = intArrayOf(0, scaleAmplitude(95), 0, scaleAmplitude(210))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(25))
            }
        }
    }

    fun cardSelect() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(115)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(18), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(20))
            }
        }
    }

    fun walletOpen() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(15), 40, scaleDuration(35))
                val amplitudes = intArrayOf(0, scaleAmplitude(80), 0, scaleAmplitude(180))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(40))
            }
        }
    }

    fun walletClose() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(180)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(35), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(50))
            }
        }
    }

    fun cardFlip() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = scaleAmplitude(120)
                vibrator.vibrate(VibrationEffect.createOneShot(scaleDuration(18), amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(scaleDuration(18))
            }
        }
    }

    fun success() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(20), 40, scaleDuration(25))
                val amplitudes = intArrayOf(0, scaleAmplitude(140), 0, scaleAmplitude(220))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, scaleDuration(30), 60, scaleDuration(30)), -1)
            }
        }
    }

    fun error() {
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, scaleDuration(40), 50, scaleDuration(40), 50, scaleDuration(40))
                val amplitudes = intArrayOf(0, scaleAmplitude(220), 0, scaleAmplitude(220), 0, scaleAmplitude(220))
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, scaleDuration(40), 50, scaleDuration(40)), -1)
            }
        }
    }
}
