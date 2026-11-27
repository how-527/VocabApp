package com.vocab.app

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * The room owner. Runs the TCP server, owns the game state and does all the scoring.
 * The host is also a player (id 0); its own messages go straight to [BattleSession].
 * All game logic runs on the main thread, so no locking is needed.
 */
class BattleHost(
    private val hostName: String,
    private val roomCode: String,
    private val questions: List<BattleQuestion>,
    private val secondsPerQuestion: Int
) {

    private enum class Phase { LOBBY, QUESTION, REVEAL, ENDED }

    private class PlayerState(val id: Int, val name: String, val conn: BattleConnection?) {
        var score = 0
        var correct = 0
        var answeredCount = 0
        var totalMs = 0L
    }

    private val main = Handler(Looper.getMainLooper())
    private val players = LinkedHashMap<Int, PlayerState>()
    private val pending = mutableListOf<BattleConnection>()
    private val answers = HashMap<Int, Pair<Int, Long>>() // player id -> (choice, elapsed ms)
    private var nextId = 1
    private var phase = Phase.LOBBY
    private var currentIndex = -1
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var stopped = false

    private val limitMs: Long
        get() = secondsPerQuestion * 1000L

    private val timeoutRunnable = Runnable {
        if (!stopped) finishQuestion()
    }

    fun start() {
        players[0] = PlayerState(0, hostName.ifBlank { "房主" }, null)
        BattleSession.handleServerMessage(JSONObject().put("t", "welcome").put("id", 0))
        broadcastLobby()

        val t = Thread {
            try {
                val server = ServerSocket()
                server.reuseAddress = true
                server.bind(InetSocketAddress(BattleConfig.PORT))
                if (stopped) {
                    server.close()
                    return@Thread
                }
                serverSocket = server
                while (!stopped) {
                    val socket = server.accept()
                    main.post { onNewSocket(socket) }
                }
            } catch (e: Exception) {
                if (!stopped) {
                    main.post { BattleSession.handleClosed("無法建立房間：${e.message}") }
                }
            }
        }
        t.isDaemon = true
        t.start()
    }

    private fun onNewSocket(socket: Socket) {
        if (stopped) {
            try {
                socket.close()
            } catch (e: Exception) {
                // ignore
            }
            return
        }
        val conn = try {
            BattleConnection(socket)
        } catch (e: Exception) {
            try {
                socket.close()
            } catch (e2: Exception) {
                // ignore
            }
            return
        }
        pending.add(conn)
        conn.onMessage = { json -> main.post { handleFromConn(conn, json) } }
        conn.onClosed = { main.post { onConnClosed(conn) } }
        conn.startReading()
    }

    private fun idOf(conn: BattleConnection): Int? {
        return players.values.firstOrNull { it.conn === conn }?.id
    }

    private fun handleFromConn(conn: BattleConnection, json: JSONObject) {
        if (stopped) return
        when (json.optString("t")) {
            "join" -> handleJoin(conn, json)
            "ans" -> {
                val id = idOf(conn) ?: return
                handleAnswer(id, json.optInt("i", -1), json.optInt("choice", -1), json.optLong("ms", limitMs))
            }
        }
    }

    private fun handleJoin(conn: BattleConnection, json: JSONObject) {
        if (idOf(conn) != null) return
        if (!pending.contains(conn)) return

        val rejectReason: String? = when {
            json.optString("code") != roomCode -> "房號錯誤"
            phase != Phase.LOBBY -> "對戰已經開始，無法加入"
            players.size >= BattleConfig.MAX_PLAYERS -> "房間已滿"
            else -> null
        }
        pending.remove(conn)
        if (rejectReason != null) {
            conn.sendAndClose(JSONObject().put("t", "reject").put("reason", rejectReason))
            return
        }

        val id = nextId++
        val name = uniqueName(json.optString("name").trim().take(12).ifEmpty { "玩家$id" })
        players[id] = PlayerState(id, name, conn)
        conn.send(JSONObject().put("t", "welcome").put("id", id))
        broadcastLobby()
    }

    private fun uniqueName(base: String): String {
        var name = base
        var n = 2
        while (players.values.any { it.name == name }) {
            name = "$base$n"
            n++
        }
        return name
    }

    private fun onConnClosed(conn: BattleConnection) {
        if (stopped) return
        pending.remove(conn)
        val id = idOf(conn) ?: return
        players.remove(id)
        when (phase) {
            Phase.LOBBY -> broadcastLobby()
            Phase.QUESTION -> checkAllAnswered()
            else -> {}
        }
    }

    /** Called by the host's own UI. Returns false if the game cannot start yet. */
    fun startGame(): Boolean {
        if (stopped || phase != Phase.LOBBY || players.size < 2) return false
        phase = Phase.QUESTION // locks the room; the first question follows shortly
        currentIndex = -1
        broadcast(
            JSONObject()
                .put("t", "start")
                .put("total", questions.size)
                .put("sec", secondsPerQuestion)
        )
        main.postDelayed({ if (!stopped) showQuestion(0) }, 2000)
        return true
    }

    private fun showQuestion(index: Int) {
        currentIndex = index
        phase = Phase.QUESTION
        answers.clear()
        val q = questions[index]
        broadcast(
            JSONObject()
                .put("t", "q")
                .put("i", index)
                .put("prompt", q.prompt)
                .put("sub", q.sub)
                .put("opts", JSONArray(q.options))
        )
        main.removeCallbacks(timeoutRunnable)
        main.postDelayed(timeoutRunnable, limitMs + 2500)
    }

    fun handleAnswer(playerId: Int, index: Int, choice: Int, ms: Long) {
        if (stopped || phase != Phase.QUESTION || index != currentIndex) return
        if (!players.containsKey(playerId) || answers.containsKey(playerId)) return
        val q = questions[currentIndex]
        val safeChoice = if (choice in q.options.indices) choice else -1
        answers[playerId] = Pair(safeChoice, ms.coerceIn(0L, limitMs))
        checkAllAnswered()
    }

    private fun checkAllAnswered() {
        if (phase == Phase.QUESTION && currentIndex >= 0 && answers.keys.containsAll(players.keys)) {
            finishQuestion()
        }
    }

    private fun finishQuestion() {
        if (phase != Phase.QUESTION || currentIndex < 0) return
        phase = Phase.REVEAL
        main.removeCallbacks(timeoutRunnable)

        val q = questions[currentIndex]
        val gains = HashMap<Int, Int>()
        val choices = HashMap<Int, Int>()
        for (p in players.values) {
            val ans = answers[p.id]
            val choice = ans?.first ?: -1
            choices[p.id] = choice
            var gain = 0
            if (ans != null && choice >= 0) {
                p.answeredCount++
                p.totalMs += ans.second
                if (choice == q.correctIndex) {
                    p.correct++
                    val remaining = (limitMs - ans.second).coerceAtLeast(0L)
                    gain = 100 + Math.round(50.0 * remaining / limitMs).toInt()
                }
            }
            p.score += gain
            gains[p.id] = gain
        }

        broadcast(
            JSONObject()
                .put("t", "reveal")
                .put("i", currentIndex)
                .put("correct", q.correctIndex)
                .put("rows", buildRows(gains, choices))
        )
        main.postDelayed({ if (!stopped) advance() }, 3000)
    }

    private fun advance() {
        if (phase != Phase.REVEAL) return
        if (currentIndex + 1 < questions.size) {
            showQuestion(currentIndex + 1)
        } else {
            endGame()
        }
    }

    private fun endGame() {
        phase = Phase.ENDED
        broadcast(
            JSONObject()
                .put("t", "end")
                .put("rows", buildRows(emptyMap(), emptyMap()))
        )
    }

    private fun buildRows(gains: Map<Int, Int>, choices: Map<Int, Int>): JSONArray {
        val rows = players.values.map { p ->
            ScoreRow(
                p.id,
                p.name,
                p.score,
                gains[p.id] ?: 0,
                choices[p.id] ?: -1,
                p.correct,
                if (p.answeredCount > 0) p.totalMs / p.answeredCount else 0L
            )
        }.sortedByDescending { it.score }
        val arr = JSONArray()
        for (r in rows) arr.put(r.toJson())
        return arr
    }

    private fun broadcastLobby() {
        val arr = JSONArray()
        for (p in players.values) {
            arr.put(JSONObject().put("id", p.id).put("name", p.name))
        }
        broadcast(JSONObject().put("t", "lobby").put("players", arr))
    }

    private fun broadcast(json: JSONObject) {
        for (p in players.values) p.conn?.send(json)
        BattleSession.handleServerMessage(json)
    }

    /** Closes the room and tells every connected player. */
    fun stop() {
        if (stopped) return
        stopped = true
        main.removeCallbacksAndMessages(null)
        val closing = JSONObject().put("t", "closed").put("reason", "房主已離開，房間關閉")
        for (p in players.values) p.conn?.sendAndClose(closing)
        for (c in pending) c.close()
        pending.clear()
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            // ignore
        }
    }
}
