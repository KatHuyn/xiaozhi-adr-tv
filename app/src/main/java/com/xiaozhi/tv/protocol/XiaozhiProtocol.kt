package com.xiaozhi.tv.protocol

import android.util.Log
import okhttp3.*
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * WebSocket protocol implementation matching the ESP32 websocket_protocol.cc exactly.
 *
 * Protocol v1 (default):
 *   - Text frames  → JSON messages (hello, listen, tts, stt, llm, abort, mcp)
 *   - Binary frames → Raw Opus audio data
 */
class XiaozhiProtocol {

    companion object {
        private const val TAG = "XiaozhiProtocol"
        private const val HELLO_TIMEOUT_SECONDS = 10L
        private const val OPUS_FRAME_DURATION_MS = 60
    }

    /* ── Callbacks ── */
    var onAudioReceived: ((ByteArray) -> Unit)? = null
    var onJsonMessage: ((ServerMessage) -> Unit)? = null
    var onConnected: (() -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    /* ── State ── */
    var sessionId: String = ""
        private set
    var serverSampleRate: Int = 24000
        private set
    var serverFrameDuration: Int = OPUS_FRAME_DURATION_MS
        private set
    val isConnected get() = webSocket != null && _connected

    private val client = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .build()
    private var webSocket: WebSocket? = null
    @Volatile private var _connected = false
    private var helloLatch: CountDownLatch? = null

    /**
     * Connect to the xiaozhi server and perform the hello handshake.
     * Blocks until server responds with hello or timeout.
     *
     * @param url       WebSocket URL (e.g. "wss://xiaozhi.me/websocket")
     * @param token     Bearer token for auth
     * @param deviceId  Unique device ID (use Android ID or MAC)
     * @param clientId  Persistent UUID for this client instance
     * @return true if handshake succeeded
     */
    fun connect(url: String, token: String, deviceId: String, clientId: String = UUID.randomUUID().toString()): Boolean {
        _connected = false
        helloLatch = CountDownLatch(1)

        val normalizedUrl = normalizeWebSocketUrl(url)
        val authHeader = if (token.isBlank()) "" else if (token.contains(" ")) token else "Bearer $token"

        val request = Request.Builder()
            .url(normalizedUrl)
            .header("Authorization", authHeader)
            .header("Protocol-Version", "1")
            .header("Device-Id", deviceId)
            .header("Client-Id", clientId)
            .build()

        Log.i(TAG, "Connecting to $normalizedUrl ...")

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                Log.i(TAG, "WebSocket opened")
                // Send hello immediately
                val hello = buildHelloMessage()
                ws.send(hello)
                Log.d(TAG, "Sent hello: $hello")
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleTextMessage(text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                // Binary frame = raw Opus audio from server
                onAudioReceived?.invoke(bytes.toByteArray())
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closing: $code $reason")
                ws.close(1000, null)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closed: $code")
                _connected = false
                onDisconnected?.invoke()
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                val httpInfo = response?.let { " HTTP ${it.code} ${it.message}" } ?: ""
                Log.e(TAG, "WebSocket failure:$httpInfo ${t.javaClass.simpleName}: ${t.message}")
                _connected = false
                val detail = when {
                    response?.code == 401 -> "Server từ chối xác thực 401. Kiểm tra token API."
                    response?.code == 403 -> "Server từ chối truy cập 403. Kiểm tra quyền hoặc token."
                    response?.code == 404 -> "Sai WebSocket path. Hãy dùng /xiaozhi/v1/."
                    response?.code != null -> "HTTP ${response.code} ${response.message}"
                    t is java.net.UnknownHostException -> "Không tìm thấy host. Kiểm tra IP/server URL."
                    t is java.net.ConnectException -> "Không kết nối được tới server. Kiểm tra Docker và port 8000."
                    t.message?.contains("timeout", ignoreCase = true) == true -> "Kết nối timeout khi chờ hello từ server."
                    else -> t.message ?: "Connection failed"
                }
                onError?.invoke(
                    detail
                )
                helloLatch?.countDown()  // Unblock if waiting
            }
        })

        // Wait for server hello
        val received = helloLatch?.await(HELLO_TIMEOUT_SECONDS, TimeUnit.SECONDS) ?: false
        if (!received || !_connected) {
            Log.e(TAG, "Failed to receive server hello (timeout)")
            onError?.invoke("Không nhận được hello từ server trong ${HELLO_TIMEOUT_SECONDS} giây. Kiểm tra URL, token hoặc network.")
            disconnect()
            return false
        }

        Log.i(TAG, "Connected! session=$sessionId, sampleRate=$serverSampleRate")
        onConnected?.invoke()
        return true
    }

    /**
     * Send raw Opus audio data to the server (protocol v1 = direct binary).
     */
    fun sendAudio(opusData: ByteArray): Boolean {
        if (!isConnected) return false
        return webSocket?.send(opusData.toByteString()) ?: false
    }

    /**
     * Notify server that we started listening.
     */
    fun sendStartListening(mode: String = "auto") {
        sendJson(JSONObject().apply {
            put("session_id", sessionId)
            put("type", "listen")
            put("state", "start")
            put("mode", mode)
        })
    }

    /**
     * Notify server that we stopped listening.
     */
    fun sendStopListening() {
        sendJson(JSONObject().apply {
            put("session_id", sessionId)
            put("type", "listen")
            put("state", "stop")
        })
    }

    /**
     * Abort the current TTS playback.
     */
    fun sendAbortSpeaking(reason: String? = null) {
        sendJson(JSONObject().apply {
            put("session_id", sessionId)
            put("type", "abort")
            if (reason != null) put("reason", reason)
        })
    }

    /**
     * Clean disconnect.
     */
    fun disconnect() {
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        _connected = false
    }

    /* ── Private ── */

    private fun buildHelloMessage(): String {
        return JSONObject().apply {
            put("type", "hello")
            put("version", 1)
            put("transport", "websocket")
            put("features", JSONObject().apply {
                put("mcp", true)
            })
            put("audio_params", JSONObject().apply {
                put("format", "opus")
                put("sample_rate", 16000)
                put("channels", 1)
                put("frame_duration", OPUS_FRAME_DURATION_MS)
            })
        }.toString()
    }

    private fun handleTextMessage(text: String) {
        val msg = ServerMessage.parse(text)
        if (msg == null) {
            Log.e(TAG, "Failed to parse message: $text")
            return
        }

        when (msg) {
            is ServerMessage.Hello -> {
                sessionId = msg.sessionId
                serverSampleRate = msg.sampleRate
                serverFrameDuration = msg.frameDuration
                _connected = true
                helloLatch?.countDown()
                Log.i(TAG, "Server hello received: session=${msg.sessionId}")
            }
            else -> {
                onJsonMessage?.invoke(msg)
            }
        }
    }

    private fun sendJson(json: JSONObject): Boolean {
        if (!isConnected) return false
        val text = json.toString()
        Log.d(TAG, "Send: $text")
        return webSocket?.send(text) ?: false
    }

    private fun normalizeWebSocketUrl(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("ws://", ignoreCase = true) || trimmed.startsWith("wss://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "ws://" + trimmed.removePrefix("http://")
            trimmed.startsWith("https://", ignoreCase = true) -> "wss://" + trimmed.removePrefix("https://")
            else -> "ws://$trimmed"
        }
    }
}
