package com.glucoguard.app.alarm

import android.content.Context
import com.glucoguard.app.util.AppLog
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Detects a deliberate wrist shake: [PEAKS_NEEDED] strong acceleration peaks within [WINDOW_MS].
 * A single bump or the alarm's own vibration stays well below [THRESHOLD_G].
 */
class ShakeDetector(context: Context, private val onShake: () -> Unit) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var firstPeakMs = 0L
    private var lastPeakMs = 0L
    private var peakCount = 0
    private var lastLogMs = 0L

    fun start(): Boolean {
        val sensor = accelerometer ?: return false
        reset()
        return sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        reset()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val nowMs = event.timestamp / 1_000_000

        // Logged to tune THRESHOLD_G on the real device, including movements below it
        if (gForce >= LOG_G && nowMs - lastLogMs >= MIN_GAP_MS) {
            lastLogMs = nowMs
            AppLog.d(TAG, "Movement %.2fg".format(gForce))
        }
        if (gForce < THRESHOLD_G) return

        // Samples of the same swing arrive a few ms apart: count each swing once
        if (nowMs - lastPeakMs < MIN_GAP_MS) return
        if (nowMs - firstPeakMs > WINDOW_MS) {
            firstPeakMs = nowMs
            peakCount = 0
        }
        lastPeakMs = nowMs
        peakCount++
        AppLog.d(TAG, "Shake peak %.2fg (%d/%d)".format(gForce, peakCount, PEAKS_NEEDED))

        if (peakCount >= PEAKS_NEEDED) {
            reset()
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun reset() {
        firstPeakMs = 0L
        lastPeakMs = 0L
        peakCount = 0
    }

    companion object {
        private const val TAG = "ShakeDetector"
        const val THRESHOLD_G = 2.5f
        private const val LOG_G = 1.5f
        const val PEAKS_NEEDED = 3
        const val MIN_GAP_MS = 150L
        const val WINDOW_MS = 1500L
    }
}
