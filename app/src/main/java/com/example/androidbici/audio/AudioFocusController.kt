package com.example.androidbici.audio

import android.content.Context
import android.media.AudioManager
import android.media.AudioManager.OnAudioFocusChangeListener

/**
 * Control de AudioFocus para que el TTS sea "cortable".
 *
 * Requisitos:
 * - Solicitar focus transitorio.
 * - En AUDIOFOCUS_LOSS: parar TTS (cortable).
 */
class AudioFocusController(
    private val context: Context,
) {

    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var focusChangeListener: OnAudioFocusChangeListener? = null

    /**
     * Solicita audio focus. Devuelve true si se obtiene.
     */
    fun requestFocus(onLoss: () -> Unit): Boolean {
        val listener = OnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS) {
                onLoss()
            }
        }

        focusChangeListener = listener

        // Para mantener compatibilidad de firmas de API.
        return audioManager.requestAudioFocus(
            listener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun abandonFocus() {
        focusChangeListener?.let { listener ->
            audioManager.abandonAudioFocus(listener)
        }
        focusChangeListener = null
    }
}
