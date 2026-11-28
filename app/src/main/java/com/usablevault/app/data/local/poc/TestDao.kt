package com.usablevault.app.data.local.poc

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TestDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TestEntity)

    @Query("SELECT * FROM poc_test_items WHERE id = :id")
    suspend fun getItemById(id: String): TestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVm(item: TestVmEntity)

    @Query("SELECT * FROM poc_vm_items WHERE id = :id")
    suspend fun getVmById(id: String): TestVmEntity?
}
