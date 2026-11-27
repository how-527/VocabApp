package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class BattleHostSetupActivity : AppCompatActivity() {

    private var mode = BattleQuestionBuilder.MODE_WORD
    private var category = ""
    private lateinit var allWords: List<WordEntry>
    private lateinit var categories: List<String>
    private lateinit var btnCategory: Button
    private lateinit var tvEligible: TextView
    private lateinit var etCount: EditText
    private lateinit var etSeconds: EditText
    private lateinit var modeButtons: Map<String, Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle_host_setup)

        allWords = WordStore.loadWords(this)
        categories = allWords.map { categoryLabel(it) }.distinct().sorted()
        if (categories.isEmpty()) {
            Toast.makeText(this, "請先新增單字", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        category = categories.maxByOrNull { label -> poolOf(label).size } ?: categories.first()

        btnCategory = findViewById(R.id.btnCategory)
        tvEligible = findViewById(R.id.tvEligible)
        etCount = findViewById(R.id.etCount)
        etSeconds = findViewById(R.id.etSeconds)
        val btnCreateRoom: Button = findViewById(R.id.btnCreateRoom)

        modeButtons = mapOf(
            BattleQuestionBuilder.MODE_WORD to findViewById<Button>(R.id.btnModeWord),
            BattleQuestionBuilder.MODE_WORD_EN to findViewById<Button>(R.id.btnModeWordEn),
            BattleQuestionBuilder.MODE_SENTENCE to findViewById<Button>(R.id.btnModeSentence)
        )
        for ((m, btn) in modeButtons) {
            btn.setOnClickListener {
                mode = m
                updateModeButtons()
                refreshEligible()
            }
        }

        btnCategory.setOnClickListener {
            val items = categories.map { label -> "$label（${poolOf(label).size} 個單字）" }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("選擇分類")
                .setItems(items) { _, which ->
                    category = categories[which]
                    refreshEligible()
                }
                .show()
        }

        btnCreateRoom.setOnClickListener { createRoom() }

        updateModeButtons()
        refreshEligible()
    }

    private fun categoryLabel(w: WordEntry): String {
        return if (w.category.isBlank()) "未分類" else w.category
    }

    private fun poolOf(label: String): List<WordEntry> {
        return allWords.filter { categoryLabel(it) == label }
    }

    private fun updateModeButtons() {
        for ((m, btn) in modeButtons) {
            val selected = m == mode
            btn.backgroundTintList = ColorStateList.valueOf(getColor(if (selected) R.color.black else R.color.white))
            btn.setTextColor(getColor(if (selected) R.color.white else R.color.black))
        }
    }

    private fun refreshEligible() {
        val pool = poolOf(category)
        val n = BattleQuestionBuilder.eligible(pool, mode).size
        btnCategory.text = "分類：$category（${pool.size} 個單字）  ▾"
        if (n == 0) {
            tvEligible.text = "這個分類目前無法出題（至少需要 4 個單字；句型題需要例句包含該單字）"
        } else {
            tvEligible.text = "可出題：$n 題"
            val current = etCount.text.toString().toIntOrNull()
            if (current == null || current < 1 || current > n) {
                etCount.setText(minOf(10, n).toString())
            }
        }
    }

    private fun createRoom() {
        val pool = poolOf(category)
        val n = BattleQuestionBuilder.eligible(pool, mode).size
        if (n == 0) {
            Toast.makeText(this, "這個分類目前無法出題，請換一個分類或題型", Toast.LENGTH_LONG).show()
            return
        }
        val count = etCount.text.toString().trim().toIntOrNull()
        if (count == null || count < 1 || count > n) {
            Toast.makeText(this, "題數請輸入 1 到 $n", Toast.LENGTH_SHORT).show()
            return
        }
        val seconds = etSeconds.text.toString().trim().toIntOrNull()
        if (seconds == null || seconds < 3 || seconds > 120) {
            Toast.makeText(this, "秒數請輸入 3 到 120", Toast.LENGTH_SHORT).show()
            return
        }

        val questions = BattleQuestionBuilder.build(pool, mode, count)
        if (questions.isEmpty()) {
            Toast.makeText(this, "無法產生題目，請換一個分類或題型", Toast.LENGTH_LONG).show()
            return
        }

        val name = BattleStore.getName(this).ifBlank { "房主" }
        val code = (1000..9999).random().toString()
        BattleSession.startHosting(name, code, questions, seconds)
        startActivity(Intent(this, BattleLobbyActivity::class.java))
        finish()
    }
}
