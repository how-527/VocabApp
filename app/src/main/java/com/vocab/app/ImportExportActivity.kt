package com.vocab.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class ImportExportActivity : AppCompatActivity() {

    private val importFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) loadImportFile(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import_export)

        val btnGoExport: Button = findViewById(R.id.btnGoExport)
        val btnGoImport: Button = findViewById(R.id.btnGoImport)

        btnGoExport.setOnClickListener {
            startActivity(Intent(this, ExportSelectActivity::class.java))
        }

        btnGoImport.setOnClickListener {
            importFileLauncher.launch(arrayOf("text/plain"))
        }
    }

    private fun loadImportFile(uri: Uri) {
        try {
            val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            val result = TxtBackup.importFromText(text)

            if (result.articles.isNotEmpty()) {
                val existingArticles = ArticleStore.loadArticles(this)
                existingArticles.addAll(result.articles)
                ArticleStore.saveArticles(this, existingArticles)
                Toast.makeText(this, "已匯入 ${result.articles.size} 篇文章", Toast.LENGTH_SHORT).show()
            }

            if (result.words.isEmpty()) {
                if (result.articles.isEmpty()) {
                    Toast.makeText(this, "檔案內沒有可匯入的內容", Toast.LENGTH_SHORT).show()
                }
                return
            }
            ImportBuffer.pendingWords = result.words
            startActivity(Intent(this, ImportSelectActivity::class.java))
        } catch (e: Exception) {
            Toast.makeText(this, "讀取檔案失敗：${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
