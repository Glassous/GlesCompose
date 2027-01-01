package com.glassous.glescompose.glass

import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.glassous.glescompose.motion.DockSpringSpec
import com.glassous.glescompose.motion.rememberResettableSpring
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlin.math.abs
import kotlin.math.roundToInt

private object LiquidGlassSliderDefaults {
    val ContainerHeight = 40.dp
    val TrackHeight = 6.dp
    val ThumbWidthRest = 38.dp
    val ThumbHeightRest = 24.dp
    val ThumbWidthPressed = 60.dp
    val ThumbHeightPressed = 38.dp
    val TickSize = 3.dp
    val DarkActiveIndigo = Color(0xFF6366F1)

    const val JellySpeed = 7f
    const val JellyStretch = 0.16f
    const val PullLimitRatio = 0.032f
    const val PullStretch = 0.45f

    val TrackSpring = DockSpringSpec(stiffness = 12_000f, dampingRatio = 1f)
    val SettleSpring = DockSpringSpec(stiffness = 440f, dampingRatio = 0.72f)
}

/** 将 [value] 按 [valueRange] 归一化到 `0f..1f`。 */
internal fun sliderValueToFraction(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
): Float {
    val span = valueRange.endInclusive - valueRange.start
    if (span <= 0f) return 0f
    return ((value - valueRange.start) / span).coerceIn(0f, 1f)
}

/** 将 `0f..1f` 的比例还原为 [valueRange] 内的值。 */
internal fun sliderFractionToValue(
    fraction: Float,
    valueRange: ClosedFloatingPointRange<Float>,
): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    return valueRange.start + clamped * (valueRange.endInclusive - valueRange.start)
}

/** 当 [steps] 大于 0 时，将比例吸附到最近的离散刻度（共 `steps + 2` 个位置）。 */
internal fun snapSliderFraction(fraction: Float, steps: Int): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    if (steps <= 0) return clamped
    val intervals = steps + 1
    return (clamped * intervals).roundToInt().toFloat() / intervals
}

/** 越界拖拽的橡皮筋阻尼位移，渐近收敛于 `±limit`。 */
internal fun sliderRubberBand(overshoot: Float, limit: Float): Float {
    if (limit <= 0f || overshoot == 0f) return 0f
    val pull = 1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)
    return limit * pull * if (overshoot < 0f) -1f else 1f
}

/**
 * 液态玻璃滑块默认激活态轨道颜色：浅色使用主题 `primary`，深色使用靛蓝 `#6366F1`（与 [LiquidGlassSwitch] 一致）。
 */
@Composable
fun defaultLiquidGlassSliderActiveColor(): Color =
    if (isDarkSurface()) LiquidGlassSliderDefaults.DarkActiveIndigo else MaterialTheme.colorScheme.primary

/**
 * 液态玻璃滑块默认未激活态轨道颜色。
 */
@Composable
fun defaultLiquidGlassSliderInactiveColor(): Color {
    val isDark = isDarkSurface()
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        liquidGlassEnabled && isDark -> Color(0xFF787880).copy(alpha = 0.34f)
        liquidGlassEnabled -> Color(0xFF787880).copy(alpha = 0.20f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
}

/**
 * iOS Liquid Glass 风格自定义滑块：
 * - 自包含轨道采样源（`layerBackdrop` + `drawBackdrop`），放在不透明卡片内部也无需额外提供
 *   [LocalPageContentBackdrop]，滑块透镜直接实时折射下方已激活/未激活轨道分界线与刻度点；
 * - 按住或拖拽时，胶囊滑块以中心为基准对称扩大并抬离轨道，降低白色着色露出清晰玻璃折射；
 * - 支持快速拖拽果冻拉伸、两端越界橡皮筋回弹、`steps` 离散刻度吸附及触感反馈；
 * - 兼容垂直滚动容器（未超过 `touchSlop` 且以纵向位移为主时不抢占滚动手势）；
 * - 关闭液态玻璃（节能模式）或低版本系统（API 30）自动降级为同比例实心材质滑块。
 */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color = defaultLiquidGlassSliderActiveColor(),
    inactiveTrackColor: Color = defaultLiquidGlassSliderInactiveColor(),
    thumbTintColor: Color = Color.White,
) {
    val isDark = isDarkSurface()
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val canUseLens = liquidGlassEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current

    val currentValue by rememberUpdatedState(value)
    val currentRange by rememberUpdatedState(valueRange)
    val currentSteps by rememberUpdatedState(steps)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val rawFraction = snapSliderFraction(sliderValueToFraction(value, valueRange), steps)
    val thumbFraction = rememberResettableSpring(rawFraction)
    val trackStretch = rememberResettableSpring(0f)
    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(rawFraction) {
        if (!isDragging && abs(thumbFraction.target - rawFraction) > 0.0005f) {
            thumbFraction.springTo(rawFraction, LiquidGlassSliderDefaults.SettleSpring)
        }
    }

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 540f),
        label = "sliderPress",
    )

    val thumbElevation by animateDpAsState(
        targetValue = if (isPressed && enabled) 10.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "sliderThumbElevation",
    )

    val trackBackdrop = if (liquidGlassEnabled) rememberLayerBackdrop() else null
    val trackBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)

    val horizontalThumbPad = LiquidGlassSliderDefaults.ThumbWidthRest / 2f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(LiquidGlassSliderDefaults.ContainerHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps.coerceAtLeast(0),
                )
                if (!enabled) {
                    disabled()
                }
                setProgress(
                    action = { targetValue ->
                        val nextFraction = snapSliderFraction(
                            sliderValueToFraction(targetValue, valueRange),
                            steps,
                        )
                        val snappedValue = sliderFractionToValue(nextFraction, valueRange)
                        if (snappedValue != currentValue) {
                            currentOnValueChange(snappedValue)
                            currentOnFinished?.invoke()
                            true
                        } else {
                            false
                        }
                    },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val halfRestThumbPx = with(density) { horizontalThumbPad.toPx() }
                val pullLimitPx = size.width.toFloat().coerceAtLeast(1f) * LiquidGlassSliderDefaults.PullLimitRatio

                fun fractionForX(x: Float): Float {
                    val travel = (size.width - halfRestThumbPx * 2f).coerceAtLeast(1f)
                    return (x - halfRestThumbPx) / travel
                }

                fun emitValue(raw: Float, lastEmittedStep: Int?): Int? {
                    val snapped = snapSliderFraction(raw, currentSteps)
                    val emitted = sliderFractionToValue(snapped, currentRange)
                    val currentStep = if (currentSteps > 0) {
                        (snapped * (currentSteps + 1)).roundToInt()
                    } else {
                        when {
                            raw <= 0f -> 0
                            raw >= 1f -> 1
                            else -> null
                        }
                    }
                    if (currentStep != null && currentStep != lastEmittedStep) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (abs(emitted - currentValue) > 0.0001f || (raw in 0f..1f && currentStep != lastEmittedStep)) {
                        currentOnValueChange(emitted)
                    }
                    return currentStep
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    val startY = down.position.y
                    var dragging = false
                    var lastStep: Int? = null
                    var abortedForScroll = false

                    isPressed = true

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null) {
                            isPressed = false
                            isDragging = false
                            trackStretch.springTo(0f, LiquidGlassSliderDefaults.SettleSpring)
                            break
                        }

                        if (!change.pressed) {
                            isPressed = false
                            if (dragging) {
                                change.consume()
                                isDragging = false
                                val snapped = snapSliderFraction(fractionForX(change.position.x), currentSteps)
                                thumbFraction.springTo(snapped, LiquidGlassSliderDefaults.SettleSpring)
                                trackStretch.springTo(0f, LiquidGlassSliderDefaults.SettleSpring)
                                currentOnFinished?.invoke()
                            } else if (!abortedForScroll) {
                                change.consume()
                                val raw = fractionForX(change.position.x)
                                val snapped = snapSliderFraction(raw, currentSteps)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                thumbFraction.springTo(snapped, LiquidGlassSliderDefaults.SettleSpring)
                                val targetVal = sliderFractionToValue(snapped, currentRange)
                                currentOnValueChange(targetVal)
                                currentOnFinished?.invoke()
                            }
                            break
                        }

                        if (abortedForScroll) continue

                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (!dragging) {
                            val dist = maxOf(abs(dx), abs(dy))
                            if (dist > viewConfig.touchSlop) {
                                if (abs(dy) > abs(dx) * 1.15f) {
                                    // 让位给外层垂直滚动
                                    abortedForScroll = true
                                    isPressed = false
                                } else {
                                    dragging = true
                                    isDragging = true
                                    change.consume()
                                    val raw = fractionForX(change.position.x)
                                    val snapped = snapSliderFraction(raw, currentSteps)
                                    thumbFraction.springTo(snapped, LiquidGlassSliderDefaults.TrackSpring)
                                    lastStep = emitValue(raw, lastStep)
                                }
                            }
                        } else {
                            change.consume()
                            val raw = fractionForX(change.position.x)
                            val clamped = raw.coerceIn(0f, 1f)
                            val overshootPx = when {
                                raw < 0f -> raw * size.width
                                raw > 1f -> (raw - 1f) * size.width
                                else -> 0f
                            }
                            trackStretch.springTo(
                                sliderRubberBand(overshootPx, pullLimitPx),
                                LiquidGlassSliderDefaults.TrackSpring,
                            )
                            val visualTarget = snapSliderFraction(clamped, currentSteps)
                            thumbFraction.springTo(visualTarget, LiquidGlassSliderDefaults.TrackSpring)
                            lastStep = emitValue(raw, lastStep)
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { LiquidGlassSliderDefaults.ContainerHeight.toPx() }
        val restThumbWidthPx = with(density) { LiquidGlassSliderDefaults.ThumbWidthRest.toPx() }
        val travelPx = (totalWidthPx - restThumbWidthPx).coerceAtLeast(1f)

        val currentVisualFraction = thumbFraction.value.coerceIn(0f, 1f)
        val jelly = (abs(thumbFraction.velocity) / LiquidGlassSliderDefaults.JellySpeed)
            .coerceAtMost(1f) * LiquidGlassSliderDefaults.JellyStretch

        val baseThumbWidth = lerp(
            LiquidGlassSliderDefaults.ThumbWidthRest,
            LiquidGlassSliderDefaults.ThumbWidthPressed,
            pressProgress,
        )
        val baseThumbHeight = lerp(
            LiquidGlassSliderDefaults.ThumbHeightRest,
            LiquidGlassSliderDefaults.ThumbHeightPressed,
            pressProgress,
        )
        val thumbWidth = baseThumbWidth * (1f + jelly)
        val thumbHeight = baseThumbHeight * (1f - jelly * 0.35f)
        val thumbWidthPx = with(density) { thumbWidth.toPx() }
        val thumbHeightPx = with(density) { thumbHeight.toPx() }

        val thumbCenterX = restThumbWidthPx / 2f + currentVisualFraction * travelPx
        val thumbOffsetX = (thumbCenterX - thumbWidthPx / 2f).roundToInt()
        val thumbOffsetY = ((containerHeightPx - thumbHeightPx) / 2f).roundToInt()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(LiquidGlassSliderDefaults.ContainerHeight)
                .graphicsLayer {
                    val pull = trackStretch.value
                    translationX = pull
                    if (size.width > 0f) {
                        scaleX = 1f + abs(pull) / size.width * LiquidGlassSliderDefaults.PullStretch
                    }
                }
                .pressedLens(if (canUseLens) pressProgress else 0f, LensProfile.Slider) { size ->
                    val top = (size.height - thumbHeightPx) / 2f
                    Rect(thumbCenterX - thumbWidthPx / 2f, top, thumbCenterX + thumbWidthPx / 2f, top + thumbHeightPx)
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            // ① 轨道层：独立兄弟节点，向 trackBackdrop 导出渲染结果供滑块透镜实时采样
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(LiquidGlassSliderDefaults.ContainerHeight)
                    .let { base ->
                        if (trackBackdrop != null) base.layerBackdrop(trackBackdrop) else base
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalThumbPad / 2f)
                        .height(LiquidGlassSliderDefaults.TrackHeight)
                        .clip(CircleShape)
                        .background(inactiveTrackColor)
                        .border(width = 0.5.dp, color = trackBorderColor, shape = CircleShape),
                ) {
                    // 激活进度填充（从左端延伸至滑块中心）
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(
                                fraction = if (totalWidthPx > 0f) {
                                    val innerPadPx = with(density) { (horizontalThumbPad / 2f).toPx() }
                                    val innerWidthPx = (totalWidthPx - innerPadPx * 2f).coerceAtLeast(1f)
                                    ((thumbCenterX - innerPadPx) / innerWidthPx).coerceIn(0f, 1f)
                                } else {
                                    currentVisualFraction
                                },
                            )
                            .clip(CircleShape)
                            .background(activeTrackColor),
                    )
                    // 离散刻度点（仅 steps > 0 时绘制，会被滑块玻璃透镜折射）
                    if (steps > 0) {
                        val tickPx = with(density) { LiquidGlassSliderDefaults.TickSize.toPx() }
                        val innerPadPx = with(density) { (horizontalThumbPad / 2f).toPx() }
                        val innerWidthPx = (totalWidthPx - innerPadPx * 2f).coerceAtLeast(1f)
                        val intervals = steps + 1
                        for (i in 1 until intervals) {
                            val tickFraction = i.toFloat() / intervals
                            val tickCenterX = restThumbWidthPx / 2f + tickFraction * travelPx - innerPadPx
                            val tickLeft = (tickCenterX - tickPx / 2f).coerceIn(0f, (innerWidthPx - tickPx).coerceAtLeast(0f))
                            val passed = tickFraction <= currentVisualFraction + 0.001f
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset { IntOffset(tickLeft.roundToInt(), 0) }
                                    .size(LiquidGlassSliderDefaults.TickSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (passed) Color.White.copy(alpha = 0.72f)
                                        else if (isDark) Color.White.copy(alpha = 0.35f)
                                        else Color.Black.copy(alpha = 0.22f),
                                    ),
                            )
                        }
                    }
                }
            }

            // ② 滑块胶囊层：按压/拖动时以中心扩大并降低白色着色，露出清晰玻璃折射
            val thumbTintAlpha = 0.92f - 0.70f * pressProgress
            val thumbHighlightBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f - 0.12f * pressProgress),
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.44f + 0.22f * pressProgress),
                ),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(x = thumbOffsetX, y = thumbOffsetY) }
                    .requiredSize(width = thumbWidth, height = thumbHeight)
                    .graphicsLayer {
                        alpha = if (canUseLens) 1f - pressProgress.coerceIn(0f, 1f) else 1f
                    }
                    .shadow(
                        elevation = thumbElevation,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(
                            alpha = (if (isDark) 0.30f else 0.14f) + 0.08f * pressProgress,
                        ),
                        spotColor = Color.Black.copy(
                            alpha = (if (isDark) 0.36f else 0.20f) + 0.10f * pressProgress,
                        ),
                    )
                    .let { base ->
                        if (trackBackdrop != null) {
                            base.drawBackdrop(
                                backdrop = trackBackdrop,
                                shape = { CircleShape },
                                effects = {
                                    if (canUseLens) {
                                        vibrancy()
                                    }
                                    blur(3.dp.toPx())
                                    if (canUseLens) {
                                        lens(
                                            refractionHeight = 7.dp.toPx(),
                                            refractionAmount = 14.dp.toPx(),
                                            depthEffect = true,
                                            chromaticAberration = false,
                                        )
                                    }
                                },
                                highlight = null,
                                shadow = null,
                                onDrawSurface = {
                                    drawRect(thumbTintColor.copy(alpha = thumbTintAlpha))
                                },
                            )
                        } else {
                            base
                                .clip(CircleShape)
                                .background(thumbTintColor)
                        }
                    }
                    .border(
                        width = 0.75.dp,
                        brush = thumbHighlightBrush,
                        shape = CircleShape,
                    ),
            )
        }
    }
}
