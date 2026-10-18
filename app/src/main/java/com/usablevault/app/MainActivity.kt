package com.usablevault.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usablevault.app.ui.auth.AuthNavContainer
import com.usablevault.app.ui.auth.AuthViewModel
import com.usablevault.app.ui.theme.UsableVaultTheme
import com.usablevault.app.ui.vault.VaultMainContainer
import com.usablevault.app.ui.vault.VaultViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()
        setContent {
            UsableVaultTheme {
                val authViewModel: AuthViewModel = viewModel()
                val vaultViewModel: VaultViewModel = viewModel()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AuthNavContainer(
                        viewModel = authViewModel,
                        onVaultUnlocked = {
                            VaultMainContainer(
                                viewModel = vaultViewModel,
                                onLockVault = { authViewModel.lockVault() }
                            )
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
