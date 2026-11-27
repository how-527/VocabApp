package com.vocab.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ArticleListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_article_list)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val btnAddArticle: Button = findViewById(R.id.btnAddArticle)
        btnAddArticle.setOnClickListener {
            startActivity(Intent(this, AddArticleActivity::class.java))
        }

        refreshList()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun refreshList() {
        val articles = ArticleStore.loadArticles(this).sortedByDescending { it.dateAdded }
        recyclerView.adapter = ArticleListAdapter(
            articles,
            onPractice = {
                val intent = Intent(this, ArticleQuizActivity::class.java)
                intent.putExtra("articleId", it.id)
                startActivity(intent)
            },
            onEdit = {
                val intent = Intent(this, AddArticleActivity::class.java)
                intent.putExtra("editId", it.id)
                startActivity(intent)
            },
            onDelete = { article ->
                AlertDialog.Builder(this)
                    .setTitle("刪除文章")
                    .setMessage("確定要刪除這篇文章嗎？")
                    .setPositiveButton("刪除") { _, _ ->
                        ArticleStore.deleteArticle(this, article.id)
                        refreshList()
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
        )
    }
}
