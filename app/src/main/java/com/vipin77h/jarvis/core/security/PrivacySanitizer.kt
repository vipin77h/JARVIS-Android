package com.vipin77h.jarvis.core.security

/**
 * Ensures OTPs, passwords, PINs, CVVs, and authentication codes are never stored in Room or logs.
 */
object PrivacySanitizer {
    private val sensitiveKeywords = listOf(
        "otp", "one time password", "one-time password", "verification code",
        "passcode", "pin is", "cvv", "mpin", "upi pin", "auth code",
        "login code", "2fa", "security code", "password reset", "secret code"
    )

    private val digitCodeRegex = Regex("""\b\d{4,8}\b""")

    fun containsSensitiveAuthContent(title: String, body: String): Boolean {
        val combined = "$title $body".lowercase()
        val hasKeyword = sensitiveKeywords.any { it in combined }
        val hasCode = digitCodeRegex.containsMatchIn(combined)
        return hasKeyword && (hasCode || "password" in combined || "otp" in combined)
    }

    fun redactForLog(input: String): String {
        var sanitized = input
        sensitiveKeywords.forEach { keyword ->
            if (keyword in sanitized.lowercase()) {
                return "[REDACTED_SENSITIVE_CONTENT]"
            }
        }
        sanitized = digitCodeRegex.replace(sanitized) { match ->
            if (match.value.length >= 4) "****" else match.value
        }
        return sanitized.take(240)
    }
}
