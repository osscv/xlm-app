package net.dkly.zlm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.dkly.zlm.data.database.AppDatabase
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.util.NotificationHelper

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Reschedule all reminders after boot
            CoroutineScope(Dispatchers.IO).launch {
                val database = AppDatabase.getDatabase(context)
                val repository = CheckInRepository(
                    database.categoryDao(),
                    database.checkInDao()
                )

                // Get all categories with reminders enabled
                val categories = repository.getAllCategories().first()
                val sensitiveCategories = repository.getSensitiveCategories().first()
                val allCategories = categories + sensitiveCategories

                allCategories
                    .filter { it.reminderEnabled }
                    .forEach { category ->
                        NotificationHelper.scheduleReminder(context, category)
                    }
            }
        }
    }
}
