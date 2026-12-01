package com.onboarding.koans

/**
 * 02. data class、sealed interface、when 穷尽检查与属性委托 (by)
 *
 * 对比视角：
 * - sealed interface + when ≈ TypeScript 的 Discriminated Union + exhaustive switch
 * - data class.copy(...) ≈ JS 的对象展开 { ...obj, key: value }
 */

sealed interface ApiResult<out T> {
    data object Loading : ApiResult<Nothing>
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val code: Int, val message: String) : ApiResult<Nothing>
}

/**
 * when 作为表达式：编译器会强制检查是否覆盖了 ApiResult 的所有子类型，
 * 未来新增子类型（例如 Empty）时，此处会直接编译报错提醒你处理！
 */
fun <T> describeResult(result: ApiResult<T>): String = when (result) {
    ApiResult.Loading -> "Loading..."
    is ApiResult.Success -> "Loaded: ${result.data}" // Smart Cast：自动识别为 Success<T>
    is ApiResult.Error -> "Error(${result.code}): ${result.message}"
}

/**
 * 单例对象：无需 Java 繁琐的双重检查锁 (DCL)
 */
object IdGenerator {
    private var counter = 0

    fun nextId(prefix: String = "TASK"): String {
        counter += 1
        return "$prefix-$counter"
    }

    fun reset() {
        counter = 0
    }
}

/**
 * 委托模式 (Delegation)：
 * 1) 属性委托 `by lazy`：线程安全懒加载
 * 2) 接口委托 `by delegate`：用组合代替继承，零样板代码（Java 需要手写所有转发方法）
 */
interface Logger {
    fun log(message: String)
}

class MemoryLogger : Logger {
    private val _entries = mutableListOf<String>()
    val entries: List<String> get() = _entries

    override fun log(message: String) {
        _entries.add(message)
    }
}

class AuditedService(
    private val logger: Logger,
) : Logger by logger { // 自动把 Logger 的所有方法委托给 logger 实例！

    // 只有第一次读取 configTag 时才会执行 lambda
    val configTag: String by lazy {
        log("Initializing configTag lazily")
        "PROD-V1"
    }

    fun performAction(name: String) {
        log("Action[$configTag]: $name")
    }
}
