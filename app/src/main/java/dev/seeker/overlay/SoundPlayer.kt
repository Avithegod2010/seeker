package dev.seeker.overlay

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import dev.seeker.core.model.SoundStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * The six pick sounds, synthesised on the device.
 *
 * Nothing is bundled and nothing is copied: each style is a different handful of
 * decaying partials with a touch of smoothed noise. Buffers are built once, on
 * first use, and played through a short static [AudioTrack].
 */
class SoundPlayer(context: Context) {

    private val audioManager: AudioManager? = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val buffers = HashMap<SoundStyle, ShortArray>()
    private val active = mutableListOf<AudioTrack>()

    fun play(style: SoundStyle) {
        // The phone's silent mode wins over the app's own switch.
        if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return

        val buffer = buffers.getOrPut(style) { build(style) }
        val track = runCatching { start(buffer) }.getOrNull() ?: return
        active += track

        val durationMs = buffer.size * 1000L / SAMPLE_RATE
        handler.postDelayed({
            active.remove(track)
            runCatching { track.stop() }
            runCatching { track.release() }
        }, durationMs + 150L)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        active.forEach {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        active.clear()
    }

    private fun start(buffer: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(buffer.size * 2)
            .build()

        track.write(buffer, 0, buffer.size)
        track.setVolume(VOLUME)
        track.play()
        return track
    }

    private fun build(style: SoundStyle): ShortArray {
        val seconds = when (style) {
            SoundStyle.TILE -> 0.10
            SoundStyle.PEBBLE -> 0.16
            SoundStyle.GLASS -> 0.34
            SoundStyle.KEYS -> 0.17
            SoundStyle.NOIR -> 0.17
            SoundStyle.WOOD -> 0.13
        }
        val audible = (SAMPLE_RATE * seconds).toInt()
        // A static track needs a little room; the tail is silence, never a click.
        val frames = (SAMPLE_RATE * seconds.coerceAtLeast(0.30)).toInt()
        val out = DoubleArray(frames)
        val random = Random(SEED + style.ordinal * 97)

        // One-pole smoothed noise: a soft breath, never a hiss.
        var smooth = 0.0
        for (i in 0 until audible) {
            val t = i.toDouble() / SAMPLE_RATE
            smooth += ((random.nextDouble() * 2.0 - 1.0) - smooth) * 0.32
            out[i] = when (style) {
                SoundStyle.TILE ->
                    0.55 * sin(TAU * 520.0 * t) * decay(t, 55.0) +
                        0.16 * smooth * decay(t, 150.0)

                SoundStyle.PEBBLE ->
                    0.62 * sin(TAU * (210.0 * t - 200.0 * t * t)) * decay(t, 24.0) +
                        0.10 * smooth * decay(t, 120.0)

                SoundStyle.GLASS ->
                    0.50 * sin(TAU * 1318.0 * t) * decay(t, 11.0) +
                        0.22 * sin(TAU * 1975.0 * t) * decay(t, 17.0) +
                        0.10 * sin(TAU * 2637.0 * t) * decay(t, 26.0) +
                        0.18 * smooth * decay(t, 190.0)

                SoundStyle.KEYS ->
                    0.55 * sin(TAU * 880.0 * t) * decay(t, 70.0) +
                        secondTap(t, 0.05, 660.0, 80.0) +
                        0.10 * smooth * decay(t, 260.0)

                SoundStyle.NOIR ->
                    0.60 * sin(TAU * 120.0 * t) * decay(t, 22.0) +
                        0.26 * sin(TAU * 180.0 * t) * decay(t, 30.0)

                SoundStyle.WOOD ->
                    0.55 * sin(TAU * 440.0 * t) * decay(t, 48.0) +
                        0.24 * sin(TAU * 660.0 * t) * decay(t, 60.0) +
                        0.22 * smooth * decay(t, 200.0)
            }
        }

        // 2 ms fades at the audible edges, so no style starts or ends on a step.
        val fade = (SAMPLE_RATE * 0.002).toInt().coerceAtLeast(1)
        for (i in 0 until fade) {
            val f = i.toDouble() / fade
            out[i] *= f
            out[audible - 1 - i] *= f
        }

        val target = when (style) {
            SoundStyle.TILE -> 0.34
            SoundStyle.PEBBLE -> 0.50
            SoundStyle.GLASS -> 0.30
            SoundStyle.KEYS -> 0.36
            SoundStyle.NOIR -> 0.46
            SoundStyle.WOOD -> 0.42
        }
        val peak = out.maxOf { abs(it) }.coerceAtLeast(0.0001)
        val gain = target / peak

        return ShortArray(frames) { index ->
            val value = out[index] * gain * Short.MAX_VALUE
            value.toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun secondTap(t: Double, start: Double, frequency: Double, rate: Double): Double {
        val local = t - start
        if (local <= 0.0) return 0.0
        return 0.45 * sin(TAU * frequency * local) * decay(local, rate)
    }

    private fun decay(t: Double, rate: Double): Double = exp(-rate * t)

    private companion object {
        const val SAMPLE_RATE = 22_050
        const val VOLUME = 0.55f
        const val TAU = 2.0 * PI
        const val SEED = 0x5EEC
    }
}
