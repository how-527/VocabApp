package com.vocab.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SelectScopeActivity : AppCompatActivity() {

    private lateinit var mode: String
    private lateinit var allWords: List<WordEntry>
    private val selectedIds = mutableSetOf<Long>()
    private lateinit var recyclerView: RecyclerView
    private var sortMode = "custom"
    private var ascending = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_select_scope)

        mode = intent.getStringExtra("mode") ?: "flashcard"
        allWords = WordStore.loadWords(this)
        // default: select everything that is not yet mastered, or all if everything mastered
        val notMastered = allWords.filter { it.status != 2 }
        val defaultSelection = if (notMastered.isNotEmpty()) notMastered else allWords
        selectedIds.addAll(defaultSelection.map { it.id })

        val tvTitle: TextView = findViewById(R.id.tvTitle)
        tvTitle.text = when (mode) {
            "sentence_quiz" -> "選擇範圍－句型考試"
            "word_quiz" -> "選擇範圍－單字考試"
            "word_quiz_en" -> "選擇範圍－單字考試（英選中）"
            else -> "選擇範圍－小卡"
        }

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val btnSelectAll: Button = findViewById(R.id.btnSelectAll)
        val btnSelectNone: Button = findViewById(R.id.btnSelectNone)
        val btnSelectUnfamiliar: Button = findViewById(R.id.btnSelectUnfamiliar)
        val btnSortCustom: Button = findViewById(R.id.btnSortCustom)
        val btnSortAlpha: Button = findViewById(R.id.btnSortAlpha)
        val btnSortDate: Button = findViewById(R.id.btnSortDate)
        val btnSortDirection: Button = findViewById(R.id.btnSortDirection)
        val btnStart: Button = findViewById(R.id.btnStart)

        btnSelectAll.setOnClickListener {
            selectedIds.clear()
            selectedIds.addAll(allWords.map { it.id })
            refreshList()
        }

        btnSelectNone.setOnClickListener {
            selectedIds.clear()
            refreshList()
        }

        btnSelectUnfamiliar.setOnClickListener {
            selectedIds.clear()
            selectedIds.addAll(allWords.filter { it.status != 2 }.map { it.id })
            refreshList()
        }

        btnSortCustom.setOnClickListener { sortMode = "custom"; refreshList() }
        btnSortAlpha.setOnClickListener { sortMode = "alpha"; refreshList() }
        btnSortDate.setOnClickListener { sortMode = "date"; refreshList() }
        btnSortDirection.setOnClickListener {
            ascending = !ascending
            btnSortDirection.text = if (ascending) "▲" else "▼"
            refreshList()
        }

        btnStart.setOnClickListener { startSession() }

        refreshList()
    }

    private fun refreshList() {
        val sorted = SortUtils.sort(allWords, sortMode, ascending)
        recyclerView.adapter = SelectWordAdapter(sorted, selectedIds)
    }

    private fun startSession() {
        val minRequired = if (mode == "flashcard") 1 else 4
        if (selectedIds.size < minRequired) {
            Toast.makeText(this, "請至少選擇 $minRequired 個單字", Toast.LENGTH_SHORT).show()
            return
        }
        val idArray = selectedIds.toLongArray()
        val intent = when (mode) {
            "sentence_quiz" -> Intent(this, QuizActivity::class.java).apply {
                putExtra("quizMode", "sentence")
            }
            "word_quiz" -> Intent(this, QuizActivity::class.java).apply {
                putExtra("quizMode", "word")
            }
            "word_quiz_en" -> Intent(this, QuizActivity::class.java).apply {
                putExtra("quizMode", "wordEn")
            }
            else -> Intent(this, FlashcardActivity::class.java)
        }
        intent.putExtra("wordIds", idArray)
        startActivity(intent)
        finish()
    }
}
