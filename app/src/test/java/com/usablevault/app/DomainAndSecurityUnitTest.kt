package com.usablevault.app

import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.SecurityAuditReport
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.KeyDerivationManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainAndSecurityUnitTest {

    @Test
    fun testPasswordStrengthEvaluation() {
        val weak = PasswordStrength.evaluate("password123")
        assertTrue(weak == PasswordStrength.WEAK || weak == PasswordStrength.VERY_WEAK)

        val strong = PasswordStrength.evaluate("g$9K#xL!mQ2vP8wZ")
        assertTrue(strong == PasswordStrength.STRONG || strong == PasswordStrength.VERY_STRONG)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testKeyDerivationManager() = runTest {
        val salt = KeyDerivationManager.generateSalt(16)
        assertEquals(16, salt.size)

        val key = KeyDerivationManager.deriveKeyFromPassword("MasterPassword123!", salt)
        assertNotNull(key)
        assertEquals("AES", key.algorithm)
        assertEquals(32, key.encoded.size) // 256 bits = 32 bytes
    }

    @Test
    fun testSecurityAuditReportCalculation() {
        val items = listOf(
            VaultItem(title = "Item 1", clearPassword = "password123", category = VaultCategory.LOGINS),
            VaultItem(title = "Item 2", clearPassword = "password123", category = VaultCategory.LOGINS),
            VaultItem(title = "Item 3", clearPassword = "g$9K#xL!mQ2vP8wZ", category = VaultCategory.LOGINS, isExposedInBreach = true),
            VaultItem(title = "Item 4", clearPassword = "SuperSecurePassword2026!", category = VaultCategory.LOGINS)
        )

        val report = SecurityAuditReport.calculate(items)
        assertEquals(4, report.totalCount)
        assertEquals(2, report.weakCount) // password123 is weak
        assertEquals(2, report.reusedCount) // password123 is reused twice
        assertEquals(1, report.exposedCount) // Item 3
        assertEquals(50, report.overallScore) // 100 - (25 weak penalty + 25 reused penalty), exposed weight removed
    }

    @Test
    fun testVaultRepositoryOperations() {
        val repository = VaultRepositoryImpl()
        repository.seedSampleData()
        val initialItems = repository.items.value
        assertTrue(initialItems.isNotEmpty())

        val googleItem = repository.getItemById("1")
        assertNotNull(googleItem)
        assertEquals("Google", googleItem?.title)

        // Add new item
        val newItem = VaultItem(
            title = "Test Vault Item",
            clearPassword = "TestPassword2026!",
            category = VaultCategory.LOGINS,
            folder = VaultFolder.WORK
        )
        repository.addItem(newItem)
        val added = repository.items.value.find { it.title == "Test Vault Item" }
        assertNotNull(added)

        // Toggle favorite
        repository.toggleFavorite("1")
        val updatedGoogle = repository.getItemById("1")
        assertFalse(updatedGoogle?.isFavorite ?: true) // was true initially

        // Search
        val filtered = repository.searchAndFilter("GitHub", VaultCategory.ALL, null)
        assertEquals(1, filtered.size)
        assertEquals("GitHub", filtered[0].title)

        // Delete item
        if (added != null) {
            repository.deleteItem(added.id)
            val deleted = repository.getItemById(added.id)
            assertTrue(deleted == null)
        }
    }

    @Test
    fun testVioletAuroraAppearanceModeResolution() {
        val modeFromDisplayName = com.usablevault.app.ui.security.AppearanceMode.fromDisplayName("Violet Aurora")
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, modeFromDisplayName)

        val modeFromName = com.usablevault.app.ui.security.AppearanceMode.fromDisplayName("VIOLET_AURORA")
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, modeFromName)

        val modeFromPartial = com.usablevault.app.ui.security.AppearanceMode.fromDisplayName("Violet Theme")
        assertEquals(com.usablevault.app.ui.security.AppearanceMode.VIOLET_AURORA, modeFromPartial)
    }
}
