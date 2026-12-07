package com.leicamod.camera.data.repository

import android.content.Context
import com.leicamod.camera.data.model.LeicaFrameSettings
import com.leicamod.camera.data.model.LeicaFrameStyle

class LeicaPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("leica_mod_prefs", Context.MODE_PRIVATE)

    fun loadFrameSettings(): LeicaFrameSettings {
        val styleName = prefs.getString(KEY_STYLE, LeicaFrameStyle.LIGHT.name)
        val style = runCatching { LeicaFrameStyle.valueOf(styleName ?: "") }
            .getOrDefault(LeicaFrameStyle.LIGHT)

        return LeicaFrameSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            style = style,
            saveOriginalCopy = prefs.getBoolean(KEY_SAVE_ORIGINAL, false),
            deviceTitle = prefs.getString(KEY_DEVICE_TITLE, "LEICA MOD · XIAOMI ULTRA VIBE")
                ?: "LEICA MOD · XIAOMI ULTRA VIBE",
            showLutInSubtitle = prefs.getBoolean(KEY_SHOW_LUT, true),
            showTimestampInSubtitle = prefs.getBoolean(KEY_SHOW_TIMESTAMP, true)
        )
    }

    fun saveFrameSettings(settings: LeicaFrameSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putString(KEY_STYLE, settings.style.name)
            .putBoolean(KEY_SAVE_ORIGINAL, settings.saveOriginalCopy)
            .putString(KEY_DEVICE_TITLE, settings.deviceTitle)
            .putBoolean(KEY_SHOW_LUT, settings.showLutInSubtitle)
            .putBoolean(KEY_SHOW_TIMESTAMP, settings.showTimestampInSubtitle)
            .apply()
    }

    fun loadShutterSoundEnabled(): Boolean = prefs.getBoolean(KEY_SHUTTER_SOUND, true)

    fun saveShutterSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHUTTER_SOUND, enabled).apply()
    }

    private companion object {
        const val KEY_ENABLED = "leica_frame_enabled"
        const val KEY_STYLE = "leica_frame_style"
        const val KEY_SAVE_ORIGINAL = "leica_save_original"
        const val KEY_DEVICE_TITLE = "leica_device_title"
        const val KEY_SHOW_LUT = "leica_show_lut_sub"
        const val KEY_SHOW_TIMESTAMP = "leica_show_ts_sub"
        const val KEY_SHUTTER_SOUND = "leica_shutter_sound"
    }
}
