
package com.vocab.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SelectWordAdapter(
    private val words: List<WordEntry>,
    private val selectedIds: MutableSet<Long>,
    private val onSelectionChanged: (() -> Unit)? = null
) : RecyclerView.Adapter<SelectWordAdapter.VH>() {

    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val tvWord: TextView = view.findViewById(R.id.tvWord)
        val tvMeaning: TextView = view.findViewById(R.id.tvMeaning)
        val tvSource: TextView = view.findViewById(R.id.tvSource)
        val tvDateAdded: TextView = view.findViewById(R.id.tvDateAdded)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_word_select, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val word = words[position]

        holder.tvWord.text = word.word
        holder.tvMeaning.text = word.meaning
        holder.tvSource.text = if (word.source.isNotBlank()) {
            "來源：${word.source}"
        } else {
            ""
        }
        holder.tvDateAdded.text = dateFormat.format(Date(word.dateAdded))

        holder.tvStatus.text = when (word.status) {
            2 -> "已熟悉"
            1 -> "學習中"
            else -> "新字"
        }

        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selectedIds.contains(word.id)

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedIds.add(word.id)
            } else {
                selectedIds.remove(word.id)
            }

            onSelectionChanged?.invoke()
        }
    }

    override fun getItemCount(): Int = words.size
}
