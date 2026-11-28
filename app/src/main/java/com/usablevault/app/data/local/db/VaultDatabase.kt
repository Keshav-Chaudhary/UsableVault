package com.usablevault.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

enum class FileInspectionResult {
    PRESENT_NONEMPTY_AND_MARKER_FREE,
    PRESENT_NONEMPTY_AND_MARKER_FOUND,
    ABSENT,
    PRESENT_EMPTY,
    READ_ERROR
}

@Database(entities = [VaultItemEntity::class], version = 1, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun vaultDao(): VaultDao

    companion object {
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
