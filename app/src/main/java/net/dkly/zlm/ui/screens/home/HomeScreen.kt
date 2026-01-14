package net.dkly.zlm.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import net.dkly.zlm.data.model.Category
import net.dkly.zlm.ui.components.CategoryCard
import net.dkly.zlm.ui.components.PasswordDialog
import net.dkly.zlm.util.SecurityHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCategoryClick: (Long) -> Unit,
    onAddCategoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    // Archive password dialog
    if (uiState.showArchivePasswordDialog) {
        val isSetup = !viewModel.isArchivePasswordSet()
        PasswordDialog(
            title = if (isSetup) "设置归档密码" else "输入归档密码",
            subtitle = if (isSetup) "请设置6位数字密码用于保护归档分类" else null,
            isSetup = isSetup,
            showBiometric = !isSetup && activity != null && SecurityHelper.isBiometricAvailable(context),
            onPasswordEntered = { password ->
                if (isSetup) {
                    viewModel.setArchivePassword(password)
                } else {
                    viewModel.verifyArchivePassword(password)
                }
            },
            onBiometricClick = if (!isSetup && activity != null) {
                {
                    SecurityHelper.showBiometricPrompt(
                        activity = activity,
                        title = "解锁归档",
                        subtitle = "使用指纹或面容解锁归档分类",
                        onSuccess = { viewModel.unlockArchiveWithBiometric() },
                        onError = { },
                        onFallback = { }
                    )
                }
            } else null,
            onDismiss = { viewModel.dismissArchivePasswordDialog() },
            errorMessage = uiState.archivePasswordError
        )
    }

    // Sensitive category password dialog
    if (uiState.showSensitivePasswordDialog) {
        val category = uiState.pendingSensitiveCategory
        PasswordDialog(
            title = "输入密码",
            subtitle = "请输入密码以访问「${category?.name}」",
            isSetup = false,
            showBiometric = activity != null && SecurityHelper.isBiometricAvailable(context),
            onPasswordEntered = { password ->
                if (viewModel.verifySensitivePassword(password)) {
                    category?.let { onCategoryClick(it.id) }
                }
            },
            onBiometricClick = if (activity != null) {
                {
                    SecurityHelper.showBiometricPrompt(
                        activity = activity,
                        title = "验证身份",
                        subtitle = "使用指纹或面容解锁",
                        onSuccess = {
                            viewModel.unlockSensitiveWithBiometric()
                            category?.let { onCategoryClick(it.id) }
                        },
                        onError = { },
                        onFallback = { }
                    )
                }
            } else null,
            onDismiss = { viewModel.dismissSensitivePasswordDialog() },
            errorMessage = uiState.sensitivePasswordError
        )
    }

    // Sensitive folder password dialog
    if (uiState.showSensitiveFolderPasswordDialog) {
        val isSetup = !viewModel.isSensitiveFolderPasswordSet()
        PasswordDialog(
            title = if (isSetup) "设置隐私密码" else "输入隐私密码",
            subtitle = if (isSetup) "请设置6位数字密码用于保护隐私分类" else null,
            isSetup = isSetup,
            showBiometric = !isSetup && activity != null && SecurityHelper.isBiometricAvailable(context),
            onPasswordEntered = { password ->
                if (isSetup) {
                    viewModel.setSensitiveFolderPassword(password)
                } else {
                    viewModel.verifySensitiveFolderPassword(password)
                }
            },
            onBiometricClick = if (!isSetup && activity != null) {
                {
                    SecurityHelper.showBiometricPrompt(
                        activity = activity,
                        title = "解锁隐私",
                        subtitle = "使用指纹或面容解锁隐私分类",
                        onSuccess = { viewModel.unlockSensitiveFolderWithBiometric() },
                        onError = { },
                        onFallback = { }
                    )
                }
            } else null,
            onDismiss = { viewModel.dismissSensitiveFolderPasswordDialog() },
            errorMessage = uiState.sensitiveFolderPasswordError
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isReorderMode) "排序分类" else "X了吗") },
                actions = {
                    if (uiState.isReorderMode) {
                        // Cancel reorder
                        IconButton(onClick = { viewModel.exitReorderMode() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "取消"
                            )
                        }
                        // Save reorder
                        IconButton(onClick = { viewModel.saveReorderedCategories() }) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "保存",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        // Reorder button
                        IconButton(onClick = { viewModel.toggleReorderMode() }) {
                            Icon(
                                imageVector = Icons.Default.Reorder,
                                contentDescription = "排序"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (!uiState.isReorderMode) {
                FloatingActionButton(onClick = onAddCategoryClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "添加分类"
                    )
                }
            }
        }
    ) { innerPadding ->
        // Pull-down state for revealing sensitive folder
        var isPullingDown by remember { mutableStateOf(false) }
        var pullDownProgress by remember { mutableFloatStateOf(0f) }
        var pullStartTime by remember { mutableLongStateOf(0L) }
        val listState = rememberLazyListState()

        // Track pull-down duration
        LaunchedEffect(isPullingDown, uiState.sensitiveCount, uiState.isSensitiveFolderVisible) {
            if (isPullingDown && uiState.sensitiveCount > 0 && !uiState.isSensitiveFolderVisible) {
                val targetDuration = 3000L // 3 seconds

                while (isPullingDown && pullDownProgress < 1f) {
                    delay(50)
                    val elapsed = System.currentTimeMillis() - pullStartTime
                    pullDownProgress = (elapsed.toFloat() / targetDuration).coerceIn(0f, 1f)

                    if (pullDownProgress >= 1f) {
                        viewModel.revealSensitiveFolder()
                        isPullingDown = false
                    }
                }
            }
            if (!isPullingDown) {
                pullDownProgress = 0f
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.categories.isEmpty() && uiState.sensitiveCount == 0 && uiState.archivedCount == 0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "还没有任何分类",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "点击右下角的 + 按钮添加一个新分类",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Hidden trigger item at the top for long-press to reveal sensitive folder
                            if (uiState.sensitiveCount > 0 && !uiState.isSensitiveFolderVisible) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown()
                                                    isPullingDown = true
                                                    pullStartTime = System.currentTimeMillis()

                                                    val up = waitForUpOrCancellation()
                                                    isPullingDown = false
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (pullDownProgress > 0f) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "继续按住以显示隐私分类...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                LinearProgressIndicator(
                                                    progress = { pullDownProgress },
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.5f)
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp)),
                                                    color = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "长按此处显示隐私分类",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                            // Sensitive folder header (only show if revealed)
                            if (uiState.sensitiveCount > 0 && uiState.isSensitiveFolderVisible) {
                                item {
                                    SensitiveFolderHeader(
                                        sensitiveCount = uiState.sensitiveCount,
                                        isExpanded = uiState.showSensitive,
                                        onClick = { viewModel.toggleSensitiveVisibility() }
                                    )
                                }

                                // Sensitive categories
                                if (uiState.showSensitive && uiState.isSensitiveUnlocked) {
                                    items(
                                        items = uiState.sensitiveCategories,
                                        key = { "sensitive_${it.category.id}" }
                                    ) { categoryWithCount ->
                                        SwipeableCategoryCard(
                                            categoryWithCount = categoryWithCount,
                                            onClick = {
                                                val category = categoryWithCount.category
                                                viewModel.requestAccessToSensitiveCategory(category)
                                            },
                                            onArchive = {
                                                viewModel.archiveCategory(categoryWithCount.category)
                                            }
                                        )
                                    }

                                    item {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }

                            // Archive folder header (pull down to reveal)
                            if (uiState.archivedCount > 0) {
                                item {
                                    ArchiveFolderHeader(
                                        archivedCount = uiState.archivedCount,
                                        isExpanded = uiState.showArchive,
                                        onClick = { viewModel.toggleArchiveVisibility() }
                                    )
                                }

                                // Archived categories
                                if (uiState.showArchive && uiState.isArchiveUnlocked) {
                                    items(
                                        items = uiState.archivedCategories,
                                        key = { "archived_${it.category.id}" }
                                    ) { categoryWithCount ->
                                        SwipeableArchivedCategoryCard(
                                            categoryWithCount = categoryWithCount,
                                            onClick = {
                                                val category = categoryWithCount.category
                                                if (category.isSensitive) {
                                                    viewModel.requestAccessToSensitiveCategory(category)
                                                } else {
                                                    onCategoryClick(category.id)
                                                }
                                            },
                                            onUnarchive = {
                                                viewModel.unarchiveCategory(categoryWithCount.category)
                                            }
                                        )
                                    }

                                    item {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }

                            // Regular categories
                            if (uiState.isReorderMode) {
                                // Reorder mode - show drag handles
                                itemsIndexed(
                                    items = uiState.categories,
                                    key = { _, item -> item.category.id }
                                ) { index, categoryWithCount ->
                                    ReorderableCategoryCard(
                                        categoryWithCount = categoryWithCount,
                                        onMoveUp = {
                                            if (index > 0) {
                                                viewModel.reorderCategories(index, index - 1)
                                            }
                                        },
                                        onMoveDown = {
                                            if (index < uiState.categories.size - 1) {
                                                viewModel.reorderCategories(index, index + 1)
                                            }
                                        },
                                        canMoveUp = index > 0,
                                        canMoveDown = index < uiState.categories.size - 1
                                    )
                                }
                            } else {
                                // Normal mode - swipeable cards
                                items(
                                    items = uiState.categories,
                                    key = { it.category.id }
                                ) { categoryWithCount ->
                                    SwipeableCategoryCard(
                                        categoryWithCount = categoryWithCount,
                                        onClick = {
                                            onCategoryClick(categoryWithCount.category.id)
                                        },
                                        onArchive = {
                                            viewModel.archiveCategory(categoryWithCount.category)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensitiveFolderHeader(
    sensitiveCount: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Column {
                    Text(
                        text = "隐私分类",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "$sensitiveCount 个分类",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArchiveFolderHeader(
    archivedCount: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column {
                    Text(
                        text = "归档分类",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "$archivedCount 个分类",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableCategoryCard(
    categoryWithCount: CategoryWithTodayCount,
    onClick: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onArchive()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = "归档",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "归档",
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        },
        enableDismissFromStartToEnd = false
    ) {
        CategoryCard(
            category = categoryWithCount.category,
            todayCheckInCount = categoryWithCount.todayCheckInCount,
            onClick = onClick
        )
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableArchivedCategoryCard(
    categoryWithCount: CategoryWithTodayCount,
    onClick: () -> Unit,
    onUnarchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onUnarchive()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Unarchive,
                        contentDescription = "取消归档",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "取消归档",
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        },
        enableDismissFromStartToEnd = false
    ) {
        CategoryCard(
            category = categoryWithCount.category,
            todayCheckInCount = categoryWithCount.todayCheckInCount,
            onClick = onClick
        )
    }
}

@Composable
private fun ReorderableCategoryCard(
    categoryWithCount: CategoryWithTodayCount,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drag handle icon
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "拖动排序",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            // Category name
            Text(
                text = categoryWithCount.category.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )

            // Move up button
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "上移",
                    tint = if (canMoveUp) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }

            // Move down button
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "下移",
                    tint = if (canMoveDown) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }
        }
    }
}
