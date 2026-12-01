package com.onboarding.koans

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Ignore
import org.junit.Test

/**
 * Day 7 实战打卡练习题（把 Java + RN 思维真正转化为 Kotlin 肌肉记忆）
 *
 * 使用方法：
 * 1. 删除某道题上的 @Ignore 注解
 * 2. 将 `TODO(...)` 替换为你的 Kotlin 实现
 * 3. 点击左侧绿色三角运行单元测试，全部变绿即通关！
 */
class PracticeExercisesTest {

    // =========================================================================
    // 练习 1：空安全 + 集合变换 + Elvis（告别 Java for 循环和 if 判空）
    // 需求：给定商品价格表，过滤掉 null 和 <= 0 的无效价格，打折后求总价（保留两位小数的 Int 分）
    // 提示：mapNotNull / filter / sumOf
    // =========================================================================
    private fun calculateDiscountedTotalCents(pricesInCents: List<Int?>, discountRate: Double = 0.9): Int {
        TODO("用链式集合操作实现：过滤 null 和 <=0，乘以 discountRate 转 Int 后求和")
    }

    @Ignore("练习 1：实现 calculateDiscountedTotalCents 后移除此注解")
    @Test
    fun `exercise 1 - null safe collection pipeline`() {
        val input = listOf(1000, null, -500, 0, 2000)
        assertEquals(2700, calculateDiscountedTotalCents(input, discountRate = 0.9))
    }

    // =========================================================================
    // 练习 2：sealed interface 状态机 + when 穷尽匹配
    // 需求：实现订单状态文案渲染
    //   - Pending -> "待支付"
    //   - Paid(amount) -> "已支付 ¥$amount"
    //   - Cancelled(reason) -> 若 reason 为空/空白返回 "已取消"，否则返回 "已取消: $reason"
    // =========================================================================
    sealed interface OrderState {
        data object Pending : OrderState
        data class Paid(val amount: Int) : OrderState
        data class Cancelled(val reason: String?) : OrderState
    }

    private fun renderOrderState(state: OrderState): String {
        TODO("使用 when (state) 穷尽匹配所有分支")
    }

    @Ignore("练习 2：实现 renderOrderState 后移除此注解")
    @Test
    fun `exercise 2 - sealed interface exhaustive when`() {
        assertEquals("待支付", renderOrderState(OrderState.Pending))
        assertEquals("已支付 ¥199", renderOrderState(OrderState.Paid(199)))
        assertEquals("已取消", renderOrderState(OrderState.Cancelled(null)))
        assertEquals("已取消", renderOrderState(OrderState.Cancelled("   ")))
        assertEquals("已取消: 超时", renderOrderState(OrderState.Cancelled("超时")))
    }

    // =========================================================================
    // 练习 3：扩展函数 + 集合 groupBy
    // 需求：为 List<String> 写一个扩展函数 `groupByFirstChar()`，
    //   忽略空白字符串，按去空格后的大写首字母分组，每组内部保持去空格后的值。
    // =========================================================================
    private fun List<String>.groupByFirstChar(): Map<Char, List<String>> {
        TODO("使用 map/filter/groupBy 实现")
    }

    @Ignore("练习 3：实现 groupByFirstChar 后移除此注解")
    @Test
    fun `exercise 3 - extension function and groupBy`() {
        val result = listOf(" kotlin ", "   ", "Ktor", "android", "App").groupByFirstChar()
        assertEquals(
            mapOf(
                'K' to listOf("kotlin", "Ktor"),
                'A' to listOf("android", "App"),
            ),
            result,
        )
    }

    // =========================================================================
    // 练习 4：协程并发（等价于 JS Promise.all(ids.map(id => fetch(id)))）
    // 需求：并发拉取所有 userId 的详情，确保 3 个各耗时 100ms 的请求总耗时 == 100ms
    // 提示：coroutineScope { ids.map { id -> async { loader(id) } }.awaitAll() }
    // =========================================================================
    private suspend fun <T> fetchAllInParallel(
        ids: List<String>,
        loader: suspend (String) -> T,
    ): List<T> {
        TODO("使用 coroutineScope + map + async + awaitAll 实现并发拉取")
    }

    @Ignore("练习 4：实现 fetchAllInParallel 后移除此注解")
    @Test
    fun `exercise 4 - parallel coroutine map like Promise all`() = runTest {
        val start = currentTime
        val results = fetchAllInParallel(listOf("1", "2", "3")) { id ->
            delay(100L)
            "User-$id"
        }
        val elapsed = currentTime - start

        assertEquals(listOf("User-1", "User-2", "User-3"), results)
        assertEquals(100L, elapsed)
    }
}
