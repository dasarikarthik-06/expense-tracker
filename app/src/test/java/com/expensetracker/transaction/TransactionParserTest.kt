package com.expensetracker.transaction

import com.expensetracker.domain.model.TransactionStatus
import com.expensetracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class TransactionParserTest {

    private val parser = TransactionParser()

    @Test
    fun `parses user test salary credit SMS notification accurately`() {
        val input = "INR 15,000.00 credited to your account from SALARY. Ref: TXN998877"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("15000.00"), parsed!!.amount)
        assertEquals("INR", parsed.currency)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertEquals("TXN998877", parsed.referenceId)
        assertEquals(TransactionStatus.SUCCESS, parsed.status)
    }

    @Test
    fun `parses Rs format with dot and no decimals`() {
        val input = "Rs. 15000 debited from a/c XX1234 towards RENT. Ref: REF123"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("15000"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed!!.type)
        assertEquals("RENT", parsed!!.merchant)
        assertEquals("REF123", parsed!!.referenceId)
    }

    @Test
    fun `parses Rs format with comma and decimals`() {
        val input = "Rs 1,500.50 spent on your card XX5678 at GROCERY MART."
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("1500.50"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed!!.type)
        assertEquals("XX5678", parsed!!.accountIdentifier)
    }

    @Test
    fun `parses rupee symbol with comma`() {
        val input = "₹15,000 debited towards LAPTOP STORE on 26-Nov-2026."
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("15000"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed!!.type)
    }

    @Test
    fun `parses suffix currency format like 15000 INR`() {
        val input = "A/c 1234 debited by 15000 INR towards AMAZON. Ref: TXN5544"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("15000"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed!!.type)
        assertEquals("AMAZON", parsed!!.merchant)
    }

    @Test
    fun `detects failed transaction status`() {
        val input = "Payment of INR 500 towards UBER failed due to technical issues."
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("500"), parsed!!.amount)
        assertEquals(TransactionStatus.FAILED, parsed!!.status)
    }

    @Test
    fun `detects pending transaction status`() {
        val input = "Transaction of Rs. 1200 to ZOMATO is pending confirmation from your bank."
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("1200"), parsed!!.amount)
        assertEquals(TransactionStatus.PENDING, parsed!!.status)
    }

    @Test
    fun `returns null if no valid amount found`() {
        val input = "Your account has been debited for monthly charges."
        val parsed = parser.parse(input)
        assertNull(parsed)
    }

    @Test
    fun `parses IDFC bank debit transfer SMS accurately without picking balance`() {
        val input = "Your A/c XX2384 debited by Rs. 1.00 on 26/11/26; DASARI KARTHIK credited. RRN 669610048910. Available balance Rs. 75,732.43. Team IDFC FIRST Bank"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("1.00"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("DASARI KARTHIK", parsed.merchant)
        assertEquals("XX2384", parsed.accountIdentifier)
        assertEquals("669610048910", parsed.referenceId)
    }

    @Test
    fun `parses IDFC bank credit SMS with 2-digit year and time correctly into current year`() {
        val input = "Your A/C XXXXX192384 is credited with INR 1.00 on 27/11/26 11:57. Your new balance is INR"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("1.00"), parsed!!.amount)
        assertEquals(TransactionType.CREDIT, parsed.type)
        assertNotNull(parsed.transactionDate)
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = parsed.transactionDate!!
        assertEquals(2026, cal.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.NOVEMBER, cal.get(java.util.Calendar.MONTH))
        assertEquals(27, cal.get(java.util.Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `parses Bank of Baroda debit SMS accurately`() {
        val input = "VM-BOBSMS-S: Rs.1.00 Dr. from A/C XXXXXX2652 and Cr. to"
        val parsed = parser.parse(input)
        assertNotNull(parsed)
        assertEquals(BigDecimal("1.00"), parsed!!.amount)
        assertEquals(TransactionType.DEBIT, parsed.type)
        assertEquals("XXXXXX2652", parsed.accountIdentifier)
    }
}
