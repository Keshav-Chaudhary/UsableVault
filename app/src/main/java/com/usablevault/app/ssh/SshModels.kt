package com.usablevault.app.ssh

enum class SshConnectionState {
    IDLE,
    CONNECTING,
    TOFU_APPROVAL_REQUIRED,
    FINGERPRINT_MISMATCH,
    CONNECTED,
    DISCONNECTED,
    ERROR
}

data class SshHostKeyInfo(
    val vmId: String,
    val host: String,
    val fingerprintSha256: String,
    val keyType: String
)

data class SshTerminalUiState(
    val connectionState: SshConnectionState = SshConnectionState.IDLE,
    val outputText: String = "",
    val pendingHostKeyInfo: SshHostKeyInfo? = null,
    val storedHostKeyInfo: SshHostKeyInfo? = null,
    val errorMessage: String? = null,
    val vmTitle: String = "",
    val host: String = "",
    val port: Int = 22,
    val username: String = "",
    val commandInput: String = ""
)
