package com.usablevault.app.ui.auth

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
    val remainingThrottleSeconds by viewModel.remainingThrottleSeconds.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = authState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "AuthNavTransition"
        ) { state ->
            when (state) {
                AuthState.ONBOARDING_WELCOME -> {
                    WelcomeScreen(
                        isSetupComplete = viewModel.isSetupComplete,
                        onGetStarted = { viewModel.startOnboarding() },
                        onSignIn = { viewModel.navigateToSignIn() }
                    )
                }

                AuthState.ONBOARDING_SETUP -> {
                    VaultSetupScreen(
                        initialEmail = userEmail,
                        errorMessage = errorMessage,
                        onContinue = { email -> viewModel.saveEmailAndProceed(email) },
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
                        remainingThrottleSeconds = remainingThrottleSeconds,
                        isBiometricAvailable = false,
                        onUnlock = { password -> viewModel.unlockWithPassword(password) },
                        onResetOrHelp = {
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
