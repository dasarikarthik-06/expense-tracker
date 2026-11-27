package com.expensetracker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.Transaction
import com.expensetracker.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Calendar

data class DashboardSummary(
    val totalExpenseCurrentMonth: BigDecimal = BigDecimal.ZERO,
    val totalIncomeCurrentMonth: BigDecimal = BigDecimal.ZERO,
    val netBalance: BigDecimal = BigDecimal.ZERO,
    val categoryExpenses: Map<String, BigDecimal> = emptyMap(),
    val recentTransactions: List<Transaction> = emptyList(),
    val reviewQueueCount: Int = 0
)

data class FilterCriteria(
    val category: String? = null,
    val transactionType: TransactionType? = null,
    val startDate: Long? = null,
    val endDate: Long? = null
)

class DashboardViewModel(
    private val repository: TransactionRepository,
    private val appPreferences: com.expensetracker.data.preferences.AppPreferences? = null
) : ViewModel() {

    private val _filter = MutableStateFlow(FilterCriteria())
    val filter: StateFlow<FilterCriteria> = _filter

    val showLiveLogs: StateFlow<Boolean> = appPreferences?.showLiveNotificationLogs
        ?: MutableStateFlow(true)

    fun toggleLiveLogs(enabled: Boolean) {
        appPreferences?.setShowLiveNotificationLogs(enabled)
    }

    val confirmedTransactions = repository.confirmedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewQueue = repository.reviewQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summary: StateFlow<DashboardSummary> = combine(
        repository.confirmedTransactions,
        repository.reviewQueue
    ) { confirmed, reviewList ->
        computeSummary(confirmed, reviewList.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        repository.confirmedTransactions,
        _filter
    ) { txns, criteria ->
        txns.filter { txn ->
            val matchCat = criteria.category == null || txn.category.equals(criteria.category, ignoreCase = true)
            val matchType = criteria.transactionType == null || txn.type == criteria.transactionType
            val matchStart = criteria.startDate == null || txn.transactionDate >= criteria.startDate
            val matchEnd = criteria.endDate == null || txn.transactionDate <= criteria.endDate
            matchCat && matchType && matchStart && matchEnd
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(criteria: FilterCriteria) {
        _filter.value = criteria
    }

    fun confirmTransaction(transactionId: String) {
        viewModelScope.launch {
            repository.confirmReviewTransaction(transactionId)
        }
    }

    fun rejectTransaction(transactionId: String) {
        viewModelScope.launch {
            repository.rejectReviewTransaction(transactionId)
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllData()
            com.expensetracker.notification.NotificationDebugLogger.clear()
        }
    }

    internal fun computeSummary(transactions: List<Transaction>, reviewCount: Int): DashboardSummary {
        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        var totalExpense = BigDecimal.ZERO
        var totalIncome = BigDecimal.ZERO
        val categoryExpenses = mutableMapOf<String, BigDecimal>()

        transactions.forEach { txn ->
            // Only SUCCESS status counts toward completed monthly expense and income totals
            if (txn.status == com.expensetracker.domain.model.TransactionStatus.SUCCESS) {
                cal.timeInMillis = txn.transactionDate
                val txnMonth = cal.get(Calendar.MONTH)
                val txnYear = cal.get(Calendar.YEAR)

                if (txnMonth == currentMonth && txnYear == currentYear) {
                    if (txn.type == TransactionType.DEBIT) {
                        totalExpense = totalExpense.add(txn.amount)
                        categoryExpenses[txn.category] = (categoryExpenses[txn.category] ?: BigDecimal.ZERO).add(txn.amount)
                    } else if (txn.type == TransactionType.CREDIT) {
                        totalIncome = totalIncome.add(txn.amount)
                    }
                }
            }
        }

        return DashboardSummary(
            totalExpenseCurrentMonth = totalExpense,
            totalIncomeCurrentMonth = totalIncome,
            netBalance = totalIncome.subtract(totalExpense),
            categoryExpenses = categoryExpenses,
            recentTransactions = transactions.take(10),
            reviewQueueCount = reviewCount
        )
    }

    class Factory(
        private val repository: TransactionRepository,
        private val appPreferences: com.expensetracker.data.preferences.AppPreferences? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, appPreferences) as T
        }
    }
}
