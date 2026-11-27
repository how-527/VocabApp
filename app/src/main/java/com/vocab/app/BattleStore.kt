package com.vocab.app

import android.content.Context

object BattleStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_NAME = "battle_name"
    private const val KEY_LAST_IP = "battle_last_ip"

    fun getName(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NAME, "") ?: ""
    }

    fun setName(context: Context, name: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_NAME, name).apply()
    }

    fun getLastIp(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_IP, "") ?: ""
    }

    fun setLastIp(context: Context, ip: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LAST_IP, ip).apply()
    }
}
