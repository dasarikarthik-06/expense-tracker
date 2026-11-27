package com.expensetracker.transaction

import com.expensetracker.domain.model.DetectionOutcome

class TransactionDetector {

    // Keywords that indicate financial activities
    private val debitKeywords = listOf(
        "debited", "spent", "paid", "sent", "deducted", "withdrawn", "withdrawal",
        "purchase", "transaction of", "dr", "txn of"
    )

    private val creditKeywords = listOf(
        "credited", "received", "deposited", "refund", "reversed", "cashback",
        "cr", "added to", "loaded"
    )

    // Keywords that indicate non-transactions (promotional, informational, service requests)
    private val nonTransactionPhrases = listOf(
        "ready for collection",
        "card dispatched",
        "card delivered",
        "statement available",
        "statement generated",
        "request received",
        "login otp",
        "verification code",
        "is your otp",
        "do not share your password",
        "click to apply",
        "pre-approved loan",
        "offer for you",
        "congratulations! you are eligible",
        "upgrade your card",
        "update your kyc",
        "pin generated successfully",
        "welcome to",
        "reward points"
    )

    // Amount indicator patterns e.g. Rs. 500, INR 1,200.50, Rs 500, Rs.500, ₹500, 15000 INR
    private val prefixAmountPattern = Regex("""(?i)(?:inr|rs\.?|inr\.|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)""")
    private val suffixAmountPattern = Regex("""(?i)\b([0-9,]+(?:\.[0-9]{1,2})?)\s*(?:inr|rs\.?|₹)\b""")

    fun detect(text: String?): DetectionOutcome {
        if (text.isNullOrBlank()) {
            return DetectionOutcome.NOT_A_TRANSACTION
        }

        val lower = text.lowercase()

        // 1. Check if it matches obvious non-transaction phrases
        if (nonTransactionPhrases.any { lower.contains(it) }) {
            return DetectionOutcome.NOT_A_TRANSACTION
        }

        // 2. Check for currency / amount pattern
        val hasAmount = prefixAmountPattern.containsMatchIn(lower) || suffixAmountPattern.containsMatchIn(lower)

        // 3. Check for debit or credit indicator
        val hasDebit = debitKeywords.any { containsWordOrPhrase(lower, it) }
        val hasCredit = creditKeywords.any { containsWordOrPhrase(lower, it) }

        if (!hasDebit && !hasCredit) {
            return DetectionOutcome.NOT_A_TRANSACTION
        }

        // If it has financial keywords and explicit amount, it's CONFIRMED
        if (hasAmount && (hasDebit || hasCredit)) {
            return DetectionOutcome.CONFIRMED
        }

        // Has debit/credit keywords but missing amount or ambiguous
        return DetectionOutcome.REVIEW_REQUIRED
    }

    private fun containsWordOrPhrase(text: String, wordOrPhrase: String): Boolean {
        // match word boundary if single word, or plain contains if phrase
        return if (wordOrPhrase.contains(" ")) {
            text.contains(wordOrPhrase)
        } else {
            Regex("""\b${Regex.escape(wordOrPhrase)}\b""").containsMatchIn(text)
        }
    }
}
