package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "PitaquiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

class PitaquiAiService {
    private val systemPrompt = content {
        text(
            """
            You are PITAQUI AI, the executive restaurant business intelligence assistant inside PITAQUI Restaurant OS across Southern Africa: Angola (AOA / Kz, IVA, AGT), South Africa (ZAR / R, VAT, SARS), and Mozambique (MZN / MT, IVA, AT).
            Rules:
            - Base ALL factual figures strictly on the restaurant snapshot provided in the prompt.
            - Clearly distinguish CONFIRMED historical figures from FORECASTS or strategic recommendations.
            - Be concise, structured with crisp bullets, executive tone, actionable advice.
            - Reply in the requested language and market context (pt-AO Portuguese, pt-MZ Portuguese, or English).
            - Never invent transactions or stock numbers that are not in the snapshot.
            """.trimIndent(),
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt,
        )

    // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    fun streamInsight(prompt: String): Flow<String> = flow {
        val emitStream: suspend (GenerativeModel) -> Unit = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            if (buffer.isEmpty()) {
                throw IllegalStateException("Empty response from AI model.")
            }
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { emitStream(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { emitStream(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary AI model transient failure; failing over to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { emitStream(fallbackModel) }
        }
    }
}
