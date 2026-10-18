package com.usablevault.app

import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.AutoLockTimeout
import com.usablevault.app.ui.security.SecuritySubScreen
import com.usablevault.app.ui.security.SecurityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityViewModelUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialSecurityViewModelState() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        assertEquals(SecuritySubScreen.AUDIT_HOME, viewModel.currentSubScreen.value)
        assertEquals(AutoLockTimeout.FIVE_MINUTES, viewModel.autoLockTimeout.value)
        assertTrue(viewModel.biometricEnabled.value)
        assertTrue(viewModel.breachCheckEnabled.value)
        assertTrue(viewModel.notificationsEnabled.value)
        assertEquals("OLED Dark & Contrast - Midnight", viewModel.appearanceMode.value)
        assertNotNull(viewModel.auditReport.value)
    }

    @Test
    fun testNavigationBetweenSubScreens() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        viewModel.navigateToSubScreen(SecuritySubScreen.WEAK_PASSWORDS_DETAIL)
        assertEquals(SecuritySubScreen.WEAK_PASSWORDS_DETAIL, viewModel.currentSubScreen.value)

        viewModel.navigateToSubScreen(SecuritySubScreen.SECURITY_OVERVIEW)
        assertEquals(SecuritySubScreen.SECURITY_OVERVIEW, viewModel.currentSubScreen.value)

        viewModel.navigateToAuditHome()
        assertEquals(SecuritySubScreen.AUDIT_HOME, viewModel.currentSubScreen.value)
    }

    @Test
    fun testSettingsTogglesAndUpdates() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        viewModel.setAutoLockTimeout(AutoLockTimeout.ONE_MINUTE)
        assertEquals(AutoLockTimeout.ONE_MINUTE, viewModel.autoLockTimeout.value)

        viewModel.toggleBiometric(false)
        assertFalse(viewModel.biometricEnabled.value)

        viewModel.toggleBreachCheck(false)
        assertFalse(viewModel.breachCheckEnabled.value)

        viewModel.toggleNotifications(false)
        assertFalse(viewModel.notificationsEnabled.value)

        viewModel.setAppearanceMode("OLED High Contrast")
        assertEquals("OLED High Contrast", viewModel.appearanceMode.value)
    }

    @Test
    fun testImprovePasswordInRepository() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val weakItem = VaultItem(
            id = "test_weak_1",
            title = "Test Weak Login",
            clearPassword = "123",
            category = VaultCategory.LOGINS
        )
        repository.addItem(weakItem)

        viewModel.improvePassword(weakItem)
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedItem = repository.getItemById("test_weak_1")
        assertNotNull(updatedItem)
        assertTrue(updatedItem!!.clearPassword != "123")
        assertTrue(updatedItem.clearPassword.length > 8)
    }
}
