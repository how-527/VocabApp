package com.vocab.app

import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

/**
 * The state of the battle as seen by this device. Host and guests feed the same
 * messages into [handleServerMessage]; screens just render this state, so a screen
 * that opens late (or is recreated) still shows the right thing.
 * Everything here runs on the main thread.
 */
object BattleSession {

    enum class Phase { IDLE, LOBBY, STARTING, QUESTION, REVEAL, ENDED }

    interface Listener {
        fun onSessionChanged()
    }

    var host: BattleHost? = null
    var client: BattleClient? = null
    var isHost = false
    var myId = -1
    var myName = ""
    var roomCode = ""

    var players: List<PlayerInfo> = emptyList()
    var phase: Phase = Phase.IDLE
    var total = 0
    var secondsPerQuestion = 10

    var questionIndex = -1
    var prompt = ""
    var sub = ""
    var options: List<String> = emptyList()
    var questionStartMs = 0L
    var answered = false
    var myChoice = -1
    var correctIndex = -1

    var rows: List<ScoreRow> = emptyList()
    var closedReason: String? = null
    var listener: Listener? = null

    fun startHosting(name: String, code: String, questions: List<BattleQuestion>, seconds: Int) {
        leave()
        isHost = true
        myName = name
        roomCode = code
        secondsPerQuestion = seconds
        total = questions.size
        val h = BattleHost(name, code, questions, seconds)
        host = h
        h.start()
    }

    fun startJoining(name: String, ip: String, code: String) {
        leave()
        isHost = false
        myName = name
        roomCode = code
        val c = BattleClient(ip, name, code)
        client = c
        c.connect()
    }

    /** Leaves the room (closing it if we are the host) and clears all state. */
    fun leave() {
        host?.stop()
        client?.stop()
        host = null
        client = null
        reset()
    }

    private fun reset() {
        isHost = false
        myId = -1
        myName = ""
        roomCode = ""
        players = emptyList()
        phase = Phase.IDLE
        total = 0
        secondsPerQuestion = 10
        questionIndex = -1
        prompt = ""
        sub = ""
        options = emptyList()
        questionStartMs = 0L
        answered = false
        myChoice = -1
        correctIndex = -1
        rows = emptyList()
        closedReason = null
    }

    fun submitAnswer(choice: Int) {
        if (phase != Phase.QUESTION || answered) return
        answered = true
        myChoice = choice
        val elapsed = SystemClock.elapsedRealtime() - questionStartMs
        val h = host
        if (isHost && h != null) {
            h.handleAnswer(0, questionIndex, choice, elapsed)
        } else {
            client?.sendAnswer(questionIndex, choice, elapsed)
        }
    }

    fun handleServerMessage(json: JSONObject) {
        when (json.optString("t")) {
            "welcome" -> {
                myId = json.optInt("id", -1)
                if (phase == Phase.IDLE) phase = Phase.LOBBY
            }
            "reject" -> {
                handleClosed(json.optString("reason", "無法加入房間"))
                return
            }
            "closed" -> {
                handleClosed(json.optString("reason", "房間已關閉"))
                return
            }
            "lobby" -> {
                players = parsePlayers(json.optJSONArray("players"))
                if (phase == Phase.IDLE) phase = Phase.LOBBY
            }
            "start" -> {
                total = json.optInt("total")
                secondsPerQuestion = json.optInt("sec", 10)
                rows = emptyList()
                phase = Phase.STARTING
            }
            "q" -> {
                questionIndex = json.optInt("i")
                prompt = json.optString("prompt")
                sub = json.optString("sub")
                options = parseStrings(json.optJSONArray("opts"))
                questionStartMs = SystemClock.elapsedRealtime()
                answered = false
                myChoice = -1
                correctIndex = -1
                phase = Phase.QUESTION
            }
            "reveal" -> {
                correctIndex = json.optInt("correct", -1)
                rows = parseRows(json.optJSONArray("rows"))
                phase = Phase.REVEAL
            }
            "end" -> {
                rows = parseRows(json.optJSONArray("rows"))
                phase = Phase.ENDED
            }
        }
        notifyChanged()
    }

    fun handleClosed(reason: String) {
        if (closedReason == null) closedReason = reason
        notifyChanged()
    }

    private fun notifyChanged() {
        listener?.onSessionChanged()
    }

    private fun parsePlayers(arr: JSONArray?): List<PlayerInfo> {
        val list = mutableListOf<PlayerInfo>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(PlayerInfo(o.optInt("id"), o.optString("name")))
            }
        }
        return list
    }

    private fun parseStrings(arr: JSONArray?): List<String> {
        val list = mutableListOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                list.add(arr.optString(i))
            }
        }
        return list
    }

    private fun parseRows(arr: JSONArray?): List<ScoreRow> {
        val list = mutableListOf<ScoreRow>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(ScoreRow.fromJson(o))
            }
        }
        return list
    }
}
