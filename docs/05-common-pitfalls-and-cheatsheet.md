# 05. 生产高频踩坑指南 & 日常开发速查表

这份清单总结了 Java + RN 开发者刚上手 Kotlin Android 前 30 天**最容易在 Code Review 被打回、甚至引起线上 Crash** 的 10 个坑。

---

## 一、Top 10 高频避坑清单

| # | 踩坑点 | 错误示范 | 正确姿势 |
| :--- | :--- | :--- | :--- |
| 1 | **滥用 `!!` 强行解包** | `user!!.profile!!.avatar` | 用 `?.` + `?:` 或 `requireNotNull(x) { "原因" }` |
| 2 | **信任无注解的 Java 返回值** | `val s: String = javaApi.getTag()`（运行期 NPE） | `val s: String = javaApi.getTag().orEmpty()` |
| 3 | **使用 `GlobalScope`** | `GlobalScope.launch { ... }`（页面关了还在跑，泄漏） | `viewModelScope.launch { ... }` 或注入应用级 `CoroutineScope` |
| 4 | **吞掉 `CancellationException`** | `try { delay(1000) } catch (e: Exception) { }` | 优先 `catch (e: CancellationException) { throw e }`，再 catch 业务异常 |
| 5 | **在 `StateFlow` 里存 Toast/跳转事件** | `UiState(toastMsg = "保存成功")`（旋转屏幕又弹一次！） | 用 `Channel<UiEvent>(Channel.BUFFERED)` + `receiveAsFlow()` 发一次性事件 |
| 6 | **在 `data class` 中放 `var` 或 `MutableList`** | `data class State(val list: MutableList<Item>)` | 用不可变 `val list: List<Item>`，更新时 `state.copy(list = state.list + newItem)` |
| 7 | **`MutableStateFlow` 修改同一个对象引用不触发刷新** | `state.value.items.add(x)`（`equals` 相等，StateFlow 直接丢弃！） | 使用 `.update { it.copy(items = it.items + x) }`（且线程安全！） |
| 8 | **`LazyColumn` 不传 `key`** | `items(tasks) { TaskRow(it) }` | `items(tasks, key = { it.id }) { TaskRow(it) }` |
| 9 | **Gson 反序列化绕过 Kotlin 非空校验** | Gson 用反射给非空字段赋 `null`，后续莫名 NPE！ | 优先用 **kotlinx.serialization** 或 **Moshi (codegen)**；若公司用 Gson，DTO 字段按可空或给全默认值处理 |
| 10 | **`lateinit var` 未初始化崩溃** | 直接读 `lateinit var` 抛 `UninitializedPropertyAccessException` | 非框架注入场景优先用 `by lazy` 或可空 `var x: T? = null` |

---

## 二、日常开发高频代码片段速查（Copy & Paste）

### 1. 线程安全更新 `MutableStateFlow`
```kotlin
// 不要用 _uiState.value = _uiState.value.copy(...)（并发更新会丢状态）
// 用原子更新扩展函数 .update { }：
_uiState.update { current ->
    current.copy(isLoading = false, items = newItems)
}
```

### 2. Compose 安全订阅 `StateFlow`（自动感知前后台生命周期）
```kotlin
// 依赖 androidx.lifecycle:lifecycle-runtime-compose
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

### 3. Compose 订阅 ViewModel 一次性事件（Snackbar / 跳转）
```kotlin
LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
        when (event) {
            is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
        }
    }
}
```

### 4. 安全封装 `runCatching`（避免吞掉协程取消）
```kotlin
suspend inline fun <R> runSuspendCatching(block: () -> R): Result<R> =
    try {
        Result.success(block())
    } catch (c: CancellationException) {
        throw c
    } catch (e: Throwable) {
        Result.failure(e)
    }
```

### 5. `lateinit` vs `by lazy` 怎么选？
- **`by lazy`**：只用于 `val`，线程安全，首次使用时计算一次（适合工具对象、只读初始化）。
- **`lateinit var`**：只用于非空非基础类型的 `var`（不能用于 `Int`/`Boolean`），适合由框架（如 Hilt `@Inject`、Android `onCreate`）稍后注入的属性。

### 6. Android Studio 提效快捷键
- **Java 代码一键转 Kotlin**：`Ctrl + Alt + Shift + K` (Mac: `Cmd + Option + Shift + K`)
- **查看 Kotlin 编译后的等价 Java 字节码**（理解底层原理神器！）：
  `Tools -> Kotlin -> Show Kotlin Bytecode -> 点击 Decompile`
  （当你疑惑 `inline`、`data class`、`by lazy`、`suspend` 底层怎么实现时，反编译成 Java 看一眼立刻豁然开朗！）
