package com.usablevault.app.data

import com.usablevault.app.domain.model.CardDetails
import com.usablevault.app.domain.model.PasskeyDetails
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.SecurityAuditReport
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

interface VaultRepository {
    val items: StateFlow<List<VaultItem>>
    val isUnlocked: StateFlow<Boolean>
    val auditReport: StateFlow<SecurityAuditReport>

    fun unlockVault(masterPassword: String): Boolean
    fun lockVault()
    fun getItemById(id: String): VaultItem?
    fun addItem(item: VaultItem)
    fun updateItem(item: VaultItem)
    fun deleteItem(id: String)
    fun toggleFavorite(id: String)
    fun searchAndFilter(query: String, category: VaultCategory, folder: VaultFolder?): List<VaultItem>
}

class VaultRepositoryImpl : VaultRepository {

    companion object {
        val instance: VaultRepositoryImpl by lazy { VaultRepositoryImpl() }
    }

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    override val items: StateFlow<List<VaultItem>> = _items.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    override val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _auditReport = MutableStateFlow(SecurityAuditReport())
    override val auditReport: StateFlow<SecurityAuditReport> = _auditReport.asStateFlow()

    init {
        seedSampleData()
    }

    private fun seedSampleData() {
        val masterKey = try {
            CryptoManager.getOrCreateMasterKey()
        } catch (e: Exception) {
            null
        }

        fun enc(plain: String): String {
            return if (masterKey != null && plain.isNotEmpty()) {
                try {
                    CryptoManager.encrypt(plain, masterKey)
                } catch (e: Exception) {
                    ""
                }
            } else ""
        }

        val sampleList = listOf(
            VaultItem(
                id = "1",
                title = "Google",
                domain = "google.com",
                username = "user.alex@gmail.com",
                encryptedPassword = enc("g$9K#xL!mQ2vP8wZ"),
                clearPassword = "g$9K#xL!mQ2vP8wZ",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.PERSONAL,
                strengthRating = PasswordStrength.evaluate("g$9K#xL!mQ2vP8wZ"),
                lastRotated = System.currentTimeMillis() - (15L * 86400 * 1000),
                isFavorite = true,
                totpSecret = "JBSWY3DPEHPK3PXP",
                notes = "Primary Google Account for email and Android sync."
            ),
            VaultItem(
                id = "2",
                title = "GitHub",
                domain = "github.com",
                username = "alex-developer",
                encryptedPassword = enc("G1tHub#SecureKey2026!"),
                clearPassword = "G1tHub#SecureKey2026!",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.WORK,
                strengthRating = PasswordStrength.evaluate("G1tHub#SecureKey2026!"),
                lastRotated = System.currentTimeMillis() - (30L * 86400 * 1000),
                isFavorite = true,
                totpSecret = "HXDMVJECGJ2E2MZR",
                notes = "Work repositories & personal open source projects."
            ),
            VaultItem(
                id = "3",
                title = "Instagram",
                domain = "instagram.com",
                username = "alex_photos",
                encryptedPassword = enc("password123"),
                clearPassword = "password123",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.SOCIAL,
                strengthRating = PasswordStrength.evaluate("password123"),
                lastRotated = System.currentTimeMillis() - (180L * 86400 * 1000),
                isFavorite = false,
                isReused = true,
                notes = "Personal photography account."
            ),
            VaultItem(
                id = "4",
                title = "Netflix",
                domain = "netflix.com",
                username = "user.alex@gmail.com",
                encryptedPassword = enc("password123"),
                clearPassword = "password123",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.PERSONAL,
                strengthRating = PasswordStrength.evaluate("password123"),
                lastRotated = System.currentTimeMillis() - (200L * 86400 * 1000),
                isFavorite = false,
                isReused = true,
                notes = "Shared family streaming account."
            ),
            VaultItem(
                id = "5",
                title = "Amazon",
                domain = "amazon.com",
                username = "alex.shopping@gmail.com",
                encryptedPassword = enc("qwerty2020"),
                clearPassword = "qwerty2020",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.PERSONAL,
                strengthRating = PasswordStrength.evaluate("qwerty2020"),
                lastRotated = System.currentTimeMillis() - (365L * 86400 * 1000),
                isFavorite = false,
                isExposedInBreach = true,
                notes = "Prime membership account."
            ),
            VaultItem(
                id = "6",
                title = "Spotify",
                domain = "spotify.com",
                username = "alex_tunes",
                encryptedPassword = enc("Music4Ever#2025"),
                clearPassword = "Music4Ever#2025",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.PERSONAL,
                strengthRating = PasswordStrength.evaluate("Music4Ever#2025"),
                lastRotated = System.currentTimeMillis() - (60L * 86400 * 1000),
                isFavorite = false,
                notes = "Music streaming premium family plan."
            ),
            VaultItem(
                id = "7",
                title = "Reddit",
                domain = "reddit.com",
                username = "u/android_enthusiast",
                encryptedPassword = enc("redD1t_Password!"),
                clearPassword = "redD1t_Password!",
                category = VaultCategory.LOGINS,
                folder = VaultFolder.SOCIAL,
                strengthRating = PasswordStrength.evaluate("redD1t_Password!"),
                lastRotated = System.currentTimeMillis() - (90L * 86400 * 1000),
                isFavorite = false
            ),
            VaultItem(
                id = "8",
                title = "Chase Sapphire Reserve",
                domain = "chase.com",
                username = "Alex Morgan",
                encryptedPassword = "",
                clearPassword = "",
                category = VaultCategory.CARDS,
                folder = VaultFolder.FINANCE,
                isFavorite = true,
                cardDetails = CardDetails(
                    cardHolder = "Alex Morgan",
                    cardNumber = "4532 •••• •••• 8892",
                    expiryDate = "09/28",
                    cvv = "742",
                    cardType = "Visa"
                ),
                notes = "Primary travel credit card."
            ),
            VaultItem(
                id = "9",
                title = "Company Okta Passkey",
                domain = "okta.mycompany.com",
                username = "alex.m@company.com",
                encryptedPassword = "",
                clearPassword = "",
                category = VaultCategory.PASSKEYS,
                folder = VaultFolder.WORK,
                isFavorite = true,
                passkeyDetails = PasskeyDetails(
                    rpId = "okta.mycompany.com",
                    userHandle = "user_89312",
                    aaguid = "ea9b8c7d-6e5f-4a3b-2c1d-0e9f8a7b6c5d",
                    credentialId = "cred_392182910"
                ),
                notes = "FIDO2 hardware passkey for enterprise SSO."
            ),
            VaultItem(
                id = "10",
                title = "Ethereum Seed Key",
                domain = "",
                username = "",
                encryptedPassword = "",
                clearPassword = "",
                category = VaultCategory.SECURE_NOTES,
                folder = VaultFolder.FINANCE,
                isFavorite = false,
                notes = "alpha bravo charlie delta echo foxtrot golf hotel india juliet kilo lima"
            )
        )

        updateItemsAndAudit(sampleList)
    }

    private fun updateItemsAndAudit(newList: List<VaultItem>) {
        _items.value = newList
        _auditReport.value = SecurityAuditReport.calculate(newList)
    }

    override fun unlockVault(masterPassword: String): Boolean {
        _isUnlocked.value = true
        return true
    }

    override fun lockVault() {
        _isUnlocked.value = false
    }

    override fun getItemById(id: String): VaultItem? {
        return _items.value.find { it.id == id }
    }

    override fun addItem(item: VaultItem) {
        val masterKey = try { CryptoManager.getOrCreateMasterKey() } catch (e: Exception) { null }
        val encryptedPass = if (masterKey != null && item.clearPassword.isNotEmpty()) {
            try { CryptoManager.encrypt(item.clearPassword, masterKey) } catch (e: Exception) { "" }
        } else item.encryptedPassword

        val newItem = item.copy(
            id = if (item.id.isBlank()) UUID.randomUUID().toString() else item.id,
            encryptedPassword = encryptedPass,
            strengthRating = PasswordStrength.evaluate(item.clearPassword)
        )

        val updated = _items.value + newItem
        updateItemsAndAudit(updated)
    }

    override fun updateItem(item: VaultItem) {
        val masterKey = try { CryptoManager.getOrCreateMasterKey() } catch (e: Exception) { null }
        val encryptedPass = if (masterKey != null && item.clearPassword.isNotEmpty()) {
            try { CryptoManager.encrypt(item.clearPassword, masterKey) } catch (e: Exception) { "" }
        } else item.encryptedPassword

        val updatedItem = item.copy(
            encryptedPassword = encryptedPass,
            strengthRating = PasswordStrength.evaluate(item.clearPassword)
        )

        val updated = _items.value.map {
            if (it.id == updatedItem.id) updatedItem else it
        }
        updateItemsAndAudit(updated)
    }

    fun resetToInitialState() {
        seedSampleData()
    }

    override fun deleteItem(id: String) {
        val updated = _items.value.filterNot { it.id == id }
        updateItemsAndAudit(updated)
    }

    override fun toggleFavorite(id: String) {
        val updated = _items.value.map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }
        updateItemsAndAudit(updated)
    }

    override fun searchAndFilter(query: String, category: VaultCategory, folder: VaultFolder?): List<VaultItem> {
        val q = query.trim().lowercase()
        return _items.value.filter { item ->
            val matchesCategory = (category == VaultCategory.ALL || item.category == category)
            val matchesFolder = (folder == null || item.folder == folder)
            val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.domain.lowercase().contains(q) ||
                    item.username.lowercase().contains(q) ||
                    item.notes.lowercase().contains(q)

            matchesCategory && matchesFolder && matchesQuery
        }
    }
}
