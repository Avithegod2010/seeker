package dev.seeker.overlay

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import dev.seeker.core.model.HapticStrength
import kotlin.math.roundToInt

/** A moment in the gesture. Each one has its own rhythm so it can be felt apart. */
enum class HapticEvent {
    PRESS, HOVER, RING, FIRE, PAGE, CANCEL,
}

/**
 * One place for every tactile cue.
 *
 * Hover stays on the view's cheap system feedback because it can fire many times a
 * second; the events that mean something (open, fire, page, cancel) use the real
 * vibrator with distinct waveforms. Devices with no vibrator fall back to view
 * feedback instead of pretending.
 */
class Haptics(private val context: Context) {

    private val vibrator: Vibrator? = context.getSystemService(Vibrator::class.java)
    private var view: View? = null

    var strength: HapticStrength = HapticStrength.MEDIUM
    var enabled: Boolean = true

    fun bind(view: View) {
        this.view = view
    }

    fun perform(event: HapticEvent) {
        if (!enabled) return

        val device = vibrator
        if (device?.hasVibrator() == true) {
            runCatching { device.vibrate(effectFor(event)) }
        } else {
            @Suppress("DEPRECATION")
            view?.performHapticFeedback(constantFor(event))
        }

        if (event != HapticEvent.HOVER) {
            Log.d(TAG, "haptic=$event strength=${strength.name}")
        }
    }

    private fun effectFor(event: HapticEvent): VibrationEffect {
        val scale = when (strength) {
            HapticStrength.LIGHT -> 0.55f
            HapticStrength.MEDIUM -> 1f
            HapticStrength.STRONG -> 1.45f
        }
        val amplitude = when (strength) {
            HapticStrength.LIGHT -> 70
            HapticStrength.MEDIUM -> 140
            HapticStrength.STRONG -> 220
        }

        fun ms(value: Int): Long = (value * scale).roundToInt().coerceAtLeast(1).toLong()

        // Alternating amplitudes: even indices buzz, odd indices are the gap.
        val timings = when (event) {
            HapticEvent.PRESS -> longArrayOf(ms(16))
            HapticEvent.HOVER -> longArrayOf(ms(9))
            HapticEvent.RING -> longArrayOf(ms(12), ms(28), ms(20))
            HapticEvent.FIRE -> longArrayOf(ms(10), ms(30), ms(38))
            HapticEvent.PAGE -> longArrayOf(ms(10), ms(22), ms(10), ms(22), ms(26))
            HapticEvent.CANCEL -> longArrayOf(ms(55))
        }
        val amplitudes = IntArray(timings.size) { index -> if (index % 2 == 0) amplitude else 0 }
        return VibrationEffect.createWaveform(timings, amplitudes, -1)
    }

    private fun constantFor(event: HapticEvent): Int = when (event) {
        HapticEvent.HOVER -> HapticFeedbackConstants.CLOCK_TICK
        HapticEvent.PRESS -> HapticFeedbackConstants.KEYBOARD_TAP
        HapticEvent.RING -> HapticFeedbackConstants.KEYBOARD_TAP
        HapticEvent.FIRE -> HapticFeedbackConstants.LONG_PRESS
        HapticEvent.PAGE -> HapticFeedbackConstants.KEYBOARD_TAP
        HapticEvent.CANCEL -> HapticFeedbackConstants.CLOCK_TICK
    }

    /** Silences a pattern in flight (used when the master switch goes off). */
    fun release() {
        runCatching { vibrator?.cancel() }
    }

    private companion object {
        const val TAG = "SeekerHaptic"
    }
}
