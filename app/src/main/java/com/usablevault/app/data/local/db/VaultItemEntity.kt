package com.usablevault.app.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vault_items",
    indices = [
        Index("title"),
        Index("domain"),
        Index("username"),
        Index("category"),
        Index("host_or_ip")
    ]
)
data class VaultItemEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val domain: String = "",
    val username: String = "",
    val encryptedPassword: String = "",
    val category: String = "LOGINS",
    val folder: String = "PERSONAL",
    val strengthRating: String = "VERY_WEAK",
    val lastRotated: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val notes: String = "",
    val previousPassword: String? = null,
    val cardDetailsJson: String? = null,
    val passkeyDetailsJson: String? = null,
    val totpSecret: String? = null,
    val isExposedInBreach: Boolean = false,
    val isReused: Boolean = false,
    val credentialType: String = "LOGIN",
    @ColumnInfo(name = "host_or_ip")
    val hostOrIp: String = "",
    val port: Int? = null,
    val protocol: String? = null
)
