package com.ai.assistance.operit.core.chat.voice.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.ai.assistance.operit.data.preferences.AiVoiceCallPreferences
import com.ai.assistance.operit.util.AppLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.*
import okhttp3.*
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

/**
 * AI 语音通话会话 —— 通过 MOSS-Live WebSocket 实现实时双向语音对话。
 *
 * 流程：
 * 1. connect()：WebSocket 握手 → attach_session → session_attached
 * 2. 配置音色（change_voice）、会话设置（session.update）
 * 3. 开启麦克风，持续上传 PCM 音频帧
 * 4. 接收服务端的 PCM 音频帧 → AudioTrack 播放
 * 5. 接收文字转写（input.transcript / output.transcript）
 * 6. disconnect()：session.close → session.closed → 关闭连接
 */
class AiVoiceCallSession(private val context: Context) {

    companion object {
        private const val TAG = "AiVoiceCallSession"
        private const val SAMPLE_RATE = 24000
        private const val CHANNEL_IN = AudioFormat.CHANNEL_IN_MONO
        private const val CHANNEL_OUT = AudioFormat.CHANNEL_OUT_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private const val FRAME_DURATION_MS = 40 // 每帧 40ms
        private const val FRAME_SIZE = SAMPLE_RATE * FRAME_DURATION_MS / 1000 // 960 samples
        private const val FRAME_BYTES = FRAME_SIZE * 2 // 16bit = 2 bytes
    }

    // —— 通话状态 ——

    enum class CallState {
        IDLE,
        CONNECTING,
        CONNECTED,      // session_attached 收到
        IN_CALL,        // 麦克风已开启、正在通话
        DISCONNECTING,
    }

    private val _state = MutableStateFlow(CallState.IDLE)
    val stateFlow: StateFlow<CallState> = _state

    /** 用户正在说话 */
    private val _userSpeaking = MutableStateFlow(false)
    val userSpeakingFlow: StateFlow<Boolean> = _userSpeaking

    /** AI 正在说话 */
    private val _aiSpeaking = MutableStateFlow(false)
    val aiSpeakingFlow: StateFlow<Boolean> = _aiSpeaking

    /** 用户实时转写文字 */
    private val _userTranscript = MutableStateFlow("")
    val userTranscriptFlow: StateFlow<String> = _userTranscript

    /** AI 实时转写文字 */
    private val _aiTranscript = MutableStateFlow("")
    val aiTranscriptFlow: StateFlow<String> = _aiTranscript

    /** 通话时长（秒） */
    /** 通话中的对话记录（用户说/AI说交替） */
    private val _conversationLog = mutableListOf<Pair<String, String>>() // (role, text)
    val conversationLog: List<Pair<String, String>> get() = _conversationLog.toList()

    private val _durationSec = MutableStateFlow(0)
    val durationSecFlow: StateFlow<Int> = _durationSec

    /** 错误消息 */
    private val _error = MutableStateFlow<String?>(null)
    val errorFlow: StateFlow<String?> = _error

    // —— 内部 ——

    private var webSocket: WebSocket? = null
    private var sessionId: String? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var scope: CoroutineScope? = null
    private var micJob: Job? = null
    private var timerJob: Job? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // WebSocket 不超时
        // ping 禁用：MOSS 反代不转发 WebSocket ping 帧
        .build()

    // 角色卡系统提示词（通话时注入）
    var systemInstructions: String = ""
    var chatId: String? = null

    /**
     * 发起通话连接。
     */
    fun connect() {
        if (_state.value != CallState.IDLE) return
        _state.value = CallState.CONNECTING
        _error.value = null

        val prefs = AiVoiceCallPreferences.getInstance(context)
        val apiKey = prefs.apiKeyFlow.value
        val model = prefs.modelFlow.value.ifBlank { AiVoiceCallPreferences.DEFAULT_MODEL }

        if (apiKey.isBlank()) {
            _error.value = "请先在设置中配置 MOSS-Live API Key"
            _state.value = CallState.IDLE
            return
        }

        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        val url = "wss://api.moss.cn/v1/realtime?model=$model"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                AppLogger.d(TAG, "WebSocket opened")
                sendAttachSession()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleTextMessage(text)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handleBinaryMessage(bytes)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                AppLogger.e(TAG, "WebSocket failure", t)
                _error.value = "连接失败: ${t.javaClass.simpleName}: ${t.message}" + (response?.let { " (HTTP ${it.code})" } ?: "")
                cleanup()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                AppLogger.d(TAG, "WebSocket closed: $code $reason")
                cleanup()
            }
        })
    }

    /**
     * 挂断通话。
     */
    fun clearConversationLog() { _conversationLog.clear() }

    fun disconnect() {
        if (_state.value == CallState.IDLE) return
        _state.value = CallState.DISCONNECTING
        stopMic()
        // 发送 session.close
        sendJson(buildJsonObject {
            put("event", "session.close")
        })
        // 给服务端 3 秒关闭时间，超时直接断
        scope?.launch {
            delay(3000)
            webSocket?.close(1000, "client hangup")
            cleanup()
        }
    }

    /**
     * 静音/取消静音麦克风
     */
    fun setMicMuted(muted: Boolean) {
        sendJson(buildJsonObject {
            put("event", "mic_state")
            putJsonObject("data") {
                put("enabled", !muted)
            }
        })
    }

    // —— 发送事件 ——

    private fun sendAttachSession() {
        sendJson(buildJsonObject {
            put("event", "attach_session")
            putJsonObject("data") {
                putJsonObject("input_audio") {
                    put("format", "pcm")
                    put("sample_rate", SAMPLE_RATE)
                    put("channels", 1)
                    put("sample_width", 16)
                }
            }
        })
    }

    private fun sendSessionUpdate() {
        val prefs = AiVoiceCallPreferences.getInstance(context)
        sendJson(buildJsonObject {
            put("event", "session.update")
            putJsonObject("data") {
                if (systemInstructions.isNotBlank()) {
                    put("instructions", systemInstructions)
                }
                put("response_language", "auto")
            }
        })
        // 配置音色
        val voiceId = prefs.voiceIdFlow.value
        if (voiceId.isNotBlank()) {
            sendJson(buildJsonObject {
                put("event", "change_voice")
                putJsonObject("data") {
                    put("name", voiceId)
                }
            })
        }
        // 配置媒体
        sendJson(buildJsonObject {
            put("event", "media.configure")
            putJsonObject("data") {
                putJsonObject("input_audio") {
                    put("format", "pcm")
                    put("sample_rate", SAMPLE_RATE)
                    put("channels", 1)
                    put("sample_width", 16)
                }
                putJsonObject("output_audio") {
                    put("format", "pcm")
                    put("sample_rate", SAMPLE_RATE)
                    put("channels", 1)
                    put("sample_width", 16)
                }
            }
        })
        // 开启麦克风
        sendJson(buildJsonObject {
            put("event", "mic_state")
            putJsonObject("data") {
                put("enabled", true)
            }
        })
    }

    private fun sendJson(json: JsonObject) {
        val text = json.toString()
        AppLogger.d(TAG, ">>> $text")
        webSocket?.send(text)
    }

    // —— 接收消息 ——

    private fun handleTextMessage(text: String) {
        try {
            val json = Json.parseToJsonElement(text).jsonObject
            val event = json["event"]?.jsonPrimitive?.contentOrNull ?: return
            val data = json["data"]?.jsonObject

            when (event) {
                "session_attached" -> {
                    sessionId = data?.get("session_id")?.jsonPrimitive?.contentOrNull
                    AppLogger.d(TAG, "Session attached: $sessionId")
                    _state.value = CallState.CONNECTED
                    sendSessionUpdate()
                }

                "media.configured" -> {
                    AppLogger.d(TAG, "Media configured, starting mic & playback")
                    startMicAndPlayback()
                    _state.value = CallState.IN_CALL
                    startTimer()
                }

                "session.updated" -> {
                    AppLogger.d(TAG, "Session updated")
                }

                "voice_changed" -> {
                    AppLogger.d(TAG, "Voice changed: ${data?.get("name")?.jsonPrimitive?.contentOrNull}")
                }

                "input.speech.started" -> {
                    _userSpeaking.value = true
                }

                "input.speech.stopped" -> {
                    _userSpeaking.value = false
                }

                "input.transcript.updated" -> {
                    _userTranscript.value = data?.get("text")?.jsonPrimitive?.contentOrNull ?: ""
                }

                "input.transcript.done" -> {
                    val text = data?.get("text")?.jsonPrimitive?.contentOrNull ?: ""
                    _userTranscript.value = text
                    if (text.isNotBlank()) _conversationLog.add("user" to text)
                }

                "output.transcript.updated" -> {
                    _aiTranscript.value = data?.get("text")?.jsonPrimitive?.contentOrNull ?: ""
                    _aiSpeaking.value = true
                }

                "output.transcript.done" -> {
                    val text = data?.get("text")?.jsonPrimitive?.contentOrNull ?: ""
                    _aiTranscript.value = text
                    if (text.isNotBlank()) _conversationLog.add("ai" to text)
                }

                "response.audio.started" -> {
                    _aiSpeaking.value = true
                }

                "response.audio.done" -> {
                    // 音频发完了但还在播放
                }

                "response.ended" -> {
                    _aiSpeaking.value = false
                }

                "response.interrupted" -> {
                    _aiSpeaking.value = false
                }

                "response.audio.stop" -> {
                    _aiSpeaking.value = false
                }

                "session.closed" -> {
                    AppLogger.d(TAG, "Session closed by server")
                    webSocket?.close(1000, "session closed")
                    cleanup()
                }

                "session.closing" -> {
                    AppLogger.d(TAG, "Session closing: ${data?.get("reason")?.jsonPrimitive?.contentOrNull}")
                }

                "error" -> {
                    val msg = data?.get("message")?.jsonPrimitive?.contentOrNull ?: "未知错误"
                    AppLogger.e(TAG, "Server error: $msg")
                    _error.value = msg
                }

                else -> {
                    AppLogger.d(TAG, "Unhandled event: $event")
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to parse message", e)
        }
    }

    private fun handleBinaryMessage(bytes: ByteString) {
        // 服务端下发的是 PCM 音频帧，直接写入 AudioTrack 播放
        val audioTrack = this.audioTrack ?: return
        val byteArray = bytes.toByteArray()
        audioTrack.write(byteArray, 0, byteArray.size)
    }

    // —— 麦克风录音 + 音频播放 ——

    @Suppress("MissingPermission")
    private fun startMicAndPlayback() {
        // AudioTrack（播放服务端音频）
        val minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_OUT, ENCODING)
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(ENCODING)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(CHANNEL_OUT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, FRAME_BYTES * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack?.play()

        // AudioRecord（录制麦克风）
        val recBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_IN, ENCODING)
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE,
            CHANNEL_IN,
            ENCODING,
            maxOf(recBuf, FRAME_BYTES * 4),
        )
        audioRecord?.startRecording()

        // 持续读取麦克风并发送
        micJob = scope?.launch(Dispatchers.IO) {
            val buffer = ByteArray(FRAME_BYTES)
            while (isActive && _state.value == CallState.IN_CALL) {
                val read = audioRecord?.read(buffer, 0, FRAME_BYTES) ?: -1
                if (read > 0) {
                    webSocket?.send(buffer.toByteString(0, read))
                }
            }
        }
    }

    private fun stopMic() {
        micJob?.cancel()
        micJob = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) { }
        audioRecord = null
    }

    private fun startTimer() {
        _durationSec.value = 0
        timerJob = scope?.launch {
            while (isActive) {
                delay(1000)
                _durationSec.value++
            }
        }
    }

    private fun cleanup() {
        stopMic()
        timerJob?.cancel()
        timerJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) { }
        audioTrack = null
        webSocket = null
        sessionId = null
        scope?.cancel()
        scope = null
        _state.value = CallState.IDLE
        _userSpeaking.value = false
        _aiSpeaking.value = false
    }
}