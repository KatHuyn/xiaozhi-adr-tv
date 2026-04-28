package com.xiaozhi.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiaozhi.tv.ui.ChatMessage
import com.xiaozhi.tv.ui.theme.*

/**
 * Chat bubble component for displaying user (STT) and assistant (TTS) messages.
 * User messages align right with purple accent, assistant messages align left with teal accent.
 */
@Composable
fun ChatBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == "user"
    val bgColor = if (isUser) UserBubble else AssistantBubble
    val borderColor = if (isUser) UserBubbleBorder else AssistantBubbleBorder
    val label = if (isUser) "Bạn" else "AI"
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, borderColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .background(bgColor)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = borderColor,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = message.content,
                fontSize = 18.sp,
                color = TextPrimary,
                lineHeight = 26.sp
            )
        }
    }
}
