package com.blockpuzzle.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Native haptic feedback (VibrationEffect), stronger for bigger clears. */
class Haptics(ctx: Context) {
    @Volatile
    var enabled = true

    private val vib: Vibrator? = findVibrator(ctx)

    @Suppress("DEPRECATION")
    private fun findVibrator(ctx: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun pulse(ms: Long, amp: Int) {
        val v = vib ?: return
        if (!enabled || !v.hasVibrator()) return
        try {
            val a = if (v.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE
            v.vibrate(VibrationEffect.createOneShot(ms, a))
        } catch (e: Exception) {
        }
    }

    private fun pattern(t: LongArray, a: IntArray) {
        val v = vib ?: return
        if (!enabled || !v.hasVibrator()) return
        try {
            if (v.hasAmplitudeControl()) v.vibrate(VibrationEffect.createWaveform(t, a, -1))
            else v.vibrate(VibrationEffect.createWaveform(t, -1))
        } catch (e: Exception) {
        }
    }

    fun tick() = pulse(8, 70)
    fun place() = pulse(14, 130)
    fun bad() = pulse(25, 160)

    fun clear(lines: Int) {
        when {
            lines <= 1 -> pulse(28, 190)
            lines == 2 -> pattern(longArrayOf(0, 24, 30, 36), intArrayOf(0, 170, 0, 230))
            else -> pattern(longArrayOf(0, 30, 35, 40, 35, 60), intArrayOf(0, 200, 0, 240, 0, 255))
        }
    }

    fun over() = pattern(longArrayOf(0, 30, 60, 40), intArrayOf(0, 200, 0, 160))
}
