package com.expensetracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.expensetracker.data.database.entities.CategoryEntity
import com.expensetracker.data.database.entities.NotificationSourceEntity
import com.expensetracker.data.database.entities.TransactionEntity
import com.expensetracker.notification.DefaultSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        NotificationSourceEntity::class,
        CategoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun notificationSourceDao(): NotificationSourceDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker.db"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch {
                        populateInitialData(database)
                    }
                }
            }

            suspend fun populateInitialData(database: AppDatabase) {
                val sourceDao = database.notificationSourceDao()
                val categoryDao = database.categoryDao()

                // Pre-populate default sources
                val sources = (DefaultSources.KNOWN_PACKAGES + DefaultSources.KNOWN_SMS_SENDERS).map {
                    NotificationSourceEntity(
                        id = it.id,
                        sourceType = it.sourceType,
                        identifier = it.identifier,
                        displayName = it.displayName,
                        isTrusted = it.isTrusted
                    )
                }
                sources.forEach { sourceDao.insertSource(it) }

                // Pre-populate default categories
                val defaultCategories = listOf(
                    "Food", "Shopping", "Transportation", "Entertainment",
                    "Bills", "Healthcare", "Education", "Rent",
                    "Travel", "Transfers", "Salary", "Other"
                )
                defaultCategories.forEach { name ->
                    categoryDao.insertCategory(
                        CategoryEntity(
                            id = "cat_${name.lowercase()}",
                            name = name,
                            type = if (name == "Salary") "INCOME" else "EXPENSE"
                        )
                    )
                }
            }
        }
    }
}
