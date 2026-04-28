package com.xiaozhi.tv.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Play decoded PCM audio through the speaker.
 * Supports dynamic sample rate changes (server may use 16 kHz or 24 kHz).
 */
class AudioPlayer {

    companion object {
        private const val TAG = "AudioPlayer"
    }

    private var audioTrack: AudioTrack? = null
    private var currentSampleRate = 0
    private val pcmQueue = ConcurrentLinkedQueue<ShortArray>()
    @Volatile var isPlaying = false
        private set
    private var playThread: Thread? = null

    fun start(sampleRate: Int) {
        if (isPlaying && sampleRate == currentSampleRate) return
        stop()  // Reset if sample rate changes

        currentSampleRate = sampleRate
        val channelConfig = AudioFormat.CHANNEL_OUT_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val bufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, encoding) * 2

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfig)
                    .setEncoding(encoding)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack?.play()
        isPlaying = true

        playThread = Thread({
            while (isPlaying) {
                val pcm = pcmQueue.poll()
                if (pcm != null) {
                    audioTrack?.write(pcm, 0, pcm.size)
                } else {
                    Thread.sleep(5)
                }
            }
        }, "AudioPlayer").also { it.start() }

        Log.i(TAG, "Playback started: ${sampleRate}Hz, buffer=$bufferSize")
    }

    /**
     * Enqueue decoded PCM data for playback.
     */
    fun write(pcm: ShortArray) {
        if (!isPlaying) return
        pcmQueue.offer(pcm)
    }

    fun clearQueue() {
        pcmQueue.clear()
    }

    val queueSize: Int get() = pcmQueue.size

    fun stop() {
        isPlaying = false
        playThread?.join(500)
        playThread = null
        pcmQueue.clear()
        audioTrack?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping player", e)
            }
        }
        audioTrack = null
        Log.i(TAG, "Playback stopped")
    }
}
