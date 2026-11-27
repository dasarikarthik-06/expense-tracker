package com.expensetracker.notification

import com.expensetracker.domain.model.NotificationSource
import com.expensetracker.domain.model.RawNotificationData
import com.expensetracker.domain.model.SourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceIdentifierTest {

    private val identifier = SourceIdentifier()

    @Test
    fun `identifies Google Pay by package name`() {
        val raw = RawNotificationData(packageName = "com.google.android.apps.nbu.paisa.user")
        val result = identifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Recognized)
        val recognized = result as SourceIdentificationResult.Recognized
        assertEquals("Google Pay", recognized.source.displayName)
    }

    @Test
    fun `identifies PhonePe by package name`() {
        val raw = RawNotificationData(packageName = "com.phonepe.app")
        val result = identifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Recognized)
        val recognized = result as SourceIdentificationResult.Recognized
        assertEquals("PhonePe", recognized.source.displayName)
    }

    @Test
    fun `identifies SMS bank notification with standard header prefix`() {
        // e.g. "VK-HDFCBK" or "AD-SBINBNK"
        val raw = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK"
        )
        val result = identifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Recognized)
        val recognized = result as SourceIdentificationResult.Recognized
        assertEquals("HDFC Bank", recognized.source.displayName)
    }

    @Test
    fun `identifies SMS bank notification with raw sender ID`() {
        val raw = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "AXISBK"
        )
        val result = identifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Recognized)
        val recognized = result as SourceIdentificationResult.Recognized
        assertEquals("Axis Bank", recognized.source.displayName)
    }

    @Test
    fun `marks unknown SMS sender as Unknown for review`() {
        val raw = RawNotificationData(
            packageName = "com.google.android.apps.messaging",
            title = "VK-RANDOMCO"
        )
        val result = identifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Unknown)
        val unknown = result as SourceIdentificationResult.Unknown
        assertEquals("VK-RANDOMCO", unknown.rawIdentifier)
        assertEquals(SourceType.SMS_SENDER, unknown.sourceType)
    }

    @Test
    fun `ignores unrelated third-party apps`() {
        val raw = RawNotificationData(
            packageName = "com.instagram.android",
            title = "New comment"
        )
        val result = identifier.identify(raw)
        assertEquals(SourceIdentificationResult.Ignored, result)
    }

    @Test
    fun `supports user custom added source`() {
        val customSource = NotificationSource("c1", SourceType.ANDROID_PACKAGE, "com.custom.bankapp", "Custom Bank", true)
        val customIdentifier = SourceIdentifier(customSourcesProvider = { listOf(customSource) })

        val raw = RawNotificationData(packageName = "com.custom.bankapp")
        val result = customIdentifier.identify(raw)
        assertTrue(result is SourceIdentificationResult.Recognized)
        assertEquals("Custom Bank", (result as SourceIdentificationResult.Recognized).source.displayName)
    }
}
