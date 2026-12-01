package com.onboarding.koans

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.supervisorScope

/**
 * 04. 协程（Coroutines）与 Flow 实战
 *
 * RN/JS 映射：
 * - suspend fun ≈ async function
 * - coroutineScope { async {}; async {} } ≈ Promise.all([...])
 * - supervisorScope { async {}; async {} } ≈ Promise.allSettled([...])
 * - Flow.debounce().flatMapLatest() ≈ RxJS switchMap 防抖搜索（自动取消旧请求！）
 */

data class DashboardSummary(
    val userName: String,
    val unreadCount: Int,
)

/**
 * 1. 并发请求（等价于 JS 的 Promise.all）
 * 两个 100ms 的请求并行执行，总耗时约 100ms 而非 200ms！
 */
suspend fun fetchDashboardParallel(
    fetchName: suspend () -> String,
    fetchUnread: suspend () -> Int,
): DashboardSummary = coroutineScope {
    val nameDeferred = async { fetchName() }
    val unreadDeferred = async { fetchUnread() }
    DashboardSummary(
        userName = nameDeferred.await(),
        unreadCount = unreadDeferred.await(),
    )
}

/**
 * 2. 容错并发（等价于 JS 的 Promise.allSettled）
 * 使用 supervisorScope 确保某个子任务失败不会连坐取消其他兄弟任务。
 */
suspend fun fetchPartialDashboard(
    fetchName: suspend () -> String,
    fetchUnread: suspend () -> Int,
): DashboardSummary = supervisorScope {
    val nameDeferred = async { fetchName() }
    val unreadDeferred = async { fetchUnread() }

    val safeName = runSuspendCatching { nameDeferred.await() }.getOrDefault("Guest")
    val safeUnread = runSuspendCatching { unreadDeferred.await() }.getOrDefault(0)
    DashboardSummary(userName = safeName, unreadCount = safeUnread)
}

/**
 * 生产必备工具：安全版 runCatching，绝不吞掉 CancellationException！
 */
suspend inline fun <T> runSuspendCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        Result.failure(t)
    }

/**
 * 3. Flow 防抖搜索管道（Android 搜索框最经典场景）
 * - debounce: 用户连续打字时等待停顿
 * - distinctUntilChanged: 关键词没变不重复发请求
 * - flatMapLatest: 新关键词进来时，自动取消上一次还在路上的搜索请求！
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
fun createSearchFlow(
    queries: Flow<String>,
    debounceMs: Long = 300L,
    searchApi: suspend (String) -> List<String>,
): Flow<List<String>> = queries
    .map { it.trim() }
    .debounce(debounceMs)
    .distinctUntilChanged()
    .flatMapLatest { keyword ->
        flow {
            if (keyword.isEmpty()) {
                emit(emptyList())
            } else {
                emit(searchApi(keyword))
            }
        }
    }

/**
 * 模拟一个带延迟的挂起接口，方便在测试中用虚拟时间 (runTest) 验证并发耗时。
 */
suspend fun simulatedNetworkCall(result: String, delayMs: Long): String {
    delay(delayMs)
    return result
}
