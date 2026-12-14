package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.domain.engine.SoundEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class KhoSoundEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale("en", "IN")
                    tts?.setSpeechRate(1.25f)
                    ttsReady = true
                }
            }
        } catch (_: Throwable) {
            ttsReady = false
        }
    }

    fun playEvent(
        type: SoundEventType,
        sfxVolume: Float,
        voiceEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        if (hapticsEnabled) {
            when (type) {
                SoundEventType.KHO_CALL -> triggerHaptic(45L)
                SoundEventType.TAG_CHEER -> triggerHaptic(80L)
                SoundEventType.WHISTLE_FOUL -> triggerHaptic(120L)
                SoundEventType.POLE_TURN -> triggerHaptic(25L)
                else -> Unit
            }
        }

        if (sfxVolume <= 0.02f) return

        when (type) {
            SoundEventType.WHISTLE_START -> playWhistle(durationMs = 340, trillHz = 36f, volume = sfxVolume)
            SoundEventType.WHISTLE_END -> playWhistle(durationMs = 520, trillHz = 28f, volume = sfxVolume)
            SoundEventType.WHISTLE_FOUL -> playWhistle(durationMs = 240, trillHz = 18f, volume = sfxVolume, lowPitch = true)
            SoundEventType.KHO_CALL -> {
                playDholHit(sfxVolume)
                if (voiceEnabled && ttsReady) {
                    tts?.setPitch(1.1f)
                    tts?.speak("Kho!", TextToSpeech.QUEUE_FLUSH, null, "kho_call")
                }
            }
            SoundEventType.TAG_CHEER -> playCrowdCheer(sfxVolume)
            SoundEventType.POLE_TURN -> playWhoosh(sfxVolume * 0.7f, 120)
            SoundEventType.DODGE_WHOOSH -> playWhoosh(sfxVolume * 0.8f, 150)
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(durationMs: Long) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                v.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    private fun playWhistle(
        durationMs: Int,
        trillHz: Float,
        volume: Float,
        lowPitch: Boolean = false
    ) {
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            val f1 = if (lowPitch) 2100f else 2850f
            val f2 = if (lowPitch) 2350f else 3180f
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = (1f - exp(-t * 45f)) * exp(-maxOf(0f, t - durationMs / 1000f + 0.06f) * 35f)
                val trill = 0.72f + 0.28f * sin(2f * PI.toFloat() * trillHz * t)
                val wave = 0.55f * sin(2f * PI.toFloat() * f1 * t) + 0.45f * sin(2f * PI.toFloat() * f2 * t)
                pcm[i] = (wave * env * trill * volume * 14000f).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playDholHit(volume: Float) {
        scope.launch {
            val count = (sampleRate * 160) / 1000
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val freq = 140f * exp(-t * 14f) + 68f
                val env = exp(-t * 22f)
                val wave = sin(2f * PI.toFloat() * freq * t) + 0.3f * sin(2f * PI.toFloat() * 420f * t) * exp(-t * 40f)
                pcm[i] = (wave * env * volume * 18000f).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playCrowdCheer(volume: Float) {
        scope.launch {
            val count = (sampleRate * 480) / 1000
            val pcm = ShortArray(count)
            var lp = 0f
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = sin((t / 0.48f) * PI.toFloat()).coerceAtLeast(0f)
                val noise = Random.nextFloat() * 2f - 1f
                lp = lp * 0.78f + noise * 0.22f
                val chime = 0.35f * sin(2f * PI.toFloat() * 523.25f * t) +
                    0.35f * sin(2f * PI.toFloat() * 659.25f * t) +
                    0.30f * sin(2f * PI.toFloat() * 783.99f * t)
                val mixed = lp * 0.65f + chime * 0.35f * exp(-t * 4f)
                pcm[i] = (mixed * env * volume * 16000f).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playWhoosh(volume: Float, durationMs: Int) {
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            var lp = 0f
            for (i in 0 until count) {
                val t = i.toFloat() / sampleRate
                val env = sin((t / (durationMs / 1000f)) * PI.toFloat()).coerceAtLeast(0f)
                val noise = Random.nextFloat() * 2f - 1f
                lp = lp * 0.6f + noise * 0.4f
                pcm[i] = (lp * env * volume * 11000f).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun writePcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L) / sampleRate + 40L)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
    }
}
