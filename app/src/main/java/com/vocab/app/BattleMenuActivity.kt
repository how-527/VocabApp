package com.vocab.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class BattleMenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle_menu)

        val etName: EditText = findViewById(R.id.etBattleName)
        val etIp: EditText = findViewById(R.id.etHostIp)
        val etCode: EditText = findViewById(R.id.etRoomCode)
        val btnCreate: Button = findViewById(R.id.btnCreate)
        val btnJoin: Button = findViewById(R.id.btnJoin)

        etName.setText(BattleStore.getName(this))
        etIp.setText(BattleStore.getLastIp(this))

        btnCreate.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "請輸入暱稱", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            BattleStore.setName(this, name)
            startActivity(Intent(this, BattleHostSetupActivity::class.java))
        }

        btnJoin.setOnClickListener {
            val name = etName.text.toString().trim()
            val ip = etIp.text.toString().trim()
            val code = etCode.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "請輸入暱稱", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (ip.isEmpty()) {
                Toast.makeText(this, "請輸入房主 IP", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (code.length != 4) {
                Toast.makeText(this, "請輸入 4 位數房號", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            BattleStore.setName(this, name)
            BattleStore.setLastIp(this, ip)
            BattleSession.startJoining(name, ip, code)
            startActivity(Intent(this, BattleLobbyActivity::class.java))
        }
    }
}
