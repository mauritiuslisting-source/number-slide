package com.eb.numberslide

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlin.random.Random

/** Short sound effects. A tiny random pitch change keeps repeated slides from sounding robotic. */
class SoundEffects(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val tock = pool.load(context, R.raw.tock, 1)

    var enabled = true

    fun playMove() {
        if (!enabled) return
        pool.play(tock, 0.7f, 0.7f, 1, 0, 0.96f + Random.nextFloat() * 0.08f)
    }

    fun release() = pool.release()
}
