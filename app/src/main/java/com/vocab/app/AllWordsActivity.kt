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
    private lateinit var categoryContainer: LinearLayout
    private var sortMode = "custom" // custom, alpha, date
    private var ascending = true
    private var dragModeEnabled = false
    private var selectedCategory: String? = null // null = 全部
    private var adapter: AllWordsAdapter? = null
    private var itemTouchHelper: ItemTouchHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_words)

        tts = TtsHelper(this)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        categoryContainer = findViewById(R.id.categoryContainer)

        val btnToggleSortRow: Button = findViewById(R.id.btnToggleSortRow)
        val sortRow: LinearLayout = findViewById(R.id.sortRow)
        val btnSortCustom: Button = findViewById(R.id.btnSortCustom)
        val btnSortAlpha: Button = findViewById(R.id.btnSortAlpha)
        val btnSortDate: Button = findViewById(R.id.btnSortDate)
        val btnSortDirection: Button = findViewById(R.id.btnSortDirection)
        btnDragMode = findViewById(R.id.btnDragMode)
        btnDragMode.visibility = if (sortMode == "custom") View.VISIBLE else View.GONE

        btnToggleSortRow.setOnClickListener {
            val show = sortRow.visibility != View.VISIBLE
            sortRow.visibility = if (show) View.VISIBLE else View.GONE
            btnToggleSortRow.text = if (show) "▴" else "▾"
        }

        btnSortCustom.setOnClickListener {
            sortMode = "custom"
            btnDragMode.visibility = View.VISIBLE
            Toast.makeText(this, "已切換為自訂排序，可點下方「拖曳排序」開始調整順序", Toast.LENGTH_LONG).show()
            refreshList()
        }
        btnSortAlpha.setOnClickListener {
            sortMode = "alpha"
            exitDragModeIfNeeded()
            btnDragMode.visibility = View.GONE
            refreshList()
        }
        btnSortDate.setOnClickListener {
            sortMode = "date"
            exitDragModeIfNeeded()
            btnDragMode.visibility = View.GONE
            refreshList()
        }
        btnSortDirection.setOnClickListener {
            ascending = !ascending
            btnSortDirection.text = if (ascending) "▲" else "▼"
            refreshList()
        }

        btnDragMode.setOnClickListener {
            dragModeEnabled = !dragModeEnabled
            if (dragModeEnabled) {
                sortMode = "custom"
                ascending = true
                btnDragMode.text = "完成排序"
                Toast.makeText(this, "長按單字上下拖曳來調整順序", Toast.LENGTH_LONG).show()
            } else {
                btnDragMode.text = "拖曳排序：關"
                persistCurrentOrder()
            }
            refreshList()
        }

        setupItemTouchHelper()
        refreshList()
    }

    override fun onResume() {
        super.onResume()
        if (!dragModeEnabled) refreshList()
    }

    private fun refreshList() {
        val allWords = WordStore.loadWords(this)
        rebuildCategoryChips(allWords)

        val filtered = if (selectedCategory == null) {
            allWords
        } else {
            allWords.filter { it.category == selectedCategory }
        }
        val words = SortUtils.sort(filtered, sortMode, ascending).toMutableList()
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
        val categories = allWords.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()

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

    private fun addCategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
        btn.setOnClickListener { onClick() }
        categoryContainer.addView(btn)
    }

    private fun setupItemTouchHelper() {
        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0
        ) {
            override fun isLongPressDragEnabled(): Boolean = dragModeEnabled

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                if (!dragModeEnabled) return false
                adapter?.moveItem(viewHolder.bindingAdapterPosition, target.bindingAdapterPosition)
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
        }
        itemTouchHelper = ItemTouchHelper(callback)
        itemTouchHelper?.attachToRecyclerView(recyclerView)
    }

    private fun exitDragModeIfNeeded() {
        if (dragModeEnabled) {
            dragModeEnabled = false
            btnDragMode.text = "拖曳排序：關"
            persistCurrentOrder()
        }
    }

    private fun persistCurrentOrder() {
        val words = adapter?.getWords() ?: return
        words.forEachIndexed { index, w -> w.sortOrder = index }
        WordStore.saveWords(this, words)
    }

    private fun showEditMenu(word: WordEntry) {
        val options = arrayOf("刪除此單字", "編輯單字資料")
        AlertDialog.Builder(this)
            .setTitle(word.word)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> confirmDelete(word)
                    1 -> {
                        val intent = Intent(this, AddWordActivity::class.java)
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
