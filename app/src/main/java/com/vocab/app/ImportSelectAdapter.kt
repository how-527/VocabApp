package com.vocab.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ImportSelectAdapter(
    private val words: List<WordEntry>,
    private val selectedIds: MutableSet<Long>,
    private val existingWordsLower: Set<String>
) : RecyclerView.Adapter<ImportSelectAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val tvWord: TextView = view.findViewById(R.id.tvWord)
        val tvMeaning: TextView = view.findViewById(R.id.tvMeaning)
        val tvSource: TextView = view.findViewById(R.id.tvSource)
        val tvDupTag: TextView = view.findViewById(R.id.tvDupTag)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_word_import, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val w = words[position]
        holder.tvWord.text = w.word
        holder.tvMeaning.text = w.meaning
        holder.tvSource.text = if (w.source.isNotBlank()) "來源：${w.source}" else ""
        holder.tvDupTag.visibility =
            if (existingWordsLower.contains(w.word.trim().lowercase())) View.VISIBLE else View.GONE

        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selectedIds.contains(w.id)
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selectedIds.add(w.id) else selectedIds.remove(w.id)
        }
    }

    override fun getItemCount(): Int = words.size
}
