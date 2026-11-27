package com.vocab.app

data class ArticleEntry(
    var id: Long,
    var content: String,
    var phrases: List<String>,
    var dateAdded: Long = System.currentTimeMillis()
)
