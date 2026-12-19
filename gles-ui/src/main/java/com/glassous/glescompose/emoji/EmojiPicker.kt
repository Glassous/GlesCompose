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

/** 每个异步创建的分类栏只安装一次手势监听。 */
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
        val header = lists.firstOrNull { it.layoutManager?.canScrollHorizontally() == true }
        body?.apply {
            isNestedScrollingEnabled = true
            clipToPadding = false
            if (paddingBottom != bottom) setPadding(paddingLeft, paddingTop, paddingRight, bottom)
        }
        if (header != null && body != null) configureHeader(header, body)
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EmojiPickerView(context).apply {
                isNestedScrollingEnabled = true
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBody() }
                setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
                    // inflate 返回之后 EmojiPickerView 才会设置两个 LayoutManager。
                    override fun onChildViewAdded(parent: View?, child: View?) { post { updateBody() } }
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

private fun configureHeader(header: RecyclerView, body: RecyclerView) {
    header.isNestedScrollingEnabled = false
    val lp = header.layoutParams
    if (lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
        lp.width = ViewGroup.LayoutParams.MATCH_PARENT
        header.layoutParams = lp
    }
    if (configuredHeaders.put(header, true) != null) return
    header.itemAnimator = null
    header.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyHeaderItemWidths(header) }
    header.post { applyHeaderItemWidths(header) }

    // EmojiPickerView 在滚动跨分类时先通知新旧两个图标，再更新选中索引。
    // 合并这两次通知，等索引更新后再布局，避免固定尺寸的 AndroidView 漏刷下划线。
    val refreshSelection = Runnable { header.applyPendingLayout() }
    header.adapter?.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
            header.removeCallbacks(refreshSelection)
            header.postOnAnimation(refreshSelection)
        }
    })

    // 从 DOWN 开始接管分类栏这一条手势，避免子 View 和兜底监听各触发一次点击。
    // 网格仍由 EmojiPickerView 处理，保留长按、最近使用和嵌套滚动。
    val slop = ViewConfiguration.get(header.context).scaledTouchSlop
    header.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
        private var downX = 0f
        private var downY = 0f
        private var pressed: View? = null

        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            if (e.actionMasked != MotionEvent.ACTION_DOWN) return false
            val item = rv.findChildViewUnder(e.x, e.y) ?: return false
            downX = e.x
            downY = e.y
            rv.requestDisallowInterceptTouchEvent(true)
            pressed = item
            item.isPressed = true
            return true
        }

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
            val item = pressed ?: return
            val moved = hypot(e.x - downX, e.y - downY) > slop
            if (!moved && (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE)) return
            pressed = null
            item.isPressed = false
            rv.requestDisallowInterceptTouchEvent(false)
            if (moved || e.actionMasked != MotionEvent.ACTION_UP || rv.findChildViewUnder(e.x, e.y) !== item) return

            body.stopScroll()
            // 原生点击会计算最新分类起点（最近使用的行数会变），并设置待布局的滚动位置。
            item.performClick()
            body.post {
                // AndroidView 尺寸固定时，外层的重新测量可能不会再次放置内部列表。
                // 只补做仍未处理的布局，让目标位置和分类下划线在同一帧生效。
                body.applyPendingLayout()
                rv.applyPendingLayout()
            }
        }
    })
}

private fun RecyclerView.applyPendingLayout() {
    if (!isAttachedToWindow || isComputingLayout || width == 0 || height == 0) return
    if (!isLayoutRequested && hasPendingAdapterUpdates()) requestLayout()
    if (!isLayoutRequested) return
    measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
    )
    layout(left, top, right, bottom)
    invalidate()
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
