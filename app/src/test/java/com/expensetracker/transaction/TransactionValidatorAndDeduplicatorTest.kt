package com.expensetracker.transaction

import com.expensetracker.domain.model.*
import com.expensetracker.notification.SourceIdentificationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TransactionValidatorAndDeduplicatorTest {

    private val validator = TransactionValidator()
    private val deduplicator = TransactionDeduplicator()

    @Test
    fun `validates and confirms recognized transaction`() {
        val parsed = ParsedTransactionData(
            amount = BigDecimal("450.00"),
            type = TransactionType.DEBIT,
            merchant = "Swiggy",
            accountIdentifier = "XX1234",
            referenceId = "REF12345"
        )
        val source = SourceIdentificationResult.Recognized(
            NotificationSource("s1", SourceType.ANDROID_PACKAGE, "com.phonepe.app", "PhonePe", true)
        )

        val result = validator.validate(parsed, source, DetectionOutcome.CONFIRMED)
        assertTrue(result is ValidationResult.Valid)
        val txn = (result as ValidationResult.Valid).transaction
        assertEquals(ReviewStatus.CONFIRMED, txn.reviewStatus)
        assertEquals("Food", txn.category)
        assertEquals(BigDecimal("450.00"), txn.amount)
    }

    @Test
    fun `same reference ID + same amount + same type = duplicate`() {
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            accountIdentifier = "XX4321",
            referenceId = "UPI776655",
            sourceId = "src_sms_hdfc",
            transactionDate = 1000000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            accountIdentifier = "XX4321",
            referenceId = "UPI776655",
            sourceId = "src_sms_hdfc",
            transactionDate = 1000500L
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertEquals(DeduplicationResult.Duplicate, result)
    }

    @Test
    fun `same reference ID + different amount = conflict review`() {
        // User scenario: INR 350 vs INR 850 with same Ref UPI776655
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            accountIdentifier = "XX4321",
            referenceId = "UPI776655",
            sourceId = "src_sms_hdfc",
            transactionDate = 1000000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("850.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            merchant = "SWIGGY",
            accountIdentifier = "XX4321",
            referenceId = "UPI776655",
            sourceId = "src_sms_hdfc",
            transactionDate = 1000500L
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertTrue(result is DeduplicationResult.Conflict)
    }

    @Test
    fun `same reference ID + different transaction type = conflict review`() {
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("500.00"),
            type = TransactionType.DEBIT,
            category = "Transfers",
            referenceId = "REF_ABC",
            transactionDate = 1000000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("500.00"),
            type = TransactionType.CREDIT,
            category = "Transfers",
            referenceId = "REF_ABC",
            transactionDate = 1000500L
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertTrue(result is DeduplicationResult.Conflict)
    }

    @Test
    fun `different reference IDs + different amounts = separate transactions`() {
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            referenceId = "UPI111111",
            transactionDate = 1000000L
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("850.00"),
            type = TransactionType.DEBIT,
            category = "Food",
            referenceId = "UPI222222",
            transactionDate = 1000000L
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertEquals(DeduplicationResult.Unique, result)
    }

    @Test
    fun `missing reference ID + matching transaction details = potential duplicate`() {
        val now = System.currentTimeMillis()
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("250.00"),
            type = TransactionType.DEBIT,
            category = "Transportation",
            merchant = "Uber",
            accountIdentifier = "XX1234",
            referenceId = null,
            transactionDate = now
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("250.00"),
            type = TransactionType.DEBIT,
            category = "Transportation",
            merchant = "Uber",
            accountIdentifier = "XX1234",
            referenceId = null,
            transactionDate = now + 30000L // 30 seconds later
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertEquals(DeduplicationResult.Duplicate, result)
    }

    @Test
    fun `missing reference ID + different amounts = separate transactions`() {
        val now = System.currentTimeMillis()
        val txn1 = Transaction(
            id = "t1",
            amount = BigDecimal("250.00"),
            type = TransactionType.DEBIT,
            category = "Transportation",
            merchant = "Uber",
            referenceId = null,
            transactionDate = now
        )
        val txn2 = Transaction(
            id = "t2",
            amount = BigDecimal("350.00"),
            type = TransactionType.DEBIT,
            category = "Transportation",
            merchant = "Uber",
            referenceId = null,
            transactionDate = now
        )

        val result = deduplicator.evaluate(txn2, listOf(txn1))
        assertEquals(DeduplicationResult.Unique, result)
    }
}
