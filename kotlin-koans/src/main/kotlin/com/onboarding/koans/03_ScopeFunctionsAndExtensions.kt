package com.onboarding.koans

/**
 * 03. 扩展函数（Extension Functions）与 5 大作用域函数（Scope Functions）
 *
 * 3秒速选口诀：
 * - 返回对象自身：配置属性用 apply (this)，顺手打日志/副作用用 also (it)
 * - 返回计算结果：判空/映射用 let (it)，围绕非空对象做操作用 with / run (this)
 */

// 扩展函数：告别 Java 的 StringUtils.maskPhone(str)
fun String.maskPhone(): String =
    if (length == 11 && all { it.isDigit() }) {
        "${take(3)}****${takeLast(4)}"
    } else {
        this
    }

// 扩展属性：像普通属性一样读取
val String.wordCount: Int
    get() = trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size

data class HttpRequestConfig(
    var baseUrl: String = "",
    var timeoutMs: Long = 5_000L,
    val headers: MutableMap<String, String> = mutableMapOf(),
)

/**
 * 实战演示 apply + also + let + with 的恰当分工
 */
fun buildApiConfig(
    token: String?,
    auditTrail: MutableList<String>,
): HttpRequestConfig {
    // 1. apply：初始化/配置对象并返回自身（类似 Java Builder 模式）
    return HttpRequestConfig().apply {
        baseUrl = "https://api.example.com"
        timeoutMs = 10_000L
        headers["Accept"] = "application/json"

        // 2. let：仅当 token 非空时执行，避免 if (token != null)
        token?.takeIf { it.isNotBlank() }?.let { validToken ->
            headers["Authorization"] = "Bearer $validToken"
        }
    }.also { config ->
        // 3. also：附加副作用（打日志/埋点），不影响链式返回值
        auditTrail.add("Built config for ${config.baseUrl} with ${config.headers.size} headers")
    }
}

/**
 * with：对一个已知非空对象连续读取属性并计算汇总结果
 */
fun summarizeConfig(config: HttpRequestConfig): String = with(config) {
    val authStatus = if ("Authorization" in headers) "auth=yes" else "auth=no"
    "$baseUrl (timeout=${timeoutMs}ms, $authStatus)"
}
