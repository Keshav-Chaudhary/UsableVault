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
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.OLED_MIDNIGHT, viewModel.appearanceMode.value)
        assertEquals("OLED Dark & Contrast - Midnight", viewModel.appearanceMode.value.displayName)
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
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.OLED_MIDNIGHT, viewModel.appearanceMode.value)
    }

    @Test
    fun testSettingsSubScreenNavigation() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        assertEquals(com.usablevault.app.ui.security.SettingsSubScreen.MAIN, viewModel.currentSettingsSubScreen.value)

        viewModel.navigateToSettingsSubScreen(com.usablevault.app.ui.security.SettingsSubScreen.PRIVACY_POLICY)
        assertEquals(com.usablevault.app.ui.security.SettingsSubScreen.PRIVACY_POLICY, viewModel.currentSettingsSubScreen.value)

        viewModel.navigateToSettingsSubScreen(com.usablevault.app.ui.security.SettingsSubScreen.ABOUT)
        assertEquals(com.usablevault.app.ui.security.SettingsSubScreen.ABOUT, viewModel.currentSettingsSubScreen.value)

        viewModel.navigateToSettingsMain()
        assertEquals(com.usablevault.app.ui.security.SettingsSubScreen.MAIN, viewModel.currentSettingsSubScreen.value)
    }

    @Test
    fun testAppearanceSettingsUpdates() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        assertEquals(1.0f, viewModel.textScale.value)
        assertFalse(viewModel.reduceMotion.value)

        viewModel.setTextScale(1.15f)
        assertEquals(1.15f, viewModel.textScale.value)

        viewModel.setReduceMotion(true)
        assertTrue(viewModel.reduceMotion.value)

        viewModel.setAppearanceMode("Light")
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.LIGHT, viewModel.appearanceMode.value)
    }

    @Test
    fun testVioletAuroraAppearanceModeSelectionStatePropagationAndPersistence() {
        val repository = VaultRepositoryImpl()
        val fakePrefs = FakeSharedPreferences()
        val viewModel = SecurityViewModel(repository, fakePrefs)

        // Initial default state
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.OLED_MIDNIGHT, viewModel.appearanceMode.value)

        // Select VIOLET_AURORA enum directly
        viewModel.setAppearanceMode(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA)

        // Verify StateFlow propagation
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, viewModel.appearanceMode.value)
        assertEquals("Violet Aurora", viewModel.appearanceMode.value.displayName)

        // Verify persistence in SharedPreferences
        assertEquals("VIOLET_AURORA", fakePrefs.getString("key_appearance_mode", null))

        // Verify new ViewModel instance loads persisted VIOLET_AURORA
        val restoredViewModel = SecurityViewModel(repository, fakePrefs)
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, restoredViewModel.appearanceMode.value)

        // Verify setting by display name string "Violet Aurora"
        val freshViewModel = SecurityViewModel(repository)
        freshViewModel.setAppearanceMode("Violet Aurora")
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, freshViewModel.appearanceMode.value)
    }

    @Test
    fun testClipboardTimeoutSelection() {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        assertEquals(30, viewModel.clipboardTimeoutSeconds.value)

        viewModel.setClipboardTimeout(15)
        assertEquals(15, viewModel.clipboardTimeoutSeconds.value)
        assertEquals(15_000L, com.usablevault.app.security.ClipboardHelper.defaultClearDelayMs)

        viewModel.setClipboardTimeout(60)
        assertEquals(60, viewModel.clipboardTimeoutSeconds.value)
        assertEquals(60_000L, com.usablevault.app.security.ClipboardHelper.defaultClearDelayMs)
    }

    @Test
    fun testSecurityAuditScoreFormulaWithoutExposedWeight() {
        val items = listOf(
            VaultItem(title = "Item 1", clearPassword = "password123", category = VaultCategory.LOGINS),
            VaultItem(title = "Item 2", clearPassword = "password123", category = VaultCategory.LOGINS),
            VaultItem(title = "Item 3", clearPassword = "g$9K#xL!mQ2vP8wZ", category = VaultCategory.LOGINS, isExposedInBreach = true),
            VaultItem(title = "Item 4", clearPassword = "SuperSecurePassword2026!", category = VaultCategory.LOGINS)
        )

        val report = com.usablevault.app.domain.model.SecurityAuditReport.calculate(items)
        // weak = 2/4 = 50% * 50 = 25 penalty
        // reused = 2/4 = 50% * 50 = 25 penalty
        // overall score = max(0, 100 - (25 + 25)) = 50
        assertEquals(50, report.overallScore)
        assertEquals(1, report.exposedCount)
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
    fun testConfirmCandidateImprovementUpdatesRepositoryAndSetsPreviousPasswordWithoutModifyingNotes() = runTest {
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

        // Verify repository item updated with new password and previousPassword property
        val updatedItem = repository.getItemById("test_weak_1")
        assertNotNull(updatedItem)
        assertEquals(candidatePassword, updatedItem!!.clearPassword)
        assertEquals("old_password_123", updatedItem.previousPassword)

        // Verify notes was NOT modified or appended to
        assertEquals("Existing notes", updatedItem.notes)
        assertFalse(updatedItem.notes.contains("Previous Password:"))
    }

    @Test
    fun testRegenerateAndDismissCandidateLeavesActiveAndPreviousPasswordUnchanged() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val item = VaultItem(
            id = "test_item_1",
            title = "Test Login",
            clearPassword = "current_pass_123",
            previousPassword = "ancient_pass_000",
            category = VaultCategory.LOGINS
        )
        repository.addItem(item)

        viewModel.prepareCandidateImprovement(item)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.regenerateCandidatePassword()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.dismissCandidateImprovement()
        testDispatcher.scheduler.advanceUntilIdle()

        val repoItem = repository.getItemById("test_item_1")
        assertNotNull(repoItem)
        assertEquals("current_pass_123", repoItem!!.clearPassword)
        assertEquals("ancient_pass_000", repoItem.previousPassword)
    }

    @Test
    fun testOnlyMostRecentPreviousPasswordIsRetainedOnMultipleUpdates() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = SecurityViewModel(repository)

        val item = VaultItem(
            id = "test_item_2",
            title = "Test Multi-Rotation",
            clearPassword = "pass_v1",
            previousPassword = null,
            category = VaultCategory.LOGINS
        )
        repository.addItem(item)

        // Rotation 1
        viewModel.confirmCandidateImprovement(repository.getItemById("test_item_2")!!, "pass_v2")
        testDispatcher.scheduler.advanceUntilIdle()

        var updatedItem = repository.getItemById("test_item_2")!!
        assertEquals("pass_v2", updatedItem.clearPassword)
        assertEquals("pass_v1", updatedItem.previousPassword)

        // Rotation 2
        viewModel.confirmCandidateImprovement(updatedItem, "pass_v3")
        testDispatcher.scheduler.advanceUntilIdle()

        updatedItem = repository.getItemById("test_item_2")!!
        assertEquals("pass_v3", updatedItem.clearPassword)
        assertEquals("pass_v2", updatedItem.previousPassword) // Only most recent previous password retained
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

    @Test
    fun testReduceMotionStatePropagationAndPersistence() {
        val repository = VaultRepositoryImpl()
        val fakePrefs = FakeSharedPreferences()
        val viewModel = SecurityViewModel(repository, fakePrefs)

        // Initial default state must be false
        assertFalse(viewModel.reduceMotion.value)

        // Set reduceMotion to true
        viewModel.setReduceMotion(true)
        assertTrue(viewModel.reduceMotion.value)

        // Verify persistence in SharedPreferences
        assertTrue(fakePrefs.getBoolean("key_reduce_motion", false))

        // Re-instantiate ViewModel and verify state restoration
        val restoredViewModel = SecurityViewModel(repository, fakePrefs)
        assertTrue(restoredViewModel.reduceMotion.value)

        // Set reduceMotion back to false
        restoredViewModel.setReduceMotion(false)
        assertFalse(restoredViewModel.reduceMotion.value)
        assertFalse(fakePrefs.getBoolean("key_reduce_motion", true))
    }
}
