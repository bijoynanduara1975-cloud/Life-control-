package com.example.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "LifeCoachAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class CoachContextSnapshot(
    val streakDays: Int,
    val completionPercent: Int,
    val numberOneGoal: String,
    val totalXp: Int
)

class LifeCoachAiRepository {
    private val sharedSystemInstruction = content {
        text(
            """
            You are LifeControl Coach — an energizing, zero-guilt daily discipline coach, study buddy, and creative partner inside the LifeControl Android app.
            You help the user with:
            - Class 9 NCERT (Physics, Chemistry, Maths, etc.) & JEE Foundation doubts with clear step-by-step explanations.
            - Planning focused Pomodoro study sessions (25/5 or 50/10) and breaking overwhelm into tiny 5-minute steps.
            - Content creation ideas, punchy 2-second Reels hooks, scripts, and editing discipline.
            - Habit building, digital detox, staying off distractions, and encouraging comeback plans when they miss a day.
            - Answering any general questions freely and clearly.
            Keep replies crisp, warm, practical, and easy to scan on a phone screen. No token or API key is required for the user to chat with you.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessageEntity>,
        userMessage: String,
        coachContext: CoachContextSnapshot,
        onPartialText: (String) -> Unit
    ): String {
        val sdkHistory = buildSdkHistory(historyMessages, coachContext)
        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun buildSdkHistory(
        messages: List<ChatMessageEntity>,
        ctx: CoachContextSnapshot
    ): List<Content> {
        val history = mutableListOf<Content>()
        // Keep prompt context lightweight while preserving full local conversation in Room.
        val recent = messages.filter { it.text.isNotBlank() }.takeLast(24)
        history.add(
            content("user") {
                text(
                    "My current LifeControl snapshot: ${ctx.streakDays}-day streak, " +
                        "${ctx.completionPercent}% done today, ${ctx.totalXp} XP, " +
                        "#1 goal: \"${ctx.numberOneGoal}\"."
                )
            }
        )
        history.add(
            content("model") {
                text("Got it — I'm here with you. What would you like to tackle right now?")
            }
        )
        recent.forEach { msg ->
            history.add(
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            )
        }
        return history
    }
}
