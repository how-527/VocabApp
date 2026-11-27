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

class ArticleListAdapter(
    private val articles: List<ArticleEntry>,
    private val onPractice: (ArticleEntry) -> Unit,
    private val onEdit: (ArticleEntry) -> Unit,
    private val onDelete: (ArticleEntry) -> Unit
) : RecyclerView.Adapter<ArticleListAdapter.VH>() {

    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvPreview: TextView = view.findViewById(R.id.tvPreview)
        val tvMeta: TextView = view.findViewById(R.id.tvMeta)
        val btnPractice: Button = view.findViewById(R.id.btnPractice)
        val btnEdit: Button = view.findViewById(R.id.btnEditArticle)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteArticle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_article, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = articles[position]
        holder.tvPreview.text = a.content
        holder.tvMeta.text = "${a.phrases.size} 個片語　加入日期：${dateFormat.format(Date(a.dateAdded))}"
        holder.btnPractice.setOnClickListener { onPractice(a) }
        holder.btnEdit.setOnClickListener { onEdit(a) }
        holder.btnDelete.setOnClickListener { onDelete(a) }
    }

    override fun getItemCount(): Int = articles.size
}
