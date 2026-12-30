package com.example.a2uicoffee.ui

import android.app.Application
import androidx.a2ui.compose.runtime.A2uiMessageParser
import androidx.a2ui.compose.runtime.A2uiMessageProcessor
import androidx.a2ui.model.processor.A2uiSurfaceModel
import androidx.a2ui.model.processor.processInput
import androidx.a2ui.model.protocol.A2uiClientErrorMessage
import androidx.a2ui.model.protocol.A2uiClientEventMessage
import androidx.a2ui.model.protocol.A2uiClientToServerMessage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.a2uicoffee.a2ui.createCoffeeCatalog
import com.example.a2uicoffee.agent.AgentClient
import com.example.a2uicoffee.agent.FakeAgentClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DisplayMode {
    A2UI,
    PLAIN_TEXT,
}

enum class LogDirection {
    INCOMING,
    OUTGOING,
    ERROR,
}

data class ProtocolLogEntry(
    val id: Long,
    val direction: LogDirection,
    val title: String,
    val payload: String,
)

/**
 * Connects [AgentClient] to Jetpack Compose's snapshot-backed [A2uiMessageProcessor].
 *
 * Notice the two-way loop:
 * - Incoming JSON strings from the agent → `processor.processInput(parser, json)`
 * - Outbound user events / validation errors → `processor.outboundEvents` → [AgentClient]
 */
class CoffeeOrderViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val agentClient: AgentClient = FakeAgentClient()
    private val catalog = createCoffeeCatalog(application.applicationContext)
    private val parser = A2uiMessageParser()

    // Uses the alpha03 location: androidx.a2ui.compose.runtime.A2uiMessageProcessor
    private val processor = A2uiMessageProcessor(catalogs = listOf(catalog))

    /** Active UI surfaces rendered by `A2uiSurface`. */
    val a2uiSurfaces: StateFlow<List<A2uiSurfaceModel>> = processor.activeSurfaces

    private val _displayMode = MutableStateFlow(DisplayMode.A2UI)
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    private val _activePrompt = MutableStateFlow(FakeAgentClient.QUICK_PROMPTS.first())
    val activePrompt: StateFlow<String> = _activePrompt.asStateFlow()

    private val _plainTextReply = MutableStateFlow("")
    val plainTextReply: StateFlow<String> = _plainTextReply.asStateFlow()

    private val _protocolLogs = MutableStateFlow<List<ProtocolLogEntry>>(emptyList())
    val protocolLogs: StateFlow<List<ProtocolLogEntry>> = _protocolLogs.asStateFlow()

    private var nextLogId = 1L

    init {
        // 1. Collect & validate incoming A2UI messages off the main thread.
        viewModelScope.launch(Dispatchers.Default) {
            processor.collectMessages()
        }

        // 2. Listen for user interactions (button clicks) and validation errors.
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            processor.outboundEvents.collect(::onOutboundMessage)
        }

        // Load a default drink right away so the screen opens with a live A2UI card.
        submitPrompt(FakeAgentClient.QUICK_PROMPTS.first())
    }

    fun setDisplayMode(mode: DisplayMode) {
        _displayMode.value = mode
    }

    fun submitPrompt(prompt: String) {
        val cleaned = prompt.trim().ifEmpty { return }
        _activePrompt.value = cleaned
        _displayMode.value = DisplayMode.A2UI

        viewModelScope.launch {
            _plainTextReply.value = agentClient.getPlainTextReply(cleaned)
            val messages = agentClient.sendPrompt(cleaned)
            feedIncomingMessages(messages)
        }
    }

    fun triggerHallucinationDemo() {
        _displayMode.value = DisplayMode.A2UI
        viewModelScope.launch {
            val messages = agentClient.simulateHallucination()
            feedIncomingMessages(messages)
        }
    }

    fun clearLogs() {
        _protocolLogs.value = emptyList()
    }

    private fun onOutboundMessage(message: A2uiClientToServerMessage) {
        when (message) {
            is A2uiClientEventMessage -> appendLog(
                direction = LogDirection.OUTGOING,
                title = "Event: ${message.type}",
                payload = message.context.toString(),
            )
            is A2uiClientErrorMessage -> appendLog(
                direction = LogDirection.ERROR,
                title = "Validation Error: ${message.code}",
                payload = "${message.message} ${message.context}",
            )
        }

        viewModelScope.launch {
            val replies = agentClient.handleClientMessage(message)
            feedIncomingMessages(replies)
        }
    }

    private fun feedIncomingMessages(messages: List<String>) {
        messages.forEach { json ->
            val label = detectMessageType(json)
            appendLog(LogDirection.INCOMING, label, json)
            processor.processInput(parser, json)
        }
    }

    private fun detectMessageType(json: String): String = when {
        json.contains("\"createSurface\"") -> "createSurface"
        json.contains("\"updateComponents\"") -> "updateComponents"
        json.contains("\"updateDataModel\"") -> "updateDataModel"
        json.contains("\"deleteSurface\"") -> "deleteSurface"
        else -> "message"
    }

    private fun appendLog(direction: LogDirection, title: String, payload: String) {
        val entry = ProtocolLogEntry(
            id = nextLogId++,
            direction = direction,
            title = title,
            payload = payload,
        )
        _protocolLogs.update { current -> (listOf(entry) + current).take(20) }
    }
}
