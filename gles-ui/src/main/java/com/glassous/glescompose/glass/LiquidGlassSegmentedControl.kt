package com.glassous.glescompose.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.motion.DockSpringSpec
import com.glassous.glescompose.motion.rememberResettableSpring
import kotlin.math.abs
import kotlin.math.roundToInt

private val SegmentPill = RoundedCornerShape(50)

private object SegmentedLensDefaults {
    const val JellySpeed = 8f
    const val JellyStretch = 0.25f
    const val OverDrag = 0.35f
    const val PullLimitRatio = 7f / 32f
    const val PullStretch = 0.5f
    val TrackSpring = DockSpringSpec(stiffness = 12_000f, dampingRatio = 1f)
    val SettleSpring = DockSpringSpec(stiffness = 380f, dampingRatio = 0.66f)
}

private fun segmentedRubberBand(overshoot: Float, limit: Float): Float {
    val pull = 1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)
    return limit * pull * if (overshoot < 0f) -1f else 1f
}

/**
 * 液态玻璃左右切换滑块（分段控件）：胶囊轨道 + 可按住拖动 / 点击的玻璃透镜选中块。
 *
 * 移植自 BetterHRBUST 的主题模式切换器：
 * - 静止时采样 [LocalPageContentBackdrop]，按压时直接折射合成后的轨道和文字；
 * - 物理手感与底部导航坞一致（弹簧追踪 / 回弹、快速滑动速度预测、果冻拉伸、越界橡皮筋、
 *   触感反馈与文字逐像素染色），按压 / 拖动时扩大透明透镜；
 * - 液态玻璃不可用（关闭 [LocalLiquidGlassEnabled] 或 API 30、未提供采样源）时自动回退为
 *   实心材质分段控件。
 *
 * 不透明卡片内部使用时，可用 [rememberSolidColorBackdrop] 提供纯色采样源，例如：
 * ```kotlin
 * CompositionLocalProvider(
 *     LocalPageContentBackdrop provides rememberSolidColorBackdrop(MaterialTheme.colorScheme.background)
 * ) {
 *     LiquidGlassSegmentedControl(...)
 * }
 * ```
 */
@Composable
fun <T> LiquidGlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    liquidGlass: Boolean = true,
    itemDecoration: (@Composable (T) -> Modifier)? = null,
) {
    val backdrop = if (liquidGlass) LocalPageContentBackdrop.current else null
    if (options.isNotEmpty() && backdrop != null && liquidGlassSurfaceAvailable(backdrop)) {
        GlassSegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            modifier = modifier,
            backdrop = backdrop,
            itemDecoration = itemDecoration,
        )
    } else {
        SolidSegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            modifier = modifier,
            itemDecoration = itemDecoration,
        )
    }
}

/** 实心分段控件：材质色轨道 + 主色实心选中块。 */
@Composable
private fun <T> SolidSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    itemDecoration: (@Composable (T) -> Modifier)?,
) {
    Surface(
        modifier = modifier,
        shape = SegmentPill,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val container by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "segmentedContainer",
                )
                val content by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "segmentedContent",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(itemDecoration?.invoke(value) ?: Modifier)
                        .clip(SegmentPill)
                        .background(container)
                        .clickable { if (!isSelected) onSelect(value) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = content,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 液态玻璃分段控件：半透明玻璃轨道 + 可按住拖动 / 点击的玻璃透镜选中块。
 */
@Composable
private fun <T> GlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    backdrop: com.kyant.backdrop.Backdrop,
    itemDecoration: (@Composable (T) -> Modifier)?,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val inset = 4.dp
    val insetPx = with(density) { inset.toPx() }
    val isDark = isDarkSurface()
    // 与底部导航坞护栏色保持一致，适当提高磨砂不透明度以保证下方文字透过时仍清晰
    val trackTintColor = (if (isDark) Color(0xFF222836) else Color.White)
        .copy(alpha = if (isDark) 0.60f else 0.66f)
    // 选中透镜与导航坞选中块同源：primaryContainer 半透明
    val lensTintColor = MaterialTheme.colorScheme.primaryContainer
        .copy(alpha = if (isDark) 0.48f else 0.54f)

    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val lens = rememberResettableSpring(selectedIndex.toFloat())
    val stretch = rememberResettableSpring(0f)
    val pressedIndex = remember { mutableStateListOf<Int?>(null) }
    val lift by animateFloatAsState(
        if (android.os.Build.VERSION.SDK_INT >= 33 && pressedIndex[0] != null) 1f else 0f,
        label = "segmentLift",
    )
    val growth = with(density) { 10.dp.toPx() } * lift

    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOptions by rememberUpdatedState(options)
    val currentOnSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(selectedIndex) {
        if (pressedIndex[0] == null && lens.target != selectedIndex.toFloat()) {
            lens.springTo(selectedIndex.toFloat(), SegmentedLensDefaults.SettleSpring)
        }
    }

    val unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = modifier
            .graphicsLayer {
                if (size.width <= 0f || size.height <= 0f) return@graphicsLayer
                val pull = stretch.value
                scaleX = 1f + abs(pull) / size.width * SegmentedLensDefaults.PullStretch
                translationX = pull
            }
            .pressedLens(lift) { size ->
                val slot = (size.width - 2 * insetPx) / options.size
                val jelly = (abs(lens.velocity) / SegmentedLensDefaults.JellySpeed)
                    .coerceAtMost(1f) * SegmentedLensDefaults.JellyStretch
                val width = (slot + growth * 2) * (1f + jelly)
                val height = (size.height - 2 * insetPx + growth * 2) * (1f - jelly / 2)
                val x = insetPx + (lens.value + 0.5f) * slot
                Rect(x - width / 2, (size.height - height) / 2, x + width / 2, (size.height + height) / 2)
            }
            .pointerInput(options.size) {
                val count = options.size
                val lastIndex = count - 1

                fun indexAt(position: Float): Int = position.roundToInt().coerceIn(0, lastIndex)

                fun positionAt(x: Float, width: Float): Float {
                    val extent = ((width - insetPx * 2f) / count).coerceAtLeast(1f)
                    val raw = (x - insetPx) / extent - 0.5f
                    return when {
                        raw < 0f -> segmentedRubberBand(raw, SegmentedLensDefaults.OverDrag)
                        raw > lastIndex ->
                            lastIndex + segmentedRubberBand(raw - lastIndex, SegmentedLensDefaults.OverDrag)
                        else -> raw
                    }
                }

                fun settleReleasedLens(commit: Boolean) {
                    val index = pressedIndex[0] ?: return
                    pressedIndex[0] = null
                    stretch.springTo(0f, SegmentedLensDefaults.SettleSpring)
                    if (!commit) {
                        lens.springTo(currentSelectedIndex.toFloat(), SegmentedLensDefaults.SettleSpring)
                        return
                    }
                    lens.springTo(index.toFloat(), SegmentedLensDefaults.SettleSpring)
                    if (index != currentSelectedIndex) {
                        currentOnSelect(currentOptions[index].first)
                    }
                }

                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val barWidth = size.width.toFloat()
                        val downX = down.position.x
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var wasDragging = false

                        val pressIndex = indexAt(positionAt(downX, barWidth))
                        pressedIndex[0] = pressIndex
                        lens.springTo(pressIndex.toFloat(), SegmentedLensDefaults.SettleSpring)

                        var released = false
                        while (!released) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                settleReleasedLens(commit = false)
                                break
                            }
                            if (change.changedToUpIgnoreConsumed()) {
                                tracker.addPosition(change.uptimeMillis, change.position)
                                if (wasDragging) {
                                    val anchor = pressedIndex[0] ?: pressIndex
                                    val extent = ((barWidth - insetPx * 2f) / count).coerceAtLeast(1f)
                                    val velocityX = tracker.calculateVelocity().x
                                    val lead = velocityX / extent * 0.1f
                                    val projected = (lens.target + lead)
                                        .roundToInt()
                                        .coerceIn(anchor - 1, anchor + 1)
                                        .coerceIn(0, lastIndex)
                                    if (projected != pressedIndex[0]) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pressedIndex[0] = projected
                                    }
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                settleReleasedLens(commit = true)
                                change.consume()
                                released = true
                                break
                            }
                            if (!change.pressed) {
                                settleReleasedLens(commit = false)
                                released = true
                                break
                            }
                            val positionX = change.position.x
                            val deltaX = positionX - downX
                            tracker.addPosition(change.uptimeMillis, change.position)
                            if (!wasDragging && abs(deltaX) > viewConfiguration.touchSlop) {
                                wasDragging = true
                            }
                            if (wasDragging) {
                                val overshoot = positionX - positionX.coerceIn(0f, barWidth)
                                stretch.springTo(
                                    segmentedRubberBand(
                                        overshoot,
                                        minOf(size.width, size.height) * SegmentedLensDefaults.PullLimitRatio,
                                    ),
                                    SegmentedLensDefaults.TrackSpring,
                                )
                                val position = positionAt(positionX, barWidth)
                                lens.springTo(position, SegmentedLensDefaults.TrackSpring)
                                val index = indexAt(position)
                                if (index != pressedIndex[0]) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pressedIndex[0] = index
                                }
                            }
                            change.consume()
                        }
                    }
                }
            },
    ) {
        // ① 玻璃轨道
        Box(
            modifier = Modifier
                .matchParentSize()
                .glassSurface(
                    backdrop = backdrop,
                    shape = { SegmentPill },
                    tintColor = trackTintColor,
                    blurRadius = 14.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 20.dp,
                    depthEffect = true,
                    chromaticAberration = false,
                ),
        )
        // ② 玻璃透镜（独立层级，跟随弹簧位置与速度果冻形变，按压时淡出填充）
        Box(modifier = Modifier.matchParentSize().padding(inset)) {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val slotWidthPx = constraints.maxWidth.toFloat() / options.size.coerceAtLeast(1)
                        val heightPx = constraints.maxHeight.toFloat()
                        val jelly = (abs(lens.velocity) / SegmentedLensDefaults.JellySpeed)
                            .coerceAtMost(1f) * SegmentedLensDefaults.JellyStretch
                        val width = slotWidthPx * (1f + jelly)
                        val height = heightPx * (1f - jelly / 2f)
                        val left = (lens.value + 0.5f) * slotWidthPx - width / 2f
                        val top = (heightPx - height) / 2f
                        val placeable = measurable.measure(
                            Constraints.fixed(
                                width = width.roundToInt().coerceAtLeast(0),
                                height = height.roundToInt().coerceAtLeast(0),
                            ),
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(left.roundToInt(), top.roundToInt())
                        }
                    }
                    .graphicsLayer { alpha = 1f - lift }
                    .glassSurface(
                        backdrop = backdrop,
                        shape = { SegmentPill },
                        tintColor = lensTintColor,
                        blurRadius = 14.dp,
                        refractionHeight = 10.dp,
                        refractionAmount = 20.dp,
                        depthEffect = true,
                        chromaticAberration = false,
                    ),
            )
        }
        // ③ 文字层：透镜外渲染未选中色，透镜内逐像素裁剪染色为主容器色
        Row(
            modifier = Modifier.padding(inset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, (value, label) ->
                val isSelected = value == selected
                val tintPaint = remember { Paint() }
                val tintFilter = remember(selectedTextColor) {
                    ColorFilter.tint(selectedTextColor, BlendMode.SrcIn)
                }
                val lensPath = remember { Path() }
                val outsidePath = remember { Path() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(itemDecoration?.invoke(value) ?: Modifier)
                        .semantics {
                            role = Role.Tab
                            semanticsSelected = isSelected
                        }
                        .drawWithContent {
                            val width = size.width
                            val height = size.height
                            if (width <= 0f || height <= 0f) {
                                drawContent()
                                return@drawWithContent
                            }
                            val position = lens.value - index
                            val jelly = (abs(lens.velocity) / SegmentedLensDefaults.JellySpeed)
                                .coerceAtMost(1f) * SegmentedLensDefaults.JellyStretch
                            val lensWidth = (width + growth * 2) * (1f + jelly)
                            val lensHeight = (height + growth * 2) * (1f - jelly / 2f)
                            val lensLeft = (position + 0.5f) * width - lensWidth / 2f
                            val lensTop = (height - lensHeight) / 2f

                            if (lensLeft >= width || lensLeft + lensWidth <= 0f) {
                                drawContent()
                                return@drawWithContent
                            }

                            lensPath.reset()
                            lensPath.addRoundRect(
                                RoundRect(
                                    rect = Rect(
                                        lensLeft,
                                        lensTop,
                                        lensLeft + lensWidth,
                                        lensTop + lensHeight,
                                    ),
                                    cornerRadius = CornerRadius(minOf(lensWidth, lensHeight) / 2f),
                                ),
                            )

                            outsidePath.reset()
                            outsidePath.fillType = PathFillType.EvenOdd
                            outsidePath.addRect(Rect(Offset.Zero, size))
                            outsidePath.addPath(lensPath)
                            clipPath(outsidePath) {
                                this@drawWithContent.drawContent()
                            }

                            tintPaint.colorFilter = tintFilter
                            val canvas = drawContext.canvas
                            canvas.saveLayer(Rect(Offset.Zero, size), tintPaint)
                            clipPath(lensPath) {
                                this@drawWithContent.drawContent()
                            }
                            canvas.restore()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = unselectedTextColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
