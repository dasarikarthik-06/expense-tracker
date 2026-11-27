package com.expensetracker.domain.model

enum class SourceType {
    ANDROID_PACKAGE,
    SMS_SENDER
}

data class NotificationSource(
    val id: String,
    val sourceType: SourceType,
    val identifier: String,
    val displayName: String,
    val isTrusted: Boolean = false
)
