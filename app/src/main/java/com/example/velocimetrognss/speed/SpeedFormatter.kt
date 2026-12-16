package com.example.velocimetrognss.speed

import java.util.Locale
import kotlin.math.floor

/**
 * Conversión y formateo de velocidad para el anuncio por voz.
 *
 * Requisitos:
 * - m/s → km/h (factor 3.6)
 * - 1 decimal **truncado** (no redondeo clásico)
 * - valores negativos clamp a 0
 */
object SpeedFormatter {

    /** Convierte metros por segundo a km/h, clamped a 0 para robustez. */
    fun metersPerSecondToKmh(speedMps: Float): Float =
        speedMps.coerceAtLeast(0f) * 3.6f

    /**
     * Devuelve la velocidad km/h con 1 decimal truncado (no redondeo).
     * Para velocidades no negativas: floor(x * 10) / 10.
     */
    fun truncateKmhTo1Decimal(speedKmh: Float): Float {
        val nonNegative = speedKmh.coerceAtLeast(0f)
        val scaled = floor(nonNegative.toDouble() * 10.0).toDouble()
        return (scaled / 10.0).toFloat()
    }

    /** Partes para las plantillas TTS: entero y dígito decimal (0-9). */
    data class SpeechParts(val integerPart: Int, val decimalDigit: Int)

    /**
     * Obtiene las partes truncadas para mensajes tipo "{V} punto {D}".
     */
    fun speechPartsTruncatedKmh(speedKmh: Float): SpeechParts {
        val nonNegative = speedKmh.coerceAtLeast(0f)
        val scaled = floor(nonNegative.toDouble() * 10.0).toLong() // entero de x*10
        val integerPart = (scaled / 10L).toInt()
        val decimalDigit = (scaled % 10L).toInt()
        return SpeechParts(integerPart = integerPart, decimalDigit = decimalDigit)
    }

    /**
     * Formatea km/h con 1 decimal truncado usando Locale.US.
     * (Se conserva la firma original para compatibilidad.)
     */
    fun formatKmh(speedKmh: Float): String = {
        val truncated = truncateKmhTo1Decimal(speedKmh)
        String.format(Locale.US, "%.1f", truncated)
    }()
}
