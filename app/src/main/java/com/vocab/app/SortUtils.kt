package com.vocab.app

object SortUtils {

    // mode: "custom", "alpha", "date"
    fun sort(words: List<WordEntry>, mode: String, ascending: Boolean): List<WordEntry> {
        val sorted = when (mode) {
            "alpha" -> words.sortedBy { it.word.lowercase() }
            "date" -> words.sortedBy { it.dateAdded }
            else -> words.sortedBy { it.sortOrder }
        }
        return if (ascending) sorted else sorted.reversed()
    }
}
