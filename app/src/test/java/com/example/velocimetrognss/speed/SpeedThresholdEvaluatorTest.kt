package com.example.velocimetrognss.speed

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedThresholdEvaluatorTest {
    private val allGreen = SpeedThresholdState(false, false, false)
    private val overForty = SpeedThresholdState(true, false, false)
    private val overSixty = SpeedThresholdState(true, true, false)
    private val overOneTwenty = SpeedThresholdState(true, true, true)

    @Test fun nullSpeedKeepsAllIndicatorsGreen() {
        assertEquals(allGreen, SpeedThresholdEvaluator.evaluate(null))
    }

    @Test fun zeroKeepsAllIndicatorsGreen() {
        assertEquals(allGreen, SpeedThresholdEvaluator.evaluate(0.0f))
    }

    @Test fun exactlyFortyKeepsAllIndicatorsGreen() {
        assertEquals(allGreen, SpeedThresholdEvaluator.evaluate(40.0f))
    }

    @Test fun justAboveFortyTurnsOnlyFortyRed() {
        assertEquals(overForty, SpeedThresholdEvaluator.evaluate(40.1f))
    }

    @Test fun exactlySixtyTurnsOnlyFortyRed() {
        assertEquals(overForty, SpeedThresholdEvaluator.evaluate(60.0f))
    }

    @Test fun justAboveSixtyTurnsFortyAndSixtyRed() {
        assertEquals(overSixty, SpeedThresholdEvaluator.evaluate(60.1f))
    }

    @Test fun exactlyOneTwentyKeepsOneTwentyGreen() {
        assertEquals(overSixty, SpeedThresholdEvaluator.evaluate(120.0f))
    }

    @Test fun justAboveOneTwentyTurnsAllIndicatorsRed() {
        assertEquals(overOneTwenty, SpeedThresholdEvaluator.evaluate(120.1f))
    }

    @Test fun descendingValuesRecalculateEveryIndicator() {
        assertEquals(overOneTwenty, SpeedThresholdEvaluator.evaluate(121.0f))
        assertEquals(overSixty, SpeedThresholdEvaluator.evaluate(120.0f))
        assertEquals(overForty, SpeedThresholdEvaluator.evaluate(60.0f))
        assertEquals(allGreen, SpeedThresholdEvaluator.evaluate(40.0f))
    }

    @Test fun invalidValuesKeepAllIndicatorsGreen() {
        listOf(-1.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach {
            assertEquals(allGreen, SpeedThresholdEvaluator.evaluate(it))
        }
    }
}
