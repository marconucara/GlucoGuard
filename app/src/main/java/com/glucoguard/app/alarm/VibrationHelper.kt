package com.glucoguard.app.alarm

import android.content.Context
import com.glucoguard.app.util.AppLog
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import com.glucoguard.app.GlucoGuardApp
import com.glucoguard.app.service.GlucoseMonitorService
import com.glucoguard.app.util.DndHelper

object VibrationHelper {

    private const val TAG = "VibrationHelper"

    // Pattern: wait 0ms, vibrate 900ms, pause 300ms, vibrate 900ms, pause 300ms ...
    // repeat = 0 means loop from index 0 indefinitely
    private val ALARM_PATTERN = longArrayOf(0, 900, 300, 900, 300, 900, 300, 900, 600)
    private const val REPEAT_FROM = 0

    // Two short taps, clearly different from the alarm, to confirm a shake snooze
    private val CONFIRM_PATTERN = longArrayOf(0, 60, 120, 60)
    // Lets the snooze broadcast stop the alarm vibration before the confirmation plays
    private const val CONFIRM_DELAY_MS = 400L
    // Refreshed at every alarm poll (1 min), so it only lapses if the alarm stops being re-triggered
    private const val WAKE_LOCK_TIMEOUT_MS = 10 * 60 * 1000L

    private val handler = Handler(Looper.getMainLooper())
    private var shakeDetector: ShakeDetector? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** [reason] is logged so any alarm vibration can be traced to what started it. */
    fun start(context: Context, reason: String) {
        AppLog.w(TAG, "Alarm vibration START: $reason", health = true)
        val app = context.applicationContext
        vibrator(app).vibrate(
            VibrationEffect.createWaveform(ALARM_PATTERN, REPEAT_FROM)
        )
        startShakeDetection(app)
    }

    fun stop(context: Context, reason: String) {
        AppLog.w(TAG, "Alarm vibration STOP: $reason", health = true)
        vibrator(context.applicationContext).cancel()
        stopShakeDetection()
    }

    @Synchronized
    private fun startShakeDetection(app: Context) {
        val settings = (app as GlucoGuardApp).settingsManager
        // Off in DND: a movement in sleep must never snooze a night alarm
        if (!settings.shakeToSnooze || DndHelper.isDndActive(app)) return

        if (shakeDetector == null) {
            val detector = ShakeDetector(app) { onShake(app) }
            if (!detector.start()) {
                AppLog.w(TAG, "No accelerometer: shake-to-snooze unavailable")
                return
            }
            shakeDetector = detector
            AppLog.d(TAG, "Shake-to-snooze listening")
        }

        // Keep the CPU awake so the accelerometer keeps reporting while the screen is off
        val lock = wakeLock ?: app.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GlucoGuard:ShakeWakeLock")
            .apply { setReferenceCounted(false) }
            .also { wakeLock = it }
        lock.acquire(WAKE_LOCK_TIMEOUT_MS)
    }

    @Synchronized
    private fun stopShakeDetection() {
        shakeDetector?.stop()
        shakeDetector = null
        wakeLock?.let { if (it.isHeld) it.release() }
    }

    private fun onShake(app: Context) {
        // DND may have started while the alarm was already vibrating
        if (DndHelper.isDndActive(app)) return

        val durationMs = AlarmActivity.snoozeMinutes(app) * 60_000L
        AppLog.w(TAG, "Shake detected — snoozing for ${durationMs / 60_000}m")
        if (GlucoseMonitorService.alarmActive.get()) sendSnooze(app, durationMs, isNoData = false)
        if (GlucoseMonitorService.noDataAlarmActive.get()) sendSnooze(app, durationMs, isNoData = true)

        stop(app, "shake snooze")
        handler.postDelayed({
            vibrator(app).vibrate(VibrationEffect.createWaveform(CONFIRM_PATTERN, -1))
        }, CONFIRM_DELAY_MS)
    }

    // Same broadcast as the Snooze button in AlarmActivity
    private fun sendSnooze(app: Context, durationMs: Long, isNoData: Boolean) {
        app.sendBroadcast(Intent(GlucoseMonitorService.ACTION_SNOOZE).apply {
            `package` = app.packageName
            putExtra(GlucoseMonitorService.EXTRA_SNOOZE_MS, durationMs)
            putExtra(GlucoseMonitorService.EXTRA_IS_NO_DATA_ALARM, isNoData)
        })
    }

    @Suppress("DEPRECATION")
    private fun vibrator(context: Context): Vibrator =
        context.getSystemService(Vibrator::class.java)
}
