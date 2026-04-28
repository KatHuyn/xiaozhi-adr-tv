package com.xiaozhi.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Large emoji display reflecting the AI's current emotion.
 * Maps emotion strings from the server (llm message) to emoji characters.
 */
@Composable
fun EmotionDisplay(
    emotion: String,
    modifier: Modifier = Modifier
) {
    val emoji = emotionToEmoji(emotion)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = 80.sp,
            textAlign = TextAlign.Center
        )
    }
}

private fun emotionToEmoji(emotion: String): String = when (emotion.lowercase()) {
    "happy", "joy" -> "😊"
    "laughing", "haha" -> "😄"
    "excited" -> "🤩"
    "love" -> "😍"
    "thinking", "confused" -> "🤔"
    "surprised", "shock" -> "😮"
    "sad" -> "😢"
    "angry" -> "😠"
    "scared", "fear" -> "😨"
    "cool" -> "😎"
    "sleepy", "tired" -> "😴"
    "wink" -> "😉"
    "sick" -> "🤒"
    "crying" -> "😭"
    "embarrassed" -> "😳"
    "shy" -> "🙈"
    "neutral", "" -> "🤖"
    else -> "🤖"
}
