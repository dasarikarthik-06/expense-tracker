package com.expensetracker.transaction

import com.expensetracker.domain.model.DetectionOutcome
import com.expensetracker.domain.model.ReviewStatus
import com.expensetracker.domain.model.Transaction
import com.expensetracker.domain.model.TransactionType
import com.expensetracker.notification.SourceIdentificationResult
import java.math.BigDecimal
import java.util.UUID

sealed class ValidationResult {
    data class Valid(val transaction: Transaction) : ValidationResult()
    data class NeedsReview(val transaction: Transaction, val reason: String) : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()
}

class TransactionValidator {

    fun validate(
        parsed: ParsedTransactionData?,
        sourceResult: SourceIdentificationResult,
        detectionOutcome: DetectionOutcome,
        rawTimestamp: Long = System.currentTimeMillis()
    ): ValidationResult {
        val id = UUID.randomUUID().toString()
        val sourceId = when (sourceResult) {
            is SourceIdentificationResult.Recognized -> sourceResult.source.id
            is SourceIdentificationResult.Unknown -> sourceResult.rawIdentifier
            SourceIdentificationResult.Ignored -> null
        }

        if (parsed == null) {
            // If the source is recognized and the message appears transaction-related but parsing fails,
            // route to manual review per Requirement 14.
            val fallbackTransaction = Transaction(
                id = id,
                amount = BigDecimal.ZERO,
                currency = "INR",
                type = TransactionType.DEBIT,
                category = "Other",
                merchant = null,
                accountIdentifier = null,
                referenceId = null,
                transactionDate = rawTimestamp,
                sourceId = sourceId,
                status = com.expensetracker.domain.model.TransactionStatus.PENDING,
                reviewStatus = ReviewStatus.REVIEW_REQUIRED,
                notes = "Automated parsing was incomplete. Please review and enter transaction details."
            )
            return ValidationResult.NeedsReview(fallbackTransaction, "Parsing incomplete; requires manual review")
        }

        if (parsed.amount <= BigDecimal.ZERO) {
            return ValidationResult.Invalid("Transaction amount must be greater than zero")
        }

        val category = CategoryRuleEngine.categorize(parsed.merchant, parsed.type)

        // Determine if review is required
        val isSourceUnknown = sourceResult is SourceIdentificationResult.Unknown
        val isDetectionAmbiguous = detectionOutcome == DetectionOutcome.REVIEW_REQUIRED

        val reviewStatus = if (isSourceUnknown || isDetectionAmbiguous) {
            ReviewStatus.REVIEW_REQUIRED
        } else {
            ReviewStatus.CONFIRMED
        }

        val transaction = Transaction(
            id = id,
            amount = parsed.amount,
            currency = parsed.currency,
            type = parsed.type,
            category = category,
            merchant = parsed.merchant,
            accountIdentifier = parsed.accountIdentifier,
            referenceId = parsed.referenceId,
            transactionDate = parsed.transactionDate ?: rawTimestamp,
            sourceId = sourceId,
            status = parsed.status,
            reviewStatus = reviewStatus
        )

        return if (reviewStatus == ReviewStatus.REVIEW_REQUIRED) {
            val reason = if (isSourceUnknown) "Unknown notification source" else "Ambiguous transaction content"
            ValidationResult.NeedsReview(transaction, reason)
        } else {
            ValidationResult.Valid(transaction)
        }
    }
}

object CategoryRuleEngine {
    private val foodKeywords = listOf("swiggy", "zomato", "mcdonald", "starbucks", "kfc", "domino", "restaurant", "cafe", "groceries", "blinkit", "zepto", "instamart")
    private val shoppingKeywords = listOf("amazon", "flipkart", "myntra", "meesho", "zara", "ajio", "retail", "mart")
    private val transportKeywords = listOf("uber", "ola", "rapido", "metro", "fuel", "petrol", "shell", "hpcl", "bpcl", "ioc")
    private val entertainmentKeywords = listOf("netflix", "spotify", "hotstar", "prime video", "bookmyshow", "cinema", "pvr", "inox")
    private val billKeywords = listOf("electricity", "bescom", "airtel", "jio", "vodafone", "broadband", "water", "gas")

    fun categorize(merchant: String?, type: com.expensetracker.domain.model.TransactionType): String {
        if (type == com.expensetracker.domain.model.TransactionType.CREDIT) {
            val lower = merchant?.lowercase() ?: ""
            if (lower.contains("salary") || lower.contains("payroll")) return "Salary"
            return "Transfers"
        }

        if (merchant == null) return "Other"
        val lower = merchant.lowercase()

        return when {
            foodKeywords.any { lower.contains(it) } -> "Food"
            shoppingKeywords.any { lower.contains(it) } -> "Shopping"
            transportKeywords.any { lower.contains(it) } -> "Transportation"
            entertainmentKeywords.any { lower.contains(it) } -> "Entertainment"
            billKeywords.any { lower.contains(it) } -> "Bills"
            else -> "Other"
        }
    }
}
