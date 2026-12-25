package com.glucoguard.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.glucoguard.app.R

import com.glucoguard.app.util.AppLog
import com.glucoguard.app.util.SettingsManager
import io.sentry.android.core.SentryAndroid

class GlucoGuardApp : Application() {

    lateinit var settingsManager: SettingsManager
        private set

    override fun onCreate() {
        super.onCreate()
        initSentry()
        settingsManager = SettingsManager(this)
        AppLog.emailProvider = { settingsManager.email }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_monitoring_name), NotificationManager.IMPORTANCE_LOW).apply {
                description = getString(R.string.channel_monitoring_desc)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(ALARM_CHANNEL_ID, getString(R.string.channel_alarm_name), NotificationManager.IMPORTANCE_HIGH).apply {
                description = getString(R.string.channel_alarm_desc)
                setSound(null, null)
            }
        )
    }

    // Remote logging and crash reports. Off when the build has no DSN (see app/build.gradle.kts).
    // Health data in logs is redacted unless the account is the owner's (HealthDataPolicy).
    private fun initSentry() {
        if (BuildConfig.SENTRY_DSN.isBlank()) return
        SentryAndroid.init(this) { options ->
            options.dsn = BuildConfig.SENTRY_DSN
            options.environment = if (BuildConfig.DEBUG) "debug" else "production"
            options.release = "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
            options.tracesSampleRate = if (BuildConfig.DEBUG) 1.0 else 0.1
            options.logs.isEnabled = true            // No screenshots or view hierarchy: the screen shows glucose values
            options.isAttachScreenshot = false
            options.isAttachViewHierarchy = false
            // Default PII collection stays off: no IP address, user or device identifiers
        }
    }

    companion object {
        const val CHANNEL_ID = "glucoguard_monitoring"
        const val ALARM_CHANNEL_ID = "glucoguard_alarm"
        const val ALARM_NOTIFICATION_ID = 2
    }
}
