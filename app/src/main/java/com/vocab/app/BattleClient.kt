package com.vocab.app

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket

/** A guest connecting to a host. Messages are delivered to [BattleSession] on the main thread. */
class BattleClient(
    private val ip: String,
    private val name: String,
    private val code: String
) {

    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var conn: BattleConnection? = null

    @Volatile
    private var stopped = false

    fun connect() {
        val t = Thread {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(ip, BattleConfig.PORT), 5000)
                socket.tcpNoDelay = true
                val c = BattleConnection(socket)
                conn = c
                c.onMessage = { json ->
                    main.post { if (!stopped) BattleSession.handleServerMessage(json) }
                }
                c.onClosed = {
                    main.post { if (!stopped) BattleSession.handleClosed("與房主的連線中斷") }
                }
                c.startReading()
                c.send(JSONObject().put("t", "join").put("name", name).put("code", code))
            } catch (e: Exception) {
                main.post {
                    if (!stopped) BattleSession.handleClosed("無法連線到 $ip：${e.message}")
                }
            }
        }
        t.isDaemon = true
        t.start()
    }

    fun sendAnswer(index: Int, choice: Int, ms: Long) {
        conn?.send(
            JSONObject()
                .put("t", "ans")
                .put("i", index)
                .put("choice", choice)
                .put("ms", ms)
        )
    }

    fun stop() {
        stopped = true
        conn?.close()
    }
}
