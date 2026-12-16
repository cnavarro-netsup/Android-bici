package com.example.velocimetrognss.location

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager

class GnssLocationClient(private val locationManager: LocationManager) {
    private var listener: LocationListener? = null

    fun isGpsEnabled(): Boolean =
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

    @SuppressLint("MissingPermission")
    fun startLocationUpdates(onLocation: (Location) -> Unit) {
        stopLocationUpdates()
        val newListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onLocation(location)
            }
        }
        listener = newListener
        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            1000L,
            0f,
            newListener
        )
    }

    fun stopLocationUpdates() {
        listener?.let(locationManager::removeUpdates)
        listener = null
    }
}
