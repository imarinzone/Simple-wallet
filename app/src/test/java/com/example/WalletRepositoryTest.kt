package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CardDao
import com.example.data.CardEntity
import com.example.data.StackDao
import com.example.data.StackPurpose
import com.example.data.WalletRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WalletRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var cardDao: CardDao
    private lateinit var stackDao: StackDao
    private lateinit var repository: WalletRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cardDao = database.cardDao()
        stackDao = database.stackDao()
        repository = WalletRepository(cardDao, stackDao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInsertAndRetrieveCard() = runBlocking {
        val card = CardEntity(
            title = "Sapphire Reserve",
            cardholderName = "ALEXANDER VANCE",
            cardNumber = "4532 1192 8841 9920",
            expiryDate = "10/30",
            cvv = "321",
            cardType = "VISA",
            themeColorHex = "#161618"
        )

        val id = repository.saveCard(card)
        assertTrue(id > 0)

        val all = repository.allCards.first()
        assertEquals(1, all.size)
        assertEquals("Sapphire Reserve", all[0].title)
        assertEquals("4532 1192 8841 9920", all[0].cardNumber)
        assertEquals(1L, all[0].stackId)
    }

    @Test
    fun testUpdateCardAndSlotReorder() = runBlocking {
        val card1 = CardEntity(title = "Card 1", cardholderName = "User", cardNumber = "1111", expiryDate = "01/26", slotIndex = 0)
        val card2 = CardEntity(title = "Card 2", cardholderName = "User", cardNumber = "2222", expiryDate = "02/26", slotIndex = 1)

        val id1 = repository.saveCard(card1)
        val id2 = repository.saveCard(card2)

        val initialCards = repository.allCards.first()
        assertEquals(2, initialCards.size)

        // Simulate dragging card2 to the top slot (reordering)
        val reordered = listOf(
            initialCards.first { it.id == id2 },
            initialCards.first { it.id == id1 }
        )
        repository.updateSlotIndices(reordered)

        val afterReorder = repository.allCards.first()
        assertEquals(id2, afterReorder[0].id)
        assertEquals(0, afterReorder[0].slotIndex)
        assertEquals(id1, afterReorder[1].id)
        assertEquals(1, afterReorder[1].slotIndex)
    }

    @Test
    fun testDeleteCard() = runBlocking {
        val card = CardEntity(title = "Card to Delete", cardholderName = "User", cardNumber = "9999", expiryDate = "01/26")
        val id = repository.saveCard(card)
        assertEquals(1, repository.allCards.first().size)

        repository.deleteCardById(id)
        assertEquals(0, repository.allCards.first().size)
    }

    @Test
    fun testCreateMoveBetweenStacksAndDeleteStackReassignsCards() = runBlocking {
        val defaultId = repository.ensureDefaultStack()
        assertEquals(1L, defaultId)

        val workStackId = repository.createStack("Work", StackPurpose.WORK.key)
        val travelStackId = repository.createStack("Travel", StackPurpose.TRAVEL.key)

        val stacks = repository.allStacks.first()
        assertEquals(3, stacks.size)
        assertEquals(listOf("Personal", "Work", "Travel"), stacks.map { it.name })

        val cardId = repository.saveCard(
            CardEntity(
                title = "Corporate Amex",
                cardholderName = "ALICE",
                cardNumber = "378282246310005",
                expiryDate = "08/29",
                cardType = "AMEX",
                stackId = defaultId
            )
        )
        val insertedCard = repository.allCards.first().first { it.id == cardId }
        assertEquals(defaultId, insertedCard.stackId)

        // Switch card to Work stack
        repository.moveCardToStack(insertedCard, workStackId)
        val movedToWork = repository.allCards.first().first { it.id == cardId }
        assertEquals(workStackId, movedToWork.stackId)

        // Switch card to Travel stack
        repository.moveCardToStack(movedToWork, travelStackId)
        val movedToTravel = repository.allCards.first().first { it.id == cardId }
        assertEquals(travelStackId, movedToTravel.stackId)

        // Deleting Travel stack must move its cards back to fallback stack (Personal)
        val travelStack = stacks.first { it.id == travelStackId }
        val fallbackId = repository.deleteStackAndMoveCards(travelStack)
        assertEquals(defaultId, fallbackId)

        val remainingStacks = repository.allStacks.first()
        assertEquals(2, remainingStacks.size)
        val cardAfterDelete = repository.allCards.first().first { it.id == cardId }
        assertEquals(defaultId, cardAfterDelete.stackId)
    }

    @Test
    fun testEncryptedBackupExportAndRestorePreservesStacks() = runBlocking {
        val personalId = repository.ensureDefaultStack()
        val workId = repository.createStack("Work", StackPurpose.WORK.key)

        val card1 = CardEntity(title = "Card Alpha", cardholderName = "Alice", cardNumber = "4000111122223333", expiryDate = "03/28", stackId = personalId)
        val card2 = CardEntity(title = "Card Beta", cardholderName = "Bob", cardNumber = "5100111122223333", expiryDate = "04/28", stackId = workId)
        repository.saveCard(card1)
        repository.saveCard(card2)

        val originalCards = repository.allCards.first()
        val originalStacks = repository.allStacks.first()
        val password = "SuperSecretPassword123!"

        // Export encrypted
        val encryptedJson = repository.exportEncryptedBackupJson(
            cards = originalCards,
            passphrase = password,
            stacks = originalStacks
        )
        assertTrue(encryptedJson.contains("\"encrypted\": true"))

        // Attempt restore with wrong password -> should fail
        val failedResult = repository.restoreEncryptedBackupJson(encryptedJson, "WrongPassword", replaceExisting = true)
        assertTrue("Restoring with wrong password must fail", failedResult.isFailure)

        // Restore with correct password -> should succeed and preserve stacks
        val successResult = repository.restoreEncryptedBackupJson(encryptedJson, password, replaceExisting = true)
        assertTrue(successResult.isSuccess)
        assertEquals(2, successResult.getOrNull())

        val restoredCards = repository.allCards.first()
        assertEquals(2, restoredCards.size)
        assertEquals(personalId, restoredCards.first { it.title == "Card Alpha" }.stackId)
        assertEquals(workId, restoredCards.first { it.title == "Card Beta" }.stackId)
    }

    @Test
    fun testMigration2To3PreservesCardsInDefaultStack() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_2_3.db"
        context.deleteDatabase(dbName)

        val openHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS cards (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                title TEXT NOT NULL,
                                cardholderName TEXT NOT NULL,
                                cardNumber TEXT NOT NULL,
                                expiryDate TEXT NOT NULL,
                                cvv TEXT NOT NULL,
                                cardType TEXT NOT NULL,
                                category TEXT NOT NULL,
                                bankOrIssuer TEXT NOT NULL,
                                themeColorHex TEXT NOT NULL,
                                gradientEndHex TEXT NOT NULL,
                                notes TEXT NOT NULL,
                                nfcTagUid TEXT NOT NULL,
                                scannedVia TEXT NOT NULL,
                                isFavorite INTEGER NOT NULL,
                                slotIndex INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL,
                                cardArtUrl TEXT NOT NULL DEFAULT ''
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO cards (
                                title, cardholderName, cardNumber, expiryDate, cvv,
                                cardType, category, bankOrIssuer, themeColorHex, gradientEndHex,
                                notes, nfcTagUid, scannedVia, isFavorite, slotIndex, createdAt, cardArtUrl
                            ) VALUES (
                                'Legacy Card', 'JANE DOE', '4111111111111111', '12/28', '123',
                                'VISA', 'PAYMENT', 'HDFC Bank', '#1E293B', '#0F172A',
                                '', '', 'MANUAL', 0, 0, 1000, ''
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val v2Db = openHelper.writableDatabase
        AppDatabase.MIGRATION_2_3.migrate(v2Db)

        v2Db.query("SELECT id, name FROM stacks").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
            assertEquals("Personal", cursor.getString(1))
        }
        v2Db.query("SELECT title, stackId FROM cards").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Legacy Card", cursor.getString(0))
            assertEquals(1L, cursor.getLong(1))
        }
        openHelper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun testHideAndUnhideCardAndPreserveInBackup() = runBlocking {
        val personalId = repository.ensureDefaultStack()
        val couponId = repository.saveCard(
            CardEntity(
                title = "Expired Voucher",
                cardholderName = "JANE DOE",
                cardNumber = "CPN-9921",
                expiryDate = "01/24",
                cardType = "VOUCHER",
                category = "VOUCHER",
                stackId = personalId
            )
        )
        val activeId = repository.saveCard(
            CardEntity(
                title = "Active Visa",
                cardholderName = "JANE DOE",
                cardNumber = "4111111111111111",
                expiryDate = "12/29",
                stackId = personalId
            )
        )

        repository.setCardHidden(couponId, true)

        val cardsAfterHide = repository.allCards.first()
        assertTrue(cardsAfterHide.first { it.id == couponId }.isHidden)
        assertFalse(cardsAfterHide.first { it.id == activeId }.isHidden)

        // Encrypted backup must retain both visible and hidden cards with their isHidden flags
        val backupJson = repository.exportEncryptedBackupJson(
            cards = cardsAfterHide,
            passphrase = "BackupPassword!",
            stacks = repository.allStacks.first()
        )
        val restoreResult = repository.restoreEncryptedBackupJson(
            payload = backupJson,
            passphrase = "BackupPassword!",
            replaceExisting = true
        )
        assertTrue(restoreResult.isSuccess)
        assertEquals(2, restoreResult.getOrNull())

        val restoredCards = repository.allCards.first()
        val restoredCoupon = restoredCards.first { it.title == "Expired Voucher" }
        val restoredActive = restoredCards.first { it.title == "Active Visa" }
        assertTrue(restoredCoupon.isHidden)
        assertFalse(restoredActive.isHidden)

        // Unhide restored coupon
        repository.setCardHidden(restoredCoupon.id, false)
        assertFalse(repository.allCards.first().first { it.id == restoredCoupon.id }.isHidden)
    }

    @Test
    fun testMigration3To4AddsIsHiddenDefaultFalse() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_3_4.db"
        context.deleteDatabase(dbName)

        val openHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS cards (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                title TEXT NOT NULL,
                                cardholderName TEXT NOT NULL,
                                cardNumber TEXT NOT NULL,
                                expiryDate TEXT NOT NULL,
                                cvv TEXT NOT NULL,
                                cardType TEXT NOT NULL,
                                category TEXT NOT NULL,
                                bankOrIssuer TEXT NOT NULL,
                                themeColorHex TEXT NOT NULL,
                                gradientEndHex TEXT NOT NULL,
                                notes TEXT NOT NULL,
                                nfcTagUid TEXT NOT NULL,
                                scannedVia TEXT NOT NULL,
                                isFavorite INTEGER NOT NULL,
                                slotIndex INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL,
                                cardArtUrl TEXT NOT NULL DEFAULT '',
                                stackId INTEGER NOT NULL DEFAULT 1
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO cards (
                                title, cardholderName, cardNumber, expiryDate, cvv,
                                cardType, category, bankOrIssuer, themeColorHex, gradientEndHex,
                                notes, nfcTagUid, scannedVia, isFavorite, slotIndex, createdAt, cardArtUrl, stackId
                            ) VALUES (
                                'Existing Card', 'JOHN DOE', '5500000000000004', '11/28', '999',
                                'MASTERCARD', 'PAYMENT', 'Citibank', '#1E293B', '#0F172A',
                                '', '', 'MANUAL', 0, 0, 1000, '', 1
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val v3Db = openHelper.writableDatabase
        AppDatabase.MIGRATION_3_4.migrate(v3Db)

        v3Db.query("SELECT title, isHidden FROM cards").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Existing Card", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }
        openHelper.close()
        context.deleteDatabase(dbName)
    }
}
