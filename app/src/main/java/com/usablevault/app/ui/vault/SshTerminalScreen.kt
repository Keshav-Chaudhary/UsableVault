package com.usablevault.app.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.PowerOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.ssh.SshConnectionState
import com.usablevault.app.ssh.SshViewModel
import com.usablevault.app.ui.components.BadgeStatus
import com.usablevault.app.ui.components.UsableVaultBadge
import com.usablevault.app.ui.theme.UsableVaultTheme

@Composable
fun SshTerminalScreen(
    item: VaultItem,
    onBack: () -> Unit,
    sshViewModel: SshViewModel = viewModel()
) {
    val uiState by sshViewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(item.id) {
        if (uiState.connectionState == SshConnectionState.IDLE) {
            sshViewModel.startConnection(item)
        }
    }

    LaunchedEffect(uiState.outputText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            sshViewModel.disconnect()
                            onBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back from SSH Terminal",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = uiState.vmTitle.ifEmpty { item.title },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.username}@${uiState.host}:${uiState.port}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (badgeText, badgeStatus) = when (uiState.connectionState) {
                        SshConnectionState.CONNECTED -> "CONNECTED" to BadgeStatus.SUCCESS
                        SshConnectionState.CONNECTING -> "CONNECTING" to BadgeStatus.WARNING
                        SshConnectionState.TOFU_APPROVAL_REQUIRED -> "APPROVAL REQ" to BadgeStatus.WARNING
                        SshConnectionState.FINGERPRINT_MISMATCH -> "MISMATCH" to BadgeStatus.DANGER
                        SshConnectionState.ERROR -> "ERROR" to BadgeStatus.DANGER
                        SshConnectionState.DISCONNECTED -> "DISCONNECTED" to BadgeStatus.INFO
                        SshConnectionState.IDLE -> "IDLE" to BadgeStatus.INFO
                    }

                    UsableVaultBadge(text = badgeText, status = badgeStatus)

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = { sshViewModel.clearOutput() }) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = "Clear Terminal Output",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(onClick = { sshViewModel.disconnect() }) {
                        Icon(
                            imageVector = Icons.Rounded.PowerOff,
                            contentDescription = "Disconnect SSH Session",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Terminal Screen Output Container
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0D1117)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = uiState.outputText.ifEmpty { "Ready...\n" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = Color(0xFF00FF66), // Retro matrix terminal green
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Command Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.commandInput,
                    onValueChange = { sshViewModel.updateCommandInput(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = if (uiState.connectionState == SshConnectionState.CONNECTED) "Enter command..." else "Not connected",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Text(
                            text = "$",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        )
                    },
                    enabled = (uiState.connectionState == SshConnectionState.CONNECTED),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { sshViewModel.sendCommand() }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { sshViewModel.sendCommand() },
                    enabled = (uiState.connectionState == SshConnectionState.CONNECTED && uiState.commandInput.isNotBlank()),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Command",
                        tint = if (uiState.connectionState == SshConnectionState.CONNECTED && uiState.commandInput.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
        }
    }

    // TOFU Host Key Fingerprint Approval Dialog
    if (uiState.connectionState == SshConnectionState.TOFU_APPROVAL_REQUIRED && uiState.pendingHostKeyInfo != null) {
        val pendingInfo = uiState.pendingHostKeyInfo!!
        AlertDialog(
            onDismissRequest = { sshViewModel.rejectTofuHostKey() },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Host Key Verification Shield",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Host Key Verification (TOFU)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "The authenticity of host '${pendingInfo.host}' can't be established.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This is your first time connecting to this server. Please verify the host key fingerprint before trusting:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "KEY TYPE: ${pendingInfo.keyType}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "SHA-256 FINGERPRINT:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pendingInfo.fingerprintSha256,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sshViewModel.approveTofuHostKey() }) {
                    Text(text = "Trust & Connect", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sshViewModel.rejectTofuHostKey() }) {
                    Text(text = "Cancel")
                }
            }
        )
    }

    // Fingerprint Mismatch Warning Dialog
    if (uiState.connectionState == SshConnectionState.FINGERPRINT_MISMATCH) {
        val storedInfo = uiState.storedHostKeyInfo
        val pendingInfo = uiState.pendingHostKeyInfo
        AlertDialog(
            onDismissRequest = { sshViewModel.dismissMismatchWarning() },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Fingerprint Mismatch Warning",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "SECURITY WARNING: Host Key Mismatch!",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Column {
                    Text(
                        text = "WARNING: REMOTE HOST IDENTIFICATION HAS CHANGED!",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Someone could be eavesdropping or performing a Man-in-the-Middle (MITM) attack. Connection has been aborted to protect your security.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "STORED FINGERPRINT:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = storedInfo?.fingerprintSha256 ?: "Unknown",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "RECEIVED FINGERPRINT:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = pendingInfo?.fingerprintSha256 ?: "Unknown",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sshViewModel.dismissMismatchWarning() }) {
                    Text(text = "Abort Connection", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Preview(name = "SSH Terminal Screen", showBackground = true)
@Composable
fun SshTerminalScreenPreview() {
    UsableVaultTheme {
        SshTerminalScreen(
            item = VaultItem(
                id = "vm1",
                title = "Production Web Server",
                hostOrIp = "192.168.1.100",
                username = "admin",
                clearPassword = "secretPassword"
            ),
            onBack = {}
        )
    }
}
