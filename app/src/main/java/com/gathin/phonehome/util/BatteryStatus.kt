package com.gathin.phonehome.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

data class BatteryInfo(val level: Int, val charging: Boolean, val known: Boolean, val full: Boolean)

fun batteryFromIntent(intent: Intent?): BatteryInfo {
    if (intent == null) return BatteryInfo(0, false, known = false, full = false)
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val known = level >= 0 && scale > 0
    val percent = if (known) level * 100 / scale else 0
    return BatteryInfo(
        percent,
        status == BatteryManager.BATTERY_STATUS_CHARGING,
        known,
        status == BatteryManager.BATTERY_STATUS_FULL
    )
}

fun Context.batteryInfo(): BatteryInfo =
    batteryFromIntent(registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))

fun Context.batteryFlow(): Flow<BatteryInfo> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            trySend(batteryFromIntent(intent))
        }
    }
    ContextCompat.registerReceiver(this@batteryFlow, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
    trySend(batteryInfo())
    awaitClose {
        try {
            unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
    }
}.conflate()
