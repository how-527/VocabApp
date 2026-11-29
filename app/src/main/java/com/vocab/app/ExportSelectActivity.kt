
package com.vocab.app

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportSelectActivity : AppCompatActivity() {

    private lateinit var words: List<WordEntry>
    private lateinit var articles: List<ArticleEntry>

    private val selectedWordIds = mutableSetOf<Long>()
    private val selectedArticleIds = mutableSetOf<Long>()

    private lateinit var recyclerViewWords: RecyclerView
    private lateinit var recyclerViewArticles: RecyclerView
    private lateinit var formatSpinner: Spinner

    private var selectedFormat = "TXT"

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null) {
            doExport(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_export_select)

        words = WordStore.loadWords(this)
        articles = ArticleStore.loadArticles(this)

        selectedWordIds.addAll(words.map { it.id })
        selectedArticleIds.addAll(articles.map { it.id })

        recyclerViewWords = findViewById(R.id.recyclerViewWords)
        recyclerViewWords.layoutManager = LinearLayoutManager(this)
        recyclerViewWords.adapter =
            SelectWordAdapter(words, selectedWordIds)

        recyclerViewArticles = findViewById(R.id.recyclerViewArticles)
        recyclerViewArticles.layoutManager = LinearLayoutManager(this)
        recyclerViewArticles.adapter =
            ArticleSelectAdapter(articles, selectedArticleIds)

        formatSpinner = findViewById(R.id.spinnerExportFormat)

        val formats = listOf("TXT", "JSON", "HTML", "CSV")
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            formats
        )
        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        formatSpinner.adapter = adapter

        formatSpinner.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedFormat = formats[position]
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {
                    selectedFormat = "TXT"
                }
            }

        val btnSelectAllWords: Button =
            findViewById(R.id.btnSelectAllWords)
        val btnSelectNoneWords: Button =
            findViewById(R.id.btnSelectNoneWords)
        val btnSelectAllArticles: Button =
            findViewById(R.id.btnSelectAllArticles)
        val btnSelectNoneArticles: Button =
            findViewById(R.id.btnSelectNoneArticles)
        val btnConfirmExport: Button =
            findViewById(R.id.btnConfirmExport)

        btnSelectAllWords.setOnClickListener {
            selectedWordIds.clear()
            selectedWordIds.addAll(words.map { it.id })
            recyclerViewWords.adapter?.notifyDataSetChanged()
        }

        btnSelectNoneWords.setOnClickListener {
            selectedWordIds.clear()
            recyclerViewWords.adapter?.notifyDataSetChanged()
        }

        btnSelectAllArticles.setOnClickListener {
            selectedArticleIds.clear()
            selectedArticleIds.addAll(articles.map { it.id })
            recyclerViewArticles.adapter?.notifyDataSetChanged()
        }

        btnSelectNoneArticles.setOnClickListener {
            selectedArticleIds.clear()
            recyclerViewArticles.adapter?.notifyDataSetChanged()
        }

        btnConfirmExport.setOnClickListener {
            if (selectedWordIds.isEmpty() &&
                selectedArticleIds.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    "請至少選擇 1 個單字或文章",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val stamp = SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.getDefault()
            ).format(Date())

            val extension = selectedFormat.lowercase(Locale.ROOT)
            exportLauncher.launch("vocab_backup_$stamp.$extension")
        }
    }

    private fun doExport(uri: Uri) {
        try {
            val toExportWords = words.filter {
                selectedWordIds.contains(it.id)
            }

            val toExportArticles = articles.filter {
                selectedArticleIds.contains(it.id)
            }

            val text = BackupFileCodec.exportFile(
                toExportWords,
                toExportArticles,
                selectedFormat
            )

            contentResolver.openOutputStream(uri)?.use { output ->
                output.write(text.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("無法建立輸出檔案")

            Toast.makeText(
                this,
                "已匯出 ${toExportWords.size} 個單字、${toExportArticles.size} 篇文章",
                Toast.LENGTH_SHORT
            ).show()

            finish()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "匯出失敗：${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
