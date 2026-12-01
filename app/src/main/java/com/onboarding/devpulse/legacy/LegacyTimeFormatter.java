package com.onboarding.devpulse.legacy;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 模拟公司项目中保留的历史 Java 工具类，展示在纯 Kotlin + Compose 新页面中
 * 如何无缝、安全地复用旧 Java 代码（注意 @Nullable / @NonNull 注解对 Kotlin 空安全的重要性）。
 */
public final class LegacyTimeFormatter {

    private LegacyTimeFormatter() {
    }

    @NonNull
    public static String formatShortDate(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        return sdf.format(new Date(epochMillis));
    }

    /**
     * 标注 @Nullable 后，Kotlin 调用方会被编译器强制做空安全处理，杜绝运行时 NPE。
     */
    @Nullable
    public static String formatPriorityBadge(@Nullable String rawTag) {
        if (rawTag == null || rawTag.trim().isEmpty()) {
            return null;
        }
        return "#" + rawTag.trim().toUpperCase(Locale.US);
    }
}
