package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.R

object ChimePlayer {
    private var activePlayer: MediaPlayer? = null

    fun playStartupChime(context: Context, volume: Float = 0.8f) {
        playRawResource(context, R.raw.chime_startup, volume)
    }

    fun playNotificationChime(context: Context, volume: Float = 0.8f) {
        playRawResource(context, R.raw.chime_notification, volume)
    }

    private fun playRawResource(context: Context, rawResId: Int, volume: Float) {
        try {
            release()
            val player = MediaPlayer()
            val afd = context.resources.openRawResourceFd(rawResId) ?: return
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build()
            )
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            val safeVolume = volume.coerceIn(0f, 1f)
            player.setVolume(safeVolume, safeVolume)
            player.setOnCompletionListener { mp ->
                mp.release()
                if (activePlayer === mp) activePlayer = null
            }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                if (activePlayer === mp) activePlayer = null
                true
            }
            player.prepare()
            player.start()
            activePlayer = player
        } catch (e: Exception) {
            Log.w("ChimePlayer", "Unable to play chime: ${e.message}")
        }
    }

    fun release() {
        try {
            activePlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            activePlayer?.release()
        } catch (_: Exception) {
        }
        activePlayer = null
    }
}
