package com.vocab.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ArticleQuizActivity : AppCompatActivity() {

    private data class Blank(val start: Int, val end: Int, val phrase: String)

    private lateinit var article: ArticleEntry
    private lateinit var blanks: List<Blank>
    private val blankInputs = mutableListOf<EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_article_quiz)

        val articleId = intent.getLongExtra("articleId", -1L)
        val found = ArticleStore.loadArticles(this).find { it.id == articleId }
        if (found == null) {
            Toast.makeText(this, "找不到這篇文章", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        article = found
        blanks = findBlanks(article.content, article.phrases)

        if (blanks.isEmpty()) {
            Toast.makeText(this, "這篇文章沒有可挖空的片語", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        CheckInStore.checkInToday(this)

        val tvArticle: TextView = findViewById(R.id.tvArticle)
        val blanksContainer: LinearLayout = findViewById(R.id.blanksContainer)
        val btnSubmit: Button = findViewById(R.id.btnSubmit)
        val tvResult: TextView = findViewById(R.id.tvResult)

        tvArticle.text = buildDisplayText()

        blanks.forEachIndexed { index, _ ->
            val label = TextView(this)
            label.text = "(${index + 1})"
            label.setTextColor(getColor(R.color.black))
            label.setPadding(0, 16, 0, 4)

            val input = EditText(this)
            input.hint = "輸入第 ${index + 1} 個空格的片語"

            blanksContainer.addView(label)
            blanksContainer.addView(input)
            blankInputs.add(input)
        }

        btnSubmit.setOnClickListener {
            var correctCount = 0
            val detail = StringBuilder()
            blanks.forEachIndexed { index, blank ->
                val userAnswer = blankInputs[index].text.toString().trim()
                val isCorrect = userAnswer.equals(blank.phrase, ignoreCase = true)
                if (isCorrect) {
                    correctCount++
                    blankInputs[index].setBackgroundColor(getColor(R.color.gray_light))
                    VibrateHelper.light(this)
                } else {
                    VibrateHelper.wrong(this)
                }
                detail.append("(${index + 1}) 正確答案：${blank.phrase}")
                detail.append(if (isCorrect) "　✓ 你答對了\n" else "　✗ 你的答案：${userAnswer.ifEmpty { "（空白）" }}\n")
            }
            tvResult.text = "答對 $correctCount / ${blanks.size}\n\n$detail"
        }
    }

    private fun findBlanks(content: String, phrases: List<String>): List<Blank> {
        val matches = mutableListOf<Blank>()
        val usedRanges = mutableListOf<IntRange>()
        for (phrase in phrases) {
            if (phrase.isEmpty()) continue
            var searchStart = 0
            while (searchStart <= content.length - phrase.length) {
                val idx = content.indexOf(phrase, searchStart, ignoreCase = true)
                if (idx == -1) break
                val range = idx until (idx + phrase.length)
                val overlaps = usedRanges.any { it.first < range.last + 1 && range.first < it.last + 1 }
                if (!overlaps) {
                    matches.add(Blank(idx, idx + phrase.length, content.substring(idx, idx + phrase.length)))
                    usedRanges.add(range)
                    break
                } else {
                    searchStart = idx + 1
                }
            }
        }
        return matches.sortedBy { it.start }
    }

    private fun buildDisplayText(): String {
        val sb = StringBuilder()
        var cursor = 0
        blanks.forEachIndexed { index, blank ->
            sb.append(article.content.substring(cursor, blank.start))
            sb.append("______(${index + 1})______")
            cursor = blank.end
        }
        sb.append(article.content.substring(cursor))
        return sb.toString()
    }
}
