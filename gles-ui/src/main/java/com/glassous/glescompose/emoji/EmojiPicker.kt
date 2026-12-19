package com.glassous.glescompose.emoji

import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.descendants
import androidx.recyclerview.widget.RecyclerView
import androidx.emoji2.emojipicker.EmojiPickerView
import java.util.WeakHashMap
import kotlin.math.hypot

/** 已挂载分类栏点击兜底监听的 RecyclerView 集合，避免重复添加 OnItemTouchListener。 */
private val configuredHeaders = WeakHashMap<RecyclerView, Boolean>()

/** A transparent Unicode emoji picker for a height-bounded Compose container. */
@Composable
fun EmojiPicker(
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val onSelected by rememberUpdatedState(onEmojiSelected)
    val bottom by rememberUpdatedState(with(LocalDensity.current) { bottomContentPadding.roundToPx() })
    // EmojiPickerView creates its two lists asynchronously. Only inset the vertical body.
    fun EmojiPickerView.updateBody() {
        val lists = descendants.filterIsInstance<RecyclerView>().toList()
        val body = lists.firstOrNull { it.layoutManager?.canScrollVertically() == true }
        val header = lists.firstOrNull { it.layoutManager?.canScrollVertically() == false }
        body?.apply {
            isNestedScrollingEnabled = true
            clipToPadding = false
            if (paddingBottom != bottom) setPadding(paddingLeft, paddingTop, paddingRight, bottom)
        }
        if (header != null) configureHeader(header)
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EmojiPickerView(context).apply {
                isNestedScrollingEnabled = true
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBody() }
                setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
                    override fun onChildViewAdded(parent: View?, child: View?) { updateBody() }
                    override fun onChildViewRemoved(parent: View?, child: View?) {}
                })
                setBackgroundColor(Color.TRANSPARENT)
                setOnEmojiPickedListener { onSelected(it.emoji) }
                post { updateBody() }
            }
        },
        update = { it.updateBody() },
    )
}

/**
 * 修复 EmojiPickerView 分类栏在 Compose 容器中的两个问题：
 * 1. 分类栏 RecyclerView 宽度为 wrap_content，首次测量时 LayoutManager.checkLayoutParams
 *    会按宽度 0 计算子项宽度，导致分类项退化为内容宽度、点击区域异常；
 * 2. 分类项点击依赖子 View 自身的 OnClickListener，在嵌套滑动手势环境中容易被吞掉。
 *
 * 这里统一把分类栏撑满宽度、修正子项等宽，并挂载点击兜底：抬手且未拖动时主动
 * 触发对应分类项的 performClick()，确保分类切换稳定生效。
 */
private fun EmojiPickerView.configureHeader(header: RecyclerView) {
    header.isNestedScrollingEnabled = false
    val lp = header.layoutParams
    if (lp != null && lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
        lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        header.layoutParams = lp
    }
    applyHeaderItemWidths(header)
    header.post { applyHeaderItemWidths(header) }
    if (configuredHeaders.put(header, true) == null) {
        val touchSlop = ViewConfiguration.get(header.context).scaledTouchSlop.toFloat()
        header.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            private var downX = 0f
            private var downY = 0f
            private var tracking = false
            private var moved = false

            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.x
                        downY = e.y
                        tracking = true
                        moved = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (tracking && !moved && hypot((e.x - downX).toDouble(), (e.y - downY).toDouble()) > touchSlop) {
                            moved = true
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (tracking && !moved) {
                            val index = resolveHeaderIndex(rv, e.x)
                            if (index >= 0) {
                                // 延迟到当前触摸分发结束后再触发，避免在 dispatch 期间触发 notifyItemChanged。
                                rv.post {
                                    val item = rv.findViewHolderForAdapterPosition(index)?.itemView
                                    if (item != null) item.performClick()
                                }
                            }
                        }
                        tracking = false
                    }
                    MotionEvent.ACTION_CANCEL -> tracking = false
                }
                return false
            }
        })
    }
}

private fun applyHeaderItemWidths(header: RecyclerView) {
    val count = header.adapter?.itemCount ?: 0
    if (count <= 0 || header.width <= 0) return
    val itemWidth = (header.width - header.paddingLeft - header.paddingRight) / count
    if (itemWidth <= 0) return
    var changed = false
    for (i in 0 until header.childCount) {
        val lp = header.getChildAt(i).layoutParams ?: continue
        if (lp.width != itemWidth) {
            lp.width = itemWidth
            changed = true
        }
    }
    if (changed) header.requestLayout()
}

private fun resolveHeaderIndex(header: RecyclerView, x: Float): Int {
    val child = header.findChildViewUnder(x, header.height / 2f)
    if (child != null) {
        val position = header.getChildAdapterPosition(child)
        if (position != RecyclerView.NO_POSITION) return position
    }
    val count = header.adapter?.itemCount ?: return -1
    if (count <= 0) return -1
    val usable = header.width - header.paddingLeft - header.paddingRight
    if (usable <= 0) return -1
    val local = (x - header.paddingLeft).coerceIn(0f, usable.toFloat())
    return ((local / (usable.toFloat() / count)).toInt()).coerceIn(0, count - 1)
}
