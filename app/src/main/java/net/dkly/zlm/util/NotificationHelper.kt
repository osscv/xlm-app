package net.dkly.zlm.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.receiver.ReminderReceiver
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object NotificationHelper {
    const val CHANNEL_ID = "zlm_reminders"
    const val CHANNEL_NAME = "打卡提醒"

    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "打卡提醒通知"
            enableVibration(true)
        }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    fun scheduleReminder(context: Context, category: Category) {
        if (!category.reminderEnabled) {
            cancelReminder(context, category.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Schedule for specific date if set
        if (!category.reminderSpecificDate.isNullOrEmpty()) {
            scheduleSpecificDateReminder(context, alarmManager, category)
        }

        // Schedule for recurring days
        if (category.reminderDays.isNotEmpty()) {
            scheduleRecurringReminder(context, alarmManager, category)
        }
    }

    private fun scheduleSpecificDateReminder(
        context: Context,
        alarmManager: AlarmManager,
        category: Category
    ) {
        val specificDate = LocalDate.parse(
            category.reminderSpecificDate,
            DateTimeFormatter.ISO_LOCAL_DATE
        )
        val reminderTime = LocalTime.of(category.reminderTimeHour, category.reminderTimeMinute)
        val dateTime = LocalDateTime.of(specificDate, reminderTime)

        // Only schedule if in the future
        if (dateTime.isAfter(LocalDateTime.now())) {
            val triggerTime = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = createReminderIntent(context, category, isSpecificDate = true)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (category.id * 100).toInt(), // Unique ID for specific date
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    private fun scheduleRecurringReminder(
        context: Context,
        alarmManager: AlarmManager,
        category: Category
    ) {
        val days = category.reminderDays.split(",")
            .filter { it.isNotEmpty() }
            .map { it.toInt() }

        days.forEach { dayOfWeek ->
            val nextOccurrence = getNextOccurrence(
                dayOfWeek,
                category.reminderTimeHour,
                category.reminderTimeMinute
            )

            val triggerTime = nextOccurrence.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = createReminderIntent(context, category, isSpecificDate = false)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (category.id * 10 + dayOfWeek).toInt(), // Unique ID per day
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Use setRepeating for weekly reminders
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    private fun getNextOccurrence(dayOfWeek: Int, hour: Int, minute: Int): LocalDateTime {
        val now = LocalDateTime.now()
        val targetDay = when (dayOfWeek) {
            1 -> DayOfWeek.MONDAY
            2 -> DayOfWeek.TUESDAY
            3 -> DayOfWeek.WEDNESDAY
            4 -> DayOfWeek.THURSDAY
            5 -> DayOfWeek.FRIDAY
            6 -> DayOfWeek.SATURDAY
            7 -> DayOfWeek.SUNDAY
            else -> DayOfWeek.MONDAY
        }

        var nextDate = now.toLocalDate().with(TemporalAdjusters.nextOrSame(targetDay))
        var nextDateTime = LocalDateTime.of(nextDate, LocalTime.of(hour, minute))

        // If the time has already passed today, schedule for next week
        if (nextDateTime.isBefore(now) || nextDateTime.isEqual(now)) {
            nextDate = nextDate.plusWeeks(1)
            nextDateTime = LocalDateTime.of(nextDate, LocalTime.of(hour, minute))
        }

        return nextDateTime
    }

    private fun createReminderIntent(
        context: Context,
        category: Category,
        isSpecificDate: Boolean
    ): Intent {
        return Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_CATEGORY_ID, category.id)
            putExtra(ReminderReceiver.EXTRA_CATEGORY_NAME, category.name)
            putExtra(ReminderReceiver.EXTRA_IS_SPECIFIC_DATE, isSpecificDate)
        }
    }

    fun cancelReminder(context: Context, categoryId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel specific date reminder
        val specificIntent = Intent(context, ReminderReceiver::class.java)
        val specificPendingIntent = PendingIntent.getBroadcast(
            context,
            (categoryId * 100).toInt(),
            specificIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        specificPendingIntent?.let { alarmManager.cancel(it) }

        // Cancel all day reminders
        for (day in 1..7) {
            val dayIntent = Intent(context, ReminderReceiver::class.java)
            val dayPendingIntent = PendingIntent.getBroadcast(
                context,
                (categoryId * 10 + day).toInt(),
                dayIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            dayPendingIntent?.let { alarmManager.cancel(it) }
        }
    }
}
