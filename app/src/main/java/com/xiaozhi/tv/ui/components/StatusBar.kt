package com.xiaozhi.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaozhi.tv.domain.DeviceState
import com.xiaozhi.tv.ui.theme.*

/**
 * Bottom status bar showing connection state, current mode, and device state.
 */
@Composable
fun StatusBar(
    deviceState: DeviceState,
    isConnected: Boolean,
    statusText: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Connection status
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = null,
                tint = if (isConnected) Secondary else TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnected) "Đã kết nối" else "Chưa kết nối",
                fontSize = 14.sp,
                color = if (isConnected) Secondary else TextMuted
            )
        }

        // Current state
        Row(verticalAlignment = Alignment.CenterVertically) {
            val indicatorColor = when (deviceState) {
                DeviceState.IDLE -> Idle
                DeviceState.CONNECTING -> Connecting
                DeviceState.LISTENING -> Listening
                DeviceState.SPEAKING -> Speaking
                DeviceState.ERROR -> ErrorRed
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
        }

        // App name
        Text(
            text = "XiaoZhi TV",
            fontSize = 14.sp,
            color = TextMuted
        )
    }
}
