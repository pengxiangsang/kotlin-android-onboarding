package com.onboarding.devpulse.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onboarding.devpulse.data.model.OnboardingTask
import com.onboarding.devpulse.data.model.TaskCategory
import com.onboarding.devpulse.data.model.TaskFilter
import com.onboarding.devpulse.data.model.TaskUiEvent
import com.onboarding.devpulse.data.model.TaskUiState
import com.onboarding.devpulse.legacy.LegacyTimeFormatter
import com.onboarding.devpulse.ui.theme.DevPulseTheme

/**
 * Stateful 容器组件（类似 React 的 Container Component）：
 * 负责连接 ViewModel、订阅生命周期安全的 StateFlow 以及监听一次性副作用事件。
 */
@Composable
fun TaskRoute(
    viewModel: TaskViewModel = viewModel(factory = TaskViewModel.factory()),
) {
    // RN 映射：类似 Zustand / Redux 的 useSelector，且自动感知 Android 前后台生命周期！
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // RN 映射：等价于 useEffect(() => { const sub = ...; return () => sub.unsubscribe() }, [])
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TaskUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    TaskScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onQueryChange = viewModel::onQueryChange,
        onFilterSelect = viewModel::onFilterSelect,
        onToggleTask = viewModel::onToggleTask,
        onDeleteTask = viewModel::onDeleteTask,
        onAddTask = viewModel::onAddTask,
        onRefresh = { viewModel.onRefresh(simulateFailure = false) },
        onSimulateError = { viewModel.onRefresh(simulateFailure = true) },
    )
}

/**
 * Stateless 纯展示组件（状态提升 State Hoisting 的最佳实践）：
 * 只依赖纯数据和回调，不依赖 ViewModel，因此可以零成本在 Android Studio 右侧实时 @Preview！
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen(
    uiState: TaskUiState,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (TaskFilter) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddTask: (title: String, subtitle: String, category: TaskCategory) -> Unit,
    onRefresh: () -> Unit,
    onSimulateError: () -> Unit,
) {
    // RN 映射：const [showAddDialog, setShowAddDialog] = useState(false)
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("DevPulse · Kotlin 入职清单") },
                actions = {
                    TextButton(onClick = onSimulateError) {
                        Text("模拟异常")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "新增任务")
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // sealed interface + when：覆盖 Loading / Error / Content 所有状态
            when (uiState) {
                TaskUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                is TaskUiState.Error -> {
                    ErrorView(
                        message = uiState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                is TaskUiState.Content -> {
                    TaskContent(
                        state = uiState,
                        onQueryChange = onQueryChange,
                        onFilterSelect = onFilterSelect,
                        onToggleTask = onToggleTask,
                        onDeleteTask = onDeleteTask,
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { title, subtitle, category ->
                onAddTask(title, subtitle, category)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TaskContent(
    state: TaskUiState.Content,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (TaskFilter) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
) {
    // RN 映射：<View style={{ flex: 1, flexDirection: 'column' }}>
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        val progress = if (state.totalCount == 0) 0f else state.completedCount.toFloat() / state.totalCount
        Text(
            text = "学习进度：${state.completedCount} / ${state.totalCount}",
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // RN 映射：受控组件 <TextInput value={state.query} onChangeText={onQueryChange} />
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索关键词（例如：协程 / Compose）") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // RN 映射：<View style={{ flexDirection: 'row', gap: 8 }}>
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.selectedFilter == filter,
                    onClick = { onFilterSelect(filter) },
                    label = { Text(filter.label) },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.tasks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "没有匹配的任务，点击右下角 + 新增一条吧",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            // RN 映射：<FlatList data={state.tasks} keyExtractor={item => item.id} />
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                items(
                    items = state.tasks,
                    key = { it.id }, // 切记传 key，避免重组错乱并启用列表动画！
                ) { task ->
                    TaskItemCard(
                        task = task,
                        onToggle = { onToggleTask(task.id) },
                        onDelete = { onDeleteTask(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskItemCard(
    task: OnboardingTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    // 演示在纯 Kotlin Compose UI 中安全调用老 Java 工具类
    val formattedDate = remember(task.createdAtMillis) {
        LegacyTimeFormatter.formatShortDate(task.createdAtMillis)
    }
    val badge: String = remember(task.category) {
        LegacyTimeFormatter.formatPriorityBadge(task.category.label) ?: "#GENERAL"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (task.isDone) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = { onToggle() },
            )
            Column(
                modifier = Modifier
                    .weight(1f) // RN 映射：flex: 1
                    .padding(horizontal = 8.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = task.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$badge · $formattedDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除任务")
            }
        }
    }
}

@Composable
private fun ErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onRetry) {
            Text("重试")
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, subtitle: String, category: TaskCategory) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TaskCategory.SYNTAX) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增 Kotlin 学习任务") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("标题") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("备注（可选）") },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, subtitle, selectedCategory) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun TaskScreenPreview() {
    DevPulseTheme {
        TaskScreen(
            uiState = TaskUiState.Content(
                tasks = listOf(
                    OnboardingTask(
                        id = "1",
                        title = "用 RN 思维速通 Jetpack Compose",
                        subtitle = "remember ≈ useState, LaunchedEffect ≈ useEffect",
                        category = TaskCategory.COMPOSE,
                        isDone = false,
                    ),
                ),
                query = "",
                selectedFilter = TaskFilter.ALL,
                completedCount = 1,
                totalCount = 5,
            ),
            snackbarHostState = SnackbarHostState(),
            onQueryChange = {},
            onFilterSelect = {},
            onToggleTask = {},
            onDeleteTask = {},
            onAddTask = { _, _, _ -> },
            onRefresh = {},
            onSimulateError = {},
        )
    }
}
