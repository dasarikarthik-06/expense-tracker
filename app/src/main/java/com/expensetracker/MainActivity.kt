package com.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import com.expensetracker.data.database.AppDatabase
import com.expensetracker.data.repository.TransactionRepository
import com.expensetracker.ui.dashboard.DashboardScreen
import com.expensetracker.ui.dashboard.DashboardViewModel
import com.expensetracker.ui.review.ReviewQueueScreen
import com.expensetracker.ui.settings.SettingsScreen

enum class AppScreen {
    DASHBOARD,
    REVIEW_QUEUE,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private lateinit var processor: com.expensetracker.notification.NotificationProcessor

    private val viewModel: DashboardViewModel by viewModels {
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TransactionRepository(database)
        val prefs = com.expensetracker.data.preferences.AppPreferences.getInstance(applicationContext)
        DashboardViewModel.Factory(repository, prefs)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TransactionRepository(database)
        processor = com.expensetracker.notification.NotificationProcessor(
            sourceIdentifier = com.expensetracker.notification.SourceIdentifier(),
            repositoryProvider = { repository }
        )

        setContent {
            MaterialTheme {
                Surface {
                    var currentScreen by remember { mutableStateOf(AppScreen.DASHBOARD) }

                    when (currentScreen) {
                        AppScreen.DASHBOARD -> DashboardScreen(
                            viewModel = viewModel,
                            notificationProcessor = processor,
                            onNavigateToReviewQueue = { currentScreen = AppScreen.REVIEW_QUEUE },
                            onNavigateToSettings = { currentScreen = AppScreen.SETTINGS }
                        )
                        AppScreen.REVIEW_QUEUE -> ReviewQueueScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = AppScreen.DASHBOARD }
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = AppScreen.DASHBOARD }
                        )
                    }
                }
            }
        }
    }
}
