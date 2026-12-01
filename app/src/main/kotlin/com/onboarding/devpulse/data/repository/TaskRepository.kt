package com.onboarding.devpulse.data.repository

import com.onboarding.devpulse.data.model.OnboardingTask
import com.onboarding.devpulse.data.model.TaskCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * 仓储层接口（Data Layer）：
 * 在真实公司项目中，这里底层会对接 Retrofit (suspend 网络请求) + Room (返回 Flow<List<Entity>>)。
 * 通过面向接口编程，ViewModel 单元测试可以轻松注入 Fake 实现，无需启动模拟器或真实网络。
 */
interface TaskRepository {
    val tasksStream: Flow<List<OnboardingTask>>

    suspend fun refresh(simulateFailure: Boolean = false)
    suspend fun toggleDone(taskId: String)
    suspend fun addTask(title: String, subtitle: String, category: TaskCategory)
    suspend fun deleteTask(taskId: String)
}

/**
 * 内存模拟实现：开箱即用，模拟了真实的异步延迟、不可变列表更新与 Flow 推送。
 */
class FakeTaskRepository(
    private val simulatedDelayMs: Long = 350L,
) : TaskRepository {

    private val _tasks = MutableStateFlow(defaultTasks())
    override val tasksStream: Flow<List<OnboardingTask>> = _tasks.asStateFlow()

    override suspend fun refresh(simulateFailure: Boolean) {
        delay(simulatedDelayMs)
        if (simulateFailure) {
            throw IllegalStateException("模拟网络请求超时，请点击重试")
        }
        // 真实项目中此处会把 Retrofit 拉取的数据写入 Room，Room 会自动推送新 Flow 给 UI
    }

    override suspend fun toggleDone(taskId: String) {
        _tasks.update { list ->
            // 不可变更新：类似 React 的 list.map(t => t.id === id ? { ...t, isDone: !t.isDone } : t)
            list.map { task ->
                if (task.id == taskId) task.copy(isDone = !task.isDone) else task
            }
        }
    }

    override suspend fun addTask(title: String, subtitle: String, category: TaskCategory) {
        val newTask = OnboardingTask(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            subtitle = subtitle.trim().ifEmpty { "自定义学习任务" },
            category = category,
        )
        _tasks.update { list -> listOf(newTask) + list }
    }

    override suspend fun deleteTask(taskId: String) {
        _tasks.update { list -> list.filterNot { it.id == taskId } }
    }

    companion object {
        private fun defaultTasks(): List<OnboardingTask> {
            val now = System.currentTimeMillis()
            return listOf(
                OnboardingTask(
                    id = "1",
                    title = "掌握空安全 ?. / ?: 与作用域函数",
                    subtitle = "阅读 docs/01 并跑通 :kotlin-koans 单元测试",
                    category = TaskCategory.SYNTAX,
                    isDone = true,
                    createdAtMillis = now - 3_600_000L * 5,
                ),
                OnboardingTask(
                    id = "2",
                    title = "理解协程挂起与 async/await 并发",
                    subtitle = "对比 JS Promise.all 与 Kotlin coroutineScope",
                    category = TaskCategory.COROUTINES,
                    isDone = false,
                    createdAtMillis = now - 3_600_000L * 4,
                ),
                OnboardingTask(
                    id = "3",
                    title = "用 StateFlow + Channel 实现 UDF",
                    subtitle = "学习 ViewModel 如何组合多个流并安全发送一次性事件",
                    category = TaskCategory.COROUTINES,
                    isDone = false,
                    createdAtMillis = now - 3_600_000L * 3,
                ),
                OnboardingTask(
                    id = "4",
                    title = "用 RN 思维速通 Jetpack Compose",
                    subtitle = "对比 useState/remember、useEffect/LaunchedEffect、FlatList/LazyColumn",
                    category = TaskCategory.COMPOSE,
                    isDone = false,
                    createdAtMillis = now - 3_600_000L * 2,
                ),
                OnboardingTask(
                    id = "5",
                    title = "掌握 Java ↔ Kotlin 互操作注解",
                    subtitle = "熟悉 @JvmOverloads、@JvmStatic 以及平台类型 String! 防坑",
                    category = TaskCategory.INTEROP,
                    isDone = false,
                    createdAtMillis = now - 3_600_000L,
                ),
            )
        }
    }
}
