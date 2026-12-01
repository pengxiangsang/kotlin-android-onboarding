package com.onboarding.koans

import com.onboarding.koans.legacy.JavaLegacyService

/**
 * 05. Java ↔ Kotlin 双向互操作实战
 *
 * 新公司通常存在大量历史 Java 代码，掌握本文件的注解和防空技巧可以避免大量线上 NPE 和编译障碍。
 */

/**
 * 给老 Java 代码调用的 Kotlin 工具单例：
 * - @JvmStatic：让 Java 可以直接 KotlinSdkHelper.formatBadge(...)，无需写 .INSTANCE
 * - @JvmOverloads：为带默认参数的函数生成多个 Java 重载方法
 * - @JvmField：暴露为 Java public static final 字段
 */
object KotlinSdkHelper {
    @JvmField
    val SDK_VERSION: String = "2.0.0"

    @JvmStatic
    @JvmOverloads
    fun formatBadge(label: String, uppercase: Boolean = false): String {
        val cleaned = label.trim()
        return if (uppercase) "[${cleaned.uppercase()}]" else "[$cleaned]"
    }
}

/**
 * Kotlin 安全封装无注解的 Java 平台类型返回值：
 * 最佳实践：在边界处立刻转为显式可空类型 String? 并做默认值兜底！
 */
fun safeResolveLegacyTag(service: JavaLegacyService, userId: String): String {
    // 关键：显式标注 `: String?` 消除平台类型 String! 的隐患
    val rawTag: String? = service.findLegacyTag(userId)
    return rawTag ?: "DEFAULT-TAG"
}

fun safeResolveDepartment(service: JavaLegacyService, userId: String): String {
    // 因为 Java 侧标注了 @Nullable，Kotlin 自动推断为 String?，不处理 null 无法编译
    return service.findDepartment(userId) ?: "Unassigned"
}
