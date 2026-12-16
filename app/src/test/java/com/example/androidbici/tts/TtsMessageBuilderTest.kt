package com.example.androidbici.tts

import org.junit.Assert.assertEquals
import org.junit.Test

class TtsMessageBuilderTest {

    @Test fun build15sMessage_whenSpeedNull_returnsVelocidadNoDisponible() {
        assertEquals("Velocidad no disponible", TtsMessageBuilder.build15sMessage(null))
    }

    @Test fun build15sMessage_formatsTruncatedTo1Decimal_usingPuntoTemplate() {
        // 12.39 -> trunc to 12.3
        assertEquals(
            "12 punto 3 kilómetros por hora",
            TtsMessageBuilder.build15sMessage(12.39f)
        )
    }

    @Test fun build60sMessage_whenAverageNull_returnsPromedioNoDisponibleOnly() {
        assertEquals(
            "Promedio no disponible",
            TtsMessageBuilder.build60sMessage(currentSpeedKmhOrNull = 12.3f, averageSpeedKmhOrNull = null)
        )
    }

    @Test fun build60sMessage_formatsExactTemplate_withTruncatedParts() {
        // current: 12.39 -> 12.3 ; average: 10.99 -> 10.9
        val text = TtsMessageBuilder.build60sMessage(
            currentSpeedKmhOrNull = 12.39f,
            averageSpeedKmhOrNull = 10.99f
        )
        assertEquals(
            "12 punto 3 kilómetros por hora promedio de 10 punto 9 kilómetros por hora",
            text
        )
    }

    @Test fun build60sMessage_includesZeros() {
        val text = TtsMessageBuilder.build60sMessage(
            currentSpeedKmhOrNull = 0.0f,
            averageSpeedKmhOrNull = 0.0f
        )
        assertEquals(
            "0 punto 0 kilómetros por hora promedio de 0 punto 0 kilómetros por hora",
            text
        )
    }
}
