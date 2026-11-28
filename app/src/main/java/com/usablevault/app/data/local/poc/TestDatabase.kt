package com.usablevault.app.data.local.poc

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [TestEntity::class, TestVmEntity::class], version = 2, exportSchema = false)
abstract class TestDatabase : RoomDatabase() {
    abstract fun testDao(): TestDao
}
