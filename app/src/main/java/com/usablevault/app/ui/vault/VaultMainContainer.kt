package com.usablevault.app.ui.vault

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.ui.security.SecurityAuditScreen
import com.usablevault.app.ui.security.SecurityOverviewScreen
import com.usablevault.app.ui.security.SecuritySubScreen
import com.usablevault.app.ui.security.SecurityViewModel
import com.usablevault.app.ui.security.SettingsScreen
import com.usablevault.app.ui.security.WeakPasswordsDetailScreen

@Composable
fun VaultMainContainer(
    viewModel: VaultViewModel,
    securityViewModel: SecurityViewModel = viewModel(),
    onLockVault: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(VaultTab.VAULT) }
    var generatorForField by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var sshItem by remember { mutableStateOf<VaultItem?>(null) }

    val selectedItem by viewModel.selectedItem.collectAsState()
    val showAddEdit by viewModel.showAddEdit.collectAsState()
    val editingItem by viewModel.editingItem.collectAsState()
    val showPasswordGenerator by viewModel.showPasswordGenerator.collectAsState()
    val showSavedDialog by viewModel.showPasswordSavedDialog.collectAsState()
    val lastSavedTitle by viewModel.lastSavedTitle.collectAsState()
    val showDeleteConfirmation by viewModel.showDeleteConfirmation.collectAsState()
    val deletingItem by viewModel.deletingItem.collectAsState()

    val currentSecuritySubScreen by securityViewModel.currentSubScreen.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            // 0. SSH Terminal Screen
            sshItem != null -> {
                SshTerminalScreen(
                    item = sshItem!!,
                    onBack = { sshItem = null }
                )
            }

            // 1. Password Generator Overlay Screen
            showPasswordGenerator -> {
                PasswordGeneratorScreen(
                    viewModel = viewModel,
                    onUsePassword = generatorForField,
                    onClose = {
                        generatorForField = null
                        viewModel.closePasswordGenerator()
                    }
                )
            }

            // 2. Add / Edit Credential Screen
            showAddEdit -> {
                AddEditCredentialScreen(
                    itemToEdit = editingItem,
                    onSave = { id, title, domain, username, clearPassword, category, folder, notes, credentialType, hostOrIp, port, protocol ->
                        viewModel.saveCredential(
                            id = id,
                            title = title,
                            domain = domain,
                            username = username,
                            clearPassword = clearPassword,
                            category = category,
                            folder = folder,
                            notes = notes,
                            credentialType = credentialType,
                            hostOrIp = hostOrIp,
                            port = port,
                            protocol = protocol
                        )
                    },
                    onOpenGenerator = {
                        generatorForField = null
                        viewModel.openPasswordGenerator()
                    },
                    onCancel = { viewModel.closeAddEdit() }
                )
            }

            // 3. Credential Detail Screen
            selectedItem != null -> {
                CredentialDetailScreen(
                    item = selectedItem!!,
                    viewModel = viewModel,
                    onBack = { viewModel.selectItem(null) },
                    onEdit = { item -> viewModel.openEditCredential(item) },
                    onDelete = { item -> viewModel.openDeleteConfirmation(item) },
                    onCheckWeakPassword = {
                        viewModel.selectItem(null)
                        selectedTab = VaultTab.SECURITY
                        securityViewModel.navigateToSubScreen(SecuritySubScreen.WEAK_PASSWORDS_DETAIL)
                    },
                    onConnectSsh = { item -> sshItem = item }
                )
            }

            // 4. Tab Views
            else -> {
                when (selectedTab) {
                    VaultTab.VAULT -> {
                        VaultHomeScreen(
                            viewModel = viewModel,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onSelectItem = { item -> viewModel.selectItem(item) },
                            onAddPasswordClicked = { viewModel.openAddCredential() },
                            onLockClicked = onLockVault
                        )
                    }

                    VaultTab.SEARCH -> {
                        Scaffold(
                            bottomBar = {
                                VaultBottomNavigation(
                                    selectedTab = selectedTab,
                                    onTabSelected = { selectedTab = it }
                                )
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding)) {
                                SearchScreen(
                                    viewModel = viewModel,
                                    onSelectItem = { item -> viewModel.selectItem(item) }
                                )
                            }
                        }
                    }

                    VaultTab.SECURITY -> {
                        when (currentSecuritySubScreen) {
                            SecuritySubScreen.AUDIT_HOME -> {
                                SecurityAuditScreen(
                                    viewModel = securityViewModel,
                                    selectedTab = selectedTab,
                                    onTabSelected = {
                                        securityViewModel.navigateToAuditHome()
                                        selectedTab = it
                                    },
                                    onNavigateToWeakPasswords = {
                                        securityViewModel.navigateToSubScreen(SecuritySubScreen.WEAK_PASSWORDS_DETAIL)
                                    },
                                    onNavigateToOverview = {
                                        securityViewModel.navigateToSubScreen(SecuritySubScreen.SECURITY_OVERVIEW)
                                    },
                                    onNavigateToSearch = {
                                        selectedTab = VaultTab.SEARCH
                                    }
                                )
                            }

                            SecuritySubScreen.WEAK_PASSWORDS_DETAIL -> {
                                WeakPasswordsDetailScreen(
                                    viewModel = securityViewModel,
                                    onBackClicked = {
                                        securityViewModel.navigateToAuditHome()
                                    }
                                )
                            }

                            SecuritySubScreen.SECURITY_OVERVIEW -> {
                                SecurityOverviewScreen(
                                    viewModel = securityViewModel,
                                    onBackClicked = {
                                        securityViewModel.navigateToAuditHome()
                                    },
                                    onNavigateToWeakPasswords = {
                                        securityViewModel.navigateToSubScreen(SecuritySubScreen.WEAK_PASSWORDS_DETAIL)
                                    }
                                )
                            }
                        }
                    }

                    VaultTab.SETTINGS -> {
                        SettingsScreen(
                            viewModel = securityViewModel,
                            selectedTab = selectedTab,
                            onTabSelected = {
                                securityViewModel.navigateToSettingsMain()
                                securityViewModel.navigateToAuditHome()
                                selectedTab = it
                            },
                            onNavigateToSearch = {
                                selectedTab = VaultTab.SEARCH
                            },
                            onLockVault = onLockVault
                        )
                    }
                }
            }
        }

        // Dialogs
        if (showSavedDialog) {
            PasswordSavedDialog(
                itemTitle = lastSavedTitle,
                onViewCredential = { viewModel.viewSavedCredential() },
                onDone = { viewModel.dismissPasswordSavedDialog() }
            )
        }

        if (showDeleteConfirmation && deletingItem != null) {
            DeleteConfirmationDialog(
                item = deletingItem!!,
                onConfirmDelete = { viewModel.confirmDelete() },
                onDismiss = { viewModel.dismissDeleteConfirmation() }
            )
        }
    }
}
