package com.glassous.glescompose.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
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
 * - 按压触发按钮时产生轻微微缩回弹（`-0.032f`）；
 * - 展开时锚定右上角，通过弹簧动效向左侧与下方连续变形为圆角卡片（`24.dp → 28.dp`）；
 * - 收起态按钮随进度平滑淡出，菜单行按阶梯错峰淡入并伴随轻微上移；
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
    val motion = remember { Animatable(if (state.expanded) 1f else 0f) }

    LaunchedEffect(state.expanded, pressed) {
        val target = when {
            state.expanded -> 1f
            pressed -> -0.045f
            else -> 0f
        }
        motion.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = if (state.expanded) 0.56f else 0.76f,
                stiffness = if (state.expanded) 320f else 460f,
                visibilityThreshold = 0.002f,
            ),
        )
    }

    BackHandler(enabled = state.expanded) {
        state.dismiss()
    }

    // 收起动画期间保留上一帧展开态的菜单项，避免因外部状态变化导致卡片高度骤变
    var retainedItems by remember { mutableStateOf(items) }
    if (state.expanded) {
        SideEffect { retainedItems = items }
    }
    val displayItems = if (state.expanded) items else retainedItems

    val p = motion.value
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.bodyLarge
    val measurer = rememberTextMeasurer()

    val rowHeight = maxOf(
        LiquidGlassActionMenuDefaults.MinRowHeight,
        with(density) { 26.sp.toDp() + 16.dp },
    )
    val collapsedCorner = capsuleSize.height / 2f
    val cornerRadius = (collapsedCorner.value + (expandedCornerRadius.value - collapsedCorner.value) * p)
        .coerceAtLeast(0f)
        .dp
    val shape = RoundedCornerShape(cornerRadius)
    val buttonsAlpha = smoothFadeOut(p, 0f, 0.32f)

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
        val maxMenuHeight = (maxHeight - topPadding - LiquidGlassActionMenuDefaults.BottomMargin)
            .coerceAtLeast(capsuleSize.height)
        val targetMenuHeight = minOf(rawMenuHeight, maxMenuHeight)

        // 点击菜单外任意位置即收起并消费事件
        if (state.expanded || p > 0.02f) {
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

        val currentWidth = (capsuleSize.width + (menuWidth - capsuleSize.width) * p).coerceAtLeast(0.dp)
        val currentHeight = (capsuleSize.height + (targetMenuHeight - capsuleSize.height) * p).coerceAtLeast(0.dp)
        val clampedProgress = p.coerceIn(0f, 1f)
        val isDark = isDarkSurface()
        val expandedTint = (if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }).copy(alpha = if (isDark) 0.76f else 0.82f)
        val menuTint = lerp(dockGlassTint(), expandedTint, clampedProgress)
        val menuBlurRadius = (14f + 8f * clampedProgress).dp
        val menuRefractionAmount = (22f - 4f * clampedProgress).dp
        val menuOutlineColor = MaterialTheme.colorScheme.outlineVariant.copy(
            alpha = if (isDark) 0.44f else 0.30f,
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = topPadding, end = endPadding)
                .size(width = currentWidth, height = currentHeight)
                .glassSurface(
                    backdrop = backdrop,
                    shape = { shape },
                    tintColor = menuTint,
                    blurRadius = menuBlurRadius,
                    refractionHeight = 12.dp,
                    refractionAmount = menuRefractionAmount,
                    depthEffect = true,
                    chromaticAberration = false,
                )
                .border(0.5.dp, menuOutlineColor, shape)
                .clip(shape),
            contentAlignment = Alignment.TopEnd,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                if (buttonsAlpha > 0f) {
                    Row(
                        modifier = Modifier
                            .requiredSize(capsuleSize.width, capsuleSize.height)
                            .graphicsLayer { alpha = buttonsAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        collapsedContent(state)
                    }
                }

                if (p > 0.18f && displayItems.isNotEmpty()) {
                    val step = if (displayItems.size <= 1) {
                        0f
                    } else {
                        (0.24f / (displayItems.size - 1)).coerceAtMost(0.12f)
                    }
                    Column(
                        modifier = Modifier
                            .wrapContentSize(Alignment.TopEnd, unbounded = true)
                            .requiredSize(menuWidth, targetMenuHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = LiquidGlassActionMenuDefaults.MenuVerticalPadding),
                    ) {
                        displayItems.forEachIndexed { index, item ->
                            val start = 0.18f + index * step
                            ActionMenuRow(
                                item = item,
                                height = rowHeight,
                                progress = p,
                                start = start,
                                endInset = resolvedEndInset,
                                reserveIconSpace = hasAnyIcon,
                                onDismiss = { state.dismiss() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionMenuRow(
    item: LiquidGlassActionMenuItem,
    height: Dp,
    progress: Float,
    start: Float,
    endInset: Dp,
    reserveIconSpace: Boolean,
    onDismiss: () -> Unit,
) {
    val opacity = 1f - smoothFadeOut(progress, start, start + 0.5f)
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
            .graphicsLayer {
                alpha = opacity
                translationY = -12.dp.toPx() * (1f - opacity)
            }
            .clickable(enabled = opacity > 0.6f, onClick = onClick)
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
