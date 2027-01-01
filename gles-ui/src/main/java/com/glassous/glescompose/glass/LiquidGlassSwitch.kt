package com.glassous.glescompose.glass

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private object LiquidGlassSwitchDefaults {
    val TrackWidth = 54.dp
    val TrackHeight = 30.dp
    val TrackPadding = 2.dp
    val ThumbHeight = 26.dp
    val ThumbHeightPressed = 42.dp
    val ThumbWidthRest = 27.dp
    val ThumbWidthPressed = 60.dp
    val DarkCheckedIndigo = Color(0xFF6366F1)
}

/**
 * iPhone 风格液态玻璃开关：
 * - 比例、圆角、阴影与按压 / 拖拽形变贴合 iPhone UISwitch / iOS Liquid Glass 手感；
 * - 激活态配色：浅色使用主题 `primary`，深色使用靛蓝 `#6366F1`；
 * - 开启液态玻璃（API 31+ 且 `LocalLiquidGlassEnabled` 为 true）时，滑块通过
 *   `layerBackdrop` + `drawBackdrop` 对轨道进行实时折射、模糊与高光渲染；
 *   按住或拖动时滑块以中心为基准向四周扩大并抬离滑轨，降低白色着色后露出对滑轨的玻璃折射；
 * - 关闭液态玻璃（节能模式）或低版本系统自动降级为同比例实心材质开关。
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val isDark = isDarkSurface()
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val canUseLens = liquidGlassEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    var isPressed by remember { mutableStateOf(false) }
    val fraction = remember { Animatable(if (checked) 1f else 0f) }

    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (abs(fraction.value - target) > 0.001f) {
            fraction.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            )
        }
    }

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.59f, stiffness = 540f),
        label = "switchPress",
    )

    val checkedTrackColor = if (isDark) {
        LiquidGlassSwitchDefaults.DarkCheckedIndigo
    } else {
        MaterialTheme.colorScheme.primary
    }
    val uncheckedTrackColor = when {
        liquidGlassEnabled && isDark -> Color(0xFF787880).copy(alpha = 0.34f)
        liquidGlassEnabled -> Color(0xFF787880).copy(alpha = 0.20f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val trackColor by animateColorAsState(
        targetValue = lerp(uncheckedTrackColor, checkedTrackColor, fraction.value.coerceIn(0f, 1f)),
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f),
        label = "switchTrackColor",
    )

    val trackBorderColor by animateColorAsState(
        targetValue = if (fraction.value >= 0.5f) {
            Color.White.copy(alpha = if (isDark) 0.22f else 0.18f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f)
        },
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f),
        label = "switchTrackBorder",
    )

    val thumbWidth = lerp(
        LiquidGlassSwitchDefaults.ThumbWidthRest,
        LiquidGlassSwitchDefaults.ThumbWidthPressed,
        pressProgress,
    )
    val thumbHeight = lerp(
        LiquidGlassSwitchDefaults.ThumbHeight,
        LiquidGlassSwitchDefaults.ThumbHeightPressed,
        pressProgress,
    )
    val thumbElevation by animateDpAsState(
        targetValue = if (isPressed && enabled) 10.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "switchThumbElevation",
    )

    val trackBackdrop = if (liquidGlassEnabled) rememberLayerBackdrop() else null

    val trackWidthPx = with(density) { LiquidGlassSwitchDefaults.TrackWidth.toPx() }
    val trackHeightPx = with(density) { LiquidGlassSwitchDefaults.TrackHeight.toPx() }
    val trackPaddingPx = with(density) { LiquidGlassSwitchDefaults.TrackPadding.toPx() }
    val restThumbWidthPx = with(density) { LiquidGlassSwitchDefaults.ThumbWidthRest.toPx() }
    val restTravelPx = (trackWidthPx - trackPaddingPx * 2 - restThumbWidthPx).coerceAtLeast(1f)
    val thumbWidthPx = with(density) { thumbWidth.toPx() }
    val thumbHeightPx = with(density) { thumbHeight.toPx() }
    // 按住时以静止态滑块中心为基准向四周均匀扩大，左右上下均对称超出滑轨
    val thumbCenterX = trackPaddingPx +
        fraction.value.coerceIn(0f, 1f) * restTravelPx +
        restThumbWidthPx / 2f
    val thumbOffsetX = (thumbCenterX - thumbWidthPx / 2f).roundToInt()
    val thumbOffsetY = ((trackHeightPx - thumbHeightPx) / 2f).roundToInt()

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(
                minWidth = LiquidGlassSwitchDefaults.TrackWidth,
                minHeight = LiquidGlassSwitchDefaults.TrackHeight,
            )
            .alpha(if (enabled) 1f else 0.45f)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    val startX = down.position.x
                    val startFraction = fraction.value
                    var isDragging = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null) {
                            isPressed = false
                            break
                        }
                        if (!change.pressed) {
                            isPressed = false
                            change.consume()
                            val targetChecked = if (isDragging) {
                                fraction.value >= 0.5f
                            } else {
                                !currentChecked
                            }
                            if (targetChecked != currentChecked) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnCheckedChange(targetChecked)
                            }
                            val targetFraction = if (targetChecked) 1f else 0f
                            scope.launch {
                                fraction.animateTo(
                                    targetValue = targetFraction,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                                )
                            }
                            break
                        }
                        val dx = change.position.x - startX
                        if (!isDragging && abs(dx) > viewConfig.touchSlop) {
                            isDragging = true
                        }
                        if (isDragging) {
                            change.consume()
                            val next = (startFraction + dx / restTravelPx).coerceIn(0f, 1f)
                            scope.launch {
                                fraction.snapTo(next)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = LiquidGlassSwitchDefaults.TrackWidth,
                    height = LiquidGlassSwitchDefaults.TrackHeight,
                )
                .pressedLens(if (canUseLens) pressProgress else 0f, LensProfile.Switch) {
                    Rect(thumbOffsetX.toFloat(), thumbOffsetY.toFloat(),
                        thumbOffsetX + thumbWidthPx, thumbOffsetY + thumbHeightPx)
                },
            contentAlignment = Alignment.TopStart,
        ) {
            // ① 轨道层：独立兄弟节点，向 trackBackdrop 导出渲染结果供滑块采样
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { base ->
                        if (trackBackdrop != null) base.layerBackdrop(trackBackdrop) else base
                    }
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(width = 0.75.dp, color = trackBorderColor, shape = CircleShape),
            )

            // ② 滑块层：液态玻璃透镜（按压/拖动时以中心为基准向四周扩大并通透折射轨道）
            // 直接作为 54x30 轨道盒子的同级子节点，用 requiredSize 突破父约束上限，
            // 避免 size 被轨道内边距约束裁剪而只呈现阴影抬升、看不到真实扩大。
            // 按住时降低白色着色，让滑块更像通透玻璃，清晰折射出下方滑轨
            val thumbTintAlpha = 0.92f - 0.66f * pressProgress
            val thumbHighlightBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f - 0.10f * pressProgress),
                    Color.White.copy(alpha = 0.26f),
                    Color.White.copy(alpha = 0.44f + 0.20f * pressProgress),
                ),
            )

            val thumbModifier = Modifier
                .offset {
                    // requiredSize centers overflow inside the constrained placeable.
                    IntOffset(
                        thumbOffsetX + ((thumbWidthPx - trackWidthPx).coerceAtLeast(0f) / 2f).roundToInt(),
                        thumbOffsetY + ((thumbHeightPx - trackHeightPx).coerceAtLeast(0f) / 2f).roundToInt(),
                    )
                }
                .requiredSize(
                    width = thumbWidth,
                    height = thumbHeight,
                )
                .graphicsLayer { alpha = if (canUseLens) 1f - pressProgress.coerceIn(0f, 1f) else 1f }
                .shadow(
                    elevation = thumbElevation,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(
                        alpha = (if (isDark) 0.30f else 0.14f) + 0.08f * pressProgress
                    ),
                    spotColor = Color.Black.copy(
                        alpha = (if (isDark) 0.36f else 0.20f) + 0.10f * pressProgress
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
                                blur(4.dp.toPx())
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
                                drawRect(Color.White.copy(alpha = thumbTintAlpha))
                            },
                        )
                    } else {
                        base
                            .clip(CircleShape)
                            .background(Color.White)
                    }
                }
                .border(
                    width = 0.75.dp,
                    brush = thumbHighlightBrush,
                    shape = CircleShape,
                )

            Box(modifier = thumbModifier)
        }
    }
}
