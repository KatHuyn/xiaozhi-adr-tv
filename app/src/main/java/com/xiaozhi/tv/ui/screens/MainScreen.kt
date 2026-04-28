package com.xiaozhi.tv.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaozhi.tv.domain.DeviceState
import com.xiaozhi.tv.ui.ChatMessage
import com.xiaozhi.tv.ui.components.*
import com.xiaozhi.tv.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Main screen for Android TV — designed for D-pad/remote control.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainScreen(
    deviceState: DeviceState,
    chatMessages: List<ChatMessage>,
    emotion: String,
    statusText: String,
    isConnected: Boolean,
    errorMessage: String?,
    onToggleChat: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Background, Surface.copy(alpha = 0.5f), Background)
                )
            )
            .focusRequester(focusRequester)
            .focusable()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Cài đặt",
                        tint = TextSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "XiaoZhi AI",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    EmotionDisplay(
                        emotion = emotion,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    WaveformAnimation(
                        state = deviceState,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )

                    Text(
                        text = deviceState.displayName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = when (deviceState) {
                            DeviceState.LISTENING -> Listening
                            DeviceState.SPEAKING -> Speaking
                            DeviceState.CONNECTING -> Connecting
                            DeviceState.ERROR -> ErrorRed
                            else -> TextSecondary
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "💬 Hội thoại",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Surface.copy(alpha = 0.4f))
                            .padding(16.dp)
                    ) {
                        if (chatMessages.isEmpty()) {
                            Text(
                                text = "Nhấn OK trên remote để bắt đầu nói chuyện",
                                fontSize = 16.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(chatMessages) { msg ->
                                    ChatBubble(message = msg)
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = ErrorRed.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "⚠️ $errorMessage",
                            color = ErrorRed,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                        )
                    }
                }

                if (errorMessage == null) {
                    val (icon, label, color) = when (deviceState) {
                        DeviceState.IDLE -> Triple(Icons.Default.Mic, "Nhấn OK để nói", Primary)
                        DeviceState.CONNECTING -> Triple(Icons.Default.Mic, "Đang kết nối...", Connecting)
                        DeviceState.LISTENING -> Triple(Icons.Default.Stop, "Nhấn OK để dừng", Listening)
                        DeviceState.SPEAKING -> Triple(Icons.Default.MicOff, "Nhấn OK để ngắt", Speaking)
                        DeviceState.ERROR -> Triple(Icons.Default.Mic, "Nhấn OK để thử lại", ErrorRed)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = color
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Primary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Primary.copy(alpha = 0.6f)),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .height(64.dp)
                            .fillMaxWidth(0.72f)
                            .clickable { onToggleChat() }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Nói",
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            StatusBar(
                deviceState = deviceState,
                isConnected = isConnected,
                statusText = statusText
            )
        }
    }
}
