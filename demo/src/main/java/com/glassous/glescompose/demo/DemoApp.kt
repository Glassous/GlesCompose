package com.glassous.glescompose.demo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassous.glescompose.dialog.LiquidGlassAlertDialog
import com.glassous.glescompose.dialog.LiquidGlassDialog
import com.glassous.glescompose.dialog.LiquidGlassDialogAction
import com.glassous.glescompose.dialog.LiquidGlassDialogHost
import com.glassous.glescompose.dialog.LocalLiquidGlassDialogHost
import com.glassous.glescompose.dialog.rememberLiquidGlassDialogHostState
import com.glassous.glescompose.dock.NavigationDock
import com.glassous.glescompose.dock.NavigationDockCollapseState
import com.glassous.glescompose.dock.NavigationDockDestination
import com.glassous.glescompose.dock.NavigationDockLeadingAction
import com.glassous.glescompose.dock.navigationDockBottomMargin
import com.glassous.glescompose.dock.navigationDockInset
import com.glassous.glescompose.dock.navigationDockStartPadding
import com.glassous.glescompose.dock.rememberNavigationDockCollapseConnection
import com.glassous.glescompose.dock.rememberNavigationDockCollapseState
import com.glassous.glescompose.drawer.GaussianDrawerLayout
import com.glassous.glescompose.drawer.rememberGaussianDrawerColors
import com.glassous.glescompose.drawer.rememberGaussianDrawerState
import com.glassous.glescompose.emoji.EmojiPicker
import com.glassous.glescompose.glass.LiquidGlassActionMenuItem
import com.glassous.glescompose.glass.LiquidGlassActionMenuOverlay
import com.glassous.glescompose.glass.LiquidGlassSegmentedControl
import com.glassous.glescompose.glass.LiquidGlassSlider
import com.glassous.glescompose.glass.LiquidGlassSwitch
import com.glassous.glescompose.glass.rememberLiquidGlassActionMenuState
import com.glassous.glescompose.glass.LocalLiquidGlassEnabled
import com.glassous.glescompose.glass.LocalPageContentBackdrop
import com.glassous.glescompose.glass.LocalRootBackdrop
import com.glassous.glescompose.glass.SheetGlassSurface
import com.glassous.glescompose.glass.rememberSolidColorBackdrop
import com.glassous.glescompose.layout.LocalBottomContentInset
import com.glassous.glescompose.layout.LocalTopContentInset
import com.glassous.glescompose.motion.pressClickable
import com.glassous.glescompose.navigation.LocalSecondaryPageNavigator
import com.glassous.glescompose.navigation.LocalSharedTransitionScope
import com.glassous.glescompose.navigation.SecondaryPageDestination
import com.glassous.glescompose.navigation.SecondaryPageHost
import com.glassous.glescompose.navigation.SecondarySharedOrigin
import com.glassous.glescompose.navigation.SharedCardOriginContainer
import com.glassous.glescompose.navigation.rememberSecondaryPageHostState
import com.glassous.glescompose.panel.ChatPanelOverlay
import com.glassous.glescompose.panel.ChatProfileHeader
import com.glassous.glescompose.panel.chatPanelBackdrop
import com.glassous.glescompose.panel.rememberChatPanelMotion
import com.glassous.glescompose.sheet.FloatingBottomSheet
import com.glassous.glescompose.sheet.FloatingBottomSheetDefaults
import com.glassous.glescompose.sheet.FloatingBottomSheetHost
import com.glassous.glescompose.sheet.FloatingBottomSheetProperties
import com.glassous.glescompose.sheet.LocalFloatingBottomSheetHost
import com.glassous.glescompose.sheet.FloatingBottomSheetScope
import com.glassous.glescompose.sheet.FloatingBottomSheetState
import com.glassous.glescompose.sheet.FloatingSheetMenuRow
import com.glassous.glescompose.sheet.FloatingSheetSectionPosition
import com.glassous.glescompose.sheet.FloatingSheetSubPageHeader
import com.glassous.glescompose.sheet.FloatingSheetSubPageHost
import com.glassous.glescompose.sheet.PeekableFloatingBottomSheet
import com.glassous.glescompose.sheet.rememberFloatingBottomSheetHostState
import com.glassous.glescompose.sheet.rememberFloatingBottomSheetState
import com.glassous.glescompose.topbar.BottomEdgeFeather
import com.glassous.glescompose.topbar.CollapsibleTopBar
import com.glassous.glescompose.topbar.FixedPageTopBar
import com.glassous.glescompose.topbar.GlassTopBarIconButton
import com.glassous.glescompose.topbar.PageBackdropBox
import com.glassous.glescompose.topbar.TopEdgeFeather
import com.glassous.glescompose.topbar.pageTopBarTopPadding
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 演示路由。 */
private sealed interface DemoRoute {
    data object LevelOne : DemoRoute
    data object LevelTwo : DemoRoute
    data object SharedAction : DemoRoute
    data object SidebarDetail : DemoRoute
    data object PeekPanel : DemoRoute
    data object ChatPanel : DemoRoute
    data object EmojiPicker : DemoRoute
}

@Composable
fun DemoApp(
    darkTheme: Boolean,
    themeMode: DemoThemeMode,
    onThemeModeChange: (DemoThemeMode) -> Unit,
) {
    val hostState = rememberFloatingBottomSheetHostState()
    val dialogHostState = rememberLiquidGlassDialogHostState()
    val secondaryHostState = rememberSecondaryPageHostState(maxDepth = 4)
    val dockCollapseState = rememberNavigationDockCollapseState()
    var liquidGlassEnabled by rememberSaveable { mutableStateOf(true) }
    var showStandardSheet by remember { mutableStateOf(false) }
    var showAlertDialog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val sheetState = rememberFloatingBottomSheetState()
    val rootBackdrop = rememberLayerBackdrop()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = navigationDockInset()

    CompositionLocalProvider(
        LocalLiquidGlassEnabled provides liquidGlassEnabled,
        LocalFloatingBottomSheetHost provides hostState,
        LocalLiquidGlassDialogHost provides dialogHostState,
        LocalTopContentInset provides statusTop,
        LocalBottomContentInset provides bottomInset,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 根内容录制到 rootBackdrop，显式带不透明背景避免玻璃在文字处采样到透明通道
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(rootBackdrop)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    SecondaryPageHost(
                        state = secondaryHostState,
                        modifier = Modifier.fillMaxSize(),
                        main = {
                            MainScreen(
                                darkTheme = darkTheme,
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                liquidGlassEnabled = liquidGlassEnabled,
                                onToggleLiquidGlass = { liquidGlassEnabled = !liquidGlassEnabled },
                                dockCollapseState = dockCollapseState,
                                onOpenSheet = { showStandardSheet = true },
                                onOpenAlertDialog = { showAlertDialog = true },
                                onOpenCustomDialog = { showCustomDialog = true },
                            )
                        }
                    ) { destination ->
                        DemoSecondaryPage(
                            destination = destination,
                            onOpenSheet = { showStandardSheet = true },
                            onOpenAlertDialog = { showAlertDialog = true },
                        )
                    }
                }

                CompositionLocalProvider(LocalRootBackdrop provides rootBackdrop) {
                    FloatingBottomSheetHost(
                        hostState = hostState,
                        modifier = Modifier.fillMaxSize(),
                    )
                    LiquidGlassDialogHost(
                        hostState = dialogHostState,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (showStandardSheet) {
                        FloatingBottomSheet(
                            onDismissRequest = { showStandardSheet = false },
                            sheetState = sheetState,
                        ) {
                            DemoSheetContent(sheetState = sheetState)
                        }
                    }
                    if (showAlertDialog) {
                        LiquidGlassAlertDialog(
                            onDismissRequest = { showAlertDialog = false },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            title = { Text("液态玻璃确认弹窗") },
                            text = {
                                Text(
                                    "当前弹窗使用 LiquidGlassAlertDialog 渲染，打开时采用更大振幅的弹簧过冲动画，并自动采样下方文字与卡片背景。"
                                )
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { showAlertDialog = false },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text("取消")
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showAlertDialog = false },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text("知道了")
                                }
                            },
                        )
                    }
                    if (showCustomDialog) {
                        LiquidGlassDialog(
                            onDismissRequest = { showCustomDialog = false },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "自定义 LiquidGlassDialog",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "支持任意自定义槽位内容、点击遮罩关闭、返回键关闭，以及更明显的 Q 弹弹簧展开效果。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                ToggleRow(
                                    title = "液态玻璃材质",
                                    subtitle = "可在弹窗内实时切换玻璃开关观察差异",
                                    checked = liquidGlassEnabled,
                                    onCheckedChange = { liquidGlassEnabled = it },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    LiquidGlassDialogAction {
                                        FilledTonalButton(
                                            onClick = { showCustomDialog = false },
                                            shapes = ButtonDefaults.shapes(),
                                        ) {
                                            Text("关闭")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainScreen(
    darkTheme: Boolean,
    themeMode: DemoThemeMode,
    onThemeModeChange: (DemoThemeMode) -> Unit,
    liquidGlassEnabled: Boolean,
    onToggleLiquidGlass: () -> Unit,
    dockCollapseState: NavigationDockCollapseState,
    onOpenSheet: () -> Unit,
    onOpenAlertDialog: () -> Unit,
    onOpenCustomDialog: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberGaussianDrawerState()
    val drawerColors = rememberGaussianDrawerColors()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val navigator = LocalSecondaryPageNavigator.current
    val collapseConnection = rememberNavigationDockCollapseConnection(dockCollapseState)
    val currentPage = pagerState.targetPage
    val dockBottomMargin = navigationDockBottomMargin()
    val dockBackdrop = rememberLayerBackdrop()

    val destinations = remember {
        listOf(
            NavigationDockDestination(glyph = Icons.Rounded.Home, label = "首页"),
            NavigationDockDestination(glyph = Icons.Rounded.Widgets, label = "组件"),
            NavigationDockDestination(glyph = Icons.Rounded.ViewAgenda, label = "边缘"),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationDockStartPadding(dockCollapseState)
    ) {
        GaussianDrawerLayout(
            state = drawerState,
            modifier = Modifier.fillMaxSize(),
            colors = drawerColors,
            drawerContent = { bodyModifier, _ ->
                DemoDrawerContent(
                    bodyModifier = bodyModifier,
                    selectedTab = currentPage,
                    darkTheme = darkTheme,
                    liquidGlassEnabled = liquidGlassEnabled,
                    onSelectTab = { index ->
                        coroutineScope.launch {
                            pagerState.scrollToPage(index)
                            drawerState.close()
                        }
                    },
                    onToggleDarkTheme = {
                        onThemeModeChange(if (darkTheme) DemoThemeMode.Light else DemoThemeMode.Dark)
                    },
                    onToggleLiquidGlass = onToggleLiquidGlass,
                    onOpenSheet = {
                        coroutineScope.launch { drawerState.close() }
                        onOpenSheet()
                    },
                    onOpenAlertDialog = {
                        coroutineScope.launch { drawerState.close() }
                        onOpenAlertDialog()
                    },
                    onOpenSidebarPage = {
                        // 与 Whitz 一致：打开二级页面时不关闭侧栏，让共享元素从侧栏行完整展开 / 飞回
                        navigator?.push(DemoRoute.SidebarDetail, DemoOrigin.SIDEBAR_DETAIL)
                    },
                    onClose = { coroutineScope.launch { drawerState.close() } },
                )
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(collapseConnection)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(dockBackdrop)
                        .background(MaterialTheme.colorScheme.background),
                    beyondViewportPageCount = 3,
                    userScrollEnabled = false,
                ) { page ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (page) {
                            0 -> HomeTab(
                                liquidGlassEnabled = liquidGlassEnabled,
                                onToggleLiquidGlass = onToggleLiquidGlass,
                                onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                                onOpenLevelOne = {
                                    navigator?.replace(DemoRoute.LevelOne, DemoOrigin.LEVEL_ONE)
                                },
                                onOpenSheet = onOpenSheet,
                                onOpenAlertDialog = onOpenAlertDialog,
                            )

                            1 -> ComponentsTab(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                liquidGlassEnabled = liquidGlassEnabled,
                                onToggleLiquidGlass = onToggleLiquidGlass,
                                onOpenSheet = onOpenSheet,
                                onOpenAlertDialog = onOpenAlertDialog,
                                onOpenCustomDialog = onOpenCustomDialog,
                                onOpenPeekPage = {
                                    navigator?.replace(DemoRoute.PeekPanel, DemoOrigin.PEEK_PANEL)
                                },
                                onOpenChatPanelPage = {
                                    navigator?.replace(DemoRoute.ChatPanel, DemoOrigin.CHAT_PANEL)
                                },
                                onOpenEmojiPickerPage = {
                                    navigator?.replace(DemoRoute.EmojiPicker, DemoOrigin.EMOJI_PICKER)
                                },
                            )

                            else -> EdgeTab()
                        }
                    }
                }
                CompositionLocalProvider(LocalRootBackdrop provides dockBackdrop) {
                    NavigationDock(
                        destinations = destinations,
                        selectedIndex = currentPage,
                        onSelected = { index ->
                            coroutineScope.launch { pagerState.animateScrollToPage(index) }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                        collapseState = dockCollapseState,
                        leadingAction = NavigationDockLeadingAction(
                            glyph = Icons.Rounded.AutoAwesome,
                            contentDescription = "打开共享图标页面",
                            onClick = {
                                navigator?.replace(DemoRoute.SharedAction, DemoOrigin.LEADING_ACTION)
                            },
                            sharedOrigin = DemoOrigin.LEADING_ACTION,
                        ),
                        bottomMargin = dockBottomMargin,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTab(
    liquidGlassEnabled: Boolean,
    onToggleLiquidGlass: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenLevelOne: () -> Unit,
    onOpenSheet: () -> Unit,
    onOpenAlertDialog: () -> Unit,
) {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
    // 首页内容单独录制为 Backdrop，显式铺设不透明背景色以保证文字在液态玻璃下柔和过渡
    val headerBackdrop = rememberLayerBackdrop()
    val menuState = rememberLiquidGlassActionMenuState()
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(headerBackdrop)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset + 68.dp,
                    bottom = bottomInset + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column {
                        Text(
                            text = "GlesCompose",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "共享 Compose UI 组件库演示",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    SharedCardOriginContainer(
                        origin = DemoOrigin.LEVEL_ONE,
                        shape = RoundedCornerShape(24.dp),
                    ) { titleModifier ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF3F5BF6), Color(0xFF8E5BFF))
                                    )
                                )
                                .pressClickable(onClick = onOpenLevelOne)
                                .padding(20.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = "共享元素与次级页面",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = titleModifier,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "点击卡片，容器与标题一起展开，支持预测性返回",
                                    color = Color.White.copy(alpha = 0.86f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.largeIncreased,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "液态玻璃文字背板测试",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "向上滚动这段高对比度文字，使其经过顶部菜单按钮、右上角展开的呼出菜单以及底部导航坞下方，观察磨砂模糊、折射与前景文字可读性。关闭色散并提升背景采样实底后，不会再出现文字重影与彩边。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                items(6) { index ->
                    SampleCard(
                        title = "示例内容卡片 ${index + 1}",
                        subtitle = "用于滚动并观察导航坞玻璃采样与折叠",
                        colors = when (index % 3) {
                            0 -> listOf(Color(0xFF00BFA5), Color(0xFF00ACC1))
                            1 -> listOf(Color(0xFFFF7043), Color(0xFFFF8A65))
                            else -> listOf(Color(0xFF5E35B1), Color(0xFF7E57C2))
                        },
                    )
                }
            }
        }
        CompositionLocalProvider(LocalPageContentBackdrop provides headerBackdrop) {
            GlassTopBarIconButton(
                onClick = onOpenDrawer,
                size = 46.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp),
            ) {
                Icon(imageVector = Icons.Rounded.Menu, contentDescription = "打开侧栏")
            }
        }

        LiquidGlassActionMenuOverlay(
            items = listOf(
                LiquidGlassActionMenuItem.Action(
                    label = "打开 BottomSheet",
                    onClick = onOpenSheet,
                ),
                LiquidGlassActionMenuItem.Action(
                    label = "打开液态玻璃弹窗",
                    onClick = onOpenAlertDialog,
                ),
                LiquidGlassActionMenuItem.Toggle(
                    label = "液态玻璃",
                    checked = liquidGlassEnabled,
                    onCheckedChange = { if (it != liquidGlassEnabled) onToggleLiquidGlass() },
                ),
                LiquidGlassActionMenuItem.Action(
                    label = "进入二级页面",
                    onClick = onOpenLevelOne,
                ),
            ),
            backdrop = headerBackdrop,
            state = menuState,
            topPadding = topInset + 8.dp,
            endPadding = 12.dp,
        ) { state ->
            IconButton(
                shapes = IconButtonDefaults.shapes(),
                onClick = {
                    if (!isRefreshing) {
                        isRefreshing = true
                        scope.launch {
                            delay(1200)
                            isRefreshing = false
                        }
                    }
                },
                enabled = !isRefreshing && !state.expanded,
                modifier = Modifier.size(48.dp),
            ) {
                if (isRefreshing) {
                    LoadingIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "刷新")
                }
            }
            IconButton(
                shapes = IconButtonDefaults.shapes(),
                onClick = { state.expand() },
                interactionSource = state.triggerInteractionSource,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "更多选项")
            }
        }
    }
}

@Composable
private fun ComponentsTab(
    themeMode: DemoThemeMode,
    onThemeModeChange: (DemoThemeMode) -> Unit,
    liquidGlassEnabled: Boolean,
    onToggleLiquidGlass: () -> Unit,
    onOpenSheet: () -> Unit,
    onOpenAlertDialog: () -> Unit,
    onOpenCustomDialog: () -> Unit,
    onOpenPeekPage: () -> Unit,
    onOpenChatPanelPage: () -> Unit,
    onOpenEmojiPickerPage: () -> Unit,
) {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
    val solidBackdrop = rememberSolidColorBackdrop(MaterialTheme.colorScheme.background)
    var sheetSample by rememberSaveable { mutableStateOf<String?>(null) }
    sheetSample?.let { sample ->
        val tall = sample == "贴顶"
        val short = sample == "短面板"
        FloatingBottomSheet(
            onDismissRequest = { sheetSample = null },
            sheetState = rememberFloatingBottomSheetState(skipPartiallyExpanded = tall),
            properties = FloatingBottomSheetProperties(immersiveContent = !short),
            dragHandle = if (short) null else ({ FloatingBottomSheetDefaults.DragHandle() }),
        ) {
            if (short) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("从顶部空白处上拉", style = MaterialTheme.typography.titleLarge)
                    Text("此面板隐藏了手柄。向上拖动顶部，观察背景、底边和两侧间距的变化。")
                }
            } else {
                val bottomClearance = LocalBottomContentInset.current
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp,
                            top = handleTopInset + 12.dp,
                            bottom = bottomClearance + 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Text(
                                if (tall) "已完全展开" else "上拉手柄完全展开",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        items(30) { index ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("第 ${index + 1} 项 · 在这里滑动列表", Modifier.padding(18.dp))
                            }
                        }
                    }
                    if (tall) {
                        val sheetColor = FloatingBottomSheetDefaults.containerColor
                        TopEdgeFeather(
                            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(handleTopInset + 12.dp),
                            color = sheetColor, maxAlpha = 0.70f,
                        )
                        BottomEdgeFeather(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomClearance + 16.dp),
                            color = sheetColor, maxAlpha = 0.60f,
                        )
                    }
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + 24.dp,
                bottom = bottomInset + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "组件",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("短面板", "可滚动", "贴顶").forEach { sample ->
                        FilledTonalButton(
                            onClick = { sheetSample = sample },
                            modifier = Modifier.weight(1f),
                        ) { Text(sample) }
                    }
                }
            }
            item {
                Button(
                    onClick = onOpenSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开悬浮 BottomSheet")
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenAlertDialog,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Rounded.ChatBubbleOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("确认弹窗")
                    }
                    OutlinedButton(
                        onClick = onOpenCustomDialog,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("自定义弹窗")
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "主题模式",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "按住并慢慢拖动，观察文字经过透镜边缘时的折射。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        var sampleChecked by rememberSaveable { mutableStateOf(true) }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("按住开关查看轨道折射")
                            LiquidGlassSwitch(checked = sampleChecked, onCheckedChange = { sampleChecked = it })
                        }
                        CompositionLocalProvider(LocalPageContentBackdrop provides solidBackdrop) {
                            LiquidGlassSegmentedControl(
                                options = DemoThemeMode.entries.map { it to it.label },
                                selected = themeMode,
                                onSelect = onThemeModeChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
            item {
                var demoSliderValue by rememberSaveable { mutableFloatStateOf(1.0f) }
                var demoDiscreteValue by rememberSaveable { mutableFloatStateOf(2f) }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "液态玻璃滑块",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(demoSliderValue * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = "按住并拖动滑块，胶囊会扩大并实时折射下方轨道分界线，支持越界回弹",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LiquidGlassSlider(
                            value = demoSliderValue,
                            onValueChange = { demoSliderValue = it },
                            valueRange = 0.75f..1.5f,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "步进刻度示例",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${demoDiscreteValue.roundToInt()} / 4",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LiquidGlassSlider(
                            value = demoDiscreteValue,
                            onValueChange = { demoDiscreteValue = it },
                            valueRange = 0f..4f,
                            steps = 3,
                        )
                    }
                }
            }
            item {
                ToggleRow(
                    title = "液态玻璃",
                    subtitle = "关闭后所有玻璃表面回退为不透明纯色",
                    checked = liquidGlassEnabled,
                    onCheckedChange = { onToggleLiquidGlass() },
                )
            }
            item {
                Text(
                    text = "独立演示页",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item {
                DemoPageEntryCard(
                    origin = DemoOrigin.CHAT_PANEL,
                    title = "聊天面板",
                    subtitle = "点击头像昵称展开，上滑钉顶，下滑恢复与预测性返回",
                    colors = listOf(Color(0xFF4F46E5), Color(0xFF9333EA)),
                    onClick = onOpenChatPanelPage,
                )
            }
            item {
                DemoPageEntryCard(
                    origin = DemoOrigin.PEEK_PANEL,
                    title = "常驻 Peek 面板",
                    subtitle = "折叠缩入底边，上拉展开为四边悬浮玻璃卡片",
                    colors = listOf(Color(0xFF00897B), Color(0xFF26C6DA)),
                    onClick = onOpenPeekPage,
                )
            }
            item {
                DemoPageEntryCard(
                    origin = DemoOrigin.EMOJI_PICKER,
                    title = "Emoji 选择器",
                    subtitle = "透明 Unicode 表情网格，支持分类与最近使用",
                    colors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444)),
                    onClick = onOpenEmojiPickerPage,
                )
            }
            items(4) { index ->
                SampleCard(
                    title = "组件展示 ${index + 1}",
                    subtitle = "滚动内容供底栏玻璃实时采样",
                    colors = when (index % 2) {
                        0 -> listOf(Color(0xFF3949AB), Color(0xFF5C6BC0))
                        else -> listOf(Color(0xFFFFA726), Color(0xFFFFCA28))
                    },
                )
            }
        }
    }
}

@Composable
private fun DemoPageEntryCard(
    origin: SecondarySharedOrigin,
    title: String,
    subtitle: String,
    colors: List<Color>,
    onClick: () -> Unit,
) {
    SharedCardOriginContainer(
        origin = origin,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) { titleModifier ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(colors))
                .pressClickable(onClick = onClick)
                .padding(18.dp),
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = titleModifier,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EdgeTab() {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
    var topFeatherEnabled by rememberSaveable { mutableStateOf(true) }
    var bottomFeatherEnabled by rememberSaveable { mutableStateOf(true) }
    val cardColors = listOf(
        listOf(Color(0xFF26A69A), Color(0xFF4DB6AC)),
        listOf(Color(0xFFEF5350), Color(0xFFE57373)),
        listOf(Color(0xFFAB47BC), Color(0xFFBA68C8)),
    )
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + 88.dp,
                bottom = bottomInset + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "边缘羽化",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "分别开关顶部与底部羽化，滚动列表观察调试效果",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                ToggleRow(
                    title = "顶部羽化",
                    subtitle = "滚动时内容在顶部余弦羽化区自然消失",
                    checked = topFeatherEnabled,
                    onCheckedChange = { topFeatherEnabled = it },
                )
            }
            item {
                ToggleRow(
                    title = "底部羽化",
                    subtitle = "底部内容向导航坞方向余弦渐隐",
                    checked = bottomFeatherEnabled,
                    onCheckedChange = { bottomFeatherEnabled = it },
                )
            }
            items(30) { index ->
                SampleCard(
                    title = "长列表项目 ${index + 1}",
                    subtitle = "滚动时观察顶部与底部羽化遮罩",
                    colors = cardColors[index % cardColors.size],
                )
            }
        }
        if (topFeatherEnabled) {
            TopEdgeFeather(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topInset + 88.dp)
            )
        }
        if (bottomFeatherEnabled) {
            BottomEdgeFeather(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(110.dp)
            )
        }
    }
}

@Composable
private fun DemoDrawerContent(
    bodyModifier: Modifier,
    selectedTab: Int,
    darkTheme: Boolean,
    liquidGlassEnabled: Boolean,
    onSelectTab: (Int) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleLiquidGlass: () -> Unit,
    onOpenSheet: () -> Unit,
    onOpenAlertDialog: () -> Unit,
    onOpenSidebarPage: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(bodyModifier),
            ) {
                // 品牌头（透明背景直接叠在渐进高斯模糊之上）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_gles_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "GlesCompose",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onClose,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭侧栏",
                            tint = colors.outline,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    DrawerSectionLabel("快捷入口")
                    SharedCardOriginContainer(
                        origin = DemoOrigin.SIDEBAR_DETAIL,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { titleModifier ->
                        DrawerActionRow(
                            icon = Icons.Rounded.Star,
                            label = "二级页面",
                            titleModifier = titleModifier,
                            onClick = onOpenSidebarPage,
                        )
                    }
                    DrawerActionRow(
                        icon = Icons.Rounded.Layers,
                        label = "打开 BottomSheet",
                        onClick = onOpenSheet,
                    )
                    DrawerActionRow(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "打开液态玻璃弹窗",
                        onClick = onOpenAlertDialog,
                    )

                    Spacer(Modifier.height(8.dp))
                    DrawerSectionLabel("一级页面")
                    val tabs = listOf(
                        Triple(0, "首页", Icons.Rounded.Home),
                        Triple(1, "组件", Icons.Rounded.Widgets),
                        Triple(2, "边缘", Icons.Rounded.ViewAgenda),
                    )
                    tabs.forEach { (index, label, icon) ->
                        DrawerActionRow(
                            icon = icon,
                            label = label,
                            selected = index == selectedTab,
                            onClick = { onSelectTab(index) },
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    DrawerSectionLabel("组件开关")
                    DrawerSwitchRow(
                        title = "液态玻璃",
                        checked = liquidGlassEnabled,
                        onCheckedChange = { onToggleLiquidGlass() },
                    )
                    DrawerSwitchRow(
                        title = "深色模式",
                        checked = darkTheme,
                        onCheckedChange = { onToggleDarkTheme() },
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
    )
}

@Composable
private fun DrawerActionRow(
    icon: ImageVector,
    label: String,
    titleModifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.surfaceContainerHigh else Color.Transparent)
            .pressClickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            modifier = titleModifier,
        )
    }
}

@Composable
private fun DrawerSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        LiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DemoSecondaryPage(
    destination: SecondaryPageDestination,
    onOpenSheet: () -> Unit,
    onOpenAlertDialog: () -> Unit,
) {
    val navigator = LocalSecondaryPageNavigator.current ?: return
    when (destination.route) {
        DemoRoute.LevelOne -> LevelOnePage(
            onBack = { navigator.pop() },
            onOpenLevelTwo = { navigator.push(DemoRoute.LevelTwo, DemoOrigin.LEVEL_TWO) },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.LevelTwo -> LevelTwoPage(
            onBack = { navigator.pop() },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.SharedAction -> SharedActionPage(
            onBack = { navigator.pop() },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.SidebarDetail -> SidebarDetailPage(
            onBack = { navigator.pop() },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.PeekPanel -> PeekPanelPage(
            onBack = { navigator.pop() },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.ChatPanel -> ChatPanelPage(
            onBack = { navigator.pop() },
            onOpenSheet = onOpenSheet,
        )

        DemoRoute.EmojiPicker -> EmojiPickerPage(
            onBack = { navigator.pop() },
            onOpenAlertDialog = onOpenAlertDialog,
        )

        else -> Unit
    }
}

@Composable
private fun LevelOnePage(
    onBack: () -> Unit,
    onOpenLevelTwo: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    PageBackdropBox(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            FixedPageTopBar(
                title = "二级页面",
                onBack = onBack,
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = pageTopBarTopPadding(),
                bottom = LocalBottomContentInset.current + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SampleCard(
                    title = "二级页面内容",
                    subtitle = "固定顶栏 + 内容层 Backdrop 采样 + 共享标题",
                    colors = listOf(Color(0xFF3F5BF6), Color(0xFF5E8BFF)),
                )
            }
            item {
                SharedCardOriginContainer(
                    origin = DemoOrigin.LEVEL_TWO,
                    shape = RoundedCornerShape(20.dp),
                ) { titleModifier ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF00BFA5), Color(0xFF00ACC1))
                                )
                            )
                            .pressClickable(onClick = onOpenLevelTwo)
                            .padding(18.dp)
                    ) {
                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = "进入三级页面",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = titleModifier,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "折叠顶栏 + 余弦遮罩 + 滚动感知返回键",
                                color = Color.White.copy(alpha = 0.86f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            items(5) { index ->
                SampleCard(
                    title = "二级页列表 ${index + 1}",
                    subtitle = "父页面在压栈期间常驻，返回后滚动位置不丢",
                    colors = listOf(Color(0xFFEF6C00), Color(0xFFFFA726)),
                )
            }
            item {
                Button(
                    onClick = onOpenSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("在当前页打开 BottomSheet")
                }
            }
        }
    }
}

@Composable
private fun LevelTwoPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val bottomInset = LocalBottomContentInset.current
    CollapsibleTopBar(
        title = "折叠顶栏页面",
        onBack = onBack,
        modifier = Modifier.fillMaxSize(),
    ) { contentTopPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentTopPadding + 12.dp,
                bottom = bottomInset + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "向上滚动页面，顶栏标题会从 28sp 折叠到 19sp，返回键会出现圆底与细描边。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Button(
                    onClick = onOpenSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开 BottomSheet")
                }
            }
            items(20) { index ->
                SampleCard(
                    title = "三级页列表 ${index + 1}",
                    subtitle = "长列表验证折叠顶栏与内部羽化区",
                    colors = listOf(Color(0xFF3949AB), Color(0xFF5C6BC0)),
                )
            }
        }
    }
}

@Composable
private fun SidebarDetailPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    PageBackdropBox(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            FixedPageTopBar(
                title = "侧栏二级页面",
                onBack = onBack,
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = pageTopBarTopPadding(),
                bottom = LocalBottomContentInset.current + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SampleCard(
                    title = "从侧栏展开的二级页面",
                    subtitle = "侧栏保持展开，容器与标题共享元素展开 / 飞回",
                    colors = listOf(Color(0xFF7E57C2), Color(0xFFAB47BC)),
                )
            }
            item {
                Button(
                    onClick = onOpenSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("在当前页打开 BottomSheet")
                }
            }
            items(6) { index ->
                SampleCard(
                    title = "侧栏二级页列表 ${index + 1}",
                    subtitle = "返回时共享元素飞回侧栏入口行，侧栏仍保持展开",
                    colors = listOf(Color(0xFF26A69A), Color(0xFF4DB6AC)),
                )
            }
        }
    }
}

@Composable
private fun SharedActionPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    // 单独录制页面内容给 PeekableFloatingBottomSheet 采样，避免因位于 SecondaryPageHost 内而取不到 rootBackdrop。
    val peekBackdrop = rememberLayerBackdrop()
    var showPeek by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        PageBackdropBox(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                FixedPageTopBar(
                    title = "共享图标页面",
                    onBack = onBack,
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(peekBackdrop)
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(
                        top = pageTopBarTopPadding(),
                        bottom = LocalBottomContentInset.current + 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "scaleOriginContent = false",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "由导航坞圆形图标入口打开：共享边界照常展开 / 收飞，但源图标始终保持 1.0x 原尺寸，不会拉伸成整屏巨图。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = onOpenSheet,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开 FloatingBottomSheet")
                }
                FilledTonalButton(
                    onClick = { showPeek = !showPeek },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (showPeek) "收起 Peekable BottomSheet" else "打开 Peekable BottomSheet")
                }
            }
        }
        if (showPeek) {
            PeekableFloatingBottomSheet(
                visible = true,
                peekContentHeight = 88.dp,
                backdrop = peekBackdrop,
                header = { isExpanded, toggle ->
                    PeekDemoHeader(
                        isExpanded = isExpanded,
                        toggle = toggle,
                        title = "Peekable BottomSheet",
                    )
                },
                content = { fraction ->
                    PeekDemoContent(
                        expandFraction = fraction,
                        onOpenSheet = onOpenSheet,
                    )
                },
            )
        }
    }
}

@Composable
private fun PeekPanelPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val bottomInset = LocalBottomContentInset.current
    // 单独录制滚动列表供 Peek 玻璃卡片实时采样；Peek 面板置于 PageBackdropBox 外避免自引用循环。
    val peekBackdrop = rememberLayerBackdrop()
    Box(modifier = Modifier.fillMaxSize()) {
        PageBackdropBox(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                FixedPageTopBar(
                    title = "常驻 Peek 面板",
                    onBack = onBack,
                )
            },
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(peekBackdrop)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = pageTopBarTopPadding(),
                    bottom = bottomInset + 180.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    SampleCard(
                        title = "常驻 Peek 面板演示页",
                        subtitle = "折叠态仅露出顶部把手与标题区，上拉展开为四边悬浮玻璃卡片",
                        colors = listOf(Color(0xFF00897B), Color(0xFF26C6DA)),
                    )
                }
                items(8) { index ->
                    SampleCard(
                        title = "背景滚动内容 ${index + 1}",
                        subtitle = "供 Peek 玻璃卡片实时采样下方页面",
                        colors = listOf(Color(0xFF5E35B1), Color(0xFF7E57C2)),
                    )
                }
            }
        }
        PeekableFloatingBottomSheet(
            visible = true,
            peekContentHeight = 88.dp,
            backdrop = peekBackdrop,
            header = { isExpanded, toggle ->
                PeekDemoHeader(
                    isExpanded = isExpanded,
                    toggle = toggle,
                    title = "常驻 Peek 面板",
                )
            },
            content = { fraction ->
                PeekDemoContent(
                    expandFraction = fraction,
                    onOpenSheet = onOpenSheet,
                )
            },
        )
    }
}

@Composable
private fun ChatPanelPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val sharedScope = LocalSharedTransitionScope.current ?: return
    val bottomInset = LocalBottomContentInset.current
    val scheme = MaterialTheme.colorScheme
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    val motion = rememberChatPanelMotion(open = panelOpen, onDismiss = { panelOpen = false })
    val chatBackdrop = rememberLayerBackdrop()

    val avatar: @Composable (Modifier) -> Unit = { modifier ->
        Image(
            painter = painterResource(R.drawable.ic_gles_logo),
            contentDescription = "GlesCompose",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 顶栏与页面内容一起进入 backdrop，展开头像时整页（含顶栏）都会景深缩放与模糊。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .chatPanelBackdrop(motion),
        ) {
            PageBackdropBox(
                contentBackdrop = chatBackdrop,
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    Box(modifier = Modifier.fillMaxSize()) {
                        FixedPageTopBar(
                            title = "聊天面板",
                            onBack = onBack,
                        )
                        // 头部放在内容录制层外，液态玻璃昵称可安全采样下方滚动内容。
                        ChatProfileHeader(
                            motion = motion,
                            sharedTransitionScope = sharedScope,
                            title = "GlesCompose",
                            onOpen = { panelOpen = true },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = pageTopBarTopPadding()),
                            avatar = avatar,
                        )
                    }
                },
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = pageTopBarTopPadding(extra = 118.dp),
                        bottom = bottomInset + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "点击上方的头像或昵称",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "头像与昵称会共享展开到面板顶栏：上滑钉顶为全屏页面，下滑恢复大头像，继续下拉或系统返回可收起面板。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = onOpenSheet,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("打开悬浮 BottomSheet")
                        }
                    }
                    items(20) { index ->
                        NeutralDemoItem(index)
                    }
                }
            }
        }
        motion.transition.AnimatedVisibility(
            visible = { it },
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            modifier = Modifier.fillMaxSize(),
        ) {
            ChatPanelOverlay(
                motion = motion,
                sharedTransitionScope = sharedScope,
                title = "GlesCompose",
                avatar = avatar,
                onDismiss = { panelOpen = false },
                backgroundBackdrop = chatBackdrop,
            ) {
                NeutralDemoList(bottomPadding = bottomInset)
            }
        }
    }
}

@Composable
private fun EmojiPickerPage(
    onBack: () -> Unit,
    onOpenAlertDialog: () -> Unit,
) {
    var selectedEmoji by rememberSaveable { mutableStateOf("✨") }
    var recentEmojis by rememberSaveable { mutableStateOf("✨😀🚀🎨💎") }
    val bottomInset = LocalBottomContentInset.current

    PageBackdropBox(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            FixedPageTopBar(
                title = "Emoji 选择器",
                onBack = onBack,
                actions = {
                    GlassTopBarIconButton(onClick = onOpenAlertDialog, size = 44.dp) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "打开液态玻璃弹窗",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = pageTopBarTopPadding()),
        ) {
            Surface(
                shape = MaterialTheme.shapes.largeIncreased,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = selectedEmoji, fontSize = 36.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "当前选中 Emoji",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "最近：$recentEmojis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenAlertDialog,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("弹窗")
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            EmojiPicker(
                onEmojiSelected = { emoji ->
                    selectedEmoji = emoji
                    if (!recentEmojis.startsWith(emoji)) {
                        recentEmojis = (emoji + recentEmojis.replace(emoji, "")).take(12)
                    }
                },
                bottomContentPadding = bottomInset + 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun NeutralDemoList(bottomPadding: Dp) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(30) { index ->
            NeutralDemoItem(index)
        }
    }
}

@Composable
private fun NeutralDemoItem(index: Int) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "列表内容 ${index + 1}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "中性占位内容，用于验证面板滚动、头部折叠与返回手势。",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PeekDemoHeader(
    isExpanded: Boolean,
    toggle: () -> Unit,
    title: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = toggle)
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isExpanded) "点击或下滑收起" else "上拉展开玻璃卡片",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
            contentDescription = if (isExpanded) "收起" else "展开",
        )
    }
}

@Composable
private fun PeekDemoContent(
    expandFraction: Float,
    onOpenSheet: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "展开进度 ${(expandFraction * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        SheetGlassSurface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "常驻液态玻璃卡片",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "内部始终保持完整展开高度布局，仅通过 translationY 缩入底边。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onOpenSheet,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("打开悬浮 BottomSheet")
        }
        Text(
            text = "折叠态直接缩入屏幕底边，仅露出顶部把手与标题区；展开后过渡为四边悬浮的玻璃卡片，支持拖拽与嵌套滚动。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private enum class DemoSheetPage {
    Main,
    Options,
    Controls,
    Cards,
}

private data class DemoOptionItem(
    val id: String?,
    val title: String,
    val subtitle: String,
)

private val DemoOptions = listOf(
    DemoOptionItem(null, "默认选项", "系统默认配置"),
    DemoOptionItem("option-1", "选项一", "示例说明文本 A"),
    DemoOptionItem("option-2", "选项二", "示例说明文本 B"),
    DemoOptionItem("option-3", "选项三", "示例说明文本 C"),
    DemoOptionItem("option-4", "选项四", "示例说明文本 D"),
)

@Composable
private fun FloatingBottomSheetScope.DemoSheetContent(
    sheetState: FloatingBottomSheetState,
) {
    val coroutineScope = rememberCoroutineScope()
    val metrics = sheetMetrics
    val glassColor = MaterialTheme.colorScheme.surfaceContainerLow
    var currentPage by remember { mutableStateOf(DemoSheetPage.Main) }
    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    val selectedOption = DemoOptions.firstOrNull { it.id == selectedOptionId } ?: DemoOptions.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = handleTopInset),
    ) {
        FloatingSheetSubPageHost(
            page = currentPage,
            rootPage = DemoSheetPage.Main,
            onBack = { currentPage = DemoSheetPage.Main },
        ) { page ->
            when (page) {
                DemoSheetPage.Main -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FloatingSheetMenuRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            title = "选项切换：${selectedOption.title}",
                            subtitle = selectedOption.subtitle,
                            highlighted = selectedOptionId != null,
                            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Top),
                            onClick = { currentPage = DemoSheetPage.Options },
                        )
                        FloatingSheetMenuRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            title = "状态与高度控制",
                            subtitle = "expand / partial / hide / dismiss",
                            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Middle),
                            onClick = { currentPage = DemoSheetPage.Controls },
                        )
                        FloatingSheetMenuRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            title = "同心圆角卡片列表",
                            subtitle = "查看不同高度二级页的平滑切换与预测性返回",
                            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Bottom),
                            onClick = { currentPage = DemoSheetPage.Cards },
                        )
                    }
                }

                DemoSheetPage.Options -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FloatingSheetSubPageHeader(
                            title = "选择选项",
                            onBack = { currentPage = DemoSheetPage.Main },
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "${DemoOptions.size} 项",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            },
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(DemoOptions.size) { index ->
                                val option = DemoOptions[index]
                                val isSelected = option.id == selectedOptionId
                                val position = when (index) {
                                    0 -> FloatingSheetSectionPosition.Top
                                    DemoOptions.lastIndex -> FloatingSheetSectionPosition.Bottom
                                    else -> FloatingSheetSectionPosition.Middle
                                }
                                FloatingSheetMenuRow(
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    title = option.title,
                                    subtitle = option.subtitle,
                                    highlighted = isSelected,
                                    showArrow = false,
                                    shape = metrics.concentricCardShape(position),
                                    onClick = {
                                        selectedOptionId = option.id
                                        currentPage = DemoSheetPage.Main
                                    },
                                )
                            }
                        }
                    }
                }

                DemoSheetPage.Controls -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FloatingSheetSubPageHeader(
                            title = "状态控制",
                            onBack = { currentPage = DemoSheetPage.Main },
                        )
                        SheetGlassSurface(
                            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Full),
                            color = glassColor,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "通过 M3E ButtonGroup 切换悬浮面板停靠状态：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                // material3 1.5.0 的 ButtonGroupMeasurePolicy 在 minWidth == maxWidth（如 fillMaxWidth）时
                                // 会触发 constraints.copy(maxWidth = remaining) 崩溃，使用无固定 minWidth 的约束测量。
                                ButtonGroup(
                                    overflowIndicator = { menuState ->
                                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                                    },
                                ) {
                                    clickableItem(
                                        onClick = { coroutineScope.launch { sheetState.expand() } },
                                        label = "expand",
                                    )
                                    clickableItem(
                                        onClick = { coroutineScope.launch { sheetState.partialExpand() } },
                                        label = "partial",
                                    )
                                    clickableItem(
                                        onClick = { coroutineScope.launch { sheetState.hide() } },
                                        label = "hide",
                                    )
                                    clickableItem(
                                        onClick = { dismiss() },
                                        label = "dismiss",
                                    )
                                }
                            }
                        }
                    }
                }

                DemoSheetPage.Cards -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FloatingSheetSubPageHeader(
                            title = "同心圆角卡片",
                            onBack = { currentPage = DemoSheetPage.Main },
                        )
                        repeat(4) { index ->
                            val position = when (index) {
                                0 -> FloatingSheetSectionPosition.Top
                                3 -> FloatingSheetSectionPosition.Bottom
                                else -> FloatingSheetSectionPosition.Middle
                            }
                            SheetGlassSurface(
                                shape = metrics.concentricCardShape(position),
                                color = glassColor,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "同心圆角卡片 ${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "右滑或系统返回可跟手预测性退回上一级菜单",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SampleCard(
    title: String,
    subtitle: String,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(colors))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

