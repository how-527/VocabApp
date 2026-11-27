package com.vocab.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class QuizResultActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz_result)

        val correct = intent.getIntExtra("correct", 0)
        val total = intent.getIntExtra("total", 0)
        val missedWords = intent.getStringArrayExtra("missedWords") ?: emptyArray()

        val tvResultDetail: TextView = findViewById(R.id.tvResultDetail)
        val tvMissedList: TextView = findViewById(R.id.tvMissedList)
        val btnBackHome: Button = findViewById(R.id.btnBackHome)

        tvResultDetail.text = "答對 $correct / $total"
        tvMissedList.text = if (missedWords.isEmpty()) {
            "全部答對，太厲害了！"
        } else {
            "需要加強的單字：\n" + missedWords.joinToString("、")
        }

        btnBackHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}
