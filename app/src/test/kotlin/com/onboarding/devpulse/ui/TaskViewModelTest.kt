package com.onboarding.devpulse.ui

import com.onboarding.devpulse.data.model.TaskCategory
import com.onboarding.devpulse.data.model.TaskFilter
import com.onboarding.devpulse.data.model.TaskUiEvent
import com.onboarding.devpulse.data.model.TaskUiState
import com.onboarding.devpulse.data.repository.FakeTaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 现代 ViewModel + StateFlow + Channel 单元测试范式：
 * 无需 Android 模拟器，直接在 JVM 上毫秒级验证业务逻辑与状态流转！
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        // viewModelScope 默认使用 Dispatchers.Main，JVM 单元测试需替换为 TestDispatcher
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `search query and filter narrow down tasks`() = runTest(testDispatcher) {
        val viewModel = TaskViewModel(FakeTaskRepository(simulatedDelayMs = 0L))

        // WhileSubscribed 只有在有订阅者时才会激活上游 combine，因此在 backgroundScope 启动订阅
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onQueryChange("Compose")
        advanceUntilIdle()

        val content = viewModel.uiState.value as TaskUiState.Content
        assertEquals(1, content.tasks.size)
        assertTrue(content.tasks.first().title.contains("Compose"))

        viewModel.onQueryChange("")
        viewModel.onFilterSelect(TaskFilter.DONE)
        advanceUntilIdle()

        val doneContent = viewModel.uiState.value as TaskUiState.Content
        assertTrue(doneContent.tasks.all { it.isDone })

        collectJob.cancel()
    }

    @Test
    fun `adding task updates state and emits one-off snackbar event`() = runTest(testDispatcher) {
        val viewModel = TaskViewModel(FakeTaskRepository(simulatedDelayMs = 0L))
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onAddTask("学习 Hilt 依赖注入", "了解 @HiltViewModel", TaskCategory.INTEROP)
        advanceUntilIdle()

        val content = viewModel.uiState.value as TaskUiState.Content
        assertEquals("学习 Hilt 依赖注入", content.tasks.first().title)

        val event = viewModel.events.first()
        assertEquals(TaskUiEvent.ShowMessage("已添加任务：学习 Hilt 依赖注入"), event)

        collectJob.cancel()
    }

    @Test
    fun `simulated refresh failure transitions to Error state and recovers on retry`() = runTest(testDispatcher) {
        val viewModel = TaskViewModel(FakeTaskRepository(simulatedDelayMs = 100L))
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onRefresh(simulateFailure = true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is TaskUiState.Error)

        viewModel.onRefresh(simulateFailure = false)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is TaskUiState.Content)

        collectJob.cancel()
    }
}
