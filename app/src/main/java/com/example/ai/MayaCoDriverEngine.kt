package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

data class MayaRoadContext(
    val biomeName: String,
    val mile: Float,
    val totalMiles: Float,
    val speedMph: Int,
    val fuelPercent: Int,
    val vehicleConditionPercent: Int,
    val tyrePercent: Int,
    val weatherName: String,
    val timeLabel: String,
    val gearLabel: String,
    val radioStationName: String,
    val nextLandmarkLabel: String,
    val unlockedChaptersCount: Int,
    val totalChaptersCount: Int
)

data class MayaTurn(
    val id: Long,
    val isFromPlayer: Boolean,
    val text: String,
    val mileStamp: Float
)

/**
 * Voice-ready AI co-driver powered by Firebase AI Logic.
 * Models are lazily constructed so App Check initializes first in MainActivity.onCreate().
 */
class MayaCoDriverEngine {

    companion object {
        private const val TAG = "MayaCoDriver"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_HISTORY_TURNS = 10
    }

    private val systemPrompt = content {
        text(
            "You are Maya, riding shotgun beside Adrian in his father's vintage camper RV " +
                "during a peaceful 120-mile road trip from Pinewood Valley to Homeward Hollow. " +
                "Speak like a warm, observant, grounded road-trip friend. " +
                "Keep replies short and natural for voice playback (1 to 3 sentences, max 45 words). " +
                "Use plain spoken text only with no markdown, asterisks, emojis, or lists. " +
                "Reference the live telemetry when helpful (fuel, weather, mile marker, upcoming stops, or diary entries)."
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.78f
                maxOutputTokens = 160
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.75f
                maxOutputTokens = 160
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val chatHistory = mutableListOf<Content>()

    fun clearHistory() {
        chatHistory.clear()
    }

    suspend fun askMayaStreaming(
        playerQuestion: String,
        context: MayaRoadContext,
        onPartialText: (String) -> Unit
    ): String {
        val question = playerQuestion.trim()
        require(question.isNotEmpty()) { "Please say or type a question for Maya." }

        val prompt = buildString {
            append("[RV Telemetry: ")
            append("Region=${context.biomeName}, ")
            append("Mile=${"%.1f".format(context.mile)}/${context.totalMiles.toInt()}, ")
            append("Speed=${context.speedMph}mph (${context.gearLabel}), ")
            append("Fuel=${context.fuelPercent}%, ")
            append("Condition=${context.vehicleConditionPercent}%, ")
            append("Tyres=${context.tyrePercent}%, ")
            append("Weather=${context.weatherName}, ")
            append("Time=${context.timeLabel}, ")
            append("Radio=${context.radioStationName}, ")
            append("NextStop=${context.nextLandmarkLabel}, ")
            append("Diary=${context.unlockedChaptersCount}/${context.totalChaptersCount}] ")
            append("Driver says: ")
            append(question)
        }

        val snapshot = chatHistory.toList()
        val rawReply = try {
            streamFromModel(primaryModel, PRIMARY_TIMEOUT_MS, snapshot, prompt, onPartialText)
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            Log.w(TAG, "$PRIMARY_MODEL timed out; switching to $FALLBACK_MODEL")
            onPartialText("")
            streamFromModel(fallbackModel, FALLBACK_TIMEOUT_MS, snapshot, prompt, onPartialText)
        } catch (e: Exception) {
            if (isTransient(e)) {
                Log.w(TAG, "$PRIMARY_MODEL transient failure (${e.message}); switching to $FALLBACK_MODEL")
                onPartialText("")
                streamFromModel(fallbackModel, FALLBACK_TIMEOUT_MS, snapshot, prompt, onPartialText)
            } else {
                Log.e(TAG, "Maya AI error: ${e.message}", e)
                throw e
            }
        }

        val clean = cleanForVoice(rawReply)
        if (clean.isNotEmpty()) {
            chatHistory.add(content(role = "user") { text(question) })
            chatHistory.add(content(role = "model") { text(clean) })
            while (chatHistory.size > MAX_HISTORY_TURNS * 2) {
                chatHistory.removeAt(0)
            }
        }
        return clean
    }

    private suspend fun streamFromModel(
        model: GenerativeModel,
        timeoutMs: Long,
        history: List<Content>,
        prompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val sb = StringBuilder()
        withTimeout(timeoutMs) {
            val session = model.startChat(history = history)
            session.sendMessageStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    sb.append(text)
                    onPartialText(cleanForVoice(sb.toString()))
                }
            }
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("Maya did not return a reply.")
        }
        return result
    }

    private fun isTransient(t: Throwable): Boolean {
        if (t is TimeoutCancellationException ||
            t is ServerException ||
            t is QuotaExceededException
        ) {
            return true
        }
        if (t is FirebaseAIException) {
            val m = t.message.orEmpty().lowercase()
            return m.contains("429") || m.contains("500") || m.contains("503") ||
                m.contains("unavailable") || m.contains("timeout") || m.contains("deadline")
        }
        return false
    }

    private fun cleanForVoice(raw: String): String =
        raw.replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .replace(Regex("\\s+"), " ")
            .trim()
}
