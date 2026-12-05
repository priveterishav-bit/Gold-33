package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundAndHaptics {

    @Volatile
    private var activePlayer: MediaPlayer? = null

    fun playConfirmationFeedback(
        context: Context,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        playPaymentSound(context, soundEnabled, hapticsEnabled)
    }

    fun playPaymentSound(
        context: Context,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean = false
    ) {
        if (hapticsEnabled) {
            triggerSuccessHaptic(context)
        }
        if (!soundEnabled) return

        val appCtx = context.applicationContext
        val playedAttached = runCatching {
            activePlayer?.let { prev ->
                runCatching {
                    if (prev.isPlaying) prev.stop()
                    prev.release()
                }
                activePlayer = null
            }

            val player = MediaPlayer.create(appCtx, R.raw.payment_confirm)
                ?: throw IllegalStateException("MediaPlayer could not load R.raw.payment_confirm")

            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setOnCompletionListener { mp ->
                runCatching { mp.release() }
                if (activePlayer === mp) {
                    activePlayer = null
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                if (activePlayer === mp) {
                    activePlayer = null
                }
                CoroutineScope(Dispatchers.Default).launch { playSyntheticChime() }
                true
            }
            activePlayer = player
            player.seekTo(0)
            player.start()
            true
        }.getOrDefault(false)

        if (!playedAttached) {
            CoroutineScope(Dispatchers.Default).launch {
                playSyntheticChime()
            }
        }
    }

    fun triggerTapHaptic(context: Context, hapticsEnabled: Boolean) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        }
    }

    private fun triggerSuccessHaptic(context: Context) {
        runCatching {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 40L, 60L, 80L)
                val amplitudes = intArrayOf(0, 140, 0, 220)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 40L, 60L, 80L), -1)
            }
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun playSyntheticChime() {
        runCatching {
            val sampleRate = 44100
            val durationSec = 0.42
            val totalSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(totalSamples)

            val splitSample = (sampleRate * 0.13).toInt()
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val sampleVal = if (i < splitSample) {
                    val env = exp(-t * 14.0) * (i.coerceAtMost(200) / 200.0)
                    sin(2.0 * PI * 1046.50 * t) * env * 0.45
                } else {
                    val t2 = (i - splitSample).toDouble() / sampleRate
                    val env = exp(-t2 * 9.0) * ((i - splitSample).coerceAtMost(200) / 200.0)
                    (sin(2.0 * PI * 1567.98 * t2) * 0.55 + sin(2.0 * PI * 2093.0 * t2) * 0.25) * env
                }
                pcm[i] = (sampleVal * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            val bufferSize = totalSamples * 2
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(pcm, 0, pcm.size)
            audioTrack.play()
            Thread.sleep(500)
            audioTrack.stop()
            audioTrack.release()
        }
    }
}
