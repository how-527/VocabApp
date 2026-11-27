package com.vocab.app

object BattleQuestionBuilder {

    const val MODE_WORD = "word"        // 中選英
    const val MODE_WORD_EN = "wordEn"   // 英選中
    const val MODE_SENTENCE = "sentence" // 句型

    private fun containsWord(sentence: String, word: String): Boolean {
        return Regex("(?i)\\b${Regex.escape(word)}\\b").containsMatchIn(sentence)
    }

    private fun buildCloze(sentence: String, word: String): String {
        val regex = Regex("(?i)\\b${Regex.escape(word)}\\b")
        val match = regex.find(sentence) ?: return sentence
        return sentence.substring(0, match.range.first) + "______" + sentence.substring(match.range.last + 1)
    }

    /** Words in [pool] that can be turned into a question for [mode]. A pool needs at least 4 words. */
    fun eligible(pool: List<WordEntry>, mode: String): List<WordEntry> {
        if (pool.size < 4) return emptyList()
        return if (mode == MODE_SENTENCE) {
            pool.filter { it.example.isNotBlank() && containsWord(it.example, it.word) }
        } else {
            pool
        }
    }

    fun build(pool: List<WordEntry>, mode: String, count: Int): List<BattleQuestion> {
        val result = mutableListOf<BattleQuestion>()
        for (w in eligible(pool, mode).shuffled()) {
            if (result.size >= count) break
            val q = buildOne(pool, w, mode) ?: continue
            result.add(q)
        }
        return result
    }

    private fun buildOne(pool: List<WordEntry>, w: WordEntry, mode: String): BattleQuestion? {
        if (mode == MODE_WORD_EN) {
            val distractors = pool
                .filter { it.id != w.id && it.meaning != w.meaning }
                .map { it.meaning }
                .distinct()
                .shuffled()
                .take(3)
            if (distractors.isEmpty()) return null
            val options = (distractors + w.meaning).shuffled()
            return BattleQuestion(w.word, w.phonetic, options, options.indexOf(w.meaning))
        }

        val distractors = pool
            .filter { it.id != w.id && it.word != w.word }
            .map { it.word }
            .distinct()
            .shuffled()
            .take(3)
        if (distractors.isEmpty()) return null
        val options = (distractors + w.word).shuffled()
        val prompt = if (mode == MODE_SENTENCE) buildCloze(w.example, w.word) else w.meaning
        return BattleQuestion(prompt, "", options, options.indexOf(w.word))
    }
}
