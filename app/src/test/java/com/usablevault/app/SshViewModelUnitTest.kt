package com.usablevault.app

import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.ssh.SshConnectResult
import com.usablevault.app.ssh.SshConnectionState
import com.usablevault.app.ssh.SshHostKeyInfo
import com.usablevault.app.ssh.SshHostKeyRepository
import com.usablevault.app.ssh.SshHostKeyRepositoryImpl
import com.usablevault.app.ssh.SshTransport
import com.usablevault.app.ssh.SshViewModel
import com.usablevault.app.ssh.stripAnsiEscapeCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeSshTransport(
    var simulatedFingerprint: String = "SHA256:fakeFingerprint12345",
    var simulatedKeyType: String = "ssh-rsa",
    var simulatedConnectResult: SshConnectResult? = null,
    var shouldFailConnection: Boolean = false
) : SshTransport {

    private val _outputFlow = MutableSharedFlow<String>(extraBufferCapacity = 64)
    override val outputFlow: SharedFlow<String> = _outputFlow.asSharedFlow()

    @Volatile
    override var isConnected: Boolean = false

    var disconnectCalled = false
    val sentCommands = mutableListOf<String>()

    override suspend fun connect(
        vmId: String,
        host: String,
        port: Int,
        username: String,
        password: String,
        hostKeyRepository: SshHostKeyRepository
    ): SshConnectResult {
        simulatedConnectResult?.let { return it }

        if (shouldFailConnection) {
            return SshConnectResult.Error("Network unreachable")
        }

        val currentInfo = SshHostKeyInfo(
            vmId = vmId,
            host = host,
            fingerprintSha256 = simulatedFingerprint,
            keyType = simulatedKeyType
        )

        val storedInfo = hostKeyRepository.getHostKey(vmId, host)
        if (storedInfo == null) {
            return SshConnectResult.TofuRequired(currentInfo)
        }

        if (storedInfo.fingerprintSha256 != simulatedFingerprint) {
            return SshConnectResult.FingerprintMismatch(
                pendingHostKeyInfo = currentInfo,
                storedHostKeyInfo = storedInfo
            )
        }

        isConnected = true
        return SshConnectResult.Success
    }

    override suspend fun sendCommand(command: String): Boolean {
        if (!isConnected) return false
        sentCommands.add(command)
        _outputFlow.emit("output of $command\n")
        return true
    }

    override fun disconnect() {
        isConnected = false
        disconnectCalled = true
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SshViewModelUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testItem = VaultItem(
        id = "vm-test-1",
        title = "Test Linux Server",
        hostOrIp = "192.168.1.50",
        username = "admin",
        clearPassword = "secretPassword123",
        port = 22
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateIsIdle() {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport()
        val viewModel = SshViewModel(repository, transport)

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.IDLE, state.connectionState)
        assertEquals("", state.outputText)
        assertNull(state.pendingHostKeyInfo)
        assertNull(state.storedHostKeyInfo)
    }

    @Test
    fun testConnectTriggersTofuApprovalWhenHostKeyNotSaved() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:abc123Fingerprint")
        val viewModel = SshViewModel(repository, transport)

        viewModel.startConnection(testItem)

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.TOFU_APPROVAL_REQUIRED, state.connectionState)
        assertNotNull(state.pendingHostKeyInfo)
        assertEquals("vm-test-1", state.pendingHostKeyInfo?.vmId)
        assertEquals("192.168.1.50", state.pendingHostKeyInfo?.host)
        assertEquals("SHA256:abc123Fingerprint", state.pendingHostKeyInfo?.fingerprintSha256)
    }

    @Test
    fun testApproveTofuSavesHostKeyAndConnects() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:abc123Fingerprint")
        val viewModel = SshViewModel(repository, transport)

        viewModel.startConnection(testItem)
        assertEquals(SshConnectionState.TOFU_APPROVAL_REQUIRED, viewModel.uiState.value.connectionState)

        viewModel.approveTofuHostKey()

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.CONNECTED, state.connectionState)
        assertNull(state.pendingHostKeyInfo)

        val savedKey = repository.getHostKey("vm-test-1", "192.168.1.50")
        assertNotNull(savedKey)
        assertEquals("SHA256:abc123Fingerprint", savedKey?.fingerprintSha256)
    }

    @Test
    fun testConnectDirectlyWhenHostKeyMatches() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:matchingFingerprint99")

        repository.saveHostKey(
            SshHostKeyInfo(
                vmId = "vm-test-1",
                host = "192.168.1.50",
                fingerprintSha256 = "SHA256:matchingFingerprint99",
                keyType = "ssh-rsa"
            )
        )

        val viewModel = SshViewModel(repository, transport)
        viewModel.startConnection(testItem)

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.CONNECTED, state.connectionState)
        assertNull(state.pendingHostKeyInfo)
    }

    @Test
    fun testConnectTriggersFingerprintMismatchWhenHostKeyDiffers() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:newUntrustedFingerprint")

        repository.saveHostKey(
            SshHostKeyInfo(
                vmId = "vm-test-1",
                host = "192.168.1.50",
                fingerprintSha256 = "SHA256:oldOriginalFingerprint",
                keyType = "ssh-rsa"
            )
        )

        val viewModel = SshViewModel(repository, transport)
        viewModel.startConnection(testItem)

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.FINGERPRINT_MISMATCH, state.connectionState)
        assertEquals("SHA256:oldOriginalFingerprint", state.storedHostKeyInfo?.fingerprintSha256)
        assertEquals("SHA256:newUntrustedFingerprint", state.pendingHostKeyInfo?.fingerprintSha256)

        viewModel.dismissMismatchWarning()
        assertEquals(SshConnectionState.DISCONNECTED, viewModel.uiState.value.connectionState)
    }

    @Test
    fun testRejectTofuAbortsConnection() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport()
        val viewModel = SshViewModel(repository, transport)

        viewModel.startConnection(testItem)
        assertEquals(SshConnectionState.TOFU_APPROVAL_REQUIRED, viewModel.uiState.value.connectionState)

        viewModel.rejectTofuHostKey()

        val state = viewModel.uiState.value
        assertEquals(SshConnectionState.DISCONNECTED, state.connectionState)
        assertNull(state.pendingHostKeyInfo)
        assertTrue(transport.disconnectCalled)
    }

    @Test
    fun testSendCommandInConnectedStateUpdatesOutput() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:trustKey")

        repository.saveHostKey(
            SshHostKeyInfo(
                vmId = "vm-test-1",
                host = "192.168.1.50",
                fingerprintSha256 = "SHA256:trustKey",
                keyType = "ssh-rsa"
            )
        )

        val viewModel = SshViewModel(repository, transport)
        viewModel.startConnection(testItem)
        assertEquals(SshConnectionState.CONNECTED, viewModel.uiState.value.connectionState)

        viewModel.sendCommand("uname -a")

        assertEquals(1, transport.sentCommands.size)
        assertEquals("uname -a", transport.sentCommands[0])
        assertTrue(viewModel.uiState.value.outputText.contains("$ uname -a"))
        assertTrue(viewModel.uiState.value.outputText.contains("output of uname -a"))
    }

    @Test
    fun testClearOutput() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport()
        val viewModel = SshViewModel(repository, transport)

        viewModel.startConnection(testItem)
        assertTrue(viewModel.uiState.value.outputText.isNotEmpty())

        viewModel.clearOutput()
        assertEquals("", viewModel.uiState.value.outputText)
    }

    @Test
    fun testDisconnectCleansUpResources() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:key")

        repository.saveHostKey(
            SshHostKeyInfo(
                vmId = "vm-test-1",
                host = "192.168.1.50",
                fingerprintSha256 = "SHA256:key",
                keyType = "ssh-rsa"
            )
        )

        val viewModel = SshViewModel(repository, transport)
        viewModel.startConnection(testItem)
        assertEquals(SshConnectionState.CONNECTED, viewModel.uiState.value.connectionState)

        viewModel.disconnect()

        assertEquals(SshConnectionState.DISCONNECTED, viewModel.uiState.value.connectionState)
        assertTrue(transport.disconnectCalled)
    }

    @Test
    fun testStripAnsiEscapeCodes() {
        val raw = "\u001B[31mRed Text\u001B[0m\r\nLine2\rLine3"
        val cleaned = stripAnsiEscapeCodes(raw)
        assertEquals("Red Text\nLine2\nLine3", cleaned)
    }

    @Test
    fun testPasswordClearingOnSuccessDisconnectAndError() = runTest {
        val repository = SshHostKeyRepositoryImpl { null }
        val transport = FakeSshTransport(simulatedFingerprint = "SHA256:key")

        repository.saveHostKey(
            SshHostKeyInfo(
                vmId = "vm-test-1",
                host = "192.168.1.50",
                fingerprintSha256 = "SHA256:key",
                keyType = "ssh-rsa"
            )
        )

        val viewModel = SshViewModel(repository, transport)
        val passwordField = SshViewModel::class.java.getDeclaredField("currentPassword").apply { isAccessible = true }

        viewModel.startConnection(testItem)
        assertEquals(SshConnectionState.CONNECTED, viewModel.uiState.value.connectionState)
        assertEquals("", passwordField.get(viewModel))

        viewModel.disconnect()
        assertEquals("", passwordField.get(viewModel))

        val failingTransport = FakeSshTransport(shouldFailConnection = true)
        val failingViewModel = SshViewModel(repository, failingTransport)
        failingViewModel.startConnection(testItem)
        assertEquals(SshConnectionState.ERROR, failingViewModel.uiState.value.connectionState)
        assertEquals("", passwordField.get(failingViewModel))
    }
}
