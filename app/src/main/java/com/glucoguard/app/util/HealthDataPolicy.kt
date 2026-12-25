package com.glucoguard.app.util

import java.security.MessageDigest

/**
 * Decides whether health data (glucose values, thresholds) may leave the watch in clear in
 * remote logs.
 *
 * Only for the project owner's own LibreLinkUp account, identified by the SHA-256 of its email
 * (trimmed, lowercase) so the email itself stays out of this public repository. For every other
 * account the digits in health-related messages are redacted before they reach Sentry.
 */
object HealthDataPolicy {

    private const val OWNER_EMAIL_SHA256 =
        "075c2cc768b35d22b12ef800a3b190396c74ac3083b7160b6027be06e8520c24"

    private val digits = Regex("\\d+")

    @Volatile private var lastEmail: String? = null
    @Volatile private var lastResult = false

    fun isOwner(email: String): Boolean {
        if (email == lastEmail) return lastResult
        val result = sha256(email.trim().lowercase()) == OWNER_EMAIL_SHA256
        lastEmail = email
        lastResult = result
        return result
    }

    fun redact(text: String): String = digits.replace(text, "#")

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
