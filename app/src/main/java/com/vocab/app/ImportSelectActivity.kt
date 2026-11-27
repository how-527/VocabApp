package com.vocab.app

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ImportSelectActivity : AppCompatActivity() {

    private lateinit var pendingWords: List<WordEntry>
    private val selectedIds = mutableSetOf<Long>()
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ImportSelectAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import_select)

        pendingWords = ImportBuffer.pendingWords
        if (pendingWords.isEmpty()) {
            Toast.makeText(this, "沒有可匯入的單字", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        selectedIds.addAll(pendingWords.map { it.id })

        val existingWordsLower = WordStore.loadWords(this)
            .map { it.word.trim().lowercase() }
            .toSet()

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ImportSelectAdapter(pendingWords, selectedIds, existingWordsLower)
        recyclerView.adapter = adapter

        val btnSelectAll: Button = findViewById(R.id.btnSelectAll)
        val btnSelectNone: Button = findViewById(R.id.btnSelectNone)
        val btnConfirmImport: Button = findViewById(R.id.btnConfirmImport)

        btnSelectAll.setOnClickListener {
            selectedIds.clear()
            selectedIds.addAll(pendingWords.map { it.id })
            adapter.notifyDataSetChanged()
        }

        btnSelectNone.setOnClickListener {
            selectedIds.clear()
            adapter.notifyDataSetChanged()
        }

        btnConfirmImport.setOnClickListener {
            if (selectedIds.isEmpty()) {
                Toast.makeText(this, "請至少選擇 1 個單字", Toast.LENGTH_SHORT).show()
            } else {
                val toImport = pendingWords.filter { selectedIds.contains(it.id) }
                val existing = WordStore.loadWords(this)
                val maxOrder = existing.maxOfOrNull { it.sortOrder } ?: -1
                toImport.forEachIndexed { i, w -> w.sortOrder = maxOrder + 1 + i }
                existing.addAll(toImport)
                WordStore.saveWords(this, existing)
                Toast.makeText(this, "已匯入 ${toImport.size} 個單字", Toast.LENGTH_SHORT).show()
                ImportBuffer.pendingWords = emptyList()
                finish()
            }
        }
    }
}
