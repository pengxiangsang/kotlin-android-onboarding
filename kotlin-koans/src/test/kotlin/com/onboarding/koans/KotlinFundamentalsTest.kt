package com.onboarding.koans

import com.onboarding.koans.legacy.JavaLegacyService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 可直接运行的基础能力验证测试：
 * 演示了如何用 JUnit + kotlinx-coroutines-test 瞬间验证 Kotlin 语法、协程虚拟时间和 Flow！
 */
class KotlinFundamentalsTest {

    @Test
    fun `01 null safety and collections work idiomatically`() {
        assertEquals("Welcome, Guest!", formatGreeting(null))
        assertEquals("Welcome, Guest!", formatGreeting(UserProfile("1", "   ", null)))
        assertEquals("Hi, Alice!", formatGreeting(UserProfile("2", " Alice ", "a@corp.com"), prefix = "Hi"))

        assertEquals("corp.com", extractEmailDomain(UserProfile("2", "Alice", "Alice@CORP.COM")))
        assertNull(extractEmailDomain(UserProfile("3", "Bob", "invalid-email")))

        val users = listOf(
            UserProfile("1", "A", "b@x.com", listOf("ADMIN")),
            UserProfile("2", "B", null, listOf("ADMIN")),
            UserProfile("3", "C", "A@X.COM", listOf("ADMIN", "DEV")),
            UserProfile("4", "D", "a@x.com", listOf("ADMIN")),
            UserProfile("5", "E", "user@x.com", listOf("USER")),
        )
        assertEquals(listOf("a@x.com", "b@x.com"), findAdminEmails(users))
    }

    @Test
    fun `02 sealed interface and delegation`() {
        assertEquals("Loading...", describeResult(ApiResult.Loading))
        assertEquals("Loaded: 42", describeResult(ApiResult.Success(42)))
        assertEquals("Error(500): Timeout", describeResult(ApiResult.Error(500, "Timeout")))

        val logger = MemoryLogger()
        val service = AuditedService(logger)
        // lazy 属性在首次访问前不会执行初始化逻辑
        assertEquals(0, logger.entries.size)

        service.performAction("Deploy")
        service.performAction("Rollback")
        assertEquals(
            listOf(
                "Initializing configTag lazily",
                "Action[PROD-V1]: Deploy",
                "Action[PROD-V1]: Rollback",
            ),
            logger.entries,
        )
    }

    @Test
    fun `03 scope functions and extensions`() {
        assertEquals("138****8000", "13800138000".maskPhone())
        assertEquals("12345", "12345".maskPhone())
        assertEquals(3, "  Kotlin   is  awesome ".wordCount)

        val audit = mutableListOf<String>()
        val config = buildApiConfig(token = "secret-123", auditTrail = audit)
        assertEquals("Bearer secret-123", config.headers["Authorization"])
        assertEquals(1, audit.size)
        assertEquals("https://api.example.com (timeout=10000ms, auth=yes)", summarizeConfig(config))
    }

    @Test
    fun `04 parallel coroutines run concurrently in virtual time`() = runTest {
        val start = currentTime
        val summary = fetchDashboardParallel(
            fetchName = { simulatedNetworkCall("Alice", delayMs = 200L) },
            fetchUnread = {
                delay(200L)
                7
            },
        )
        val elapsed = currentTime - start

        assertEquals(DashboardSummary("Alice", 7), summary)
        // 两个 200ms 任务并行执行，总虚拟耗时应为 200ms 而非 400ms！
        assertEquals(200L, elapsed)
    }

    @Test
    fun `04 supervisorScope isolates child failures`() = runTest {
        val summary = fetchPartialDashboard(
            fetchName = { "Alice" },
            fetchUnread = { throw IllegalStateException("Network down") },
        )
        assertEquals(DashboardSummary("Alice", 0), summary)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `04 debounced search flow skips rapid keystrokes`() = runTest {
        val queries = MutableSharedFlow<String>()
        val results = mutableListOf<List<String>>()
        val apiHits = mutableListOf<String>()

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            createSearchFlow(queries, debounceMs = 300L) { keyword ->
                apiHits.add(keyword)
                listOf("Result:$keyword")
            }.toList(results)
        }

        // 模拟用户快速连续输入 k -> ko -> kot（间隔 100ms，未超过 300ms 防抖时间）
        queries.emit("k")
        advanceTimeBy(100)
        queries.emit("ko")
        advanceTimeBy(100)
        queries.emit("kot")
        advanceTimeBy(350) // 停顿超过 300ms，触发一次真正的搜索！

        assertEquals(listOf("kot"), apiHits)
        assertEquals(listOf(listOf("Result:kot")), results)

        job.cancel()
        advanceUntilIdle()
    }

    @Test
    fun `05 java and kotlin bidirectional interop`() {
        val legacyService = JavaLegacyService()
        assertEquals("DEFAULT-TAG", safeResolveLegacyTag(legacyService, "guest-99"))
        assertEquals("VIP-u1", safeResolveLegacyTag(legacyService, "u1"))
        assertEquals("Android Platform", safeResolveDepartment(legacyService, "u1"))
        assertEquals("Unassigned", safeResolveDepartment(legacyService, "u2"))

        // 验证老 Java 代码调用带 @JvmStatic + @JvmOverloads 的 Kotlin 方法
        assertEquals("[kotlin] | [KOTLIN]", legacyService.formatWithKotlinHelper(" kotlin "))
    }
}
