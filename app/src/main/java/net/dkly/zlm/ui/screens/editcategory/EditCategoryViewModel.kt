package net.dkly.zlm.ui.screens.editcategory

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.util.NotificationHelper
import net.dkly.zlm.util.SecurityHelper

data class EditCategoryUiState(
    val categoryId: Long = 0,
    val name: String = "",
    val allowMultiplePerDay: Boolean = false,
    val checkedColor: Long = 0xFF4CAF50,
    val checkInIntervalSeconds: Int = 60,
    val isSensitive: Boolean = false,
    val password: String? = null,
    val showPasswordDialog: Boolean = false,
    // Reminder settings
    val reminderEnabled: Boolean = false,
    val reminderDays: Set<Int> = emptySet(),
    val reminderTimeHour: Int = 9,
    val reminderTimeMinute: Int = 0,
    val reminderSpecificDate: String? = null,
    val showTimePicker: Boolean = false,
    val showDatePicker: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isNameError: Boolean = false
)

class EditCategoryViewModel(
    private val categoryId: Long,
    private val repository: CheckInRepository,
    private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditCategoryUiState())
    val uiState: StateFlow<EditCategoryUiState> = _uiState.asStateFlow()

    init {
        loadCategory()
    }

    private fun loadCategory() {
        viewModelScope.launch {
            val category = repository.getCategoryById(categoryId)
            if (category != null) {
                // Parse reminder days from comma-separated string
                val reminderDays = category.reminderDays
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .map { it.toInt() }
                    .toSet()

                _uiState.value = EditCategoryUiState(
                    categoryId = category.id,
                    name = category.name,
                    allowMultiplePerDay = category.allowMultiplePerDay,
                    checkedColor = category.checkedColor,
                    checkInIntervalSeconds = category.checkInIntervalSeconds,
                    isSensitive = category.isSensitive,
                    password = category.password,
                    reminderEnabled = category.reminderEnabled,
                    reminderDays = reminderDays,
                    reminderTimeHour = category.reminderTimeHour,
                    reminderTimeMinute = category.reminderTimeMinute,
                    reminderSpecificDate = category.reminderSpecificDate,
                    isLoading = false
                )
            }
        }
    }

    fun updateName(name: String) {
        _uiState.value = _uiState.value.copy(
            name = name,
            isNameError = false
        )
    }

    fun updateAllowMultiplePerDay(allow: Boolean) {
        _uiState.value = _uiState.value.copy(allowMultiplePerDay = allow)
    }

    fun updateCheckedColor(color: Long) {
        _uiState.value = _uiState.value.copy(checkedColor = color)
    }

    fun updateCheckInInterval(seconds: Int) {
        _uiState.value = _uiState.value.copy(checkInIntervalSeconds = seconds.coerceIn(15, 1800))
    }

    fun updateIsSensitive(isSensitive: Boolean) {
        if (isSensitive && _uiState.value.password == null) {
            _uiState.value = _uiState.value.copy(showPasswordDialog = true)
        } else if (!isSensitive) {
            _uiState.value = _uiState.value.copy(
                isSensitive = false,
                password = null
            )
        } else {
            _uiState.value = _uiState.value.copy(isSensitive = true)
        }
    }

    fun setPassword(password: String) {
        val hashedPassword = SecurityHelper.hashPassword(password)
        _uiState.value = _uiState.value.copy(
            isSensitive = true,
            password = hashedPassword,
            showPasswordDialog = false
        )
    }

    fun dismissPasswordDialog() {
        _uiState.value = _uiState.value.copy(showPasswordDialog = false)
    }

    // Reminder methods
    fun updateReminderEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(reminderEnabled = enabled)
    }

    fun toggleReminderDay(day: Int) {
        val currentDays = _uiState.value.reminderDays.toMutableSet()
        if (currentDays.contains(day)) {
            currentDays.remove(day)
        } else {
            currentDays.add(day)
        }
        _uiState.value = _uiState.value.copy(reminderDays = currentDays)
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        _uiState.value = _uiState.value.copy(
            reminderTimeHour = hour,
            reminderTimeMinute = minute,
            showTimePicker = false
        )
    }

    fun showTimePicker() {
        _uiState.value = _uiState.value.copy(showTimePicker = true)
    }

    fun dismissTimePicker() {
        _uiState.value = _uiState.value.copy(showTimePicker = false)
    }

    fun updateSpecificDate(date: String?) {
        _uiState.value = _uiState.value.copy(
            reminderSpecificDate = date,
            showDatePicker = false
        )
    }

    fun showDatePicker() {
        _uiState.value = _uiState.value.copy(showDatePicker = true)
    }

    fun dismissDatePicker() {
        _uiState.value = _uiState.value.copy(showDatePicker = false)
    }

    fun saveCategory(onSuccess: () -> Unit) {
        val currentState = _uiState.value

        if (currentState.name.isBlank()) {
            _uiState.value = currentState.copy(isNameError = true)
            return
        }

        if (currentState.isSensitive && currentState.password == null) {
            _uiState.value = currentState.copy(showPasswordDialog = true)
            return
        }

        viewModelScope.launch {
            _uiState.value = currentState.copy(isSaving = true)

            val reminderDaysString = currentState.reminderDays.sorted().joinToString(",")

            val category = Category(
                id = currentState.categoryId,
                name = currentState.name.trim(),
                allowMultiplePerDay = currentState.allowMultiplePerDay,
                checkedColor = currentState.checkedColor,
                checkInIntervalSeconds = currentState.checkInIntervalSeconds,
                isSensitive = currentState.isSensitive,
                password = currentState.password,
                reminderEnabled = currentState.reminderEnabled,
                reminderDays = reminderDaysString,
                reminderTimeHour = currentState.reminderTimeHour,
                reminderTimeMinute = currentState.reminderTimeMinute,
                reminderSpecificDate = currentState.reminderSpecificDate
            )

            repository.updateCategory(category)

            // Update reminder schedule
            if (category.reminderEnabled) {
                NotificationHelper.scheduleReminder(context, category)
            } else {
                NotificationHelper.cancelReminder(context, category.id)
            }

            onSuccess()
        }
    }

    class Factory(
        private val categoryId: Long,
        private val repository: CheckInRepository,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditCategoryViewModel(categoryId, repository, context) as T
        }
    }
}
