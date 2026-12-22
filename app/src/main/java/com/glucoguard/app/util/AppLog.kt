package com.glucoguard.app.util

import android.util.Log
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryLevel

/**
 * App-wide logging: writes to logcat as before and, when Sentry is configured, sends the same
 * line to Sentry as a structured log and a breadcrumb (so it shows up next to any error).
 *
 * Pass `health = true` for messages that contain health data (glucose values, thresholds):
 * they reach Sentry in clear only for the owner's account, see [HealthDataPolicy].
 */
object AppLog {

    /** Returns the LibreLinkUp email currently configured, set by the Application at startup. */
    @Volatile var emailProvider: () -> String = { "" }

    fun d(tag: String, msg: String, health: Boolean = false) {
        Log.d(tag, msg)
        toSentry(SentryLevel.DEBUG, tag, msg, health)
    }

    fun i(tag: String, msg: String, health: Boolean = false) {
        Log.i(tag, msg)
        toSentry(SentryLevel.INFO, tag, msg, health)
    }

    fun w(tag: String, msg: String, health: Boolean = false) {
        Log.w(tag, msg)
        toSentry(SentryLevel.WARNING, tag, msg, health)
    }

    fun e(tag: String, msg: String, tr: Throwable? = null, health: Boolean = false) {
        Log.e(tag, msg, tr)
        val text = if (tr != null) "$msg: ${tr.javaClass.simpleName}: ${tr.message}" else msg
        toSentry(SentryLevel.ERROR, tag, text, health)
    }

    /** Reports an unexpected exception as a Sentry issue, besides logging it. */
    fun report(tag: String, msg: String, tr: Throwable) {
        e(tag, msg, tr)
        if (Sentry.isEnabled()) Sentry.captureException(tr)
    }

    private fun toSentry(level: SentryLevel, tag: String, msg: String, health: Boolean) {
        if (!Sentry.isEnabled()) return
        val text = if (health && !HealthDataPolicy.isOwner(emailProvider())) {
            HealthDataPolicy.redact(msg)
        } else {
            msg
        }
        val line = "[$tag] $text"
        when (level) {
            SentryLevel.DEBUG -> Sentry.logger().debug(line)
            SentryLevel.INFO -> Sentry.logger().info(line)
            SentryLevel.WARNING -> Sentry.logger().warn(line)
            else -> Sentry.logger().error(line)
        }
        Sentry.addBreadcrumb(Breadcrumb().apply {
            category = tag
            message = text
            this.level = level
        })
    }
}
