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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        assertNull(viewModel.candidateItem.value)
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
    fun testPrepareCandidateImprovementSetsStateWithoutUpdatingRepository() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val weakItem = VaultItem(
            id = "test_weak_1",
            title = "Test Weak Login",
            clearPassword = "123",
            category = VaultCategory.LOGINS
        )
        repository.addItem(weakItem)

        viewModel.prepareCandidateImprovement(weakItem)
        testDispatcher.scheduler.advanceUntilIdle()

        val candidate = viewModel.candidateItem.value
        assertNotNull(candidate)
        assertEquals(weakItem.id, candidate!!.first.id)
        assertTrue(candidate.second.length >= 16)

        // Verify repository is NOT updated prematurely
        val repoItem = repository.getItemById("test_weak_1")
        assertNotNull(repoItem)
        assertEquals("123", repoItem!!.clearPassword)
    }

    @Test
    fun testDismissCandidateImprovementClearsStateWithoutUpdatingRepository() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val weakItem = VaultItem(
            id = "test_weak_1",
            title = "Test Weak Login",
            clearPassword = "123",
            category = VaultCategory.LOGINS
        )
        repository.addItem(weakItem)

        viewModel.prepareCandidateImprovement(weakItem)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.candidateItem.value)

        viewModel.dismissCandidateImprovement()
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify candidate state is cleared
        assertNull(viewModel.candidateItem.value)

        // Verify repository is unchanged
        val repoItem = repository.getItemById("test_weak_1")
        assertNotNull(repoItem)
        assertEquals("123", repoItem!!.clearPassword)
    }

    @Test
    fun testConfirmCandidateImprovementUpdatesRepositoryAndRetainsOldPasswordReference() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val weakItem = VaultItem(
            id = "test_weak_1",
            title = "Test Weak Login",
            clearPassword = "old_password_123",
            notes = "Existing notes",
            category = VaultCategory.LOGINS
        )
        repository.addItem(weakItem)

        viewModel.prepareCandidateImprovement(weakItem)
        testDispatcher.scheduler.advanceUntilIdle()

        val candidatePassword = viewModel.candidateItem.value!!.second

        viewModel.confirmCandidateImprovement(weakItem, candidatePassword)
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify candidate state cleared
        assertNull(viewModel.candidateItem.value)

        // Verify repository item updated with new password
        val updatedItem = repository.getItemById("test_weak_1")
        assertNotNull(updatedItem)
        assertEquals(candidatePassword, updatedItem!!.clearPassword)

        // Verify old password retained in notes
        assertTrue(updatedItem.notes.contains("Previous Password: old_password_123"))
        assertTrue(updatedItem.notes.contains("Existing notes"))
    }

    @Test
    fun testRegenerateCandidatePasswordUpdatesCandidateStateWithoutUpdatingRepository() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val weakItem = VaultItem(
            id = "test_weak_1",
            title = "Test Weak Login",
            clearPassword = "123",
            category = VaultCategory.LOGINS
        )
        repository.addItem(weakItem)

        viewModel.prepareCandidateImprovement(weakItem)
        testDispatcher.scheduler.advanceUntilIdle()

        val firstCandidatePassword = viewModel.candidateItem.value!!.second

        viewModel.regenerateCandidatePassword()
        testDispatcher.scheduler.advanceUntilIdle()

        val secondCandidatePassword = viewModel.candidateItem.value!!.second
        assertNotNull(secondCandidatePassword)
        assertNotEquals(firstCandidatePassword, secondCandidatePassword)
        assertEquals(weakItem.id, viewModel.candidateItem.value!!.first.id)

        // Repository untouched
        val repoItem = repository.getItemById("test_weak_1")
        assertNotNull(repoItem)
        assertEquals("123", repoItem!!.clearPassword)
    }
}
