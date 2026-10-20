package com.usablevault.app

import android.app.Application
import android.content.SharedPreferences
import com.usablevault.app.security.Base64Utils
import com.usablevault.app.security.KeyDerivationManager
import com.usablevault.app.security.VaultKeyManager
import com.usablevault.app.ui.auth.AuthState
import com.usablevault.app.ui.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.GeneralSecurityException
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
class VaultKeyUnitTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fakePrefs = FakeSharedPreferences()
    private val testApp = TestApplication(fakePrefs)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        KeyDerivationManager.dispatcher = testDispatcher
        VaultKeyManager.dispatcher = testDispatcher
        fakePrefs.edit().clear().commit()
    }

    @After
    fun tearDown() {
        KeyDerivationManager.dispatcher = Dispatchers.Default
        VaultKeyManager.dispatcher = Dispatchers.Default
        Dispatchers.resetMain()
    }

    @Test
    fun testMasterPasswordUnwrapsVaultKeySuccessfully() = runTest {
        val masterPassword = "MasterVaultSecret2026!"
        val salt = KeyDerivationManager.generateSalt(16)
        val mekKey = KeyDerivationManager.deriveKeyFromPassword(masterPassword, salt, 10_000, 256)
        val mek = mekKey.encoded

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
        assertTrue("Unwrapping with incorrect MEK must throw GeneralSecurityException/AEADBadTagException", caughtException)
    }

    @Test
    fun testZeroingBuffers() {
        val keyBuffer = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        VaultKeyManager.zeroKey(keyBuffer)
        assertTrue(keyBuffer.all { it == 0.toByte() })
    }

    @Test
    fun testVaultKeyZeroingOnLock() = runTest {
        val viewModel = AuthViewModel(testApp, testDispatcher)
        val pass = "SuperVaultPass2026!"

        viewModel.createMasterPassword(pass)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AuthState.UNLOCKED, viewModel.authState.value)
        val activeKey = viewModel.activeVaultKey.value
        assertNotNull(activeKey)
        assertFalse(activeKey!!.all { it == 0.toByte() })

        viewModel.lockVault()
        assertEquals(AuthState.LOCKED, viewModel.authState.value)
        assertNull(viewModel.activeVaultKey.value)
        assertTrue("Active key array must be zeroed out in memory", activeKey.all { it == 0.toByte() })
    }

    @Test
    fun testFailedUnwrapPreservesLockedStateAndNullKey() = runTest {
        val viewModel = AuthViewModel(testApp, testDispatcher)
        viewModel.createMasterPassword("CorrectPass2026!")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.lockVault()
        assertNull(viewModel.activeVaultKey.value)

        viewModel.unlockWithPassword("WrongPass2026!")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AuthState.LOCKED, viewModel.authState.value)
        assertNull(viewModel.activeVaultKey.value)
        assertNotNull(viewModel.errorMessage.value)
        assertTrue(viewModel.errorMessage.value!!.contains("Incorrect master password"))
    }

    @Test
    fun testThrottlingEscalation() = runTest {
        val viewModel = AuthViewModel(testApp, testDispatcher)

        assertEquals(0L, viewModel.getRequiredWaitSeconds(0))
        assertEquals(0L, viewModel.getRequiredWaitSeconds(1))
        assertEquals(0L, viewModel.getRequiredWaitSeconds(2))
        assertEquals(2L, viewModel.getRequiredWaitSeconds(3))
        assertEquals(5L, viewModel.getRequiredWaitSeconds(4))
        assertEquals(15L, viewModel.getRequiredWaitSeconds(5))
        assertEquals(30L, viewModel.getRequiredWaitSeconds(6))
        assertEquals(60L, viewModel.getRequiredWaitSeconds(7))
        assertEquals(60L, viewModel.getRequiredWaitSeconds(10))

        viewModel.createMasterPassword("ValidPassword2026!")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.lockVault()

        var fakeTime = 1000000L
        viewModel.elapsedTimeProvider = { fakeTime }

        // Simulate 3 failures
        repeat(3) {
            viewModel.unlockWithPassword("WrongPass!")
            testDispatcher.scheduler.runCurrent()
            fakeTime += 100 // 0.1s
        }

        // 4th attempt immediately should be blocked by 2-second lockout
        viewModel.unlockWithPassword("ValidPassword2026!")
        testDispatcher.scheduler.runCurrent()

        assertEquals(AuthState.LOCKED, viewModel.authState.value)
        assertTrue("Remaining throttle seconds should be > 0", viewModel.remainingThrottleSeconds.value > 0L)
        assertNotNull(viewModel.errorMessage.value)
        assertTrue(viewModel.errorMessage.value!!.contains("Too many failed attempts"))

        // Advance time by 3 seconds
        fakeTime += 3000
        testDispatcher.scheduler.advanceTimeBy(3000)

        viewModel.unlockWithPassword("ValidPassword2026!")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AuthState.UNLOCKED, viewModel.authState.value)
    }

    @Test
    fun testLegacyHashMigrationToVersion2() = runTest {
        val pass = "LegacyMasterPassword2026!"
        val salt = KeyDerivationManager.generateSalt(16)
        val mek = KeyDerivationManager.deriveKeyFromPassword(pass, salt, 600_000, 256).encoded

        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("USABLE_VAULT_VERIFICATION_SEED".toByteArray(Charsets.UTF_8))
        val legacyHash = digest.digest(mek)

        val saltBase64 = Base64Utils.encodeToString(salt)
        val hashBase64 = Base64Utils.encodeToString(legacyHash)

        fakePrefs.edit()
            .putBoolean("key_is_setup_complete", true)
            .putString("key_salt", saltBase64)
            .putString("key_verification_hash", hashBase64)
            .commit()

        val viewModel = AuthViewModel(testApp, testDispatcher)
        viewModel.unlockWithPassword(pass)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AuthState.UNLOCKED, viewModel.authState.value)
        assertNotNull(viewModel.activeVaultKey.value)

        val version = fakePrefs.getInt("key_version", 0)
        val wrappedDek = fakePrefs.getString("key_wrapped_dek", null)
        val verificationHash = fakePrefs.getString("key_verification_hash", null)

        assertEquals(2, version)
        assertNotNull(wrappedDek)
        assertNull(verificationHash)
    }
}

class TestApplication(private val prefs: SharedPreferences) : Application() {
    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
        return prefs
    }
}

class FakeSharedPreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, *> = map
    override fun getString(key: String, defValue: String?): String? = (map[key] as? String) ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = (map[key] as? Set<String>) ?: defValues
    override fun getInt(key: String, defValue: Int): Int = (map[key] as? Int) ?: defValue
    override fun getLong(key: String, defValue: Long): Long = (map[key] as? Long) ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = (map[key] as? Float) ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
    override fun contains(key: String): Boolean = map.containsKey(key)
    override fun edit(): SharedPreferences.Editor = Editor()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    inner class Editor : SharedPreferences.Editor {
        private val changes = mutableMapOf<String, Any?>()
        private val removes = mutableSetOf<String>()
        private var clear = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor { changes[key] = value; return this }
        override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor { changes[key] = values; return this }
        override fun putInt(key: String, value: Int): SharedPreferences.Editor { changes[key] = value; return this }
        override fun putLong(key: String, value: Long): SharedPreferences.Editor { changes[key] = value; return this }
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor { changes[key] = value; return this }
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor { changes[key] = value; return this }
        override fun remove(key: String): SharedPreferences.Editor { removes.add(key); return this }
        override fun clear(): SharedPreferences.Editor { clear = true; return this }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() {
            if (clear) map.clear()
            removes.forEach { map.remove(it) }
            map.putAll(changes)
        }
    }
}
