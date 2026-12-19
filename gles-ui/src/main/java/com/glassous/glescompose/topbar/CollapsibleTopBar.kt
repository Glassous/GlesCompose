package com.glassous.glescompose.topbar

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.glassous.glescompose.motion.GlesMotion
import com.glassous.glescompose.navigation.LocalSecondaryAnimatedVisibilityScope
import com.glassous.glescompose.navigation.LocalSecondaryHostDepth
import com.glassous.glescompose.navigation.LocalSecondaryPageOrigin
import com.glassous.glescompose.navigation.LocalSharedTransitionScope
import com.glassous.glescompose.navigation.LocalSuppressedReturnOriginState
import com.glassous.glescompose.navigation.SecondaryOverlayZStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TopBarExpandedBodyHeight = 96.dp
private val TopBarCollapsedBodyHeight = 56.dp
private val TopBarInternalFadeHeight = 18.dp

/**
 * 折叠顶栏状态控制器：通过 NestedScroll 驱动高度折叠与内容滚动感知，
 * 松手时对未完成的折叠进度做弹簧回弹。
 */
@Stable
class CollapsibleTopBarState(
    internal val maxCollapsePx: Float,
    private val collapsible: Boolean,
    private val scope: CoroutineScope,
) {
    var heightOffsetPx by mutableFloatStateOf(0f)
        internal set
    var contentOffsetPx by mutableFloatStateOf(0f)
        internal set

    /** 折叠进度：0 = 完全展开，1 = 完全折叠。 */
    val collapseFraction: Float
        get() = if (!collapsible || maxCollapsePx <= 0f) {
            1f
        } else {
            (-heightOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
        }

    /** 页面内容是否已向上滚动（用于返回键出现圆底）。 */
    val isScrolled: Boolean
        get() = heightOffsetPx < -4f || contentOffsetPx < -4f

    /** 挂到页面根容器的嵌套滚动连接。 */
    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (!collapsible || maxCollapsePx <= 0f) return Offset.Zero
            if (available.y < 0f && heightOffsetPx > -maxCollapsePx) {
                val prev = heightOffsetPx
                val next = (prev + available.y).coerceIn(-maxCollapsePx, 0f)
                heightOffsetPx = next
                return Offset(0f, next - prev)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (available.y > 0f && consumed.y == 0f) {
                // Reached the very top of scroll container
                contentOffsetPx = 0f
            } else {
                contentOffsetPx = (contentOffsetPx + consumed.y).coerceAtMost(0f)
            }

            if (!collapsible || maxCollapsePx <= 0f) return Offset.Zero
            if (available.y > 0f && heightOffsetPx < 0f) {
                val prev = heightOffsetPx
                val next = (prev + available.y).coerceIn(-maxCollapsePx, 0f)
                heightOffsetPx = next
                return Offset(0f, next - prev)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (collapsible && maxCollapsePx > 0f) {
                val fraction = collapseFraction
                if (fraction > 0.01f && fraction < 0.99f) {
                    val target = if (fraction < 0.5f) 0f else -maxCollapsePx
                    scope.launch {
                        Animatable(heightOffsetPx).animateTo(
                            targetValue = target,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ) {
                            heightOffsetPx = value
                        }
                    }
                }
            }
            return super.onPostFling(consumed, available)
        }
    }
}

/** 记住一个 [CollapsibleTopBarState]。 */
@Composable
fun rememberCollapsibleTopBarState(
    collapsible: Boolean = true,
): CollapsibleTopBarState {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val maxCollapsePx = with(density) {
        (TopBarExpandedBodyHeight - TopBarCollapsedBodyHeight).toPx()
    }
    return remember(maxCollapsePx, collapsible, scope) {
        CollapsibleTopBarState(
            maxCollapsePx = maxCollapsePx,
            collapsible = collapsible,
            scope = scope,
        )
    }
}

/**
 * 顶栏返回按钮：滚动前透明，内容滚动到下方后平滑出现圆形表面底色与 0.5dp 细描边（180ms 过渡）。
 */
@Composable
fun ScrollAwareTopBarBackButton(
    onClick: () -> Unit,
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: GlesTopBarColors = rememberGlesTopBarColors(),
) {
    val bgAlpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "topBarBackBgAlpha",
    )
    IconButton(
        shapes = IconButtonDefaults.shapes(),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = bgAlpha))
            .border(
                width = 0.5.dp,
                color = colors.line.copy(alpha = bgAlpha),
                shape = CircleShape,
            ),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "返回",
            tint = colors.fg,
        )
    }
}

/**
 * 可折叠顶栏次级页面骨架：
 * - 单 Text FLIP 折叠标题（28sp → 19sp，位移与缩放同步）；
 * - 滚动感知返回按钮（透明 → 圆底 + 细描边）；
 * - 顶栏内部 18dp 余弦羽化区，内容从标题底部无缝滑入；
 * - 自动接入共享标题转场与 [overlay] 插槽（供 FAB 等悬浮操作使用）。
 *
 * @param content 页面内容，参数为应避让的顶部内容内边距（顶栏当前高度减去羽化区）
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CollapsibleTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = true,
    backEnabled: Boolean = true,
    scrolledOverride: Boolean? = null,
    applyImePadding: Boolean = false,
    colors: GlesTopBarColors = rememberGlesTopBarColors(),
    edgeFeatherEnabled: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.(Dp) -> Unit,
) {
    val density = LocalDensity.current
    val topBarState = rememberCollapsibleTopBarState(collapsible = collapsible)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val fraction = topBarState.collapseFraction
    val isScrolled = scrolledOverride ?: topBarState.isScrolled
    val currentBodyHeight = lerp(TopBarExpandedBodyHeight, TopBarCollapsedBodyHeight, fraction)
    val currentBarHeight = statusTop + currentBodyHeight
    // Content starts right at the bottom of the title text, sliding directly into the bar's internal fade zone
    val contentTopPadding = (currentBarHeight - TopBarInternalFadeHeight).coerceAtLeast(statusTop)

    // Cosine-eased internal gradient: solid down to the bottom of the title text, fading smoothly to transparent at bar bottom
    val solidHoldFraction = remember(currentBarHeight) {
        val total = currentBarHeight.value.coerceAtLeast(1f)
        ((total - TopBarInternalFadeHeight.value) / total).coerceIn(0.35f, 0.85f)
    }
    val topBarBrush = remember(colors.canvas, solidHoldFraction) {
        progressiveScrimBrush(
            color = colors.canvas,
            topToBottom = true,
            solidHoldFraction = solidHoldFraction,
            maxAlpha = 1f,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .nestedScroll(topBarState.nestedScrollConnection),
    ) {
        // 1. Page content (flows seamlessly under the internal translucent fade zone of the top bar)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (applyImePadding) Modifier.imePadding() else Modifier),
            contentAlignment = Alignment.TopCenter,
        ) {
            content(contentTopPadding)
        }

        // 2. Collapsible Top Bar with optional internal gradient & FLIP title
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(currentBarHeight)
                .then(if (edgeFeatherEnabled) Modifier.background(topBarBrush) else Modifier),
        ) {
            // Navigation row (Back button on start, optional actions on end)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(52.dp)
                    .padding(horizontal = 12.dp),
            ) {
                ScrollAwareTopBarBackButton(
                    onClick = onBack,
                    scrolled = isScrolled,
                    enabled = backEnabled,
                    colors = colors,
                    modifier = Modifier.align(Alignment.CenterStart),
                )

                if (actions != null) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }

            // Single FLIP Title: smoothly translates & scales from expanded (28sp) to collapsed (19sp)
            // Expanded: x = 20.dp, centerY = statusTop + 65.dp (baseline right at fade boundary)
            // Collapsed: x = 70.dp (12dp + 40dp back button + 18dp generous gap), centerY = statusTop + 26.dp
            val titleX = lerp(20.dp, 70.dp, fraction)
            val titleCenterY = lerp(statusTop + 65.dp, statusTop + 26.dp, fraction)
            val titleScale = 1f + (19f / 28f - 1f) * fraction
            val titleXpx = with(density) { titleX.toPx() }
            val titleTopPx = with(density) { (titleCenterY - 17.dp).toPx() }

            val sharedScope = LocalSharedTransitionScope.current
            val animatedVisibilityScope = LocalSecondaryAnimatedVisibilityScope.current
            val pageOrigin = LocalSecondaryPageOrigin.current
            val titleKey = pageOrigin?.titleKey
            val suppressedOriginState = LocalSuppressedReturnOriginState.current
            val suppressShared by remember(pageOrigin, suppressedOriginState) {
                derivedStateOf { pageOrigin != null && suppressedOriginState.value == pageOrigin }
            }
            val titleZIndex = (LocalSecondaryHostDepth.current - 1).coerceAtLeast(0) * SecondaryOverlayZStep + 1f
            val sharedTitleModifier = if (
                sharedScope != null &&
                animatedVisibilityScope != null &&
                titleKey != null &&
                !suppressShared
            ) {
                with(sharedScope) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = titleKey),
                        animatedVisibilityScope = animatedVisibilityScope,
                        enter = fadeIn(animationSpec = GlesMotion.sharedFadeInSpec),
                        exit = fadeOut(animationSpec = GlesMotion.sharedFadeOutSpec),
                        boundsTransform = GlesMotion.sharedBoundsTransform,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                        ),
                        zIndexInOverlay = titleZIndex,
                    )
                }
            } else {
                Modifier
            }

            Text(
                text = title,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(titleXpx.roundToInt(), titleTopPx.roundToInt()) }
                    .padding(end = if (actions != null) 96.dp else 20.dp)
                    .then(sharedTitleModifier)
                    .graphicsLayer {
                        scaleX = titleScale
                        scaleY = titleScale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
            )
        }

        // 3. Overlays (FABs, One-Handed Docks, etc.)
        overlay()
    }
}
