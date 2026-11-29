
package com.vocab.app

import org.json.JSONArray
import org.json.JSONObject

object BackupFileCodec {

    data class ImportResult(
        val words: List<WordEntry>,
        val articles: List<ArticleEntry>
    )

    private val wordHeaders = listOf(
        "word", "phonetic", "pos", "meaning",
        "example", "exampleZh", "status",
        "dateAdded", "sortOrder", "source", "category"
    )

    private val articleHeaders = listOf(
        "content", "phrases", "dateAdded"
    )

    fun importFile(text: String): ImportResult {
        val source = text.trim()

        if (source.isEmpty()) {
            return ImportResult(emptyList(), emptyList())
        }

        return when {
            source.startsWith("{") -> importJson(source)
            source.startsWith("[") -> importJson(source)
            source.startsWith("<") -> importHtml(source)
            source.startsWith("# VocabApp Backup") ||
                source.contains("[WORD]") ||
                source.contains("[ARTICLE]") -> {
                val result = TxtBackup.importFromText(source)
                ImportResult(result.words, result.articles)
            }
            else -> importCsv(source)
        }
    }

    fun exportFile(
        words: List<WordEntry>,
        articles: List<ArticleEntry>,
        format: String
    ): String {
        return when (format.uppercase()) {
            "JSON" -> exportJson(words, articles)
            "HTML" -> exportHtml(words, articles)
            "CSV" -> exportCsv(words, articles)
            else -> TxtBackup.exportToText(words, articles)
        }
    }

    // ---------------- JSON ----------------

    private fun exportJson(
        words: List<WordEntry>,
        articles: List<ArticleEntry>
    ): String {
        val root = JSONObject()
        root.put("format", "VocabApp")
        root.put("version", 1)

        val wordArray = JSONArray()

        words.forEach { word ->
            val item = JSONObject()
            item.put("word", word.word)
            item.put("phonetic", word.phonetic)
            item.put("pos", word.pos)
            item.put("meaning", word.meaning)
            item.put("example", word.example)
            item.put("exampleZh", word.exampleZh)
            item.put("status", word.status)
            item.put("dateAdded", word.dateAdded)
            item.put("sortOrder", word.sortOrder)
            item.put("source", word.source)
            item.put("category", word.category)
            wordArray.put(item)
        }

        val articleArray = JSONArray()

        articles.forEach { article ->
            val item = JSONObject()
            item.put("content", article.content)

            val phrases = JSONArray()
            article.phrases.forEach { phrases.put(it) }

            item.put("phrases", phrases)
            item.put("dateAdded", article.dateAdded)
            articleArray.put(item)
        }

        root.put("words", wordArray)
        root.put("articles", articleArray)

        return root.toString(2)
    }

    private fun importJson(text: String): ImportResult {
        val root = JSONObject(text)

        val wordArray = root.optJSONArray("words") ?: JSONArray()
        val articleArray = root.optJSONArray("articles") ?: JSONArray()

        val words = mutableListOf<WordEntry>()
        val articles = mutableListOf<ArticleEntry>()

        val baseId = System.currentTimeMillis()

        for (i in 0 until wordArray.length()) {
            val item = wordArray.optJSONObject(i) ?: continue

            val word = item.optString("word", "")
            if (word.isBlank()) continue

            words.add(
                WordEntry(
                    id = baseId + i,
                    word = word,
                    phonetic = item.optString("phonetic", ""),
                    pos = item.optString("pos", ""),
                    meaning = item.optString("meaning", ""),
                    example = item.optString("example", ""),
                    exampleZh = item.optString("exampleZh", ""),
                    status = item.optInt("status", 0),
                    dateAdded = item.optLong(
                        "dateAdded",
                        System.currentTimeMillis()
                    ),
                    sortOrder = item.optInt("sortOrder", 0),
                    source = item.optString("source", ""),
                    category = item.optString("category", "")
                )
            )
        }

        for (i in 0 until articleArray.length()) {
            val item = articleArray.optJSONObject(i) ?: continue

            val phrasesArray = item.optJSONArray("phrases")
            val phrases = mutableListOf<String>()

            if (phrasesArray != null) {
                for (j in 0 until phrasesArray.length()) {
                    phrases.add(phrasesArray.optString(j, ""))
                }
            }

            val content = item.optString("content", "")
            if (content.isBlank()) continue

            articles.add(
                ArticleEntry(
                    id = baseId + wordArray.length() + i,
                    content = content,
                    phrases = phrases,
                    dateAdded = item.optLong(
                        "dateAdded",
                        System.currentTimeMillis()
                    )
                )
            )
        }

        return ImportResult(words, articles)
    }

    // ---------------- CSV ----------------

    private fun exportCsv(
        words: List<WordEntry>,
        articles: List<ArticleEntry>
    ): String {
        val headers = listOf(
            "type",
            "word",
            "phonetic",
            "pos",
            "meaning",
            "example",
            "exampleZh",
            "status",
            "dateAdded",
            "sortOrder",
            "source",
            "category",
            "content",
            "phrases"
        )

        val rows = mutableListOf(headers)

        words.forEach { w ->
            rows.add(
                listOf(
                    "WORD",
                    w.word,
                    w.phonetic,
                    w.pos,
                    w.meaning,
                    w.example,
                    w.exampleZh,
                    w.status.toString(),
                    w.dateAdded.toString(),
                    w.sortOrder.toString(),
                    w.source,
                    w.category,
                    "",
                    ""
                )
            )
        }

        articles.forEach { a ->
            rows.add(
                listOf(
                    "ARTICLE",
                    "", "", "", "", "", "", "", "", "", "", "",
                    a.content,
                    a.phrases.joinToString("|||")
                )
            )
        }

        return rows.joinToString("\n") { row ->
            row.joinToString(",") { csvEscape(it) }
        }
    }

    private fun importCsv(text: String): ImportResult {
        val rows = parseCsv(text)
        if (rows.size < 2) {
            throw IllegalArgumentException("CSV 沒有可匯入的資料")
        }

        val headers = rows.first().map { it.trim() }
        val typeIndex = headers.indexOf("type")

        if (typeIndex < 0) {
            throw IllegalArgumentException("CSV 缺少 type 欄位")
        }

        fun value(row: List<String>, key: String): String {
            val index = headers.indexOf(key)
            return if (index >= 0) row.getOrElse(index) { "" } else ""
        }

        val words = mutableListOf<WordEntry>()
        val articles = mutableListOf<ArticleEntry>()
        val baseId = System.currentTimeMillis()

        rows.drop(1).forEachIndexed { index, row ->
            when (row.getOrElse(typeIndex) { "" }.uppercase()) {
                "WORD" -> {
                    val word = value(row, "word")
                    if (word.isNotBlank()) {
                        words.add(
                            WordEntry(
                                id = baseId + index,
                                word = word,
                                phonetic = value(row, "phonetic"),
                                pos = value(row, "pos"),
                                meaning = value(row, "meaning"),
                                example = value(row, "example"),
                                exampleZh = value(row, "exampleZh"),
                                status = value(row, "status").toIntOrNull() ?: 0,
                                dateAdded = value(row, "dateAdded")
                                    .toLongOrNull()
                                    ?: System.currentTimeMillis(),
                                sortOrder = value(row, "sortOrder")
                                    .toIntOrNull() ?: 0,
                                source = value(row, "source"),
                                category = value(row, "category")
                            )
                        )
                    }
                }

                "ARTICLE" -> {
                    val content = value(row, "content")
                    if (content.isNotBlank()) {
                        articles.add(
                            ArticleEntry(
                                id = baseId + rows.size + index,
                                content = content,
                                phrases = value(row, "phrases")
                                    .split("|||")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() },
                                dateAdded = value(row, "dateAdded")
                                    .toLongOrNull()
                                    ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }

        return ImportResult(words, articles)
    }

    private fun csvEscape(value: String): String {
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]

            when {
                c == '"' && inQuotes &&
                    i + 1 < text.length &&
                    text[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }

                c == '"' -> {
                    inQuotes = !inQuotes
                }

                c == ',' && !inQuotes -> {
                    row.add(field.toString())
                    field.setLength(0)
                }

                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' &&
                        i + 1 < text.length &&
                        text[i + 1] == '\n'
                    ) {
                        i++
                    }

                    row.add(field.toString())
                    field.setLength(0)

                    if (row.any { it.isNotEmpty() }) {
                        rows.add(row)
                    }
                    row = mutableListOf()
                }

                else -> field.append(c)
            }

            i++
        }

        row.add(field.toString())
        if (row.any { it.isNotEmpty() }) {
            rows.add(row)
        }

        return rows
    }

    // ---------------- HTML ----------------

    private fun exportHtml(
        words: List<WordEntry>,
        articles: List<ArticleEntry>
    ): String {
        val html = StringBuilder()

        html.append(
            """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="UTF-8">
            <title>VocabApp Backup</title>
            <style>
            body { font-family: sans-serif; }
            table { border-collapse: collapse; width: 100%; }
            td, th { border: 1px solid #999; padding: 6px; }
            </style>
            </head>
            <body>
            <h1>VocabApp Backup</h1>
            <table>
            <tr><th>type</th><th>data</th></tr>
            """.trimIndent()
        )

        words.forEach { w ->
            val values = listOf(
                w.word, w.phonetic, w.pos, w.meaning,
                w.example, w.exampleZh, w.status.toString(),
                w.dateAdded.toString(), w.sortOrder.toString(),
                w.source, w.category
            )

            html.append("<tr><td>WORD</td><td>")
            html.append(values.joinToString("|||") { htmlEscape(it) })
            html.append("</td></tr>\n")
        }

        articles.forEach { a ->
            val values = listOf(
                a.content,
                a.phrases.joinToString("|||"),
                a.dateAdded.toString()
            )

            html.append("<tr><td>ARTICLE</td><td>")
            html.append(values.joinToString("|||") { htmlEscape(it) })
            html.append("</td></tr>\n")
        }

        html.append("</table></body></html>")
        return html.toString()
    }

    private fun importHtml(text: String): ImportResult {
        val words = mutableListOf<WordEntry>()
        val articles = mutableListOf<ArticleEntry>()
        val baseId = System.currentTimeMillis()

        val rowRegex = Regex(
            "<tr[^>]*>\\s*<td[^>]*>(.*?)</td>\\s*<td[^>]*>(.*?)</td>\\s*</tr>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        rowRegex.findAll(text).forEachIndexed { index, match ->
            val type = htmlDecode(stripHtml(match.groupValues[1]))
                .trim()
                .uppercase()

            val data = htmlDecode(stripHtml(match.groupValues[2]))
            val fields = data.split("|||")

            when (type) {
                "WORD" -> {
                    if (fields.isNotEmpty() && fields[0].isNotBlank()) {
                        words.add(
                            WordEntry(
                                id = baseId + index,
                                word = fields.getOrElse(0) { "" },
                                phonetic = fields.getOrElse(1) { "" },
                                pos = fields.getOrElse(2) { "" },
                                meaning = fields.getOrElse(3) { "" },
                                example = fields.getOrElse(4) { "" },
                                exampleZh = fields.getOrElse(5) { "" },
                                status = fields.getOrElse(6) { "0" }.toIntOrNull() ?: 0,
                                dateAdded = fields.getOrElse(7) {
                                    System.currentTimeMillis().toString()
                                }.toLongOrNull() ?: System.currentTimeMillis(),
                                sortOrder = fields.getOrElse(8) { "0" }.toIntOrNull() ?: 0,
                                source = fields.getOrElse(9) { "" },
                                category = fields.getOrElse(10) { "" }
                            )
                        )
                    }
                }

                "ARTICLE" -> {
                    if (fields.isNotEmpty() && fields[0].isNotBlank()) {
                        articles.add(
                            ArticleEntry(
                                id = baseId + words.size + index,
                                content = fields.getOrElse(0) { "" },
                                phrases = fields.getOrElse(1) { "" }
                                    .split("|||")
                                    .filter { it.isNotBlank() },
                                dateAdded = fields.getOrElse(2) {
                                    System.currentTimeMillis().toString()
                                }.toLongOrNull() ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }

        return ImportResult(words, articles)
    }

    private fun htmlEscape(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun stripHtml(value: String): String {
        return value.replace(Regex("<[^>]*>"), "")
    }

    private fun htmlDecode(value: String): String {
        return value
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
    }
}
