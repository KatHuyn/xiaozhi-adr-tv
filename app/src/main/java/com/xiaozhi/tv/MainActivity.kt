package com.xiaozhi.tv

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiaozhi.tv.ui.MainViewModel
import com.xiaozhi.tv.ui.screens.MainScreen
import com.xiaozhi.tv.ui.screens.SettingsScreen
import com.xiaozhi.tv.ui.theme.XiaozhiTVTheme

class MainActivity : ComponentActivity() {

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            // User can still browse but won't be able to record
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request mic permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        setContent {
            XiaozhiTVTheme {
                XiaozhiTVApp()
            }
        }
    }
}

@Composable
fun XiaozhiTVApp(viewModel: MainViewModel = viewModel()) {
    var showSettings by remember { mutableStateOf(false) }

    val deviceState by viewModel.deviceState.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val emotion by viewModel.emotion.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val isConnected by viewModel.isServerConnected.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val settings by viewModel.settings.collectAsState()

    AnimatedContent(
        targetState = showSettings,
        transitionSpec = {
            if (targetState) {
                slideInHorizontally { it } + fadeIn() togetherWith
                        slideOutHorizontally { -it } + fadeOut()
            } else {
                slideInHorizontally { -it } + fadeIn() togetherWith
                        slideOutHorizontally { it } + fadeOut()
            }
        },
        label = "nav"
    ) { isSettings ->
        if (isSettings) {
            SettingsScreen(
                currentSettings = settings,
                onSave = { viewModel.updateSettings(it) },
                onBack = { showSettings = false },
                modifier = Modifier.fillMaxSize()
            )
        } else {
                MainScreen(
                    deviceState = deviceState,
                    chatMessages = chatMessages,
                    emotion = emotion,
                    statusText = statusText,
                    isConnected = isConnected,
                    errorMessage = errorMessage,
                    onToggleChat = { viewModel.toggleChat() },
                    onOpenSettings = { showSettings = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
    }
}
