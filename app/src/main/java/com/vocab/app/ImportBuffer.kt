package com.vocab.app

/** Holds parsed import data in memory while the user picks which words to bring in. */
object ImportBuffer {
    var pendingWords: List<WordEntry> = emptyList()
}
