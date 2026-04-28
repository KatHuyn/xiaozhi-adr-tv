package com.xiaozhi.tv.audio

import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Central audio engine orchestrating mic recording, Opus encoding/decoding, and playback.
 * This replaces the ESP32's AudioService + AudioInputTask + AudioOutputTask + OpusCodecTask.
 */
class AudioEngine {

    companion object {
        private const val TAG = "AudioEngine"
    }

    val recorder = AudioRecorder()
    val player = AudioPlayer()
    val opusCodec = OpusCodec()

    private var encodingJob: Job? = null

    /** Encoded Opus packets ready to send to server */
    private val _opusPackets = MutableSharedFlow<ByteArray>(extraBufferCapacity = 16)
    val opusPackets: SharedFlow<ByteArray> = _opusPackets

    /**
     * Initialize encoder and decoder.
     * Call this before starting any audio operations.
     */
    fun initialize(decodeSampleRate: Int = 24000) {
        opusCodec.createEncoder()
        opusCodec.createDecoder(decodeSampleRate)
        Log.i(TAG, "AudioEngine initialized (decode @ ${decodeSampleRate}Hz)")
    }

    /**
     * Start recording from mic and encoding to Opus.
     * Opus packets are emitted via [opusPackets] flow.
     */
    fun startRecording(scope: CoroutineScope) {
        recorder.start(scope)

        encodingJob = scope.launch(Dispatchers.Default) {
            recorder.pcmFrames.collect { pcm ->
                val opus = opusCodec.encode(pcm)
                if (opus != null) {
                    _opusPackets.emit(opus)
                }
            }
        }

        Log.i(TAG, "Recording + encoding started")
    }

    /**
     * Stop recording and encoding.
     */
    fun stopRecording() {
        encodingJob?.cancel()
        encodingJob = null
        recorder.stop()
        Log.i(TAG, "Recording + encoding stopped")
    }

    /**
     * Decode an incoming Opus packet and play it through the speaker.
     */
    fun decodeAndPlay(opusData: ByteArray) {
        val pcm = opusCodec.decode(opusData)
        if (pcm != null) {
            if (!player.isPlaying) {
                player.start(opusCodec.getDecodeSampleRate())
            }
            player.write(pcm)
        }
    }

    /**
     * Stop playback and clear audio queue.
     */
    fun stopPlayback() {
        player.stop()
    }

    /**
     * Update decoder sample rate (called when server sends different audio_params).
     */
    fun setDecodeSampleRate(sampleRate: Int) {
        if (sampleRate != opusCodec.getDecodeSampleRate()) {
            opusCodec.createDecoder(sampleRate)
            Log.i(TAG, "Decoder sample rate updated to ${sampleRate}Hz")
        }
    }

    /**
     * Release all resources.
     */
    fun release() {
        stopRecording()
        stopPlayback()
        opusCodec.destroy()
        Log.i(TAG, "AudioEngine released")
    }
}
