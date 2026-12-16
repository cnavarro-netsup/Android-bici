package com.example.velocimetrognss.speed

data class SpeedometerUiState(
    val speedKmh: Float? = null,
    val status: SpeedometerStatus = SpeedometerStatus.WaitingForPermission
)

enum class SpeedometerStatus {
    WaitingForPermission,
    PermissionDenied,
    GpsDisabled,
    WaitingForGnssSignal,
    NoSpeedData,
    GnssActive
}
