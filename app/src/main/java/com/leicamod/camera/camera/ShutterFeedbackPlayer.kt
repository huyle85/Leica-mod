package com.leicamod.camera.camera

import android.content.Context
import android.media.AudioManager
import android.media.MediaActionSound

class ShutterFeedbackPlayer(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mediaActionSound = runCatching {
        MediaActionSound().apply {
            load(MediaActionSound.SHUTTER_CLICK)
        }
    }.getOrNull()

    fun playShutterSound() {
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT) return
        runCatching {
            mediaActionSound?.play(MediaActionSound.SHUTTER_CLICK)
        }
    }

    fun release() {
        runCatching {
            mediaActionSound?.release()
        }
    }
}
