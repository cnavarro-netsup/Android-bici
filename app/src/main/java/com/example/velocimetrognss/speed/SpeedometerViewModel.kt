package com.example.velocimetrognss.speed

import android.location.Location
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpeedometerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SpeedometerUiState())
    val uiState: StateFlow<SpeedometerUiState> = _uiState.asStateFlow()

    fun onPermissionGranted() {
        _uiState.value = SpeedometerUiState(status = SpeedometerStatus.WaitingForGnssSignal)
    }

    fun onPermissionDenied() {
        _uiState.value = SpeedometerUiState(status = SpeedometerStatus.PermissionDenied)
    }

    fun onGpsDisabled() {
        _uiState.value = SpeedometerUiState(status = SpeedometerStatus.GpsDisabled)
    }

    fun onWaitingForSignal() {
        _uiState.value = _uiState.value.copy(
            speedKmh = null,
            status = SpeedometerStatus.WaitingForGnssSignal
        )
    }

    fun onLocationReceived(location: Location) {
        if (!location.hasSpeed()) {
            onSpeedUnavailable()
        } else {
            onSpeedReceived(location.speed)
        }
    }

    fun onSpeedUnavailable() {
        _uiState.value = _uiState.value.copy(
            speedKmh = null,
            status = SpeedometerStatus.NoSpeedData
        )
    }

    fun onSpeedReceived(speedMps: Float) {
        _uiState.value = SpeedometerUiState(
            speedKmh = SpeedFormatter.metersPerSecondToKmh(speedMps),
            status = SpeedometerStatus.GnssActive
        )
    }
}
