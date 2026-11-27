package com.expensetracker.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.expensetracker.data.database.AppDatabase
import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.domain.model.RawNotificationData

class NotificationListener : NotificationListenerService() {

    private lateinit var processor: NotificationProcessor

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getDatabase(applicationContext)
        val repo = TransactionRepository(db)
        processor = NotificationProcessor(
            sourceIdentifier = SourceIdentifier(),
            repositoryProvider = { repo }
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val notification = sbn.notification ?: return

        // Ignore group summary notifications (e.g. Google Messages bundle summaries which have null title & text)
        if ((notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) != 0) {
            return
        }

        // Ignore ongoing foreground system notifications (e.g. "Messages is doing work in the background")
        if ((notification.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notification.flags and android.app.Notification.FLAG_FOREGROUND_SERVICE) != 0) {
            return
        }

        val packageName = sbn.packageName ?: return
        val extras = notification.extras ?: return

        var title = extras.getCharSequence("android.title")?.toString()
        var text = extras.getCharSequence("android.text")?.toString()
        val subText = extras.getCharSequence("android.subText")?.toString()

        // Fallback 1: If text is empty or is a generic placeholder, try bigText
        if (text.isNullOrBlank() || text.contains("content hidden", ignoreCase = true)) {
            val bigText = extras.getCharSequence("android.bigText")?.toString()
            if (!bigText.isNullOrBlank() && !bigText.contains("content hidden", ignoreCase = true)) {
                text = bigText
            }
        }

        // Fallback 2: For MessagingStyle notifications (used by Google Messages, Samsung Messages, etc.)
        // messages are stored in "android.messages" bundle array
        if (text.isNullOrBlank() || text.contains("content hidden", ignoreCase = true)) {
            val messages = extras.getParcelableArray("android.messages")
            if (messages != null && messages.isNotEmpty()) {
                val lastMsg = messages.lastOrNull()
                if (lastMsg is android.os.Bundle) {
                    val msgText = lastMsg.getCharSequence("text")?.toString()
                    val msgSender = lastMsg.getCharSequence("sender")?.toString()
                    if (!msgText.isNullOrBlank()) {
                        text = msgText
                    }
                    if (title.isNullOrBlank() && !msgSender.isNullOrBlank()) {
                        title = msgSender
                    }
                }
            }
        }

        // Fallback 3: Ticker text
        if (text.isNullOrBlank() || text.contains("content hidden", ignoreCase = true)) {
            val ticker = notification.tickerText?.toString()
            if (!ticker.isNullOrBlank()) {
                text = ticker
            }
        }

        // If both title and text are blank, ignore early
        if (title.isNullOrBlank() && text.isNullOrBlank()) {
            return
        }

        val rawData = RawNotificationData(
            packageName = packageName,
            title = title,
            text = text,
            subText = subText,
            timestamp = sbn.postTime
        )

        processor.process(rawData)
    }
}
