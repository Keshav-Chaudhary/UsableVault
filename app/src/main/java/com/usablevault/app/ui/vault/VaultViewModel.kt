package com.usablevault.app.ui.vault

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usablevault.app.data.VaultRepository
import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem
import com.usablevault.app.security.ClipboardHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.UUID

class VaultViewModel @JvmOverloads constructor(
    private val repository: VaultRepository = VaultRepositoryImpl.instance
) : ViewModel() {

    val rawItems: StateFlow<List<VaultItem>> = repository.items

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeCategory = MutableStateFlow(VaultCategory.ALL)
    val activeCategory: StateFlow<VaultCategory> = _activeCategory.asStateFlow()

    private val _activeFolder = MutableStateFlow<VaultFolder?>(null)
    val activeFolder: StateFlow<VaultFolder?> = _activeFolder.asStateFlow()

    private val _selectedItem = MutableStateFlow<VaultItem?>(null)
    val selectedItem: StateFlow<VaultItem?> = _selectedItem.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Filtered items flow
    val filteredItems: StateFlow<List<VaultItem>> = combine(
        repository.items,
        _searchQuery,
        _activeCategory,
        _activeFolder
    ) { items, query, category, folder ->
        val q = query.trim().lowercase()
        items.filter { item ->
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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Password Generator State
    private val _generatorLength = MutableStateFlow(16)
    val generatorLength: StateFlow<Int> = _generatorLength.asStateFlow()

    private val _generatorUppercase = MutableStateFlow(true)
    val generatorUppercase: StateFlow<Boolean> = _generatorUppercase.asStateFlow()

    private val _generatorLowercase = MutableStateFlow(true)
    val generatorLowercase: StateFlow<Boolean> = _generatorLowercase.asStateFlow()

    private val _generatorNumbers = MutableStateFlow(true)
    val generatorNumbers: StateFlow<Boolean> = _generatorNumbers.asStateFlow()

    private val _generatorSymbols = MutableStateFlow(true)
    val generatorSymbols: StateFlow<Boolean> = _generatorSymbols.asStateFlow()

    private val _generatedPassword = MutableStateFlow("")
    val generatedPassword: StateFlow<String> = _generatedPassword.asStateFlow()

    // Dialog & Screen Navigation States
    private val _showAddEdit = MutableStateFlow(false)
    val showAddEdit: StateFlow<Boolean> = _showAddEdit.asStateFlow()

    private val _editingItem = MutableStateFlow<VaultItem?>(null)
    val editingItem: StateFlow<VaultItem?> = _editingItem.asStateFlow()

    private val _showPasswordGenerator = MutableStateFlow(false)
    val showPasswordGenerator: StateFlow<Boolean> = _showPasswordGenerator.asStateFlow()

    private val _showPasswordSavedDialog = MutableStateFlow(false)
    val showPasswordSavedDialog: StateFlow<Boolean> = _showPasswordSavedDialog.asStateFlow()

    private val _lastSavedTitle = MutableStateFlow("")
    val lastSavedTitle: StateFlow<String> = _lastSavedTitle.asStateFlow()

    private val _lastSavedItem = MutableStateFlow<VaultItem?>(null)
    val lastSavedItem: StateFlow<VaultItem?> = _lastSavedItem.asStateFlow()

    private val _showDeleteConfirmation = MutableStateFlow(false)
    val showDeleteConfirmation: StateFlow<Boolean> = _showDeleteConfirmation.asStateFlow()

    private val _deletingItem = MutableStateFlow<VaultItem?>(null)
    val deletingItem: StateFlow<VaultItem?> = _deletingItem.asStateFlow()

    init {
        generatePassword()
    }

    // --- Search & Filter Operations ---
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: VaultCategory) {
        _activeCategory.value = category
    }

    fun setFolderFilter(folder: VaultFolder?) {
        _activeFolder.value = folder
    }

    fun selectItem(item: VaultItem?) {
        _selectedItem.value = item
    }

    // --- Clipboard Operations ---
    fun copyPasswordToClipboard(context: Context, label: String, password: String) {
        if (password.isEmpty()) return
        ClipboardHelper.copyToClipboard(
            context = context,
            label = label,
            text = password,
            clearDelayMs = 30_000L,
            isSensitive = true,
            onCleared = {
                _snackbarMessage.value = "Clipboard cleared automatically for security."
            }
        )
        _snackbarMessage.value = "Password copied. Clears in 30s"
    }

    fun copyUsernameToClipboard(context: Context, username: String) {
        if (username.isEmpty()) return
        ClipboardHelper.copyToClipboard(
            context = context,
            label = "Username",
            text = username,
            clearDelayMs = 60_000L,
            isSensitive = false
        )
        _snackbarMessage.value = "Username copied to clipboard."
    }

    fun copyIpToClipboard(context: Context, ip: String) {
        if (ip.isEmpty()) return
        ClipboardHelper.copyToClipboard(
            context = context,
            label = "IP Address",
            text = ip,
            clearDelayMs = 60_000L,
            isSensitive = false
        )
        _snackbarMessage.value = "IP address copied to clipboard."
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Password Generator Operations ---
    fun updateGeneratorLength(length: Int) {
        _generatorLength.value = length.coerceIn(8, 32)
        generatePassword()
    }

    fun toggleGeneratorUppercase(enabled: Boolean) {
        _generatorUppercase.value = enabled
        generatePassword()
    }

    fun toggleGeneratorLowercase(enabled: Boolean) {
        _generatorLowercase.value = enabled
        generatePassword()
    }

    fun toggleGeneratorNumbers(enabled: Boolean) {
        _generatorNumbers.value = enabled
        generatePassword()
    }

    fun toggleGeneratorSymbols(enabled: Boolean) {
        _generatorSymbols.value = enabled
        generatePassword()
    }

    fun generatePassword() {
        val uppercaseChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lowercaseChars = "abcdefghijklmnopqrstuvwxyz"
        val numberChars = "0123456789"
        val symbolChars = "!@#$%^&*()_+-=[]{}|;:,.<>?"

        val charPool = StringBuilder().apply {
            if (_generatorUppercase.value) append(uppercaseChars)
            if (_generatorLowercase.value) append(lowercaseChars)
            if (_generatorNumbers.value) append(numberChars)
            if (_generatorSymbols.value) append(symbolChars)
        }.toString()

        if (charPool.isEmpty()) {
            _generatedPassword.value = "SelectAtLeastOneOption"
            return
        }

        val random = SecureRandom()
        val length = _generatorLength.value
        val sb = StringBuilder(length)

        // Ensure at least one character from each enabled set
        val mandatoryChars = mutableListOf<Char>()
        if (_generatorUppercase.value) mandatoryChars.add(uppercaseChars[random.nextInt(uppercaseChars.length)])
        if (_generatorLowercase.value) mandatoryChars.add(lowercaseChars[random.nextInt(lowercaseChars.length)])
        if (_generatorNumbers.value) mandatoryChars.add(numberChars[random.nextInt(numberChars.length)])
        if (_generatorSymbols.value) mandatoryChars.add(symbolChars[random.nextInt(symbolChars.length)])

        for (i in 0 until (length - mandatoryChars.size)) {
            sb.append(charPool[random.nextInt(charPool.length)])
        }
        for (char in mandatoryChars) {
            val insertIndex = if (sb.isNotEmpty()) random.nextInt(sb.length + 1) else 0
            sb.insert(insertIndex, char)
        }

        _generatedPassword.value = sb.toString()
    }

    // --- CRUD Operations ---
    fun openAddCredential() {
        _editingItem.value = null
        _showAddEdit.value = true
    }

    fun openEditCredential(item: VaultItem) {
        _editingItem.value = item
        _showAddEdit.value = true
    }

    fun closeAddEdit() {
        _showAddEdit.value = false
        _editingItem.value = null
    }

    fun saveCredential(
        id: String?,
        title: String,
        domain: String,
        username: String,
        clearPassword: String,
        category: VaultCategory = VaultCategory.LOGINS,
        folder: VaultFolder = VaultFolder.PERSONAL,
        notes: String = "",
        credentialType: com.usablevault.app.domain.model.VaultCredentialType = com.usablevault.app.domain.model.VaultCredentialType.LOGIN,
        hostOrIp: String = "",
        port: Int? = null,
        protocol: String? = null
    ) {
        val existingItem = id?.let { repository.getItemById(it) }
        val defaultTitle = if (credentialType == com.usablevault.app.domain.model.VaultCredentialType.SERVER_VM) "New Server / VM" else "New Login"
        val itemToSave = if (existingItem != null) {
            existingItem.copy(
                title = title.ifBlank { domain.ifBlank { hostOrIp.ifBlank { defaultTitle } } },
                domain = domain,
                username = username,
                clearPassword = clearPassword,
                category = category,
                folder = folder,
                notes = notes,
                lastRotated = System.currentTimeMillis(),
                strengthRating = PasswordStrength.evaluate(clearPassword),
                credentialType = credentialType,
                hostOrIp = hostOrIp,
                port = port,
                protocol = protocol
            )
        } else {
            VaultItem(
                id = UUID.randomUUID().toString(),
                title = title.ifBlank { domain.ifBlank { hostOrIp.ifBlank { defaultTitle } } },
                domain = domain,
                username = username,
                clearPassword = clearPassword,
                category = category,
                folder = folder,
                notes = notes,
                lastRotated = System.currentTimeMillis(),
                strengthRating = PasswordStrength.evaluate(clearPassword),
                credentialType = credentialType,
                hostOrIp = hostOrIp,
                port = port,
                protocol = protocol
            )
        }

        if (existingItem != null) {
            repository.updateItem(itemToSave)
        } else {
            repository.addItem(itemToSave)
        }

        _selectedItem.value = itemToSave
        _lastSavedTitle.value = itemToSave.title
        _lastSavedItem.value = itemToSave
        _showAddEdit.value = false
        _editingItem.value = null
        _showPasswordSavedDialog.value = true
    }

    fun viewSavedCredential() {
        val item = _lastSavedItem.value
        if (item != null) {
            _selectedItem.value = item
        }
        _showPasswordSavedDialog.value = false
    }

    fun dismissPasswordSavedDialog() {
        _showPasswordSavedDialog.value = false
    }

    fun openDeleteConfirmation(item: VaultItem) {
        _deletingItem.value = item
        _showDeleteConfirmation.value = true
    }

    fun dismissDeleteConfirmation() {
        _showDeleteConfirmation.value = false
        _deletingItem.value = null
    }

    fun confirmDelete() {
        val item = _deletingItem.value ?: return
        repository.deleteItem(item.id)
        if (_selectedItem.value?.id == item.id) {
            _selectedItem.value = null
        }
        _showDeleteConfirmation.value = false
        _deletingItem.value = null
        _snackbarMessage.value = "Item deleted"
    }

    fun toggleFavorite(itemId: String) {
        repository.toggleFavorite(itemId)
        val updated = repository.getItemById(itemId)
        if (_selectedItem.value?.id == itemId) {
            _selectedItem.value = updated
        }
    }

    fun openPasswordGenerator() {
        _showPasswordGenerator.value = true
    }

    fun closePasswordGenerator() {
        _showPasswordGenerator.value = false
    }
}
