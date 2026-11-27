package com.vocab.app

import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One TCP connection carrying one JSON object per line.
 * Reading happens on its own thread, writing on a single-thread executor,
 * so nothing here ever touches the network on the main thread.
 */
class BattleConnection(private val socket: Socket) {

    private val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
    private val sender = Executors.newSingleThreadExecutor { r ->
        val t = Thread(r)
        t.isDaemon = true
        t
    }
    private val closed = AtomicBoolean(false)

    // Both callbacks are invoked on background threads.
    var onMessage: ((JSONObject) -> Unit)? = null
    var onClosed: (() -> Unit)? = null

    fun startReading() {
        val t = Thread {
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    try {
                        onMessage?.invoke(JSONObject(line))
                    } catch (e: JSONException) {
                        // ignore a malformed line
                    }
                }
            } catch (e: IOException) {
                // connection lost
            } finally {
                close()
            }
        }
        t.isDaemon = true
        t.start()
    }

    fun send(obj: JSONObject) {
        if (closed.get()) return
        val line = obj.toString()
        try {
            sender.execute {
                try {
                    writer.write(line)
                    writer.newLine()
                    writer.flush()
                } catch (e: IOException) {
                    close()
                }
            }
        } catch (e: Exception) {
            // executor already shut down
        }
    }

    fun sendAndClose(obj: JSONObject) {
        val line = obj.toString()
        try {
            sender.execute {
                try {
                    writer.write(line)
                    writer.newLine()
                    writer.flush()
                } catch (e: IOException) {
                    // ignore
                }
                close()
            }
        } catch (e: Exception) {
            close()
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        try {
            socket.close()
        } catch (e: IOException) {
            // ignore
        }
        sender.shutdown()
        onClosed?.invoke()
    }
}
