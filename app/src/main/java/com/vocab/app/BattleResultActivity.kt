package com.vocab.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class BattleResultActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle_result)

        val s = BattleSession
        if (s.phase != BattleSession.Phase.ENDED || s.rows.isEmpty()) {
            s.leave()
            finish()
            return
        }

        val tvBoard: TextView = findViewById(R.id.tvResultBoard)
        val btnBack: Button = findViewById(R.id.btnResultBack)

        tvBoard.text = s.rows.mapIndexed { index, r ->
            val you = if (r.id == s.myId) "（你）" else ""
            val avg = String.format(Locale.US, "%.1f", r.avgMs / 1000.0)
            "第 ${index + 1} 名　${r.name}$you\n" +
                "總分 ${r.score}　正確 ${r.correct}/${s.total}　平均作答 $avg 秒"
        }.joinToString("\n\n")

        btnBack.setOnClickListener { leaveAndFinish() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                leaveAndFinish()
            }
        })
    }

    private fun leaveAndFinish() {
        BattleSession.leave()
        finish()
    }
}
