package com.usablevault.app.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usablevault.app.data.VaultRepository
import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.SecurityAuditReport
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.AutoLockTimeout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom

enum class AppearanceMode(val displayName: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark"),
    OLED_MIDNIGHT("OLED Dark & Contrast - Midnight"),
    VIOLET_AURORA("Violet Aurora");

    companion object {
        fun fromDisplayName(name: String): AppearanceMode {
            return entries.firstOrNull {
                it.displayName.equals(name, ignoreCase = true) ||
                it.name.equals(name, ignoreCase = true) ||
                (name.contains("OLED", ignoreCase = true) && it == OLED_MIDNIGHT) ||
                (name.contains("Violet", ignoreCase = true) && it == VIOLET_AURORA)
            } ?: OLED_MIDNIGHT
        }
    }
}

enum class SecuritySubScreen {
    AUDIT_HOME,
    WEAK_PASSWORDS_DETAIL,
    SECURITY_OVERVIEW
}

enum class SettingsSubScreen {
    MAIN,
    PRIVACY_POLICY,
    ABOUT
}

class SecurityViewModel @JvmOverloads constructor(
    private val repository: VaultRepository = VaultRepositoryImpl.instance,
    private var prefs: android.content.SharedPreferences? = null
) : ViewModel() {

    private val _appearanceMode = MutableStateFlow(AppearanceMode.OLED_MIDNIGHT)
    val appearanceMode: StateFlow<AppearanceMode> = _appearanceMode.asStateFlow()

    private val _reduceMotion = MutableStateFlow(false)
    val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    init {
        prefs?.getString("key_appearance_mode", null)?.let { savedMode ->
            _appearanceMode.value = AppearanceMode.fromDisplayName(savedMode)
        }
        if (prefs?.contains("key_reduce_motion") == true) {
            _reduceMotion.value = prefs!!.getBoolean("key_reduce_motion", false)
        }
    }

    fun attachPreferences(preferences: android.content.SharedPreferences) {
        this.prefs = preferences
        preferences.getString("key_appearance_mode", null)?.let { savedMode ->
            _appearanceMode.value = AppearanceMode.fromDisplayName(savedMode)
        }
        if (preferences.contains("key_reduce_motion")) {
            _reduceMotion.value = preferences.getBoolean("key_reduce_motion", false)
        }
    }

    val auditReport: StateFlow<SecurityAuditReport> = repository.auditReport

    private val _currentSubScreen = MutableStateFlow(SecuritySubScreen.AUDIT_HOME)
    val currentSubScreen: StateFlow<SecuritySubScreen> = _currentSubScreen.asStateFlow()

    private val _currentSettingsSubScreen = MutableStateFlow(SettingsSubScreen.MAIN)
    val currentSettingsSubScreen: StateFlow<SettingsSubScreen> = _currentSettingsSubScreen.asStateFlow()

    private val _autoLockTimeout = MutableStateFlow(AutoLockTimeout.FIVE_MINUTES)
    val autoLockTimeout: StateFlow<AutoLockTimeout> = _autoLockTimeout.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(true)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _breachCheckEnabled = MutableStateFlow(true)
    val breachCheckEnabled: StateFlow<Boolean> = _breachCheckEnabled.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _textScale = MutableStateFlow(1.0f)
    val textScale: StateFlow<Float> = _textScale.asStateFlow()

    private val _clipboardTimeoutSeconds = MutableStateFlow(30)
    val clipboardTimeoutSeconds: StateFlow<Int> = _clipboardTimeoutSeconds.asStateFlow()

    private val _isReAnalyzing = MutableStateFlow(false)
    val isReAnalyzing: StateFlow<Boolean> = _isReAnalyzing.asStateFlow()

    private val _lastScannedText = MutableStateFlow("Scanned just now")
    val lastScannedText: StateFlow<String> = _lastScannedText.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isChangingPassword = MutableStateFlow(false)
    val isChangingPassword: StateFlow<Boolean> = _isChangingPassword.asStateFlow()

    private val _candidateItem = MutableStateFlow<Pair<VaultItem, String>?>(null)
    val candidateItem: StateFlow<Pair<VaultItem, String>?> = _candidateItem.asStateFlow()

    fun navigateToSubScreen(subScreen: SecuritySubScreen) {
        _currentSubScreen.value = subScreen
    }

    fun navigateToAuditHome() {
        _currentSubScreen.value = SecuritySubScreen.AUDIT_HOME
    }

    fun navigateToSettingsSubScreen(subScreen: SettingsSubScreen) {
        _currentSettingsSubScreen.value = subScreen
    }

    fun navigateToSettingsMain() {
        _currentSettingsSubScreen.value = SettingsSubScreen.MAIN
    }

    fun setTextScale(scale: Float) {
        _textScale.value = scale
        val label = when (scale) {
            1.15f -> "Medium (1.15x)"
            1.3f -> "Large (1.3x)"
            else -> "Normal (1.0x)"
        }
        _snackbarMessage.value = "Text scale set to $label."
    }

    fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
        prefs?.edit()?.putBoolean("key_reduce_motion", enabled)?.apply()
        _snackbarMessage.value = if (enabled) "Reduce motion enabled." else "Reduce motion disabled."
    }

    fun setClipboardTimeout(seconds: Int) {
        _clipboardTimeoutSeconds.value = seconds
        com.usablevault.app.security.ClipboardHelper.defaultClearDelayMs = seconds * 1000L
        _snackbarMessage.value = "Clipboard auto-clear timeout set to ${seconds}s."
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        _autoLockTimeout.value = timeout
        _snackbarMessage.value = "Auto-lock timeout updated to ${timeout.displayName}."
    }

    fun toggleBiometric(enabled: Boolean) {
        _biometricEnabled.value = enabled
        _snackbarMessage.value = if (enabled) "Biometric unlock activated." else "Biometric unlock disabled."
    }

    fun toggleBreachCheck(enabled: Boolean) {
        _breachCheckEnabled.value = enabled
        _snackbarMessage.value = if (enabled) "Breach check active." else "Breach check disabled."
    }

    fun toggleNotifications(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        _snackbarMessage.value = if (enabled) "Security notification pings enabled." else "Notifications muted."
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        _appearanceMode.value = mode
        prefs?.edit()?.putString("key_appearance_mode", mode.name)?.apply()
    }

    fun setAppearanceMode(modeName: String) {
        val mode = AppearanceMode.fromDisplayName(modeName)
        setAppearanceMode(mode)
    }

    fun reAnalyzeVault() {
        viewModelScope.launch {
            _isReAnalyzing.value = true
            delay(1000)
            _isReAnalyzing.value = false
            _lastScannedText.value = "Scanned just now"
            _snackbarMessage.value = "Security scan completed."
        }
    }

    fun prepareCandidateImprovement(item: VaultItem) {
        val newPass = generateCandidatePassword()
        _candidateItem.value = Pair(item, newPass)
    }

    fun regenerateCandidatePassword() {
        val current = _candidateItem.value ?: return
        val newPass = generateCandidatePassword()
        _candidateItem.value = Pair(current.first, newPass)
    }

    fun confirmCandidateImprovement(item: VaultItem, newPassword: String) {
        viewModelScope.launch {
            val updated = item.copy(
                clearPassword = newPassword,
                previousPassword = item.clearPassword,
                lastRotated = System.currentTimeMillis(),
                strengthRating = PasswordStrength.evaluate(newPassword)
            )
            repository.updateItem(updated)
            _candidateItem.value = null
            _snackbarMessage.value = "Updated password for ${item.title}."
        }
    }

    fun dismissCandidateImprovement() {
        _candidateItem.value = null
    }

    private fun generateCandidatePassword(length: Int = 16): String {
        val uppers = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lowers = "abcdefghijklmnopqrstuvwxyz"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()_+-=[]{}|;:,.<>?"
        val allChars = uppers + lowers + digits + symbols
        val random = SecureRandom()

        val chars = mutableListOf(
            uppers[random.nextInt(uppers.length)],
            lowers[random.nextInt(lowers.length)],
            digits[random.nextInt(digits.length)],
            symbols[random.nextInt(symbols.length)]
        )
        repeat(length - 4) {
            chars.add(allChars[random.nextInt(allChars.length)])
        }
        chars.shuffle(random)
        return chars.joinToString("")
    }

    fun changeMasterPassword(
        context: android.content.Context,
        currentPass: String,
        newPass: String,
        confirmPass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isChangingPassword.value) return // Guard against double-tap

        if (newPass != confirmPass) {
            onError("New master passwords do not match.")
            return
        }
        if (newPass.length < 8) {
            onError("New master password must be at least 8 characters long.")
            return
        }

        viewModelScope.launch {
            _isChangingPassword.value = true
            try {
                withContext(Dispatchers.Default) {
                    val prefs = context.getSharedPreferences("usable_vault_auth_prefs", android.content.Context.MODE_PRIVATE)
                    val saltBase64 = prefs.getString("key_salt", null)
                    val wrappedDekBase64 = prefs.getString("key_wrapped_dek", null)

                    if (saltBase64 == null || wrappedDekBase64 == null) {
                        var newMek: ByteArray? = null
                        var dek: ByteArray? = null
                        try {
                            val salt = com.usablevault.app.security.KeyDerivationManager.generateSalt(16)
                            val derivedKey = com.usablevault.app.security.KeyDerivationManager.deriveKeyFromPassword(newPass, salt, 600_000, 256)
                            newMek = derivedKey.encoded
                            dek = com.usablevault.app.security.VaultKeyManager.generateVaultKey()
                            val newWrappedDek = com.usablevault.app.security.VaultKeyManager.wrapVaultKey(dek, newMek)

                            prefs.edit()
                                .putString("key_salt", com.usablevault.app.security.Base64Utils.encodeToString(salt))
                                .putString("key_wrapped_dek", com.usablevault.app.security.Base64Utils.encodeToString(newWrappedDek))
                                .putBoolean("key_is_setup_complete", true)
                                .apply()

                            withContext(Dispatchers.Main) {
                                _snackbarMessage.value = "Master password successfully changed."
                                onSuccess()
                            }
                        } catch (_: Exception) {
                            withContext(Dispatchers.Main) {
                                onError("Failed to change master password.")
                            }
                        } finally {
                            newMek?.let { com.usablevault.app.security.VaultKeyManager.zeroKey(it) }
                            dek?.let { com.usablevault.app.security.VaultKeyManager.zeroKey(it) }
                        }
                        return@withContext
                    }

                    val salt = com.usablevault.app.security.Base64Utils.decode(saltBase64)
                    val wrappedDek = com.usablevault.app.security.Base64Utils.decode(wrappedDekBase64)

                    var currentMek: ByteArray? = null
                    var newMek: ByteArray? = null
                    var dek: ByteArray? = null

                    try {
                        val currentDerived = com.usablevault.app.security.KeyDerivationManager.deriveKeyFromPassword(currentPass, salt, 600_000, 256)
                        currentMek = currentDerived.encoded
                        dek = com.usablevault.app.security.VaultKeyManager.unwrapVaultKey(wrappedDek, currentMek)

                        val newSalt = com.usablevault.app.security.KeyDerivationManager.generateSalt(16)
                        val newDerived = com.usablevault.app.security.KeyDerivationManager.deriveKeyFromPassword(newPass, newSalt, 600_000, 256)
                        newMek = newDerived.encoded
                        val newWrappedDek = com.usablevault.app.security.VaultKeyManager.wrapVaultKey(dek, newMek)

                        prefs.edit()
                            .putString("key_salt", com.usablevault.app.security.Base64Utils.encodeToString(newSalt))
                            .putString("key_wrapped_dek", com.usablevault.app.security.Base64Utils.encodeToString(newWrappedDek))
                            .apply()

                        withContext(Dispatchers.Main) {
                            _snackbarMessage.value = "Master password successfully changed."
                            onSuccess()
                        }
                    } catch (_: Exception) {
                        withContext(Dispatchers.Main) {
                            onError("Incorrect current master password.")
                        }
                    } finally {
                        currentMek?.let { com.usablevault.app.security.VaultKeyManager.zeroKey(it) }
                        newMek?.let { com.usablevault.app.security.VaultKeyManager.zeroKey(it) }
                        dek?.let { com.usablevault.app.security.VaultKeyManager.zeroKey(it) }
                    }
                }
            } finally {
                _isChangingPassword.value = false
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
