package com.usablevault.app.data.local.poc

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "poc_vm_items")
data class TestVmEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val ipAddress: String,
    val port: Int?,
    val protocol: String?,
    val username: String,
    val secretMarker: String
)
