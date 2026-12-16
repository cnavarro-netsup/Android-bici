package com.example.androidbici.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedWindowTest {

    @Test fun average_withoutSamples_returnsNull() {
        val window = SpeedWindow(windowMs = 60_000L)
        assertNull(window.average(nowMs = 100_000L))
    }

    @Test fun average_excludesSamplesAtLeftBoundary_andIncludesRightBoundary() {
        val window = SpeedWindow(windowMs = 60_000L)
        val now = 120_000L

        // Left boundary is exclusive: (now-60s, now]
        // now-60s = 60_000 -> excluded
        window.addSample(timestampMs = 60_000L, speedKmh = 10f)

        // Just after left boundary -> included
        window.addSample(timestampMs = 60_001L, speedKmh = 20f)

        // Right boundary inclusive
        window.addSample(timestampMs = 120_000L, speedKmh = 30f)

        val avg = window.average(nowMs = now)
        assertEquals(25f, avg ?: -1f, 0.0001f) // (20 + 30)/2
    }

    @Test fun average_excludesSamplesOutsideTheWindow() {
        val window = SpeedWindow(windowMs = 60_000L)
        val now = 200_000L

        window.addSample(timestampMs = 140_000L, speedKmh = 10f) // exactly now-60s -> excluded
        window.addSample(timestampMs = 139_999L, speedKmh = 100f) // older -> excluded
        window.addSample(timestampMs = 150_000L, speedKmh = 20f) // included

        val avg = window.average(nowMs = now)
        assertEquals(20f, avg ?: -1f, 0.0001f)
    }
}
