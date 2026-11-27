package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class QuizActivity : AppCompatActivity() {

    private lateinit var quizMode: String // "word" (中選英), "wordEn" (英選中) or "sentence"
    private lateinit var scope: List<WordEntry>
    private val queue = ArrayDeque<WordEntry>()
    private val missed = mutableSetOf<Long>()
    private var totalQuestions = 0
    private var correctFirstTry = 0
    private var currentWord: WordEntry? = null
    private var currentCorrectAnswer: String = ""
    private var currentOptions: List<String> = emptyList()
    private var answered = false

    // timer
    private var timerEnabled = false
    private var timeLimitMs = 10_000L
    private var remainingMs = 0L
    private var timer: CountDownTimer? = null
    private var dialogOpen = false
    private lateinit var timerContainer: View
    private lateinit var timerBar: ProgressBar
    private lateinit var tvTimer: TextView

    // history of every answer attempt this session: word text to whether it was correct
    private val answerHistory = mutableListOf<Pair<String, Boolean>>()

    private lateinit var tvProgress: TextView
    private lateinit var tvQuestion: TextView
    private lateinit var optionButtons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        quizMode = intent.getStringExtra("quizMode") ?: "word"
        val ids = intent.getLongArrayExtra("wordIds")?.toSet() ?: emptySet()
        val all = WordStore.loadWords(this)
        var selected = all.filter { ids.contains(it.id) }

        if (quizMode == "sentence") {
            selected = selected.filter { it.example.isNotBlank() && containsWord(it.example, it.word) }
        }

        if (selected.size < 4) {
            Toast.makeText(this, "符合條件的單字不足 4 個，無法出題", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        scope = selected
        totalQuestions = scope.size
        queue.addAll(scope.shuffled())

        CheckInStore.checkInToday(this)

        tvProgress = findViewById(R.id.tvQuizProgress)
        tvQuestion = findViewById(R.id.tvQuestion)
        optionButtons = listOf(
            findViewById(R.id.btnOption1),
            findViewById(R.id.btnOption2),
            findViewById(R.id.btnOption3),
            findViewById(R.id.btnOption4)
        )

        timerContainer = findViewById(R.id.timerContainer)
        timerBar = findViewById(R.id.timerBar)
        tvTimer = findViewById(R.id.tvTimer)
        timerEnabled = TimerStore.isEnabled(this)
        timeLimitMs = TimerStore.getSeconds(this) * 1000L
        timerContainer.visibility = if (timerEnabled) View.VISIBLE else View.GONE

        tvProgress.setOnClickListener { showHistory() }

        showNextQuestion()
    }

    private fun containsWord(sentence: String, word: String): Boolean {
        return Regex("(?i)\\b${Regex.escape(word)}\\b").containsMatchIn(sentence)
    }

    private fun buildClozeText(sentence: String, word: String): String {
        val regex = Regex("(?i)\\b${Regex.escape(word)}\\b")
        val match = regex.find(sentence) ?: return sentence
        return sentence.substring(0, match.range.first) + "______" + sentence.substring(match.range.last + 1)
    }

    private fun showNextQuestion() {
        if (queue.isEmpty()) {
            finishQuiz()
            return
        }
        answered = false
        val w = queue.removeFirst()
        currentWord = w
        currentCorrectAnswer = if (quizMode == "wordEn") w.meaning else w.word

        updateProgressText()

        if (quizMode == "wordEn") {
            val shownWord = w.word.lowercase()
            val question = if (w.phonetic.isNotBlank()) "$shownWord\n${w.phonetic}" else shownWord
            val spannable = SpannableString(question)
            if (w.phonetic.isNotBlank()) {
                spannable.setSpan(
                    RelativeSizeSpan(0.6f),
                    shownWord.length + 1,
                    question.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            tvQuestion.text = spannable
        } else {
            tvQuestion.text = when (quizMode) {
                "sentence" -> buildClozeText(w.example, w.word)
                else -> w.meaning
            }
        }

        val options: List<String> = if (quizMode == "wordEn") {
            val distractors = scope
                .filter { it.id != w.id && it.meaning != w.meaning }
                .map { it.meaning }
                .distinct()
                .shuffled()
                .take(3)
            (distractors + w.meaning).shuffled()
        } else {
            val distractors = scope.filter { it.id != w.id }.shuffled().take(3).map { it.word }
            (distractors + w.word).shuffled()
        }

        currentOptions = options
        for (i in optionButtons.indices) {
            val btn = optionButtons[i]
            if (i < options.size) {
                btn.visibility = View.VISIBLE
                btn.text = display(options[i])
                btn.setBackgroundColor(getColor(R.color.white))
                btn.setTextColor(getColor(R.color.black))
                btn.isEnabled = true
                btn.setOnClickListener { onOptionSelected(options[i], btn) }
            } else {
                btn.visibility = View.GONE
                btn.text = ""
            }
        }

        remainingMs = timeLimitMs
        updateTimerUi()
        if (timerEnabled && !dialogOpen) startTimer(remainingMs)
    }

    private fun startTimer(ms: Long) {
        timer?.cancel()
        remainingMs = ms
        timer = object : CountDownTimer(ms, 100) {
            override fun onTick(millisUntilFinished: Long) {
                remainingMs = millisUntilFinished
                updateTimerUi()
            }

            override fun onFinish() {
                remainingMs = 0
                updateTimerUi()
                onTimeUp()
            }
        }.start()
    }

    private fun updateTimerUi() {
        if (!timerEnabled) return
        val seconds = ((remainingMs + 999) / 1000).toInt()
        tvTimer.text = "剩 $seconds 秒"
        timerBar.progress = (remainingMs * 1000 / timeLimitMs).toInt()
    }

    /** Time ran out: handled like a wrong answer, then move on to the next question. */
    private fun onTimeUp() {
        if (answered) return
        answered = true
        VibrateHelper.wrong(this)
        tvTimer.text = "時間到"
        answerHistory.add(0, (currentWord?.word ?: "") to false)
        for (i in optionButtons.indices) {
            val btn = optionButtons[i]
            if (i < currentOptions.size && currentOptions[i] == currentCorrectAnswer) {
                btn.setBackgroundColor(getColor(R.color.black))
                btn.setTextColor(getColor(R.color.white))
                btn.text = "✓ ${display(currentCorrectAnswer)}"
            }
            btn.isEnabled = false
        }
        currentWord?.let {
            missed.add(it.id)
            queue.addLast(it)
        }
        updateProgressText()
        tvQuestion.postDelayed({ showNextQuestion() }, 900)
    }

    /** English words are shown in lowercase; Chinese meanings (英選中) are shown as-is. */
    private fun display(text: String): String {
        return if (quizMode == "wordEn") text else text.lowercase()
    }

    private fun updateProgressText() {
        tvProgress.text = "剩餘 ${queue.size + 1} 題　已答對 $correctFirstTry / $totalQuestions（點擊查看紀錄）"
    }

    private fun onOptionSelected(selected: String, button: Button) {
        if (answered) return
        answered = true
        timer?.cancel()
        val correct = selected == currentCorrectAnswer
        answerHistory.add(0, (currentWord?.word ?: selected) to correct)

        if (correct) {
            VibrateHelper.correct(this)
            button.setBackgroundColor(getColor(R.color.black))
            button.setTextColor(getColor(R.color.white))
            button.text = "✓ ${display(selected)}"
            correctFirstTry++
        } else {
            VibrateHelper.wrong(this)
            button.setBackgroundColor(getColor(R.color.gray_medium))
            button.setTextColor(getColor(R.color.white))
            button.text = "✗ ${display(selected)}"
            // also highlight the correct answer among the other options
            for (i in optionButtons.indices) {
                if (i < currentOptions.size && currentOptions[i] == currentCorrectAnswer) {
                    val btn = optionButtons[i]
                    btn.setBackgroundColor(getColor(R.color.black))
                    btn.setTextColor(getColor(R.color.white))
                    btn.text = "✓ ${display(currentCorrectAnswer)}"
                }
            }
            currentWord?.let {
                missed.add(it.id)
                queue.addLast(it)
            }
        }

        updateProgressText()
        for (btn in optionButtons) btn.isEnabled = false

        tvQuestion.postDelayed({ showNextQuestion() }, 900)
    }

    private fun showHistory() {
        if (answerHistory.isEmpty()) {
            Toast.makeText(this, "目前還沒有作答紀錄", Toast.LENGTH_SHORT).show()
            return
        }
        val message = answerHistory.joinToString("\n") { (word, correct) ->
            if (correct) "✓ $word" else "✗ $word"
        }
        // pause the countdown while the history dialog is open
        timer?.cancel()
        dialogOpen = true
        AlertDialog.Builder(this)
            .setTitle("作答紀錄（最新在上）")
            .setMessage(message)
            .setPositiveButton("關閉", null)
            .setOnDismissListener {
                dialogOpen = false
                if (timerEnabled && !answered && currentWord != null && remainingMs > 0) {
                    startTimer(remainingMs)
                }
            }
            .show()
    }

    override fun onPause() {
        timer?.cancel()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (timerEnabled && !answered && !dialogOpen && currentWord != null && remainingMs > 0) {
            startTimer(remainingMs)
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    private fun finishQuiz() {
        val missedWords = scope.filter { missed.contains(it.id) }.map { it.word }
        val intent = Intent(this, QuizResultActivity::class.java)
        intent.putExtra("correct", correctFirstTry)
        intent.putExtra("total", totalQuestions)
        intent.putExtra("missedWords", missedWords.toTypedArray())
        startActivity(intent)
        finish()
    }
}