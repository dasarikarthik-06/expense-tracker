package com.expensetracker.domain.model

import java.math.BigDecimal

enum class TransactionType {
    DEBIT,
    CREDIT
}

enum class TransactionStatus {
    SUCCESS,
    PENDING,
    FAILED,
    REVERSED
}

enum class ReviewStatus {
    CONFIRMED,
    REVIEW_REQUIRED,
    REJECTED
}

enum class DetectionOutcome {
    CONFIRMED,
    REVIEW_REQUIRED,
    NOT_A_TRANSACTION
}

data class RawNotificationData(
    val packageName: String,
    val title: String? = null,
    val text: String? = null,
    val subText: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class Transaction(
    val id: String,
    val amount: BigDecimal,
    val currency: String = "INR",
    val type: TransactionType,
    val category: String = "Other",
    val merchant: String? = null,
    val accountIdentifier: String? = null,
    val referenceId: String? = null,
    val transactionDate: Long,
    val sourceId: String? = null,
    val status: TransactionStatus = TransactionStatus.SUCCESS,
    val reviewStatus: ReviewStatus = ReviewStatus.CONFIRMED,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
