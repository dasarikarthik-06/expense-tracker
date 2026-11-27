package com.expensetracker.ui.dashboard

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.expensetracker.data.database.AppDatabase
import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.domain.model.Transaction
import com.expensetracker.domain.model.TransactionStatus
import com.expensetracker.domain.model.TransactionType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class DashboardViewModelTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TransactionRepository
    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(database)
        viewModel = DashboardViewModel(repository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `credits increase total income and debits increase total expenses`() {
        val now = System.currentTimeMillis()
        val debitTxn = Transaction(
            id = "d1",
            amount = BigDecimal("1500.50"),
            type = TransactionType.DEBIT,
            category = "Food",
            transactionDate = now,
            status = TransactionStatus.SUCCESS
        )
        val creditTxn = Transaction(
            id = "c1",
            amount = BigDecimal("15000.00"),
            type = TransactionType.CREDIT,
            category = "Salary",
            transactionDate = now,
            status = TransactionStatus.SUCCESS
        )

        val summary = viewModel.computeSummary(listOf(debitTxn, creditTxn), 0)
        assertEquals(BigDecimal("1500.50"), summary.totalExpenseCurrentMonth)
        assertEquals(BigDecimal("15000.00"), summary.totalIncomeCurrentMonth)
        assertEquals(BigDecimal("13499.50"), summary.netBalance)
    }

    @Test
    fun `failed and pending transactions are excluded from completed totals`() {
        val now = System.currentTimeMillis()
        val successTxn = Transaction(
            id = "s1",
            amount = BigDecimal("1000.00"),
            type = TransactionType.DEBIT,
            category = "Shopping",
            transactionDate = now,
            status = TransactionStatus.SUCCESS
        )
        val failedTxn = Transaction(
            id = "f1",
            amount = BigDecimal("5000.00"),
            type = TransactionType.DEBIT,
            category = "Shopping",
            transactionDate = now,
            status = TransactionStatus.FAILED
        )
        val pendingTxn = Transaction(
            id = "p1",
            amount = BigDecimal("2000.00"),
            type = TransactionType.DEBIT,
            category = "Shopping",
            transactionDate = now,
            status = TransactionStatus.PENDING
        )

        val summary = viewModel.computeSummary(listOf(successTxn, failedTxn, pendingTxn), 0)
        assertEquals(BigDecimal("1000.00"), summary.totalExpenseCurrentMonth)
        assertEquals(BigDecimal.ZERO, summary.totalIncomeCurrentMonth)
        assertEquals(BigDecimal("-1000.00"), summary.netBalance)
    }
}
