package com.usablevault.app.ssh

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usablevault.app.domain.model.VaultItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SshViewModel(
    private val hostKeyRepository: SshHostKeyRepository = SshHostKeyRepositoryImpl(),
    private val transport: SshTransport = SshTransportImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SshTerminalUiState())
    val uiState: StateFlow<SshTerminalUiState> = _uiState.asStateFlow()

    private var outputCollectJob: Job? = null

    private var currentVmId: String = ""
    private var currentHost: String = ""
    private var currentPort: Int = 22
    private var currentUsername: String = ""
    private var currentPassword: String = ""
    private var currentTitle: String = ""

    init {
        observeTransportOutput()
    }

    private fun observeTransportOutput() {
        outputCollectJob?.cancel()
        outputCollectJob = viewModelScope.launch {
            transport.outputFlow.collect { text ->
                _uiState.update { state ->
                    state.copy(outputText = state.outputText + text)
                }
            }
        }
    }

    fun startConnection(item: VaultItem) {
        val host = item.hostOrIp.ifEmpty { item.domain }
        val itemPort = item.port
        val port = if (itemPort != null && itemPort > 0) itemPort else 22
        val username = item.username
        val password = item.clearPassword

        startConnection(
            vmId = item.id,
            host = host,
            port = port,
            username = username,
            password = password,
            vmTitle = item.title
        )
    }

    fun startConnection(
        vmId: String,
        host: String,
        port: Int = 22,
        username: String,
        password: String,
        vmTitle: String = ""
    ) {
        currentVmId = vmId
        currentHost = host
        currentPort = if (port <= 0) 22 else port
        currentUsername = username
        currentPassword = password
        currentTitle = vmTitle.ifEmpty { host }

        _uiState.update {
            SshTerminalUiState(
                connectionState = SshConnectionState.CONNECTING,
                vmTitle = currentTitle,
                host = currentHost,
                port = currentPort,
                username = currentUsername,
                outputText = "Connecting to $currentUsername@$currentHost:$currentPort...\n"
            )
        }

        viewModelScope.launch {
            val result = transport.connect(
                vmId = currentVmId,
                host = currentHost,
                port = currentPort,
                username = currentUsername,
                password = currentPassword,
                hostKeyRepository = hostKeyRepository
            )

            handleConnectResult(result)
        }
    }

    private fun handleConnectResult(result: SshConnectResult) {
        when (result) {
            is SshConnectResult.Success -> {
                currentPassword = ""
                _uiState.update {
                    it.copy(
                        connectionState = SshConnectionState.CONNECTED,
                        outputText = it.outputText + "Connected successfully.\n\n"
                    )
                }
            }
            is SshConnectResult.TofuRequired -> {
                _uiState.update {
                    it.copy(
                        connectionState = SshConnectionState.TOFU_APPROVAL_REQUIRED,
                        pendingHostKeyInfo = result.hostKeyInfo,
                        outputText = it.outputText + "Host key verification required.\n"
                    )
                }
            }
            is SshConnectResult.FingerprintMismatch -> {
                currentPassword = ""
                _uiState.update {
                    it.copy(
                        connectionState = SshConnectionState.FINGERPRINT_MISMATCH,
                        pendingHostKeyInfo = result.pendingHostKeyInfo,
                        storedHostKeyInfo = result.storedHostKeyInfo,
                        errorMessage = "WARNING: REMOTE HOST IDENTIFICATION HAS CHANGED!",
                        outputText = it.outputText + "ERROR: Host key mismatch detected!\n"
                    )
                }
            }
            is SshConnectResult.Error -> {
                currentPassword = ""
                _uiState.update {
                    it.copy(
                        connectionState = SshConnectionState.ERROR,
                        errorMessage = result.message,
                        outputText = it.outputText + "Connection failed: ${result.message}\n"
                    )
                }
            }
        }
    }

    fun approveTofuHostKey() {
        val pendingInfo = _uiState.value.pendingHostKeyInfo ?: return
        viewModelScope.launch {
            hostKeyRepository.saveHostKey(pendingInfo)
            _uiState.update {
                it.copy(
                    connectionState = SshConnectionState.CONNECTING,
                    pendingHostKeyInfo = null,
                    outputText = it.outputText + "Host key trusted. Connecting...\n"
                )
            }
            val result = transport.connect(
                vmId = currentVmId,
                host = currentHost,
                port = currentPort,
                username = currentUsername,
                password = currentPassword,
                hostKeyRepository = hostKeyRepository
            )
            handleConnectResult(result)
        }
    }

    fun rejectTofuHostKey() {
        currentPassword = ""
        transport.disconnect()
        _uiState.update {
            it.copy(
                connectionState = SshConnectionState.DISCONNECTED,
                pendingHostKeyInfo = null,
                outputText = it.outputText + "Connection aborted by user (Host key rejected).\n"
            )
        }
    }

    fun dismissMismatchWarning() {
        currentPassword = ""
        transport.disconnect()
        _uiState.update {
            it.copy(
                connectionState = SshConnectionState.DISCONNECTED,
                pendingHostKeyInfo = null,
                storedHostKeyInfo = null,
                outputText = it.outputText + "Connection aborted due to host key mismatch.\n"
            )
        }
    }

    fun updateCommandInput(input: String) {
        _uiState.update { it.copy(commandInput = input) }
    }

    fun sendCommand(command: String = _uiState.value.commandInput) {
        val cmdText = command.trim()
        if (cmdText.isEmpty()) return
        if (_uiState.value.connectionState != SshConnectionState.CONNECTED) return

        _uiState.update {
            it.copy(
                outputText = it.outputText + "$ " + cmdText + "\n",
                commandInput = ""
            )
        }

        viewModelScope.launch {
            val sent = transport.sendCommand(cmdText)
            if (!sent) {
                _uiState.update {
                    it.copy(outputText = it.outputText + "[Failed to send command]\n")
                }
            }
        }
    }

    fun clearOutput() {
        _uiState.update { it.copy(outputText = "") }
    }

    fun disconnect() {
        currentPassword = ""
        transport.disconnect()
        _uiState.update {
            it.copy(
                connectionState = SshConnectionState.DISCONNECTED,
                outputText = it.outputText + "\nDisconnected from host.\n"
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        currentPassword = ""
        disconnect()
    }
}
