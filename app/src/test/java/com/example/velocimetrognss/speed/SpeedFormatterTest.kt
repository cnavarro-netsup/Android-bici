package com.example.velocimetrognss.speed

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedFormatterTest {

    @Test
    fun metersPerSecondToKmh_convertsWithFactor36_andClampsNegative() {
        assertEquals(36.0f, SpeedFormatter.metersPerSecondToKmh(10.0f), 0.001f)
        assertEquals(0.0f, SpeedFormatter.metersPerSecondToKmh(-1.0f), 0.001f)
    }

    @Test
    fun formatKmh_truncatesTo1Decimal_notRounding() {
        // 99.99 -> trunc to 99.9
        assertEquals("99.9", SpeedFormatter.formatKmh(99.99f))

        // 0.19 -> trunc to 0.1
        assertEquals("0.1", SpeedFormatter.formatKmh(0.19f))

        // 36.14 -> trunc to 36.1
        assertEquals("36.1", SpeedFormatter.formatKmh(36.14f))
    }

    @Test
    fun speechPartsTruncatedKmh_splitsIntegerAndDecimalDigit() {
        val parts = SpeedFormatter.speechPartsTruncatedKmh(12.39f) // trunc -> 12.3
        assertEquals(12, parts.integerPart)
        assertEquals(3, parts.decimalDigit)
    }
}
