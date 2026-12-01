# 03. React Native 开发者秒懂 Jetpack Compose

> 配套代码：`app/src/main/kotlin/com/onboarding/devpulse/ui/TaskScreen.kt`

如果你的新公司已经在使用 **Jetpack Compose**，恭喜你——你的 **React Native 经验可以直接复用 80%**！
Jetpack Compose 的核心思想（`UI = f(state)`、声明式组件树、单向数据流 UDF、状态提升、副作用 Hook）几乎与 React 一脉相承。

---

## 1. React Native ↔ Jetpack Compose 一对一映射表

| React Native (React) | Jetpack Compose | 说明与差异 |
| :--- | :--- | :--- |
| Function Component `function Card({ title })` | `@Composable fun Card(title: String)` | Composable 函数习惯**大驼峰命名**且无返回值 |
| `useState(init)` | `var x by remember { mutableStateOf(init) }` | 跨旋转/进程重建保留用 `rememberSaveable` |
| `useMemo(() => calc(a), [a])` | `remember(a) { calc(a) }` / `derivedStateOf { ... }` | `derivedStateOf` 专用于“高频变化状态→低频布尔结果”（如滚动超过首屏） |
| `useEffect(() => { ... }, [key])` | `LaunchedEffect(key) { ... }` | 自带协程作用域，直接写 `suspend` 代码；`key` 变了会自动取消旧协程重启新协程 |
| `useEffect(() => { ...; return cleanup }, [key])` | `DisposableEffect(key) { ...; onDispose { cleanup() } }` | 适合注册/注销系统监听器、LifecycleObserver |
| `React.createContext` + `useContext` | `compositionLocalOf` + `LocalXxx.current` | 如 `LocalContext.current`、`MaterialTheme.colorScheme` |
| `<View style={{ flexDirection: 'column' }}>` | `Column { ... }` | 纵向线性布局 |
| `<View style={{ flexDirection: 'row' }}>` | `Row { ... }` | 横向线性布局 |
| `<View>` + `position: 'absolute'` | `Box { ... }` | 层叠布局（类似 XML 的 `FrameLayout`） |
| `<Text>` | `Text("...")` | 文本组件 |
| `<TouchableOpacity onPress={...}>` | `Modifier.clickable { ... }` 或 `Button(onClick = ...)` | 点击通过 Modifier 或组件参数提供 |
| `<TextInput value={v} onChangeText={...} />` | `OutlinedTextField(value = v, onValueChange = { ... })` | 同样是**受控组件 (Controlled Component)** 模式 |
| `<FlatList data={list} keyExtractor={...} />` | `LazyColumn { items(list, key = { it.id }) { ... } }` | **务必传 `key`**，等价于 React 的 `key`，否则增删项动画和局部状态会错乱！ |
| `style={{ padding: 16, backgroundColor: ... }}` | `Modifier.background(...).padding(16.dp)` | **极重要区别：Modifier 的链式顺序决定渲染结果！** |
| Redux / Zustand + Selector | `ViewModel` + `StateFlow` + `collectAsStateWithLifecycle()` | 官方推荐的 UDF 架构 |

---

## 2. React 开发者在 Compose 最容易踩的 4 个差异点

### 差异 1：`Modifier` 顺序决定一切（与 CSS/RN `style` 对象不同！）
在 RN 里，`{ backgroundColor: 'red', padding: 16 }` 属性顺序无所谓。
在 Compose 里，`Modifier` 是**按顺序包装的洋葱模型**：
```kotlin
// 写法 A：先外边距 16dp → 再画蓝色背景 → 再内边距 8dp
Modifier
    .padding(16.dp)          // 相当于 margin！
    .background(Color.Blue)
    .padding(8.dp)           // 相当于 padding！

// 写法 B：先 clickable 再 padding → padding 区域不可点击
//         先 padding 再 clickable → 整个卡片（不含外部 margin）都可点击
```
> **记住**：Compose 里**没有 `margin`**，想写 margin 就把 `.padding()` 放在 `.background()` / `.border()` **之前**！

### 差异 2：重组（Recomposition）不是按顺序单次渲染，且可能随时重跑
与 React Re-render 类似，当某个 `State` 变化时，Compose 会重新执行读取了该 `State` 的 `@Composable` 函数（跳过参数没变的子组件）。
- **严禁在 `@Composable` 函数体里直接写副作用**（比如发网络请求、修改 ViewModel、弹 Toast），必须放进 `LaunchedEffect` 或点击回调 (`onClick`) 中。
- **使用不可变数据结构**：就像 React 不能 `arr.push(x); setArr(arr)` 一样，Compose 里也绝不要用 `mutableStateOf(mutableListOf())`，而要传入不可变 `List` 并在更新时生成新列表（或用 `mutableStateListOf()`）。

### 差异 3：状态提升（State Hoisting）
与 React 的 "Lifting State Up" 完全一致：
- **Stateful Composable（容器组件）**：持有 `viewModel`，通过 `collectAsStateWithLifecycle()` 订阅状态。
- **Stateless Composable（纯展示组件）**：只接收 `state: UiState` 和回调 `onToggle: (String) -> Unit`。**极其方便写 `@Preview` 预览和 UI 测试！**

### 差异 4：如何应对公司的“老 XML + 新 Compose”混合工程？
很多公司是从老 Java/XML 逐步迁移到 Kotlin/Compose 的，你会遇到两个双向桥接组件：
1. **在 XML / Fragment 中嵌入 Compose**：
   使用 `ComposeView`（在 Fragment 里调用 `composeView.setContent { MyScreen() }`）。
2. **在 Compose 中嵌入老 Android View（如地图、WebView、自定义 Canvas View）**：
   使用 `AndroidView(factory = { context -> WebView(context) }, update = { webView -> ... })`。

---

## 3. 代码风格直观对比

**React Native 写法：**
```tsx
function Counter() {
  const [count, setCount] = useState(0);
  useEffect(() => {
    console.log('Count changed:', count);
  }, [count]);

  return (
    <View style={{ padding: 16 }}>
      <Text>Count: {count}</Text>
      <Button title="Add" onPress={() => setCount(c => c + 1)} />
    </View>
  );
}
```

**Jetpack Compose 等价写法：**
```kotlin
@Composable
fun Counter() {
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) {
        Log.d("Counter", "Count changed: $count")
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "Count: $count")
        Button(onClick = { count++ }) {
            Text("Add")
        }
    }
}
```

是不是几乎一模一样？打开 `app/src/main/kotlin/com/onboarding/devpulse/ui/TaskScreen.kt` 可以看到一个完整的生产级列表 + 搜索 + 筛选 + 弹窗 + Snackbar 示例！
