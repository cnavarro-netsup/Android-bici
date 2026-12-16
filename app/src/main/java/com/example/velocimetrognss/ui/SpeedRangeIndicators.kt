package com.example.velocimetrognss.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.velocimetrognss.speed.SpeedThresholdState

private val IndicatorGreen = Color(0xFF008000)
private val IndicatorRed = Color(0xFFD50000)

@Composable
fun SpeedRangeIndicators(
    thresholdState: SpeedThresholdState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpeedRangeCircle(label = "40Km", thresholdExceeded = thresholdState.over40)
        SpeedRangeCircle(label = "60Km", thresholdExceeded = thresholdState.over60)
        SpeedRangeCircle(label = "120Km", thresholdExceeded = thresholdState.over120)
    }
}

@Composable
private fun SpeedRangeCircle(
    label: String,
    thresholdExceeded: Boolean
) {
    val colorName = if (thresholdExceeded) "rojo" else "verde"
    val thresholdState = if (thresholdExceeded) "umbral superado" else "umbral no superado"
    val fillColor = if (thresholdExceeded) IndicatorRed else IndicatorGreen

    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(fillColor)
            .semantics {
                contentDescription = "$label: $colorName, $thresholdState"
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
