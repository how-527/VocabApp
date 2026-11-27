package com.vocab.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object WordStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_WORDS = "words_json"

    fun loadWords(context: Context): MutableList<WordEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_WORDS, null) ?: return mutableListOf()
        val result = mutableListOf<WordEntry>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            result.add(
                WordEntry(
                    id = o.getLong("id"),
                    word = o.getString("word"),
                    phonetic = o.optString("phonetic", ""),
                    pos = o.optString("pos", ""),
                    meaning = o.optString("meaning", ""),
                    example = o.optString("example", ""),
                    exampleZh = o.optString("exampleZh", ""),
                    status = o.optInt("status", 0),
                    dateAdded = o.optLong("dateAdded", o.getLong("id")),
                    sortOrder = o.optInt("sortOrder", i),
                    source = o.optString("source", ""),
                    category = o.optString("category", "")
                )
            )
        }
        return result
    }

    fun saveWords(context: Context, words: List<WordEntry>) {
        val array = JSONArray()
        for (w in words) {
            val o = JSONObject()
            o.put("id", w.id)
            o.put("word", w.word)
            o.put("phonetic", w.phonetic)
            o.put("pos", w.pos)
            o.put("meaning", w.meaning)
            o.put("example", w.example)
            o.put("exampleZh", w.exampleZh)
            o.put("status", w.status)
            o.put("dateAdded", w.dateAdded)
            o.put("sortOrder", w.sortOrder)
            o.put("source", w.source)
            o.put("category", w.category)
            array.put(o)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_WORDS, array.toString()).apply()
    }

    fun addWord(context: Context, word: WordEntry) {
        val words = loadWords(context)
        val maxOrder = words.maxOfOrNull { it.sortOrder } ?: -1
        word.sortOrder = maxOrder + 1
        words.add(word)
        saveWords(context, words)
    }

    fun updateWord(context: Context, updated: WordEntry) {
        val words = loadWords(context)
        val index = words.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            words[index] = updated
            saveWords(context, words)
        }
    }

    fun deleteWord(context: Context, id: Long) {
        val words = loadWords(context)
        words.removeAll { it.id == id }
        saveWords(context, words)
    }

    fun updateStatus(context: Context, id: Long, status: Int) {
        val words = loadWords(context)
        val target = words.find { it.id == id } ?: return
        target.status = status
        saveWords(context, words)
    }

    /** Moves the word with [id] to [newPosition] (0-based) within custom order, renumbering sortOrder for all. */
    fun reorderWord(context: Context, id: Long, newPosition: Int) {
        val words = loadWords(context).sortedBy { it.sortOrder }.toMutableList()
        val fromIndex = words.indexOfFirst { it.id == id }
        if (fromIndex == -1) return
        val item = words.removeAt(fromIndex)
        val target = newPosition.coerceIn(0, words.size)
        words.add(target, item)
        words.forEachIndexed { index, w -> w.sortOrder = index }
        saveWords(context, words)
    }
}
