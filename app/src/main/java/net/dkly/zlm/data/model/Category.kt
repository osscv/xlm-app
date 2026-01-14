package net.dkly.zlm.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val allowMultiplePerDay: Boolean = false,
    val checkedColor: Long = 0xFF4CAF50, // Default green
    val checkInIntervalSeconds: Int = 60, // Default 1 minute, range: 15-1800 (15s to 30min)
    val isSensitive: Boolean = false, // Requires password/biometric to view
    val password: String? = null, // 6-digit password (hashed)
    val isArchived: Boolean = false, // Hidden in archive folder
    // Reminder settings
    val reminderEnabled: Boolean = false,
    val reminderDays: String = "", // Comma-separated days: "1,2,3,4,5,6,7" (1=Mon, 7=Sun)
    val reminderTimeHour: Int = 9, // Hour of reminder (0-23)
    val reminderTimeMinute: Int = 0, // Minute of reminder (0-59)
    val reminderSpecificDate: String? = null, // Specific date for one-time reminder (yyyy-MM-dd)
    val sortOrder: Int = 0, // For custom ordering
    val createdAt: Long = System.currentTimeMillis()
)
