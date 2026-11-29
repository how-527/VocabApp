
package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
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
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AllWordsActivity : AppCompatActivity() {

    private lateinit var tts: TtsHelper
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnDragMode: Button
    private lateinit var btnSortPopup: Button
    private lateinit var categoryContainer: LinearLayout

    private var sortMode = "custom"
    private var ascending = true
    private var dragModeEnabled = false
    private var selectedCategory: String? = null

    private var adapter: AllWordsAdapter? = null
    private var itemTouchHelper: ItemTouchHelper? = null
    private var sortPopup: PopupWindow? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_words)

        tts = TtsHelper(this)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        categoryContainer = findViewById(R.id.categoryContainer)
        btnDragMode = findViewById(R.id.btnDragMode)
        btnSortPopup = findViewById(R.id.btnSortPopup)

        setupToolbar()
        setupItemTouchHelper()

        refreshList()
    }

    private fun setupToolbar() {
        btnSortPopup.apply {
            text = ""
            contentDescription = "排序方式"
            background = null
            backgroundTintList = null
            setPadding(0, 0, 0, 0)
            gravity = Gravity.CENTER
            setCompoundDrawablesWithIntrinsicBounds(
                tintIcon(R.drawable.ic_sort),
                null,
                null,
                null
            )
            setOnClickListener {
                showSortPopup()
            }
        }

        btnDragMode.apply {
            text = "↕"
            textSize = 23f
            contentDescription = "開始拖曳排序"
            background = null
            backgroundTintList = null
            setPadding(0, 0, 0, 0)
            gravity = Gravity.CENTER

            setOnClickListener {
                if (sortMode != "custom") return@setOnClickListener

                dragModeEnabled = !dragModeEnabled

                if (dragModeEnabled) {
                    contentDescription = "完成拖曳排序"

                    Toast.makeText(
                        this@AllWordsActivity,
                        "長按單字即可上下拖曳調整順序",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    persistCurrentOrder()
                    contentDescription = "開始拖曳排序"
                }

                updateDragControls()
                refreshList()
            }
        }

        updateDragControls()
    }

    private fun updateDragControls() {
        btnDragMode.visibility =
            if (sortMode == "custom") View.VISIBLE else View.GONE

        btnDragMode.text = if (dragModeEnabled) "✓" else "↕"

        btnDragMode.contentDescription =
            if (dragModeEnabled) "完成拖曳排序" else "開始拖曳排序"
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
            if (sortMode != "custom") {
                exitDragModeIfNeeded()
                sortMode = "custom"
                ascending = true
            }

            refreshList()
            sortPopup?.dismiss()
            updateDragControls()
        }

        addSortOption(
            container,
            R.drawable.ic_sort_alpha,
            "字首排序",
            sortMode == "alpha"
        ) {
            exitDragModeIfNeeded()
            sortMode = "alpha"

            refreshList()
            sortPopup?.dismiss()
            updateDragControls()
        }

        addSortOption(
            container,
            R.drawable.ic_sort_time,
            "時間排序",
            sortMode == "date"
        ) {
            exitDragModeIfNeeded()
            sortMode = "date"

            refreshList()
            sortPopup?.dismiss()
            updateDragControls()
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
            visibility =
                if (sortMode == "custom") View.GONE else View.VISIBLE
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
        val density = resources.displayMetrics.density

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
            cornerRadius =
                radiusDp * resources.displayMetrics.density
        }
    }

    override fun onResume() {
        super.onResume()

        if (!dragModeEnabled) {
            refreshList()
        }
    }

    private fun refreshList() {
        val allWords = WordStore.loadWords(this)

        rebuildCategoryChips(allWords)

        val filtered = if (selectedCategory == null) {
            allWords
        } else {
            allWords.filter {
                it.category == selectedCategory
            }
        }

        val words = SortUtils.sort(
            filtered,
            sortMode,
            ascending
        ).toMutableList()

        adapter = AllWordsAdapter(
            words,
            onSpeak = { tts.speak(it.word) },
            onEdit = { showEditMenu(it) },
            dragModeEnabled = dragModeEnabled
        )

        recyclerView.adapter = adapter
        updateDragControls()
    }

    private fun rebuildCategoryChips(allWords: List<WordEntry>) {
        categoryContainer.removeAllViews()

        val categories = allWords
            .map { it.category }
            .distinct()
            .sorted()

        addCategoryChip(
            "全部",
            selectedCategory == null
        ) {
            selectedCategory = null
            refreshList()
        }

        for (category in categories) {
            val label =
                if (category.isBlank()) "未分類" else category

            addCategoryChip(
                label,
                selectedCategory == category
            ) {
                selectedCategory = category
                refreshList()
            }
        }
    }

    private fun addCategoryChip(
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val button = Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            minWidth = 0
            minHeight = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))

            background = categoryBackground(selected)

            setTextColor(
                getColor(
                    if (selected) R.color.white else R.color.black
                )
            )

            setOnClickListener { onClick() }
        }

        button.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(40)
        ).apply {
            marginEnd = dp(8)
        }

        categoryContainer.addView(button)
    }

    private fun categoryBackground(selected: Boolean): GradientDrawable {
        val density = resources.displayMetrics.density

        return GradientDrawable().apply {
            cornerRadius = 18 * density

            setColor(
                getColor(
                    if (selected) R.color.black else R.color.gray_light
                )
            )

            setStroke(
                (1 * density).toInt(),
                getColor(
                    if (selected) R.color.black else R.color.gray_border
                )
            )
        }
    }

    private fun setupItemTouchHelper() {
        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {

            override fun isLongPressDragEnabled(): Boolean {
                return dragModeEnabled
            }

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                if (!dragModeEnabled || sortMode != "custom") {
                    return false
                }

                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition

                if (from == RecyclerView.NO_POSITION ||
                    to == RecyclerView.NO_POSITION
                ) {
                    return false
                }

                adapter?.moveItem(from, to)
                return true
            }

            override fun onSwiped(
                viewHolder: RecyclerView.ViewHolder,
                direction: Int
            ) {
            }
        }

        itemTouchHelper = ItemTouchHelper(callback)
        itemTouchHelper?.attachToRecyclerView(recyclerView)
    }

    private fun exitDragModeIfNeeded() {
        if (dragModeEnabled) {
            dragModeEnabled = false
            persistCurrentOrder()
        }
    }

    /**
     * 只在自訂排序時儲存拖曳結果。
     * 分類篩選時只替換該分類原本的位置，
     * 不會改動其他分類的單字順序。
     */
    private fun persistCurrentOrder() {
        if (sortMode != "custom") return

        val reorderedWords = adapter?.getWords() ?: return

        val allWords = WordStore.loadWords(this)
            .sortedBy { it.sortOrder }
            .toMutableList()

        if (selectedCategory == null) {
            if (reorderedWords.size != allWords.size) return

            reorderedWords.forEachIndexed { index, word ->
                allWords[index] = word
            }
        } else {
            val positions = allWords.indices.filter { index ->
                allWords[index].category == selectedCategory
            }

            if (positions.size != reorderedWords.size) return

            positions.forEachIndexed { index, position ->
                allWords[position] = reorderedWords[index]
            }
        }

        allWords.forEachIndexed { index, word ->
            word.sortOrder = index
        }

        WordStore.saveWords(this, allWords)
    }

    private fun showEditMenu(word: WordEntry) {
        val options = arrayOf(
            "刪除此單字",
            "編輯單字資料"
        )

        AlertDialog.Builder(this)
            .setTitle(word.word)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> confirmDelete(word)

                    1 -> {
                        val intent = Intent(
                            this,
                            AddWordActivity::class.java
                        )

                        intent.putExtra("editId", word.id)
                        startActivity(intent)
                    }
                }
            }
            .show()
    }

    private fun confirmDelete(word: WordEntry) {
        AlertDialog.Builder(this)
            .setTitle("刪除單字")
            .setMessage("確定要刪除「${word.word}」嗎？")
            .setPositiveButton("刪除") { _, _ ->
                WordStore.deleteWord(this, word.id)
                refreshList()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onDestroy() {
        sortPopup?.dismiss()
        tts.shutdown()
        super.onDestroy()
    }
}
