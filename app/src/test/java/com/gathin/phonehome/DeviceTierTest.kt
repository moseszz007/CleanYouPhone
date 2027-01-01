package com.gathin.phonehome

import com.gathin.phonehome.data.model.DeviceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTierTest {

    @Test
    fun lowRamFlagAloneMarksWeak() {
        assertTrue(DeviceTier.isWeakDevice(isLowRamDevice = true, totalMemBytes = 6L * 1024 * 1024 * 1024, sdkInt = 34))
    }

    @Test
    fun twoGigabytesOrLessIsWeak() {
        assertTrue(DeviceTier.isWeakDevice(false, 1024L * 1024 * 1024, 30))
        assertTrue(DeviceTier.isWeakDevice(false, 2L * 1024 * 1024 * 1024, 30))
    }

    @Test
    fun threeGigabytesOnModernAndroidIsNotWeak() {
        assertFalse(DeviceTier.isWeakDevice(false, 3L * 1024 * 1024 * 1024, 30))
        assertFalse(DeviceTier.isWeakDevice(false, 4L * 1024 * 1024 * 1024, 34))
    }

    @Test
    fun oldAndroidIsWeakEvenWithLotsOfRam() {
        assertTrue(DeviceTier.isWeakDevice(false, 8L * 1024 * 1024 * 1024, 26))
        assertTrue(DeviceTier.isWeakDevice(false, 8L * 1024 * 1024 * 1024, 28))
        assertFalse(DeviceTier.isWeakDevice(false, 8L * 1024 * 1024 * 1024, 29))
    }

    @Test
    fun fingerprintIsStableAndLowercased() {
        assertEquals("xiaomi|redmi 7a|pine", DeviceTier.fingerprint("Xiaomi", "Redmi 7A", "Pine"))
    }
}
