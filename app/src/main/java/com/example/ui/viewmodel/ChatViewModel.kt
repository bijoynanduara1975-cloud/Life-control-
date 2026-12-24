package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeControlApp
import com.example.ai.CoachContextSnapshot
import com.example.ai.LifeCoachAiRepository
import com.example.data.local.ChatMessageEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"

sealed interface ChatStatus {
    data object Idle : ChatStatus
    data object Loading : ChatStatus
    data class Streaming(val partialText: String) : ChatStatus
    data class Error(val message: String, val lastPrompt: String) : ChatStatus
}

data class ChatUiState(
    val messages: List<ChatMessageEntity> = emptyList(),
    val status: ChatStatus = ChatStatus.Idle
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LifeControlApp
    private val repository = app.repository
    private val aiRepository = LifeCoachAiRepository()

    private val statusFlow = MutableStateFlow<ChatStatus>(ChatStatus.Idle)

    val uiState: StateFlow<ChatUiState> = combine(
        repository.observeChatMessages(),
        statusFlow
    ) { messages, status ->
        ChatUiState(messages = messages, status = status)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ChatUiState()
    )

    fun sendMessage(rawText: String, contextSnapshot: CoachContextSnapshot) {
        val text = rawText.trim()
        if (text.isEmpty() || statusFlow.value is ChatStatus.Loading || statusFlow.value is ChatStatus.Streaming) {
            return
        }

        val priorHistory = uiState.value.messages
        viewModelScope.launch {
            statusFlow.value = ChatStatus.Loading
            repository.saveChatMessage(isUser = true, text = text)
            try {
                val reply = aiRepository.streamReply(
                    historyMessages = priorHistory,
                    userMessage = text,
                    coachContext = contextSnapshot,
                    onPartialText = { partial ->
                        statusFlow.update { ChatStatus.Streaming(partial) }
                    }
                )
                if (reply.isNotBlank()) {
                    repository.saveChatMessage(isUser = false, text = reply)
                    statusFlow.value = ChatStatus.Idle
                } else {
                    statusFlow.value = ChatStatus.Error(
                        message = "Coach returned an empty reply. Please try again.",
                        lastPrompt = text
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat reply timed out after fallback attempt", e)
                statusFlow.value = ChatStatus.Error(
                    message = "Response timed out. Please tap Retry.",
                    lastPrompt = text
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                statusFlow.value = ChatStatus.Error(
                    message = formatChatError(e),
                    lastPrompt = text
                )
            }
        }
    }

    fun retryLast(contextSnapshot: CoachContextSnapshot) {
        val err = statusFlow.value as? ChatStatus.Error ?: return
        val prompt = err.lastPrompt
        viewModelScope.launch {
            statusFlow.value = ChatStatus.Loading
            val historyWithoutDuplicate = uiState.value.messages.dropLastWhile { it.isUser && it.text == prompt }
            try {
                val reply = aiRepository.streamReply(
                    historyMessages = historyWithoutDuplicate,
                    userMessage = prompt,
                    coachContext = contextSnapshot,
                    onPartialText = { partial ->
                        statusFlow.update { ChatStatus.Streaming(partial) }
                    }
                )
                if (reply.isNotBlank()) {
                    repository.saveChatMessage(isUser = false, text = reply)
                    statusFlow.value = ChatStatus.Idle
                } else {
                    statusFlow.value = ChatStatus.Error("Empty response received. Please try again.", prompt)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Retry timed out", e)
                statusFlow.value = ChatStatus.Error("Response timed out. Please try again.", prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Retry failed", e)
                statusFlow.value = ChatStatus.Error(
                    message = formatChatError(e),
                    lastPrompt = prompt
                )
            }
        }
    }

    private fun formatChatError(e: Exception): String {
        val raw = e.localizedMessage ?: "Couldn't reach the coach right now."
        return when {
            raw.contains("app check", ignoreCase = true) ->
                "$raw — Install the latest updated build (Google Play Services required for standalone APKs), or restart from the preview launcher, then tap Retry."
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ->
                "Check your internet connection and tap Retry. ($raw)"
            else -> raw
        }
    }

    fun dismissError() {
        if (statusFlow.value is ChatStatus.Error) {
            statusFlow.value = ChatStatus.Idle
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatMessages()
            statusFlow.value = ChatStatus.Idle
        }
    }
}
