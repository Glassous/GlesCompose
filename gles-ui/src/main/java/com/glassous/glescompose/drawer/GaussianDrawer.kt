package com.glassous.glescompose.drawer

import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.motion.GlesMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log2

/**
 * 侧栏渐进模糊所需的配色上下文。
 *
 * 与具体应用主题解耦：默认由 `MaterialTheme.colorScheme` 推导，调用方可自行传入以还原应用配色。
 *
 * @param canvas 主界面底色（模糊渐变与遮罩的基准色）
 * @param sidebar 侧栏底色（亮色状态下遮罩渐变的起点色）
 * @param isDark 当前是否为暗色主题（决定遮罩使用暗色还是亮色渐变）
 */
@Immutable
data class GaussianDrawerColors(
    val canvas: Color,
    val sidebar: Color,
    val isDark: Boolean,
)

/**
 * 记住一套默认的 [GaussianDrawerColors]。
 */
@Composable
fun rememberGaussianDrawerColors(): GaussianDrawerColors {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val canvas = colorScheme.background
    val sidebar = colorScheme.surfaceContainer
    return remember(canvas, sidebar, isDark) {
        GaussianDrawerColors(canvas = canvas, sidebar = sidebar, isDark = isDark)
    }
}

/**
 * 全屏高斯模糊侧栏状态控制器。
 *
 * `progress` 取值范围为 `0f`（完全关闭）到 `1f`（完全展开），
 * 同时支持程序化开关（[open] / [close]）、实时跟手拖拽（[dragTo] + [settle]）以及预测性返回。
 */
@Stable
class GaussianDrawerState(
    initialOpen: Boolean = false,
) {
    private val animatable = Animatable(if (initialOpen) 1f else 0f)

    private var dragFraction by mutableFloatStateOf(Float.NaN)

    // 系统确认横滑之前只预览背景，点击、返回和列表滚动仍由原界面处理。
    internal var preview by mutableFloatStateOf(0f)
    internal val backgroundProgress: Float
        get() = if (isVisible) progress else preview

    /** 当前开关进度：`0f` = 完全关闭，`1f` = 完全展开。 */
    val progress: Float
        get() = if (dragFraction.isNaN()) animatable.value else dragFraction

    // 返回处理、触摸拦截和绘制共用同一个关闭边界。
    val isVisible by derivedStateOf { !dragFraction.isNaN() || animatable.value > 0f }

    internal fun dragTo(fraction: Float) {
        dragFraction = fraction.coerceIn(0f, 1f)
    }

    // 拖动期间直接写进度，松手时只同步一次，避免逐个移动事件排队启动协程。
    private suspend fun finishDrag() {
        if (!dragFraction.isNaN()) {
            animatable.snapTo(dragFraction)
            dragFraction = Float.NaN
        }
    }

    /** 弹开侧栏。 */
    suspend fun open(initialVelocity: Float = 0f) {
        finishDrag()
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = DrawerOpenSpring,
            initialVelocity = initialVelocity,
        )
    }

    /** 收起侧栏。 */
    suspend fun close(initialVelocity: Float = 0f) {
        finishDrag()
        animatable.animateTo(
            targetValue = 0f,
            animationSpec = DrawerCloseSpring,
            initialVelocity = initialVelocity,
        )
    }

    /** 松手后按速度与当前位置阈值决定开合。 */
    suspend fun settle(velocityPxPerSec: Float, dragRangePx: Float) {
        val safeRange = dragRangePx.coerceAtLeast(1f)
        val normalizedVelocity = (velocityPxPerSec / safeRange).coerceIn(-6f, 6f)
        val shouldOpen = when {
            velocityPxPerSec > 550f -> true
            velocityPxPerSec < -550f -> false
            else -> progress >= 0.35f
        }
        if (shouldOpen) {
            open(initialVelocity = normalizedVelocity)
        } else {
            close(initialVelocity = normalizedVelocity)
        }
    }

    companion object {
        private val DrawerOpenSpring = spring<Float>(
            dampingRatio = 1f,
            stiffness = 295f,
        )
        private val DrawerCloseSpring = spring<Float>(
            dampingRatio = 1f,
            stiffness = 380f,
            // 接近零时仍在混合原图和第一层，避免最后一帧突然跳回清晰状态。
            visibilityThreshold = 0.001f,
        )
    }
}

/** 记住一个 [GaussianDrawerState]。 */
@Composable
fun rememberGaussianDrawerState(
    initialOpen: Boolean = false,
): GaussianDrawerState = remember { GaussianDrawerState(initialOpen = initialOpen) }

/**
 * 全屏渐进高斯模糊侧栏布局：
 * - 主内容原地失焦：背景按进度从左侧先失焦、右侧后追上的多级渐进模糊，并叠加明暗遮罩；
 * - 侧栏作为独立前景从左侧滑入并轻微失焦（`4.dp` -> `0`），底栏延迟出现；
 * - 手势：关闭时仅允许从屏幕左缘右滑打开，打开后允许向左滑关闭；拖动跟手且阈值处不补跳；
 * - 预测性返回：侧栏可见时跟手收拢（最多抵消 68% 进度），取消弹回打开态，提交后关闭；
 * - [retainOpen] 为 true 时常驻打开且不响应拖拽 / 预测性返回。
 *
 * @param colors 背景模糊与遮罩配色；侧栏内部前景色与文字色由调用方在 [drawerContent] 内自行包裹主题
 */
@Composable
fun GaussianDrawerLayout(
    state: GaussianDrawerState,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    predictiveBackEnabled: Boolean = true,
    retainOpen: Boolean = false,
    colors: GaussianDrawerColors = rememberGaussianDrawerColors(),
    drawerContent: @Composable (bodyModifier: Modifier, footerModifier: Modifier) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val hardwareAccelerated = LocalView.current.isHardwareAccelerated
    val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hardwareAccelerated

    val currentGesturesEnabled by rememberUpdatedState(gesturesEnabled)
    val retained by rememberUpdatedState(retainOpen)
    androidx.compose.runtime.LaunchedEffect(retainOpen) {
        if (retainOpen) state.open()
    }

    val minDragRangePx = with(density) { 260.dp.toPx() }

    // 侧栏展开时的系统预测性返回：跟手降低进度，提交则关闭、取消则弹回打开态
    PredictiveBackHandler(enabled = !retainOpen && predictiveBackEnabled && state.isVisible) { backEvents ->
        val startProgress = state.progress.coerceIn(0f, 1f)
        state.dragTo(startProgress)
        try {
            backEvents.collect { event ->
                val eased = GlesMotion.predictiveBackDecelerate(event.progress)
                state.dragTo(startProgress * (1f - eased * 0.68f))
            }
        } catch (cancelled: CancellationException) {
            scope.launch { state.open() }
            throw cancelled
        }
        // 返回回调停用时会取消其协程，收尾动画由侧栏自身持有，确保能走到 0。
        scope.launch { state.close() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state, viewConfig.touchSlop, minDragRangePx) {
                val touchSlop = viewConfig.touchSlop
                val jitter = minOf(1.25.dp.toPx(), touchSlop * 0.2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val opening = !state.isVisible
                    if (retained || (opening && !currentGesturesEnabled)) return@awaitEachGesture

                    val range = (size.width * 0.72f).coerceAtLeast(minDragRangePx)
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var locked = false
                    var startProgress = state.progress
                    var dx = 0f
                    var dy = 0f
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (retained || !change.pressed) break

                            val delta = change.positionChange()
                            dx += delta.x
                            dy += delta.y
                            tracker.addPosition(change.uptimeMillis, change.position)

                            // 预览和正式拖动使用同一段位移，跨过阈值时不补跳。
                            val distance = if (opening) (dx - jitter).coerceAtLeast(0f) else dx
                            if (!locked) {
                                if (change.isConsumed || (opening && !currentGesturesEnabled)) break
                                val x = abs(dx)
                                val y = abs(dy)
                                if (y > touchSlop && y >= x * 0.85f) break
                                if (x <= touchSlop || x <= y * 1.15f) {
                                    if (opening) {
                                        state.preview = if (dx > y * 1.15f) distance / range else 0f
                                    }
                                    continue
                                }
                                startProgress = state.progress
                                if (dx > 0f && (!currentGesturesEnabled || startProgress >= 1f)) break
                                if (dx < 0f && startProgress <= 0f) break
                                locked = true
                            }
                            change.consume()
                            state.dragTo(startProgress + distance / range)
                        }
                    } finally {
                        state.preview = 0f
                        if (locked && !retained) {
                            val velocity = tracker.calculateVelocity().x
                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                state.settle(velocity, range)
                            }
                        }
                    }
                }
            },
    ) {
        val visible = retainOpen || state.isVisible
        // 提前建立绘制缓存，首次右滑不再临时挂载整条模糊链。静止时只绘制原内容。
        val background = remember(state, colors, blurSupported) {
            if (blurSupported) {
                Modifier.gaussianProgressiveBlur(colors) { state.backgroundProgress }
            } else {
                Modifier.graphicsLayer { alpha = 1f - state.backgroundProgress.coerceIn(0f, 1f) }
            }
        }
        Box(
            modifier = Modifier.fillMaxSize().then(background).graphicsLayer(),
            content = content,
        )

        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            )

            drawerContent(
                Modifier.graphicsLayer {
                    val p = state.progress.coerceIn(0f, 1f)
                    alpha = 0.65f * p + 0.35f * smoothStep(0f, 1f, p)
                    translationX = -size.width * 0.25f * (1f - p)
                    val radius = 4.dp.toPx() * (1f - p)
                    renderEffect = if (blurSupported && radius > 0.5f) {
                        BlurEffect(radius, radius, TileMode.Decal)
                    } else null
                },
                Modifier.graphicsLayer {
                    // 底栏原位出现，先于列表完成聚焦。
                    alpha = smoothStep(0.36f, 0.66f, state.progress)
                },
            )
        }
    }
}

private fun smoothStep(start: Float, end: Float, value: Float): Float {
    val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private const val BlurSteps = 5

/**
 * 多级渐进模糊修饰符：每层将上一层缩小一半，再以固定半径滤波。
 *
 * 拖动只改变相邻层的混合权重而不改变采样网格；所有层共用同一份内容录制，不截屏、不复制组件。
 * 单层半径为 `blurRadius / 37`，五级折回原尺寸后的标准差约为 37 倍单层半径。
 *
 * API 31 以下（或调用方判定非硬件加速而走降级路径时）不支持 `BlurEffect`，
 * 修饰符内部仍保留 API 31 判断，兜底为整体透明度淡出。
 */
fun Modifier.gaussianProgressiveBlur(
    colors: GaussianDrawerColors,
    blurRadius: Dp = 26.dp,
    shadeStrength: Float = 1f,
    progress: () -> Float,
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this.graphicsLayer {
            alpha = 1f - progress().coerceIn(0f, 1f)
        }
    }
    return drawWithCache {
        val fullSize = IntSize(size.width.toInt(), size.height.toInt())
        val sizes = List(BlurSteps + 1) { level ->
            val divisor = 1 shl level
            IntSize(
                ((fullSize.width + divisor - 1) / divisor).coerceAtLeast(1),
                ((fullSize.height + divisor - 1) / divisor).coerceAtLeast(1),
            )
        }
        // 各层方差相加。五级折回原尺寸后的标准差约为 37 倍单层半径。
        val radius = blurRadius.toPx() / 37f
        val blur = BlurEffect(radius, radius, TileMode.Clamp)
        val levels = List(BlurSteps + 1) { index ->
            obtainGraphicsLayer().apply {
                if (index == 0) {
                    compositingStrategy = CompositingStrategy.Offscreen
                } else {
                    renderEffect = blur
                }
            }
        }
        // 内层 graphicsLayer 持有实时内容。这里缓存引用它的绘制指令，
        // 不在每次进度更新时重新录制整条模糊链。
        if (!size.isEmpty()) {
            levels[0].record(size = fullSize) {
                drawRect(colors.canvas)
                drawContent()
            }
            for (i in 1..BlurSteps) {
                val prev = sizes[i - 1]
                val next = sizes[i]
                levels[i].record(size = next) {
                    scale(next.width.toFloat() / prev.width, next.height.toFloat() / prev.height, Offset.Zero) {
                        drawLayer(levels[i - 1])
                    }
                }
            }
        }

        // 横向跨度小于两级，最多两张渐变蒙版。隔离 DstIn，避免擦掉底图。
        val masks = List(2) {
            obtainGraphicsLayer().apply { compositingStrategy = CompositingStrategy.Offscreen }
        }
        val shade = if (colors.isDark) {
            Brush.horizontalGradient(
                0f to Color(0x80505050), 0.62f to Color(0x66222222), 1f to Color(0x661C1C1C),
            )
        } else {
            Brush.horizontalGradient(
                0f to colors.sidebar.copy(alpha = 0.72f), 1f to colors.canvas.copy(alpha = 0.42f),
            )
        }

        onDrawWithContent {
            val p = progress().coerceIn(0f, 1f)
            if (p == 0f || size.isEmpty()) {
                drawContent()
                return@onDrawWithContent
            }

            // 左边先失焦，右边稍后追上。两端在完全展开时汇合到同一级。
            // 压低对数曲线起点的斜率，避免第一帧就跨越整个模糊级别。
            val blurProgress = p * (0.55f + 0.45f * smoothStep(0f, 0.14f, p))
            val center = log2(1f + ((1 shl BlurSteps) - 1) * blurProgress).coerceIn(0f, BlurSteps.toFloat())
            val spread = minOf(0.5f, center * 0.45f, BlurSteps - center)
            val left = center + spread
            val right = center - spread
            val base = right.toInt()
            val top = ceil(left).toInt().coerceAtMost(BlurSteps)

            for (i in base..top) {
                val dims = sizes[i]
                val layer = if (i == base) {
                    levels[i]
                } else {
                    val mask = masks[i - base - 1]
                    mask.record(size = dims) {
                        drawLayer(levels[i])
                        // 权重为 clamp(局部级别 - (i - 1), 0, 1)，由线性渐变完成。
                        val widthPerLevel = dims.width / (left - right).coerceAtLeast(0.0001f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = (left - i) * widthPerLevel,
                                endX = (left - i + 1f) * widthPerLevel,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    mask
                }
                scale(size.width / dims.width, size.height / dims.height, Offset.Zero) {
                    drawLayer(layer)
                }
            }
            drawRect(shade, alpha = p * shadeStrength)
        }
    }
}
