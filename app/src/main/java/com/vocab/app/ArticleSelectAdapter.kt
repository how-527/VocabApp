package com.vocab.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ArticleSelectAdapter(
    private val articles: List<ArticleEntry>,
    private val selectedIds: MutableSet<Long>
) : RecyclerView.Adapter<ArticleSelectAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val tvPreview: TextView = view.findViewById(R.id.tvPreview)
        val tvPhraseCount: TextView = view.findViewById(R.id.tvPhraseCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_article_select, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = articles[position]
        holder.tvPreview.text = a.content
        holder.tvPhraseCount.text = "${a.phrases.size} 個片語"

        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selectedIds.contains(a.id)
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selectedIds.add(a.id) else selectedIds.remove(a.id)
        }
    }

    override fun getItemCount(): Int = articles.size
}
