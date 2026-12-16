package com.example.androidbici.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.androidbici.audio.AudioFocusController
import com.example.androidbici.gnss.GnssLocationClient
import com.example.androidbici.tts.TtsController
import com.example.androidbici.tts.TtsMessageBuilder
import com.example.androidbici.speed.SpeedWindow
import com.example.velocimetrognss.speed.SpeedFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * ForegroundService que ejecuta el scheduler 5 s / 15 s / 60 s.
 */
class SpeedAnnounceService : Service() {

    private var schedulerJob: Job? = null

    private val running = AtomicBoolean(false)

    private lateinit var gnssLocationClient: GnssLocationClient
    private var speedWindow = SpeedWindow(windowMs = SpeedWindow.DEFAULT_WINDOW_MS)

    private lateinit var ttsController: TtsController
    private lateinit var audioFocusController: AudioFocusController

    private val ttsEnabled = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()

        gnssLocationClient = GnssLocationClient(
            getSystemService(Context.LOCATION_SERVICE) as LocationManager
        )
        audioFocusController = AudioFocusController(this)
        ttsController = TtsController(this)

        createNotificationChannelIfNeeded()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCycle()
            ACTION_STOP -> stopCycle()
            else -> Unit
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startCycle() {
        if (running.getAndSet(true)) {
            // Re-enable: si ya estaba corriendo, reintentar audio focus.
            if (!ttsEnabled.get()) {
                requestAudioFocusOrDisableTts()
            }
            return
        }

        val notification = buildForegroundNotification()
        startForeground(NOTIFICATION_ID, notification)

        requestAudioFocusOrDisableTts()

        // Reset de ventana para un nuevo ciclo.
        speedWindow = SpeedWindow(windowMs = SpeedWindow.DEFAULT_WINDOW_MS)

        // Arrancar GNSS
        tryStartGnss()

        // Scheduler interno 5s/15s/60s (basado en timestamps)
        schedulerJob = CoroutineScope(Dispatchers.Default).launch {
            ttsController.awaitReady()

            val startElapsed = SystemClock.elapsedRealtime()
            val sampleIntervalMs = SAMPLE_INTERVAL_MS
            var tickIndex = 0
            var nextTickElapsed = startElapsed

            var lastTickValid = false
            var lastTickSpeedKmh: Float? = null
            var latestValidSpeedKmh: Float? = null

            while (isActive && running.get()) {
                val nowElapsed = SystemClock.elapsedRealtime()

                if (nowElapsed < nextTickElapsed) {
                    delay(nextTickElapsed - nowElapsed)
                    continue
                }

                // Procesar como mínimo el tick actual (y capturar si vamos atrasados).
                var catchup = 0
                while (nowElapsed >= nextTickElapsed && catchup < MAX_CATCHUP_TICKS && running.get()) {
                    lastTickSpeedKmh = null
                    lastTickValid = false

                    // 1) Tick 5 s: muestreo.
                    val latestKmh = gnssLocationClient.getLatestValidSpeedKmhOrNull(
                        speedMpsToKmh = { SpeedFormatter.metersPerSecondToKmh(it) }
                    )

                    if (latestKmh != null) {
                        val tickTimeMs = nextTickElapsed
                        speedWindow.addSample(timestampMs = tickTimeMs, speedKmh = latestKmh)
                        latestValidSpeedKmh = latestKmh
                        lastTickSpeedKmh = latestKmh
                        lastTickValid = true
                    }

                    // 2) Anuncios en ticks 15 s / 60 s.
                    if (tickIndex >= FIRST_60_TICK && tickIndex % TICK_60_MOD == 0) {
                        val nowMs = nextTickElapsed
                        val avg = speedWindow.average(nowMs)
                        val current = latestValidSpeedKmh
                        val text = TtsMessageBuilder.build60sMessage(currentSpeedKmhOrNull = current, averageSpeedKmhOrNull = avg)
                        trySpeakIfAllowed(text)
                    }

                    if (tickIndex >= FIRST_15_TICK && tickIndex % TICK_15_MOD == 0) {
                        val speedFor15 = if (lastTickValid) lastTickSpeedKmh else null
                        val text = TtsMessageBuilder.build15sMessage(speedFor15)
                        trySpeakIfAllowed(text)
                    }

                    tickIndex++
                    nextTickElapsed = startElapsed + tickIndex * sampleIntervalMs
                    catchup++
                }
            }
        }
    }

    private fun requestAudioFocusOrDisableTts() {
        val granted = audioFocusController.requestFocus(onLoss = {
            ttsEnabled.set(false)
            ttsController.stop() // Cortable
        })
        ttsEnabled.set(granted)
    }

    private fun trySpeakIfAllowed(text: String) {
        if (!ttsEnabled.get()) return
        ttsController.trySpeak(text)
    }

    private fun tryStartGnss() {
        try {
            if (gnssLocationClient.isGpsEnabled()) {
                gnssLocationClient.startLocationUpdates()
            }
        } catch (_: SecurityException) {
            // Si no hay permisos, no hacemos nada (el servicio seguirá activo pero sin datos).
        }
    }

    private fun stopCycle() {
        if (!running.getAndSet(false)) return

        schedulerJob?.cancel()
        schedulerJob = null

        gnssLocationClient.stopLocationUpdates()
        try {
            ttsController.stop()
        } catch (_: Exception) {
        }
        ttsEnabled.set(false)
        audioFocusController.abandonFocus()
        speedWindow = SpeedWindow(windowMs = SpeedWindow.DEFAULT_WINDOW_MS)
        // No hacemos shutdown del TTS para permitir reinicio por el usuario.
    }

    private fun buildForegroundNotification(): Notification {
        val notificationIntent = Intent(this, SpeedAnnounceService::class.java)
        val pendingIntent = PendingIntent.getService(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Android-bici")
            .setContentText("Anuncios por voz activos")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Anuncios de velocidad",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_START: String = "com.example.androidbici.ACTION_START"
        const val ACTION_STOP: String = "com.example.androidbici.ACTION_STOP"

        const val NOTIFICATION_ID = 42
        const val NOTIFICATION_CHANNEL_ID = "speed_announcer"

        private const val SAMPLE_INTERVAL_MS: Long = 5_000L
        private const val FIRST_15_TICK: Int = 3 // 3 * 5 s = 15 s
        private const val TICK_15_MOD: Int = 3

        private const val FIRST_60_TICK: Int = 12 // 12 * 5 s = 60 s
        private const val TICK_60_MOD: Int = 12

        private const val MAX_CATCHUP_TICKS: Int = 5

        fun intentStart(context: Context): Intent =
            Intent(context, SpeedAnnounceService::class.java).setAction(ACTION_START)

        fun intentStop(context: Context): Intent =
            Intent(context, SpeedAnnounceService::class.java).setAction(ACTION_STOP)

        /** Convenience API usado por la UI. */
        fun startStop(context: Context, start: Boolean): Unit {
            val intent = if (start) intentStart(context) else intentStop(context)
            if (start) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } else {
                context.startService(intent)
            }
        }
    }
}
