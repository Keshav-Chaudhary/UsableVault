package com.usablevault.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usablevault.app.ui.auth.AuthNavContainer
import com.usablevault.app.ui.auth.AuthViewModel
import com.usablevault.app.ui.security.SecurityViewModel
import com.usablevault.app.ui.theme.UsableVaultTheme
import com.usablevault.app.ui.vault.VaultMainContainer
import com.usablevault.app.ui.vault.VaultViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isDebug = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debugScreenshotAllowed = isDebug && intent?.getBooleanExtra("ALLOW_SCREENSHOT_DEBUG", false) == true
        if (!debugScreenshotAllowed) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge()
        setContent {
            val authViewModel: AuthViewModel = viewModel()
            val vaultViewModel: VaultViewModel = viewModel()
            val securityViewModel: SecurityViewModel = viewModel()

            val context = androidx.compose.ui.platform.LocalContext.current
            androidx.compose.runtime.LaunchedEffect(Unit) {
                securityViewModel.attachPreferences(context.getSharedPreferences("usable_vault_auth_prefs", android.content.Context.MODE_PRIVATE))
            }

            val appearanceMode by securityViewModel.appearanceMode.collectAsState()
            val textScale by securityViewModel.textScale.collectAsState()
            val reduceMotion by securityViewModel.reduceMotion.collectAsState()

            UsableVaultTheme(
                appearanceMode = appearanceMode,
                textScale = textScale,
                reduceMotion = reduceMotion
            ) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AuthNavContainer(
                        viewModel = authViewModel,
                        onVaultUnlocked = {
                            VaultMainContainer(
                                viewModel = vaultViewModel,
                                securityViewModel = securityViewModel,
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
