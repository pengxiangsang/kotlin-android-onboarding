package com.onboarding.koans.legacy;

import com.onboarding.koans.KotlinSdkHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 模拟公司历史遗留的 Java 类：
 * 演示 Kotlin 如何安全调用 Java（含无注解平台类型、@Nullable/@NotNull），
 * 以及 Java 如何优雅调用带 @JvmStatic / @JvmOverloads 的 Kotlin 代码。
 */
public class JavaLegacyService {

    /**
     * 情况 1：老代码没有写 @Nullable 注解，但在某些分支会返回 null！
     * 在 Kotlin 中其返回类型是 "String!"（平台类型），直接当非空 String 用会在运行时 NPE。
     */
    public String findLegacyTag(String userId) {
        if (userId == null || userId.startsWith("guest")) {
            return null;
        }
        return "VIP-" + userId;
    }

    /**
     * 情况 2：加了 @Nullable 注解的 Java 方法，Kotlin 编译器会直接识别为 String?。
     */
    @Nullable
    public String findDepartment(@NotNull String userId) {
        if ("u1".equals(userId)) {
            return "Android Platform";
        }
        return null;
    }

    /**
     * 情况 3：演示老 Java 代码调用新写的 Kotlin 工具类！
     * 因为 Kotlin 侧加了 @JvmStatic 和 @JvmOverloads，Java 端写起来完全像普通 Java 静态重载方法。
     */
    public String formatWithKotlinHelper(String title) {
        // 调用 1 个参数的重载（默认使用 Kotlin 的默认参数 uppercase = false）
        String normal = KotlinSdkHelper.formatBadge(title);
        // 调用 2 个参数的重载
        String loud = KotlinSdkHelper.formatBadge(title, true);
        return normal + " | " + loud;
    }
}
