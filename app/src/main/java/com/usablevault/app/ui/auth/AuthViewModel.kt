package com.usablevault.app.ui.auth

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.security.AutoLockManager
import com.usablevault.app.security.KeyDerivationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

enum class AuthState {
    ONBOARDING_WELCOME,
    ONBOARDING_SETUP,
    ONBOARDING_MASTER_PASSWORD,
    LOCKED,
    UNLOCKED
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("usable_vault_auth_prefs", Context.MODE_PRIVATE)

    val autoLockManager = AutoLockManager(onLockRequested = {
        lockVault()
    }).apply {
        attachToApplication(application)
    }

    private val _authState = MutableStateFlow(AuthState.ONBOARDING_WELCOME)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _userEmail = MutableStateFlow("student.demo@gmail.com")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(true)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isBiometricAvailable = MutableStateFlow(true)
    val isBiometricAvailable: StateFlow<Boolean> = _isBiometricAvailable.asStateFlow()

    init {
        checkInitialAuthState()
    }

    private fun checkInitialAuthState() {
        val isSetupComplete = prefs.getBoolean(KEY_IS_SETUP_COMPLETE, false)
        val savedEmail = prefs.getString(KEY_USER_EMAIL, "student.demo@gmail.com") ?: "student.demo@gmail.com"
        _userEmail.value = savedEmail
        _isBiometricEnabled.value = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)

        if (isSetupComplete) {
            _authState.value = AuthState.LOCKED
        } else {
            _authState.value = AuthState.ONBOARDING_WELCOME
        }
    }

    fun startOnboarding() {
        _errorMessage.value = null
        _authState.value = AuthState.ONBOARDING_SETUP
    }

    fun navigateToSignIn() {
        _errorMessage.value = null
        val isSetupComplete = prefs.getBoolean(KEY_IS_SETUP_COMPLETE, false)
        if (isSetupComplete) {
            _authState.value = AuthState.LOCKED
        } else {
            _authState.value = AuthState.ONBOARDING_SETUP
        }
    }

    fun saveEmailAndProceed(email: String) {
        val trimmed = email.trim()
        if (trimmed.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            _errorMessage.value = "Please enter a valid email address."
            return
        }
        _userEmail.value = trimmed
        _errorMessage.value = null
        _authState.value = AuthState.ONBOARDING_MASTER_PASSWORD
    }

    fun createMasterPassword(password: String) {
        if (password.length < 8) {
            _errorMessage.value = "Master password must be at least 8 characters long."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            withContext(Dispatchers.Default) {
                try {
                    val salt = KeyDerivationManager.generateSalt(16)
                    val derivedKey = KeyDerivationManager.deriveKeyFromPassword(
                        masterPassword = password,
                        salt = salt,
                        iterations = PBKDF2_ITERATIONS
                    )

                    val verificationHash = computeVerificationHash(derivedKey.encoded)

                    val saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
                    val hashBase64 = Base64.encodeToString(verificationHash, Base64.NO_WRAP)

                    prefs.edit()
                        .putBoolean(KEY_IS_SETUP_COMPLETE, true)
                        .putString(KEY_USER_EMAIL, _userEmail.value)
                        .putString(KEY_SALT, saltBase64)
                        .putString(KEY_VERIFICATION_HASH, hashBase64)
                        .putBoolean(KEY_BIOMETRIC_ENABLED, true)
                        .apply()

                    _isBiometricEnabled.value = true
                    _authState.value = AuthState.UNLOCKED
                } catch (e: Exception) {
                    _errorMessage.value = "Failed to create vault: ${e.localizedMessage ?: "Unknown error"}"
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun unlockWithPassword(password: String) {
        if (password.isEmpty()) {
            _errorMessage.value = "Please enter your master password."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            withContext(Dispatchers.Default) {
                try {
                    val saltBase64 = prefs.getString(KEY_SALT, null)
                    val storedHashBase64 = prefs.getString(KEY_VERIFICATION_HASH, null)

                    if (saltBase64 == null || storedHashBase64 == null) {
                        // Demo mode fallback if setup was bypassed
                        if (password == "password123" || password == "DemoVault2026!") {
                            _authState.value = AuthState.UNLOCKED
                        } else {
                            _errorMessage.value = "Incorrect master password. Please try again."
                        }
                        return@withContext
                    }

                    val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
                    val derivedKey = KeyDerivationManager.deriveKeyFromPassword(
                        masterPassword = password,
                        salt = salt,
                        iterations = PBKDF2_ITERATIONS
                    )

                    val calculatedHash = computeVerificationHash(derivedKey.encoded)
                    val calculatedHashBase64 = Base64.encodeToString(calculatedHash, Base64.NO_WRAP)

                    if (calculatedHashBase64 == storedHashBase64) {
                        _authState.value = AuthState.UNLOCKED
                    } else {
                        _errorMessage.value = "Incorrect master password. Please try again."
                    }
                } catch (e: Exception) {
                    _errorMessage.value = "Unlock failed: ${e.localizedMessage ?: "Invalid master password"}"
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun unlockWithBiometrics(success: Boolean, errorMsg: String? = null) {
        if (success) {
            _errorMessage.value = null
            _authState.value = AuthState.UNLOCKED
        } else {
            _errorMessage.value = errorMsg ?: "Biometric authentication failed or was cancelled."
        }
    }

    fun lockVault() {
        if (_authState.value == AuthState.UNLOCKED) {
            _authState.value = AuthState.LOCKED
        }
    }

    fun resetVaultAndOnboarding() {
        prefs.edit().clear().apply()
        _userEmail.value = "student.demo@gmail.com"
        _errorMessage.value = null
        _authState.value = AuthState.ONBOARDING_WELCOME
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun navigateBack() {
        _errorMessage.value = null
        when (_authState.value) {
            AuthState.ONBOARDING_SETUP -> _authState.value = AuthState.ONBOARDING_WELCOME
            AuthState.ONBOARDING_MASTER_PASSWORD -> _authState.value = AuthState.ONBOARDING_SETUP
            else -> {}
        }
    }

    private fun computeVerificationHash(keyBytes: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("USABLE_VAULT_VERIFICATION_SEED".toByteArray(Charsets.UTF_8))
        return digest.digest(keyBytes)
    }

    override fun onCleared() {
        super.onCleared()
        autoLockManager.detachFromApplication(getApplication())
    }

    companion object {
        private const val PBKDF2_ITERATIONS = 600_000
        private const val KEY_IS_SETUP_COMPLETE = "key_is_setup_complete"
        private const val KEY_USER_EMAIL = "key_user_email"
        private const val KEY_SALT = "key_salt"
        private const val KEY_VERIFICATION_HASH = "key_verification_hash"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
    }
}
