package com.glassous.glescompose.demo

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.navigation.SecondarySharedOrigin

/**
 * 演示用共享元素来源：用枚举实现 [SecondarySharedOrigin] 即可接入共享转场。
 */
enum class DemoOrigin(
    override val containerKey: String,
    override val titleKey: String?,
    override val cornerRadius: Dp,
    override val scaleOriginContent: Boolean = true,
) : SecondarySharedOrigin {
    LEVEL_ONE("demo_card_level_one", "demo_title_level_one", 24.dp),
    LEVEL_TWO("demo_card_level_two", "demo_title_level_two", 20.dp),
    LEADING_ACTION("demo_card_leading_action", null, 28.dp, scaleOriginContent = false),
    SIDEBAR_DETAIL("demo_card_sidebar_detail", "demo_title_sidebar_detail", 12.dp),
    PEEK_PANEL("demo_card_peek_panel", "demo_title_peek_panel", 20.dp),
    CHAT_PANEL("demo_card_chat_panel", "demo_title_chat_panel", 20.dp),
    EMOJI_PICKER("demo_card_emoji_picker", "demo_title_emoji_picker", 20.dp);

    override val id: String get() = name
}
