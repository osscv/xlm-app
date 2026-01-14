package net.dkly.zlm.ui.screens.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.data.repository.CheckInStatistics
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

sealed class CheckInResult {
    data object Success : CheckInResult()
    data class TooSoon(val remainingSeconds: Int) : CheckInResult()
    data object AlreadyCheckedToday : CheckInResult()
}

data class CategoryDetailUiState(
    val category: Category? = null,
    val currentYearMonth: YearMonth = YearMonth.now(),
    val checkInsForMonth: Map<LocalDate, Int> = emptyMap(), // date -> count
    val todayCheckInCount: Int = 0,
    val statistics: CheckInStatistics = CheckInStatistics(),
    val isLoading: Boolean = true,
    val showCelebration: Boolean = false,
    val lastCheckInResult: CheckInResult? = null,
    val lastCheckInTimestamp: Long = 0
)

class CategoryDetailViewModel(
    private val categoryId: Long,
    private val repository: CheckInRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryDetailUiState())
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    init {
        loadCategory()
        loadCheckInsForMonth()
        loadStatistics()
    }

    private fun loadCategory() {
        viewModelScope.launch {
            val category = repository.getCategoryById(categoryId)
            _uiState.value = _uiState.value.copy(
                category = category,
                isLoading = false
            )
        }
    }

    private fun loadCheckInsForMonth() {
        viewModelScope.launch {
            val yearMonth = _uiState.value.currentYearMonth
            repository.getCheckInsForMonth(categoryId, yearMonth.year, yearMonth.monthValue)
                .collectLatest { checkIns ->
                    val checkInMap = checkIns.groupBy {
                        LocalDate.parse(it.date, dateFormatter)
                    }.mapValues { it.value.size }

                    val todayCount = checkInMap[LocalDate.now()] ?: 0

                    _uiState.value = _uiState.value.copy(
                        checkInsForMonth = checkInMap,
                        todayCheckInCount = todayCount
                    )
                }
        }
    }

    private fun loadStatistics() {
        viewModelScope.launch {
            val stats = repository.getStatistics(categoryId)
            _uiState.value = _uiState.value.copy(statistics = stats)
        }
    }

    fun goToPreviousMonth() {
        _uiState.value = _uiState.value.copy(
            currentYearMonth = _uiState.value.currentYearMonth.minusMonths(1)
        )
        loadCheckInsForMonth()
    }

    fun goToNextMonth() {
        _uiState.value = _uiState.value.copy(
            currentYearMonth = _uiState.value.currentYearMonth.plusMonths(1)
        )
        loadCheckInsForMonth()
    }

    fun checkIn() {
        viewModelScope.launch {
            val category = _uiState.value.category ?: return@launch
            val currentTime = System.currentTimeMillis()
            val lastCheckIn = _uiState.value.lastCheckInTimestamp

            // If not allowing multiple per day, check if already checked in
            if (!category.allowMultiplePerDay) {
                val hasCheckedIn = repository.hasCheckedInToday(categoryId)
                if (hasCheckedIn) {
                    _uiState.value = _uiState.value.copy(
                        lastCheckInResult = CheckInResult.AlreadyCheckedToday
                    )
                    return@launch
                }
            } else {
                // Check interval for multiple check-ins
                val elapsedSeconds = (currentTime - lastCheckIn) / 1000
                val requiredInterval = category.checkInIntervalSeconds

                if (lastCheckIn > 0 && elapsedSeconds < requiredInterval) {
                    val remaining = (requiredInterval - elapsedSeconds).toInt()
                    _uiState.value = _uiState.value.copy(
                        lastCheckInResult = CheckInResult.TooSoon(remaining)
                    )
                    return@launch
                }
            }

            // Perform check-in
            repository.checkIn(categoryId)

            // Update state with success
            _uiState.value = _uiState.value.copy(
                showCelebration = true,
                lastCheckInResult = CheckInResult.Success,
                lastCheckInTimestamp = currentTime
            )

            // Reload to update the UI
            loadCheckInsForMonth()
            loadStatistics()
        }
    }

    fun dismissCelebration() {
        _uiState.value = _uiState.value.copy(showCelebration = false)
    }

    fun clearCheckInResult() {
        _uiState.value = _uiState.value.copy(lastCheckInResult = null)
    }

    fun getRemainingCooldown(): Int {
        val category = _uiState.value.category ?: return 0
        if (!category.allowMultiplePerDay) return 0

        val lastCheckIn = _uiState.value.lastCheckInTimestamp
        if (lastCheckIn == 0L) return 0

        val elapsedSeconds = (System.currentTimeMillis() - lastCheckIn) / 1000
        val remaining = category.checkInIntervalSeconds - elapsedSeconds
        return if (remaining > 0) remaining.toInt() else 0
    }

    fun deleteCategory(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val category = _uiState.value.category ?: return@launch
            repository.deleteCategory(category)
            onSuccess()
        }
    }

    class Factory(
        private val categoryId: Long,
        private val repository: CheckInRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CategoryDetailViewModel(categoryId, repository) as T
        }
    }
}
