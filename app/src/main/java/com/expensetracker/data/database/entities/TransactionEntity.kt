package com.expensetracker.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.TransactionStatus
import com.expensetracker.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["transactionDate"]),
        Index(value = ["category"]),
        Index(value = ["status"]),
        Index(value = ["referenceId"], unique = false)
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val amount: String, // String representation for BigDecimal lossless persistence
    val currency: String = "INR",
    val transactionType: TransactionType,
    val category: String,
    val merchant: String?,
    val accountIdentifier: String?,
    val referenceId: String?,
    val transactionDate: Long,
    val sourceId: String?,
    val status: TransactionStatus = TransactionStatus.SUCCESS,
    val reviewStatus: ReviewStatus = ReviewStatus.CONFIRMED,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
