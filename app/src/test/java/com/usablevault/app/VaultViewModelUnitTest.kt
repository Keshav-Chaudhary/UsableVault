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
        viewModel.setCategoryFilter(VaultCategory.CARDS)
        results = viewModel.filteredItems.value

        assertEquals(1, results.size)
        assertEquals("Chase Sapphire Reserve", results[0].title)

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
    }
}
