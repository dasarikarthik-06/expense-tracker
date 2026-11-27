package com.expensetracker.notification

import com.expensetracker.domain.model.NotificationSource
import com.expensetracker.domain.model.RawNotificationData
import com.expensetracker.domain.model.SourceType

sealed class SourceIdentificationResult {
    data class Recognized(val source: NotificationSource) : SourceIdentificationResult()
    data class Unknown(val rawIdentifier: String, val sourceType: SourceType) : SourceIdentificationResult()
    object Ignored : SourceIdentificationResult()
}

class SourceIdentifier(
    private val customSourcesProvider: () -> List<NotificationSource> = { emptyList() }
) {
    // Regex to extract bank SMS sender headers such as AD-HDFCBK-S, VK-SBINBNK, AX-AXISBK, etc.
    private val smsHeaderRegex = Regex("^[A-Za-z]{2}-([A-Za-z0-9]{3,9})(-[A-Za-z0-9]+)?$")

    fun identify(notification: RawNotificationData): SourceIdentificationResult {
        val customSources = customSourcesProvider()
        val allPackages = (customSources.filter { it.sourceType == SourceType.ANDROID_PACKAGE } + DefaultSources.KNOWN_PACKAGES)
            .associateBy { it.identifier }

        // Check if package directly matches known financial app
        allPackages[notification.packageName]?.let {
            return SourceIdentificationResult.Recognized(it)
        }

        // Check if package is an SMS app
        if (DefaultSources.SMS_PACKAGES.contains(notification.packageName)) {
            val senderCandidate = extractSmsSender(notification.title, notification.subText)
            val allSenders = (customSources.filter { it.sourceType == SourceType.SMS_SENDER } + DefaultSources.KNOWN_SMS_SENDERS)
                .associateBy { it.identifier.uppercase() }

            if (senderCandidate != null) {
                val cleanSender = normalizeSmsSender(senderCandidate)
                val matched = allSenders[cleanSender.uppercase()]
                if (matched != null) {
                    return SourceIdentificationResult.Recognized(matched)
                }
            }

            // Fallback: If sender header wasn't recognized or title was a contact name,
            // check if the message text itself mentions a known bank (e.g. "Team IDFC FIRST Bank", "HDFC Bank")
            val messageText = notification.text ?: ""
            val matchedByBody = allSenders.values.find { source ->
                messageText.contains(source.displayName, ignoreCase = true) ||
                messageText.contains(source.identifier, ignoreCase = true)
            }
            if (matchedByBody != null) {
                return SourceIdentificationResult.Recognized(matchedByBody)
            }

            return if (senderCandidate != null) {
                SourceIdentificationResult.Unknown(senderCandidate, SourceType.SMS_SENDER)
            } else {
                SourceIdentificationResult.Unknown("UNKNOWN_SMS", SourceType.SMS_SENDER)
            }
        }

        // Unknown package
        return SourceIdentificationResult.Ignored
    }

    private fun extractSmsSender(title: String?, subText: String?): String? {
        val candidate = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: subText?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        return candidate
    }

    fun normalizeSmsSender(sender: String): String {
        val trimmed = sender.trim()
        val match = smsHeaderRegex.matchEntire(trimmed)
        return match?.groupValues?.get(1) ?: trimmed
    }
}
