package net.dkly.zlm.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import net.dkly.zlm.data.model.CheckIn

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_ins WHERE categoryId = :categoryId ORDER BY timestamp DESC")
    fun getCheckInsForCategory(categoryId: Long): Flow<List<CheckIn>>

    @Query("SELECT * FROM check_ins WHERE categoryId = :categoryId AND date = :date")
    suspend fun getCheckInsForDate(categoryId: Long, date: String): List<CheckIn>

    @Query("SELECT * FROM check_ins WHERE categoryId = :categoryId AND date LIKE :yearMonth || '%'")
    fun getCheckInsForMonth(categoryId: Long, yearMonth: String): Flow<List<CheckIn>>

    @Query("SELECT COUNT(*) FROM check_ins WHERE categoryId = :categoryId AND date = :date")
    suspend fun getCheckInCountForDate(categoryId: Long, date: String): Int

    @Query("SELECT DISTINCT date FROM check_ins WHERE categoryId = :categoryId ORDER BY date DESC")
    fun getCheckedDates(categoryId: Long): Flow<List<String>>

    // Statistics queries
    @Query("SELECT COUNT(*) FROM check_ins WHERE categoryId = :categoryId")
    suspend fun getTotalCheckInCount(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM check_ins WHERE categoryId = :categoryId AND date LIKE :year || '%'")
    suspend fun getYearCheckInCount(categoryId: Long, year: String): Int

    @Query("SELECT COUNT(*) FROM check_ins WHERE categoryId = :categoryId AND date LIKE :yearMonth || '%'")
    suspend fun getMonthCheckInCount(categoryId: Long, yearMonth: String): Int

    @Query("SELECT COUNT(*) FROM check_ins WHERE categoryId = :categoryId AND date >= :startDate AND date <= :endDate")
    suspend fun getCheckInCountBetweenDates(categoryId: Long, startDate: String, endDate: String): Int

    @Insert
    suspend fun insert(checkIn: CheckIn): Long

    @Query("DELETE FROM check_ins WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM check_ins WHERE categoryId = :categoryId AND date = :date")
    suspend fun deleteCheckInsForDate(categoryId: Long, date: String)

    @Query("DELETE FROM check_ins WHERE categoryId = :categoryId")
    suspend fun deleteAllForCategory(categoryId: Long)
}
