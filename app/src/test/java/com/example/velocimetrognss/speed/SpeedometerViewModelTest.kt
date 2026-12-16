package com.example.velocimetrognss.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedometerViewModelTest {
    @Test fun permissionDeniedClearsSpeed() {
        val vm = SpeedometerViewModel()
        vm.onPermissionDenied()
        assertEquals(SpeedometerStatus.PermissionDenied, vm.uiState.value.status)
        assertNull(vm.uiState.value.speedKmh)
    }

    @Test fun gpsDisabledClearsSpeed() {
        val vm = SpeedometerViewModel()
        vm.onGpsDisabled()
        assertEquals(SpeedometerStatus.GpsDisabled, vm.uiState.value.status)
        assertNull(vm.uiState.value.speedKmh)
    }

    @Test fun locationWithoutSpeedShowsNoSpeedData() {
        val vm = SpeedometerViewModel()
        vm.onSpeedUnavailable()
        assertEquals(SpeedometerStatus.NoSpeedData, vm.uiState.value.status)
        assertNull(vm.uiState.value.speedKmh)
    }

    @Test fun locationWithSpeedConvertsToKmh() {
        val vm = SpeedometerViewModel()
        vm.onSpeedReceived(10.0f)
        assertEquals(SpeedometerStatus.GnssActive, vm.uiState.value.status)
        assertEquals(36.0f, vm.uiState.value.speedKmh ?: -1.0f, 0.001f)
    }
}
