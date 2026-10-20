package com.usablevault.app.security

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object KeyDerivationManager {
    var dispatcher: CoroutineDispatcher = Dispatchers.Default

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_ITERATIONS = 100_000
    private const val DEFAULT_KEY_LENGTH_BITS = 256
    private const val DEFAULT_SALT_LENGTH_BYTES = 16

    fun generateSalt(sizeBytes: Int = DEFAULT_SALT_LENGTH_BYTES): ByteArray {
        val salt = ByteArray(sizeBytes)
        SecureRandom().nextBytes(salt)
        return salt
    }

    suspend fun deriveKey(
        masterPassword: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
        keyLengthBits: Int = DEFAULT_KEY_LENGTH_BITS
    ): SecretKey = withContext(dispatcher) {
        val spec = PBEKeySpec(masterPassword, salt, iterations, keyLengthBits)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        SecretKeySpec(keyBytes, "AES")
    }

    suspend fun deriveKeyFromPassword(
        masterPassword: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
        keyLengthBits: Int = DEFAULT_KEY_LENGTH_BITS
    ): SecretKey = withContext(dispatcher) {
        deriveKey(
            masterPassword = masterPassword.toCharArray(),
            salt = salt,
            iterations = iterations,
            keyLengthBits = keyLengthBits
        )
    }

    fun clearCharArray(array: CharArray) {
        array.fill('0')
    }
}
