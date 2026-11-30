
package com.example.nfctitan

import android.content.Context

class SettingsManager(context: Context) {

    private val preferences = context.getSharedPreferences(
        "nfc_titan_settings",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val LANGUAGE = "language"
        private const val ANIMATIONS = "animations_enabled"
        private const val SOUND = "sound_enabled"
        private const val AUTO_SAVE = "auto_save"
    }

    fun setLanguage(language: String) {
        if (language != "ar" && language != "en") return

        preferences.edit()
            .putString(LANGUAGE, language)
            .apply()
    }

    fun getLanguage(): String {
        return preferences.getString(LANGUAGE, "ar") ?: "ar"
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(ANIMATIONS, enabled)
            .apply()
    }

    fun areAnimationsEnabled(): Boolean {
        return preferences.getBoolean(ANIMATIONS, true)
    }

    fun setSoundEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(SOUND, enabled)
            .apply()
    }

    fun isSoundEnabled(): Boolean {
        return preferences.getBoolean(SOUND, false)
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(AUTO_SAVE, enabled)
            .apply()
    }

    fun isAutoSaveEnabled(): Boolean {
        return preferences.getBoolean(AUTO_SAVE, true)
    }

    fun resetSettings() {
        preferences.edit()
            .clear()
            .apply()
    }
}
