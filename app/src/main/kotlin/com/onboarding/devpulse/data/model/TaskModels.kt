package com.onboarding.devpulse.data.model

/**
 * 不可变领域模型（data class）：
 * - 等价于 TypeScript 的 readonly interface + 不可变展开更新
 * - 切记：永远不要在 UI 状态或 data class 中使用 var 或 MutableList！
 */
data class OnboardingTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TaskCategory,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

enum class TaskCategory(val label: String) {
    SYNTAX("语法"),
    COROUTINES("协程"),
    COMPOSE("Compose"),
    INTEROP("Java互操作"),
}

enum class TaskFilter(val label: String) {
    ALL("全部"),
    TODO("待完成"),
    DONE("已完成"),
}

/**
 * 页面 UI 状态（Unidirectional Data Flow 单向数据流）：
 * 使用 sealed interface 建模互斥状态，Compose 渲染时 when 强制穷尽所有分支。
 */
sealed interface TaskUiState {
    data object Loading : TaskUiState

    data class Content(
        val tasks: List<OnboardingTask>,
        val query: String,
        val selectedFilter: TaskFilter,
        val completedCount: Int,
        val totalCount: Int,
    ) : TaskUiState

    data class Error(val message: String) : TaskUiState
}

/**
 * 一次性 UI 事件（如弹出 Snackbar、页面跳转）：
 * 注意：不要放进 StateFlow，否则旋转屏幕会重复触发！应通过 Channel 发送。
 */
sealed interface TaskUiEvent {
    data class ShowMessage(val message: String) : TaskUiEvent
}
