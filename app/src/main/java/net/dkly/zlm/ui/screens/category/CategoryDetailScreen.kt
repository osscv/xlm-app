package net.dkly.zlm.ui.screens.category

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.dkly.zlm.data.repository.CheckInStatistics
import net.dkly.zlm.ui.components.CalendarView
import net.dkly.zlm.ui.components.CelebrationEffect
import net.dkly.zlm.ui.components.CheckInButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    viewModel: CategoryDetailViewModel,
    onNavigateBack: () -> Unit,
    onEditCategory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Handle check-in result messages
    LaunchedEffect(uiState.lastCheckInResult) {
        when (val result = uiState.lastCheckInResult) {
            is CheckInResult.TooSoon -> {
                val message = formatRemainingTime(result.remainingSeconds)
                snackbarHostState.showSnackbar("请等待 $message 后再打卡")
                viewModel.clearCheckInResult()
            }
            is CheckInResult.AlreadyCheckedToday -> {
                snackbarHostState.showSnackbar("今天已经打卡过了")
                viewModel.clearCheckInResult()
            }
            else -> {}
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除分类") },
            text = { Text("确定要删除「${uiState.category?.name}」吗？所有打卡记录也将被删除，此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCategory {
                            showDeleteDialog = false
                            onNavigateBack()
                        }
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(uiState.category?.name ?: "加载中...") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    // Edit button
                    IconButton(
                        onClick = {
                            uiState.category?.let { onEditCategory(it.id) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "编辑"
                        )
                    }
                    // Delete button
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                uiState.category?.let { category ->
                    val checkedColor = Color(category.checkedColor)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Statistics cards
                        StatisticsSection(
                            statistics = uiState.statistics,
                            checkedColor = checkedColor
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Calendar view
                        CalendarView(
                            yearMonth = uiState.currentYearMonth,
                            checkedDates = uiState.checkInsForMonth,
                            checkedColor = checkedColor,
                            onPreviousMonth = viewModel::goToPreviousMonth,
                            onNextMonth = viewModel::goToNextMonth,
                            onDateClick = { /* Could show details for that date */ },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Check-in button
                        CheckInButton(
                            isCheckedToday = uiState.todayCheckInCount > 0,
                            allowMultiple = category.allowMultiplePerDay,
                            checkedColor = checkedColor,
                            onClick = viewModel::checkIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        )

                        // Show interval info for multiple check-ins
                        if (category.allowMultiplePerDay) {
                            Text(
                                text = "打卡间隔: ${formatInterval(category.checkInIntervalSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Celebration effect overlay
                    AnimatedVisibility(
                        visible = uiState.showCelebration,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        CelebrationEffect(
                            isVisible = uiState.showCelebration,
                            color = checkedColor,
                            onAnimationEnd = viewModel::dismissCelebration,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

private fun formatRemainingTime(seconds: Int): String {
    return when {
        seconds >= 60 -> {
            val minutes = seconds / 60
            val remainingSeconds = seconds % 60
            if (remainingSeconds > 0) {
                "${minutes}分${remainingSeconds}秒"
            } else {
                "${minutes}分钟"
            }
        }
        else -> "${seconds}秒"
    }
}

private fun formatInterval(seconds: Int): String {
    return when {
        seconds >= 60 -> "${seconds / 60}分钟"
        else -> "${seconds}秒"
    }
}

@Composable
private fun StatisticsSection(
    statistics: CheckInStatistics,
    checkedColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "打卡统计",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                label = "总计",
                count = statistics.total,
                color = checkedColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "今年",
                count = statistics.thisYear,
                color = checkedColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "本月",
                count = statistics.thisMonth,
                color = checkedColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "本周",
                count = statistics.thisWeek,
                color = checkedColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "今日",
                count = statistics.today,
                color = checkedColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
