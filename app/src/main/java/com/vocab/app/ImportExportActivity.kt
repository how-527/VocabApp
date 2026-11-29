
package com.vocab.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class ImportExportActivity : AppCompatActivity() {

    private lateinit var editImportText: EditText

    private val importFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            loadImportFile(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import_export)

        val btnGoImport: Button = findViewById(R.id.btnGoImport)
        val btnGoExport: Button = findViewById(R.id.btnGoExport)
        val btnPasteClipboard: ImageButton =
            findViewById(R.id.btnPasteClipboard)
        val btnImportText: Button = findViewById(R.id.btnImportText)

        editImportText = findViewById(R.id.editImportText)

        btnGoImport.setOnClickListener {
            importFileLauncher.launch(arrayOf("*/*"))
        }

        btnGoExport.setOnClickListener {
            startActivity(Intent(this, ExportSelectActivity::class.java))
        }

        btnPasteClipboard.setOnClickListener {
            pasteClipboardAndImport()
        }

        btnImportText.setOnClickListener {
            importText(editImportText.text.toString())
        }
    }

    private fun pasteClipboardAndImport() {
        try {
            val clipboard = getSystemService(
                Context.CLIPBOARD_SERVICE
            ) as ClipboardManager

            if (!clipboard.hasPrimaryClip()) {
                showToast("剪貼簿是空的")
                return
            }

            val clip: ClipData? = clipboard.primaryClip
            val text = clip?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()
                ?: ""

            if (text.isBlank()) {
                showToast("剪貼簿沒有文字內容")
                return
            }

            editImportText.setText(text)
            importText(text)

        } catch (e: Exception) {
            showToast("讀取剪貼簿失敗：${e.message}")
        }
    }

    private fun loadImportFile(uri: Uri) {
        try {
            val text = contentResolver
                .openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: ""

            editImportText.setText(text)
            importText(text)

        } catch (e: Exception) {
            showToast("讀取檔案失敗：${e.message}")
        }
    }

    private fun importText(text: String) {
        if (text.isBlank()) {
            showToast("請先輸入或貼上備份內容")
            return
        }

        try {
            val result = BackupFileCodec.importFile(text)

            if (result.words.isEmpty() && result.articles.isEmpty()) {
                showToast("沒有辨識到有效的備份內容，請確認格式")
                return
            }

            if (result.articles.isNotEmpty()) {
                val existingArticles = ArticleStore.loadArticles(this)
                existingArticles.addAll(result.articles)
                ArticleStore.saveArticles(this, existingArticles)
            }

            if (result.words.isNotEmpty()) {
                ImportBuffer.pendingWords = result.words

                if (result.articles.isNotEmpty()) {
                    Toast.makeText(
                        this,
                        "已讀取 ${result.articles.size} 篇文章，接著選擇要匯入的單字",
                        Toast.LENGTH_LONG
                    ).show()
                }

                startActivity(
                    Intent(this, ImportSelectActivity::class.java)
                )
            } else {
                showToast("已匯入 ${result.articles.size} 篇文章")
            }

        } catch (e: Exception) {
            showToast("辨識失敗：${e.message}")
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
