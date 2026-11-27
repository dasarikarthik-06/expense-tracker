package com.expensetracker.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.expensetracker.data.database.entities.CategoryEntity
import com.expensetracker.data.database.entities.NotificationSourceEntity
import com.expensetracker.data.database.entities.TransactionEntity
import com.expensetracker.domain.model.ReviewStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE reviewStatus = :reviewStatus ORDER BY transactionDate DESC")
    fun getTransactionsByReviewStatus(reviewStatus: ReviewStatus): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC")
    suspend fun getAllTransactionsSync(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE transactionDate BETWEEN :startDate AND :endDate ORDER BY transactionDate DESC")
    fun getTransactionsBetween(startDate: Long, endDate: Long): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}

@Dao
interface NotificationSourceDao {
    @Query("SELECT * FROM notification_sources")
    fun getAllSources(): Flow<List<NotificationSourceEntity>>

    @Query("SELECT * FROM notification_sources")
    suspend fun getAllSourcesSync(): List<NotificationSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: NotificationSourceEntity)

    @Update
    suspend fun updateSource(source: NotificationSourceEntity)

    @Delete
    suspend fun deleteSource(source: NotificationSourceEntity)

    @Query("DELETE FROM notification_sources")
    suspend fun deleteAllSources()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)
}
