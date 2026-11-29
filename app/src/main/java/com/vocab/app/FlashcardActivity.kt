package com.vocab.app

import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import kotlin.math.abs

class FlashcardActivity : AppCompatActivity() {

    private lateinit var tts: TtsHelper
    private lateinit var words: List<WordEntry>
    private var index = 0
    private var flipped = false
    private var animating = false

    private lateinit var cardView: CardView
    private lateinit var frontView: View
    private lateinit var backView: View
    private lateinit var tvProgress: TextView
    private lateinit var tvWordFront: TextView
    private lateinit var tvWord: TextView
    private lateinit var tvPhonetic: TextView
    private lateinit var tvPos: TextView
    private lateinit var tvMeaning: TextView
    private lateinit var tvExample: TextView
    private lateinit var tvExampleZh: TextView
    private lateinit var tvSource: TextView

    private lateinit var gestureDetector: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_flashcard)

        tts = TtsHelper(this)

        val ids = intent.getLongArrayExtra("wordIds")?.toSet() ?: emptySet()
        val all = WordStore.loadWords(this)
        words = all.filter { ids.contains(it.id) }.shuffled()

        if (words.isEmpty()) {
            Toast.makeText(this, "沒有可背誦的單字", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        CheckInStore.checkInToday(this)

        cardView = findViewById(R.id.cardView)
        cardView.cameraDistance = 12000f * resources.displayMetrics.density
        frontView = findViewById(R.id.frontView)
        backView = findViewById(R.id.backView)
        tvProgress = findViewById(R.id.tvProgress)
        tvWordFront = findViewById(R.id.tvWordFront)
        tvWord = findViewById(R.id.tvWord)
        tvPhonetic = findViewById(R.id.tvPhonetic)
        tvPos = findViewById(R.id.tvPos)
        tvMeaning = findViewById(R.id.tvMeaning)
        tvExample = findViewById(R.id.tvExample)
        tvExampleZh = findViewById(R.id.tvExampleZh)
        tvSource = findViewById(R.id.tvSource)

        val btnSpeakFront: Button = findViewById(R.id.btnSpeakFront)
        val btnSpeak: Button = findViewById(R.id.btnSpeak)
        val btnWrong: Button = findViewById(R.id.btnWrong)
        val btnPartial: Button = findViewById(R.id.btnPartial)
        val btnCorrect: Button = findViewById(R.id.btnCorrect)

        btnSpeakFront.setOnClickListener {
            VibrateHelper.light(this)
            tts.speak(words[index].word)
        }

        btnSpeak.setOnClickListener {
            VibrateHelper.light(this)
            tts.speak(words[index].word)
        }

        btnWrong.setOnClickListener {
            VibrateHelper.light(this)
            animateOutAndNext(0, 0f, -cardView.height.toFloat())
        }

        btnPartial.setOnClickListener {
            VibrateHelper.light(this)
            animateOutAndNext(1, 0f, cardView.height.toFloat())
        }

        btnCorrect.setOnClickListener {
            VibrateHelper.light(this)
            animateOutAndNext(2, cardView.width.toFloat(), 0f)
        }

        gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean {
                    return true
                }

                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    toggleFlip()
                    return true
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {

                    // 只在卡片背面顯示時允許滑動判斷
                    if (e1 == null || !flipped || animating) {
                        return false
                    }

                    val diffX = e2.x - e1.x
                    val diffY = e2.y - e1.y
                    val horizontal = abs(diffX) > abs(diffY)

                    if (horizontal) {
                        if (abs(diffX) > 120 && abs(velocityX) > 200) {
                            val dx = if (diffX > 0) {
                                cardView.width.toFloat()
                            } else {
                                -cardView.width.toFloat()
                            }

                            // 左右滑動 = 完全正確
                            animateOutAndNext(2, dx, 0f)
                            return true
                        }
                    } else {
                        if (abs(diffY) > 120 && abs(velocityY) > 200) {
                            if (diffY < 0) {
                                // 上滑 = 錯誤
                                animateOutAndNext(
                                    0,
                                    0f,
                                    -cardView.height.toFloat()
                                )
                            } else {
                                // 下滑 = 部分正確
                                animateOutAndNext(
                                    1,
                                    0f,
                                    cardView.height.toFloat()
                                )
                            }

                            return true
                        }
                    }

                    return false
                }
            }
        )

        cardView.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }

        showCard()
    }

    private fun showCard() {
        val w = words[index]

        tvProgress.text = "${index + 1} / ${words.size}"
        tvWordFront.text = w.word
        tvWord.text = w.word
        tvPhonetic.text = w.phonetic
        tvPos.text = w.pos
        tvMeaning.text = w.meaning
        tvExample.text = w.example
        tvExampleZh.text = w.exampleZh
        tvSource.text = if (w.source.isNotBlank()) {
            "來源：${w.source}"
        } else {
            ""
        }

        flipped = false
        frontView.visibility = View.VISIBLE
        backView.visibility = View.GONE
        cardView.rotationY = 0f
    }

    private fun toggleFlip() {
        if (animating) return

        VibrateHelper.light(this)
        animateFlip()
    }

    private fun animateFlip() {
        animating = true
        val duration = 150L

        cardView.animate()
            .rotationY(90f)
            .setDuration(duration)
            .withEndAction {
                flipped = !flipped

                frontView.visibility = if (flipped) {
                    View.GONE
                } else {
                    View.VISIBLE
                }

                backView.visibility = if (flipped) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

                cardView.rotationY = -90f

                cardView.animate()
                    .rotationY(0f)
                    .setDuration(duration)
                    .withEndAction {
                        animating = false
                    }
                    .start()
            }
            .start()
    }

    /**
     * 將卡片滑出畫面、記錄作答結果，再載入下一張卡片。
     */
    private fun animateOutAndNext(
        status: Int,
        dx: Float,
        dy: Float
    ) {
        if (animating) return

        animating = true

        cardView.animate()
            .translationX(dx)
            .translationY(dy)
            .alpha(0f)
            .setDuration(200)
            .withEndAction {

                WordStore.updateStatus(
                    this,
                    words[index].id,
                    status
                )

                index++

                cardView.translationX = 0f
                cardView.translationY = 0f

                if (index >= words.size) {
                    Toast.makeText(
                        this,
                        "本輪背誦完成！",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                } else {
                    showCard()

                    cardView.alpha = 0f

                    cardView.animate()
                        .alpha(1f)
                        .setDuration(200)
                        .withEndAction {
                            animating = false
                        }
                        .start()
                }
            }
            .start()
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}