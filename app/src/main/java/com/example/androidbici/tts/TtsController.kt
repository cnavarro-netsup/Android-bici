package com.example.androidbici.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.os.Bundle
import android.util.Log
import androidx.annotation.MainThread
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred

/**
 * Control del TextToSpeech (TTS) con regla estricta:
 * - si el TTS está hablando: los ticks de anuncio se omiten (no se acumulan).
 * - se cancela si se pierde AudioFocus o si el usuario pulsa "Detener anuncios".
 */
class TtsController(
    private val context: Context,
) {

    private val speaking = AtomicBoolean(false)
    private val readyDeferred = CompletableDeferred<Unit>()

    private val tts: TextToSpeech = TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.forLanguageTag("es-ES"))
            if (result == TextToSpeech.LANG_AVAILABLE || result == TextToSpeech.LANG_COUNTRY_AVAILABLE) {
                readyDeferred.complete(Unit)
            } else {
                readyDeferred.complete(Unit)
            }
        } else {
            readyDeferred.complete(Unit)
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {
                speaking.set(true)
            }

            override fun onDone(utteranceId: String) {
                speaking.set(false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) {
                speaking.set(false)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                speaking.set(false)
            }
        })
    }

    val isSpeaking: Boolean
        get() = speaking.get()

    /**
     * Espera a que el TTS esté inicializado (o al menos el listener completado).
     */
    suspend fun awaitReady() {
        readyDeferred.await()
    }

    /**
     * Intenta hablar. Si el TTS está hablando o no está listo, devuelve false.
     */
    fun trySpeak(text: String, utteranceId: String = UUID.randomUUID().toString()): Boolean {
        if (text.isBlank()) return false
        if (isSpeaking) return false
        if (!readyDeferred.isCompleted) return false

        speaking.set(true)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        return true
    }

    /**
     * Detiene el TTS en curso y cancela cualquier habla.
     */
    fun stop() {
        speaking.set(false)
        try {
            tts.stop()
        } catch (_: Exception) {
            // No-op: nos interesa asegurar el "stop".
        }
    }

    fun shutdown() {
        try {
            tts.shutdown()
        } catch (_: Exception) {
            // No-op
        }
    }
}
