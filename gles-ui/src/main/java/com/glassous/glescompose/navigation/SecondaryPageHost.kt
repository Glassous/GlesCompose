package com.glassous.glescompose.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.layout.detectDragWithoutConsuming
import com.glassous.glescompose.layout.blockPointerInput
import com.glassous.glescompose.motion.GlesMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/**
 * 次级页面栈中的一项：路由、共享来源与本次会话键。
 *
 * @param sessionKey 每次入栈唯一递增，用于预测性返回归属与页面实例标识。
 */
data class SecondaryPageDestination(
    val route: Any,
    val origin: SecondarySharedOrigin? = null,
    val sessionKey: Long,
)

internal interface SecondaryPageHostCallbacks {
    fun onResetPredictive()
    fun onBeforeOpen(newOrigin: SecondarySharedOrigin?)
    fun onPop(fromPredictive: Boolean)
    fun onCloseAll()
}

/**
 * 次级页面栈状态控制器。
 *
 * - [open]：清栈后打开首个次级页；
 * - [push]：压栈，保留父页（受 [maxDepth] 限制且阻止同页面重复入栈）；
 * - [replace]：清栈替换；
 * - [replaceTop]：仅替换栈顶，保留父页；
 * - [pop]：关闭栈顶；
 * - [closeAll]：一次性关闭全部次级页面。
 */
@Stable
class SecondaryPageHostState(
    val maxDepth: Int = 4,
    initialStack: List<SecondaryPageDestination> = emptyList(),
) {
    private val _stack = mutableStateListOf<SecondaryPageDestination>().apply {
        addAll(initialStack.take(maxDepth))
    }
    private var nextSessionKey = (initialStack.maxOfOrNull { it.sessionKey } ?: 0L) + 1L
    internal var callbacks: SecondaryPageHostCallbacks? = null

    /** 当前页面栈，栈底为最早打开的次级页，栈顶为当前可见页面。 */
    val stack: List<SecondaryPageDestination> get() = _stack

    /** 当前栈顶页面；栈为空时返回 null。 */
    val activeDestination: SecondaryPageDestination? get() = _stack.lastOrNull()

    private fun newDestination(route: Any, origin: SecondarySharedOrigin?) =
        SecondaryPageDestination(route = route, origin = origin, sessionKey = nextSessionKey++)

    private fun resetPredictive() {
        callbacks?.onResetPredictive()
    }

    private fun handlePreviousReturning(newOrigin: SecondarySharedOrigin?) {
        callbacks?.onBeforeOpen(newOrigin)
    }

    /** 清栈后打开首个次级页；与栈中唯一页面完全相同时忽略，避免重复双击。 */
    fun open(route: Any, origin: SecondarySharedOrigin?) {
        val current = _stack.singleOrNull()
        if (current != null && current.route == route && current.origin == origin) return
        resetPredictive()
        handlePreviousReturning(origin)
        _stack.clear()
        _stack.add(newDestination(route, origin))
    }

    /** 压栈并保留父页；受 [maxDepth] 与栈顶去重保护。 */
    fun push(route: Any, origin: SecondarySharedOrigin?) {
        if (_stack.size >= maxDepth) return
        val top = _stack.lastOrNull()
        if (top != null && top.route == route && top.origin == origin) return
        resetPredictive()
        handlePreviousReturning(origin)
        _stack.add(newDestination(route, origin))
    }

    /** 清栈替换；语义与 [open] 一致。 */
    fun replace(route: Any, origin: SecondarySharedOrigin?) {
        open(route, origin)
    }

    /** 仅替换栈顶页面，保留下层父页面。 */
    fun replaceTop(route: Any, origin: SecondarySharedOrigin?) {
        if (_stack.isEmpty()) {
            open(route, origin)
            return
        }
        val top = _stack.last()
        if (top.route == route && top.origin == origin) return
        resetPredictive()
        handlePreviousReturning(origin)
        _stack[_stack.lastIndex] = newDestination(route, origin)
    }

    /** 关闭栈顶页面：多级时回到上一级，只有一层时回到主页。 */
    fun pop() {
        if (_stack.isEmpty()) return
        val handler = callbacks
        if (handler != null) {
            handler.onPop(fromPredictive = false)
        } else {
            _stack.removeAt(_stack.lastIndex)
        }
    }

    /** 一次性关闭全部次级页面。 */
    fun closeAll() {
        if (_stack.isEmpty()) return
        val handler = callbacks
        if (handler != null) {
            handler.onCloseAll()
        } else {
            _stack.clear()
        }
    }

    internal fun popInternal(): SecondaryPageDestination? {
        if (_stack.isEmpty()) return null
        return _stack.removeAt(_stack.lastIndex)
    }

    internal fun clearInternal() {
        _stack.clear()
    }
}

/** 记住一个 [SecondaryPageHostState]。 */
@Composable
fun rememberSecondaryPageHostState(maxDepth: Int = 4): SecondaryPageHostState =
    remember(maxDepth) { SecondaryPageHostState(maxDepth = maxDepth) }

/**
 * 主页 + 多级次级页面共享元素承载宿主：
 * - 下层 [main] 常驻组合树中，既保证预测性返回未松手拖拽时背后实时可见下层主页，
 *   又让 [SharedTransitionLayout] 在打开与松手关闭时精准匹配源卡片与标题坐标；
 * - 预测性返回分为两阶段：
 *   1. 未松手拖拽中：[PredictiveBackHandler] 仅驱动窗口左右推 + 缩小 + 圆角投影，不提前触发共享形变；
 *   2. 松手确认后：弹出栈顶触发共享元素反向飞回原卡片与标题，同时将拖拽偏移与缩放平滑衰减至 0，
 *      实现零跳变衔接；
 * - 每个栈位一个独立的 `updateTransition + AnimatedContent`：父页面常驻不销毁，返回后滚动位置不丢；
 * - 通过 CompositionLocal 注入共享作用域、活跃来源、页面导航器、返回抑制来源与宿主层级。
 *
 * 不包含应用路由映射与会话 ViewModel 宿主；需要每页独立 `ViewModelStoreOwner` 的应用
 * 可在 [content] 内自行包裹。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SecondaryPageHost(
    state: SecondaryPageHostState,
    main: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onReturningOriginChanged: (SecondarySharedOrigin?) -> Unit = {},
    suppressReturnOnDrag: (SecondarySharedOrigin) -> Boolean = { true },
    content: @Composable (SecondaryPageDestination) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentOnReturningOriginChanged by rememberUpdatedState(onReturningOriginChanged)
    val currentSuppressReturnOnDrag by rememberUpdatedState(suppressReturnOnDrag)
    val levelTransitionRunning = remember(state) {
        mutableStateListOf<Boolean>().apply {
            repeat(state.maxDepth) { add(false) }
        }
    }
    var returningOrigin by remember { mutableStateOf<SecondarySharedOrigin?>(null) }
    val suppressedReturnOriginState = remember { mutableStateOf<SecondarySharedOrigin?>(null) }

    // 预测性返回两阶段状态：未松手时实时跟手（0f..1f），松手后与共享元素退场同步衰减至 0f
    val predictiveProgress = remember { Animatable(0f) }
    var predictiveSwipeEdge by remember { mutableIntStateOf(0) }
    val predictiveTouchY = remember { Animatable(0f) }

    /**
     * 本次预测性返回手势归属的页面会话。
     *
     * 只有它接收跟手位移与缩放：松手后栈已弹出，若把衰减中的进度也传给新栈顶（上一级），
     * 上一级会跟着缩小偏移，从而把下层主页露出来。
     */
    var predictiveOwner by remember { mutableStateOf<Long?>(null) }
    val maxVerticalFollowPx = with(density) { 20.dp.toPx() }

    fun resetPredictive() {
        predictiveOwner = null
        coroutineScope.launch {
            predictiveProgress.snapTo(0f)
            predictiveTouchY.snapTo(0f)
        }
    }

    /** 关闭栈顶页面：多级时回到上一级，只有一层时回到主页。 */
    fun closeSecondary(fromPredictive: Boolean = false) {
        val popped = state.popInternal() ?: return
        returningOrigin = popped.origin
        suppressedReturnOriginState.value = null
        if (fromPredictive) {
            coroutineScope.launch {
                val fadeProgress = launch {
                    predictiveProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = GlesMotion.SecondaryExitMillis,
                            easing = GlesMotion.StandardEasing
                        )
                    )
                }
                val fadeTouch = launch {
                    predictiveTouchY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = GlesMotion.SecondaryExitMillis,
                            easing = GlesMotion.StandardEasing
                        )
                    )
                }
                fadeProgress.join()
                fadeTouch.join()
                predictiveOwner = null
            }
        } else {
            predictiveOwner = null
            coroutineScope.launch {
                predictiveProgress.snapTo(0f)
                predictiveTouchY.snapTo(0f)
            }
        }
    }

    fun closeAllSecondary() {
        if (state.stack.isEmpty()) return
        resetPredictive()
        returningOrigin = null
        suppressedReturnOriginState.value = null
        state.clearInternal()
    }

    // 将宿主内部行为挂回栈状态控制器，使应用侧直接调用 state.push/pop/closeAll 也能驱动转场
    SideEffect {
        state.callbacks = object : SecondaryPageHostCallbacks {
            override fun onResetPredictive() = resetPredictive()

            override fun onBeforeOpen(newOrigin: SecondarySharedOrigin?) {
                // 若上一页面的返回动画仍在收尾且本次打开的是不同来源，立刻将旧返回来源脱离叠加层，
                // 避免旧卡片标题在新页面不透明表面上方短暂残留。
                val previousReturning = returningOrigin
                returningOrigin = null
                suppressedReturnOriginState.value = previousReturning?.takeIf { it != newOrigin }
            }

            override fun onPop(fromPredictive: Boolean) = closeSecondary(fromPredictive)

            override fun onCloseAll() = closeAllSecondary()
        }
    }
    DisposableEffect(state) {
        onDispose {
            state.callbacks = null
        }
    }

    val secondaryNavigator = remember(state) {
        SecondaryPageNavigator(
            push = { route, origin -> state.push(route, origin) },
            replace = { route, origin -> state.replace(route, origin) },
            replaceTop = { route, origin -> state.replaceTop(route, origin) },
            pop = { state.pop() }
        )
    }

    // 下层主页景深缩放与遮罩：动画 State 与预测性返回进度仅在 graphicsLayer / drawWithContent 中读取，
    // 避免次级页进出与拖拽期间每帧触发宿主与下层主页全量重组。
    val activeSecondary = state.activeDestination
    val hasActiveSecondary = activeSecondary != null
    val baseBackdropDepthState = animateFloatAsState(
        targetValue = if (hasActiveSecondary) 1f else 0f,
        animationSpec = tween(
            durationMillis = GlesMotion.SecondaryExitMillis,
            easing = GlesMotion.StandardEasing
        ),
        label = "mainBackdropDepth"
    )
    // 松手后两条进度同时衰减。相乘会让已露出的主页先缩回去再展开。
    fun backdropDepth() = (baseBackdropDepthState.value - predictiveProgress.value * 0.72f)
        .coerceIn(0f, 1f)

    val activeOriginsState = remember(state) {
        derivedStateOf { state.stack.mapNotNull { it.origin }.toSet() }
    }

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        val sharedTransitionActive by remember {
            derivedStateOf { this@SharedTransitionLayout.isTransitionActive }
        }
        val anyLevelRunning by remember {
            derivedStateOf { levelTransitionRunning.any { it } }
        }
        val stackSize = state.stack.size
        LaunchedEffect(returningOrigin) {
            currentOnReturningOriginChanged(returningOrigin)
        }
        LaunchedEffect(sharedTransitionActive, anyLevelRunning, returningOrigin) {
            // 出栈与共享层首次布局之间可能有一帧空档。无动画时也要释放返回保护。
            if (returningOrigin != null && !sharedTransitionActive && !anyLevelRunning) {
                withFrameNanos { }
            }
            if (!sharedTransitionActive && !anyLevelRunning) {
                returningOrigin = null
                suppressedReturnOriginState.value = null
            }
        }
        // 仅在返回收尾动画进行中且尚未抑制时，监听真正超过 touchSlop 的滑动意图：
        // - 普通点击（ACTION_DOWN → ACTION_UP，未拖动）绝不触发抑制，保证连续快速点击卡片开启动画 100% 生效；
        // - 一旦开始滑动列表，仅将正在返回的那 1 个 origin 脱离 sharedBounds，1 帧内结束退场并立刻自动复位。
        val activeReturningOrigin by rememberUpdatedState(
            returningOrigin.takeIf {
                it != null && suppressedReturnOriginState.value == null && (sharedTransitionActive || anyLevelRunning)
            }
        )

        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalSecondaryActiveOriginsState provides activeOriginsState,
            LocalSecondaryPageNavigator provides secondaryNavigator,
            LocalSuppressedReturnOriginState provides suppressedReturnOriginState,
            LocalSecondaryHostDepth provides 0
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .detectDragWithoutConsuming {
                        activeReturningOrigin?.let { targetOrigin ->
                            if (currentSuppressReturnOnDrag(targetOrigin)) {
                                suppressedReturnOriginState.value = targetOrigin
                            }
                        }
                    }
            ) {
                // 下层常驻主页
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val depth = backdropDepth()
                            val scale = 1f - 0.04f * depth
                            scaleX = scale
                            scaleY = scale
                        }
                        .drawWithContent {
                            drawContent()
                            val depth = backdropDepth()
                            if (depth > 0.005f) {
                                drawRect(Color.Black.copy(alpha = 0.18f * depth))
                            }
                        }
                        .then(if (hasActiveSecondary) Modifier.blockPointerInput() else Modifier)
                ) {
                    main()
                }

                // 两阶段预测性返回手势监听：位于次级页面内容之前，确保页面内部 BackHandler 优先
                PredictiveBackHandler(enabled = activeSecondary != null) { progressFlow ->
                    var initialTouchY: Float? = null
                    try {
                        progressFlow.collect { backEvent ->
                            val startY = initialTouchY ?: backEvent.touchY.also { initialTouchY = it }
                            if (predictiveOwner == null) {
                                predictiveOwner = state.activeDestination?.sessionKey
                            }
                            predictiveSwipeEdge = backEvent.swipeEdge
                            val eased = GlesMotion.predictiveBackDecelerate(backEvent.progress)
                            predictiveProgress.snapTo(eased)
                            val deltaY = ((backEvent.touchY - startY) * 0.08f)
                                .coerceIn(-maxVerticalFollowPx, maxVerticalFollowPx)
                            predictiveTouchY.snapTo(deltaY)
                        }
                        // 松手确认：触发共享元素反向收折并平滑衰减拖拽变换
                        closeSecondary(fromPredictive = true)
                    } catch (_: CancellationException) {
                        // 划回取消时进度不能越过零，否则页面会短暂放大到全屏以外。
                        val cancelledOwner = predictiveOwner
                        coroutineScope.launch {
                            val resetProgress = launch { predictiveProgress.animateTo(0f, GlesMotion.cancelBackSpec) }
                            val resetTouch = launch { predictiveTouchY.animateTo(0f, GlesMotion.cancelBackSpec) }
                            resetProgress.join()
                            resetTouch.join()
                            if (predictiveOwner == cancelledOwner) {
                                predictiveOwner = null
                            }
                        }
                    }
                }

                // 次级页面承载层：每个栈位一个独立的 AnimatedContent。
                //
                // 不能用单个 AnimatedContent 以“栈顶”为 target：压栈时父页面会被移出组合，
                // 返回时重新组合（滚动位置丢失、数据重新加载），退场期间叠层半透明还会透出主页。
                // 按栈位分层后，父页面常驻在下方且 target 不变，只有新栈位播放进入 / 退出动画。
                val stack = state.stack
                repeat(state.maxDepth) { level ->
                    val levelTransition = updateTransition(
                        targetState = stack.getOrNull(level),
                        label = "secondaryPageHost$level"
                    )
                    LaunchedEffect(levelTransition.isRunning) {
                        if (level < levelTransitionRunning.size) {
                            levelTransitionRunning[level] = levelTransition.isRunning
                        }
                    }

                    levelTransition.AnimatedContent(
                        transitionSpec = {
                            // 每层独立转场：null → page 进入，page → null 退出。
                            // 绑定共享来源时，外层不再叠额外的 fadeIn/fadeOut，交叉淡入淡出与形变完全由 sharedBounds 统一驱动；
                            // 这样既避免双重 Alpha 叠加，也确保在滑动抑制移除 sharedBounds 时能在 1 帧内立即结束退场。
                            val entering = targetState
                            val exiting = initialState

                            val enterAnim = when {
                                entering == null || entering.origin != null -> EnterTransition.None
                                else -> scaleIn(
                                    initialScale = 0.92f,
                                    transformOrigin = TransformOrigin(0.5f, 0.45f),
                                    animationSpec = tween(
                                        durationMillis = GlesMotion.SecondaryEnterMillis,
                                        easing = GlesMotion.EmphasizedDecelerate
                                    )
                                ) + slideIn(
                                    animationSpec = tween(
                                        durationMillis = GlesMotion.SecondaryEnterMillis,
                                        easing = GlesMotion.EmphasizedDecelerate
                                    )
                                ) { fullSize -> IntOffset(x = 0, y = fullSize.height / 14) } + fadeIn(
                                    animationSpec = tween(220, easing = LinearEasing)
                                )
                            }

                            val exitAnim = when {
                                exiting == null || exiting.origin != null -> ExitTransition.None
                                else -> scaleOut(
                                    targetScale = 0.90f,
                                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                                    animationSpec = tween(
                                        durationMillis = GlesMotion.SecondaryExitMillis,
                                        easing = GlesMotion.StandardEasing
                                    )
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = GlesMotion.SecondaryExitMillis,
                                        easing = GlesMotion.StandardEasing
                                    )
                                )
                            }

                            enterAnim togetherWith exitAnim
                        },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        if (page != null) {
                            val isCoveredByUpperLevel = level < stackSize - 1
                            SecondaryPageSurface(
                                // 始终保留 page.origin：下层入口卡片通过栈级 activeOriginsState 维持已打开状态，
                                // 父页被上层覆盖/恢复时不再卸载和重挂 sharedBounds，彻底消除幽灵转场与卡片遮挡。
                                origin = page.origin,
                                hostLevel = level,
                                // 只有本次手势归属的页面跟随位移与缩放，通过 lambda 延迟到绘制阶段读取
                                predictiveProgress = {
                                    if (predictiveOwner == page.sessionKey) predictiveProgress.value else 0f
                                },
                                predictiveSwipeEdge = predictiveSwipeEdge,
                                predictiveTouchYOffsetPx = {
                                    if (predictiveOwner == page.sessionKey) predictiveTouchY.value else 0f
                                },
                                modifier = if (isCoveredByUpperLevel) Modifier.blockPointerInput() else Modifier
                            ) {
                                content(page)
                            }
                        }
                    }
                }
            }
        }
    }
}
