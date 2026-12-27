package com.glassous.glescompose.glass

import androidx.activity.compose.BackHandler
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop

/**
 * 液态玻璃右上角呼出菜单的默认值。
 */
object LiquidGlassActionMenuDefaults {
    val CapsuleWidth: Dp = 96.dp
    val CapsuleHeight: Dp = 48.dp
    val CapsuleSize: DpSize = DpSize(CapsuleWidth, CapsuleHeight)
    val ExpandedCornerRadius: Dp = 28.dp
    val MinRowHeight: Dp = 52.dp
    val MenuHorizontalInset: Dp = 22.dp
    val MenuVerticalPadding: Dp = 6.dp
    val IconSize: Dp = 20.dp
    val IconGap: Dp = 12.dp
    val SwitchWidth: Dp = 54.dp
    val SwitchGap: Dp = 18.dp
    val HorizontalMargin: Dp = 48.dp
    val BottomMargin: Dp = 12.dp
    val MenuTopOffset: Dp = 6.dp
}

/**
 * 液态玻璃呼出菜单的展开与按压状态。
 */
@Stable
class LiquidGlassActionMenuState internal constructor(
    initialExpanded: Boolean,
) {
    var expanded by mutableStateOf(initialExpanded)
        internal set

    /** 绑定到收起态触发按钮上，用于在展开前产生轻按缩放回弹。 */
    val triggerInteractionSource: MutableInteractionSource = MutableInteractionSource()

    fun expand() {
        expanded = true
    }

    fun dismiss() {
        expanded = false
    }

    fun toggle() {
        expanded = !expanded
    }
}

/**
 * 创建并记住 [LiquidGlassActionMenuState]。
 */
@Composable
fun rememberLiquidGlassActionMenuState(
    initialExpanded: Boolean = false,
): LiquidGlassActionMenuState = remember { LiquidGlassActionMenuState(initialExpanded) }

/**
 * 呼出卡片菜单项（中性数据结构，不包含业务文案）。
 */
@Immutable
sealed interface LiquidGlassActionMenuItem {
    val label: String

    /** 点击后执行回调并可选自动收起菜单。 */
    data class Action(
        override val label: String,
        val dismissOnClick: Boolean = true,
        val onClick: () -> Unit,
        val icon: ImageVector? = null,
    ) : LiquidGlassActionMenuItem

    /** 带液态玻璃开关的行；点击整行或开关均可切换状态，默认不收起菜单。 */
    data class Toggle(
        override val label: String,
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
    ) : LiquidGlassActionMenuItem
}

/**
 * 右上角液态玻璃呼出卡片转场容器：
 * - 收起态为一个紧凑的液态玻璃胶囊（默认 `96.dp × 48.dp`），可放入操作图标与“更多”触发按钮；
 * - 玻璃胶囊与卡片以液滴轮廓融合，内容整体缩放、模糊并淡入；
 * - 收起时先淡出内容，再将卡片吸回胶囊；
 * - 支持系统返回键与点击菜单外部区域自动收起，菜单超高时自动启用纵向滚动。
 *
 * 请将该组件置于覆盖页面内容的 `Box(Modifier.fillMaxSize())` 中，以便外部点击拦截层生效。
 *
 * @param items 展开后的菜单项列表，支持普通操作行与带 [LiquidGlassSwitch] 的开关行。
 * @param backdrop 供液态玻璃采样与折射的背景源；为空或关闭液态玻璃时自动回退纯色表面。
 * @param modifier 应用于覆盖根容器的修饰符。
 * @param state 展开与按压状态控制器。
 * @param topPadding 菜单距容器顶部的偏移（通常为状态栏高度 + 间距）。
 * @param endPadding 菜单距容器右侧的偏移。
 * @param capsuleSize 收起态胶囊尺寸，默认 `96.dp × 48.dp`。
 * @param menuEndInset 展开后菜单行的右侧内间距，默认与左侧 [LiquidGlassActionMenuDefaults.MenuHorizontalInset] 一致。
 * @param collapsedContent 收起态胶囊内的按钮插槽；触发按钮请绑定 `state.triggerInteractionSource`。
 */
@Composable
fun LiquidGlassActionMenuOverlay(
    items: List<LiquidGlassActionMenuItem>,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    state: LiquidGlassActionMenuState = rememberLiquidGlassActionMenuState(),
    topPadding: Dp = 16.dp,
    endPadding: Dp = 24.dp,
    capsuleSize: DpSize = LiquidGlassActionMenuDefaults.CapsuleSize,
    expandedCornerRadius: Dp = LiquidGlassActionMenuDefaults.ExpandedCornerRadius,
    menuEndInset: Dp = LiquidGlassActionMenuDefaults.MenuHorizontalInset,
    collapsedContent: @Composable RowScope.(LiquidGlassActionMenuState) -> Unit,
) {
    val pressed by state.triggerInteractionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed && !state.expanded) 0.968f else 1f,
        spring(dampingRatio = 0.76f, stiffness = 460f),
    )

    BackHandler(enabled = state.expanded) {
        state.dismiss()
    }

    // 收起动画期间保留上一帧展开态的菜单项，避免因外部状态变化导致卡片高度骤变
    var retainedItems by remember { mutableStateOf(items) }
    if (state.expanded) {
        SideEffect { retainedItems = items }
    }
    val displayItems = if (state.expanded) items else retainedItems

    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.bodyLarge
    val measurer = rememberTextMeasurer()

    val rowHeight = maxOf(
        LiquidGlassActionMenuDefaults.MinRowHeight,
        with(density) { 26.sp.toDp() + 16.dp },
    )
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxMenuWidth = (maxWidth - LiquidGlassActionMenuDefaults.HorizontalMargin)
            .coerceAtLeast(capsuleSize.width)
        val resolvedEndInset = maxOf(menuEndInset, 0.dp)
        val hasAnyIcon = displayItems.any { it is LiquidGlassActionMenuItem.Action && it.icon != null }
        val iconReserve = if (hasAnyIcon) {
            LiquidGlassActionMenuDefaults.IconSize + LiquidGlassActionMenuDefaults.IconGap
        } else {
            0.dp
        }
        val menuWidth = remember(displayItems, measurer, labelStyle, maxMenuWidth, density, resolvedEndInset, iconReserve) {
            with(density) {
                val maxContentWidth = displayItems.maxOfOrNull { item ->
                    val labelWidth = measurer.measure(
                        text = item.label,
                        style = labelStyle,
                        softWrap = false,
                    ).size.width.toDp()
                    when (item) {
                        is LiquidGlassActionMenuItem.Action -> labelWidth + iconReserve
                        is LiquidGlassActionMenuItem.Toggle ->
                            labelWidth + LiquidGlassActionMenuDefaults.SwitchGap +
                                LiquidGlassActionMenuDefaults.SwitchWidth
                    }
                } ?: 0.dp
                (maxContentWidth + LiquidGlassActionMenuDefaults.MenuHorizontalInset + resolvedEndInset + 1.dp)
                    .coerceIn(capsuleSize.width, maxMenuWidth)
            }
        }
        val rawMenuHeight = rowHeight * displayItems.size +
            LiquidGlassActionMenuDefaults.MenuVerticalPadding * 2
        val menuTop = LiquidGlassActionMenuDefaults.MenuTopOffset
        val maxMenuHeight = (maxHeight - topPadding - menuTop - LiquidGlassActionMenuDefaults.BottomMargin)
            .coerceAtLeast(capsuleSize.height)
        val targetMenuHeight = minOf(rawMenuHeight, maxMenuHeight)

        val motion = remember(capsuleSize, menuWidth, targetMenuHeight, expandedCornerRadius) {
            ActionMenuMotion(
                Size(capsuleSize.width.value, capsuleSize.height.value),
                Size(menuWidth.value, targetMenuHeight.value),
                expandedCornerRadius.value,
                menuTop.value,
            )
        }
        var previousExpanded by remember { mutableStateOf(state.expanded) }
        var frame by remember(motion) {
            mutableStateOf(if (previousExpanded) motion.opened else motion.closed)
        }
        LaunchedEffect(motion, state.expanded) {
            val opening = state.expanded
            previousExpanded = opening
            val from = frame
            if (from == (if (opening) motion.opened else motion.closed)) return@LaunchedEffect
            val duration = if (opening) OpenMillis else CloseMillis
            animate(0f, duration.toFloat(), animationSpec = tween(duration, easing = LinearEasing)) { ms, _ ->
                frame = if (opening) motion.open(ms, from) else motion.close(ms, from)
            }
        }
        val closed = frame == motion.closed
        val plateOnly = frame == motion.opened || frame.containsDrop()
        // 点击菜单外任意位置即收起并消费事件
        if (state.expanded || !closed) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.any { it.pressed && !it.previousPressed }) {
                                    state.dismiss()
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }

        val plate = frame.plate
        val drop = frame.drop
        val bounds = when {
            closed -> drop
            plateOnly -> plate
            else -> Rect(
                minOf(plate.left, drop.left), minOf(plate.top, drop.top),
                maxOf(plate.right, drop.right), maxOf(plate.bottom, drop.bottom),
            ).inflate(frame.blend / 4)
        }
        val shape = when {
            closed -> RoundedCornerShape(50)
            plateOnly -> RoundedCornerShape(frame.radius.dp)
            else -> remember(frame) { ActionMenuShape(frame, bounds) }
        }
        val clampedProgress = frame.tint
        val isDark = isDarkSurface()
        val expandedTint = (if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }).copy(alpha = if (isDark) 0.76f else 0.82f)
        val menuTint = lerp(dockGlassTint(), expandedTint, clampedProgress)
        val menuBlurRadius = (4f + 18f * clampedProgress).dp
        val menuRefractionAmount = (32f - 14f * clampedProgress).dp

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(
                    x = bounds.right.dp - endPadding - capsuleSize.width / 2,
                    y = topPadding + capsuleSize.height / 2 + bounds.top.dp,
                )
                .wrapContentSize(Alignment.TopEnd, unbounded = true)
                .requiredSize(bounds.width.dp, bounds.height.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .glassSurface(
                    backdrop = backdrop,
                    shape = { shape },
                    tintColor = menuTint,
                    blurRadius = menuBlurRadius,
                    refractionHeight = 16.dp,
                    refractionAmount = menuRefractionAmount,
                    depthEffect = false,
                    chromaticAberration = false,
                    edgeSamplingMargin = true,
                )
                .clip(shape),
            contentAlignment = Alignment.TopEnd,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                if (frame.glyphs > 0f) {
                    Row(
                        modifier = Modifier
                            .offset((drop.center.x - bounds.right).dp + capsuleSize.width / 2,
                                (drop.center.y - bounds.top).dp - capsuleSize.height / 2)
                            .wrapContentSize(Alignment.TopEnd, unbounded = true)
                            .requiredSize(capsuleSize.width, capsuleSize.height)
                            .graphicsLayer {
                                alpha = frame.glyphs
                                scaleX = drop.width / capsuleSize.width.value
                                scaleY = drop.height / capsuleSize.height.value
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        collapsedContent(state)
                    }
                }

                if (frame.content > 0f && displayItems.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .offset((plate.center.x - bounds.right).dp + menuWidth / 2,
                                (plate.center.y - bounds.top).dp - targetMenuHeight / 2)
                            .wrapContentSize(Alignment.TopEnd, unbounded = true)
                            .requiredSize(menuWidth, targetMenuHeight)
                            .graphicsLayer {
                                alpha = frame.content
                                scaleX = plate.width / menuWidth.value
                                scaleY = scaleX
                                renderEffect = if (Build.VERSION.SDK_INT >= 31 && frame.blur > 0.1f) {
                                    val radius = frame.blur.dp.toPx()
                                    BlurEffect(radius, radius)
                                } else null
                            }
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = LiquidGlassActionMenuDefaults.MenuVerticalPadding),
                    ) {
                        displayItems.forEach { item ->
                            ActionMenuRow(
                                item = item,
                                height = rowHeight,
                                endInset = resolvedEndInset,
                                reserveIconSpace = hasAnyIcon,
                                onDismiss = { state.dismiss() },
                            )
                        }
                    }
                }
            }
            // Block taps on fading controls, including the switch's own gesture handler.
            if (!closed && (!state.expanded || frame.content < 0.6f)) {
                Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                })
            }
        }
    }
}

@Composable
private fun ActionMenuRow(
    item: LiquidGlassActionMenuItem,
    height: Dp,
    endInset: Dp,
    reserveIconSpace: Boolean,
    onDismiss: () -> Unit,
) {
    val onClick: () -> Unit = when (item) {
        is LiquidGlassActionMenuItem.Action -> {
            {
                if (item.dismissOnClick) onDismiss()
                item.onClick()
            }
        }
        is LiquidGlassActionMenuItem.Toggle -> {
            { item.onCheckedChange(!item.checked) }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clickable(onClick = onClick)
            .padding(start = LiquidGlassActionMenuDefaults.MenuHorizontalInset, end = endInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item is LiquidGlassActionMenuItem.Action && reserveIconSpace) {
            if (item.icon != null) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = LocalContentColor.current.copy(alpha = 0.9f),
                    modifier = Modifier.size(LiquidGlassActionMenuDefaults.IconSize),
                )
            } else {
                Spacer(Modifier.size(LiquidGlassActionMenuDefaults.IconSize))
            }
            Spacer(Modifier.width(LiquidGlassActionMenuDefaults.IconGap))
        }
        Text(
            text = item.label,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
        )
        if (item is LiquidGlassActionMenuItem.Toggle) {
            Spacer(Modifier.width(LiquidGlassActionMenuDefaults.SwitchGap))
            LiquidGlassSwitch(
                checked = item.checked,
                onCheckedChange = item.onCheckedChange,
                modifier = Modifier.width(LiquidGlassActionMenuDefaults.SwitchWidth),
            )
        }
    }
}

/** Smoothstep fade from 1 at [start] to 0 at [end]. */
internal fun smoothFadeOut(value: Float, start: Float, end: Float): Float {
    val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return 1f - t * t * (3f - 2f * t)
}
