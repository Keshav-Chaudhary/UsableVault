package com.usablevault.app.domain.model

enum class VaultCategory(val displayName: String) {
    ALL("All Items"),
    LOGINS("Logins"),
    CARDS("Cards"),
    PASSKEYS("Passkeys"),
    SECURE_NOTES("Secure Notes")
}
