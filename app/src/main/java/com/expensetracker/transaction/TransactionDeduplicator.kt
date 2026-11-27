package com.expensetracker.transaction

import com.expensetracker.domain.model.Transaction
import kotlin.math.abs

sealed class DeduplicationResult {
    object Unique : DeduplicationResult()
    object Duplicate : DeduplicationResult()
    data class Conflict(val reason: String) : DeduplicationResult()
}

class TransactionDeduplicator {

    // Threshold for duplicate detection when referenceId is missing (within 5 minutes)
    private val timeToleranceMs = 5 * 60 * 1000L

    fun evaluate(incoming: Transaction, existingTransactions: List<Transaction>): DeduplicationResult {
        // Priority 1: When reference ID is available
        if (!incoming.referenceId.isNullOrBlank()) {
            val matchingRefTransactions = existingTransactions.filter {
                !it.referenceId.isNullOrBlank() && it.referenceId.equals(incoming.referenceId, ignoreCase = true)
            }

            if (matchingRefTransactions.isNotEmpty()) {
                // Check if any matching transaction has the same amount and same type
                val exactMatch = matchingRefTransactions.find { existing ->
                    val sameAmount = existing.amount.compareTo(incoming.amount) == 0
                    val sameType = existing.type == incoming.type
                    sameAmount && sameType
                }

                if (exactMatch != null) {
                    return DeduplicationResult.Duplicate
                }

                // Reference ID matches, but amount or type differs -> Reference Conflict
                return DeduplicationResult.Conflict(
                    "Matching reference ID (${incoming.referenceId}) found with conflicting amount or transaction type."
                )
            }
        }

        // Priority 2: Fallback when reference ID is missing or unique
        // We match by amount, transaction type, account identifier, merchant, and timestamp
        val isFallbackDuplicate = existingTransactions.any { existing ->
            // Only consider fallback matching if neither has a distinct reference ID
            val neitherHasConflictingRef = incoming.referenceId.isNullOrBlank() && existing.referenceId.isNullOrBlank()
            if (!neitherHasConflictingRef) return@any false

            val sameAmount = existing.amount.compareTo(incoming.amount) == 0
            val sameType = existing.type == incoming.type
            val timeDiff = abs(existing.transactionDate - incoming.transactionDate)
            val sameTimeWindow = timeDiff <= timeToleranceMs

            val sameAccount = if (incoming.accountIdentifier != null && existing.accountIdentifier != null) {
                existing.accountIdentifier.equals(incoming.accountIdentifier, ignoreCase = true)
            } else {
                true
            }

            val sameMerchant = if (incoming.merchant != null && existing.merchant != null) {
                existing.merchant.equals(incoming.merchant, ignoreCase = true)
            } else {
                true
            }

            sameAmount && sameType && sameTimeWindow && sameAccount && sameMerchant
        }

        return if (isFallbackDuplicate) DeduplicationResult.Duplicate else DeduplicationResult.Unique
    }

    fun isDuplicate(incoming: Transaction, existingTransactions: List<Transaction>): Boolean {
        return evaluate(incoming, existingTransactions) is DeduplicationResult.Duplicate
    }
}
