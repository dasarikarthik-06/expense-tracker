package com.expensetracker.notification

import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.domain.model.DetectionOutcome
import com.expensetracker.domain.model.RawNotificationData
import com.expensetracker.transaction.TransactionDetector
import com.expensetracker.transaction.TransactionParser
import com.expensetracker.transaction.TransactionValidator
import com.expensetracker.transaction.ValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationProcessor(
    private val sourceIdentifier: SourceIdentifier,
    private val transactionDetector: TransactionDetector = TransactionDetector(),
    private val transactionParser: TransactionParser = TransactionParser(),
    private val transactionValidator: TransactionValidator = TransactionValidator(),
    private val repositoryProvider: () -> TransactionRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    suspend fun processSync(data: RawNotificationData) {
        // 1. Identify Source
        val sourceResult = sourceIdentifier.identify(data)
        if (sourceResult is SourceIdentificationResult.Ignored) {
            NotificationDebugLogger.log(data, "IGNORED (Unknown Package)")
            return
        }

        // 2. Detect Transaction
        val fullText = buildString {
            if (!data.title.isNullOrBlank()) append(data.title).append(" ")
            if (!data.text.isNullOrBlank()) append(data.text).append(" ")
            if (!data.subText.isNullOrBlank()) append(data.subText)
        }.trim()

        val outcome = transactionDetector.detect(fullText)
        if (outcome == DetectionOutcome.NOT_A_TRANSACTION) {
            NotificationDebugLogger.log(data, "IGNORED (Not a Transaction)")
            return
        }

        // 3. Parse Transaction
        val parsed = transactionParser.parse(fullText, fallbackTimestamp = data.timestamp)

        // 4. Validate & Categorize
        val validation = transactionValidator.validate(
            parsed = parsed,
            sourceResult = sourceResult,
            detectionOutcome = outcome,
            rawTimestamp = data.timestamp
        )

        // 5. Deduplicate and Save
        when (validation) {
            is ValidationResult.Valid -> {
                val saved = repositoryProvider().saveIncomingTransaction(validation.transaction)
                if (saved) {
                    NotificationDebugLogger.log(data, "CONFIRMED (₹${validation.transaction.amount.toPlainString()})")
                } else {
                    NotificationDebugLogger.log(data, "DUPLICATE IGNORED")
                }
            }
            is ValidationResult.NeedsReview -> {
                val saved = repositoryProvider().saveIncomingTransaction(validation.transaction)
                if (saved) {
                    NotificationDebugLogger.log(data, "REVIEW REQUIRED (₹${validation.transaction.amount.toPlainString()})")
                } else {
                    NotificationDebugLogger.log(data, "DUPLICATE IGNORED")
                }
            }
            is ValidationResult.Invalid -> {
                NotificationDebugLogger.log(data, "INVALID (${validation.reason})")
            }
        }
    }

    fun process(data: RawNotificationData) {
        scope.launch {
            processSync(data)
        }
    }
}
