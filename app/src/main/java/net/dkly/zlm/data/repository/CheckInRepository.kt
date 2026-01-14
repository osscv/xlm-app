package net.dkly.zlm.data.repository

import kotlinx.coroutines.flow.Flow
import net.dkly.zlm.data.database.CategoryDao
import net.dkly.zlm.data.database.CheckInDao
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.data.model.CheckIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class CheckInStatistics(
    val total: Int = 0,
    val thisYear: Int = 0,
    val thisMonth: Int = 0,
    val thisWeek: Int = 0,
    val today: Int = 0
)

class CheckInRepository(
    private val categoryDao: CategoryDao,
    private val checkInDao: CheckInDao
) {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    // Category operations
    fun getAllCategories(): Flow<List<Category>> = categoryDao.getAllCategories()

    fun getSensitiveCategories(): Flow<List<Category>> = categoryDao.getSensitiveCategories()

    fun getSensitiveCount(): Flow<Int> = categoryDao.getSensitiveCount()

    fun getArchivedCategories(): Flow<List<Category>> = categoryDao.getArchivedCategories()

    fun getArchivedCount(): Flow<Int> = categoryDao.getArchivedCount()

    suspend fun getCategoryById(id: Long): Category? = categoryDao.getCategoryById(id)

    suspend fun insertCategory(category: Category): Long = categoryDao.insert(category)

    suspend fun updateCategory(category: Category) = categoryDao.update(category)

    suspend fun deleteCategory(category: Category) {
        // Delete all check-ins for this category first
        checkInDao.deleteAllForCategory(category.id)
        // Then delete the category
        categoryDao.delete(category)
    }

    suspend fun archiveCategory(categoryId: Long) = categoryDao.setArchived(categoryId, true)

    suspend fun unarchiveCategory(categoryId: Long) = categoryDao.setArchived(categoryId, false)

    suspend fun updateCategorySortOrders(categoryIds: List<Long>) {
        categoryIds.forEachIndexed { index, id ->
            categoryDao.updateSortOrder(id, index)
        }
    }

    // Check-in operations
    fun getCheckInsForCategory(categoryId: Long): Flow<List<CheckIn>> =
        checkInDao.getCheckInsForCategory(categoryId)

    fun getCheckInsForMonth(categoryId: Long, year: Int, month: Int): Flow<List<CheckIn>> {
        val yearMonth = String.format("%04d-%02d", year, month)
        return checkInDao.getCheckInsForMonth(categoryId, yearMonth)
    }

    suspend fun checkIn(categoryId: Long, date: LocalDate = LocalDate.now()): Long {
        val checkIn = CheckIn(
            categoryId = categoryId,
            date = date.format(dateFormatter)
        )
        return checkInDao.insert(checkIn)
    }

    suspend fun getCheckInCountForDate(categoryId: Long, date: LocalDate): Int {
        return checkInDao.getCheckInCountForDate(categoryId, date.format(dateFormatter))
    }

    suspend fun hasCheckedInToday(categoryId: Long): Boolean {
        val today = LocalDate.now().format(dateFormatter)
        return checkInDao.getCheckInCountForDate(categoryId, today) > 0
    }

    suspend fun removeCheckIn(checkInId: Long) = checkInDao.deleteById(checkInId)

    fun getCheckedDates(categoryId: Long): Flow<List<String>> =
        checkInDao.getCheckedDates(categoryId)

    // Statistics
    suspend fun getStatistics(categoryId: Long): CheckInStatistics {
        val today = LocalDate.now()
        val todayStr = today.format(dateFormatter)
        val yearStr = today.year.toString()
        val yearMonthStr = String.format("%04d-%02d", today.year, today.monthValue)

        // Get start of week (Monday)
        val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val endOfWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        return CheckInStatistics(
            total = checkInDao.getTotalCheckInCount(categoryId),
            thisYear = checkInDao.getYearCheckInCount(categoryId, yearStr),
            thisMonth = checkInDao.getMonthCheckInCount(categoryId, yearMonthStr),
            thisWeek = checkInDao.getCheckInCountBetweenDates(
                categoryId,
                startOfWeek.format(dateFormatter),
                endOfWeek.format(dateFormatter)
            ),
            today = checkInDao.getCheckInCountForDate(categoryId, todayStr)
        )
    }
}
