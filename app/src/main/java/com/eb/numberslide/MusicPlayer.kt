package com.eb.numberslide

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/** Plays the looping background music. Created lazily so a muted game never loads it. */
class MusicPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var enabled = false
    private var foreground = false

    fun setEnabled(on: Boolean) {
        enabled = on
        update()
    }

    fun onForeground() {
        foreground = true
        update()
    }

    fun onBackground() {
        foreground = false
        update()
    }

    fun release() {
        player?.release()
        player = null
    }

    private fun update() {
        if (enabled && foreground) {
            val p = player ?: MediaPlayer.create(context, R.raw.calm_loop)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                isLooping = true
                setVolume(0.45f, 0.45f)
            }.also { player = it } ?: return
            if (!p.isPlaying) p.start()
        } else {
            player?.takeIf { it.isPlaying }?.pause()
        }
    }
}
