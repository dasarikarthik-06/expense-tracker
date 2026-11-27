package com.expensetracker.notification

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.expensetracker.data.database.AppDatabase
import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.domain.model.RawNotificationData
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class NotificationProcessorPipelineTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TransactionRepository
    private lateinit var processor: NotificationProcessor
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(database)
        processor = NotificationProcessor(
            sourceIdentifier = SourceIdentifier(),
            repositoryProvider = { repository },
            scope = testScope
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `end to end processing of valid bank debit SMS notification`() = runTest {
        val rawNotification = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "Your account XX1234 is debited by INR 1,500.00 towards AMAZON on 26-Nov-2026. Ref: UPI776655."
        )

        processor.processSync(rawNotification)

        val transactions = database.transactionDao().getAllTransactionsSync()
        assertEquals(1, transactions.size)
        val txn = transactions[0]
        assertEquals("1500.00", txn.amount)
        assertEquals(TransactionType.DEBIT, txn.transactionType)
        assertEquals("AMAZON", txn.merchant)
        assertEquals("Shopping", txn.category)
        assertEquals("XX1234", txn.accountIdentifier)
        assertEquals("UPI776655", txn.referenceId)
        assertEquals(ReviewStatus.CONFIRMED, txn.reviewStatus)
    }

    @Test
    fun `unknown source notification is saved under REVIEW_REQUIRED`() = runTest {
        val rawNotification = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-UNKNOWNFIN",
            text = "INR 800 debited from account ending 4321 for groceries."
        )

        processor.processSync(rawNotification)

        val transactions = database.transactionDao().getAllTransactionsSync()
        assertEquals(1, transactions.size)
        val txn = transactions[0]
        assertEquals("800", txn.amount)
        assertEquals(ReviewStatus.REVIEW_REQUIRED, txn.reviewStatus)
    }

    @Test
    fun `non-transaction notification is not persisted`() = runTest {
        val rawNotification = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "Your new debit card has been dispatched via BlueDart tracking 12345."
        )

        processor.processSync(rawNotification)

        val transactions = database.transactionDao().getAllTransactionsSync()
        assertEquals(0, transactions.size)
    }

    @Test
    fun `duplicate notification from banking app and SMS does not duplicate transaction`() = runTest {
        val appNotification = RawNotificationData(
            packageName = "com.phonepe.app",
            title = "Payment Successful",
            text = "Paid ₹ 250 to SWIGGY. Txn ID: UPI_987654321"
        )
        val smsNotification = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "AXISBK",
            text = "A/c *1234 debited by INR 250 towards SWIGGY. Ref: UPI_987654321"
        )

        processor.processSync(appNotification)
        processor.processSync(smsNotification)

        val transactions = database.transactionDao().getAllTransactionsSync()
        assertEquals(1, transactions.size)
        assertEquals("250", transactions[0].amount)
    }

    @Test
    fun `processes IDFC FIRST Bank debit SMS notification accurately end to end`() = runTest {
        val rawNotification = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-IDFCFB",
            text = "Your A/c XX2384 debited by Rs. 1.00 on 26/11/26; DASARI KARTHIK credited. RRN 669610048910. Available balance Rs. 75,732.43. Team IDFC FIRST Bank"
        )

        processor.processSync(rawNotification)

        val transactions = database.transactionDao().getAllTransactionsSync()
        val transaction = transactions.find { it.referenceId == "669610048910" }
        org.junit.Assert.assertNotNull(transaction)
        assertEquals("1.00", transaction!!.amount)
        assertEquals(TransactionType.DEBIT, transaction.transactionType)
        assertEquals("DASARI KARTHIK", transaction.merchant)
        assertEquals("XX2384", transaction.accountIdentifier)
        assertEquals(ReviewStatus.CONFIRMED, transaction.reviewStatus)
    }
}
