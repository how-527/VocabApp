package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class BattleGameActivity : AppCompatActivity(), BattleSession.Listener {

    private lateinit var tvInfo: TextView
    private lateinit var timerBar: ProgressBar
    private lateinit var tvTimer: TextView
    private lateinit var tvPrompt: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvBoard: TextView
    private lateinit var optionButtons: List<Button>

    private var shownIndex = -2
    private var revealHandledFor = -2
    private var timer: CountDownTimer? = null
    private var leaving = false
    private var timeLimitMs = 10_000L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battle_game)

        tvInfo = findViewById(R.id.tvBattleInfo)
        timerBar = findViewById(R.id.battleTimerBar)
        tvTimer = findViewById(R.id.tvBattleTimer)
        tvPrompt = findViewById(R.id.tvBattlePrompt)
        tvStatus = findViewById(R.id.tvBattleStatus)
        tvBoard = findViewById(R.id.tvBattleBoard)
        optionButtons = listOf(
            findViewById(R.id.btnBOpt1),
            findViewById(R.id.btnBOpt2),
            findViewById(R.id.btnBOpt3),
            findViewById(R.id.btnBOpt4)
        )

        for ((index, btn) in optionButtons.withIndex()) {
            btn.setOnClickListener { onChoose(index) }
        }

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
        if (!leaving && BattleSession.phase == BattleSession.Phase.QUESTION && !BattleSession.answered) {
            startTimer()
        }
    }

    override fun onPause() {
        timer?.cancel()
        if (BattleSession.listener === this) BattleSession.listener = null
        super.onPause()
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    override fun onSessionChanged() {
        if (leaving) return
        val s = BattleSession

        val reason = s.closedReason
        if (reason != null) {
            leaving = true
            timer?.cancel()
            Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
            s.leave()
            finish()
            return
        }

        when (s.phase) {
            BattleSession.Phase.ENDED -> {
                leaving = true
                timer?.cancel()
                startActivity(Intent(this, BattleResultActivity::class.java))
                finish()
                return
            }
            BattleSession.Phase.IDLE,
            BattleSession.Phase.LOBBY -> {
                leaving = true
                timer?.cancel()
                finish()
                return
            }
            BattleSession.Phase.STARTING -> {
                tvInfo.text = "對戰即將開始…"
                tvPrompt.text = "準備好！"
                tvStatus.text = ""
                tvBoard.text = ""
                tvTimer.text = ""
                for (btn in optionButtons) btn.visibility = View.GONE
                return
            }
            else -> {}
        }

        // QUESTION or REVEAL
        if (shownIndex != s.questionIndex) {
            showQuestion()
        }
        applyOptionStates()

        if (s.phase == BattleSession.Phase.REVEAL) {
            timer?.cancel()
            showReveal()
        }
    }

    private fun showQuestion() {
        val s = BattleSession
        shownIndex = s.questionIndex
        timeLimitMs = s.secondsPerQuestion * 1000L
        tvInfo.text = "第 ${s.questionIndex + 1} / ${s.total} 題"

        val question = if (s.sub.isNotBlank()) "${s.prompt}\n${s.sub}" else s.prompt
        val spannable = SpannableString(question)
        if (s.sub.isNotBlank()) {
            spannable.setSpan(
                RelativeSizeSpan(0.6f),
                s.prompt.length + 1,
                question.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        tvPrompt.text = spannable
        tvStatus.text = ""
        tvBoard.text = ""
        startTimer()
    }

    private fun startTimer() {
        timer?.cancel()
        val s = BattleSession
        if (s.phase != BattleSession.Phase.QUESTION || s.answered) return

        val elapsed = SystemClock.elapsedRealtime() - s.questionStartMs
        val remaining = (timeLimitMs - elapsed).coerceIn(0L, timeLimitMs)
        timer = object : CountDownTimer(remaining, 100) {
            override fun onTick(millisUntilFinished: Long) {
                updateTimerUi(millisUntilFinished)
            }

            override fun onFinish() {
                updateTimerUi(0)
                onTimeUp()
            }
        }.start()
    }

    private fun updateTimerUi(remainingMs: Long) {
        val seconds = ((remainingMs + 999) / 1000).toInt()
        tvTimer.text = "剩 $seconds 秒"
        timerBar.progress = (remainingMs * 1000 / timeLimitMs).toInt()
    }

    private fun onTimeUp() {
        val s = BattleSession
        if (leaving || s.phase != BattleSession.Phase.QUESTION || s.answered) return
        tvStatus.text = "時間到，等待其他玩家…"
        VibrateHelper.wrong(this)
        s.submitAnswer(-1)
        applyOptionStates()
    }

    private fun onChoose(index: Int) {
        val s = BattleSession
        if (leaving || s.phase != BattleSession.Phase.QUESTION || s.answered) return
        timer?.cancel()
        VibrateHelper.light(this)
        tvStatus.text = "已作答，等待其他玩家…"
        // For the host this can finish the question immediately and update the screen.
        s.submitAnswer(index)
        applyOptionStates()
    }

    private fun applyOptionStates() {
        val s = BattleSession
        for (i in optionButtons.indices) {
            val btn = optionButtons[i]
            if (i >= s.options.size) {
                btn.visibility = View.GONE
                continue
            }
            btn.visibility = View.VISIBLE

            var text = s.options[i].lowercase()
            var bg = R.color.white
            var fg = R.color.black
            if (s.phase == BattleSession.Phase.REVEAL) {
                if (i == s.correctIndex) {
                    bg = R.color.black
                    fg = R.color.white
                    text = "✓ $text"
                } else if (i == s.myChoice) {
                    bg = R.color.gray_medium
                    fg = R.color.white
                    text = "✗ $text"
                }
            } else if (s.answered && i == s.myChoice) {
                bg = R.color.gray_light
            }

            btn.text = text
            btn.backgroundTintList = ColorStateList.valueOf(getColor(bg))
            btn.setTextColor(getColor(fg))
            btn.isEnabled = s.phase == BattleSession.Phase.QUESTION && !s.answered
        }
    }

    private fun showReveal() {
        val s = BattleSession
        tvTimer.text = ""

        val me = s.rows.firstOrNull { it.id == s.myId }
        tvStatus.text = when {
            me == null -> ""
            s.myChoice < 0 -> "沒有作答，+0 分"
            me.gain > 0 -> "答對！+${me.gain} 分"
            else -> "答錯，+0 分"
        }

        tvBoard.text = s.rows.mapIndexed { index, r ->
            val you = if (r.id == s.myId) "（你）" else ""
            val gain = if (r.gain > 0) "（+${r.gain}）" else ""
            "${index + 1}. ${r.name}$you　${r.score} 分$gain"
        }.joinToString("\n")

        if (revealHandledFor != s.questionIndex) {
            revealHandledFor = s.questionIndex
            if (me != null && me.gain > 0) VibrateHelper.correct(this) else VibrateHelper.wrong(this)
        }
    }

    private fun confirmLeave() {
        AlertDialog.Builder(this)
            .setTitle("離開對戰")
            .setMessage(if (BattleSession.isHost) "你是房主，離開會結束整個房間，確定嗎？" else "確定要離開對戰嗎？")
            .setPositiveButton("離開") { _, _ ->
                leaving = true
                timer?.cancel()
                BattleSession.leave()
                finish()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}