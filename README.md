# GlesCompose

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-minSdk%2030-3DDC84.svg)](https://developer.android.com)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.12.00-4285F4.svg)](https://developer.android.com/jetpack/compose)

GlesCompose 是一套面向 Android Jetpack Compose 的共享 UI 组件库与演示工程，将自定义底栏、悬浮 BottomSheet、多级次级页面与共享元素转场、顶栏与边缘羽化、侧栏渐进高斯模糊等反复出现的高级交互能力沉淀为可复用模块。

工程包含两个模块：

- **`:gles-ui`**：可独立编译为 AAR 的 Compose UI 库，包名 `com.glassous.glescompose`。
- **`:demo`**：演示 App（`com.glassous.glescompose.demo`，应用名 `GlesCompose Demo`），完整接入所有库组件用于验证与体验。

## 功能特性

| 能力 | 包 / 入口 | 说明 |
| --- | --- | --- |
| 动效令牌与交互 | `motion` · `GlesMotion`、`pressClickable`、`rememberResettableSpring` | 统一时长、缓动、弹簧与共享边界形变规格，可逐帧重定向的弹簧值 |
| 液态玻璃基础设施 | `glass` · `glassSurface`、`sheetInnerGlass`、`SheetGlassSurface`、`LiquidGlassSwitch`、`LiquidGlassSlider`、`LiquidGlassSegmentedControl` | 基于 [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) 的采样与折射；API 30 或关闭开关时回退纯色表面；开关与滑块均支持自包含轨道折射与按压 / 拖拽形变（滑块另支持离散刻度与越界回弹）；分段控件为左右切换滑块 |
| 聊天面板 | `panel` · `ChatProfileHeader`、`ChatPanelOverlay`、`rememberChatPanelMotion`、`chatPanelBackdrop` | 聊天页头像 / 液态玻璃昵称共享元素展开到面板顶栏；上滑把头部压缩并钉顶为全屏页面，下滑恢复大头像，继续下拉或系统返回触发预测性返回收起；面板打开时整页（含顶栏）轻微缩放、叠黑与渐进模糊；面板内容完全由插槽提供 |
| Emoji 选择器 | `emoji` · `EmojiPicker` | 透明的 Unicode Emoji 网格，支持分类、最近使用和变体选择。通过 `onEmojiSelected` 返回完整的 Emoji 字符串，由宿主决定后续行为。 |
| 悬浮 BottomSheet | `sheet` · `FloatingBottomSheet`、`FloatingBottomSheetHost`、`PeekableFloatingBottomSheet` | 拖拽停靠、半展开 / 全展开、常驻 Peek 形态、同心圆角、内部玻璃卡片 |
| 次级页面与共享元素 | `navigation` · `SecondaryPageHost`、`SecondaryPageSurface`、`SharedCardOriginContainer` | 多级页面栈（父页常驻）、容器 / 标题共享转场、两阶段预测性返回、下层主页景深 |
| 悬浮导航坞 | `dock` · `NavigationDock` | 可拖拽 lens、越界橡皮筋、按压膨胀、手动折叠（自动折叠可选且默认关闭）、玻璃、平板竖排与 leadingAction 共享入口 |
| 渐进高斯模糊侧栏 | `drawer` · `GaussianDrawerLayout`、`GaussianDrawerState` | 多级渐进模糊（左侧先失焦）、前景滑入失焦、手势与预测性返回、配色解耦 |
| 顶栏与边缘羽化 | `topbar` · `FixedPageTopBar`、`CollapsibleTopBar`、`GlassTopBarIconButton`、`EdgeFeather` | 固定顶栏、单 Text FLIP 折叠顶栏、滚动感知返回键、4 段渐隐与余弦缓动遮罩 |
| 布局与 Insets | `layout` · `LocalTopContentInset`、`LocalBottomContentInset`、`isTabletDevice` | 统一内容安全边距与平板判定 |

## 工程结构

```text
GlesCompose/
├─ settings.gradle.kts        # rootProject.name = "GlesCompose"
├─ build.gradle.kts
├─ gradle/libs.versions.toml  # 版本目录
├─ gles-ui/                   # 共享 Compose UI 库
│  └─ src/main/java/com/glassous/glescompose/
│     ├─ dock/                # NavigationDock
│     ├─ drawer/              # GaussianDrawer
│     ├─ glass/               # GlassBackdrop、LiquidGlassSwitch、LiquidGlassSlider、LiquidGlassSegmentedControl
│     ├─ layout/              # GlesInsets、InteractionModifiers
│     ├─ motion/              # GlesMotion、ResettableSpring
│     ├─ navigation/          # SecondarySharedTransition、SecondaryPageSurface、SecondaryPageHost
│     ├─ panel/               # ChatPanelMotion、ChatPanel
│     ├─ sheet/               # FloatingBottomSheet
│     └─ topbar/              # EdgeFeather、TopBar、CollapsibleTopBar
└─ demo/                      # 演示 App
   └─ src/main/java/com/glassous/glescompose/demo/
      ├─ DemoActivity.kt
      ├─ DemoApp.kt
      ├─ DemoOrigin.kt
      └─ DemoTheme.kt
```

## 环境要求

- Android SDK：`compileSdk 37.2`（`compileSdkMinor = 2`）、`targetSdk 36`、`minSdk 30`
- JDK / Kotlin 目标：JVM 21
- Gradle Wrapper `9.9.4`、AGP `9.5.3`、Kotlin `2.5.0`
- Compose BOM `2026.12.00`、Material3 `1.5.0`、Activity Compose `1.13.0`、Backdrop `2.0.2`

> `gradle.properties` 中已配置 `android.suppressUnsupportedCompileSdk=37.2`，用于屏蔽 AGP 对 37.2 编译 SDK 的未支持警告。

## 快速开始

### 构建与运行 Demo

```powershell
# Windows
.\gradlew.bat :demo:assembleDebug

# 库单测 + Debug / Release AAR
.\gradlew.bat :gles-ui:testDebugUnitTest :gles-ui:assembleDebug :gles-ui:assembleRelease

# 安装到已连接设备
adb install -r demo\build\outputs\apk\debug\demo-debug.apk
```

Release AAR 产出路径：`gles-ui/build/outputs/aar/gles-ui-release.aar`。

### 接入 `:gles-ui`

首版未发布到 Maven 仓库，推荐任选其一接入：

1. **源码 / 模块引入（推荐）**：将 `gles-ui` 模块放入宿主工程并在 `settings.gradle.kts` 中 `include(":gles-ui")`，再在目标模块中：
   ```kotlin
   implementation(project(":gles-ui"))
   ```
2. **本地 AAR**：复制 `gles-ui/build/outputs/aar/gles-ui-release.aar` 到宿主工程 `libs/` 目录：
   ```kotlin
   implementation(files("libs/gles-ui-release.aar"))
   ```
   并保证宿主工程已引入相同的 Compose BOM / Material3 / Backdrop 等传递依赖。
3. **后续接入**：如后续补充 Maven 发布配置，可切换为远程依赖方式。

## 用法示例

### 1. 次级页面与共享元素

用枚举实现 `SecondarySharedOrigin`，交由 `SecondaryPageHost` 管理页面栈：

```kotlin
enum class DemoOrigin(
    override val containerKey: String,
    override val titleKey: String?,
    override val cornerRadius: Dp,
) : SecondarySharedOrigin {
    HOME_CARD("card_home", "title_home", 24.dp);
    override val id: String get() = name
}

val hostState = rememberSecondaryPageHostState(maxDepth = 4)

SecondaryPageHost(
    state = hostState,
    main = {
        SharedCardOriginContainer(origin = DemoOrigin.HOME_CARD, shape = RoundedCornerShape(24.dp)) { titleModifier ->
            Card(onClick = { hostState.open(Route.Detail, DemoOrigin.HOME_CARD) }) {
                Text("打开详情", modifier = titleModifier)
            }
        }
    }
) { destination ->
    PageBackdropBox(
        topBar = { FixedPageTopBar(title = "详情", onBack = { hostState.pop() }) }
    ) {
        LazyColumn(contentPadding = PaddingValues(top = pageTopBarTopPadding())) {
            // 页面内容；可用 LocalSecondaryPageNavigator 继续 push 下一级
        }
    }
}
```

页面内部若需继续打开下级页面，可读取 `LocalSecondaryPageNavigator.current` 调用 `push / replace / replaceTop / pop`。

### 2. 悬浮 BottomSheet

```kotlin
val hostState = rememberFloatingBottomSheetHostState()

CompositionLocalProvider(
    LocalFloatingBottomSheetHost provides hostState,
    LocalTopContentInset provides statusBarHeight,
    LocalBottomContentInset provides bottomContentInset,
) {
    Box(Modifier.fillMaxSize()) {
        // 主界面
        FloatingBottomSheetHost(hostState)

        if (showSheet) {
            FloatingBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = rememberFloatingBottomSheetState(),
            ) {
                // FloatingBottomSheetScope：可使用 sheetMetrics / handleTopInset / dismiss()
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SheetGlassSurface(
                        shape = sheetMetrics.concentricCardShape(FloatingSheetSectionPosition.Top),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) { /* 内容 */ }
                }
            }
        }
    }
}
```

### 3. 导航坞

```kotlin
val collapseState = rememberNavigationDockCollapseState()
val pagerState = rememberPagerState(pageCount = { 3 })

Box(Modifier.fillMaxSize().navigationDockStartPadding(collapseState)) {
    HorizontalPager(state = pagerState) { page -> /* 页面 */ }
    NavigationDock(
        destinations = listOf(
            NavigationDockDestination(Icons.Rounded.Home, "首页"),
            NavigationDockDestination(Icons.Rounded.Widgets, "组件"),
            NavigationDockDestination(Icons.Rounded.ViewAgenda, "顶栏"),
        ),
        selectedIndex = pagerState.currentPage,
        onSelected = { scope.launch { pagerState.animateScrollToPage(it) } },
        collapseState = collapseState,
        leadingAction = NavigationDockLeadingAction(
            glyph = Icons.Rounded.AutoAwesome,
            contentDescription = "快捷入口",
            onClick = { /* 打开共享页或面板 */ },
            sharedOrigin = DemoOrigin.HOME_CARD,
        ),
        bottomMargin = navigationDockBottomMargin(),
        modifier = Modifier.align(Alignment.BottomCenter),
    )
}
```

### 4. 渐进模糊侧栏

```kotlin
val drawerState = rememberGaussianDrawerState()

GaussianDrawerLayout(
    state = drawerState,
    colors = rememberGaussianDrawerColors(),
    drawerContent = { bodyModifier, footerModifier ->
        // 背景已原地渐进失焦；侧栏内容保持透明、全宽叠在模糊背景之上，
        // bodyModifier / footerModifier 分别挂在主体与底部操作区
    },
) {
    // 主界面内容（含 Pager 与 Dock）
}
```

侧栏可通过 `drawerState.open() / close()` 或左缘右滑手势打开；支持系统预测性返回跟手收拢。

### 5. 折叠顶栏

```kotlin
CollapsibleTopBar(
    title = "折叠顶栏页面",
    onBack = { navigator.pop() },
) { contentTopPadding ->
    LazyColumn(
        contentPadding = PaddingValues(top = contentTopPadding + 12.dp),
    ) { /* 长列表内容 */ }
}
```

## 设计约定

- **主题解耦**：库不依赖具体应用的扩展配色，默认从 `MaterialTheme.colorScheme` 推导；暗色判定统一使用 `surface.luminance() < 0.5f`。
- **玻璃降级**：`LocalLiquidGlassEnabled` 关闭、无可用 `Backdrop` 或 API < 31 时，玻璃表面自动回退为不透明 / 纯色实现。
- **共享来源接口**：`SecondarySharedOrigin` 为 `@Immutable` 接口，应用侧用 `enum` 实现即可平滑迁移；`scaleOriginContent = false` 适用于圆形图标等不应被拉伸的入口。
- **次级页面宿主**：`SecondaryPageHost` 不内置路由映射与会话级 `ViewModelStoreOwner`，需要时在 `content` 内自行包裹 `LocalViewModelStoreOwner`。
- **配色覆盖**：`GaussianDrawerColors`、`GlesTopBarColors` 均可由调用方传入以还原应用专属配色。

## 测试

```powershell
.\gradlew.bat :gles-ui:testDebugUnitTest
```

当前包含：

- `FloatingBottomSheetSettleTest`：拖拽停靠决策与同心圆角计算
- `EdgeFeatherTest`：固定顶栏笔刷与余弦缓动边缘遮罩色标

## 贡献与反馈

欢迎通过 [Issues](https://github.com/Glassous/GlesCompose/issues) 反馈问题或提出组件需求；提交 Pull Request 前请确保库单测与 Demo Debug 构建通过。

## 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源。
