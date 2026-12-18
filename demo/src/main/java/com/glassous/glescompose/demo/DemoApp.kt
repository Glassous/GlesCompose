package com.glassous.glescompose.demo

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import com.glassous.glescompose.dock.NavigationDock
import com.glassous.glescompose.dock.NavigationDockCollapseState
import com.glassous.glescompose.dock.NavigationDockDestination
import com.glassous.glescompose.dock.NavigationDockLeadingAction
import com.glassous.glescompose.dock.OneHandedActionButton
import com.glassous.glescompose.dock.OneHandedActionDock
import com.glassous.glescompose.dock.OneHandedBackDock
import com.glassous.glescompose.dock.OneHandedConfig
import com.glassous.glescompose.dock.LocalOneHandedConfig
import com.glassous.glescompose.dock.OneHandedSide
import com.glassous.glescompose.dock.navigationDockBottomMargin
import com.glassous.glescompose.dock.navigationDockInset
import com.glassous.glescompose.dock.navigationDockStartPadding
import com.glassous.glescompose.dock.rememberNavigationDockCollapseConnection
import com.glassous.glescompose.dock.rememberNavigationDockCollapseState
import com.glassous.glescompose.drawer.GaussianDrawerLayout
import com.glassous.glescompose.drawer.rememberGaussianDrawerColors
import com.glassous.glescompose.drawer.rememberGaussianDrawerState
import com.glassous.glescompose.glass.LocalLiquidGlassEnabled
import com.glassous.glescompose.glass.LocalRootBackdrop
import com.glassous.glescompose.glass.SheetGlassSurface
import com.glassous.glescompose.layout.LocalBottomContentInset
import com.glassous.glescompose.layout.LocalTopContentInset
import com.glassous.glescompose.motion.pressClickable
import com.glassous.glescompose.navigation.LocalSecondaryPageNavigator
import com.glassous.glescompose.navigation.SecondaryPageDestination
import com.glassous.glescompose.navigation.SecondaryPageHost
import com.glassous.glescompose.navigation.SecondarySharedOrigin
import com.glassous.glescompose.navigation.SharedCardOriginContainer
import com.glassous.glescompose.navigation.rememberSecondaryPageHostState
import com.glassous.glescompose.sheet.FloatingBottomSheet
import com.glassous.glescompose.sheet.FloatingBottomSheetHost
import com.glassous.glescompose.sheet.LocalFloatingBottomSheetHost
import com.glassous.glescompose.sheet.FloatingBottomSheetScope
import com.glassous.glescompose.sheet.FloatingBottomSheetState
import com.glassous.glescompose.sheet.FloatingSheetSectionPosition
import com.glassous.glescompose.sheet.PeekableFloatingBottomSheet
import com.glassous.glescompose.sheet.rememberFloatingBottomSheetHostState
import com.glassous.glescompose.sheet.rememberFloatingBottomSheetState
import com.glassous.glescompose.topbar.BottomEdgeFeather
import com.glassous.glescompose.topbar.CollapsibleTopBar
import com.glassous.glescompose.topbar.FixedPageTopBar
import com.glassous.glescompose.topbar.PageBackdropBox
import com.glassous.glescompose.topbar.TopEdgeFeather
import com.glassous.glescompose.topbar.pageTopBarTopPadding
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** 演示路由。 */
private sealed interface DemoRoute {
    data object LevelOne : DemoRoute
    data object LevelTwo : DemoRoute
    data object SharedAction : DemoRoute
}

@Composable
fun DemoApp(
    darkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
) {
    val hostState = rememberFloatingBottomSheetHostState()
    val secondaryHostState = rememberSecondaryPageHostState(maxDepth = 4)
    val dockCollapseState = rememberNavigationDockCollapseState()
    var liquidGlassEnabled by rememberSaveable { mutableStateOf(true) }
    var oneHandedConfig by remember { mutableStateOf(OneHandedConfig()) }
    var showStandardSheet by remember { mutableStateOf(false) }
    val sheetState = rememberFloatingBottomSheetState()
    val rootBackdrop = rememberLayerBackdrop()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = navigationDockInset()

    CompositionLocalProvider(
        LocalLiquidGlassEnabled provides liquidGlassEnabled,
        LocalOneHandedConfig provides oneHandedConfig,
        LocalFloatingBottomSheetHost provides hostState,
        LocalTopContentInset provides statusTop,
        LocalBottomContentInset provides bottomInset,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 根内容录制到 rootBackdrop，供导航坞、BottomSheet 与单手坞采样
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(rootBackdrop)
                ) {
                    SecondaryPageHost(
                        state = secondaryHostState,
                        modifier = Modifier.fillMaxSize(),
                        main = {
                            MainScreen(
                                darkTheme = darkTheme,
                                onToggleDarkTheme = onToggleDarkTheme,
                                liquidGlassEnabled = liquidGlassEnabled,
                                onToggleLiquidGlass = { liquidGlassEnabled = !liquidGlassEnabled },
                                oneHandedConfig = oneHandedConfig,
                                onOneHandedConfigChange = { oneHandedConfig = it },
                                dockCollapseState = dockCollapseState,
                                onOpenSheet = { showStandardSheet = true },
                                suppressPeek = showStandardSheet,
                            )
                        }
                    ) { destination ->
                        DemoSecondaryPage(
                            destination = destination,
                            onOpenSheet = { showStandardSheet = true },
                        )
                    }
                }

                CompositionLocalProvider(LocalRootBackdrop provides rootBackdrop) {
                    FloatingBottomSheetHost(
                        hostState = hostState,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (showStandardSheet) {
                    FloatingBottomSheet(
                        onDismissRequest = { showStandardSheet = false },
                        sheetState = sheetState,
                    ) {
                        DemoSheetContent(sheetState = sheetState)
                    }
                }
            }
        }
    }
}

@Composable
private fun MainScreen(
    darkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    liquidGlassEnabled: Boolean,
    onToggleLiquidGlass: () -> Unit,
    oneHandedConfig: OneHandedConfig,
    onOneHandedConfigChange: (OneHandedConfig) -> Unit,
    dockCollapseState: NavigationDockCollapseState,
    onOpenSheet: () -> Unit,
    suppressPeek: Boolean = false,
) {
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberGaussianDrawerState()
    val drawerColors = rememberGaussianDrawerColors()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val navigator = LocalSecondaryPageNavigator.current
    val collapseConnection = rememberNavigationDockCollapseConnection(dockCollapseState)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val peekContentHeight = 88.dp
    var peekVisible by remember { mutableStateOf(true) }

    val currentPage = pagerState.currentPage
    val showPeek = currentPage == 0 && peekVisible && !suppressPeek
    val dockBottomMargin = navigationDockBottomMargin() +
        if (showPeek) peekContentHeight + navBarBottom else 0.dp

    val destinations = remember {
        listOf(
            NavigationDockDestination(glyph = Icons.Rounded.Home, label = "首页"),
            NavigationDockDestination(glyph = Icons.Rounded.Widgets, label = "组件"),
            NavigationDockDestination(glyph = Icons.Rounded.ViewAgenda, label = "顶栏"),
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
            drawerContent = { bodyModifier, footerModifier ->
                DemoDrawerContent(
                    bodyModifier = bodyModifier,
                    footerModifier = footerModifier,
                    selectedTab = currentPage,
                    darkTheme = darkTheme,
                    liquidGlassEnabled = liquidGlassEnabled,
                    oneHandedConfig = oneHandedConfig,
                    onSelectTab = { index ->
                        coroutineScope.launch {
                            pagerState.scrollToPage(index)
                            drawerState.close()
                        }
                    },
                    onToggleDarkTheme = onToggleDarkTheme,
                    onToggleLiquidGlass = onToggleLiquidGlass,
                    onOneHandedConfigChange = onOneHandedConfigChange,
                    onOpenSheet = {
                        coroutineScope.launch { drawerState.close() }
                        onOpenSheet()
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
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 3,
                    userScrollEnabled = false,
                ) { page ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (page) {
                            0 -> HomeTab(
                                onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                                onOpenLevelOne = {
                                    navigator?.replace(DemoRoute.LevelOne, DemoOrigin.LEVEL_ONE)
                                },
                            )

                            1 -> ComponentsTab(
                                darkTheme = darkTheme,
                                onToggleDarkTheme = onToggleDarkTheme,
                                liquidGlassEnabled = liquidGlassEnabled,
                                onToggleLiquidGlass = onToggleLiquidGlass,
                                oneHandedConfig = oneHandedConfig,
                                onOneHandedConfigChange = onOneHandedConfigChange,
                                onOpenSheet = onOpenSheet,
                            )

                            else -> TopBarTab()
                        }
                    }
                }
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
                if (showPeek) {
                    PeekableFloatingBottomSheet(
                        visible = true,
                        peekContentHeight = peekContentHeight,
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
        }
    }
}

@Composable
private fun HomeTab(
    onOpenDrawer: () -> Unit,
    onOpenLevelOne: () -> Unit,
) {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
    Box(modifier = Modifier.fillMaxSize()) {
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
        FilledTonalIconButton(
            onClick = onOpenDrawer,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 12.dp, top = 8.dp),
        ) {
            Icon(imageVector = Icons.Rounded.Menu, contentDescription = "打开侧栏")
        }
        BottomEdgeFeather(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
        )
    }
}

@Composable
private fun ComponentsTab(
    darkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    liquidGlassEnabled: Boolean,
    onToggleLiquidGlass: () -> Unit,
    oneHandedConfig: OneHandedConfig,
    onOneHandedConfigChange: (OneHandedConfig) -> Unit,
    onOpenSheet: () -> Unit,
) {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
    val rootBackdrop = LocalRootBackdrop.current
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
                Button(
                    onClick = onOpenSheet,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开悬浮 BottomSheet")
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
                ToggleRow(
                    title = "深色模式",
                    subtitle = "切换亮 / 暗配色方案",
                    checked = darkTheme,
                    onCheckedChange = { onToggleDarkTheme() },
                )
            }
            item {
                ToggleRow(
                    title = "单手模式",
                    subtitle = "在页面底部侧边显示单手动作坞",
                    checked = oneHandedConfig.enabled,
                    onCheckedChange = {
                        onOneHandedConfigChange(oneHandedConfig.copy(enabled = it))
                    },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        OneHandedSide.LEFT to "左侧",
                        OneHandedSide.RIGHT to "右侧",
                    ).forEach { (side, label) ->
                        FilterChip(
                            selected = oneHandedConfig.side == side,
                            onClick = {
                                onOneHandedConfigChange(oneHandedConfig.copy(side = side))
                            },
                            label = { Text(label) },
                        )
                    }
                }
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

        OneHandedActionDock(
            visible = oneHandedConfig.enabled,
            side = oneHandedConfig.side,
        ) {
            OneHandedActionButton(
                onClick = onOpenSheet,
                emphasized = true,
                backdrop = rootBackdrop,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "打开面板",
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            OneHandedActionButton(
                onClick = { onToggleLiquidGlass() },
                backdrop = rootBackdrop,
                showBadge = !liquidGlassEnabled,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "切换液态玻璃",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        BottomEdgeFeather(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
        )
    }
}

@Composable
private fun TopBarTab() {
    val topInset = LocalTopContentInset.current
    val bottomInset = LocalBottomContentInset.current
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
                        text = "顶栏与边缘羽化",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "向下滚动观察顶部余弦羽化遮罩",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(30) { index ->
                SampleCard(
                    title = "长列表项目 ${index + 1}",
                    subtitle = "滚动时内容在顶部羽化区自然消失",
                    colors = cardColors[index % cardColors.size],
                )
            }
        }
        TopEdgeFeather(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topInset + 88.dp)
        )
        BottomEdgeFeather(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
        )
    }
}

@Composable
private fun DemoDrawerContent(
    bodyModifier: Modifier,
    footerModifier: Modifier,
    selectedTab: Int,
    darkTheme: Boolean,
    liquidGlassEnabled: Boolean,
    oneHandedConfig: OneHandedConfig,
    onSelectTab: (Int) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleLiquidGlass: () -> Unit,
    onOneHandedConfigChange: (OneHandedConfig) -> Unit,
    onOpenSheet: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bodyModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.86f)
                .background(colors.surfaceContainer)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "GlesCompose",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "关闭侧栏")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "一级页面",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                val tabs = listOf(
                    Triple(0, "首页", Icons.Rounded.Home),
                    Triple(1, "组件", Icons.Rounded.Widgets),
                    Triple(2, "顶栏", Icons.Rounded.ViewAgenda),
                )
                tabs.forEach { (index, label, icon) ->
                    val selected = index == selectedTab
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) colors.primaryContainer else Color.Transparent)
                            .clickable { onSelectTab(index) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "组件开关",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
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
                DrawerSwitchRow(
                    title = "单手模式",
                    checked = oneHandedConfig.enabled,
                    onCheckedChange = {
                        onOneHandedConfigChange(oneHandedConfig.copy(enabled = it))
                    },
                )
                Spacer(Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(footerModifier)
                    .padding(bottom = 10.dp)
            ) {
                Button(
                    onClick = onOpenSheet,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开 BottomSheet")
                }
            }
        }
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
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DemoSecondaryPage(
    destination: SecondaryPageDestination,
    onOpenSheet: () -> Unit,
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

        else -> Unit
    }
}

@Composable
private fun LevelOnePage(
    onBack: () -> Unit,
    onOpenLevelTwo: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val rootBackdrop = LocalRootBackdrop.current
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("在当前页打开 BottomSheet")
                }
            }
        }

        OneHandedBackDock(
            onBack = onBack,
            backdrop = rootBackdrop,
        )
    }
}

@Composable
private fun LevelTwoPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val rootBackdrop = LocalRootBackdrop.current
    val bottomInset = LocalBottomContentInset.current
    CollapsibleTopBar(
        title = "折叠顶栏页面",
        onBack = onBack,
        modifier = Modifier.fillMaxSize(),
        overlay = {
            OneHandedBackDock(
                onBack = onBack,
                backdrop = rootBackdrop,
            )
        },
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
private fun SharedActionPage(
    onBack: () -> Unit,
    onOpenSheet: () -> Unit,
) {
    val rootBackdrop = LocalRootBackdrop.current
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("打开 FloatingBottomSheet")
                }
                Button(
                    onClick = { showPeek = !showPeek },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (showPeek) "收起 Peekable BottomSheet" else "打开 Peekable BottomSheet")
                }
            }
            OneHandedBackDock(
                onBack = onBack,
                backdrop = rootBackdrop,
            )
        }
        if (showPeek) {
            PeekableFloatingBottomSheet(
                visible = true,
                peekContentHeight = 88.dp,
                backdrop = rootBackdrop,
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

@Composable
private fun FloatingBottomSheetScope.DemoSheetContent(
    sheetState: FloatingBottomSheetState,
) {
    val coroutineScope = rememberCoroutineScope()
    val metrics = sheetMetrics
    val glassColor = MaterialTheme.colorScheme.surfaceContainerLow
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = handleTopInset, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SheetGlassSurface(
            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Top),
            color = glassColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "悬浮 BottomSheet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "拖拽把手或内容可半展开 / 全展开停靠，支持嵌套滚动、点击遮罩关闭与预测性返回缩放退场。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SheetGlassSurface(
            shape = metrics.concentricCardShape(FloatingSheetSectionPosition.Middle),
            color = glassColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "状态控制",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { coroutineScope.launch { sheetState.expand() } }) {
                        Text("expand")
                    }
                    FilledTonalButton(onClick = { coroutineScope.launch { sheetState.partialExpand() } }) {
                        Text("partial")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { coroutineScope.launch { sheetState.hide() } }) {
                        Text("hide")
                    }
                    OutlinedButton(onClick = { dismiss() }) {
                        Text("dismiss")
                    }
                }
            }
        }

        repeat(4) { index ->
            val position = if (index == 3) {
                FloatingSheetSectionPosition.Bottom
            } else {
                FloatingSheetSectionPosition.Middle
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
                        text = "内层圆角 = max(最小半径, 外层圆角 - 内边距)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
            Switch(checked = checked, onCheckedChange = onCheckedChange)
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

