package com.mentalmath.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.mentalmath.app.R

/**
 * Zero-latency keypad tones. Drop replacement clips into res/raw using the same
 * filenames (digit_tap, backspace, submit, correct, miss) to swap in recordings.
 */
class TonePlayer(context: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val digit = pool.load(context, R.raw.digit_tap, 1)
    private val backspace = pool.load(context, R.raw.backspace, 1)
    private val submit = pool.load(context, R.raw.submit, 1)
    private val correct = pool.load(context, R.raw.correct, 1)
    private val miss = pool.load(context, R.raw.miss, 1)

    fun playDigit(enabled: Boolean) = play(digit, enabled, 0.72f)
    fun playBackspace(enabled: Boolean) = play(backspace, enabled, 0.68f)
    fun playSubmit(enabled: Boolean) = play(submit, enabled, 0.78f)
    fun playCorrect(enabled: Boolean) = play(correct, enabled, 0.84f)
    fun playMiss(enabled: Boolean) = play(miss, enabled, 0.80f)

    fun release() {
        pool.release()
    }

    private fun play(soundId: Int, enabled: Boolean, volume: Float) {
        if (!enabled || soundId == 0) return
        pool.play(soundId, volume, volume, 1, 0, 1f)
    }
}
