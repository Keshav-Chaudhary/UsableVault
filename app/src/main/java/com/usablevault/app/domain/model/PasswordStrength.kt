package com.usablevault.app.domain.model

enum class PasswordStrength(val label: String, val score: Int) {
    VERY_WEAK("Very Weak", 10),
    WEAK("Weak", 30),
    FAIR("Fair", 55),
    STRONG("Strong", 80),
    VERY_STRONG("Very Strong", 100);

    val displayLabel: String
        get() = when (this) {
            VERY_WEAK, WEAK -> "Weak"
            FAIR -> "Good"
            STRONG -> "Strong"
            VERY_STRONG -> "Very strong"
        }

    companion object {
        fun evaluate(password: String): PasswordStrength {
            if (password.isEmpty()) return VERY_WEAK
            var score = 0
            if (password.length >= 8) score += 20
            if (password.length >= 12) score += 20
            if (password.length >= 16) score += 10
            if (password.any { it.isLowerCase() }) score += 10
            if (password.any { it.isUpperCase() }) score += 15
            if (password.any { it.isDigit() }) score += 10
            if (password.any { !it.isLetterOrDigit() }) score += 15

            return when {
                score < 30 -> VERY_WEAK
                score < 50 -> WEAK
                score < 70 -> FAIR
                score < 85 -> STRONG
                else -> VERY_STRONG
            }
        }
    }
}
