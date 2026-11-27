package com.expensetracker.data.repository

import com.expensetracker.data.database.AppDatabase
import com.expensetracker.data.database.entities.NotificationSourceEntity
import com.expensetracker.data.database.entities.TransactionEntity
import com.expensetracker.domain.model.NotificationSource
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.Transaction
import com.expensetracker.transaction.TransactionDeduplicator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

class TransactionRepository(
    private val database: AppDatabase,
    private val deduplicator: TransactionDeduplicator = TransactionDeduplicator()
) {
    private val transactionDao = database.transactionDao()
    private val sourceDao = database.notificationSourceDao()

    val confirmedTransactions: Flow<List<Transaction>> =
        transactionDao.getTransactionsByReviewStatus(ReviewStatus.CONFIRMED).map { list ->
            list.map { it.toDomain() }
        }

    val reviewQueue: Flow<List<Transaction>> =
        transactionDao.getTransactionsByReviewStatus(ReviewStatus.REVIEW_REQUIRED).map { list ->
            list.map { it.toDomain() }
        }

    val allTransactions: Flow<List<Transaction>> =
        transactionDao.getAllTransactions().map { list ->
            list.map { it.toDomain() }
        }

    val notificationSources: Flow<List<NotificationSource>> =
        sourceDao.getAllSources().map { list ->
            list.map { it.toDomain() }
        }

    suspend fun saveIncomingTransaction(transaction: Transaction): Boolean {
        val existing = transactionDao.getAllTransactionsSync().map { it.toDomain() }
        val eval = deduplicator.evaluate(transaction, existing)
        return when (eval) {
            is com.expensetracker.transaction.DeduplicationResult.Duplicate -> {
                false // Duplicate rejected
            }
            is com.expensetracker.transaction.DeduplicationResult.Conflict -> {
                // Reference ID conflict: route to Review Queue
                val conflictTransaction = transaction.copy(
                    reviewStatus = ReviewStatus.REVIEW_REQUIRED,
                    notes = eval.reason
                )
                transactionDao.insertTransaction(conflictTransaction.toEntity())
                true
            }
            is com.expensetracker.transaction.DeduplicationResult.Unique -> {
                transactionDao.insertTransaction(transaction.toEntity())
                true
            }
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.updateTransaction(transaction.toEntity().copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction.toEntity())
    }

    suspend fun confirmReviewTransaction(transactionId: String) {
        val entity = transactionDao.getTransactionById(transactionId) ?: return
        transactionDao.updateTransaction(
            entity.copy(
                reviewStatus = ReviewStatus.CONFIRMED,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun rejectReviewTransaction(transactionId: String) {
        val entity = transactionDao.getTransactionById(transactionId) ?: return
        transactionDao.updateTransaction(
            entity.copy(
                reviewStatus = ReviewStatus.REJECTED,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markSourceTrusted(sourceId: String) {
        val sources = sourceDao.getAllSourcesSync()
        val target = sources.find { it.id == sourceId || it.identifier == sourceId } ?: return
        sourceDao.updateSource(target.copy(isTrusted = true))
    }

    suspend fun deleteAllData() {
        transactionDao.deleteAllTransactions()
        sourceDao.deleteAllSources()
    }
}

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    amount = BigDecimal(amount),
    currency = currency,
    type = transactionType,
    category = category,
    merchant = merchant,
    accountIdentifier = accountIdentifier,
    referenceId = referenceId,
    transactionDate = transactionDate,
    sourceId = sourceId,
    status = status,
    reviewStatus = reviewStatus,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    amount = amount.toPlainString(),
    currency = currency,
    transactionType = type,
    category = category,
    merchant = merchant,
    accountIdentifier = accountIdentifier,
    referenceId = referenceId,
    transactionDate = transactionDate,
    sourceId = sourceId,
    status = status,
    reviewStatus = reviewStatus,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun NotificationSourceEntity.toDomain(): NotificationSource = NotificationSource(
    id = id,
    sourceType = sourceType,
    identifier = identifier,
    displayName = displayName,
    isTrusted = isTrusted
)
