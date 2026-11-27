package com.vocab.app

import android.content.Context

object TimerStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_ENABLED = "quiz_timer_enabled"
    private const val KEY_SECONDS = "quiz_timer_seconds"

    const val MIN_SECONDS = 3
    const val MAX_SECONDS = 120
    const val DEFAULT_SECONDS = 10

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getSeconds(context: Context): Int {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_SECONDS, DEFAULT_SECONDS)
        return saved.coerceIn(MIN_SECONDS, MAX_SECONDS)
    }

    fun setSeconds(context: Context, seconds: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_SECONDS, seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)).apply()
    }
}
