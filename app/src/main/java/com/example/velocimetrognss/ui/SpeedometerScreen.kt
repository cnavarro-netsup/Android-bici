package com.example.velocimetrognss.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.velocimetrognss.speed.SpeedFormatter
import com.example.velocimetrognss.speed.SpeedThresholdEvaluator
import com.example.velocimetrognss.speed.SpeedometerStatus
import com.example.velocimetrognss.speed.SpeedometerUiState

@Composable
fun SpeedometerScreen(uiState: SpeedometerUiState) {
    val speedText = uiState.speedKmh?.let(SpeedFormatter::formatKmh) ?: "--"
    val thresholdState = SpeedThresholdEvaluator.evaluate(uiState.speedKmh)
    val statusText = when (uiState.status) {
        SpeedometerStatus.WaitingForPermission -> "Esperando permiso de ubicación"
        SpeedometerStatus.PermissionDenied -> "Permiso de ubicación denegado"
        SpeedometerStatus.GpsDisabled -> "GNSS/GPS desactivado"
        SpeedometerStatus.WaitingForGnssSignal -> "Esperando señal GNSS"
        SpeedometerStatus.NoSpeedData -> "Sin dato de velocidad todavía"
        SpeedometerStatus.GnssActive -> "Señal GNSS activa"
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = speedText,
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold
        )
        Text(text = "km/h", color = Color.White, fontSize = 32.sp)
        Spacer(modifier = Modifier.height(24.dp))
        SpeedRangeIndicators(thresholdState = thresholdState)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = statusText,
            color = Color(0xFFB0BEC5),
            fontSize = 18.sp,
            modifier = Modifier
        )
    }
}
