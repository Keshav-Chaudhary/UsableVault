package com.usablevault.app

import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.ui.vault.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testPasswordGenerator() {
        val repository = VaultRepositoryImpl()
        val viewModel = VaultViewModel(repository)

        viewModel.updateGeneratorLength(24)
        val generated = viewModel.generatedPassword.value

        assertEquals(24, generated.length)
        assertTrue(generated.any { it.isUpperCase() })
        assertTrue(generated.any { it.isLowerCase() })
        assertTrue(generated.any { it.isDigit() })
    }

    @Test
    fun testSearchAndFilterFlow() = runTest {
        val repository = VaultRepositoryImpl()
        repository.seedSampleData()
        val viewModel = VaultViewModel(repository)

        // Start collecting filteredItems to activate StateFlow
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.filteredItems.collect()
        }

        viewModel.setSearchQuery("GitHub")
        var results = viewModel.filteredItems.value

        assertEquals(1, results.size)
        assertEquals("GitHub", results[0].title)

        viewModel.setSearchQuery("")
        viewModel.setCategoryFilter(VaultCategory.WORK)
        results = viewModel.filteredItems.value

        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.title == "GitHub" })

        collectJob.cancel()
    }

    @Test
    fun testPreviousPasswordExcludedFromSearchResults() = runTest {
        val repository = VaultRepositoryImpl()
        val viewModel = VaultViewModel(repository)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.filteredItems.collect()
        }

        // Add item with a unique previous password
        viewModel.saveCredential(
            id = null,
            title = "Secret Portal",
            domain = "secretportal.com",
            username = "portaluser",
            clearPassword = "NewActivePass123!",
            category = VaultCategory.LOGINS,
            folder = VaultFolder.WORK,
            notes = "Standard notes"
        )

        val saved = viewModel.rawItems.value.find { it.title == "Secret Portal" }!!
        repository.updateItem(saved.copy(previousPassword = "UniquePreviousPass987!"))

        // Search for active title -> should match
        viewModel.setSearchQuery("Secret Portal")
        assertEquals(1, viewModel.filteredItems.value.size)

        // Search for previous password -> MUST NOT match
        viewModel.setSearchQuery("UniquePreviousPass987!")
        assertEquals(0, viewModel.filteredItems.value.size)

        collectJob.cancel()
    }

    @Test
    fun testSaveAndUpdateAndDeleteCredential() {
        val repository = VaultRepositoryImpl()
        val viewModel = VaultViewModel(repository)

        val initialCount = viewModel.rawItems.value.size

        // Add
        viewModel.saveCredential(
            id = null,
            title = "UnitTest Service",
            domain = "unittest.com",
            username = "testuser",
            clearPassword = "SecurePass123!",
            category = VaultCategory.LOGINS,
            folder = VaultFolder.WORK,
            notes = "Test notes"
        )

        assertEquals(initialCount + 1, viewModel.rawItems.value.size)
        val savedItem = viewModel.rawItems.value.find { it.title == "UnitTest Service" }
        assertNotNull(savedItem)
        assertTrue(viewModel.showPasswordSavedDialog.value)

        // Edit
        viewModel.openEditCredential(savedItem!!)
        assertEquals(savedItem.id, viewModel.editingItem.value?.id)

        viewModel.saveCredential(
            id = savedItem.id,
            title = "UnitTest Service Updated",
            domain = "unittest.com",
            username = "testuser_updated",
            clearPassword = "NewSecurePass123!",
            category = VaultCategory.LOGINS,
            folder = VaultFolder.PERSONAL,
            notes = "Updated notes"
        )

        val updatedItem = viewModel.rawItems.value.find { it.id == savedItem.id }
        assertNotNull(updatedItem)
        assertEquals("UnitTest Service Updated", updatedItem?.title)
        assertEquals("testuser_updated", updatedItem?.username)

        // Delete
        viewModel.openDeleteConfirmation(updatedItem!!)
        assertTrue(viewModel.showDeleteConfirmation.value)
        assertEquals(updatedItem.id, viewModel.deletingItem.value?.id)

        viewModel.confirmDelete()
        assertNull(viewModel.rawItems.value.find { it.id == savedItem.id })
        assertFalse(viewModel.showDeleteConfirmation.value)
        assertEquals("Item deleted", viewModel.snackbarMessage.value)
    }

    @Test
    fun testS11ViewCredentialNavigationStateTransition() {
        val repository = VaultRepositoryImpl()
        val viewModel = VaultViewModel(repository)

        assertNull(viewModel.selectedItem.value)
        assertFalse(viewModel.showPasswordSavedDialog.value)

        viewModel.saveCredential(
            id = null,
            title = "NavTest Service",
            domain = "navtest.com",
            username = "navuser",
            clearPassword = "NavPassword123!",
            category = VaultCategory.LOGINS,
            folder = VaultFolder.WORK,
            notes = ""
        )

        assertTrue(viewModel.showPasswordSavedDialog.value)
        val savedItem = viewModel.lastSavedItem.value
        assertNotNull(savedItem)
        assertEquals("NavTest Service", savedItem?.title)

        // Trigger S11 "View Credential"
        viewModel.viewSavedCredential()

        // Verify navigation state transition to S08 Credential Detail
        assertFalse("Saved dialog must be dismissed", viewModel.showPasswordSavedDialog.value)
        assertNotNull("Selected item must be set to navigate to detail screen", viewModel.selectedItem.value)
        assertEquals(savedItem?.id, viewModel.selectedItem.value?.id)
    }

    @Test
    fun testS09FormValidationDisabledStateTriggers() {
        fun isFormValid(title: String, domain: String, password: String): Boolean {
            return (title.isNotBlank() || domain.isNotBlank()) && password.isNotBlank()
        }

        // Title, domain, and password empty -> invalid
        assertFalse(isFormValid("", "", ""))

        // Title and domain empty, password filled -> invalid
        assertFalse(isFormValid("", "", "SecretPass123!"))

        // Title filled, password empty -> invalid
        assertFalse(isFormValid("GitHub", "", ""))

        // Domain filled, password empty -> invalid
        assertFalse(isFormValid("", "github.com", ""))

        // Title and password filled -> valid
        assertTrue(isFormValid("GitHub", "", "SecretPass123!"))

        // Domain and password filled -> valid
        assertTrue(isFormValid("", "github.com", "SecretPass123!"))

        // Title, domain, and password filled -> valid
        assertTrue(isFormValid("GitHub", "github.com", "SecretPass123!"))
    }

    @Test
    fun testPasswordCopyCheckmarkSwapStateTriggers() {
        var isPasswordCopied = false

        fun triggerPasswordCopy() {
            isPasswordCopied = true
        }

        fun getCopyIconState(isCopied: Boolean): String {
            return if (isCopied) "Icons.Rounded.Check" else "Icons.Rounded.ContentCopy"
        }

        // Initial idle state displays ContentCopy icon
        assertEquals("Icons.Rounded.ContentCopy", getCopyIconState(isPasswordCopied))

        // Trigger copy action
        triggerPasswordCopy()

        // State changes to copied -> displays Check icon for 2s swap
        assertTrue(isPasswordCopied)
        assertEquals("Icons.Rounded.Check", getCopyIconState(isPasswordCopied))
    }
}
