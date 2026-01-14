package net.dkly.zlm

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.rememberNavController
import net.dkly.zlm.data.database.AppDatabase
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.ui.navigation.NavGraph
import net.dkly.zlm.ui.theme.X了吗Theme
import net.dkly.zlm.util.NotificationHelper

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channel
        NotificationHelper.createNotificationChannel(this)

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = CheckInRepository(
            categoryDao = database.categoryDao(),
            checkInDao = database.checkInDao()
        )
        val prefs = getSharedPreferences("zlm_prefs", Context.MODE_PRIVATE)

        setContent {
            X了吗Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavGraph(
                        navController = navController,
                        repository = repository,
                        prefs = prefs
                    )
                }
            }
        }
    }
}
