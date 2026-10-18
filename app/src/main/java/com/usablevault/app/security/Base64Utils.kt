package com.usablevault.app.security

object Base64Utils {
    fun encodeToString(input: ByteArray): String {
        return try {
            android.util.Base64.encodeToString(input, android.util.Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getEncoder().encodeToString(input)
        }
    }

    fun decode(input: String): ByteArray {
        return try {
            android.util.Base64.decode(input, android.util.Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getDecoder().decode(input)
        }
    }
}
