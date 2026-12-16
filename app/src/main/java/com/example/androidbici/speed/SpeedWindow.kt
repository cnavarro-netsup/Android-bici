package com.example.androidbici.speed

/**
 * Ventana temporal para calcular promedio de velocidad sobre los últimos 60 s.
 *
 * - Solo se incluyen muestras "válidas" cuando se invoca [addSample].
 * - El promedio considera muestras cuyo timestamp cae en (t-60s, t].
 */
class SpeedWindow(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
) {

    private val samples = ArrayList<SpeedSample>()

    /**
     * Muestra de velocidad (ya convertida a km/h).
     *
     * @property timestampMs timestamp base del scheduler (SystemClock.elapsedRealtime()).
     */
    data class SpeedSample(
        val timestampMs: Long,
        val speedKmh: Float,
    )

    /** Estado de la última muestra válida añadida. */
    private var lastAddedSample: SpeedSample? = null

    fun addSample(timestampMs: Long, speedKmh: Float) {
        val sample = SpeedSample(timestampMs = timestampMs, speedKmh = speedKmh)
        samples.add(sample)
        lastAddedSample = sample
        prune(timestampMs)
    }

    /**
     * Devuelve el promedio de muestras válidas en (nowMs-windowMs, nowMs].
     *
     * @return null si no hay muestras válidas en la ventana.
     */
    fun average(nowMs: Long): Float? {
        prune(nowMs)
        if (samples.isEmpty()) return null
        val sum = samples.sumOf { it.speedKmh.toDouble() }
        return (sum / samples.size.toDouble()).toFloat()
    }

    /**
     * Devuelve la última velocidad válida conocida (timestamp <= nowMs).
     */
    fun latestSpeedKmh(nowMs: Long): Float? =
        lastAddedSample?.takeIf { it.timestampMs <= nowMs }?.speedKmh

    private fun prune(nowMs: Long) {
        val earliestExclusive = nowMs - windowMs
        // Mantener solo (nowMs-windowMs, nowMs]
        val idx = samples.indexOfFirst { it.timestampMs > earliestExclusive }
        if (idx == -1) {
            samples.clear()
            return
        }
        if (idx > 0) {
            samples.subList(0, idx).clear()
        }
        // En caso de timestamp fuera del futuro, también prunear.
        while (samples.isNotEmpty() && samples.last().timestampMs > nowMs) {
            samples.removeAt(samples.lastIndex)
        }
    }

    companion object {
        const val DEFAULT_WINDOW_MS: Long = 60_000L
    }
}
