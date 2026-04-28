package com.xiaozhi.tv.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Capture microphone audio at 16 kHz mono PCM, matching the ESP32 input pipeline.
 * Emits 60 ms frames (960 samples) ready for Opus encoding.
 */
class AudioRecorder {

    companion object {
        private const val TAG = "AudioRecorder"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        private const val FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val FRAME_SAMPLES = OpusCodec.ENCODE_FRAME_SIZE  // 960
    }

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    private val _pcmFrames = MutableSharedFlow<ShortArray>(extraBufferCapacity = 8)
    val pcmFrames: SharedFlow<ShortArray> = _pcmFrames

    var isRecording = false
        private set

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope) {
        if (isRecording) return

        val bufferSize = maxOf(
            AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, FORMAT),
            FRAME_SAMPLES * 2 * 4  // at least 4 frames
        )

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE, CHANNEL, FORMAT, bufferSize
        ).also { recorder ->
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord failed to init")
                return
            }
            recorder.startRecording()
            isRecording = true
            Log.i(TAG, "Recording started: ${SAMPLE_RATE}Hz, buffer=$bufferSize")
        }

        recordingJob = scope.launch(Dispatchers.IO) {
            val buffer = ShortArray(FRAME_SAMPLES)
            while (isActive && isRecording) {
                val read = audioRecord?.read(buffer, 0, FRAME_SAMPLES) ?: -1
                if (read == FRAME_SAMPLES) {
                    _pcmFrames.emit(buffer.copyOf())
                } else if (read < 0) {
                    Log.e(TAG, "AudioRecord read error: $read")
                    break
                }
            }
        }
    }

    fun stop() {
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        audioRecord?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping recorder", e)
            }
        }
        audioRecord = null
        Log.i(TAG, "Recording stopped")
    }
}
