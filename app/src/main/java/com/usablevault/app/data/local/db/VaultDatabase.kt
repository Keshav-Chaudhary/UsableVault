package com.usablevault.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

enum class FileInspectionResult {
    PRESENT_NONEMPTY_AND_MARKER_FREE,
    PRESENT_NONEMPTY_AND_MARKER_FOUND,
    ABSENT,
    PRESENT_EMPTY,
    READ_ERROR
}

@Database(entities = [VaultItemEntity::class, SshHostKeyEntity::class], version = 2, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun vaultDao(): VaultDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ssh_host_keys` (
                        `id` TEXT NOT NULL,
                        `vm_id` TEXT NOT NULL,
                        `host` TEXT NOT NULL,
                        `fingerprint_sha256` TEXT NOT NULL,
                        `key_type` TEXT NOT NULL,
                        `trusted_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_ssh_host_keys_vm_id_host` ON `ssh_host_keys` (`vm_id`, `host`)
                    """.trimIndent()
                )
            }
        }

        fun initializeNativeLibrary() {
            try {
                System.loadLibrary("sqlcipher")
            } catch (_: UnsatisfiedLinkError) {
                // Fallback or pre-loaded in environment
            }
        }

        fun openSession(
            context: Context,
            dbName: String,
            passphraseBytes: ByteArray,
            configureBuilder: ((RoomDatabase.Builder<VaultDatabase>) -> Unit)? = null
        ): VaultDatabaseSession {
            initializeNativeLibrary()
            val workingKey = passphraseBytes.clone()
            val factory = SupportOpenHelperFactory(workingKey)
            val builder = Room.databaseBuilder(context, VaultDatabase::class.java, dbName)
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_1_2)
                .allowMainThreadQueries()
            configureBuilder?.invoke(builder)
            val db = builder.build()
            return VaultDatabaseSession(db, workingKey)
        }

        fun openSession(
            context: Context,
            dbName: String,
            passphrase: String,
            configureBuilder: ((RoomDatabase.Builder<VaultDatabase>) -> Unit)? = null
        ): VaultDatabaseSession {
            val bytes = passphrase.toByteArray(Charsets.UTF_8)
            try {
                return openSession(context, dbName, bytes, configureBuilder)
            } finally {
                bytes.fill(0)
            }
        }

        fun inspectFileForMarkers(file: File, markers: List<String>): FileInspectionResult {
            if (!file.exists()) return FileInspectionResult.ABSENT
            if (file.length() == 0L) return FileInspectionResult.PRESENT_EMPTY
            return try {
                val bytes = file.readBytes()
                val fileContent = String(bytes, Charsets.ISO_8859_1)
                if (markers.any { marker -> fileContent.contains(marker) }) {
                    FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FOUND
                } else {
                    FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE
                }
            } catch (_: Exception) {
                FileInspectionResult.READ_ERROR
            }
        }
    }
}
