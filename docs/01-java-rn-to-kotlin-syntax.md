# 01. Kotlin 核心语法速通（Java + JS/TS 对照版）

> 配套代码：`kotlin-koans/src/main/kotlin/com/onboarding/koans/` (`01` ~ `03`)

如果你写过 Java 和 React Native (JS/TS)，你会发现 Kotlin 本质上就是 **“长着 TypeScript 优雅外衣、跑在 JVM 上、且与 Java 100% 互通的强类型语言”**。

---

## 1. 一张表建立语法直觉

| 概念 | Java | JS / TypeScript (RN) | Kotlin |
| :--- | :--- | :--- | :--- |
| 只读变量 / 可变变量 | `final int x = 1;` / `int y = 2;` | `const x = 1;` / `let y = 2;` | `val x = 1` / `var y = 2` |
| 可空类型 | `@Nullable String s` | `string \| null` | `String?` |
| 安全调用 | `if (u != null) u.getName()` | `u?.name` | `u?.name` |
| 空值兜底 | `u != null ? u.name : "Guest"` | `u?.name ?? "Guest"` | `u?.name ?: "Guest"` (Elvis 运算符) |
| 字符串模板 | `"Hello " + name` | `` `Hello ${name}` `` | `"Hello $name"` 或 `"${user.name}"` |
| 不可变数据对象 | POJO / Java 16 `record` | `interface` + `{ ...obj, a: 1 }` | `data class` + `.copy(a = 1)` |
| 联合类型 / 状态建模 | 抽象类 + 子类 + `instanceof` | `type State = Loading \| Success` | `sealed interface` + `when` |
| 单例 | `enum` / 双重检查锁 | 模块导出 `export const api = {}` | `object ApiClient` |
| 静态方法/常量 | `static final` / `static` 方法 | `static` / 顶层 `export` | `companion object` 或 顶层函数/常量 |
| 集合变换 | `stream().filter().map().toList()` | `arr.filter().map()` | `list.filter { }.map { }` (直接链式调用!) |
| 默认参数 & 具名参数 | 方法重载 (Overloading) | `fn(a, b = 1)` / 解构对象传参 | `fun load(id: String, force: Boolean = false)` |

---

## 2. 空安全（Null Safety）—— 告别 90% 的 NPE

Kotlin 把“可空性”写进了类型系统：
- `String`：**绝不能为 null**，赋值 `null` 编译直接报错。
- `String?`：**可能为 null**，必须经过判空或安全操作符才能调用成员。

```kotlin
val name: String = "Alice"       // 非空
var nickname: String? = null     // 可空

// 1. 安全调用 (?.) + Elvis 兜底 (?:) —— 等价于 JS 的 nickname?.length ?? 0
val len: Int = nickname?.length ?: 0

// 2. 提前返回（写业务代码最优雅的写法，比层层嵌套 if 清爽得多）
fun greet(user: User?): String {
    val safeName = user?.name ?: return "Hello, Guest"
    return "Hello, $safeName"
}

// 3. 安全强转 (as?) —— 失败返回 null 而非抛 ClassCastException
val str: String? = anyObj as? String

// 4. 非空断言 (!!) —— 慎用！等于告诉编译器“出了 NPE 我自己背锅”
// 类似 TypeScript 的 non-null assertion (nickname!)，Code Review 重点排查对象
```

> **重要提醒**：`val` 是只读引用（等价于 Java `final` / JS `const`），如果它指向一个 `MutableList`，集合内容依然可以被修改！真正不可变集合请使用 `List<T>`（而非 `MutableList<T>`）。

---

## 3. 类、`data class`、`sealed interface` 与 `when`

### 3.1 构造函数与 `data class`
Kotlin 的类默认是 `final`（不可继承），如需继承必须加 `open` 关键字。

```kotlin
// 主构造函数直接写在类名后，val/var 自动生成字段和 getter/setter
data class User(
    val id: String,
    val name: String,
    val role: String = "Developer", // 默认参数，替代 Java 繁琐的多重构造重载
)

// data class 自动生成 equals / hashCode / toString / copy / componentN(解构)
val u1 = User(id = "1", name = "Tom")
val u2 = u1.copy(name = "Tommy")     // 等价于 JS: const u2 = { ...u1, name: "Tommy" }
val (id, name) = u2                  // 解构赋值（按位置，不是按属性名！）
```

### 3.2 `sealed interface` + `when`（Android 写 UI 状态与接口结果的王牌组合）
如果你用过 TypeScript 的 **Discriminated Union（可辨识联合类型）**，你会秒懂 `sealed interface`：

```kotlin
sealed interface UiState {
    data object Loading : UiState                       // Kotlin 1.9+ 推荐 data object（自带好看的 toString）
    data class Success(val items: List<String>) : UiState
    data class Error(val message: String) : UiState
}

// when 作为表达式使用时，编译器强制校验覆盖所有分支（Exhaustive Check）！
// 少写一个分支直接编译报错，不需要写容易漏掉新状态的 else
fun renderTitle(state: UiState): String = when (state) {
    UiState.Loading -> "加载中..."
    is UiState.Success -> "共 ${state.items.size} 条"  // 自动 Smart Cast，无需强转！
    is UiState.Error -> "失败: ${state.message}"
}
```

---

## 4. 5 大作用域函数（Scope Functions）选型决策树

从 Java 转 Kotlin 最容易晕的就是 `let` / `run` / `with` / `apply` / `also`，记住下面这张表就彻底通透了：

| 函数 | 内部引用对象 | 返回值 | 最常见 Android 实战场景 |
| :--- | :--- | :--- | :--- |
| **`let`** | `it` | Lambda 最后一行 | **判空执行** `token?.let { fetchProfile(it) }`、局部转换 |
| **`apply`** | `this` | **对象自身** | **初始化/配置对象**（类似 Builder）：`Intent().apply { putExtra(...) }` |
| **`also`** | `it` | **对象自身** | **附加副作用**（打日志、埋点，不破坏链式返回值）：`.also { Log.d(TAG, "$it") }` |
| **`run`** | `this` | Lambda 最后一行 | 对象配置 + 计算结果，或非扩展形式限定局部作用域 |
| **`with`** | `this` | Lambda 最后一行 | 对已知非空对象连续调用多个方法：`with(binding) { title.text = ... }` |

**3 秒速选口诀**：
- 要返回**对象本身**？配置属性用 `apply`，顺带打日志/副作用用 `also`。
- 要返回**计算结果**？判空/转换用 `let`，围绕某个对象做一堆操作用 `with` / `run`。

---

## 5. 扩展函数（Extension Functions）与属性委托（Delegation `by`）

### 5.1 扩展函数：告别 `StringUtils` / `ViewUtils` 工具类
```kotlin
// 直接给已有的类“挂载”方法（底层编译为静态工具方法，不修改原类字节码）
fun String.maskPhone(): String =
    if (length == 11) "${take(3)}****${takeLast(4)}" else this

"13800138000".maskPhone() // "138****8000"
```

### 5.2 属性委托 `by`（Android 代码里到处都是！）
```kotlin
// 1. 懒加载（线程安全，第一次访问时初始化，常用于初始化大对象）
val heavyParser by lazy { JsonParser() }

// 2. Android Jetpack 常见委托：
// private val viewModel: TaskViewModel by viewModels()
// var query by remember { mutableStateOf("") }   // Compose 状态委托
```

---

## 6. 集合操作（对 RN 开发者是送分题）

Kotlin 的集合操作不需要像 Java 那样 `.stream() ... .collect(Collectors.toList())`，直接像 JS 数组一样写：

```kotlin
val activeNames = users
    .filter { it.isActive }
    .sortedByDescending { it.score }
    .map { it.name }
    .distinct()
```

> **性能提示**：小集合直接链式调用；如果集合有几万条数据且有多步链式操作，加上 `.asSequence()` 变成惰性求值（等价于 Java Stream 的懒加载），避免每一步生成中间 List。
