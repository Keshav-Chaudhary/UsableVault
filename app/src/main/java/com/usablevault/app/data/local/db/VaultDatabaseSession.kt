package com.usablevault.app.data.local.db

class VaultDatabaseSession(
    val database: VaultDatabase,
    private val workingKey: ByteArray
) : AutoCloseable {
    private var isClosed = false

    val vaultDao: VaultDao
        get() = database.vaultDao()

    override fun close() {
        if (isClosed) return
        try {
            database.close()
        } finally {
            workingKey.fill(0)
            isClosed = true
        }
    }
}
