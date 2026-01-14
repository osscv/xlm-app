package net.dkly.zlm.ui.screens.addcategory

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

data class AddCategoryUiState(
    val name: String = "",
    val allowMultiplePerDay: Boolean = false,
    val checkedColor: Long = 0xFF4CAF50, // Default green
    val checkInIntervalSeconds: Int = 60, // Default 1 minute
    val isSensitive: Boolean = false,
    val password: String? = null, // Hashed password
    val showPasswordDialog: Boolean = false,
    // Reminder settings
    val reminderEnabled: Boolean = false,
    val reminderDays: Set<Int> = emptySet(), // 1=Mon, 2=Tue, ..., 7=Sun
    val reminderTimeHour: Int = 9,
    val reminderTimeMinute: Int = 0,
    val reminderSpecificDate: String? = null, // yyyy-MM-dd format
    val showTimePicker: Boolean = false,
    val showDatePicker: Boolean = false,
    val isSaving: Boolean = false,
    val isNameError: Boolean = false
)

class AddCategoryViewModel(
    private val repository: CheckInRepository,
    private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCategoryUiState())
    val uiState: StateFlow<AddCategoryUiState> = _uiState.asStateFlow()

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
        if (isSensitive) {
            // Show password dialog when enabling sensitive mode
            _uiState.value = _uiState.value.copy(showPasswordDialog = true)
        } else {
            // Clear password when disabling sensitive mode
            _uiState.value = _uiState.value.copy(
                isSensitive = false,
                password = null
            )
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

        // If sensitive but no password set, show error
        if (currentState.isSensitive && currentState.password == null) {
            _uiState.value = currentState.copy(showPasswordDialog = true)
            return
        }

        viewModelScope.launch {
            _uiState.value = currentState.copy(isSaving = true)

            // Convert reminder days set to comma-separated string
            val reminderDaysString = currentState.reminderDays.sorted().joinToString(",")

            val category = Category(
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

            val categoryId = repository.insertCategory(category)

            // Schedule reminder if enabled
            if (category.reminderEnabled) {
                val savedCategory = category.copy(id = categoryId)
                NotificationHelper.scheduleReminder(context, savedCategory)
            }

            onSuccess()
        }
    }

    class Factory(
        private val repository: CheckInRepository,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddCategoryViewModel(repository, context) as T
        }
    }
}
