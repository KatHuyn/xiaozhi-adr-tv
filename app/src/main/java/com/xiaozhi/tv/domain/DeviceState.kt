package com.xiaozhi.tv.domain

/**
 * Device states matching the ESP32 firmware's device_state.h.
 */
enum class DeviceState {
    IDLE,
    CONNECTING,
    LISTENING,
    SPEAKING,
    ERROR;

    val displayName: String get() = when (this) {
        IDLE -> "Sẵn sàng"
        CONNECTING -> "Đang kết nối..."
        LISTENING -> "Đang nghe..."
        SPEAKING -> "Đang nói..."
        ERROR -> "Lỗi"
    }
}
