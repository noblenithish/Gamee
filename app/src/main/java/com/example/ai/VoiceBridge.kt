package com.example.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class VoiceBridge(
    context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onVoiceError: (String) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeListening = false
    private var utteranceCounter = 0

    init {
        mainHandler.post { initTts() }
    }

    private fun initTts() {
        tts = TextToSpeech(appCtx) { code ->
            if (code == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                engine.language = Locale.US
                engine.setSpeechRate(0.98f)
                engine.setPitch(1.06f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged(true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged(false) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { onSpeakingChanged(false) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post { onSpeakingChanged(false) }
                    }
                })
                ttsReady = true
            } else {
                Log.w("VoiceBridge", "TTS engine init failed with status=$code")
            }
        }
    }

    fun isSpeechRecognitionSupported(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appCtx)

    fun startHoldToTalk() {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(appCtx)) {
                onListeningChanged(false)
                onVoiceError("Voice recognition service unavailable on this device. Tap the chat icon to type to Maya.")
                return@post
            }
            if (activeListening) return@post
            ensureRecognizer()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            try {
                activeListening = true
                onListeningChanged(true)
                recognizer?.startListening(intent)
            } catch (ex: Exception) {
                activeListening = false
                onListeningChanged(false)
                onVoiceError("Could not start microphone: ${ex.message ?: "unknown error"}")
            }
        }
    }

    fun stopHoldToTalk() {
        mainHandler.post {
            if (!activeListening) return@post
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
                activeListening = false
                onListeningChanged(false)
            }
        }
    }

    fun speak(message: String, pitch: Float = 1.06f, rate: Float = 0.98f) {
        val text = message.trim()
        if (text.isEmpty()) return
        mainHandler.post {
            val engine = tts
            if (!ttsReady || engine == null) return@post
            utteranceCounter += 1
            engine.setPitch(pitch)
            engine.setSpeechRate(rate)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "maya_$utteranceCounter")
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            try {
                tts?.stop()
            } catch (_: Exception) {
            }
            onSpeakingChanged(false)
        }
    }

    fun release() {
        mainHandler.post {
            activeListening = false
            try {
                recognizer?.destroy()
            } catch (_: Exception) {
            }
            recognizer = null
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = null
            ttsReady = false
        }
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(appCtx).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    activeListening = false
                    onListeningChanged(false)
                }

                override fun onError(error: Int) {
                    activeListening = false
                    onListeningChanged(false)
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio capture error—check device microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for speech recognition."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that—hold the mic and speak clearly, or type to Maya."
                        else -> "Voice input paused (code $error). Try again or tap chat."
                    }
                    onVoiceError(msg)
                }

                override fun onResults(results: Bundle?) {
                    activeListening = false
                    onListeningChanged(false)
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotEmpty()) {
                        onFinalTranscript(spoken)
                    } else {
                        onVoiceError("Didn't catch any words—try holding the mic a moment longer.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartialTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }
}
