package com.usablevault.app.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Query("SELECT * FROM vault_items ORDER BY title ASC")
    fun getAllItemsFlow(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items ORDER BY title ASC")
    suspend fun getAllItems(): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE id = :id")
    suspend fun getItemById(id: String): VaultItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: VaultItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VaultItemEntity>)

    @Update
    suspend fun updateItem(item: VaultItemEntity)

    @Delete
    suspend fun deleteItem(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM vault_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM vault_items WHERE title LIKE '%' || :query || '%' OR domain LIKE '%' || :query || '%' OR username LIKE '%' || :query || '%' OR host_or_ip LIKE '%' || :query || '%' ORDER BY title ASC")
    suspend fun searchItems(query: String): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE category = :category ORDER BY title ASC")
    suspend fun getItemsByCategory(category: String): List<VaultItemEntity>

    @Query("SELECT * FROM ssh_host_keys WHERE vm_id = :vmId AND host = :host")
    suspend fun getHostKey(vmId: String, host: String): SshHostKeyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHostKey(key: SshHostKeyEntity)

    @Query("DELETE FROM ssh_host_keys WHERE vm_id = :vmId AND host = :host")
    suspend fun deleteHostKey(vmId: String, host: String)
}
