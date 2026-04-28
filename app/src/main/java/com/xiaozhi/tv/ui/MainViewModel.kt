package com.xiaozhi.tv.ui

import android.app.Application
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xiaozhi.tv.audio.AudioEngine
import com.xiaozhi.tv.domain.DeviceState
import com.xiaozhi.tv.domain.DeviceStateMachine
import com.xiaozhi.tv.protocol.ServerMessage
import com.xiaozhi.tv.protocol.XiaozhiProtocol
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class ChatMessage(
    val role: String,   // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AppSettings(
    val serverUrl: String = "",
    val token: String = "",
    val listeningMode: String = "auto"  // "auto", "manual", "realtime"
)

/**
 * Central ViewModel — replaces the ESP32 Application class.
 * Orchestrates protocol, audio engine, and UI state.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MainViewModel"
    }

    /* ── State flows ── */
    private val _deviceState = MutableStateFlow(DeviceState.IDLE)
    val deviceState: StateFlow<DeviceState> = _deviceState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _emotion = MutableStateFlow("neutral")
    val emotion: StateFlow<String> = _emotion.asStateFlow()

    private val _statusText = MutableStateFlow("Chưa kết nối")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _sttText = MutableStateFlow("")
    val sttText: StateFlow<String> = _sttText.asStateFlow()

    private val _ttsText = MutableStateFlow("")
    val ttsText: StateFlow<String> = _ttsText.asStateFlow()

    private val _isServerConnected = MutableStateFlow(false)
    val isServerConnected: StateFlow<Boolean> = _isServerConnected.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    /* ── Internal ── */
    private val stateMachine = DeviceStateMachine()
    private val protocol = XiaozhiProtocol()
    private val audioEngine = AudioEngine()
    private var audioSendJob: Job? = null
    private var lastConnectionError: String? = null

    init {
        stateMachine.onStateChanged = { _, newState ->
            _deviceState.value = newState
            _statusText.value = newState.displayName
        }

        setupProtocolCallbacks()

        // Load saved settings
        loadSettings()
    }

    /* ═══════════════════════════════════════════════
       Public actions (called from UI)
       ═══════════════════════════════════════════════ */

    /**
     * Toggle chat: IDLE → connect+listen, LISTENING → stop, SPEAKING → abort
     */
    fun toggleChat() {
        when (stateMachine.currentState) {
            DeviceState.IDLE -> startSession(startListeningOnly = true)
            DeviceState.LISTENING -> stopListening(disconnect = true)
            DeviceState.SPEAKING -> abortSpeaking()
            DeviceState.CONNECTING -> { /* ignore, wait */ }
            DeviceState.ERROR -> {
                stateMachine.transitionTo(DeviceState.IDLE)
                _errorMessage.value = null
            }
        }
    }

    fun startPushToTalk() {
        when (stateMachine.currentState) {
            DeviceState.IDLE -> startSession(startListeningOnly = true)
            DeviceState.CONNECTING -> Unit
            DeviceState.LISTENING -> Unit
            DeviceState.SPEAKING -> Unit
            DeviceState.ERROR -> {
                stateMachine.transitionTo(DeviceState.IDLE)
                _errorMessage.value = null
            }
        }
    }

    fun stopPushToTalk() {
        if (stateMachine.currentState == DeviceState.LISTENING) {
            stopListening(disconnect = false)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        saveSettings()
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
    }

    /* ═══════════════════════════════════════════════
       Session management
       ═══════════════════════════════════════════════ */

    private fun startSession(startListeningOnly: Boolean = false) {
        val s = _settings.value
        if (s.serverUrl.isBlank()) {
            _errorMessage.value = "Chưa cấu hình Server URL. Vào Settings để nhập."
            return
        }

        stateMachine.transitionTo(DeviceState.CONNECTING)
        _errorMessage.value = null
        lastConnectionError = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val deviceId = getDeviceId()
                val success = protocol.connect(s.serverUrl, s.token, deviceId)

                if (success) {
                    // Init audio with server's sample rate
                    audioEngine.initialize(protocol.serverSampleRate)
                    _isServerConnected.value = true

                    withContext(Dispatchers.Main) {
                        stateMachine.transitionTo(DeviceState.LISTENING)
                    }

                    // Start recording + sending audio immediately, matching the original talk flow
                    startListening()
                } else {
                    withContext(Dispatchers.Main) {
                        stateMachine.transitionTo(DeviceState.ERROR)
                        _errorMessage.value = lastConnectionError ?: "Không thể kết nối server"
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Connection error", e)
                withContext(Dispatchers.Main) {
                    stateMachine.transitionTo(DeviceState.ERROR)
                    _errorMessage.value = e.message?.let { "Lỗi: $it" } ?: "Lỗi kết nối không xác định"
                }
            }
        }
    }

    private fun startListening() {
        val mode = _settings.value.listeningMode
        protocol.sendStartListening(mode)

        audioEngine.startRecording(viewModelScope)

        // Collect encoded Opus packets and send to server
        audioSendJob = viewModelScope.launch(Dispatchers.IO) {
            audioEngine.opusPackets.collect { opusData ->
                protocol.sendAudio(opusData)
            }
        }
    }

    private fun stopListening(disconnect: Boolean = true) {
        audioSendJob?.cancel()
        audioSendJob = null
        audioEngine.stopRecording()
        protocol.sendStopListening()
        stateMachine.transitionTo(DeviceState.IDLE)

        if (disconnect) {
            // Disconnect cleanly
            disconnectSession()
        }
    }

    private fun abortSpeaking() {
        protocol.sendAbortSpeaking("wake_word_detected")
        audioEngine.stopPlayback()
        stateMachine.transitionTo(DeviceState.IDLE)
        disconnectSession()
    }

    private fun disconnectSession() {
        audioEngine.release()
        protocol.disconnect()
        _isServerConnected.value = false
    }

    /* ═══════════════════════════════════════════════
       Protocol callbacks
       ═══════════════════════════════════════════════ */

    private fun setupProtocolCallbacks() {
        protocol.onAudioReceived = { opusData ->
            audioEngine.decodeAndPlay(opusData)
        }

        protocol.onJsonMessage = { msg ->
            viewModelScope.launch(Dispatchers.Main) {
                handleServerMessage(msg)
            }
        }

        protocol.onDisconnected = {
            viewModelScope.launch(Dispatchers.Main) {
                audioEngine.stopRecording()
                audioEngine.stopPlayback()
                _isServerConnected.value = false
                if (stateMachine.currentState != DeviceState.IDLE) {
                    stateMachine.transitionTo(DeviceState.IDLE)
                }
                _statusText.value = "Đã ngắt kết nối"
            }
        }

        protocol.onError = { message ->
            viewModelScope.launch(Dispatchers.Main) {
                lastConnectionError = message
                _errorMessage.value = message
                stateMachine.transitionTo(DeviceState.ERROR)
            }
        }
    }

    private fun handleServerMessage(msg: ServerMessage) {
        when (msg) {
            is ServerMessage.Stt -> {
                _sttText.value = msg.text
                addChatMessage("user", msg.text)
            }

            is ServerMessage.Tts -> {
                when (msg.state) {
                    "start" -> {
                        // Server will start sending audio
                        audioSendJob?.cancel()
                        audioEngine.stopRecording()
                        stateMachine.transitionTo(DeviceState.SPEAKING)
                    }
                    "stop" -> {
                        // TTS finished
                        audioEngine.stopPlayback()
                        val mode = _settings.value.listeningMode
                        if (mode == "auto" || mode == "realtime") {
                            // Auto mode: go back to listening
                            stateMachine.transitionTo(DeviceState.LISTENING)
                            startListening()
                        } else {
                            stateMachine.transitionTo(DeviceState.IDLE)
                            disconnectSession()
                        }
                    }
                    "sentence_start" -> {
                        if (!msg.text.isNullOrBlank()) {
                            _ttsText.value = msg.text
                            addChatMessage("assistant", msg.text)
                        }
                    }
                }
            }

            is ServerMessage.Llm -> {
                _emotion.value = msg.emotion
                Log.d(TAG, "Emotion: ${msg.emotion}")
            }

            is ServerMessage.Mcp -> {
                Log.d(TAG, "MCP: ${msg.payload}")
                // MCP handling can be extended here
            }

            is ServerMessage.SystemCmd -> {
                Log.d(TAG, "System command: ${msg.command}")
            }

            is ServerMessage.Hello -> { /* handled in protocol */ }
            is ServerMessage.Unknown -> {
                Log.w(TAG, "Unknown message: ${msg.type}")
            }
        }
    }

    private fun addChatMessage(role: String, content: String) {
        val updated = _chatMessages.value.toMutableList()
        updated.add(ChatMessage(role, content))
        // Keep last 50 messages
        if (updated.size > 50) {
            _chatMessages.value = updated.takeLast(50)
        } else {
            _chatMessages.value = updated
        }
    }

    /* ═══════════════════════════════════════════════
       Settings persistence
       ═══════════════════════════════════════════════ */

    private fun loadSettings() {
        val prefs = getApplication<Application>().getSharedPreferences("xiaozhi", 0)
        _settings.value = AppSettings(
            serverUrl = prefs.getString("server_url", "") ?: "",
            token = prefs.getString("token", "") ?: "",
            listeningMode = prefs.getString("listening_mode", "auto") ?: "auto"
        )
    }

    private fun saveSettings() {
        val s = _settings.value
        getApplication<Application>().getSharedPreferences("xiaozhi", 0).edit()
            .putString("server_url", s.serverUrl)
            .putString("token", s.token)
            .putString("listening_mode", s.listeningMode)
            .apply()
    }

    @Suppress("HardwareIds")
    private fun getDeviceId(): String {
        return Settings.Secure.getString(
            getApplication<Application>().contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "android-tv-unknown"
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
        protocol.disconnect()
    }
}
