package com.glassous.glescompose.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.layout.LocalTopContentInset
import kotlin.math.PI
import kotlin.math.cos

/** 顶栏相关默认尺寸。 */
object GlesTopBarDefaults {
    /** 固定顶栏内容区高度（不含状态栏安全区）。 */
    val PageTopBarHeight = 56.dp
}

/**
 * 固定顶栏 / 悬浮页头的边缘过渡笔刷：
 * 顶部保持接近不透明（0.88），向下平滑衰减到完全透明，
 * 让上滑的内容自然羽化融入页头，避免出现硬切边。
 */
fun topBarFadeBrush(backgroundColor: Color): Brush = Brush.verticalGradient(
    0.00f to backgroundColor.copy(alpha = 0.88f),
    0.55f to backgroundColor.copy(alpha = 0.72f),
    0.84f to backgroundColor.copy(alpha = 0.36f),
    1.00f to backgroundColor.copy(alpha = 0f)
)

/**
 * 余弦缓动多段遮罩的色标计算（纯函数，便于单元测试）。
 *
 * 在 [solidHoldFraction] 之前保持完全不透明，之后按余弦曲线平滑衰减到透明，
 * 每个色标透明度乘以 [maxAlpha]。
 */
internal fun buildEasedScrimStops(
    color: Color,
    topToBottom: Boolean,
    solidHoldFraction: Float,
    maxAlpha: Float = 1f,
    steps: Int = 24,
): Array<Pair<Float, Color>> = Array(steps + 1) { index ->
    val position = index / steps.toFloat()
    val t = if (topToBottom) position else 1f - position
    val progress = if (t <= solidHoldFraction) {
        1f
    } else {
        val u = ((t - solidHoldFraction) / (1f - solidHoldFraction)).coerceIn(0f, 1f)
        0.5f * (1f + cos(PI * u).toFloat())
    }
    position to color.copy(alpha = progress * maxAlpha)
}

/**
 * 与 [color] 匹配的余弦缓动竖向渐变笔刷。
 */
fun progressiveScrimBrush(
    color: Color,
    topToBottom: Boolean,
    solidHoldFraction: Float,
    maxAlpha: Float = 1f,
    steps: Int = 24,
): Brush = Brush.verticalGradient(
    colorStops = buildEasedScrimStops(
        color = color,
        topToBottom = topToBottom,
        solidHoldFraction = solidHoldFraction,
        maxAlpha = maxAlpha,
        steps = steps,
    )
)

/**
 * 顶部边缘羽化遮罩：与背景同色，在顶部保持实色后按余弦曲线向下羽化。
 */
@Composable
fun TopEdgeFeather(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
    solidHoldFraction: Float = 0.28f,
    maxAlpha: Float = 1f,
) {
    val brush = remember(color, solidHoldFraction, maxAlpha) {
        progressiveScrimBrush(
            color = color,
            topToBottom = true,
            solidHoldFraction = solidHoldFraction,
            maxAlpha = maxAlpha,
        )
    }
    Box(modifier = modifier.background(brush))
}

/**
 * 底部边缘羽化遮罩：与背景同色，从下方向上按余弦曲线淡出。
 *
 * 默认 [maxAlpha] 小于 1，让最底部保持半透明而不是完全不透明的色块。
 */
@Composable
fun BottomEdgeFeather(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
    solidHoldFraction: Float = 0.24f,
    maxAlpha: Float = 0.85f,
) {
    val brush = remember(color, solidHoldFraction, maxAlpha) {
        progressiveScrimBrush(
            color = color,
            topToBottom = false,
            solidHoldFraction = solidHoldFraction,
            maxAlpha = maxAlpha,
        )
    }
    Box(modifier = modifier.background(brush))
}

/**
 * 固定顶栏占用的上边距：给滚动列表的 `contentPadding.top` 用。
 *
 * @param extra 顶栏与首条内容之间的额外留白
 */
@Composable
fun pageTopBarTopPadding(extra: Dp = 8.dp): Dp =
    LocalTopContentInset.current + GlesTopBarDefaults.PageTopBarHeight + extra
