#include <jni.h>
#include <opus.h>
#include <android/log.h>
#include <stdlib.h>
#include <string.h>

#define TAG "OpusJNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

/* ──────────── Encoder ──────────── */

JNIEXPORT jlong JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_encoderCreate(
    JNIEnv *env, jobject thiz, jint sample_rate, jint channels, jint application)
{
    int error;
    OpusEncoder *enc = opus_encoder_create(sample_rate, channels, application, &error);
    if (error != OPUS_OK) {
        LOGE("Failed to create encoder: %s", opus_strerror(error));
        return 0;
    }
    /* Low latency settings matching ESP32 */
    opus_encoder_ctl(enc, OPUS_SET_COMPLEXITY(0));
    opus_encoder_ctl(enc, OPUS_SET_DTX(1));
    opus_encoder_ctl(enc, OPUS_SET_VBR(1));
    opus_encoder_ctl(enc, OPUS_SET_BITRATE(OPUS_AUTO));
    return (jlong)(intptr_t)enc;
}

JNIEXPORT jint JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_encode(
    JNIEnv *env, jobject thiz, jlong encoder, jshortArray pcm_array,
    jint frame_size, jbyteArray out_array, jint max_out)
{
    OpusEncoder *enc = (OpusEncoder *)(intptr_t)encoder;
    if (!enc) return -1;

    jshort *pcm = (*env)->GetShortArrayElements(env, pcm_array, NULL);
    jbyte *out  = (*env)->GetByteArrayElements(env, out_array, NULL);

    int len = opus_encode(enc, pcm, frame_size, (unsigned char *)out, max_out);

    (*env)->ReleaseShortArrayElements(env, pcm_array, pcm, JNI_ABORT);
    (*env)->ReleaseByteArrayElements(env, out_array, out, 0);
    return len;
}

JNIEXPORT void JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_encoderDestroy(
    JNIEnv *env, jobject thiz, jlong encoder)
{
    OpusEncoder *enc = (OpusEncoder *)(intptr_t)encoder;
    if (enc) opus_encoder_destroy(enc);
}

/* ──────────── Decoder ──────────── */

JNIEXPORT jlong JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_decoderCreate(
    JNIEnv *env, jobject thiz, jint sample_rate, jint channels)
{
    int error;
    OpusDecoder *dec = opus_decoder_create(sample_rate, channels, &error);
    if (error != OPUS_OK) {
        LOGE("Failed to create decoder: %s", opus_strerror(error));
        return 0;
    }
    return (jlong)(intptr_t)dec;
}

JNIEXPORT jint JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_decode(
    JNIEnv *env, jobject thiz, jlong decoder, jbyteArray in_array,
    jint in_len, jshortArray out_array, jint frame_size)
{
    OpusDecoder *dec = (OpusDecoder *)(intptr_t)decoder;
    if (!dec) return -1;

    jbyte  *in  = (*env)->GetByteArrayElements(env, in_array, NULL);
    jshort *out = (*env)->GetShortArrayElements(env, out_array, NULL);

    int samples = opus_decode(dec, (const unsigned char *)in, in_len,
                              out, frame_size, 0);

    (*env)->ReleaseByteArrayElements(env, in_array, in, JNI_ABORT);
    (*env)->ReleaseShortArrayElements(env, out_array, out, 0);
    return samples;
}

JNIEXPORT void JNICALL
Java_com_xiaozhi_tv_audio_NativeOpus_decoderDestroy(
    JNIEnv *env, jobject thiz, jlong decoder)
{
    OpusDecoder *dec = (OpusDecoder *)(intptr_t)decoder;
    if (dec) opus_decoder_destroy(dec);
}
