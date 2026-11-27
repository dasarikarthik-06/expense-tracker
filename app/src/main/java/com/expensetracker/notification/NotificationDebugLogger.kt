package com.expensetracker.notification

import com.expensetracker.domain.model.RawNotificationData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NotificationLogItem(
    val id: Long = System.currentTimeMillis() + (0..999).random(),
    val timestamp: Long,
    val packageName: String,
    val title: String?,
    val text: String?,
    val status: String // e.g. "PROCESSED_CONFIRMED", "SAVED_REVIEW_REQUIRED", "IGNORED_NON_TRANSACTION", "IGNORED_UNRECOGNIZED_SOURCE"
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
}

object NotificationDebugLogger {
    private val _logs = MutableStateFlow<List<NotificationLogItem>>(emptyList())
    val logs: StateFlow<List<NotificationLogItem>> = _logs.asStateFlow()

    fun log(data: RawNotificationData, status: String) {
        val item = NotificationLogItem(
            timestamp = data.timestamp,
            packageName = data.packageName,
            title = data.title,
            text = data.text,
            status = status
        )
        // Keep the latest 50 events in memory
        _logs.value = listOf(item) + _logs.value.take(49)
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
