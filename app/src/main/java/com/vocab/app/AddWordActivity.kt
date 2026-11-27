package com.vocab.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddWordActivity : AppCompatActivity() {

    private val symbols = listOf(
        "ə", "ɪ", "i", "ʊ", "u", "e", "æ", "ʌ", "ɑ", "ɒ",
        "ɔ", "ɜ", "ɚ", "ɝ", "eɪ", "aɪ", "ɔɪ", "aʊ", "oʊ",
        "ð", "θ", "ʃ", "ʒ", "ŋ", "dʒ", "tʃ", "j", "ˈ", "ˌ", "ː"
    )

    private var editId: Long = -1L
    private var editingWord: WordEntry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_word)

        editId = intent.getLongExtra("editId", -1L)

        val tvFormTitle: TextView = findViewById(R.id.tvFormTitle)
        val etWord: EditText = findViewById(R.id.etWord)
        val etPhonetic: EditText = findViewById(R.id.etPhonetic)
        val etPos: EditText = findViewById(R.id.etPos)
        val etMeaning: EditText = findViewById(R.id.etMeaning)
        val etExample: EditText = findViewById(R.id.etExample)
        val etExampleZh: EditText = findViewById(R.id.etExampleZh)
        val etCategory: EditText = findViewById(R.id.etCategory)
        val etSource: EditText = findViewById(R.id.etSource)
        val btnSave: Button = findViewById(R.id.btnSave)
        val symbolContainer: LinearLayout = findViewById(R.id.symbolContainer)

        if (editId != -1L) {
            editingWord = WordStore.loadWords(this).find { it.id == editId }
            editingWord?.let { w ->
                tvFormTitle.text = "編輯單字"
                btnSave.text = "更新單字"
                etWord.setText(w.word)
                etPhonetic.setText(w.phonetic)
                etPos.setText(w.pos)
                etMeaning.setText(w.meaning)
                etExample.setText(w.example)
                etExampleZh.setText(w.exampleZh)
                etCategory.setText(w.category)
                etSource.setText(w.source)
            }
        }

        for (symbol in symbols) {
            val btn = Button(this)
            btn.text = symbol
            btn.textSize = 16f
            btn.setPadding(24, 8, 24, 8)
            btn.setBackgroundColor(getColor(R.color.gray_light))
            btn.setTextColor(getColor(R.color.black))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.marginEnd = 8
            btn.layoutParams = params
            btn.setOnClickListener {
                val start = etPhonetic.selectionStart.coerceAtLeast(0)
                etPhonetic.text.insert(start, symbol)
            }
            symbolContainer.addView(btn)
        }

        btnSave.setOnClickListener {
            val word = etWord.text.toString().trim()
            val meaning = etMeaning.text.toString().trim()

            if (word.isEmpty()) {
                Toast.makeText(this, "請輸入單字", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (meaning.isEmpty()) {
                Toast.makeText(this, "請輸入中文意思", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val existing = editingWord
            if (existing != null) {
                val updated = existing.copy(
                    word = word,
                    phonetic = etPhonetic.text.toString().trim(),
                    pos = etPos.text.toString().trim(),
                    meaning = meaning,
                    example = etExample.text.toString().trim(),
                    exampleZh = etExampleZh.text.toString().trim(),
                    category = etCategory.text.toString().trim(),
                    source = etSource.text.toString().trim()
                )
                WordStore.updateWord(this, updated)
                Toast.makeText(this, "已更新", Toast.LENGTH_SHORT).show()
            } else {
                val entry = WordEntry(
                    id = System.currentTimeMillis(),
                    word = word,
                    phonetic = etPhonetic.text.toString().trim(),
                    pos = etPos.text.toString().trim(),
                    meaning = meaning,
                    example = etExample.text.toString().trim(),
                    exampleZh = etExampleZh.text.toString().trim(),
                    status = 0,
                    dateAdded = System.currentTimeMillis(),
                    category = etCategory.text.toString().trim(),
                    source = etSource.text.toString().trim()
                )
                WordStore.addWord(this, entry)
                Toast.makeText(this, "已儲存", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
