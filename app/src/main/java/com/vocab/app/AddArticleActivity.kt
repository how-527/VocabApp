package com.vocab.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddArticleActivity : AppCompatActivity() {

    private var editId: Long = -1L
    private var editingArticle: ArticleEntry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_article)

        editId = intent.getLongExtra("editId", -1L)

        val tvFormTitle: TextView = findViewById(R.id.tvFormTitle)
        val etContent: EditText = findViewById(R.id.etContent)
        val etPhrases: EditText = findViewById(R.id.etPhrases)
        val btnSave: Button = findViewById(R.id.btnSave)

        if (editId != -1L) {
            editingArticle = ArticleStore.loadArticles(this).find { it.id == editId }
            editingArticle?.let { a ->
                tvFormTitle.text = "編輯文章"
                btnSave.text = "更新文章"
                etContent.setText(a.content)
                etPhrases.setText(a.phrases.joinToString("\n"))
            }
        }

        btnSave.setOnClickListener {
            val content = etContent.text.toString().trim()
            val phrasesText = etPhrases.text.toString()
            val phrases = phrasesText.lines().map { it.trim() }.filter { it.isNotEmpty() }

            if (content.isEmpty()) {
                Toast.makeText(this, "請輸入文章內容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (phrases.isEmpty()) {
                Toast.makeText(this, "請至少輸入 1 個要挖空的片語", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val notFound = phrases.filter { !content.contains(it, ignoreCase = true) }
            if (notFound.isNotEmpty()) {
                Toast.makeText(
                    this,
                    "文章裡找不到這些片語：${notFound.joinToString("、")}",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            val existing = editingArticle
            if (existing != null) {
                val updated = existing.copy(content = content, phrases = phrases)
                ArticleStore.updateArticle(this, updated)
                Toast.makeText(this, "已更新", Toast.LENGTH_SHORT).show()
            } else {
                val article = ArticleEntry(
                    id = System.currentTimeMillis(),
                    content = content,
                    phrases = phrases,
                    dateAdded = System.currentTimeMillis()
                )
                ArticleStore.addArticle(this, article)
                Toast.makeText(this, "已儲存", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
