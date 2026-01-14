package net.dkly.zlm.receiver

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import net.dkly.zlm.MainActivity
import net.dkly.zlm.R
import net.dkly.zlm.util.NotificationHelper

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_CATEGORY_ID = "category_id"
        const val EXTRA_CATEGORY_NAME = "category_name"
        const val EXTRA_IS_SPECIFIC_DATE = "is_specific_date"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val categoryId = intent.getLongExtra(EXTRA_CATEGORY_ID, -1)
        val categoryName = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: "打卡"
        val isSpecificDate = intent.getBooleanExtra(EXTRA_IS_SPECIFIC_DATE, false)

        if (categoryId == -1L) return

        showNotification(context, categoryId, categoryName)

        // If not a specific date reminder, reschedule for next week
        if (!isSpecificDate) {
            // The alarm will be rescheduled when the app opens
            // or we can reschedule here if needed
        }
    }

    private fun showNotification(context: Context, categoryId: Long, categoryName: String) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to_category", categoryId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            categoryId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("打卡提醒")
            .setContentText("该「$categoryName」打卡了！")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(categoryId.toInt(), notification)
        } catch (e: SecurityException) {
            // Notification permission not granted
        }
    }
}
