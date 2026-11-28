package com.usablevault.app.data.local.poc

import android.content.Context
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

class EncryptedRoomPocSession(
    val database: TestDatabase,
    private val workingKey: ByteArray
) : AutoCloseable {
    private var isClosed = false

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

object EncryptedRoomPoc {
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
        configureBuilder: ((RoomDatabase.Builder<TestDatabase>) -> Unit)? = null
    ): EncryptedRoomPocSession {
        initializeNativeLibrary()
        val workingKey = passphraseBytes.clone()
        val factory = SupportOpenHelperFactory(workingKey)
        val builder = Room.databaseBuilder(context, TestDatabase::class.java, dbName)
            .openHelperFactory(factory)
            .allowMainThreadQueries()
        configureBuilder?.invoke(builder)
        val db = builder.build()
        return EncryptedRoomPocSession(db, workingKey)
    }

    fun createEncryptedDatabase(
        context: Context,
        dbName: String,
        passphrase: ByteArray
    ): TestDatabase {
        return openSession(context, dbName, passphrase).database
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

    fun verifyFileIsEncrypted(dbFile: File, markerText: String): Boolean {
        if (!dbFile.exists()) return false
        val bytes = dbFile.readBytes()
        val fileContent = String(bytes, Charsets.ISO_8859_1)
        // Check that neither standard SQLite header nor plain markerText appear in raw bytes
        val containsHeader = fileContent.contains("SQLite format 3")
        val containsMarker = fileContent.contains(markerText)
        return !containsHeader && !containsMarker
    }

    fun verifyFileExcludesMarkers(dbFile: File, markers: List<String>): Boolean {
        if (!dbFile.exists()) return false

        val candidatePaths = LinkedHashSet<String>()
        candidatePaths.add(dbFile.absolutePath)

        val baseAbsolutePath = dbFile.absolutePath
        val sidecarSuffixes = listOf("-wal", "-shm", "-journal", ".db-wal", ".db-shm", ".db-journal")
        for (suffix in sidecarSuffixes) {
            candidatePaths.add(baseAbsolutePath + suffix)
            if (baseAbsolutePath.endsWith(".db")) {
                candidatePaths.add(baseAbsolutePath.removeSuffix(".db") + suffix)
            }
        }

        for (path in candidatePaths) {
            val file = File(path)
            if (file.exists() && file.length() > 0) {
                val result = inspectFileForMarkers(file, markers)
                if (result == FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FOUND) {
                    return false
                }
            }
        }
        return true
    }
}
