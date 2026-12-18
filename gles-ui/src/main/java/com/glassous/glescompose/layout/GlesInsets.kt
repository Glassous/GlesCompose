package com.glassous.glescompose.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

/**
 * 顶部安全间距。
 *
 * 页面内容初始应位于该间距之下（避免被状态栏遮挡），
 * 但页面背景与滚动中的内容可以穿透该区域绘制（edge-to-edge）。
 * 当顶部被其他元素占用时，该值可被下调为 0，避免重复让位。
 */
val LocalTopContentInset = staticCompositionLocalOf { 0.dp }

/**
 * 底部安全间距：系统导航栏 + 悬浮导航坞（或自定义底部操作区）的总高度。
 *
 * 页面内容初始/末尾应留出该间距（避免被悬浮导航坞遮挡），
 * 滚动中的内容可以穿透该区域绘制（edge-to-edge）。
 */
val LocalBottomContentInset = staticCompositionLocalOf { 0.dp }

/** 平板判定阈值：设备最小宽度 ≥ 600dp（与 Android `sw600dp` 资源限定符一致）。 */
const val TABLET_MIN_WIDTH_DP = 600

/**
 * 当前设备是否为平板。
 *
 * 以“最小宽度”而非当前窗口宽度判定：手机横屏窗口虽宽，但交互习惯仍是底部导航坞；
 * 平板则无论横竖屏都使用左侧竖排导航坞。
 */
@Composable
fun isTabletDevice(): Boolean =
    LocalConfiguration.current.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP
