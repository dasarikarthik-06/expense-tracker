package com.expensetracker.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("expense_tracker_prefs", Context.MODE_PRIVATE)

    private val _showLiveNotificationLogs = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_LIVE_LOGS, true) // default true for developer ease
    )
    val showLiveNotificationLogs: StateFlow<Boolean> = _showLiveNotificationLogs.asStateFlow()

    fun setShowLiveNotificationLogs(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LIVE_LOGS, enabled).apply()
        _showLiveNotificationLogs.value = enabled
    }

    companion object {
        private const val KEY_SHOW_LIVE_LOGS = "show_live_notification_logs"

        @Volatile
        private var INSTANCE: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
