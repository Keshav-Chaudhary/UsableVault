package com.usablevault.app

import android.database.sqlite.SQLiteException
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.usablevault.app.data.local.poc.EncryptedRoomPoc
import com.usablevault.app.data.local.poc.FileInspectionResult
import com.usablevault.app.data.local.poc.TestVmEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class EncryptedRoomPocInstrumentedTest {

    @Test
    fun testNativeSqlCipherLoadDoesNotThrow() {
        EncryptedRoomPoc.initializeNativeLibrary()
    }

    @Test
    fun testEncryptedRoomPocOnAndroidRuntime() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "poc_instrumented_test.db"
        appContext.deleteDatabase(dbName)

        val vmRecord = TestVmEntity(
            id = "vm_inst_1",
            displayName = "Instrumented VM Test",
            ipAddress = "192.0.2.20",
            port = 2222,
            protocol = "SSH",
            username = "instrumented_user",
            secretMarker = "InstrumentedSecretMarker999",
        )
        val correctKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val wrongKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val dbFile = appContext.getDatabasePath(dbName)

        try {
            // 1. Database creation & initial open timing
            val startTimeCreate = SystemClock.elapsedRealtime()
            EncryptedRoomPoc.openSession(appContext, dbName, correctKey).use { session ->
                try { session.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val durationCreateMs = SystemClock.elapsedRealtime() - startTimeCreate
                println("Database creation & initial open: $durationCreateMs ms")

                // 2. Synthetic VM item insert & query timing
                val startTimeInsertQuery = SystemClock.elapsedRealtime()
                val dao = session.database.testDao()
                dao.insertVm(vmRecord)
                val retrieved = dao.getVmById("vm_inst_1")
                val durationInsertQueryMs = SystemClock.elapsedRealtime() - startTimeInsertQuery
                println("Synthetic VM item insert & query: $durationInsertQueryMs ms")

                assertNotNull("Retrieved record should not be null", retrieved)
                assertEquals("vm_inst_1", retrieved?.id)
                assertEquals("Instrumented VM Test", retrieved?.displayName)
                assertEquals("192.0.2.20", retrieved?.ipAddress)
            }

            // 3. Database close & reopen with correct passphrase timing
            val startTimeCloseReopen = SystemClock.elapsedRealtime()
            EncryptedRoomPoc.openSession(appContext, dbName, correctKey).use { sessionReopened ->
                try { sessionReopened.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val retrievedReopened = sessionReopened.database.testDao().getVmById("vm_inst_1")
                val durationCloseReopenMs = SystemClock.elapsedRealtime() - startTimeCloseReopen
                println("Database close & reopen with correct passphrase: $durationCloseReopenMs ms")

                assertEquals("Reopened record must match original", vmRecord, retrievedReopened)
            }

            // 4. Access with wrong key should fail with SQLiteException
            var sqliteExceptionThrown = false
            try {
                EncryptedRoomPoc.openSession(appContext, dbName, wrongKey).use { wrongSession ->
                    wrongSession.database.testDao().getVmById("vm_inst_1")
                }
            } catch (e: Exception) {
                val isDirectSqlite = e is SQLiteException
                val isCauseSqlite = e.cause is SQLiteException
                val isNameSqlite = e::class.java.name.contains("SQLiteException")
                val isCauseNameSqlite = e.cause?.let { it::class.java.name.contains("SQLiteException") } == true
                if (isDirectSqlite || isCauseSqlite || isNameSqlite || isCauseNameSqlite) {
                    sqliteExceptionThrown = true
                }
            }
            assertTrue("Accessing database with wrong passphrase must throw SQLiteException", sqliteExceptionThrown)

            // 5. Post wrong-key recovery
            EncryptedRoomPoc.openSession(appContext, dbName, correctKey).use { recoverySession ->
                assertEquals("Recovery open with correct passphrase must return record", vmRecord, recoverySession.database.testDao().getVmById("vm_inst_1"))
            }

            // 6. Verify file raw bytes exclude plaintext markers using inspectFileForMarkers
            val markers = listOf("192.0.2.20", "instrumented_user", "InstrumentedSecretMarker999")
            val dbInspectionResult = EncryptedRoomPoc.inspectFileForMarkers(dbFile, markers)
            assertEquals("Database file must return PRESENT_NONEMPTY_AND_MARKER_FREE", FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE, dbInspectionResult)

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
                    "Sidecar ${sidecar.name} inspection result $sidecarResult must be PRESENT_NONEMPTY_AND_MARKER_FREE or ABSENT or PRESENT_EMPTY",
                    sidecarResult == FileInspectionResult.PRESENT_NONEMPTY_AND_MARKER_FREE ||
                        sidecarResult == FileInspectionResult.ABSENT ||
                        sidecarResult == FileInspectionResult.PRESENT_EMPTY
                )
            }
        } finally {
            correctKey.fill(0)
            wrongKey.fill(0)
            appContext.deleteDatabase(dbName)
        }
    }
}
