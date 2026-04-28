package com.xiaozhi.tv.protocol

import org.json.JSONObject

/** Messages received from the server */
sealed class ServerMessage {

    data class Hello(
        val sessionId: String,
        val sampleRate: Int,
        val frameDuration: Int
    ) : ServerMessage()

    data class Stt(
        val sessionId: String,
        val text: String
    ) : ServerMessage()

    data class Tts(
        val sessionId: String,
        val state: String,        // "start", "stop", "sentence_start"
        val text: String? = null
    ) : ServerMessage()

    data class Llm(
        val sessionId: String,
        val emotion: String,
        val text: String? = null
    ) : ServerMessage()

    data class Mcp(
        val sessionId: String,
        val payload: JSONObject
    ) : ServerMessage()

    data class SystemCmd(
        val sessionId: String,
        val command: String
    ) : ServerMessage()

    data class Unknown(
        val type: String,
        val raw: String
    ) : ServerMessage()

    companion object {
        /**
         * Parse a JSON text message from the server.
         * Returns null if parsing fails.
         */
        fun parse(json: String): ServerMessage? = try {
            val obj = JSONObject(json)
            val type = obj.optString("type", "")
            val sessionId = obj.optString("session_id", "")

            when (type) {
                "hello" -> {
                    val audioParams = obj.optJSONObject("audio_params")
                    Hello(
                        sessionId = sessionId,
                        sampleRate = audioParams?.optInt("sample_rate", 24000) ?: 24000,
                        frameDuration = audioParams?.optInt("frame_duration", 60) ?: 60
                    )
                }
                "stt" -> Stt(sessionId, obj.optString("text", ""))
                "tts" -> Tts(sessionId, obj.optString("state", ""), obj.optString("text", null))
                "llm" -> Llm(sessionId, obj.optString("emotion", ""), obj.optString("text", null))
                "mcp" -> Mcp(sessionId, obj.getJSONObject("payload"))
                "system" -> SystemCmd(sessionId, obj.optString("command", ""))
                else -> Unknown(type, json)
            }
        } catch (e: Exception) {
            null
        }
    }
}
