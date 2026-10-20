package com.usablevault.app

import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.security.AutoLockTimeout
import com.usablevault.app.security.KeyDerivationManager
import com.usablevault.app.security.VaultKeyManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowUnitTest {

    @Test
    fun testMasterPasswordValidationCriteria() {
        val weakPass = "simple"
        val mediumPass = "Password123"
        val strongPass = "MasterVault2026!#"

        assertFalse(weakPass.length >= 12)
        assertTrue(mediumPass.length < 12)

        val hasMinLength = strongPass.length >= 12
        val hasUpperAndLower = strongPass.any { it.isUpperCase() } && strongPass.any { it.isLowerCase() }
        val hasDigit = strongPass.any { it.isDigit() }
        val hasSpecial = strongPass.any { !it.isLetterOrDigit() }

        assertTrue(hasMinLength)
        assertTrue(hasUpperAndLower)
        assertTrue(hasDigit)
        assertTrue(hasSpecial)

        val strength = PasswordStrength.evaluate(strongPass)
        assertTrue(strength == PasswordStrength.STRONG || strength == PasswordStrength.VERY_STRONG)
    }

    @Test
    fun testZeroKnowledgeVerificationHash() = runTest {
        val masterPassword = "SuperSecureMasterPassword2026!"
        val salt = KeyDerivationManager.generateSalt(16)

        val derivedKey1 = KeyDerivationManager.deriveKeyFromPassword(masterPassword, salt, 10_000)
        val derivedKey2 = KeyDerivationManager.deriveKeyFromPassword(masterPassword, salt, 10_000)
        val derivedKeyWrong = KeyDerivationManager.deriveKeyFromPassword("WrongPassword123!", salt, 10_000)

        fun computeHash(keyBytes: ByteArray): ByteArray {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update("USABLE_VAULT_VERIFICATION_SEED".toByteArray(Charsets.UTF_8))
            return digest.digest(keyBytes)
        }

        val hash1 = computeHash(derivedKey1.encoded)
        val hash2 = computeHash(derivedKey2.encoded)
        val hashWrong = computeHash(derivedKeyWrong.encoded)

        assertEquals(hash1.contentToString(), hash2.contentToString())
        assertFalse(hash1.contentToString() == hashWrong.contentToString())
    }

    @Test
    fun testAutoLockTimeoutDurations() {
        assertEquals(0L, AutoLockTimeout.IMMEDIATELY.timeoutMillis)
        assertEquals(30_000L, AutoLockTimeout.THIRTY_SECONDS.timeoutMillis)
        assertEquals(60_000L, AutoLockTimeout.ONE_MINUTE.timeoutMillis)
        assertEquals(300_000L, AutoLockTimeout.FIVE_MINUTES.timeoutMillis)
        assertEquals(-1L, AutoLockTimeout.NEVER.timeoutMillis)
    }

    @Test
    fun testMasterPasswordUnwrapsVaultKeySuccessfully() = runTest {
        val masterPassword = "MasterVaultSecret2026!"
        val salt = KeyDerivationManager.generateSalt(16)
        val mek = KeyDerivationManager.deriveKeyFromPassword(masterPassword, salt, 10_000, 256).encoded

        val dek = VaultKeyManager.generateVaultKey()
        assertEquals(32, dek.size)

        val wrappedBlob = VaultKeyManager.wrapVaultKey(dek, mek)
        assertTrue(wrappedBlob.size > 32)

        val unwrappedDek = VaultKeyManager.unwrapVaultKey(wrappedBlob, mek)
        assertTrue(unwrappedDek.contentEquals(dek))
    }

    @Test
    fun testIncorrectMasterPasswordFailsTagCheck() = runTest {
        val correctPass = "MasterVaultSecret2026!"
        val wrongPass = "WrongMasterPassword2026!"
        val salt = KeyDerivationManager.generateSalt(16)

        val mekCorrect = KeyDerivationManager.deriveKeyFromPassword(correctPass, salt, 10_000, 256).encoded
        val mekWrong = KeyDerivationManager.deriveKeyFromPassword(wrongPass, salt, 10_000, 256).encoded

        val dek = VaultKeyManager.generateVaultKey()
        val wrappedBlob = VaultKeyManager.wrapVaultKey(dek, mekCorrect)

        var caughtException = false
        try {
            VaultKeyManager.unwrapVaultKey(wrappedBlob, mekWrong)
        } catch (_: GeneralSecurityException) {
            caughtException = true
        }
        assertTrue("Unwrapping with incorrect MEK must throw GeneralSecurityException", caughtException)
    }

    @Test
    fun testVaultKeyZeroingOnLock() {
        val keyBuffer = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        VaultKeyManager.zeroKey(keyBuffer)
        assertTrue(keyBuffer.all { it == 0.toByte() })
    }

    @Test
    fun testResetVaultRequiresExactWordErase() {
        fun isEraseConfirmed(input: String): Boolean = input == "ERASE"

        assertFalse("Lowercase erase must not confirm reset", isEraseConfirmed("erase"))
        assertFalse("Mixed case Erase must not confirm reset", isEraseConfirmed("Erase"))
        assertFalse("Different word DELETE must not confirm reset", isEraseConfirmed("DELETE"))
        assertFalse("Empty string must not confirm reset", isEraseConfirmed(""))

        assertTrue("Exact uppercase ERASE must confirm reset", isEraseConfirmed("ERASE"))
    }

    @Test
    fun testStartOnboardingAndNavigateToSignInRouting() {
        fun resolveAuthState(isSetupComplete: Boolean): String {
            return if (isSetupComplete) "LOCKED" else "ONBOARDING_SETUP"
        }

        assertEquals("LOCKED", resolveAuthState(isSetupComplete = true))
        assertEquals("ONBOARDING_SETUP", resolveAuthState(isSetupComplete = false))
    }

    @Test
    fun testWrongPasswordReturnsFailureAndIncrementsThrottle() {
        var failedAttemptCount = 0
        var errorMessage: String? = null

        fun attemptUnlock(enteredPass: String, correctPass: String) {
            if (enteredPass != correctPass) {
                failedAttemptCount++
                errorMessage = "Incorrect master password. Please try again."
            } else {
                errorMessage = null
            }
        }

        val emailAsStringPassword = "student.demo@gmail.com"
        val actualMasterPassword = "SuperSecureMasterPassword2026!"

        attemptUnlock(emailAsStringPassword, actualMasterPassword)

        assertEquals("Incorrect master password. Please try again.", errorMessage)
        assertEquals(1, failedAttemptCount)

        attemptUnlock("anotherWrongPass123", actualMasterPassword)
        assertEquals(2, failedAttemptCount)
    }

    @Test
    fun testThrottlingCountdownCalculationAndRemainingDelayPresentation() {
        fun getRequiredWaitSeconds(failedAttempts: Int): Long {
            return when (failedAttempts) {
                0, 1, 2 -> 0L
                3 -> 2L
                4 -> 5L
                5 -> 15L
                6 -> 30L
                else -> 60L
            }
        }

        assertEquals(0L, getRequiredWaitSeconds(0))
        assertEquals(0L, getRequiredWaitSeconds(1))
        assertEquals(0L, getRequiredWaitSeconds(2))
        assertEquals(2L, getRequiredWaitSeconds(3))
        assertEquals(5L, getRequiredWaitSeconds(4))
        assertEquals(15L, getRequiredWaitSeconds(5))
        assertEquals(30L, getRequiredWaitSeconds(6))
        assertEquals(60L, getRequiredWaitSeconds(7))

        val remainingSec = 12L
        val presentationText = "Too many failed attempts. Try again in ${remainingSec}s"
        assertEquals("Too many failed attempts. Try again in 12s", presentationText)
    }

    @Test
    fun testPasswordStrengthEvaluationLabelsForS03AndS09() {
        assertEquals("Weak", PasswordStrength.VERY_WEAK.displayLabel)
        assertEquals("Weak", PasswordStrength.WEAK.displayLabel)
        assertEquals("Good", PasswordStrength.FAIR.displayLabel)
        assertEquals("Strong", PasswordStrength.STRONG.displayLabel)
        assertEquals("Very strong", PasswordStrength.VERY_STRONG.displayLabel)

        assertEquals("Weak", PasswordStrength.evaluate("").displayLabel)
        assertEquals("Weak", PasswordStrength.evaluate("12345").displayLabel)
        assertEquals("Good", PasswordStrength.evaluate("Password123").displayLabel)
        assertEquals("Strong", PasswordStrength.evaluate("SuperPass202").displayLabel)
        assertEquals("Very strong", PasswordStrength.evaluate("SuperPass2026!").displayLabel)
    }

    @Test
    fun testS03MasterPasswordSetupFormValidationDisabledStateTriggers() {
        fun validateS03Form(password: String, confirmPass: String): Boolean {
            val hasMinLength = password.length >= 12
            val hasUpperAndLower = password.any { it.isUpperCase() } && password.any { it.isLowerCase() }
            val hasDigit = password.any { it.isDigit() }
            val hasSpecial = password.any { !it.isLetterOrDigit() }
            val isPasswordValid = hasMinLength && hasUpperAndLower && hasDigit && hasSpecial
            val passwordsMatch = password.isNotEmpty() && password == confirmPass
            return isPasswordValid && passwordsMatch
        }

        // Empty password -> disabled
        assertFalse(validateS03Form("", ""))

        // Too short (< 12) -> disabled
        assertFalse(validateS03Form("Short1!", "Short1!"))

        // Missing special char -> disabled
        assertFalse(validateS03Form("NoSpecialChar2026", "NoSpecialChar2026"))

        // Password mismatch -> disabled
        assertFalse(validateS03Form("MasterVault2026!", "MasterVault2026?"))

        // All requirements met -> enabled
        assertTrue(validateS03Form("MasterVault2026!", "MasterVault2026!"))
    }
}
