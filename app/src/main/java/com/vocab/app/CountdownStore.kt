package com.vocab.app

import android.content.Context

object CountdownStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_ENABLED = "countdown_enabled"
    private const val KEY_NAME = "countdown_name"
    private const val KEY_TARGET_DATE = "countdown_target_date" // epoch millis, start of day

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getName(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NAME, "") ?: ""
    }

    fun setName(context: Context, name: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_NAME, name).apply()
    }

    fun getTargetDate(context: Context): Long {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_TARGET_DATE, 0L)
    }

    fun setTargetDate(context: Context, epochMillis: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_TARGET_DATE, epochMillis).apply()
    }
}
