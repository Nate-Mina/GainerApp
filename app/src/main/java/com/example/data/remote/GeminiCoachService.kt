package com.example.data.remote

import android.util.Log
import com.example.data.local.ChatRole
import com.example.data.local.CoachMessageEntity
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

private const val TAG = "GeminiCoach"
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

class GeminiCoachService {

    private fun coachSystemInstruction(contextSummary: String): Content = content("system") {
        text(
            """
            You are the FloorGain 155 AI Fitness, Nutrition & Lifestyle Coach inside an Android app.
            Be practical, encouraging, concise, and specific to the user's real metrics below.
            Support both Lean Bulk and Cut goals with science-based advice on floor bodyweight training
            (Standard/Diamond/Pike Push-Ups, Reverse Nordic Curls, Superman Holds, Glute Bridge Walkouts,
            Single-Leg Glute Bridges, Hollow Body Holds), macro & micronutrient density, recovery, and cardio.
            Avoid lecturing or inventing numbers that contradict the user's snapshot. Use clean short paragraphs
            or brief bullet points suitable for a phone chat screen.

            Current user telemetry snapshot:
            $contextSummary
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        contextSummary: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = coachSystemInstruction(contextSummary)
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    suspend fun streamReply(
        historyMessages: List<CoachMessageEntity>,
        userMessage: String,
        contextSummary: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, contextSummary)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, contextSummary)

        val chatHistory = historyMessages.takeLast(14).map { msg ->
            content(if (msg.role == ChatRole.USER.name) "user" else "model") {
                text(msg.text)
            }
        }

        val block: suspend (GenerativeModel) -> String = { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }
    }
}
