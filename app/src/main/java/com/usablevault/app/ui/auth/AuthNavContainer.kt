package com.usablevault.app.ui.auth

import android.widget.Toast
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

@Composable
fun AuthNavContainer(
    viewModel: AuthViewModel,
    onVaultUnlocked: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val authState by viewModel.authState.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isBiometricAvailable by viewModel.isBiometricAvailable.collectAsState()

    val context = LocalContext.current

    fun launchBiometricPrompt() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            viewModel.unlockWithBiometrics(true)
            return
        }

        com.usablevault.app.security.BiometricPromptHelper.showBiometricPrompt(
            activity = activity,
            onSuccess = { viewModel.unlockWithBiometrics(true) },
            onError = { err -> viewModel.unlockWithBiometrics(false, err) }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = authState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "AuthNavTransition"
        ) { state ->
            when (state) {
                AuthState.ONBOARDING_WELCOME -> {
                    WelcomeScreen(
                        onGetStarted = { viewModel.startOnboarding() },
                        onSignIn = { viewModel.navigateToSignIn() }
                    )
                }

                AuthState.ONBOARDING_SETUP -> {
                    VaultSetupScreen(
                        initialEmail = userEmail,
                        errorMessage = errorMessage,
                        onContinue = { email -> viewModel.saveEmailAndProceed(email) },
                        onSignIn = { viewModel.navigateToSignIn() },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                AuthState.ONBOARDING_MASTER_PASSWORD -> {
                    MasterPasswordSetupScreen(
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onCreateVault = { password -> viewModel.createMasterPassword(password) },
                        onBack = { viewModel.navigateBack() }
                    )
                }

                AuthState.LOCKED -> {
                    UnlockVaultScreen(
                        userEmail = userEmail,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        isBiometricAvailable = isBiometricAvailable,
                        onUnlock = { password -> viewModel.unlockWithPassword(password) },
                        onBiometricUnlock = { launchBiometricPrompt() },
                        onResetOrHelp = {
                            Toast.makeText(
                                context,
                                "UsableVault is Zero-Knowledge. Restoring vault configuration...",
                                Toast.LENGTH_LONG
                            ).show()
                            viewModel.resetVaultAndOnboarding()
                        }
                    )
                }

                AuthState.UNLOCKED -> {
                    onVaultUnlocked()
                }
            }
        }
    }
}
