# 04. 现代 Kotlin Android 架构、Gradle KTS 与 Java 互操作

> 配套代码：`kotlin-koans/.../05_JavaInterop.kt` & `app/` 完整模块

入职新公司后，你面对的往往不是一个从零开始的 Demo，而是一个**现代 Kotlin 架构 + 历史 Java 代码并存**的大型工程。这一篇帮你快速看懂整个工程骨架。

---

## 1. 现代 Android 标准分层架构（UDF 单向数据流）

```text
┌──────────────────────────────────────────────────────────┐
│  UI Layer (Jetpack Compose / Activity / Fragment)        │
│   - 订阅 uiState (StateFlow) 渲染页面                     │
│   - 监听 uiEvent (Channel/Flow) 处理 Toast / 导航         │
│   - 把用户交互事件传给 ViewModel (onSearch, onToggle...)   │
└───────────────────────────┬──────────────────────────────┘
                            │ State ↓  /  Events ↑
┌───────────────────────────▼──────────────────────────────┐
│  State Holder (ViewModel)                                │
│   - 持有 viewModelScope，管理协程生命周期                 │
│   - 组合多个数据流 (combine / flatMapLatest / stateIn)    │
│   - 不持有 Activity/View/Context 引用！                   │
└───────────────────────────┬──────────────────────────────┘
                            │ suspend fun / Flow<T>
┌───────────────────────────▼──────────────────────────────┐
│  Data Layer (Repository + Remote API + Local DB)         │
│   - Retrofit (suspend 接口) / Ktor                       │
│   - Room (直接返回 Flow<List<Entity>> 自动监听表变化)      │
│   - DataStore (替代老 SharedPreferences 的协程版本)        │
└──────────────────────────────────────────────────────────┘
```

### 常用现代技术栈速查（对比你熟悉的 Java 老技术栈）

| 领域 | 老 Java Android 常见方案 | 现代 Kotlin Android 主流方案 |
| :--- | :--- | :--- |
| 异步 | RxJava / AsyncTask / Handler | **Coroutines + Flow** |
| 状态观测 | LiveData / EventBus | **StateFlow + Channel/SharedFlow** |
| UI | XML + findViewById / ButterKnife | **Jetpack Compose** 或 XML + **ViewBinding** |
| 网络 | Retrofit + Call/RxJava + Gson | **Retrofit (`suspend`) + OkHttp + Moshi / kotlinx.serialization** |
| 本地存储 | SQLite / GreenDAO / SharedPreferences | **Room (Kotlin + Flow) + Jetpack DataStore** |
| 图片加载 | Glide / Fresco | **Coil**（纯 Kotlin 协程打造，支持 Compose `AsyncImage`）或 Glide |
| 依赖注入 | Dagger 2 / 手动单例 | **Hilt**（官方推荐，基于 Dagger）或 **Koin**（纯 Kotlin 轻量级） |
| 构建脚本 | Groovy `build.gradle` + `ext.versions` | **Kotlin DSL `build.gradle.kts` + `gradle/libs.versions.toml`** |

---

## 2. Java ↔ Kotlin 互操作（新公司老项目必考！）

入职最容易踩雷的地方，就是 **Kotlin 调老 Java 代码** 或 **老 Java 代码调你新写的 Kotlin 类**。

### 2.1 Kotlin 调用 Java：小心“平台类型（Platform Types）”
Java 代码如果没有写 `@Nullable` / `@NonNull` 注解，Kotlin 编译器不知道它到底能不能为 null，会给它一个特殊类型 **`String!`**（平台类型）。
- 你可以把它当 `String` 用（**如果 Java 实际返回 null，运行时立刻 NPE 崩溃！**）
- **最佳实践**：调用没加注解的老 Java 方法时，**显式声明为可空类型**并用 `?:` 兜底！
```kotlin
// Java: public String findUserName(String id) { return null; } // 未加注解
val name: String? = legacyService.findUserName("123") // 显式写 String?，安全！
val safeName = name ?: "Unknown"
```

### 2.2 Java 调用 Kotlin：4 个救命互操作注解
如果你新写的 Kotlin 工具类/SDK 需要被公司老 Java 代码调用，请务必了解：

1. **`@JvmOverloads`**：给带默认参数的 Kotlin 函数/构造函数自动生成多个 Java 重载方法。
2. **`@JvmStatic`**：让 `object` 或 `companion object` 里的方法在 Java 端可以直接 `MyUtil.format()` 调用，而不用丑陋的 `MyUtil.Companion.format()`。
3. **`@JvmField`**：把属性暴露为 Java 的 `public` 字段，避免生成 `getXxx()`。
4. **`@file:JvmName("DateUtils")`**: 自定义 Kotlin 顶层函数生成的 Java 类名（默认叫 `FileNameKt`）。

> 详细可运行案例见：`kotlin-koans/src/main/kotlin/com/onboarding/koans/05_JavaInterop.kt` 与 `JavaLegacyService.java`。

---

## 3. 30 秒看懂 `build.gradle.kts` + `libs.versions.toml`

现在主流 Android 项目都改用 **Version Catalog** 统一管理依赖：
1. 在 `gradle/libs.versions.toml` 定义版本号、依赖坐标和插件：
   ```toml
   [versions]
   coroutines = "1.10.1"
   [libraries]
   kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
   ```
2. 在模块 `app/build.gradle.kts` 里享受完全的代码补全：
   ```kotlin
   dependencies {
       implementation(libs.kotlinx.coroutines.android)
   }
   ```
3. **Kotlin 2.0+ 重要变化**：Compose Compiler 已经合并进 Kotlin 编译器，不再手写 `kotlinCompilerExtensionVersion`，只需应用插件 `alias(libs.plugins.compose.compiler)`！
