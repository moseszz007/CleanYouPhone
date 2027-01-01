package com.gathin.phonehome.data.model

/**
 * Weak-device detection for the automatic lite mode: low-RAM devices, phones with 2 GB of memory or less,
 * and Android 8-9 hardware get the lite mode on the first launch on that device (the user can turn it off).
 */
object DeviceTier {
    const val WEAK_RAM_BYTES = 2L * 1024L * 1024L * 1024L
    /** Android 8.0-9 (API 26-28): old devices where the glass/animations are the first thing to drop. */
    const val MAX_WEAK_SDK = 28

    fun isWeakDevice(isLowRamDevice: Boolean, totalMemBytes: Long, sdkInt: Int): Boolean =
        isLowRamDevice || (totalMemBytes in 1..WEAK_RAM_BYTES) || sdkInt <= MAX_WEAK_SDK

    /** Stable per-device key so the auto decision is applied once per device and re-evaluated after a device change. */
    fun fingerprint(manufacturer: String, model: String, device: String): String =
        (manufacturer + "|" + model + "|" + device).lowercase()
}
