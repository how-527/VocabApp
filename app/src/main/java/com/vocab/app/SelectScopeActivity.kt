
package com.vocab.app

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SelectScopeActivity : AppCompatActivity() {

    companion object {
        private const val UNFAMILIAR_KEY = "__unfamiliar__"
    }

    private lateinit var mode: String
    private lateinit var allWords: List<WordEntry>
    private val selectedIds = mutableSetOf<Long>()

    private lateinit var recyclerView: RecyclerView
    private lateinit var categoryContainer: LinearLayout
    private lateinit var btnSelectAllToggle: Button
    private lateinit var btnSortPopup: Button

    private val categoryButtons = mutableMapOf<String, Button>()
    private val categoryWordIds = mutableMapOf<String, List<Long>>()

    private var sortMode = "custom"
    private var ascending = true
    private var sortPopup: PopupWindow? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_select_scope)

        mode = intent.getStringExtra("mode") ?: "flashcard"
        allWords = WordStore.loadWords(this)

        val notMastered = allWords.filter { it.status != 2 }
        val defaultSelection = if (notMastered.isNotEmpty()) notMastered else allWords
        selectedIds.addAll(defaultSelection.map { it.id })

        val tvTitle: TextView = findViewById(R.id.tvTitle)
        tvTitle.text = when (mode) {
            "sentence_quiz" -> "選擇範圍－句型考試"
            "word_quiz" -> "選擇範圍－單字考試"
            "word_quiz_en" -> "選擇範圍－單字考試（英選中）"
            else -> "選擇範圍－小卡"
        }

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        categoryContainer = findViewById(R.id.categoryContainer)

        btnSelectAllToggle = findViewById(R.id.btnSelectAllToggle)
        btnSortPopup = findViewById(R.id.btnSortPopup)
        val btnStart: Button = findViewById(R.id.btnStart)

        btnSelectAllToggle.background = null
        btnSelectAllToggle.backgroundTintList = null
        btnSelectAllToggle.setPadding(0, 0, 0, 0)
        btnSelectAllToggle.gravity = Gravity.CENTER

        btnSelectAllToggle.setOnClickListener {
            val allSelected = allWords.isNotEmpty() &&
                allWords.all { selectedIds.contains(it.id) }

            if (allSelected) {
                selectedIds.clear()
            } else {
                selectedIds.clear()
                selectedIds.addAll(allWords.map { it.id })
            }

            refreshList()
        }

        btnSortPopup.text = ""
        btnSortPopup.contentDescription = "排序方式"
        btnSortPopup.gravity = Gravity.CENTER
        btnSortPopup.background = null
        btnSortPopup.backgroundTintList = null
        btnSortPopup.setPadding(0, 0, 0, 0)
        btnSortPopup.setCompoundDrawablesWithIntrinsicBounds(
            tintIcon(R.drawable.ic_sort),
            null,
            null,
            null
        )

        btnSortPopup.setOnClickListener {
            showSortPopup()
        }

        btnStart.setOnClickListener {
            startSession()
        }

        buildCategoryButtons()
        refreshList()
    }

    private fun updateSelectToggleIcon() {
        val allSelected = allWords.isNotEmpty() &&
            allWords.all { selectedIds.contains(it.id) }

        val iconRes = if (allSelected) {
            R.drawable.ic_select_none
        } else {
            R.drawable.ic_select_all
        }

        btnSelectAllToggle.text = ""
        btnSelectAllToggle.contentDescription =
            if (allSelected) "全不選" else "全選"

        btnSelectAllToggle.background = null
        btnSelectAllToggle.backgroundTintList = null
        btnSelectAllToggle.setPadding(0, 0, 0, 0)
        btnSelectAllToggle.gravity = Gravity.CENTER

        btnSelectAllToggle.setCompoundDrawablesWithIntrinsicBounds(
            tintIcon(iconRes),
            null,
            null,
            null
        )
    }

    private fun tintIcon(iconRes: Int): Drawable? {
        val drawable = ContextCompat.getDrawable(this, iconRes)?.mutate()
        drawable?.let {
            DrawableCompat.setTint(it, getColor(R.color.black))
        }
        return drawable
    }

    private fun showSortPopup() {
        sortPopup?.dismiss()

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(getColor(R.color.white))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), getColor(R.color.gray_border))
            }
        }

        val title = TextView(this).apply {
            text = "排序方式"
            textSize = 15f
            setTextColor(getColor(R.color.black))
            setPadding(dp(12), dp(8), dp(12), dp(10))
        }
        container.addView(title)

        addSortOption(
            container,
            R.drawable.ic_sort_custom,
            "自訂排序",
            sortMode == "custom"
        ) {
            sortMode = "custom"
            refreshList()
            sortPopup?.dismiss()
        }

        addSortOption(
            container,
            R.drawable.ic_sort_alpha,
            "字首排序",
            sortMode == "alpha"
        ) {
            sortMode = "alpha"
            refreshList()
            sortPopup?.dismiss()
        }

        addSortOption(
            container,
            R.drawable.ic_sort_time,
            "時間排序",
            sortMode == "date"
        ) {
            sortMode = "date"
            refreshList()
            sortPopup?.dismiss()
        }

        val divider = View(this).apply {
            setBackgroundColor(getColor(R.color.gray_border))
        }

        container.addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(6)
            }
        )

        val directionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val ascendingButton = createDirectionButton(
            "▲  升冪",
            ascending
        ) {
            ascending = true
            refreshList()
            sortPopup?.dismiss()
            showSortPopup()
        }

        val descendingButton = createDirectionButton(
            "▼  降冪",
            !ascending
        ) {
            ascending = false
            refreshList()
            sortPopup?.dismiss()
            showSortPopup()
        }

        directionRow.addView(
            ascendingButton,
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        directionRow.addView(
            descendingButton,
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        container.addView(directionRow)

        sortPopup = PopupWindow(
            container,
            dp(220),
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(
                GradientDrawable().apply {
                    setColor(getColor(R.color.white))
                    cornerRadius = dp(16).toFloat()
                }
            )
            elevation = dp(8).toFloat()
            isOutsideTouchable = true
        }

        val xOffset = btnSortPopup.width - dp(220)
        sortPopup?.showAsDropDown(btnSortPopup, xOffset, dp(4))
    }

    private fun addSortOption(
        parent: LinearLayout,
        iconRes: Int,
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
            background = roundedBackground(
                if (selected) R.color.gray_light else R.color.white,
                10
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

        val icon = ImageView(this).apply {
            setImageDrawable(tintIcon(iconRes))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        row.addView(
            icon,
            LinearLayout.LayoutParams(dp(24), dp(24))
        )

        val textView = TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(getColor(R.color.black))
            setPadding(dp(14), 0, 0, 0)
        }

        row.addView(
            textView,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        if (selected) {
            val check = TextView(this).apply {
                text = "✓"
                textSize = 17f
                setTextColor(getColor(R.color.black))
            }
            row.addView(check)
        }

        parent.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )
    }

    private fun createDirectionButton(
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.black))
            background = roundedBackground(
                if (selected) R.color.gray_light else R.color.white,
                10
            )
            setOnClickListener { onClick() }
        }
    }

    private fun roundedBackground(
        colorRes: Int,
        radiusDp: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(getColor(colorRes))
            cornerRadius = radiusDp * resources.displayMetrics.density
        }
    }

    private fun buildCategoryButtons() {
        categoryContainer.removeAllViews()
        categoryButtons.clear()
        categoryWordIds.clear()

        val unfamiliarWords = allWords.filter { it.status != 2 }

        addCategoryButton(
            key = UNFAMILIAR_KEY,
            label = "不熟的",
            wordIds = unfamiliarWords.map { it.id }
        )

        val categories = allWords
            .map { it.category }
            .distinct()
            .sorted()

        for (category in categories) {
            val label = if (category.isBlank()) "未分類" else category

            addCategoryButton(
                key = "category:$category",
                label = label,
                wordIds = allWords
                    .filter { it.category == category }
                    .map { it.id }
            )
        }

        updateCategoryButtonStates()
    }

    private fun addCategoryButton(
        key: String,
        label: String,
        wordIds: List<Long>
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            minWidth = 0
            minHeight = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = categoryBackground(false)
            setTextColor(getColor(R.color.black))
        }

        button.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(40)
        ).apply {
            marginEnd = dp(8)
        }

        button.setOnClickListener {
            if (wordIds.isEmpty()) {
                Toast.makeText(
                    this,
                    "目前沒有「$label」單字",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val isFullySelected = wordIds.all {
                selectedIds.contains(it)
            }

            if (isFullySelected) {
                selectedIds.removeAll(wordIds.toSet())
            } else {
                selectedIds.addAll(wordIds)
            }

            refreshList()

            val message = if (isFullySelected) {
                "已取消「$label」的選取"
            } else {
                "已選取「$label」的 ${wordIds.size} 個單字"
            }

            Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
            ).show()
        }

        categoryButtons[key] = button
        categoryWordIds[key] = wordIds
        categoryContainer.addView(button)
    }

    private fun categoryBackground(selected: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(
                getColor(
                    if (selected) R.color.black else R.color.gray_light
                )
            )
            setStroke(
                dp(1),
                getColor(
                    if (selected) R.color.black else R.color.gray_border
                )
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun updateCategoryButtonStates() {
        for ((key, button) in categoryButtons) {
            val ids = categoryWordIds[key].orEmpty()

            val isFullySelected = ids.isNotEmpty() &&
                ids.all { selectedIds.contains(it) }

            button.background = categoryBackground(isFullySelected)

            button.setTextColor(
                getColor(
                    if (isFullySelected) R.color.white else R.color.black
                )
            )
        }
    }

    private fun refreshList() {
        val sortedWords = SortUtils.sort(
            allWords,
            sortMode,
            ascending
        )

        recyclerView.adapter = SelectWordAdapter(
            sortedWords,
            selectedIds,
            onSelectionChanged = {
                updateCategoryButtonStates()
                updateSelectToggleIcon()
            }
        )

        updateCategoryButtonStates()
        updateSelectToggleIcon()
    }

    private fun startSession() {
        val minRequired = if (mode == "flashcard") 1 else 4

        if (selectedIds.size < minRequired) {
            Toast.makeText(
                this,
                "請至少選擇 $minRequired 個單字",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val idArray = selectedIds.toLongArray()

        val intent = when (mode) {
            "sentence_quiz" -> Intent(
                this,
                QuizActivity::class.java
            ).apply {
                putExtra("quizMode", "sentence")
            }

            "word_quiz" -> Intent(
                this,
                QuizActivity::class.java
            ).apply {
                putExtra("quizMode", "word")
            }

            "word_quiz_en" -> Intent(
                this,
                QuizActivity::class.java
            ).apply {
                putExtra("quizMode", "wordEn")
            }

            else -> Intent(
                this,
                FlashcardActivity::class.java
            )
        }

        intent.putExtra("wordIds", idArray)
        startActivity(intent)
        finish()
    }
}
