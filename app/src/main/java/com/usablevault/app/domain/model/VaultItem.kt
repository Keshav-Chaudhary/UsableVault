package com.usablevault.app.domain.model

import java.util.UUID

data class VaultItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val domain: String = "",
    val username: String = "",
    val encryptedPassword: String = "",
    val clearPassword: String = "",
    val category: VaultCategory = VaultCategory.LOGINS,
    val folder: VaultFolder = VaultFolder.PERSONAL,
    val strengthRating: PasswordStrength = PasswordStrength.evaluate(clearPassword),
    val lastRotated: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val notes: String = "",
    val cardDetails: CardDetails? = null,
    val passkeyDetails: PasskeyDetails? = null,
    val totpSecret: String? = null,
    val previousPassword: String? = null,
    val isExposedInBreach: Boolean = false,
    val isReused: Boolean = false,
    val credentialType: VaultCredentialType = VaultCredentialType.LOGIN,
    val hostOrIp: String = "",
    val port: Int? = null,
    val protocol: String? = null
)
