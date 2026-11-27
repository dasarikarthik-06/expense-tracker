package com.expensetracker.transaction

import com.expensetracker.domain.model.TransactionStatus
import com.expensetracker.domain.model.TransactionType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TransactionParser {

    // Prefix amount regex: INR 15,000.00, Rs. 15000, Rs 1,500.50, ₹15,000, etc.
    private val prefixAmountRegex = Regex(
        """(?i)(?:inr|rs\.?|inr\.|₹)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\b"""
    )

    // Suffix amount regex: 15000 INR, 1,500.50 Rs, etc.
    private val suffixAmountRegex = Regex(
        """(?i)\b([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(?:inr|rs\.?|₹)\b"""
    )

    // Status regexes: FAILED, PENDING, REVERSED
    private val failedRegex = Regex("""(?i)\b(?:failed|declined|unsuccessful|rejected)\b""")
    private val pendingRegex = Regex("""(?i)\b(?:pending|in\s*progress|processing)\b""")
    private val reversedRegex = Regex("""(?i)\b(?:reversed|reversal)\b""")

    // Debit vs Credit detection patterns
    private val debitRegex = Regex("""(?i)\b(?:debited|spent|paid|withdrawn|dr|sent|deducted)\b""")
    private val creditRegex = Regex("""(?i)\b(?:credited|received|deposited|refund|cashback|cr)\b""")

    // Account / Card identifier: "a/c xx1234", "account ending 5678", "card XX1234", "A/c *1234", "VPA", etc.
    private val accountRegex = Regex(
        """(?i)(?:a/c|acct|account|card)\s*(?:no\.?|ending|ending with)?\s*[:\s]*([xX*]*\d{3,6}|\d{3,6})"""
    )

    // Merchant / Payee extraction: "towards AMAZON", "to JOHN DOE", "at STARBUCKS", "from SALARY", "for SWIGGY"
    // Also supports beneficiary credit clauses like "; DASARI KARTHIK credited."
    private val towardsAtMerchantRegex = Regex(
        """(?i)(?:towards|at|for)\s+([A-Za-z0-9&.\-']+(?:\s+[A-Za-z0-9&.\-']+)*?)(?=\s+(?:is|at|on|ref|upi|avl|bal|using|thru|through|via|\.|\,|$))"""
    )
    private val generalMerchantRegex = Regex(
        """(?i)(?:to|from|info(?:\s*[:\-])?)\s+([A-Za-z0-9&.\-']+(?:\s+[A-Za-z0-9&.\-']+)*?)(?=\s+(?:is|at|on|ref|upi|avl|bal|using|thru|through|via|\.|\,|$))"""
    )
    private val beneficiaryCreditedRegex = Regex(
        """(?i)(?:;\s*|\b)([A-Za-z0-9&.\-']+(?:\s+[A-Za-z0-9&.\-']+)*?)\s+credited\b"""
    )

    // Reference ID / UPI Ref / UTR / Txn ID
    private val referenceRegex = Regex(
        """(?i)(?:ref(?:\s*no)?|rrn|txn(?:\s*id)?|upi\s*ref(?:\s*no)?|utr)\s*[:\s#]*([A-Za-z0-9]{6,25})"""
    )

    // Common Indian bank date patterns:
    private val dateRegex = Regex(
        """\b(\d{1,2}[-/](?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec|\d{1,2})[-/]\d{2,4}(?:\s+\d{1,2}:\d{2}(?::\d{2})?)?)\b""",
        RegexOption.IGNORE_CASE
    )

    fun parse(text: String?, fallbackTimestamp: Long = System.currentTimeMillis()): ParsedTransactionData? {
        if (text.isNullOrBlank()) return null

        val amount = extractAmount(text) ?: return null

        // Status extraction
        val status = when {
            failedRegex.containsMatchIn(text) -> TransactionStatus.FAILED
            pendingRegex.containsMatchIn(text) -> TransactionStatus.PENDING
            reversedRegex.containsMatchIn(text) -> TransactionStatus.REVERSED
            else -> TransactionStatus.SUCCESS
        }

        // Debit / Credit type extraction
        val isDebit = debitRegex.containsMatchIn(text)
        val isCredit = creditRegex.containsMatchIn(text)
        val type = when {
            isDebit -> TransactionType.DEBIT
            isCredit -> TransactionType.CREDIT
            else -> TransactionType.DEBIT
        }

        // Account identifier
        val accountIdentifier = accountRegex.find(text)?.groupValues?.get(1)?.trim()

        // Merchant / Description
        var rawMerchant = towardsAtMerchantRegex.find(text)?.groupValues?.get(1)?.trim()
            ?: generalMerchantRegex.find(text)?.groupValues?.get(1)?.trim()
            ?: beneficiaryCreditedRegex.find(text)?.groupValues?.get(1)?.trim()

        var merchant: String? = rawMerchant
        if (merchant != null) {
            merchant = merchant.replace(Regex("""(?i)\b(via|on|using|through|balance|bal)\b.*"""), "")
                .trimEnd('.', ',', ' ', ';')
                .trim()
            // Avoid matching account identifiers or "your account" as merchant
            val isAccountRef = merchant.equals("your account", ignoreCase = true) ||
                    merchant.startsWith("your account", ignoreCase = true) ||
                    merchant.startsWith("a/c", ignoreCase = true) ||
                    merchant.startsWith("acct", ignoreCase = true) ||
                    merchant.startsWith("account", ignoreCase = true) ||
                    merchant.startsWith("card", ignoreCase = true)

            if (isAccountRef) {
                // Try to find a secondary merchant clause (e.g. "towards", "from")
                merchant = towardsAtMerchantRegex.find(text)?.groupValues?.get(1)
                    ?.replace(Regex("""(?i)\b(via|on|using|through|balance|bal)\b.*"""), "")
                    ?.trimEnd('.', ',', ' ', ';')
                    ?.trim()
                if (merchant?.startsWith("a/c", ignoreCase = true) == true ||
                    merchant?.startsWith("account", ignoreCase = true) == true) {
                    merchant = null
                }
            }
            if (merchant?.isBlank() == true) merchant = null
        }

        // Reference ID
        val referenceId = referenceRegex.find(text)?.groupValues?.get(1)?.trim()

        // Date
        val transactionDate = parseDate(text) ?: fallbackTimestamp

        return ParsedTransactionData(
            amount = amount,
            currency = "INR",
            type = type,
            merchant = merchant,
            accountIdentifier = accountIdentifier,
            referenceId = referenceId,
            transactionDate = transactionDate,
            status = status
        )
    }

    private fun extractAmount(text: String): BigDecimal? {
        // Strip out balance info so available balance doesn't get picked as transaction amount
        val cleanedText = text.replace(Regex("""(?i)\b(?:bal(?:ance)?|avl\s*bal(?:ance)?|available\s*balance)\s*[:\s]*(?:inr|rs\.?|inr\.|₹)?\s*[0-9,]+(?:\.[0-9]{1,2})?"""), "")

        // Try prefix pattern first (e.g. INR 15,000.00, Rs. 15000, ₹15,000)
        prefixAmountRegex.find(cleanedText)?.let { match ->
            val cleanStr = match.groupValues[1].replace(",", "")
            try {
                return BigDecimal(cleanStr)
            } catch (_: Exception) {}
        }

        // Try suffix pattern (e.g. 15000 INR, 1,500.50 Rs)
        suffixAmountRegex.find(cleanedText)?.let { match ->
            val cleanStr = match.groupValues[1].replace(",", "")
            try {
                return BigDecimal(cleanStr)
            } catch (_: Exception) {}
        }

        return null
    }

    private fun parseDate(text: String): Long? {
        val dateStr = dateRegex.find(text)?.groupValues?.get(1)?.trim() ?: return null
        val formats = listOf(
            "dd-MMM-yyyy HH:mm:ss",
            "dd-MMM-yyyy HH:mm",
            "dd-MMM-yyyy",
            "dd-MM-yyyy HH:mm:ss",
            "dd-MM-yyyy HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm",
            "dd-MM-yy HH:mm:ss",
            "dd-MM-yy HH:mm",
            "dd/MM/yy HH:mm:ss",
            "dd/MM/yy HH:mm",
            "dd-MM-yyyy",
            "dd/MM/yyyy",
            "dd-MMM-yy",
            "dd/MM/yy",
            "dd-MM-yy"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    isLenient = false
                    timeZone = TimeZone.getDefault()
                }
                val date = sdf.parse(dateStr)
                if (date != null) {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = date
                    // Guard against 2-digit year being mistakenly parsed as AD 0026
                    if (cal.get(java.util.Calendar.YEAR) < 100) {
                        cal.add(java.util.Calendar.YEAR, 2000)
                    }
                    return cal.timeInMillis
                }
            } catch (_: Exception) {}
        }
        return null
    }
}
