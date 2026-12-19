package com.glassous.glescompose.emoji

import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView

/** A transparent Unicode emoji picker for a height-bounded Compose container. */
@Composable
fun EmojiPicker(
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onSelected by rememberUpdatedState(onEmojiSelected)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EmojiPickerView(context).apply {
                setBackgroundColor(Color.TRANSPARENT)
                setOnEmojiPickedListener { onSelected(it.emoji) }
            }
        },
    )
}
