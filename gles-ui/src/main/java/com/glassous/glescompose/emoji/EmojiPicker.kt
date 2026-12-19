package com.glassous.glescompose.emoji

import android.graphics.Color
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
        descendants.filterIsInstance<RecyclerView>().firstOrNull {
            it.layoutManager?.canScrollVertically() == true
        }?.apply {
            isNestedScrollingEnabled = true
            clipToPadding = false
            if (paddingBottom != bottom) setPadding(paddingLeft, paddingTop, paddingRight, bottom)
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EmojiPickerView(context).apply {
                isNestedScrollingEnabled = true
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateBody() }
                setBackgroundColor(Color.TRANSPARENT)
                setOnEmojiPickedListener { onSelected(it.emoji) }
            }
        },
        update = { it.updateBody() },
    )
}
