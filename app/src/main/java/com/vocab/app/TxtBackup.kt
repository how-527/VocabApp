package com.vocab.app

object TxtBackup {

    private fun escape(text: String): String = text.replace("\n", "\\n")
    private fun unescape(text: String): String = text.replace("\\n", "\n")

    fun exportToText(words: List<WordEntry>, articles: List<ArticleEntry> = emptyList()): String {
        val sb = StringBuilder()
        sb.append("# VocabApp Backup\n")
        for (w in words) {
            sb.append("[WORD]\n")
            sb.append("word=${escape(w.word)}\n")
            sb.append("phonetic=${escape(w.phonetic)}\n")
            sb.append("pos=${escape(w.pos)}\n")
            sb.append("meaning=${escape(w.meaning)}\n")
            sb.append("example=${escape(w.example)}\n")
            sb.append("exampleZh=${escape(w.exampleZh)}\n")
            sb.append("status=${w.status}\n")
            sb.append("dateAdded=${w.dateAdded}\n")
            sb.append("sortOrder=${w.sortOrder}\n")
            sb.append("source=${escape(w.source)}\n")
            sb.append("category=${escape(w.category)}\n")
            sb.append("[/WORD]\n")
        }
        for (a in articles) {
            sb.append("[ARTICLE]\n")
            sb.append("content=${escape(a.content)}\n")
            sb.append("phrases=${escape(a.phrases.joinToString("|||"))}\n")
            sb.append("dateAdded=${a.dateAdded}\n")
            sb.append("[/ARTICLE]\n")
        }
        return sb.toString()
    }

    data class ImportResult(val words: List<WordEntry>, val articles: List<ArticleEntry>)

    fun importFromText(text: String): ImportResult {
        val words = mutableListOf<WordEntry>()
        val articles = mutableListOf<ArticleEntry>()
        var current: MutableMap<String, String>? = null
        var currentType: String? = null

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            when {
                line == "[WORD]" -> { current = mutableMapOf(); currentType = "WORD" }
                line == "[ARTICLE]" -> { current = mutableMapOf(); currentType = "ARTICLE" }
                line == "[/WORD]" -> {
                    current?.let { fields ->
                        words.add(
                            WordEntry(
                                id = System.currentTimeMillis() + words.size + articles.size,
                                word = unescape(fields["word"] ?: ""),
                                phonetic = unescape(fields["phonetic"] ?: ""),
                                pos = unescape(fields["pos"] ?: ""),
                                meaning = unescape(fields["meaning"] ?: ""),
                                example = unescape(fields["example"] ?: ""),
                                exampleZh = unescape(fields["exampleZh"] ?: ""),
                                status = fields["status"]?.toIntOrNull() ?: 0,
                                dateAdded = fields["dateAdded"]?.toLongOrNull() ?: System.currentTimeMillis(),
                                sortOrder = fields["sortOrder"]?.toIntOrNull() ?: 0,
                                source = unescape(fields["source"] ?: ""),
                                category = unescape(fields["category"] ?: "")
                            )
                        )
                    }
                    current = null
                    currentType = null
                }
                line == "[/ARTICLE]" -> {
                    current?.let { fields ->
                        val phrases = unescape(fields["phrases"] ?: "")
                            .split("|||")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        articles.add(
                            ArticleEntry(
                                id = System.currentTimeMillis() + words.size + articles.size,
                                content = unescape(fields["content"] ?: ""),
                                phrases = phrases,
                                dateAdded = fields["dateAdded"]?.toLongOrNull() ?: System.currentTimeMillis()
                            )
                        )
                    }
                    current = null
                    currentType = null
                }
                current != null && line.contains("=") -> {
                    val idx = line.indexOf("=")
                    val key = line.substring(0, idx)
                    val value = line.substring(idx + 1)
                    current[key] = value
                }
            }
        }
        return ImportResult(words, articles)
    }
}
