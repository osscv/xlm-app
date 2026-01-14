package net.dkly.zlm.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "check_ins",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoryId"), Index("date")]
)
data class CheckIn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val date: String // "2026-01-13" format for easy querying
)
