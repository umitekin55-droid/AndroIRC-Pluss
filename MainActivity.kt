package com.androplus.irc

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.io.BufferedReader
import java.io.PrintWriter
import java.net.Socket
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private lateinit var log: TextView
    private lateinit var input: EditText
    private lateinit var host: EditText
    private lateinit var port: EditText
    private lateinit var nick: EditText
    private lateinit var channel: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 12)
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        val heading = TextView(this).apply {
            text = "AndroIRC Plus"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF263B63.toInt())
            gravity = Gravity.CENTER
        }
        page.addView(heading, matchWrap())
        host = field("Sunucu adresi", "irc.libera.chat")
        port = field("Port", "6667")
        nick = field("Nick", "AndroPlus")
        channel = field("Kanal (örn. #sohbet)", "#sohbet")
        page.addView(host, matchWrap())
        page.addView(port, matchWrap())
        page.addView(nick, matchWrap())
        page.addView(channel, matchWrap())
        val connect = Button(this).apply {
            text = "Bağlan"
            setOnClickListener { connectIrc() }
        }
        page.addView(connect, matchWrap())
        log = TextView(this).apply {
            text = "Bağlantı bekleniyor…\n"
            textSize = 13f
            setTextColor(0xFF172033.toInt())
            setPadding(10, 10, 10, 10)
        }
        val scroll = ScrollView(this).apply { addView(log) }
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        input = EditText(this).apply { hint = "Mesaj veya IRC komutu"; singleLine = true }
        row.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Button(this).apply {
            text = "Gönder"
            setOnClickListener { sendMessage() }
        })
        page.addView(row, matchWrap())
        setContentView(page)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun field(hintText: String, value: String) = EditText(this).apply {
        hint = hintText
        setText(value)
        singleLine = true
    }

    private fun append(line: String) {
        runOnUiThread { log.append(line + "\n") }
    }

    private fun connectIrc() {
        val server = host.text.toString().trim()
        val serverPort = port.text.toString().toIntOrNull() ?: 6667
        val username = nick.text.toString().trim().ifBlank { "AndroPlus" }
        val room = channel.text.toString().trim()
        thread {
            try {
                socket?.close()
                val s = Socket(server, serverPort)
                socket = s
                writer = PrintWriter(s.getOutputStream(), true)
                val reader = BufferedReader(s.getInputStream().reader())
                writer?.println("NICK $username")
                writer?.println("USER $username 0 * :AndroIRC Plus")
                append("$server:$serverPort sunucusuna bağlanılıyor…")
                var joined = false
                while (true) {
                    val line = reader.readLine() ?: break
                    append(line)
                    if (line.startsWith("PING ")) writer?.println("PONG " + line.substring(5))
                    if (!joined && line.contains(" 001 ")) {
                        if (room.startsWith("#") || room.startsWith("&")) writer?.println("JOIN $room")
                        joined = true
                    }
                }
                append("Sunucu bağlantıyı kapattı.")
            } catch (e: Exception) {
                append("Bağlantı hatası: ${e.message}")
            }
        }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        val room = channel.text.toString().trim()
        val command = if (message.startsWith("/")) message.drop(1)
            else "PRIVMSG $room :$message"
        thread {
            try {
                writer?.println(command)
                append("> $command")
            } catch (e: Exception) {
                append("Gönderilemedi: ${e.message}")
            }
        }
        input.setText("")
    }

    override fun onDestroy() {
        try { writer?.println("QUIT :AndroIRC Plus"); socket?.close() } catch (_: Exception) {}
        super.onDestroy()
    }
}
