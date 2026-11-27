package com.vocab.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ArticleStore {

    private const val PREFS_NAME = "vocab_prefs"
    private const val KEY_ARTICLES = "articles_json"

    fun loadArticles(context: Context): MutableList<ArticleEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_ARTICLES, null) ?: return mutableListOf()
        val result = mutableListOf<ArticleEntry>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val phrasesArray = o.optJSONArray("phrases")
            val phrases = mutableListOf<String>()
            if (phrasesArray != null) {
                for (j in 0 until phrasesArray.length()) {
                    phrases.add(phrasesArray.getString(j))
                }
            }
            result.add(
                ArticleEntry(
                    id = o.getLong("id"),
                    content = o.optString("content", ""),
                    phrases = phrases,
                    dateAdded = o.optLong("dateAdded", o.getLong("id"))
                )
            )
        }
        return result
    }

    fun saveArticles(context: Context, articles: List<ArticleEntry>) {
        val array = JSONArray()
        for (a in articles) {
            val o = JSONObject()
            o.put("id", a.id)
            o.put("content", a.content)
            o.put("phrases", JSONArray(a.phrases))
            o.put("dateAdded", a.dateAdded)
            array.put(o)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ARTICLES, array.toString()).apply()
    }

    fun addArticle(context: Context, article: ArticleEntry) {
        val articles = loadArticles(context)
        articles.add(article)
        saveArticles(context, articles)
    }

    fun updateArticle(context: Context, updated: ArticleEntry) {
        val articles = loadArticles(context)
        val index = articles.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            articles[index] = updated
            saveArticles(context, articles)
        }
    }

    fun deleteArticle(context: Context, id: Long) {
        val articles = loadArticles(context)
        articles.removeAll { it.id == id }
        saveArticles(context, articles)
    }
}
