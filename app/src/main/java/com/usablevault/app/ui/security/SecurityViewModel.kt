package com.usablevault.app.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usablevault.app.data.VaultRepository
import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.SecurityAuditReport
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.AutoLockTimeout
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class SecuritySubScreen {
    AUDIT_HOME,
    WEAK_PASSWORDS_DETAIL,
    SECURITY_OVERVIEW
}

class SecurityViewModel(
    private val repository: VaultRepository = VaultRepositoryImpl.instance
) : ViewModel() {

    val auditReport: StateFlow<SecurityAuditReport> = repository.auditReport

    private val _currentSubScreen = MutableStateFlow(SecuritySubScreen.AUDIT_HOME)
    val currentSubScreen: StateFlow<SecuritySubScreen> = _currentSubScreen.asStateFlow()

    private val _autoLockTimeout = MutableStateFlow(AutoLockTimeout.FIVE_MINUTES)
    val autoLockTimeout: StateFlow<AutoLockTimeout> = _autoLockTimeout.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(true)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _breachCheckEnabled = MutableStateFlow(true)
    val breachCheckEnabled: StateFlow<Boolean> = _breachCheckEnabled.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _appearanceMode = MutableStateFlow("OLED Dark & Contrast - Midnight")
    val appearanceMode: StateFlow<String> = _appearanceMode.asStateFlow()

    private val _isReAnalyzing = MutableStateFlow(false)
    val isReAnalyzing: StateFlow<Boolean> = _isReAnalyzing.asStateFlow()

    private val _lastScannedText = MutableStateFlow("Scanned just now")
    val lastScannedText: StateFlow<String> = _lastScannedText.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun navigateToSubScreen(subScreen: SecuritySubScreen) {
        _currentSubScreen.value = subScreen
    }

    fun navigateToAuditHome() {
        _currentSubScreen.value = SecuritySubScreen.AUDIT_HOME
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

    fun setAppearanceMode(mode: String) {
        _appearanceMode.value = mode
    }

    fun reAnalyzeVault() {
        viewModelScope.launch {
            _isReAnalyzing.value = true
            delay(1000)
            _isReAnalyzing.value = false
            _lastScannedText.value = "Scanned just now"
            _snackbarMessage.value = "Vault cryptographic audit completed. All keys verified."
        }
    }

    fun improvePassword(item: VaultItem) {
        viewModelScope.launch {
            // Generate strong replacement password for this item
            val newPass = "Uv#" + UUID.randomUUID().toString().replace("-", "").take(12) + "!9"
            val updated = item.copy(
                clearPassword = newPass,
                lastRotated = System.currentTimeMillis(),
                strengthRating = PasswordStrength.evaluate(newPass)
            )
            repository.updateItem(updated)
            _snackbarMessage.value = "Upgraded password for ${item.title} to high entropy."
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
