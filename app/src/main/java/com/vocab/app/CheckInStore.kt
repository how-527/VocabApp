package com.vocab.app

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CheckInStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_CHECKINS = "checkin_dates"
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getCheckedDates(context: Context): MutableSet<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_CHECKINS, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun isChecked(context: Context, dateKey: String): Boolean {
        return getCheckedDates(context).contains(dateKey)
    }

    /** Marks today as checked in. Safe to call multiple times a day. */
    fun checkInToday(context: Context) {
        val todayKey = dayKeyFormat.format(Date())
        val dates = getCheckedDates(context)
        if (!dates.contains(todayKey)) {
            dates.add(todayKey)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(KEY_CHECKINS, dates).apply()
        }
    }
}
