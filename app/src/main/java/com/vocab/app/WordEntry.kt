package com.vocab.app

data class WordEntry(
    var id: Long,
    var word: String,
    var phonetic: String,
    var pos: String,
    var meaning: String,
    var example: String,
    var exampleZh: String,
    var status: Int = 0, // 0 = 新字, 1 = 學習中, 2 = 已熟悉
    var dateAdded: Long = System.currentTimeMillis(),
    var sortOrder: Int = 0, // for user-defined custom ordering
    var source: String = "", // 單字來源
    var category: String = "" // 分類
)
