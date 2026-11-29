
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

        // 檔案匯入
        btnGoImport.setOnClickListener {
            importFileLauncher.launch(arrayOf("*/*"))
        }

        // 檔案匯出
        btnGoExport.setOnClickListener {
            startActivity(Intent(this, ExportSelectActivity::class.java))
        }

        // 讀取剪貼簿並直接匯入
        btnPasteClipboard.setOnClickListener {
            pasteClipboardAndImport()
        }

        // 辨識文字框中的內容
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
                Toast.makeText(
                    this,
                    "剪貼簿是空的",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val clip: ClipData? = clipboard.primaryClip

            val text = clip
                ?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()
                ?: ""

            if (text.isBlank()) {
                Toast.makeText(
                    this,
                    "剪貼簿沒有文字內容",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            editImportText.setText(text)
            importText(text)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "讀取剪貼簿失敗：${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun loadImportFile(uri: Uri) {
        try {
            val text = contentResolver
                .openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: ""

            importText(text)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "讀取檔案失敗：${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun importText(text: String) {
        if (text.isBlank()) {
            Toast.makeText(
                this,
                "請先輸入或貼上備份內容",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            val result = BackupFileCodec.importFile(text)

            if (result.words.isEmpty() && result.articles.isEmpty()) {
                Toast.makeText(
                    this,
                    "沒有辨識到有效的備份內容，請確認格式",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            // 匯入文章
            if (result.articles.isNotEmpty()) {
                val existingArticles = ArticleStore.loadArticles(this)
                existingArticles.addAll(result.articles)
                ArticleStore.saveArticles(this, existingArticles)
            }

            // 匯入單字前，先進入原本的勾選畫面
            if (result.words.isNotEmpty()) {
                ImportBuffer.pendingWords = result.words

                if (result.articles.isNotEmpty()) {
                    Toast.makeText(
                        this,
                        "已匯入 ${result.articles.size} 篇文章，接著選擇要匯入的單字",
                        Toast.LENGTH_LONG
                    ).show()
                }

                startActivity(
                    Intent(this, ImportSelectActivity::class.java)
                )
            } else {
                Toast.makeText(
                    this,
                    "已匯入 ${result.articles.size} 篇文章",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "辨識失敗：${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
