package com.onboarding.devpulse.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.onboarding.devpulse.data.model.TaskCategory
import com.onboarding.devpulse.data.model.TaskFilter
import com.onboarding.devpulse.data.model.TaskUiEvent
import com.onboarding.devpulse.data.model.TaskUiState
import com.onboarding.devpulse.data.repository.FakeTaskRepository
import com.onboarding.devpulse.data.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 现代 Kotlin Android 标准 ViewModel 范式：
 * 1. 使用 `combine` 把多个独立状态源（仓储数据流 + 搜索词 + 筛选条件 + 错误状态）合成为单一 UiState
 * 2. 使用 `stateIn(viewModelScope, WhileSubscribed(5_000), ...)` 应对屏幕旋转并节省后台资源
 * 3. 使用 `Channel` + `receiveAsFlow()` 发送一次性事件（Snackbar/导航），防止配置变更重复弹窗
 */
class TaskViewModel(
    private val repository: TaskRepository = FakeTaskRepository(),
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val _events = Channel<TaskUiEvent>(capacity = Channel.BUFFERED)
    val events: Flow<TaskUiEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<TaskUiState> = combine(
        repository.tasksStream,
        searchQuery,
        selectedFilter,
        isRefreshing,
        errorMessage,
    ) { tasks, query, filter, refreshing, error ->
        when {
            refreshing -> TaskUiState.Loading
            error != null -> TaskUiState.Error(error)
            else -> {
                val trimmedQuery = query.trim()
                val filtered = tasks.filter { task ->
                    val matchesFilter = when (filter) {
                        TaskFilter.ALL -> true
                        TaskFilter.TODO -> !task.isDone
                        TaskFilter.DONE -> task.isDone
                    }
                    val matchesQuery = trimmedQuery.isEmpty() ||
                        task.title.contains(trimmedQuery, ignoreCase = true) ||
                        task.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                        task.category.label.contains(trimmedQuery, ignoreCase = true)

                    matchesFilter && matchesQuery
                }
                TaskUiState.Content(
                    tasks = filtered,
                    query = query,
                    selectedFilter = filter,
                    completedCount = tasks.count { it.isDone },
                    totalCount = tasks.size,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = TaskUiState.Loading,
    )

    fun onQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun onFilterSelect(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun onToggleTask(taskId: String) {
        viewModelScope.launch {
            repository.toggleDone(taskId)
        }
    }

    fun onAddTask(title: String, subtitle: String, category: TaskCategory) {
        if (title.isBlank()) {
            sendEvent(TaskUiEvent.ShowMessage("任务标题不能为空"))
            return
        }
        viewModelScope.launch {
            repository.addTask(title, subtitle, category)
            sendEvent(TaskUiEvent.ShowMessage("已添加任务：${title.trim()}"))
        }
    }

    fun onDeleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            sendEvent(TaskUiEvent.ShowMessage("任务已删除"))
        }
    }

    fun onRefresh(simulateFailure: Boolean = false) {
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            try {
                repository.refresh(simulateFailure = simulateFailure)
                sendEvent(TaskUiEvent.ShowMessage("刷新成功"))
            } catch (c: CancellationException) {
                // 铁律：绝不吞掉协程取消异常！
                throw c
            } catch (e: Exception) {
                errorMessage.value = e.message ?: "未知错误"
            } finally {
                isRefreshing.value = false
            }
        }
    }

    private fun sendEvent(event: TaskUiEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }

    companion object {
        /**
         * 无 DI 框架时的标准手动 Factory（真实公司通常用 Hilt @HiltViewModel 自动生成）
         */
        fun factory(repository: TaskRepository = FakeTaskRepository()): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TaskViewModel(repository) as T
                }
            }
    }
}
