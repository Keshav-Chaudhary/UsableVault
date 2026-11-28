package com.usablevault.app.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ssh_host_keys",
    indices = [Index(value = ["vm_id", "host"], unique = true)]
)
data class SshHostKeyEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "vm_id")
    val vmId: String,
    val host: String,
    @ColumnInfo(name = "fingerprint_sha256")
    val fingerprintSha256: String,
    @ColumnInfo(name = "key_type")
    val keyType: String,
    @ColumnInfo(name = "trusted_at")
    val trustedAt: Long
)
