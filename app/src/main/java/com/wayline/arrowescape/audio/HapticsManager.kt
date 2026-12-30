package com.wayline.arrowescape.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsManager(private val context: Context) {

    var enabled: Boolean = true

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun tick() {
        if (!enabled) return
        pulse(14L, 70)
    }

    fun escape() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)) }
        } else {
            pulse(18L, 120)
        }
    }

    fun blocked() {
        if (!enabled) return
        runCatching {
            val timings = longArrayOf(0, 35, 45, 55)
            val amps = intArrayOf(0, 180, 0, 210)
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        }
    }

    fun complete() {
        if (!enabled) return
        runCatching {
            val timings = longArrayOf(0, 25, 45, 35, 45, 65)
            val amps = intArrayOf(0, 110, 0, 160, 0, 220)
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        runCatching {
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        }
    }
}
