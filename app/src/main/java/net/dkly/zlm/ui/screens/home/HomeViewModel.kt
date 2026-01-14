package net.dkly.zlm.ui.screens.home

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.util.SecurityHelper
import java.time.LocalDate

data class CategoryWithTodayCount(
    val category: Category,
    val todayCheckInCount: Int
)

data class HomeUiState(
    val categories: List<CategoryWithTodayCount> = emptyList(),
    val sensitiveCategories: List<CategoryWithTodayCount> = emptyList(),
    val sensitiveCount: Int = 0,
    val isSensitiveFolderVisible: Boolean = false, // Whether the folder itself is visible (revealed by pull-down)
    val showSensitive: Boolean = false, // Whether the folder is expanded
    val isSensitiveUnlocked: Boolean = false,
    val archivedCategories: List<CategoryWithTodayCount> = emptyList(),
    val archivedCount: Int = 0,
    val isLoading: Boolean = true,
    val isReorderMode: Boolean = false, // For drag-and-drop reordering
    val showArchive: Boolean = false,
    val isArchiveUnlocked: Boolean = false,
    val showArchivePasswordDialog: Boolean = false,
    val archivePasswordError: String? = null,
    val showSensitivePasswordDialog: Boolean = false,
    val pendingSensitiveCategory: Category? = null,
    val sensitivePasswordError: String? = null,
    val showSensitiveFolderPasswordDialog: Boolean = false,
    val sensitiveFolderPasswordError: String? = null
)

class HomeViewModel(
    private val repository: CheckInRepository,
    private val prefs: SharedPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    companion object {
        private const val PREF_ARCHIVE_PASSWORD = "archive_password"
        private const val PREF_SENSITIVE_FOLDER_PASSWORD = "sensitive_folder_password"
    }

    init {
        loadCategories()
        loadSensitiveCategories()
        loadArchivedCategories()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            repository.getAllCategories().collectLatest { categories ->
                val categoriesWithCount = categories.map { category ->
                    val count = repository.getCheckInCountForDate(category.id, LocalDate.now())
                    CategoryWithTodayCount(category, count)
                }
                _uiState.value = _uiState.value.copy(
                    categories = categoriesWithCount,
                    isLoading = false
                )
            }
        }
    }

    private fun loadSensitiveCategories() {
        viewModelScope.launch {
            combine(
                repository.getSensitiveCategories(),
                repository.getSensitiveCount()
            ) { sensitive, count ->
                Pair(sensitive, count)
            }.collectLatest { (sensitive, count) ->
                val sensitiveWithCount = sensitive.map { category ->
                    val checkInCount = repository.getCheckInCountForDate(category.id, LocalDate.now())
                    CategoryWithTodayCount(category, checkInCount)
                }
                _uiState.value = _uiState.value.copy(
                    sensitiveCategories = sensitiveWithCount,
                    sensitiveCount = count
                )
            }
        }
    }

    private fun loadArchivedCategories() {
        viewModelScope.launch {
            combine(
                repository.getArchivedCategories(),
                repository.getArchivedCount()
            ) { archived, count ->
                Pair(archived, count)
            }.collectLatest { (archived, count) ->
                val archivedWithCount = archived.map { category ->
                    val checkInCount = repository.getCheckInCountForDate(category.id, LocalDate.now())
                    CategoryWithTodayCount(category, checkInCount)
                }
                _uiState.value = _uiState.value.copy(
                    archivedCategories = archivedWithCount,
                    archivedCount = count
                )
            }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun archiveCategory(category: Category) {
        viewModelScope.launch {
            repository.archiveCategory(category.id)
        }
    }

    fun unarchiveCategory(category: Category) {
        viewModelScope.launch {
            repository.unarchiveCategory(category.id)
        }
    }

    // Archive folder methods
    fun toggleArchiveVisibility() {
        val currentState = _uiState.value
        if (currentState.showArchive) {
            // Hide archive
            _uiState.value = currentState.copy(
                showArchive = false,
                isArchiveUnlocked = false
            )
        } else {
            // Show archive - check if password is set
            val hasPassword = prefs.getString(PREF_ARCHIVE_PASSWORD, null) != null
            if (hasPassword && !currentState.isArchiveUnlocked) {
                _uiState.value = currentState.copy(showArchivePasswordDialog = true)
            } else if (!hasPassword) {
                // First time - set up password
                _uiState.value = currentState.copy(showArchivePasswordDialog = true)
            } else {
                _uiState.value = currentState.copy(showArchive = true)
            }
        }
    }

    fun isArchivePasswordSet(): Boolean {
        return prefs.getString(PREF_ARCHIVE_PASSWORD, null) != null
    }

    fun setArchivePassword(password: String) {
        val hashedPassword = SecurityHelper.hashPassword(password)
        prefs.edit().putString(PREF_ARCHIVE_PASSWORD, hashedPassword).apply()
        _uiState.value = _uiState.value.copy(
            showArchivePasswordDialog = false,
            showArchive = true,
            isArchiveUnlocked = true
        )
    }

    fun verifyArchivePassword(password: String): Boolean {
        val storedHash = prefs.getString(PREF_ARCHIVE_PASSWORD, null) ?: return false
        val isValid = SecurityHelper.verifyPassword(password, storedHash)
        if (isValid) {
            _uiState.value = _uiState.value.copy(
                showArchivePasswordDialog = false,
                showArchive = true,
                isArchiveUnlocked = true,
                archivePasswordError = null
            )
        } else {
            _uiState.value = _uiState.value.copy(
                archivePasswordError = "密码错误"
            )
        }
        return isValid
    }

    fun unlockArchiveWithBiometric() {
        _uiState.value = _uiState.value.copy(
            showArchivePasswordDialog = false,
            showArchive = true,
            isArchiveUnlocked = true
        )
    }

    fun dismissArchivePasswordDialog() {
        _uiState.value = _uiState.value.copy(
            showArchivePasswordDialog = false,
            archivePasswordError = null
        )
    }

    // Sensitive folder methods
    fun revealSensitiveFolder() {
        _uiState.value = _uiState.value.copy(isSensitiveFolderVisible = true)
    }

    fun hideSensitiveFolder() {
        _uiState.value = _uiState.value.copy(
            isSensitiveFolderVisible = false,
            showSensitive = false,
            isSensitiveUnlocked = false
        )
    }

    fun toggleSensitiveVisibility() {
        val currentState = _uiState.value
        if (currentState.showSensitive) {
            // Hide sensitive and also hide the folder
            _uiState.value = currentState.copy(
                showSensitive = false,
                isSensitiveUnlocked = false,
                isSensitiveFolderVisible = false
            )
        } else {
            // Show sensitive - check if password is set
            val hasPassword = prefs.getString(PREF_SENSITIVE_FOLDER_PASSWORD, null) != null
            if (hasPassword && !currentState.isSensitiveUnlocked) {
                _uiState.value = currentState.copy(showSensitiveFolderPasswordDialog = true)
            } else if (!hasPassword) {
                // First time - set up password
                _uiState.value = currentState.copy(showSensitiveFolderPasswordDialog = true)
            } else {
                _uiState.value = currentState.copy(showSensitive = true)
            }
        }
    }

    fun isSensitiveFolderPasswordSet(): Boolean {
        return prefs.getString(PREF_SENSITIVE_FOLDER_PASSWORD, null) != null
    }

    fun setSensitiveFolderPassword(password: String) {
        val hashedPassword = SecurityHelper.hashPassword(password)
        prefs.edit().putString(PREF_SENSITIVE_FOLDER_PASSWORD, hashedPassword).apply()
        _uiState.value = _uiState.value.copy(
            showSensitiveFolderPasswordDialog = false,
            showSensitive = true,
            isSensitiveUnlocked = true
        )
    }

    fun verifySensitiveFolderPassword(password: String): Boolean {
        val storedHash = prefs.getString(PREF_SENSITIVE_FOLDER_PASSWORD, null) ?: return false
        val isValid = SecurityHelper.verifyPassword(password, storedHash)
        if (isValid) {
            _uiState.value = _uiState.value.copy(
                showSensitiveFolderPasswordDialog = false,
                showSensitive = true,
                isSensitiveUnlocked = true,
                sensitiveFolderPasswordError = null
            )
        } else {
            _uiState.value = _uiState.value.copy(
                sensitiveFolderPasswordError = "密码错误"
            )
        }
        return isValid
    }

    fun unlockSensitiveFolderWithBiometric() {
        _uiState.value = _uiState.value.copy(
            showSensitiveFolderPasswordDialog = false,
            showSensitive = true,
            isSensitiveUnlocked = true
        )
    }

    fun dismissSensitiveFolderPasswordDialog() {
        _uiState.value = _uiState.value.copy(
            showSensitiveFolderPasswordDialog = false,
            sensitiveFolderPasswordError = null
        )
    }

    // Sensitive category methods
    fun requestAccessToSensitiveCategory(category: Category) {
        _uiState.value = _uiState.value.copy(
            showSensitivePasswordDialog = true,
            pendingSensitiveCategory = category
        )
    }

    fun verifySensitivePassword(password: String): Boolean {
        val category = _uiState.value.pendingSensitiveCategory ?: return false
        val storedHash = category.password ?: return false
        val isValid = SecurityHelper.verifyPassword(password, storedHash)
        if (isValid) {
            _uiState.value = _uiState.value.copy(
                showSensitivePasswordDialog = false,
                pendingSensitiveCategory = null,
                sensitivePasswordError = null
            )
        } else {
            _uiState.value = _uiState.value.copy(
                sensitivePasswordError = "密码错误"
            )
        }
        return isValid
    }

    fun unlockSensitiveWithBiometric() {
        _uiState.value = _uiState.value.copy(
            showSensitivePasswordDialog = false,
            pendingSensitiveCategory = null,
            sensitivePasswordError = null
        )
    }

    fun dismissSensitivePasswordDialog() {
        _uiState.value = _uiState.value.copy(
            showSensitivePasswordDialog = false,
            pendingSensitiveCategory = null,
            sensitivePasswordError = null
        )
    }

    // Reorder methods
    fun toggleReorderMode() {
        _uiState.value = _uiState.value.copy(isReorderMode = !_uiState.value.isReorderMode)
    }

    fun exitReorderMode() {
        _uiState.value = _uiState.value.copy(isReorderMode = false)
    }

    fun reorderCategories(fromIndex: Int, toIndex: Int) {
        val currentList = _uiState.value.categories.toMutableList()
        if (fromIndex < 0 || fromIndex >= currentList.size || toIndex < 0 || toIndex >= currentList.size) {
            return
        }
        val item = currentList.removeAt(fromIndex)
        currentList.add(toIndex, item)
        _uiState.value = _uiState.value.copy(categories = currentList)
    }

    fun saveReorderedCategories() {
        viewModelScope.launch {
            val categoryIds = _uiState.value.categories.map { it.category.id }
            repository.updateCategorySortOrders(categoryIds)
            _uiState.value = _uiState.value.copy(isReorderMode = false)
        }
    }

    class Factory(
        private val repository: CheckInRepository,
        private val prefs: SharedPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, prefs) as T
        }
    }
}
