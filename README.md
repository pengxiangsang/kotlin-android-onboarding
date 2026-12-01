# Kotlin Android 快速上手指南（面向 Java + React Native 开发者）

欢迎加入 Kotlin Android 开发阵营！这份文档和配套工程专为拥有 **Java + React Native (RN)** 背景的开发者设计。

你的背景其实是**巨大优势**：
- **Java 经验**：让你天然理解 JVM、内存模型、Android 四大组件生命周期、Gradle、线程与网络栈。
- **React Native (JS/TS + React) 经验**：让你天然理解 **函数式编程、不可变数据、TypeScript 空安全与联合类型、`async/await` 异步模型**，以及 **Jetpack Compose 的声明式 UI 思维**（Compose 与 React 高度同源）。

---

## 一、14 天入职速成路线图

| 阶段 | 天数 | 学习目标 | 配套文档 & 代码 |
| :--- | :--- | :--- | :--- |
| **Phase 1: Kotlin 核心语法与互操作** | Day 1–3 | 掌握空安全、`data class`、`sealed interface`、作用域函数、扩展函数、集合操作符，以及与老 Java 代码互操作 | [01-java-rn-to-kotlin-syntax.md](docs/01-java-rn-to-kotlin-syntax.md)<br>`:kotlin-koans` 中的 `01~03` 与 `05` |
| **Phase 2: 协程与 Flow 异步编程** | Day 4–6 | 从 JS `async/await` 和 Java 线程池平滑过渡到 Kotlin 协程、`CoroutineScope`、结构化并发、`Flow`/`StateFlow`/`SharedFlow` | [02-coroutines-and-flow.md](docs/02-coroutines-and-flow.md)<br>`:kotlin-koans` 中的 `04_CoroutinesAndFlow.kt` |
| **Phase 3: 动手刷题巩固** | Day 7 | 完成单元测试练习题，彻底消除“用 Java 思维写 Kotlin”的习惯 | `PracticeExercisesTest.kt` & `KotlinFundamentalsTest.kt` |
| **Phase 4: Jetpack Compose（RN 视角）** | Day 8–10 | 用 React Hooks / Flexbox / FlatList 思维秒懂 Compose 状态管理、重组、副作用及与 XML View 混编 | [03-compose-for-rn-devs.md](docs/03-compose-for-rn-devs.md)<br>`:app` 中的 `TaskScreen.kt` |
| **Phase 5: 现代 Android 架构与避坑** | Day 11–14 | 掌握 MVVM/UDF (`ViewModel` + `StateFlow` + 一次性事件)、Repository 模式、Gradle Kotlin DSL、线上高频避坑 | [04-android-architecture-and-interop.md](docs/04-android-architecture-and-interop.md)<br>[05-common-pitfalls-and-cheatsheet.md](docs/05-common-pitfalls-and-cheatsheet.md)<br>`:app` 完整示例与 `TaskViewModelTest.kt` |

---

## 二、项目结构一览

本项目是一个标准的多模块 **Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`)** 工程：

```text
kotlin-android-onboarding/
├── docs/                                   # 5 篇面向 Java+RN 开发者的实战手册
│   ├── 01-java-rn-to-kotlin-syntax.md      # Kotlin 核心语法对比（Java / JS / Kotlin）
│   ├── 02-coroutines-and-flow.md           # 协程与 Flow 深度解析
│   ├── 03-compose-for-rn-devs.md           # RN 视角秒懂 Jetpack Compose
│   ├── 04-android-architecture-and-interop.md # 现代架构、Gradle KTS 与 Java 互操作
│   └── 05-common-pitfalls-and-cheatsheet.md   # 生产高频踩坑与速查表
│
├── gradle/
│   ├── libs.versions.toml                  # 统一依赖版本管理 (Kotlin 2.1 + AGP 8.7 + Compose BOM)
│   └── wrapper/gradle-wrapper.properties
│
├── kotlin-koans/                           # 【模块一】纯 JVM Kotlin 语法 & 协程 & Java 互操作演练场
│   └── src/
│       ├── main/java/.../JavaLegacyService.java       # 模拟公司老 Java 工具类
│       ├── main/kotlin/.../01_BasicsAndNullSafety.kt  # 基础语法与空安全
│       ├── main/kotlin/.../02_ClassesSealedAndWhen.kt # 数据类、密封接口、委托
│       ├── main/kotlin/.../03_ScopeFunctionsAndExtensions.kt # 5大作用域函数与扩展
│       ├── main/kotlin/.../04_CoroutinesAndFlow.kt    # 协程并发、防抖搜索 Flow
│       ├── main/kotlin/.../05_JavaInterop.kt          # Java/Kotlin 双向互操作
│       └── test/kotlin/.../
│           ├── KotlinFundamentalsTest.kt              # 可直接运行的验证测试
│           └── PracticeExercisesTest.kt               # 实战练习题（可动手把 TODO 改绿）
│
└── app/                                    # 【模块二】完整可运行的 Kotlin + Compose 示例 App (DevPulse)
    └── src/
        ├── main/java/.../LegacyTimeFormatter.java     # Android 工程中调用 Java 老代码示范
        ├── main/kotlin/com/onboarding/devpulse/
        │   ├── data/model/TaskModels.kt               # data class + sealed interface UI State
        │   ├── data/repository/TaskRepository.kt      # Flow + 协程模拟异步仓储层
        │   ├── ui/TaskViewModel.kt                    # ViewModel + StateFlow + combine + 一次性事件 Channel
        │   ├── ui/TaskScreen.kt                       # Jetpack Compose UI（含 RN 等价概念注释）
        │   ├── ui/theme/Theme.kt                      # Material 3 主题
        │   └── MainActivity.kt                        # ComponentActivity + Edge-to-Edge
        └── test/kotlin/.../TaskViewModelTest.kt       # ViewModel + 协程单元测试示范
```

---

## 三、如何运行本项目

### 环境要求
- **Android Studio**: Ladybug (2024.2.1) / Meerkat (2024.3.1) 或更新版本
- **JDK**: 17（Android Studio 已内置 JetBrains Runtime 17/21）
- **Android SDK**: API 35 (compileSdk = 35, minSdk = 24)

### 快速开始步骤
1. 用 **Android Studio** 选择 **Open** 打开 `kotlin-android-onboarding` 目录。
2. 等待 Gradle Sync 自动下载依赖（首次打开如果未包含 `gradlew` 脚本，Android Studio 会自动使用内置 Gradle 或为你生成 Wrapper）。
3. **先跑纯 Kotlin 单元测试（无需模拟器，秒级反馈）**：
   - 在 Android Studio 中右键运行 `kotlin-koans/src/test/kotlin/com/onboarding/koans/KotlinFundamentalsTest.kt`
   - 或者在终端执行：
     ```bash
     ./gradlew :kotlin-koans:test
     ```
4. **挑战练习题**：
   - 打开 `PracticeExercisesTest.kt`，把里面 `@Ignore` 的练习逐个实现并跑通测试。
5. **运行 Android 示例 App (`DevPulse`)**：
   - 在顶部配置栏选择 `app`，点击绿色 Run 按钮运行到模拟器或真机。
   - 运行 ViewModel 单元测试：
     ```bash
     ./gradlew :app:testDebugUnitTest
     ```

---

## 四、给新入职同学的实用建议

1. **善用 Android Studio 的 `Java → Kotlin` 转换器**：复制一段 Java 代码粘贴进 `.kt` 文件，或按 `Ctrl + Alt + Shift + K` (`Cmd + Option + Shift + K`) 转换整个类，对比转换后的代码是最快的学习方式（但注意手动清理不必要的 `!!`）。
2. **先读公司项目的 `build.gradle.kts` 和 `libs.versions.toml`**：5 分钟摸清公司是用 Hilt 还是 Koin、Retrofit+Moshi 还是 Ktor+Kotlinx.serialization、Compose 还是 XML ViewBinding。
3. **Code Review 重点关注**：非空断言 `!!`、协程作用域泄漏（禁止 `GlobalScope`）、捕获异常时不要吞掉 `CancellationException`。
