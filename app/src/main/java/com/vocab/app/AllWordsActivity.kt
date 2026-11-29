
package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AllWordsActivity : AppCompatActivity() {

    private lateinit var tts: TtsHelper
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnDragMode: Button
    private lateinit var btnSortCustom: Button
    private lateinit var btnSortAlpha: Button
    private lateinit var btnSortDate: Button
    private lateinit var btnSortDirection: Button
    private lateinit var btnToggleSortRow: Button
    private lateinit var sortRow: LinearLayout
    private lateinit var categoryContainer: LinearLayout

    private var sortMode = "custom"
    private var ascending = true
    private var dragModeEnabled = false
    private var selectedCategory: String? = null

    private var adapter: AllWordsAdapter? = null
    private var itemTouchHelper: ItemTouchHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_words)

        tts = TtsHelper(this)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        categoryContainer = findViewById(R.id.categoryContainer)

        btnToggleSortRow = findViewById(R.id.btnToggleSortRow)
        sortRow = findViewById(R.id.sortRow)

        btnSortCustom = findViewById(R.id.btnSortCustom)
        btnSortAlpha = findViewById(R.id.btnSortAlpha)
        btnSortDate = findViewById(R.id.btnSortDate)
        btnSortDirection = findViewById(R.id.btnSortDirection)

        btnDragMode = findViewById(R.id.btnDragMode)

        // 預設顯示所有排序方式
        sortRow.visibility = View.VISIBLE
        btnToggleSortRow.text = "▴"

        btnToggleSortRow.setOnClickListener {
            val show = sortRow.visibility != View.VISIBLE
            sortRow.visibility =
                if (show) View.VISIBLE else View.GONE

            btnToggleSortRow.text = if (show) "▴" else "▾"
        }

        btnSortCustom.setOnClickListener {
            if (dragModeEnabled) {
                exitDragModeIfNeeded()
            }

            sortMode = "custom"
            ascending = true

            updateSortControls()
            refreshList()

            Toast.makeText(
                this,
                "已切換為自訂排序",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnSortAlpha.setOnClickListener {
            sortMode = "alpha"
            exitDragModeIfNeeded()

            updateSortControls()
            refreshList()
        }

        btnSortDate.setOnClickListener {
            sortMode = "date"
            exitDragModeIfNeeded()

            updateSortControls()
            refreshList()
        }

        btnSortDirection.setOnClickListener {
            if (sortMode == "custom") return@setOnClickListener

            ascending = !ascending

            updateSortControls()
            refreshList()
        }

        btnDragMode.setOnClickListener {
            if (sortMode != "custom") return@setOnClickListener

            dragModeEnabled = !dragModeEnabled

            if (dragModeEnabled) {
                btnDragMode.text = "完成排序"

                Toast.makeText(
                    this,
                    "長按單字即可上下拖曳調整順序",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                persistCurrentOrder()
                btnDragMode.text = "拖曳排序：關"
            }

            updateSortControls()
            refreshList()
        }

        setupItemTouchHelper()
        updateSortControls()
        refreshList()
    }

    private fun updateSortControls() {
        btnDragMode.visibility =
            if (sortMode == "custom") View.VISIBLE else View.GONE

        btnSortCustom.text =
            if (sortMode == "custom") "✓ 自訂" else "自訂"

        btnSortAlpha.text =
            if (sortMode == "alpha") "✓ 字首" else "字首"

        btnSortDate.text =
            if (sortMode == "date") "✓ 時間" else "時間"

        when (sortMode) {
            "alpha" -> {
                btnSortDirection.visibility = View.VISIBLE
                btnSortDirection.text =
                    if (ascending) "A→Z" else "Z→A"
            }

            "date" -> {
                btnSortDirection.visibility = View.VISIBLE
                btnSortDirection.text =
                    if (ascending) "舊→新" else "新→舊"
            }

            else -> {
                btnSortDirection.visibility = View.GONE
            }
        }

        btnDragMode.text =
            if (dragModeEnabled) "完成排序" else "拖曳排序：關"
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
    }

    private fun rebuildCategoryChips(allWords: List<WordEntry>) {
        categoryContainer.removeAllViews()

        val categories = allWords
            .map { it.category }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        addCategoryChip("全部", selectedCategory == null) {
            selectedCategory = null
            refreshList()
        }

        for (cat in categories) {
            addCategoryChip(cat, selectedCategory == cat) {
                selectedCategory = cat
                refreshList()
            }
        }
    }

    private fun addCategoryChip(
        label: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val btn = Button(this)

        btn.text = label
        btn.textSize = 12f
        btn.minWidth = 0
        btn.minHeight = 0
        btn.setPadding(24, 8, 24, 8)

        if (selected) {
            btn.setBackgroundColor(getColor(R.color.black))
            btn.setTextColor(getColor(R.color.white))
        } else {
            btn.setBackgroundColor(getColor(R.color.gray_light))
            btn.setTextColor(getColor(R.color.black))
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.marginEnd = 8
        btn.layoutParams = params

        btn.setOnClickListener {
            onClick()
        }

        categoryContainer.addView(btn)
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
                if (!dragModeEnabled) return false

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
     * 保存自訂排序。
     * 如果目前有選擇分類，只調整該分類的排序，
     * 不會刪除或覆蓋其他分類的單字。
     */
    private fun persistCurrentOrder() {
        val reorderedWords = adapter?.getWords() ?: return

        val allWords = WordStore.loadWords(this)
            .sortedBy { it.sortOrder }
            .toMutableList()

        if (selectedCategory == null) {
            reorderedWords.forEachIndexed { index, word ->
                allWords[index] = word
            }
        } else {
            val positions = allWords.indices.filter { index ->
                allWords[index].category == selectedCategory
            }

            positions.forEachIndexed { index, position ->
                if (index < reorderedWords.size) {
                    allWords[position] = reorderedWords[index]
                }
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
        tts.shutdown()
        super.onDestroy()
    }
}
