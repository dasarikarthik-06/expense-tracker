package com.expensetracker.transaction

import com.expensetracker.domain.model.TransactionStatus
import com.expensetracker.domain.model.TransactionType
import java.math.BigDecimal

data class ParsedTransactionData(
    val amount: BigDecimal,
    val currency: String = "INR",
    val type: TransactionType,
    val merchant: String? = null,
    val accountIdentifier: String? = null,
    val referenceId: String? = null,
    val transactionDate: Long? = null,
    val status: TransactionStatus = TransactionStatus.SUCCESS
)
