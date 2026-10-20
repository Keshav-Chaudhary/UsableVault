package com.usablevault.app.security

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object VaultKeyManager {
    var dispatcher: CoroutineDispatcher = Dispatchers.Default

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val DEK_LENGTH_BYTES = 32

    fun generateVaultKey(): ByteArray {
        val bytes = ByteArray(DEK_LENGTH_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes
    }

    suspend fun wrapVaultKey(dek: ByteArray, mek: ByteArray): ByteArray = withContext(dispatcher) {
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        SecureRandom().nextBytes(iv)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val secretKey = SecretKeySpec(mek, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)
        val ciphertext = cipher.doFinal(dek)

        val result = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, result, 0, iv.size)
        System.arraycopy(ciphertext, 0, result, iv.size, ciphertext.size)
        result
    }

    suspend fun unwrapVaultKey(wrappedBlob: ByteArray, mek: ByteArray): ByteArray = withContext(dispatcher) {
        if (wrappedBlob.size < GCM_IV_LENGTH_BYTES) {
            throw GeneralSecurityException("Invalid wrapped key blob size")
        }
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        val ciphertext = ByteArray(wrappedBlob.size - GCM_IV_LENGTH_BYTES)
        System.arraycopy(wrappedBlob, 0, iv, 0, GCM_IV_LENGTH_BYTES)
        System.arraycopy(wrappedBlob, GCM_IV_LENGTH_BYTES, ciphertext, 0, ciphertext.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val secretKey = SecretKeySpec(mek, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)
        cipher.doFinal(ciphertext)
    }

    fun zeroKey(bytes: ByteArray) {
        bytes.fill(0)
    }
}
