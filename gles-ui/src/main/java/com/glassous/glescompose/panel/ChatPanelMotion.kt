package com.glassous.glescompose.panel

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.motion.GlesMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch

/** 聊天面板头部可折叠行程。 */
val ChatHeaderRange = 132.dp

/**
 * 可见度控制聊天内容与面板的共享转场，collapse 只改变同一组头像、昵称的布局。
 *
 * - 打开时头像 / 昵称共享元素从主页头部展开到面板顶栏；
 * - 上滑时先压缩头部再固定为全屏顶栏（[pinned]）；
 * - 下滑时先恢复大头像，继续下拉触发预测性返回并收起面板。
 */
@Stable
class ChatPanelMotion internal constructor(
    val transition: Transition<Boolean>,
    private val visibility: SeekableTransitionState<Boolean>,
    private val rangePx: Float,
    private val scope: CoroutineScope,
    collapseState: MutableFloatState,
    private val dismiss: () -> Unit,
) : NestedScrollConnection {
    // 共享元素结束时，SeekableTransitionState 会把本次行程的 fraction 重置为 0。
    // 静止时按实际开关状态绘制；仅转场期间根据方向把行程换算成可见度。
    private var startAmount by mutableFloatStateOf(if (visibility.currentState) 1f else 0f)
    val active: Boolean get() = visibility.currentState || visibility.targetState
    val amount: Float
        get() {
            val opening = visibility.targetState
            val end = if (opening) 1f else 0f
            if (visibility.currentState == opening) return end
            val easing = if (!opening && pinned) GlesMotion.StandardEasing else FastOutSlowInEasing
            val progress = easing.transform(visibility.fraction.coerceIn(0f, 1f))
            return (startAmount + (end - startAmount) * progress).coerceIn(0f, 1f)
        }

    suspend fun animateTo(open: Boolean) {
        // 确认时沿用正在拖动的返回时间轴。
        val continuing = visibility.targetState == open
        if (!continuing) startAmount = amount
        val duration = if (!open && pinned) GlesMotion.SecondaryExitMillis else GlesMotion.ScreenMillis
        val remaining = if (continuing) 1f - visibility.fraction else 1f
        visibility.animateTo(
            targetState = open,
            animationSpec = tween((duration * remaining).toInt().coerceAtLeast(1), easing = LinearEasing),
        )
    }

    suspend fun previewClose(progress: Float) {
        if (!visibility.currentState) return
        if (visibility.targetState) startAmount = amount
        visibility.seekTo(0.37f * progress, targetState = false)
    }

    internal fun cancelPreview() {
        if (!visibility.currentState || visibility.targetState) return
        previewJob?.cancel()
        previewJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            // 保持退出方向和共享元素两端不变，倒放到手势起点后才恢复打开状态。
            // 直接 animateTo(true) 会交换两端，并从中断位置重新计算共享边界。
            val from = visibility.fraction
            val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
            val spec = GlesMotion.cancelBackSpec
            val duration = (spec.durationMillis * scale * 1_000_000).toLong()
            if (from > 0f && duration > 0L) {
                val start = withFrameNanos { it }
                while (true) {
                    val elapsed = withFrameNanos { it } - start
                    if (elapsed >= duration) break
                    val t = spec.easing.transform(elapsed.toFloat() / duration)
                    visibility.seekTo(from * (1f - t), targetState = false)
                }
                visibility.seekTo(0f, targetState = false)
            }
            visibility.snapTo(true)
        }
    }

    var collapse by collapseState
        private set
    val pinned by derivedStateOf { collapse >= 1f }
    val back = Animatable(0f)
    var edge by mutableIntStateOf(0)
    var touchY by mutableFloatStateOf(0f)
    private var settling: Job? = null
    private var previewJob: Job? = null
    private var pulling by mutableStateOf(false)
    private var pullPx = 0f
    private var allowPull = true

    // seekTo 会提前将 targetState 设为 false，拖动期间仍要继续接收同一根手指的事件。
    val dragEnabled: Boolean get() = pulling || transition.targetState

    fun stopScroll() {
        settling?.cancel()
        previewJob?.cancel()
        pulling = false
        pullPx = 0f
        allowPull = true
    }

    private fun pull(delta: Float): Float {
        pulling = true
        val travel = rangePx * 1.65f
        pullPx = (pullPx + delta).coerceIn(0f, travel)
        val progress = GlesMotion.predictiveBackDecelerate(pullPx / travel)
        previewJob?.cancel()
        previewJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            previewClose(progress)
        }
        return delta
    }

    private fun finishPull(velocity: Float) {
        val distance = pullPx / rangePx
        // 慢拖约 64dp 即可关闭。短距离需明确向下甩，反向上推优先撤销。
        val commit = velocity > -rangePx * 3f &&
            (distance >= 0.48f || (distance >= 0.08f && velocity > rangePx * 6f))
        stopScroll()
        if (commit) {
            dismiss()
        } else {
            cancelPreview()
        }
    }

    fun reset() {
        stopScroll()
        collapse = 0f
        touchY = 0f
    }

    fun drag(delta: Float, fromBody: Boolean = true): Float {
        if (pulling) return pull(delta)
        if (!transition.targetState || back.value > 0f || delta == 0f) return 0f
        settling?.cancel()
        // 从贴顶往下拉时本次手势只恢复大头像，下一次下拉才进入返回动画。
        if (collapse > 0f || delta < 0f) allowPull = false
        if (fromBody && allowPull && visibility.currentState && delta > 0f) return pull(delta)
        val previous = collapse
        collapse = (previous - delta / rangePx).coerceIn(0f, 1f)
        return (previous - collapse) * rangePx
    }

    fun settle(velocity: Float) {
        allowPull = true
        if (pulling) return finishPull(velocity)
        if (collapse == 0f || pinned || !transition.targetState) return
        stopScroll()
        val target = if (collapse - velocity * 0.12f / rangePx >= 0.5f) 1f else 0f
        settling = scope.launch {
            Animatable(collapse).animateTo(
                target,
                animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
                initialVelocity = (-velocity / rangePx).coerceIn(-6f, 6f),
            ) { collapse = value.coerceIn(0f, 1f) }
            collapse = target
        }
    }

    // 上滑优先压缩头部。下滑先让当前列表回到顶部，再消费剩余位移。
    // 流式内容触发的自动滚动不应改变面板高度。
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && (pulling || available.y < 0f)) {
            Offset(0f, drag(available.y))
        } else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            Offset(0f, drag(available.y))
        } else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        val consume = pulling || (collapse > 0f && !pinned)
        settle(available.y)
        return if (consume) Velocity(0f, available.y) else Velocity.Zero
    }
}

/** 记住一个 [ChatPanelMotion]：负责打开 / 关闭转场、头部折叠、下拉返回与预测性返回。 */
@Composable
fun rememberChatPanelMotion(open: Boolean, onDismiss: () -> Unit): ChatPanelMotion =
    rememberChatPanelMotion(open, handleBack = true, onDismiss = onDismiss)

/** Set [handleBack] to false when a child destination covers the open panel. */
@Composable
fun rememberChatPanelMotion(open: Boolean, handleBack: Boolean, onDismiss: () -> Unit): ChatPanelMotion {
    val visibility = remember { SeekableTransitionState(open) }
    val transition = rememberTransition(visibility, label = "chatPanel")
    val collapse = rememberSaveable { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val range = with(LocalDensity.current) { ChatHeaderRange.toPx() }
    val maxFollow = with(LocalDensity.current) { 20.dp.toPx() }
    val dismiss by rememberUpdatedState(onDismiss)
    val motion = remember(transition, range) {
        ChatPanelMotion(transition, visibility, range, scope, collapse) { dismiss() }
    }

    LaunchedEffect(open) {
        motion.stopScroll()
        if (open && !motion.active) {
            motion.reset()
            motion.back.snapTo(0f)
        }
        motion.animateTo(open)
        if (!open) {
            motion.reset()
            motion.back.snapTo(0f)
        }
    }

    PredictiveBackHandler(enabled = open && handleBack) { events ->
        motion.stopScroll()
        val page = motion.pinned
        var startY: Float? = null
        try {
            events.collect { event ->
                val eased = GlesMotion.predictiveBackDecelerate(event.progress)
                if (page) {
                    val origin = startY ?: event.touchY.also { startY = it }
                    motion.edge = event.swipeEdge
                    motion.touchY = ((event.touchY - origin) * 0.08f).coerceIn(-maxFollow, maxFollow)
                    motion.back.snapTo(eased)
                } else {
                    // 直接拖动共享时间轴，松手由 animateTo 接续剩余路程。
                    motion.previewClose(eased)
                }
            }
        } catch (cancelled: CancellationException) {
            if (page) {
                scope.launch {
                    val y = motion.touchY
                    val start = motion.back.value.coerceAtLeast(0.001f)
                    motion.back.animateTo(0f, GlesMotion.cancelBackSpec) {
                        motion.touchY = y * (value / start).coerceIn(0f, 1f)
                    }
                    motion.touchY = 0f
                }
            } else {
                motion.cancelPreview()
            }
            throw cancelled
        }
        onDismiss()
    }
    return motion
}

/**
 * 给聊天面板背后的页面内容加景深：面板展开 / 头部折叠时轻微缩小并叠黑，
 * 面板尚未贴顶时逐层渐进模糊（不截屏，不复制组件）。
 */
@Composable
fun Modifier.chatPanelBackdrop(motion: ChatPanelMotion): Modifier {
    val scheme = MaterialTheme.colorScheme
    val canvas = scheme.background
    val accelerated = LocalView.current.isHardwareAccelerated && android.os.Build.VERSION.SDK_INT >= 31
    val radius = with(LocalDensity.current) { 14.dp.toPx() }
    // Keep the live chat on one layer throughout the transition. Switching among
    // downsampled recordings changes the pixel grid and can reuse stale backdrop frames.
    return then(remember(motion, canvas, accelerated, radius) {
        fun depth() = motion.collapse * motion.amount * (1f - motion.back.value.coerceIn(0f, 1f) * 0.72f)
        fun blur() = motion.amount * (1f - motion.collapse)
        Modifier.graphicsLayer {
            scaleX = 1f - 0.04f * depth()
            scaleY = scaleX
            val px = radius * blur()
            renderEffect = if (accelerated && px >= 0.5f) BlurEffect(px, px, TileMode.Clamp) else null
        }.drawWithContent {
            drawContent()
            drawRect(canvas, alpha = blur() * if (accelerated) 0.34f else 0.8f)
            drawRect(Color.Black, alpha = 0.18f * depth())
        }
    })
}
