package com.xiaozhi.tv.audio

/**
 * JNI bindings for the native libopus encoder/decoder.
 * Mirrors the ESP32's Opus configuration exactly:
 *   - 16 kHz sample rate for encoding (mic → server)
 *   - 24 kHz sample rate for decoding (server → speaker)
 *   - Mono channel
 *   - 60 ms frame duration
 */
object NativeOpus {

    init {
        System.loadLibrary("opus-jni")
    }

    /* ── Constants (match opus.h) ── */
    const val APPLICATION_VOIP = 2048
    const val APPLICATION_AUDIO = 2049

    /* ── Encoder ── */
    external fun encoderCreate(sampleRate: Int, channels: Int, application: Int): Long
    external fun encode(encoder: Long, pcm: ShortArray, frameSize: Int, output: ByteArray, maxOutput: Int): Int
    external fun encoderDestroy(encoder: Long)

    /* ── Decoder ── */
    external fun decoderCreate(sampleRate: Int, channels: Int): Long
    external fun decode(decoder: Long, input: ByteArray, inputLen: Int, output: ShortArray, frameSize: Int): Int
    external fun decoderDestroy(decoder: Long)
}
