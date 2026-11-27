package com.vocab.app

import org.json.JSONObject

object BattleConfig {
    const val PORT = 45678
    const val MAX_PLAYERS = 8
}

data class PlayerInfo(val id: Int, val name: String)

data class ScoreRow(
    val id: Int,
    val name: String,
    val score: Int,
    val gain: Int,
    val choice: Int,
    val correct: Int,
    val avgMs: Long
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("score", score)
            .put("gain", gain)
            .put("choice", choice)
            .put("correct", correct)
            .put("avgMs", avgMs)
    }

    companion object {
        fun fromJson(o: JSONObject): ScoreRow {
            return ScoreRow(
                o.optInt("id"),
                o.optString("name"),
                o.optInt("score"),
                o.optInt("gain"),
                o.optInt("choice", -1),
                o.optInt("correct"),
                o.optLong("avgMs")
            )
        }
    }
}

data class BattleQuestion(
    val prompt: String,
    val sub: String,
    val options: List<String>,
    val correctIndex: Int
)
