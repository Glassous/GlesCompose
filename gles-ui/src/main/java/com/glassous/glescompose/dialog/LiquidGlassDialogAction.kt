package com.glassous.glescompose.dialog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.glass.LensProfile
import com.glassous.glescompose.glass.LocalLiquidGlassEnabled
import com.glassous.glescompose.glass.glassSurface
import com.glassous.glescompose.glass.pressedLens

@Composable
internal fun Modifier.dialogGlassEdge(shape: Shape, enabled: Boolean, lift: Float = 0f): Modifier {
    val edge = remember {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.58f),
            0.34f to Color.White.copy(alpha = 0.15f),
            0.70f to Color.Black.copy(alpha = 0.17f),
            1f to Color.White.copy(alpha = 0.38f),
        )
    }
    return clip(shape)
        .border(1.dp, edge, shape)
        .pressedLens(
            strength = if (enabled) 0.68f + 0.32f * lift else 0f,
            profile = LensProfile.Dialog,
            dialogShape = shape,
        ) { Rect(Offset.Zero, it) }
}

internal val DialogRefractionHeight = 8.dp
internal val DialogRefractionAmount = 12.dp

private val LocalInsideDialogAction = compositionLocalOf { false }

/**
 * 为自定义弹窗中的单个按钮绘制玻璃胶囊。按钮自行处理点击、无障碍语义、颜色和禁用状态。
 * [LiquidGlassAlertDialog] 已自动包裹确认和取消按钮，无需重复添加。
 */
@Composable
fun LiquidGlassDialogAction(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (LocalInsideDialogAction.current) {
        Box(modifier, contentAlignment = Alignment.Center) { content() }
        return
    }
    val backdrop = LocalDialogActionBackdrop.current
    val enabled = LocalLiquidGlassEnabled.current
    var pressed by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(
        if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "dialogAction",
    )
    Box(
        modifier = modifier
            .sizeIn(minWidth = 64.dp, minHeight = 48.dp)
            .pointerInput(Unit) {
                // Observe without consuming the original button's gesture.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            val point = pointer.position
                        } while (pointer.pressed && !pointer.isConsumed &&
                            point.x in 0f..size.width.toFloat() && point.y in 0f..size.height.toFloat())
                    } finally {
                        pressed = false
                    }
                }
            }
            .graphicsLayer {
                scaleX = 1f + 0.035f * lift
                scaleY = 1f + 0.055f * lift
            }
            .dialogGlassEdge(CircleShape, enabled, lift),
        contentAlignment = Alignment.Center,
    ) {
        // Only the dialog surface is exported, never its children. This avoids
        // recursively capturing the button or duplicating the label.
        Box(
            Modifier.matchParentSize().glassSurface(
                backdrop = backdrop,
                shape = { CircleShape },
                tintColor = Color.Transparent,
                blurRadius = 1.dp,
                refractionHeight = DialogRefractionHeight,
                refractionAmount = DialogRefractionAmount,
                edgeSamplingMargin = true,
                liquidGlassEnabled = enabled,
            )
        )
        CompositionLocalProvider(LocalInsideDialogAction provides true) { content() }
    }
}
