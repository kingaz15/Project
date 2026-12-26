package com.example.project.data.theme

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Persists the user's preferred app theme mode (System, Light, or Dark) in SharedPreferences.
 */
class ThemePreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "ecommerce_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
