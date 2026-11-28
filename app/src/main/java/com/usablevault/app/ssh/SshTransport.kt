package com.usablevault.app.ssh

import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Base64

sealed class SshConnectResult {
    data object Success : SshConnectResult()
    data class TofuRequired(val hostKeyInfo: SshHostKeyInfo) : SshConnectResult()
    data class FingerprintMismatch(
        val pendingHostKeyInfo: SshHostKeyInfo,
        val storedHostKeyInfo: SshHostKeyInfo
    ) : SshConnectResult()
    data class Error(val message: String) : SshConnectResult()
}

fun stripAnsiEscapeCodes(input: String): String {
    val ansiRegex = Regex("""\x1B(?:[@-Z\\-_]|\[[0-?]*[ -/]*[@-~])""")
    return input.replace(ansiRegex, "").replace("\r\n", "\n").replace("\r", "\n")
}

interface SshTransport {
    val outputFlow: SharedFlow<String>
    val isConnected: Boolean

    suspend fun connect(
        vmId: String,
        host: String,
        port: Int,
        username: String,
        password: String,
        hostKeyRepository: SshHostKeyRepository
    ): SshConnectResult

    suspend fun sendCommand(command: String): Boolean
    fun disconnect()
}

class SshTransportImpl : SshTransport {

    private var session: Session? = null
    private var channel: ChannelShell? = null
    private var shellOutputStream: OutputStream? = null
    private var shellInputStream: InputStream? = null

    private val _outputFlow = MutableSharedFlow<String>(extraBufferCapacity = 128)
    override val outputFlow: SharedFlow<String> = _outputFlow.asSharedFlow()

    private var readJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile
    override var isConnected: Boolean = false
        private set

    override suspend fun connect(
        vmId: String,
        host: String,
        port: Int,
        username: String,
        password: String,
        hostKeyRepository: SshHostKeyRepository
    ): SshConnectResult = withContext(Dispatchers.IO) {
        disconnect()

        try {
            val jsch = JSch()
            val sshSession = jsch.getSession(username, host, if (port <= 0) 22 else port)
            sshSession.setPassword(password)
            sshSession.setConfig("StrictHostKeyChecking", "no")
            sshSession.connect(10000)

            val hostKey = sshSession.hostKey
            val rawKeyBytes = if (hostKey != null && hostKey.key != null) {
                Base64.getDecoder().decode(hostKey.key)
            } else {
                ByteArray(0)
            }

            val fingerprintSha256 = computeFingerprintSha256(rawKeyBytes)
            val keyType = hostKey?.type ?: "ssh-rsa"
            val currentInfo = SshHostKeyInfo(
                vmId = vmId,
                host = host,
                fingerprintSha256 = fingerprintSha256,
                keyType = keyType
            )

            val storedInfo = hostKeyRepository.getHostKey(vmId, host)
            if (storedInfo == null) {
                sshSession.disconnect()
                return@withContext SshConnectResult.TofuRequired(currentInfo)
            }

            if (storedInfo.fingerprintSha256 != fingerprintSha256) {
                sshSession.disconnect()
                return@withContext SshConnectResult.FingerprintMismatch(
                    pendingHostKeyInfo = currentInfo,
                    storedHostKeyInfo = storedInfo
                )
            }

            val shellChannel = sshSession.openChannel("shell") as ChannelShell
            val input = shellChannel.getInputStream()
            val output = shellChannel.getOutputStream()

            shellChannel.connect(5000)

            session = sshSession
            channel = shellChannel
            shellInputStream = input
            shellOutputStream = output
            isConnected = true

            startReadingOutput(input)

            SshConnectResult.Success
        } catch (e: Exception) {
            disconnect()
            SshConnectResult.Error(e.message ?: "Failed to connect to SSH server")
        }
    }

    private fun startReadingOutput(inputStream: InputStream) {
        readJob?.cancel()
        readJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(2048)
            try {
                while (isConnected) {
                    val bytesRead = inputStream.read(buffer)
                    if (bytesRead == -1) break
                    if (bytesRead > 0) {
                        val cleanedText = stripAnsiEscapeCodes(String(buffer, 0, bytesRead, Charsets.UTF_8))
                        _outputFlow.emit(cleanedText)
                    }
                }
            } catch (_: Exception) {
            } finally {
                isConnected = false
            }
        }
    }

    override suspend fun sendCommand(command: String): Boolean = withContext(Dispatchers.IO) {
        val os = shellOutputStream
        if (!isConnected || os == null) return@withContext false

        try {
            val cmdWithNewline = if (command.endsWith("\n")) command else "$command\n"
            os.write(cmdWithNewline.toByteArray(Charsets.UTF_8))
            os.flush()
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun disconnect() {
        isConnected = false
        readJob?.cancel()
        readJob = null

        try { shellOutputStream?.close() } catch (_: Exception) {}
        try { shellInputStream?.close() } catch (_: Exception) {}
        try { channel?.disconnect() } catch (_: Exception) {}
        try { session?.disconnect() } catch (_: Exception) {}

        shellOutputStream = null
        shellInputStream = null
        channel = null
        session = null
    }

    companion object {
        fun computeFingerprintSha256(keyBytes: ByteArray): String {
            if (keyBytes.isEmpty()) return "SHA256:unknown"
            val digest = MessageDigest.getInstance("SHA-256").digest(keyBytes)
            val base64 = Base64.getEncoder().encodeToString(digest).replace("=", "")
            return "SHA256:$base64"
        }
    }
}
