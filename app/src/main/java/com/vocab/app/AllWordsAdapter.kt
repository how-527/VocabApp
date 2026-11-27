package com.vocab.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllWordsAdapter(
    private val words: MutableList<WordEntry>,
    private val onSpeak: (WordEntry) -> Unit,
    private val onEdit: (WordEntry) -> Unit,
    private var dragModeEnabled: Boolean = false
) : RecyclerView.Adapter<AllWordsAdapter.VH>() {

    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvDragHandle: TextView = view.findViewById(R.id.tvDragHandle)
        val tvWord: TextView = view.findViewById(R.id.tvWord)
        val tvCategoryTag: TextView = view.findViewById(R.id.tvCategoryTag)
        val tvMeta: TextView = view.findViewById(R.id.tvMeta)
        val tvMeaning: TextView = view.findViewById(R.id.tvMeaning)
        val tvExample: TextView = view.findViewById(R.id.tvExample)
        val tvExampleZh: TextView = view.findViewById(R.id.tvExampleZh)
        val tvDateAdded: TextView = view.findViewById(R.id.tvDateAdded)
        val tvSource: TextView = view.findViewById(R.id.tvSource)
        val btnSpeak: Button = view.findViewById(R.id.btnSpeak)
        val btnEdit: Button = view.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_word_full, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val w = words[position]
        holder.tvWord.text = "${position + 1}. ${w.word}"
        holder.tvCategoryTag.text = w.category
        holder.tvCategoryTag.visibility = if (w.category.isNotBlank()) View.VISIBLE else View.GONE
        holder.tvMeta.text = "${w.phonetic}  ${w.pos}"
        holder.tvMeaning.text = w.meaning
        holder.tvExample.text = w.example
        holder.tvExampleZh.text = w.exampleZh
        holder.tvDateAdded.text = "加入日期：${dateFormat.format(Date(w.dateAdded))}"
        holder.tvSource.text = if (w.source.isNotBlank()) "來源：${w.source}" else ""
        holder.tvDragHandle.visibility = if (dragModeEnabled) View.VISIBLE else View.GONE
        holder.btnSpeak.setOnClickListener { onSpeak(w) }
        holder.btnEdit.setOnClickListener { onEdit(w) }
        holder.btnEdit.isEnabled = !dragModeEnabled
        holder.btnSpeak.isEnabled = !dragModeEnabled
    }

    override fun getItemCount(): Int = words.size

    /** Swap two items during a drag gesture (called by ItemTouchHelper). */
    fun moveItem(fromPosition: Int, toPosition: Int) {
        val item = words.removeAt(fromPosition)
        words.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }

    fun getWords(): List<WordEntry> = words
}
