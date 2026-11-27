package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class BattleLobbyActivity : AppCompatActivity(), BattleSession.Listener {

    private lateinit var tvRoomInfo: TextView
    private lateinit var tvPlayers: TextView
    private lateinit var tvLobbyHint: TextView
    private lateinit var btnStartGame: Button
    private var leaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle_lobby)

        tvRoomInfo = findViewById(R.id.tvRoomInfo)
        tvPlayers = findViewById(R.id.tvPlayers)
        tvLobbyHint = findViewById(R.id.tvLobbyHint)
        btnStartGame = findViewById(R.id.btnStartGame)
        val btnLeaveRoom: Button = findViewById(R.id.btnLeaveRoom)

        btnStartGame.visibility = if (BattleSession.isHost) View.VISIBLE else View.GONE
        btnStartGame.setOnClickListener {
            val ok = BattleSession.host?.startGame() ?: false
            if (!ok) {
                Toast.makeText(this, "至少需要 2 位玩家才能開始", Toast.LENGTH_SHORT).show()
            }
        }
        btnLeaveRoom.setOnClickListener { confirmLeave() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmLeave()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        BattleSession.listener = this
        onSessionChanged()
    }

    override fun onPause() {
        if (BattleSession.listener === this) BattleSession.listener = null
        super.onPause()
    }

    override fun onSessionChanged() {
        if (leaving) return

        val reason = BattleSession.closedReason
        if (reason != null) {
            leaving = true
            Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
            BattleSession.leave()
            finish()
            return
        }

        when (BattleSession.phase) {
            BattleSession.Phase.STARTING,
            BattleSession.Phase.QUESTION,
            BattleSession.Phase.REVEAL,
            BattleSession.Phase.ENDED -> {
                leaving = true
                startActivity(Intent(this, BattleGameActivity::class.java))
                finish()
                return
            }
            else -> {}
        }

        render()
    }

    private fun render() {
        val s = BattleSession
        if (s.phase == BattleSession.Phase.IDLE) {
            tvRoomInfo.text = "連線中…"
            tvPlayers.text = ""
            tvLobbyHint.text = ""
            btnStartGame.isEnabled = false
            return
        }

        if (s.isHost) {
            val ips = NetUtils.localIpv4(this)
            val ipText = if (ips.isEmpty()) "（找不到，請到系統的 Wi-Fi 資訊查看）" else ips.joinToString("、")
            tvRoomInfo.text = "房號：${s.roomCode}\n房主 IP：$ipText"
            tvLobbyHint.text = "把房號和 IP 告訴朋友，朋友在「加入房間」輸入後就會出現在下面的名單。人數到齊後按「開始對戰」。"
            btnStartGame.text = "開始對戰（${s.players.size} 人）"
            btnStartGame.isEnabled = true
        } else {
            tvRoomInfo.text = "房號：${s.roomCode}\n已加入房間，等待房主開始…"
            tvLobbyHint.text = "房主按下開始後，大家會同時看到第一題。"
        }

        tvPlayers.text = s.players.mapIndexed { index, p ->
            val tags = (if (p.id == 0) "（房主）" else "") + (if (p.id == s.myId) "（你）" else "")
            "${index + 1}. ${p.name}$tags"
        }.joinToString("\n")
    }

    private fun confirmLeave() {
        AlertDialog.Builder(this)
            .setTitle("離開房間")
            .setMessage(if (BattleSession.isHost) "你是房主，離開會關閉整個房間，確定嗎？" else "確定要離開房間嗎？")
            .setPositiveButton("離開") { _, _ ->
                leaving = true
                BattleSession.leave()
                finish()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
