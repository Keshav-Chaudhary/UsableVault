package com.usablevault.app.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usablevault.app.security.AutoLockTimeout
import com.usablevault.app.ui.theme.CyanContainer
import com.usablevault.app.ui.theme.CyanOnContainer
import com.usablevault.app.ui.theme.DarkBackground
import com.usablevault.app.ui.theme.DarkBorder
import com.usablevault.app.ui.theme.DarkSurface
import com.usablevault.app.ui.theme.EmeraldContainer
import com.usablevault.app.ui.theme.EmeraldOnContainer
import com.usablevault.app.ui.theme.EmeraldPrimary
import com.usablevault.app.ui.theme.TextMutedDark
import com.usablevault.app.ui.theme.TextPrimaryDark
import com.usablevault.app.ui.theme.TextSecondaryDark
import com.usablevault.app.ui.theme.UsableVaultTheme
import com.usablevault.app.ui.vault.VaultBottomNavigation
import com.usablevault.app.ui.vault.VaultTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SecurityViewModel,
    selectedTab: VaultTab,
    onTabSelected: (VaultTab) -> Unit,
    onNavigateToSearch: () -> Unit
) {
    val autoLockTimeout by viewModel.autoLockTimeout.collectAsState()
    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val breachCheckEnabled by viewModel.breachCheckEnabled.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val appearanceMode by viewModel.appearanceMode.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    var showAutoLockDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = TextPrimaryDark
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = TextSecondaryDark
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldOnContainer
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        bottomBar = {
            VaultBottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header Hardware Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SECURITY PROFILE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "Preferences & Enclave",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EmeraldContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = EmeraldOnContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HARDWARE ENCRYPTED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldOnContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Profile Banner Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldOnContainer
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Demo Account",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryDark
                        )
                        Text(
                            text = "student.demo@gmail.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyanContainer
                        ) {
                            Text(
                                text = "PRO • ZERO KNOWLEDGE ENCLAVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CyanOnContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECURITY Section
            Text(
                text = "SECURITY - Level 3 / High",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMutedDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Item 1: Master Password
                    SettingsRowItem(
                        icon = Icons.Rounded.Key,
                        title = "Master Password",
                        subtitle = "Last modified 42 days ago",
                        onClick = {}
                    )

                    SettingsDivider()

                    // Item 2: Auto-lock
                    SettingsRowItem(
                        icon = Icons.Rounded.Timer,
                        title = "Auto-lock",
                        subtitle = "Vault freezes when inactive - ${autoLockTimeout.displayName}",
                        onClick = { showAutoLockDialog = true }
                    )

                    SettingsDivider()

                    // Item 3: Biometric Unlock
                    SettingsRowToggleItem(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Biometric Unlock",
                        subtitle = "Face ID / Touch ID / Fingerprint",
                        checked = biometricEnabled,
                        onCheckedChange = { viewModel.toggleBiometric(it) }
                    )

                    SettingsDivider()

                    // Item 4: Breach Check
                    SettingsRowToggleItem(
                        icon = Icons.Rounded.Shield,
                        title = "Breach Check",
                        subtitle = "Your passwords are checked against known breach data. Your actual passwords are not displayed.",
                        checked = breachCheckEnabled,
                        onCheckedChange = { viewModel.toggleBreachCheck(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // PREFERENCES Section
            Text(
                text = "PREFERENCES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMutedDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Item 1: Notifications
                    SettingsRowToggleItem(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifications",
                        subtitle = "Breach alerts, audit pings - ${if (notificationsEnabled) "Active" else "Off"}",
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.toggleNotifications(it) }
                    )

                    SettingsDivider()

                    // Item 2: Appearance
                    SettingsRowItem(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance",
                        subtitle = appearanceMode,
                        onClick = {
                            val nextMode = if (appearanceMode.contains("Midnight")) "OLED High Contrast" else "OLED Dark & Contrast - Midnight"
                            viewModel.setAppearanceMode(nextMode)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ABOUT Section
            Text(
                text = "ABOUT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMutedDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsRowItem(
                        icon = Icons.Rounded.Policy,
                        title = "Privacy Policy",
                        subtitle = "Zero-data collection commitment",
                        onClick = {}
                    )

                    SettingsDivider()

                    SettingsRowItem(
                        icon = Icons.Rounded.Info,
                        title = "Version Info",
                        subtitle = "v1.0.0 (build Team Balwan X Bozobros)",
                        onClick = {}
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footer Note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AES-256-GCM VAULT - Decryption keys reside only within this client secure enclave.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedDark
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Auto Lock Dialog
        if (showAutoLockDialog) {
            AlertDialog(
                onDismissRequest = { showAutoLockDialog = false },
                title = {
                    Text(
                        text = "Auto-Lock Timeout",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Select inactivity duration before vault freezes:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AutoLockTimeout.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setAutoLockTimeout(option)
                                        showAutoLockDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (autoLockTimeout == option),
                                    onClick = {
                                        viewModel.setAutoLockTimeout(option)
                                        showAutoLockDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = EmeraldPrimary,
                                        unselectedColor = TextMutedDark
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (autoLockTimeout == option) FontWeight.Bold else FontWeight.Normal,
                                    color = TextPrimaryDark
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAutoLockDialog = false }) {
                        Text(text = "Close", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = DarkSurface,
                titleContentColor = TextPrimaryDark,
                textContentColor = TextSecondaryDark
            )
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = TextMutedDark,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsRowToggleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = EmeraldPrimary,
                uncheckedThumbColor = TextMutedDark,
                uncheckedTrackColor = DarkBackground
            )
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(DarkBorder)
    )
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    UsableVaultTheme {
        SettingsScreen(
            viewModel = remember { SecurityViewModel() },
            selectedTab = VaultTab.SETTINGS,
            onTabSelected = {},
            onNavigateToSearch = {}
        )
    }
}
