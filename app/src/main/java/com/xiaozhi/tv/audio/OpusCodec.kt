package com.xiaozhi.tv.audio

import android.util.Log

/**
 * High-level Opus codec wrapper matching ESP32 configuration:
 *   Encoder: 16 kHz, mono, 60 ms frames → 960 samples/frame
 *   Decoder: 24 kHz (default, adjustable), mono, 60 ms frames → 1440 samples/frame
 */
class OpusCodec {

    companion object {
        private const val TAG = "OpusCodec"

        const val ENCODE_SAMPLE_RATE = 16000
        const val CHANNELS = 1
        const val FRAME_DURATION_MS = 60

        /** Samples per encoder frame: 16000 * 60 / 1000 = 960 */
        const val ENCODE_FRAME_SIZE = ENCODE_SAMPLE_RATE * FRAME_DURATION_MS / 1000

        /** Max Opus packet size in bytes */
        const val MAX_PACKET_SIZE = 4000
    }

    private var encoderHandle: Long = 0
    private var decoderHandle: Long = 0
    private var decodeSampleRate: Int = 24000
    private var decodeFrameSize: Int = 24000 * FRAME_DURATION_MS / 1000  // 1440

    private val encodeOutBuffer = ByteArray(MAX_PACKET_SIZE)
    private val decodeOutBuffer = ShortArray(48000 * FRAME_DURATION_MS / 1000)  // max possible

    val isEncoderReady get() = encoderHandle != 0L
    val isDecoderReady get() = decoderHandle != 0L

    fun createEncoder() {
        if (encoderHandle != 0L) destroyEncoder()
        encoderHandle = NativeOpus.encoderCreate(
            ENCODE_SAMPLE_RATE, CHANNELS, NativeOpus.APPLICATION_AUDIO
        )
        if (encoderHandle == 0L) {
            Log.e(TAG, "Failed to create Opus encoder")
        } else {
            Log.i(TAG, "Opus encoder created: ${ENCODE_SAMPLE_RATE}Hz, ${FRAME_DURATION_MS}ms")
        }
    }

    fun createDecoder(sampleRate: Int = 24000) {
        if (decoderHandle != 0L) destroyDecoder()
        decodeSampleRate = sampleRate
        decodeFrameSize = sampleRate * FRAME_DURATION_MS / 1000
        decoderHandle = NativeOpus.decoderCreate(sampleRate, CHANNELS)
        if (decoderHandle == 0L) {
            Log.e(TAG, "Failed to create Opus decoder")
        } else {
            Log.i(TAG, "Opus decoder created: ${sampleRate}Hz, ${FRAME_DURATION_MS}ms")
        }
    }

    /**
     * Encode a PCM frame (960 samples @ 16kHz) into an Opus packet.
     * Returns the Opus bytes, or null on error.
     */
    fun encode(pcm: ShortArray): ByteArray? {
        if (encoderHandle == 0L) return null
        val len = NativeOpus.encode(encoderHandle, pcm, ENCODE_FRAME_SIZE, encodeOutBuffer, MAX_PACKET_SIZE)
        if (len < 0) {
            Log.e(TAG, "Encode error: $len")
            return null
        }
        return encodeOutBuffer.copyOf(len)
    }

    /**
     * Decode an Opus packet into PCM samples.
     * Returns the PCM short array, or null on error.
     */
    fun decode(opusData: ByteArray): ShortArray? {
        if (decoderHandle == 0L) return null
        val samples = NativeOpus.decode(decoderHandle, opusData, opusData.size, decodeOutBuffer, decodeFrameSize)
        if (samples < 0) {
            Log.e(TAG, "Decode error: $samples")
            return null
        }
        return decodeOutBuffer.copyOf(samples)
    }

    fun getDecodeSampleRate() = decodeSampleRate

    fun destroyEncoder() {
        if (encoderHandle != 0L) {
            NativeOpus.encoderDestroy(encoderHandle)
            encoderHandle = 0
        }
    }

    fun destroyDecoder() {
        if (decoderHandle != 0L) {
            NativeOpus.decoderDestroy(decoderHandle)
            decoderHandle = 0
        }
    }

    fun destroy() {
        destroyEncoder()
        destroyDecoder()
    }
}
