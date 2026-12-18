package com.glassous.glescompose.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 屏蔽该节点及其子节点的手势：在 Initial 阶段吞掉所有指针事件。
 *
 * 用于上层页面覆盖期间冻结下层内容，避免触摸穿透。
 */
internal fun Modifier.blockPointerInput(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/**
 * 在 Initial 阶段非消费地监听手指拖动（位移超过系统 `touchSlop`）：
 * 仅在检测到真实滑动意图时回调 [onDragStart]，普通点击（ACTION_DOWN → ACTION_UP）绝不触发，
 * 同时保证所有指针事件当帧正常向下传递。
 */
internal fun Modifier.detectDragWithoutConsuming(
    onDragStart: () -> Unit
): Modifier = pointerInput(Unit) {
    val touchSlop = viewConfiguration.touchSlop
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial)
            val firstChange = down.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
            val startPos = firstChange.position
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == firstChange.id }
                    ?: event.changes.firstOrNull()
                    ?: break
                if (!change.pressed) break
                if ((change.position - startPos).getDistance() > touchSlop) {
                    onDragStart()
                    break
                }
            }
        }
    }
}
