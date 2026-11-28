
package com.vocab.app

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    private const val PREFS_NAME = "theme_settings"
    private const val KEY_THEME_MODE = "theme_mode"

    const val FOLLOW_SYSTEM = 0
    const val DARK = 1
    const val LIGHT = 2

    fun getMode(context: Context): Int {
        return context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).getInt(KEY_THEME_MODE, FOLLOW_SYSTEM)
    }

    fun setMode(context: Context, mode: Int) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putInt(KEY_THEME_MODE, mode)
            .apply()

        applySavedTheme(context)
    }

    fun applySavedTheme(context: Context) {
        when (getMode(context)) {
            DARK -> {
                AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_YES
                )
            }

            LIGHT -> {
                AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_NO
                )
            }

            else -> {
                AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                )
            }
        }
    }

    fun getModeName(mode: Int): String {
        return when (mode) {
            DARK -> "Dark（OLED 純黑）"
            LIGHT -> "Light"
            else -> "Follow system"
        }
    }
}
