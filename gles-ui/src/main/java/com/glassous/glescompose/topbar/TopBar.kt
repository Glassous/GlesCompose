package com.glassous.glescompose.topbar

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassous.glescompose.glass.LocalLiquidGlassEnabled
import com.glassous.glescompose.glass.LocalPageContentBackdrop
import com.glassous.glescompose.glass.defaultTonalCardColor
import com.glassous.glescompose.glass.glassSurface
import com.glassous.glescompose.glass.isDarkSurface
import com.glassous.glescompose.layout.LocalTopContentInset
import com.glassous.glescompose.motion.GlesMotion
import com.glassous.glescompose.navigation.LocalSecondaryAnimatedVisibilityScope
import com.glassous.glescompose.navigation.LocalSecondaryHostDepth
import com.glassous.glescompose.navigation.LocalSecondaryPageOrigin
import com.glassous.glescompose.navigation.LocalSharedTransitionScope
import com.glassous.glescompose.navigation.LocalSuppressedReturnOriginState
import com.glassous.glescompose.navigation.SecondaryOverlayZStep
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * 顶栏体系配色（调用方可覆盖以还原应用自定义配色）。
 */
@Immutable
data class GlesTopBarColors(
    val canvas: Color,
    val fg: Color,
    val surface: Color,
    val line: Color,
)

/** 从当前 `MaterialTheme.colorScheme` 推导一套默认顶栏配色。 */
@Composable
fun rememberGlesTopBarColors(): GlesTopBarColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkSurface()
    val canvas = scheme.background
    val fg = scheme.onBackground
    val surface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val line = scheme.outlineVariant
    return remember(canvas, fg, surface, line) {
        GlesTopBarColors(canvas = canvas, fg = fg, surface = surface, line = line)
    }
}

/**
 * 次级页面顶栏图标按钮：支持半透明高斯模糊与液态玻璃效果，采样 [LocalPageContentBackdrop]。
 */
@Composable
fun GlassTopBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalPageContentBackdrop.current
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current
    val isDark = isDarkSurface()
    val tintColor = defaultTonalCardColor().copy(alpha = if (isDark) 0.62f else 0.68f)
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (isDark) 0.36f else 0.28f
    )

    IconButton(
        shapes = IconButtonDefaults.shapes(),
        onClick = onClick,
        modifier = modifier
            .size(size)
            .glassSurface(
                backdrop = backdrop,
                shape = { CircleShape },
                tintColor = tintColor,
                blurRadius = 14.dp,
                refractionHeight = 10.dp,
                refractionAmount = 20.dp,
                liquidGlassEnabled = liquidGlassEnabled,
                depthEffect = true,
                chromaticAberration = false,
            )
            .border(0.5.dp, outlineColor, CircleShape),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        content = content,
    )
}

/**
 * 为包含固定顶栏的次级页面提供内容层 Backdrop 录制与注入。
 */
@Composable
fun PageBackdropBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    topBar: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) = PageBackdropBox(
    contentBackdrop = rememberLayerBackdrop(),
    modifier = modifier,
    backgroundColor = backgroundColor,
    topBar = topBar,
    content = content,
)

/** Lets another overlay sample the same page content as the top bar. */
@Composable
fun PageBackdropBox(
    contentBackdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    topBar: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassEnabled = LocalLiquidGlassEnabled.current
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassEnabled) Modifier.layerBackdrop(contentBackdrop) else Modifier)
                .background(backgroundColor),
            content = content,
        )
        CompositionLocalProvider(LocalPageContentBackdrop provides if (glassEnabled) contentBackdrop else null) {
            topBar()
        }
    }
}

/**
 * 次级页面固定顶栏：返回按钮 + 大号编辑式标题固定在状态栏下方，不随内容滚动。
 *
 * 底色在状态栏区保持 100% 不透明（0.88 叠底后近似实色），
 * 在顶栏内部使用 [topBarFadeBrush] 向下渐变至透明，让向上滚动的内容自然羽化融入顶栏。
 * 使用方式：把列表 `contentPadding.top` 设为 [pageTopBarTopPadding]，
 * 顶栏与本页内容同处一个 `Box`（顶栏后放置即可覆盖在内容之上）。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FixedPageTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    edgeFeatherEnabled: Boolean = true,
    backIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack,
) {
    val barFadeBrush = remember(backgroundColor, edgeFeatherEnabled) {
        if (edgeFeatherEnabled) topBarFadeBrush(backgroundColor) else null
    }
    val sharedScope = LocalSharedTransitionScope.current
    val animatedVisibilityScope = LocalSecondaryAnimatedVisibilityScope.current
    val pageOrigin = LocalSecondaryPageOrigin.current
    val titleKey = pageOrigin?.titleKey
    val suppressedOriginState = LocalSuppressedReturnOriginState.current
    val suppressShared by remember(pageOrigin, suppressedOriginState) {
        derivedStateOf { pageOrigin != null && suppressedOriginState.value == pageOrigin }
    }
    val titleZIndex = (LocalSecondaryHostDepth.current - 1).coerceAtLeast(0) * SecondaryOverlayZStep + 1f

    val sharedTitleModifier = if (sharedScope != null && animatedVisibilityScope != null && titleKey != null && !suppressShared) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = titleKey),
                animatedVisibilityScope = animatedVisibilityScope,
                enter = fadeIn(animationSpec = GlesMotion.sharedFadeInSpec),
                exit = fadeOut(animationSpec = GlesMotion.sharedFadeOutSpec),
                boundsTransform = GlesMotion.sharedBoundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                ),
                zIndexInOverlay = titleZIndex
            )
        }
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 状态栏区域与顶栏上半部分平滑衔接；关闭羽化时保持完全透明
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(LocalTopContentInset.current)
                .then(
                    if (edgeFeatherEnabled) Modifier.background(backgroundColor.copy(alpha = 0.88f))
                    else Modifier
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(GlesTopBarDefaults.PageTopBarHeight)
                .then(if (barFadeBrush != null) Modifier.background(barFadeBrush) else Modifier)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                GlassTopBarIconButton(
                    onClick = onBack,
                    size = 44.dp
                ) {
                    Icon(
                        imageVector = backIcon,
                        contentDescription = "返回",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = sharedTitleModifier
                )
            }
            actions()
        }
    }
}
