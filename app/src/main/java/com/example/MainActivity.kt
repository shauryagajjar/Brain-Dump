package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.BrainDumpRepository
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.BrainDumpViewModel
import com.example.ui.viewmodel.BrainDumpViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 0. Initialize Notification Reminders Channel
        com.example.util.NotificationHelper.createNotificationChannel(applicationContext)

        // 1. Initialize Room Database and Repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = BrainDumpRepository(database.brainDumpDao, applicationContext)

        // 2. Instantiate ViewModel using customized ViewModelProvider Factory
        val viewModel = ViewModelProvider(this, BrainDumpViewModelFactory(repository))[BrainDumpViewModel::class.java]

        setContent {
            MyApplicationTheme {
                HomeScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

