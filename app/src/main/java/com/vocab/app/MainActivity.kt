package com.vocab.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var tvSummary: TextView
    private lateinit var tvTitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvSummary = findViewById(R.id.tvSummary)
        tvTitle = findViewById(R.id.tvTitle)

        val btnAddWord: Button = findViewById(R.id.btnAddWord)
        val btnAllWords: Button = findViewById(R.id.btnAllWords)
        val btnFlashcard: Button = findViewById(R.id.btnFlashcard)
        val btnSentenceQuiz: Button = findViewById(R.id.btnSentenceQuiz)
        val btnWordQuiz: Button = findViewById(R.id.btnWordQuiz)
        val btnWordQuizEn: Button = findViewById(R.id.btnWordQuizEn)
        val btnArticles: Button = findViewById(R.id.btnArticles)
        val btnImportExport: Button = findViewById(R.id.btnImportExport)
        val btnBattle: Button = findViewById(R.id.btnBattle)
        val btnSettings: Button = findViewById(R.id.btnSettings)

        val weekPager: ViewPager2 = findViewById(R.id.weekPager)
        val centerPosition = 1000
        weekPager.adapter = WeekPagerAdapter(this, centerPosition)
        weekPager.setCurrentItem(centerPosition, false)

        btnAddWord.setOnClickListener {
            startActivity(Intent(this, AddWordActivity::class.java))
        }

        btnAllWords.setOnClickListener {
            if (requireWords()) {
                startActivity(Intent(this, AllWordsActivity::class.java))
            }
        }

        btnFlashcard.setOnClickListener {
            if (requireWords()) {
                val intent = Intent(this, SelectScopeActivity::class.java)
                intent.putExtra("mode", "flashcard")
                startActivity(intent)
            }
        }

        btnSentenceQuiz.setOnClickListener {
            if (requireWords(min = 4, msg = "句型考試至少需要 4 個單字")) {
                val intent = Intent(this, SelectScopeActivity::class.java)
                intent.putExtra("mode", "sentence_quiz")
                startActivity(intent)
            }
        }

        btnWordQuiz.setOnClickListener {
            if (requireWords(min = 4, msg = "單字考試至少需要 4 個單字")) {
                val intent = Intent(this, SelectScopeActivity::class.java)
                intent.putExtra("mode", "word_quiz")
                startActivity(intent)
            }
        }

        btnWordQuizEn.setOnClickListener {
            if (requireWords(min = 4, msg = "單字考試至少需要 4 個單字")) {
                val intent = Intent(this, SelectScopeActivity::class.java)
                intent.putExtra("mode", "word_quiz_en")
                startActivity(intent)
            }
        }

        btnArticles.setOnClickListener {
            startActivity(Intent(this, ArticleListActivity::class.java))
        }

        btnBattle.setOnClickListener {
            startActivity(Intent(this, BattleMenuActivity::class.java))
        }

        btnImportExport.setOnClickListener {
            startActivity(Intent(this, ImportExportActivity::class.java))
        }

        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        setupFooter()
    }

    private fun setupFooter() {
        val tvFooter: TextView = findViewById(R.id.tvFooter)
        val fullText = "由 How 和 Claude AI 共同打造"
        val spannable = SpannableString(fullText)
        val start = fullText.indexOf("How")
        val end = start + "How".length

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://discordapp.com/users/905826807784275998")
                )
                startActivity(intent)
            }
        }
        spannable.setSpan(clickableSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        tvFooter.text = spannable
        tvFooter.movementMethod = LinkMovementMethod.getInstance()
    }

    override fun onResume() {
        super.onResume()

        val words = WordStore.loadWords(this)
        val mastered = words.count { it.status == 2 }
        tvSummary.text = if (words.isEmpty()) {
            "尚未新增任何單字"
        } else {
            "共 ${words.size} 個單字，已熟悉 $mastered 個"
        }

        updateTitle()
    }

    private fun updateTitle() {
        if (CountdownStore.isEnabled(this)) {
            val name = CountdownStore.getName(this)
            val target = CountdownStore.getTargetDate(this)
            if (name.isNotBlank() && target > 0L) {
                val today = Calendar.getInstance()
                today.set(Calendar.HOUR_OF_DAY, 0)
                today.set(Calendar.MINUTE, 0)
                today.set(Calendar.SECOND, 0)
                today.set(Calendar.MILLISECOND, 0)
                val days = TimeUnit.MILLISECONDS.toDays(target - today.timeInMillis)

                val prefix = "${name}倒數"
                val daysText = "$days"
                val suffix = "天"
                val fullText = "$prefix$daysText$suffix"

                val spannable = SpannableString(fullText)
                val start = prefix.length
                val end = start + daysText.length
                spannable.setSpan(
                    RelativeSizeSpan(2.2f),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                tvTitle.text = spannable
                return
            }
        }
        tvTitle.text = "背單字"
    }

    private fun requireWords(min: Int = 1, msg: String = "請先新增單字"): Boolean {
        val count = WordStore.loadWords(this).size
        if (count < min) {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }
}
