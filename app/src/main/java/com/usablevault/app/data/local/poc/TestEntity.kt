package com.usablevault.app.data.local.poc

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "poc_test_items")
data class TestEntity(
    @PrimaryKey val id: String,
    val markerValue: String
)
