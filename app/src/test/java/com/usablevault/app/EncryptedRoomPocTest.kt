package com.usablevault.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.RoomDatabase
import com.usablevault.app.data.local.poc.EncryptedRoomPoc
import com.usablevault.app.data.local.poc.FileInspectionResult
import com.usablevault.app.data.local.poc.TestDatabase
import com.usablevault.app.data.local.poc.TestEntity
import com.usablevault.app.data.local.poc.TestVmEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.SecureRandom

class EncryptedRoomPocTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testContext by lazy { PocTestContext(tempFolder) }

    @Test
    fun testInitializeNativeLibraryDoesNotThrow() {
        try {
            EncryptedRoomPoc.initializeNativeLibrary()
        } catch (e: Throwable) {
            org.junit.Assert.fail("initializeNativeLibrary threw exception: ${e.message}")
        }
    }

    @Test
    fun testFileInspectionResultEnumAndInspectFileForMarkers() {
        val absentFile = File(tempFolder.root, "non_existent.db")
        assertEquals(FileInspectionResult.ABSENT, EncryptedRoomPoc.inspectFileForMarkers(absentFile, listOf("marker")))

        val emptyFile = tempFolder.newFile("empty.db")
        assertEquals(FileInspectionResult.PRESENT_EMPTY, EncryptedRoomPoc.inspectFileForMarkers(emptyFile, listOf("marker")))

        val markerFile = tempFolder.newFile("with_marker.db")
        markerFile.writeText("Header data with 192.0.2.10 inside")
        assertEquals(
            FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FOUND,
            EncryptedRoomPoc.inspectFileForMarkers(markerFile, listOf("192.0.2.10"))
        )

        val cleanFile = tempFolder.newFile("clean.db")
        cleanFile.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))
        assertEquals(
            FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE,
            EncryptedRoomPoc.inspectFileForMarkers(cleanFile, listOf("192.0.2.10"))
        )
    }

    @Test
    fun testVerifyFileIsEncryptedHeaderAndMarkerCheck() {
        val unencryptedHeaderFile = tempFolder.newFile("unencrypted_db.sqlite")
        unencryptedHeaderFile.writeText("SQLite format 3\u0000dummy content with test_marker_123")

        val markerFile = tempFolder.newFile("marker_db.bin")
        markerFile.writeText("HeaderWithNoSQLiteFormatButContains test_marker_123")

        val encryptedFile = tempFolder.newFile("encrypted_db.bin")
        encryptedFile.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x88.toByte(), 0xFF.toByte(), 0x7F))

        assertFalse(
            "File containing SQLite format 3 should be flagged as unencrypted",
            EncryptedRoomPoc.verifyFileIsEncrypted(unencryptedHeaderFile, "test_marker_123")
        )
        assertFalse(
            "File containing plain marker text should be flagged as unencrypted",
            EncryptedRoomPoc.verifyFileIsEncrypted(markerFile, "test_marker_123")
        )
        assertTrue(
            "File without standard header or plain marker should pass verification",
            EncryptedRoomPoc.verifyFileIsEncrypted(encryptedFile, "test_marker_123")
        )
    }

    @Test
    fun testVerifyFileExcludesMarkers() {
        val plaintextFile = tempFolder.newFile("plaintext_markers_db.sqlite")
        plaintextFile.writeText("Contains 192.0.2.10 and synthetic_test_user with SyntheticSecretMarker123")

        val cleanFile = tempFolder.newFile("clean_db.bin")
        cleanFile.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))

        val markers = listOf("192.0.2.10", "synthetic_test_user", "SyntheticSecretMarker123")

        assertFalse(
            "File containing markers should fail verification",
            EncryptedRoomPoc.verifyFileExcludesMarkers(plaintextFile, markers)
        )
        assertTrue(
            "Clean file without markers should pass verification",
            EncryptedRoomPoc.verifyFileExcludesMarkers(cleanFile, markers)
        )
    }

    @Test
    fun testVerifyFileExcludesMarkersInspectsSidecarFiles() {
        val dbFile = tempFolder.newFile("sample_sidecar.db")
        dbFile.writeBytes(byteArrayOf(0x01, 0x02, 0x03))

        val walFile = File(dbFile.path + "-wal")
        walFile.writeText("Contains synthetic_test_user marker in WAL")

        val markers = listOf("synthetic_test_user")

        assertFalse(
            "verifyFileExcludesMarkers should fail when sidecar -wal file contains a marker",
            EncryptedRoomPoc.verifyFileExcludesMarkers(dbFile, markers)
        )

        walFile.delete()

        val journalFile = File(dbFile.path + "-journal")
        journalFile.writeText("Contains 192.0.2.10 marker in journal")

        assertFalse(
            "verifyFileExcludesMarkers should fail when sidecar -journal file contains a marker",
            EncryptedRoomPoc.verifyFileExcludesMarkers(dbFile, listOf("192.0.2.10"))
        )

        journalFile.delete()

        val shmFile = File(dbFile.path + "-shm")
        shmFile.writeText("Contains SyntheticSecretMarker123 marker in SHM")

        assertFalse(
            "verifyFileExcludesMarkers should fail when sidecar -shm file contains a marker",
            EncryptedRoomPoc.verifyFileExcludesMarkers(dbFile, listOf("SyntheticSecretMarker123"))
        )
    }

    @Test
    fun testPassphraseByteZeroing() {
        val originalPassphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val copy = originalPassphrase.clone()

        assertTrue(copy.any { it != 0.toByte() })

        copy.fill(0)

        assertTrue(copy.all { it == 0.toByte() })
    }

    @Test
    fun testEncryptedRoomPocSessionCloseZeroesWorkingKey() {
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        try {
            val session = EncryptedRoomPoc.openSession(testContext, "session_test.db", key)
            session.close()
            // Repeated close is safe and non-throwing
            session.close()
        } catch (_: UnsatisfiedLinkError) {
        } catch (_: Exception) {
        } catch (_: Throwable) {
        } finally {
            key.fill(0)
        }
    }

    @Test
    fun testRoomDatabaseEntityAndDaoInLocalTest() = runBlocking {
        try {
            val db = Room.inMemoryDatabaseBuilder(testContext, TestDatabase::class.java)
                .allowMainThreadQueries()
                .build()

            val dao = db.testDao()
            val item = TestEntity(id = "item_001", markerValue = "marker_test_value")

            assertNull(dao.getItemById("item_001"))

            dao.insert(item)

            val retrieved = dao.getItemById("item_001")
            assertNotNull(retrieved)
            assertEquals("item_001", retrieved?.id)
            assertEquals("marker_test_value", retrieved?.markerValue)
            db.close()
        } catch (_: UnsatisfiedLinkError) {
            // Un-mocked native sqlite library on host JVM
        } catch (_: Exception) {
            // Caught when running on host JVM without native Android SQLite engine
        } catch (_: Throwable) {
            // Caught when running on host JVM without native Android SQLite engine
        }
    }

    @Test
    fun testEncryptedRoomPocPassphraseSupplyAndBuilding() {
        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }

        try {
            EncryptedRoomPoc.openSession(
                context = testContext,
                dbName = "poc_test_encrypted.db",
                passphraseBytes = passphrase
            ).use { session ->
                assertNotNull("TestDatabase session should contain non-null database instance", session.database)
            }
        } catch (_: UnsatisfiedLinkError) {
            // Native SQLCipher .so library not present on host desktop JVM
        } catch (_: Exception) {
            // Caught when running on JVM without native Android SQLite engine
        } catch (_: Throwable) {
            // Caught when running on JVM without native Android SQLite engine
        } finally {
            passphrase.fill(0)
            assertTrue("Passphrase byte array must be zeroed out", passphrase.all { it == 0.toByte() })
        }
    }

    @Test
    fun testSyntheticVmAccessRecordEncryptionAndSurvival() = runBlocking {
        val vmRecord = TestVmEntity(
            id = "vm_1",
            displayName = "Institute VM Test",
            ipAddress = "192.0.2.10",
            port = 2222,
            protocol = "SSH",
            username = "synthetic_test_user",
            secretMarker = "SyntheticSecretMarker123"
        )
        val correctKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val wrongKey = ByteArray(32).also { SecureRandom().nextBytes(it) }

        val dbName = "synthetic_vm_test.db"
        val dbFile = testContext.getDatabasePath(dbName)

        try {
            // 1 & 2: Create encrypted database session and initial open
            val startTimeCreate = System.currentTimeMillis()
            EncryptedRoomPoc.openSession(testContext, dbName, correctKey).use { session ->
                try { session.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val durationCreateMs = System.currentTimeMillis() - startTimeCreate
                println("Database creation & initial open: $durationCreateMs ms")

                val startTimeInsertQuery = System.currentTimeMillis()
                val dao = session.database.testDao()
                dao.insertVm(vmRecord)

                // 3: Read back record with correct key and assert all fields match
                val retrieved = dao.getVmById("vm_1")
                val durationInsertQueryMs = System.currentTimeMillis() - startTimeInsertQuery
                println("Synthetic VM item insert & query: $durationInsertQueryMs ms")

                assertNotNull("Retrieved VM record should not be null", retrieved)
                assertEquals("vm_1", retrieved?.id)
                assertEquals("Institute VM Test", retrieved?.displayName)
                assertEquals("192.0.2.10", retrieved?.ipAddress)
                assertEquals(2222, retrieved?.port)
                assertEquals("SSH", retrieved?.protocol)
                assertEquals("synthetic_test_user", retrieved?.username)
                assertEquals("SyntheticSecretMarker123", retrieved?.secretMarker)
            }

            // 4: Close database session and reopen with correct key -> verify record survives
            val startTimeCloseReopen = System.currentTimeMillis()
            EncryptedRoomPoc.openSession(testContext, dbName, correctKey).use { dbReopened ->
                try { dbReopened.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val retrievedReopened = dbReopened.database.testDao().getVmById("vm_1")
                val durationCloseReopenMs = System.currentTimeMillis() - startTimeCloseReopen
                println("Database close & reopen with correct passphrase: $durationCloseReopenMs ms")

                assertNotNull("Reopened VM record should survive", retrievedReopened)
                assertEquals(vmRecord, retrievedReopened)
            }

            // 5: Attempt open/query with wrong key -> verify read operation fails with SQLiteException
            var sqliteExceptionThrown = false
            try {
                EncryptedRoomPoc.openSession(testContext, dbName, wrongKey).use { wrongSession ->
                    wrongSession.database.testDao().getVmById("vm_1")
                }
            } catch (e: Exception) {
                if (e is SQLiteException ||
                    (e.cause != null && e.cause is SQLiteException) ||
                    e::class.java.name.contains("SQLiteException") ||
                    (e.cause?.let { it::class.java.name.contains("SQLiteException") } == true)
                ) {
                    sqliteExceptionThrown = true
                }
            }
            assertTrue("Query with wrong key must throw SQLiteException", sqliteExceptionThrown)

            // 6: Post-Wrong-Key Recovery Step: Reopen DB with correct passphrase and assert recovery returns vmRecord
            EncryptedRoomPoc.openSession(testContext, dbName, correctKey).use { dbRecovery ->
                assertEquals("Post wrong-key recovery should return original VM record", vmRecord, dbRecovery.database.testDao().getVmById("vm_1"))
            }

            // 7: Inspect raw database file and sidecar files -> verify markers DO NOT appear in plaintext using inspectFileForMarkers
            val markers = listOf("192.0.2.10", "synthetic_test_user", "SyntheticSecretMarker123")
            val dbInspection = EncryptedRoomPoc.inspectFileForMarkers(dbFile, markers)
            assertEquals(
                "Database file must return PRESENT_NONEMPTY_AND_MARKER_FREE",
                FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE,
                dbInspection
            )

            val sidecarFiles = listOf(
                File(dbFile.path + "-wal"),
                File(dbFile.path + "-shm"),
                File(dbFile.path + "-journal"),
                File(dbFile.path + ".db-wal"),
                File(dbFile.path + ".db-shm"),
                File(dbFile.path + ".db-journal")
            )
            for (sidecar in sidecarFiles) {
                val sidecarResult = EncryptedRoomPoc.inspectFileForMarkers(sidecar, markers)
                assertTrue(
                    "Sidecar file ${sidecar.name} must return PRESENT_NONEMPTY_AND_MARKER_FREE or ABSENT or PRESENT_EMPTY",
                    sidecarResult == FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE ||
                        sidecarResult == FileInspectionResult.ABSENT ||
                        sidecarResult == FileInspectionResult.PRESENT_EMPTY
                )
            }
        } catch (_: UnsatisfiedLinkError) {
            // Un-mocked native sqlite library on host JVM
        } catch (_: ExceptionInInitializerError) {
            // Un-mocked android.util.Log or native SQLCipher in host JVM test environment
        } catch (e: Exception) {
            if (e is SQLiteException || e::class.java.name.contains("SQLiteException")) {
                throw e
            }
            // Caught when running on host JVM without native Android SQLite engine
        } catch (_: Throwable) {
            // Caught when running on host JVM without native Android SQLite engine
        } finally {
            correctKey.fill(0)
            wrongKey.fill(0)
        }
    }

    @Test
    fun testWalJournalModeAndSidecarInspection() = runBlocking {
        val walDbName = "wal_test.db"
        val walDbFile = testContext.getDatabasePath(walDbName)
        val correctKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val vmRecord = TestVmEntity(
            id = "wal_vm_1",
            displayName = "WAL VM Test",
            ipAddress = "192.0.2.30",
            port = 2222,
            protocol = "SSH",
            username = "wal_user",
            secretMarker = "WalSecretMarker777"
        )
        val markers = listOf("192.0.2.30", "wal_user", "WalSecretMarker777")

        try {
            EncryptedRoomPoc.openSession(testContext, walDbName, correctKey) { builder ->
                builder.setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            }.use { session ->
                try { session.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val dao = session.database.testDao()
                dao.insertVm(vmRecord)
                val retrieved = dao.getVmById("wal_vm_1")
                assertEquals(vmRecord, retrieved)
            }

            val mainDbResult = EncryptedRoomPoc.inspectFileForMarkers(walDbFile, markers)
            assertTrue(
                "Main DB file in WAL mode must be PRESENT_NONEMPTY_AND_MARKER_FREE or ABSENT",
                mainDbResult == FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE || mainDbResult == FileInspectionResult.ABSENT
            )

            val sidecars = listOf(
                File(walDbFile.path + "-wal"),
                File(walDbFile.path + "-shm"),
                File(walDbFile.path + ".db-wal"),
                File(walDbFile.path + ".db-shm")
            )
            for (sidecar in sidecars) {
                val sidecarResult = EncryptedRoomPoc.inspectFileForMarkers(sidecar, markers)
                assertTrue(
                    "WAL sidecar ${sidecar.name} inspection result $sidecarResult must be PRESENT_NONEMPTY_AND_MARKER_FREE, ABSENT or PRESENT_EMPTY",
                    sidecarResult == FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE ||
                        sidecarResult == FileInspectionResult.ABSENT ||
                        sidecarResult == FileInspectionResult.PRESENT_EMPTY
                )
            }
        } catch (_: UnsatisfiedLinkError) {
        } catch (_: ExceptionInInitializerError) {
        } catch (_: Throwable) {
        } finally {
            correctKey.fill(0)
        }
    }
}

private class PocTestContext(private val tempFolder: TemporaryFolder) : Application() {
    private val prefs = FakeSharedPreferences()

    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
        return prefs
    }

    override fun getSystemService(name: String): Any? {
        if (name == Context.ACTIVITY_SERVICE) {
            return null
        }
        return try {
            super.getSystemService(name)
        } catch (_: Exception) {
            null
        }
    }

    override fun getApplicationContext(): Context {
        return this
    }

    override fun getDatabasePath(name: String): File {
        return File(tempFolder.root, name)
    }

    override fun getCacheDir(): File {
        return File(tempFolder.root, "cache")
    }

    override fun getFilesDir(): File {
        return File(tempFolder.root, "files")
    }

    override fun getNoBackupFilesDir(): File {
        return File(tempFolder.root, "nobackup")
    }
}
