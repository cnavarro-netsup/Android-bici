package com.example.androidbici.tts

import com.example.velocimetrognss.speed.SpeedFormatter

/**
 * Genera texto exacto para TTS según las plantillas del MVP.
 */
object TtsMessageBuilder {

    /**
     * Mensaje del tick de 15 s.
     */
    fun build15sMessage(speedKmhOrNull: Float?): String {
        if (speedKmhOrNull == null) return "Velocidad no disponible"
        return buildSpeedKmhSpeech(speedKmhOrNull) + " kilómetros por hora"
    }

    /**
     * Mensaje del tick de 60 s.
     *
     * Si no existe promedio: "Promedio no disponible".
     */
    fun build60sMessage(currentSpeedKmhOrNull: Float?, averageSpeedKmhOrNull: Float?): String {
        if (averageSpeedKmhOrNull == null) return "Promedio no disponible"
        val current = currentSpeedKmhOrNull ?: 0f

        val currentParts = SpeedFormatter.speechPartsTruncatedKmh(current)
        val avgParts = SpeedFormatter.speechPartsTruncatedKmh(averageSpeedKmhOrNull)

        return "${currentParts.integerPart} punto ${currentParts.decimalDigit} " +
            "kilómetros por hora promedio de ${avgParts.integerPart} punto ${avgParts.decimalDigit} kilómetros por hora"
    }

    private fun buildSpeedKmhSpeech(speedKmh: Float): String {
        val parts = SpeedFormatter.speechPartsTruncatedKmh(speedKmh)
        return "${parts.integerPart} punto ${parts.decimalDigit}"
    }
}
