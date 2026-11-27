package com.expensetracker.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.expensetracker.data.database.AppDatabase
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.Transaction
import com.expensetracker.domain.model.TransactionType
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
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class TransactionRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TransactionRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `inserts and retrieves transaction correctly`() = runBlocking {
        val txn = Transaction(
            id = "t1",
            amount = BigDecimal("999.00"),
            type = TransactionType.DEBIT,
            category = "Shopping",
            merchant = "Amazon",
            transactionDate = System.currentTimeMillis()
        )

        val saved = repository.saveIncomingTransaction(txn)
        assertTrue(saved)

        val fetched = database.transactionDao().getTransactionById("t1")
        assertEquals("999.00", fetched?.amount)
        assertEquals("Amazon", fetched?.merchant)
    }

    @Test
    fun `rejects duplicate incoming transaction`() = runBlocking {
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("500.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            referenceId = "DUP123",
            transactionDate = 1000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("500.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            referenceId = "DUP123",
            transactionDate = 2000L
        )

        assertTrue(repository.saveIncomingTransaction(txn1))
        assertFalse(repository.saveIncomingTransaction(txn2))
    }

    @Test
    fun `routes conflicting reference ID with different amount to review queue`() = runBlocking {
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            referenceId = "UPI776655",
            transactionDate = 1000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("850.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            referenceId = "UPI776655",
            transactionDate = 2000L
        )

        assertTrue(repository.saveIncomingTransaction(txn1))
        assertTrue(repository.saveIncomingTransaction(txn2))

        val fetched2 = database.transactionDao().getTransactionById("t2")
        assertEquals(ReviewStatus.REVIEW_REQUIRED, fetched2?.reviewStatus)
    }

    @Test
    fun `confirms review transaction properly`() = runBlocking {
        val txn = Transaction(
            id = "t_review",
            amount = BigDecimal("250.00"),
            type = TransactionType.DEBIT,
            category = "Other",
            reviewStatus = ReviewStatus.REVIEW_REQUIRED,
            transactionDate = 1000L
        )
        repository.saveIncomingTransaction(txn)

        repository.confirmReviewTransaction("t_review")
        val updated = database.transactionDao().getTransactionById("t_review")
        assertEquals(ReviewStatus.CONFIRMED, updated?.reviewStatus)
    }
}
