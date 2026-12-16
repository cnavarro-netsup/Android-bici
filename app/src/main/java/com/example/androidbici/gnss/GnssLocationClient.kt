package com.example.androidbici.gnss

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock

/**
 * Cliente GNSS basado en LocationManager.GPS_PROVIDER.
 *
 * Publica la última velocidad válida (si Location.speed está disponible).
 */
class GnssLocationClient(
    private val locationManager: LocationManager,
) {

    private var listener: LocationListener? = null

    /**
     * Última velocidad válida en m/s.
     * Nota: se actualiza en onLocationChanged.
     */
    @Volatile
    private var latestSpeedMps: Float? = null

    fun isGpsEnabled(): Boolean =
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        stopLocationUpdates()

        val newListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                latestSpeedMps = location.speed.takeIf { isValidSpeedMps(it) }
            }

            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        listener = newListener
        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            1000L,
            0f,
            newListener,
            Looper.getMainLooper()
        )
    }

    fun stopLocationUpdates() {
        listener?.let(locationManager::removeUpdates)
        listener = null
    }

    /**
     * @return velocidad válida actual en km/h, o null si no hay dato válido.
     */
    fun getLatestValidSpeedKmhOrNull(speedMpsToKmh: (Float) -> Float): Float? {
        val mps = latestSpeedMps ?: return null
        return speedMpsToKmh(mps)
    }

    private fun isValidSpeedMps(speedMps: Float): Boolean {
        if (!speedMps.isFinite()) return false
        if (speedMps < 0f) return false
        return true
    }
}
