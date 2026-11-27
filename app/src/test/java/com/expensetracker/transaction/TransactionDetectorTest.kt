package com.expensetracker.transaction

import com.expensetracker.domain.model.DetectionOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionDetectorTest {

    private val detector = TransactionDetector()

    @Test
    fun `detects valid debit transaction as CONFIRMED`() {
        val msg = "Your account XX1234 is debited by INR 500 towards AMAZON on 26-Nov-2026."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.CONFIRMED, outcome)
    }

    @Test
    fun `detects valid credit transaction as CONFIRMED`() {
        val msg = "INR 10,000 credited to your account from SALARY."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.CONFIRMED, outcome)
    }

    @Test
    fun `detects non-transaction card dispatch as NOT_A_TRANSACTION`() {
        val msg = "Your new debit card has been dispatched."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.NOT_A_TRANSACTION, outcome)
    }

    @Test
    fun `detects debit card ready for collection as NOT_A_TRANSACTION`() {
        val msg = "Your debit card is ready for collection at our Indiranagar branch."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.NOT_A_TRANSACTION, outcome)
    }

    @Test
    fun `detects OTP message as NOT_A_TRANSACTION`() {
        val msg = "Your OTP for login is 492019. Do not share your password or OTP with anyone."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.NOT_A_TRANSACTION, outcome)
    }

    @Test
    fun `detects debited message without amount as REVIEW_REQUIRED`() {
        val msg = "Your account XX1234 was debited for recent order."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.REVIEW_REQUIRED, outcome)
    }

    @Test
    fun `detects promotional loan message as NOT_A_TRANSACTION`() {
        val msg = "Congratulations! You are eligible for a pre-approved loan of Rs. 500,000. Click to apply."
        val outcome = detector.detect(msg)
        assertEquals(DetectionOutcome.NOT_A_TRANSACTION, outcome)
    }
}
