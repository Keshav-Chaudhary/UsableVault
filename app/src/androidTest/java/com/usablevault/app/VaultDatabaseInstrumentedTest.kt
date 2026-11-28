package com.usablevault.app

import android.database.sqlite.SQLiteException
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.usablevault.app.data.local.db.FileInspectionResult
import com.usablevault.app.data.local.db.VaultDatabase
import com.usablevault.app.data.local.db.toDomain
import com.usablevault.app.data.local.db.toEntity
import com.usablevault.app.domain.model.CardDetails
import com.usablevault.app.domain.model.PasskeyDetails
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class VaultDatabaseInstrumentedTest {

    @Test
    fun testNativeSqlCipherLoadDoesNotThrow() {
        VaultDatabase.initializeNativeLibrary()
    }

    @Test
    fun testProductionVaultDatabaseOnAndroidRuntime() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "production_vault_instrumented_test.db"
        appContext.deleteDatabase(dbName)

        val originalItem = VaultItem(
            id = "inst_vault_001",
            title = "Production Service Login",
            domain = "service.usablevault.com",
            username = "admin_prod",
            encryptedPassword = "AES256GCMEncryptedPasswordData",
            clearPassword = "DoNotPersistMeInPlainText!",
            category = VaultCategory.WORK,
            folder = VaultFolder.WORK,
            strengthRating = PasswordStrength.VERY_STRONG,
            lastRotated = System.currentTimeMillis(),
            isFavorite = true,
            notes = "Production vault item test notes",
            cardDetails = CardDetails(
                cardHolder = "Corp Admin",
                cardNumber = "5555444433332222",
                expiryDate = "10/30",
                cvv = "123",
                cardType = "MasterCard"
            ),
            passkeyDetails = PasskeyDetails(
                rpId = "service.usablevault.com",
                userHandle = "handle_inst_111",
                aaguid = "aaguid_inst_222",
                credentialId = "cred_inst_333",
                createdAt = System.currentTimeMillis()
            ),
            totpSecret = "K5QW4ZDPN5XEC33S",
            previousPassword = "PrevPassword999",
            isExposedInBreach = false,
            isReused = true
        )

        val entity = originalItem.toEntity()
        val correctKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val wrongKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val dbFile = appContext.getDatabasePath(dbName)

        try {
            // 1. Creation & initial open timing
            val startTimeCreate = SystemClock.elapsedRealtime()
            VaultDatabase.openSession(appContext, dbName, correctKey).use { session ->
                try { session.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val durationCreateMs = SystemClock.elapsedRealtime() - startTimeCreate
                println("Database creation & initial open: $durationCreateMs ms")

                // 2. Insert item & query timing
                val startTimeInsertQuery = SystemClock.elapsedRealtime()
                val dao = session.vaultDao
                dao.insertItem(entity)
                val retrievedEntity = dao.getItemById("inst_vault_001")
                val durationInsertQueryMs = SystemClock.elapsedRealtime() - startTimeInsertQuery
                println("Vault item insert & query: $durationInsertQueryMs ms")

                assertNotNull("Retrieved entity should not be null", retrievedEntity)
                assertEquals("inst_vault_001", retrievedEntity?.id)
                assertEquals("Production Service Login", retrievedEntity?.title)
                assertEquals("service.usablevault.com", retrievedEntity?.domain)

                val domainItem = retrievedEntity!!.toDomain()
                assertEquals("", domainItem.clearPassword)
                assertEquals("Corp Admin", domainItem.cardDetails?.cardHolder)
                assertEquals("service.usablevault.com", domainItem.passkeyDetails?.rpId)

                // Test additional DAO queries
                val allItems = dao.getAllItems()
                assertEquals(1, allItems.size)

                val flowItems = dao.getAllItemsFlow().first()
                assertEquals(1, flowItems.size)

                val categoryItems = dao.getItemsByCategory("WORK")
                assertEquals(1, categoryItems.size)

                val searchResult = dao.searchItems("Service")
                assertEquals(1, searchResult.size)
            }

            // 3. Database close & reopen with correct key
            val startTimeCloseReopen = SystemClock.elapsedRealtime()
            VaultDatabase.openSession(appContext, dbName, correctKey).use { sessionReopened ->
                try { sessionReopened.database.openHelper.writableDatabase } catch (_: Throwable) {}
                val retrievedReopened = sessionReopened.vaultDao.getItemById("inst_vault_001")
                val durationCloseReopenMs = SystemClock.elapsedRealtime() - startTimeCloseReopen
                println("Database close & reopen with correct key: $durationCloseReopenMs ms")

                assertEquals("Reopened record must match original entity", entity, retrievedReopened)
            }

            // 4. Access with wrong key should throw SQLiteException
            var sqliteExceptionThrown = false
            try {
                VaultDatabase.openSession(appContext, dbName, wrongKey).use { wrongSession ->
                    wrongSession.vaultDao.getItemById("inst_vault_001")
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
            assertTrue("Accessing production vault with wrong passphrase must throw SQLiteException", sqliteExceptionThrown)

            // 5. Post wrong-key recovery
            VaultDatabase.openSession(appContext, dbName, correctKey).use { recoverySession ->
                val recovered = recoverySession.vaultDao.getItemById("inst_vault_001")
                assertEquals("Recovery open with correct passphrase must return inserted entity", entity, recovered)
            }

            // 6. Marker inspection: ensure raw database & sidecar files DO NOT contain plaintext markers
            val markers = listOf(
                "DoNotPersistMeInPlainText!",
                "AES256GCMEncryptedPasswordData",
                "5555444433332222",
                "K5QW4ZDPN5XEC33S"
            )
            val dbInspection = VaultDatabase.inspectFileForMarkers(dbFile, markers)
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
                val sidecarResult = VaultDatabase.inspectFileForMarkers(sidecar, markers)
                assertTrue(
                    "Sidecar file ${sidecar.name} must return PRESENT_NONEMPTY_AND_MARKER_FREE or ABSENT or PRESENT_EMPTY",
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
