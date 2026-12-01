package com.onboarding.koans

/**
 * 01. 基础语法、空安全（Null Safety）、默认参数与集合操作
 *
 * 对比视角：
 * - Java: 告别模板代码、空指针地狱、方法重载
 * - RN/TS: 与 const/let、?.、??、Array.map/filter 高度一致
 */

data class UserProfile(
    val id: String,
    val displayName: String?,
    val email: String?,
    val roles: List<String> = emptyList(),
)

/**
 * 空安全组合拳：安全调用 (?.) + Elvis 运算符 (?:) + 提前返回
 * 等价于 TS: const name = user?.displayName?.trim() || "Guest";
 */
fun formatGreeting(user: UserProfile?, prefix: String = "Welcome"): String {
    val safeName = user?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Guest"
    return "$prefix, $safeName!"
}

/**
 * 演示 Elvis + return / throw：大幅减少 Java 式的嵌套 if (x != null)
 */
fun extractEmailDomain(user: UserProfile?): String? {
    val email = user?.email ?: return null
    val atIndex = email.indexOf('@')
    if (atIndex == -1 || atIndex == email.lastIndex) return null
    return email.substring(atIndex + 1).lowercase()
}

/**
 * 集合链式操作：直接像 JS 数组一样写，不需要 Java 的 .stream()...collect()
 */
fun findAdminEmails(users: List<UserProfile>): List<String> =
    users
        .filter { "ADMIN" in it.roles }
        .mapNotNull { it.email?.trim()?.lowercase() } // 自动过滤掉 null！比 filter+map 更干净
        .distinct()
        .sorted()
