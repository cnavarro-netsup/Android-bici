package com.example.velocimetrognss.speed

data class SpeedThresholdState(
    val over40: Boolean,
    val over60: Boolean,
    val over120: Boolean
)

object SpeedThresholdEvaluator {
    fun evaluate(speedKmh: Float?): SpeedThresholdState {
        val validSpeed = speedKmh?.takeIf { it.isFinite() && it >= 0f }
        return SpeedThresholdState(
            over40 = validSpeed != null && validSpeed > 40f,
            over60 = validSpeed != null && validSpeed > 60f,
            over120 = validSpeed != null && validSpeed > 120f
        )
    }
}
