package com.xiaozhi.tv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaozhi.tv.ui.AppSettings
import com.xiaozhi.tv.ui.theme.Background
import com.xiaozhi.tv.ui.theme.Primary
import com.xiaozhi.tv.ui.theme.Surface
import com.xiaozhi.tv.ui.theme.SurfaceVariant
import com.xiaozhi.tv.ui.theme.TextMuted
import com.xiaozhi.tv.ui.theme.TextPrimary
import com.xiaozhi.tv.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    currentSettings: AppSettings,
    onSave: (AppSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var serverUrl by remember { mutableStateOf(currentSettings.serverUrl) }
    var token by remember { mutableStateOf(currentSettings.token) }
    var listeningMode by remember { mutableStateOf(currentSettings.listeningMode) }
    val focusManager = LocalFocusManager.current

    val latestSettings by rememberUpdatedState(
        AppSettings(
            serverUrl = serverUrl,
            token = token,
            listeningMode = listeningMode
        )
    )

    fun saveAndExit() {
        onSave(latestSettings)
        onBack()
    }

    BackHandler {
        saveAndExit()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { saveAndExit() }) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "⚙️ Cài đặt",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Button(
            onClick = { saveAndExit() },
            colors = ButtonDefaults.buttonColors(
                containerColor = Primary,
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "💾 Lưu cài đặt",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Surface)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "Server URL",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                placeholder = { Text("wss://xiaozhi.me/websocket", color = TextMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = TextMuted.copy(alpha = 0.3f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Primary
                )
            )

            Text(
                text = "Token (Bearer)",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                placeholder = { Text("Nhập token xác thực", color = TextMuted) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = TextMuted.copy(alpha = 0.3f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Primary
                )
            )

            Text(
                text = "Chế độ nghe",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    "auto" to "Tự động",
                    "manual" to "Thủ công",
                    "realtime" to "Realtime"
                ).forEach { (mode, label) ->
                    val selected = listeningMode == mode
                    Button(
                        onClick = { listeningMode = mode },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Primary else SurfaceVariant,
                            contentColor = if (selected) TextPrimary else TextSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(text = label, fontSize = 16.sp)
                    }
                }
            }
        }

        Text(
            text = "💡 Đăng ký tại xiaozhi.me để lấy Server URL và Token",
            fontSize = 14.sp,
            color = TextMuted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
