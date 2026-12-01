# 02. Kotlin 协程（Coroutines）与 Flow 实战指南

> 配套代码：`kotlin-koans/src/main/kotlin/com/onboarding/koans/04_CoroutinesAndFlow.kt`

在老 Java Android 项目中，异步靠 `AsyncTask`、`Handler`、线程池回调或 `RxJava`；在 React Native 中，异步靠 `Promise` + `async/await`。
**Kotlin 协程 = JS `async/await` 的优雅写法 + 多线程调度能力 + 自动生命周期取消（结构化并发）**。

---

## 1. Java / JS / Kotlin 异步概念对照

| 场景 | Java Android | JS / React Native | Kotlin Coroutines |
| :--- | :--- | :--- | :--- |
| 标记异步函数 | 返回 `Future` / 传 `Callback` | `async function fetch()` | `suspend fun fetch()` |
| 串行等待结果 | 回调地狱 / `CompletableFuture` | `const a = await f1(); const b = await f2(a);` | `val a = f1(); val b = f2(a)` (直接顺序写!) |
| 并发请求全成功 | `CountDownLatch` / `Rx.zip` | `await Promise.all([f1(), f2()])` | `coroutineScope { val a = async { f1() }; val b = async { f2() }; a.await() to b.await() }` |
| 并发互不影响 | 手动 try-catch 每个任务 | `Promise.allSettled([...])` | `supervisorScope { ... }` |
| 切换线程 | `Executor` + `Handler(MainLooper)` | 单线程事件循环（无需切） | `withContext(Dispatchers.IO) { ... }` |
| 生命周期自动取消 | `CompositeDisposable.clear()` | `AbortController` + `useEffect` cleanup | `viewModelScope.launch { ... }` (ViewModel 销毁自动取消!) |
| 响应式数据流 | `RxJava Observable` / `LiveData` | RxJS / EventEmitter / Store | `Flow` / `StateFlow` / `SharedFlow` |

---

## 2. 核心三要素：`suspend`、`Dispatcher`、`CoroutineScope`

### 2.1 `suspend`（挂起函数）
- `suspend` **不会自动切线程**！它只是告诉编译器：这个函数可以被“挂起”（暂停执行、释放当前线程去干别的活，等结果回来再恢复），因此只能在协程或其他 `suspend` 函数里调用。
- 约定俗成（**Main-Safety 原则**）：Repository/DataSource 层的 `suspend` 函数自己通过 `withContext(Dispatchers.IO)` 保证主线程安全，这样调用方（ViewModel）就可以放心在主线程直接调它。

### 2.2 `Dispatchers`（调度器 / 线程池）
- **`Dispatchers.Main`**：Android UI 主线程（更新 UI、执行轻量逻辑）。`viewModelScope` 默认就是 `Dispatchers.Main.immediate`。
- **`Dispatchers.IO`**：磁盘读写、数据库、阻塞式网络请求（弹性线程池，默认最大 64 线程）。
- **`Dispatchers.Default`**：CPU 密集型计算（大 JSON 解析、排序、图片计算，线程数 ≈ CPU 核心数）。

### 2.3 结构化并发（Structured Concurrency）—— 协程最伟大的设计
**铁律：永远不要用 `GlobalScope.launch`！**
所有协程都必须绑定在一个有明确生命周期的 `CoroutineScope` 上：
- **ViewModel 中**：`viewModelScope.launch { ... }` → 页面销毁退出栈时，内部所有未完成的网络请求、Flow 收集全部自动取消，零内存泄漏！
- **Activity/Fragment 中**：`lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { ... } }`
- **Compose 中**：`LaunchedEffect` / `rememberCoroutineScope()`

```kotlin
// 并发加载用户信息 + 订单列表（等价于 Promise.all）
suspend fun loadDashboard(userId: String): Dashboard = coroutineScope {
    val profileDeferred = async { api.getProfile(userId) }
    val ordersDeferred = async { api.getOrders(userId) }
    Dashboard(
        profile = profileDeferred.await(),
        orders = ordersDeferred.await(),
    )
}
```

---

## 3. Flow、StateFlow、SharedFlow 怎么选？

如果说 `suspend` 函数返回的是**单个异步值**（类似 `Promise<T>`），那么 `Flow<T>` 返回的就是**随时间推移的多个异步值流**（类似 RxJava `Observable`）。

### 三剑客区别一览

| 类型 | 冷流 vs 热流 | 是否有当前值 `.value` | 粘性重放 (Replay) | 典型用途 |
| :--- | :--- | :--- | :--- | :--- |
| **`Flow`** | **冷流**（没人 `collect` 就不执行） | 无 | 无 | 数据库查询流 (Room)、网络分页、搜索防抖管道 |
| **`StateFlow`** | **热流** | **有**（必须传初始值） | 始终重放最新 1 个值，**自动去重** (`equals` 相同不发射) | **页面 UI 状态**（替代 `LiveData`，类似 Redux/React State） |
| **`SharedFlow`** | **热流** | 无 | 可配置 `replay = 0..N` | 广播事件（如登录态变化总线） |
| **`Channel`** | 队列（点对点） | 无 | 消费即消失，保证**只消费一次** | **一次性 UI 事件**（弹 Toast/Snackbar、页面跳转导航） |

### 标准 ViewModel 暴露状态模板（背下来，天天用！）

```kotlin
class MyViewModel(private val repo: Repo) : ViewModel() {
    // 1. 内部可变，对外只读（封装原则）
    private val _query = MutableStateFlow("")

    // 2. 用 stateIn 把冷流转成热 StateFlow，配置 WhileSubscribed(5000) 应对屏幕旋转！
    val uiState: StateFlow<UiState> = _query
        .debounce(300)                    // 300ms 防抖
        .distinctUntilChanged()           // 相同关键词不重复查
        .flatMapLatest { repo.search(it) } // 新搜索进来自动取消上一次未完成的请求！
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading,
        )
}
```

> **为什么是 `WhileSubscribed(5_000)`？**
> Android 旋转屏幕或切换深色模式时，Activity 会重建（约耗时几百毫秒）。设置 5 秒缓冲期可以避免上游 Flow 不必要地断开重连，而用户切到后台超过 5 秒后又会自动停止上游采集以省电。

---

## 4. 协程异常处理 2 大高频深坑

1. **千万不要在 `catch (e: Exception)` 里吞掉 `CancellationException`！**
   协程取消的机制就是抛出 `CancellationException`。如果你写 `try { ... } catch (e: Exception) { showError() }`，在协程取消时你把异常吞了，会导致结构化并发取消失效！
   **正确写法**：
   ```kotlin
   try {
       doWork()
   } catch (e: CancellationException) {
       throw e // 必须重新抛出！
   } catch (e: Exception) {
       handleError(e)
   }
   ```
2. **子协程默认“连坐”**：在一个普通 `coroutineScope` 里，任意一个子协程抛未捕获异常，会立刻取消所有兄弟协程并向上传播；如果希望多个子任务互不影响（类似 `Promise.allSettled`），请用 `supervisorScope`。
