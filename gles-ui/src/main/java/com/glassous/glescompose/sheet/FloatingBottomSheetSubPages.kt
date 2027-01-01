package com.glassous.glescompose.sheet

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.glass.SheetGlassSurface
import com.glassous.glescompose.motion.GlesMotion
import com.glassous.glescompose.motion.pressClickable
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * 悬浮 BottomSheet 内的多级子页面转场容器（适配平滑高度切换与预测性返回手势）。
 *
 * 特性：
 * - 位于子页面（`page != rootPage`）时自动接管系统预测性返回：跟手横向平移与渐隐，
 *   取消时弹簧回弹，提交时回调 [onBack] 返回上一级；
 * - 位于根页面时自动释放返回拦截，交由外层 [FloatingBottomSheet] 处理关闭手势；
 * - 使用 `AnimatedContent` + `SizeTransform(clip = false)` 实现不同高度子页面之间的平滑高度过渡；
 * - 前进、返回与预测性返回提交三种方向均具备独立滑入滑出与淡入淡出曲线。
 */
@Composable
fun <T> FloatingBottomSheetScope.FloatingSheetSubPageHost(
    page: T,
    rootPage: T,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isForward: (initial: T, target: T) -> Boolean = { initial, target ->
        when {
            target == rootPage -> false
            initial == rootPage -> true
            initial is Enum<*> && target is Enum<*> -> target.ordinal > initial.ordinal
            else -> true
        }
    },
    content: @Composable AnimatedVisibilityScope.(page: T) -> Unit,
) {
    val isRoot = page == rootPage
    val subPageBackProgress = remember { Animatable(0f) }
    var subPageSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var committedViaPredictiveBack by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        if (!isRoot) {
            subPageBackProgress.snapTo(0f)
            committedViaPredictiveBack = false
        }
    }

    PredictiveBackHandler(enabled = !isRoot) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                subPageSwipeEdge = backEvent.swipeEdge
                subPageBackProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            committedViaPredictiveBack = true
            onBack()
        } catch (_: CancellationException) {
            subPageBackProgress.animateTo(0f, GlesMotion.springSnappy)
        }
    }

    AnimatedContent(
        targetState = page,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            val forward = isForward(initialState, targetState)
            val swipeDir = if (subPageSwipeEdge == BackEventCompat.EDGE_LEFT) 1 else -1
            val contentTransform = when {
                committedViaPredictiveBack && !forward -> {
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 220, easing = GlesMotion.EmphasizedDecelerate),
                    ) { (-swipeDir * it * 0.14f).roundToInt() } +
                        fadeIn(tween(durationMillis = 180, easing = GlesMotion.EmphasizedDecelerate)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 180, easing = GlesMotion.EmphasizedAccelerate),
                            ) { (swipeDir * it * 0.16f).roundToInt() } +
                                fadeOut(tween(durationMillis = 160, easing = GlesMotion.EmphasizedAccelerate)),
                        )
                }
                forward -> {
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 180, easing = GlesMotion.EmphasizedDecelerate),
                    ) { (it * 0.18f).roundToInt() } +
                        fadeIn(tween(durationMillis = 150)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 120, easing = GlesMotion.EmphasizedAccelerate),
                            ) { -(it * 0.12f).roundToInt() } +
                                fadeOut(tween(durationMillis = 100)),
                        )
                }
                else -> {
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 180, easing = GlesMotion.EmphasizedDecelerate),
                    ) { -(it * 0.18f).roundToInt() } +
                        fadeIn(tween(durationMillis = 150)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(durationMillis = 120, easing = GlesMotion.EmphasizedAccelerate),
                            ) { (it * 0.12f).roundToInt() } +
                                fadeOut(tween(durationMillis = 100)),
                        )
                }
            }
            contentTransform using SizeTransform(clip = false) { _, _ ->
                tween(durationMillis = 300, easing = GlesMotion.EmphasizedDecelerate)
            }
        },
        label = "floatingSheetSubPage",
    ) { currentPage ->
        Box(
            modifier = Modifier.graphicsLayer {
                val p = if (currentPage != rootPage) subPageBackProgress.value else 0f
                val edgeDir = if (subPageSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                translationX = edgeDir * 32.dp.toPx() * p
                alpha = (1f - 0.45f * p).coerceIn(0f, 1f)
            },
        ) {
            content(currentPage)
        }
    }
}

/**
 * 悬浮 BottomSheet 二级页面头部栏（返回按钮 + 标题 + 可选右侧槽位）。
 */
@Composable
fun FloatingSheetSubPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().then(LocalSheetHeaderDrag.current),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(
            onClick = onBack,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/**
 * 悬浮 BottomSheet 内的分组菜单行：自动适配玻璃材质与同心圆角，支持高亮与箭头指示。
 */
@Composable
fun FloatingSheetMenuRow(
    icon: @Composable () -> Unit,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    highlighted: Boolean = false,
    showArrow: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedColor = if (highlighted) scheme.primaryContainer else containerColor
    val borderColor = if (highlighted) {
        scheme.primary.copy(alpha = 0.35f)
    } else {
        scheme.outlineVariant.copy(alpha = 0.35f)
    }
    SheetGlassSurface(
        shape = shape,
        color = resolvedColor,
        contentColor = if (highlighted) scheme.onPrimaryContainer else scheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, borderColor, shape)
            .clip(shape)
            .pressClickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (highlighted) {
                            scheme.onPrimaryContainer.copy(alpha = 0.78f)
                        } else {
                            scheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showArrow) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
