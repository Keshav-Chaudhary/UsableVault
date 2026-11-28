package com.usablevault.app.data

import android.content.Context
import com.usablevault.app.data.local.db.VaultDao
import com.usablevault.app.data.local.db.VaultDatabase
import com.usablevault.app.data.local.db.VaultDatabaseSession
import com.usablevault.app.data.local.db.toDomain
import com.usablevault.app.data.local.db.toEntity
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.SecurityAuditReport
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.CryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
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

    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var dbSession: VaultDatabaseSession? = null
    val vaultDao: VaultDao? get() = dbSession?.vaultDao
    private var dbJob: Job? = null

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    override val items: StateFlow<List<VaultItem>> = _items.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    override val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _auditReport = MutableStateFlow(SecurityAuditReport())
    override val auditReport: StateFlow<SecurityAuditReport> = _auditReport.asStateFlow()

    init {
        _items.value = emptyList()
        _auditReport.value = SecurityAuditReport.calculate(emptyList())
    }

    fun initializeDatabase(context: Context, dekBytes: ByteArray) {
        dbJob?.cancel()
        dbSession?.close()
        dbSession = null

        val appContext = try { context.applicationContext ?: context } catch (_: Throwable) { context }

        try {
            val session = VaultDatabase.openSession(appContext, "usable_vault.db", dekBytes)
            dbSession = session

            dbJob = repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.getAllItemsFlow().collect { entities ->
                    val masterKey = try { CryptoManager.getOrCreateMasterKey() } catch (e: Exception) { null }
                    val domainItems = entities.map { entity ->
                        val domain = entity.toDomain()
                        val clear = if (masterKey != null && entity.encryptedPassword.isNotEmpty()) {
                            try { CryptoManager.decrypt(entity.encryptedPassword, masterKey) } catch (e: Exception) { "" }
                        } else ""
                        domain.copy(clearPassword = clear)
                    }
                    _items.value = domainItems
                    _auditReport.value = SecurityAuditReport.calculate(domainItems)
                }
            }
        } catch (_: Exception) {
            // Handle unit test or mock environments where SQLCipher or Context fails
        }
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
        dbJob?.cancel()
        dbJob = null
        dbSession?.close()
        dbSession = null
        _items.value = emptyList()
        _auditReport.value = SecurityAuditReport()
    }

    fun eraseVault(context: Context) {
        lockVault()

        val appContext = try { context.applicationContext ?: context } catch (_: Throwable) { context }
        try {
            appContext.deleteDatabase("usable_vault.db")

            val dbFile = appContext.getDatabasePath("usable_vault.db")
            if (dbFile != null) {
                if (dbFile.exists()) dbFile.delete()
                val walFile = File(dbFile.path + "-wal")
                if (walFile.exists()) walFile.delete()
                val shmFile = File(dbFile.path + "-shm")
                if (shmFile.exists()) shmFile.delete()
            }

            appContext.getSharedPreferences("usable_vault_auth_prefs", Context.MODE_PRIVATE)
                .edit().clear().apply()
        } catch (_: Throwable) {
        }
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

        val session = dbSession
        if (session != null) {
            repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.insertItem(newItem.toEntity())
            }
        } else {
            val updated = _items.value + newItem
            updateItemsAndAudit(updated)
        }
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

        val session = dbSession
        if (session != null) {
            repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.updateItem(updatedItem.toEntity())
            }
        } else {
            val updated = _items.value.map {
                if (it.id == updatedItem.id) updatedItem else it
            }
            updateItemsAndAudit(updated)
        }
    }

    fun seedSampleData() {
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
            )
        )

        val session = dbSession
        if (session != null) {
            repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.insertAll(sampleList.map { it.toEntity() })
            }
        } else {
            updateItemsAndAudit(sampleList)
        }
    }

    fun resetToInitialState() {
        seedSampleData()
    }

    override fun deleteItem(id: String) {
        val session = dbSession
        if (session != null) {
            repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.deleteById(id)
            }
        } else {
            val updated = _items.value.filterNot { it.id == id }
            updateItemsAndAudit(updated)
        }
    }

    override fun toggleFavorite(id: String) {
        val item = getItemById(id) ?: return
        val updatedItem = item.copy(isFavorite = !item.isFavorite)
        val session = dbSession
        if (session != null) {
            repositoryScope.launch(Dispatchers.IO) {
                session.vaultDao.updateItem(updatedItem.toEntity())
            }
        } else {
            val updated = _items.value.map {
                if (it.id == id) updatedItem else it
            }
            updateItemsAndAudit(updated)
        }
    }

    override fun searchAndFilter(query: String, category: VaultCategory, folder: VaultFolder?): List<VaultItem> {
        val q = query.trim().lowercase()
        return _items.value.filter { item ->
            val matchesCategory = when (category) {
                VaultCategory.ALL -> true
                VaultCategory.LOGINS -> item.category == VaultCategory.LOGINS
                VaultCategory.WORK -> item.category == VaultCategory.WORK || item.folder == VaultFolder.WORK
                VaultCategory.PERSONAL -> item.category == VaultCategory.PERSONAL || item.folder == VaultFolder.PERSONAL
            }
            val matchesFolder = (folder == null || item.folder == folder)
            val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.domain.lowercase().contains(q) ||
                    item.username.lowercase().contains(q) ||
                    item.hostOrIp.lowercase().contains(q) ||
                    item.notes.lowercase().contains(q)

            matchesCategory && matchesFolder && matchesQuery
        }
    }
}
