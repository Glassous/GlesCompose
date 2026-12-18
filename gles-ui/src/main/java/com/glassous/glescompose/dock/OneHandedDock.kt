package com.glassous.glescompose.dock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glassous.glescompose.glass.LocalPageContentBackdrop
import com.glassous.glescompose.glass.glassSurface
import com.glassous.glescompose.glass.isDarkSurface
import com.glassous.glescompose.glass.liquidGlassSurfaceAvailable
import com.kyant.backdrop.Backdrop

/** 单手操作模式停靠侧。 */
enum class OneHandedSide { LEFT, RIGHT }

/**
 * 单手模式配置。
 *
 * @param enabled 是否显示单手悬浮动作坞
 * @param side 动作坞贴近屏幕左侧还是右侧
 */
@Immutable
data class OneHandedConfig(
    val enabled: Boolean = false,
    val side: OneHandedSide = OneHandedSide.RIGHT,
)

/** 全局单手模式配置。 */
val LocalOneHandedConfig = compositionLocalOf { OneHandedConfig() }

/**
 * 常规页面单手动作坞默认距底部（系统导航栏之上）的人体工学高度。
 * 保持在拇指自然扫掠弧线内，同时不与底部边缘冲突。
 */
val OneHandedDefaultBottomOffset: Dp = 120.dp

/** 动作坞与屏幕左右边缘的安全间距。 */
val OneHandedEdgeInset: Dp = 14.dp

/** 单手圆形动作按钮默认直径。 */
val OneHandedButtonSize: Dp = 48.dp

/**
 * 单手模式纵向悬浮操作坞。
 *
 * 依据 [side] 锚定到父 [BoxScope] 的 BottomStart / BottomEnd，并抬高到拇指舒适区。
 *
 * @param visible 是否显示，默认读取 [LocalOneHandedConfig]
 * @param side 停靠侧，默认读取 [LocalOneHandedConfig]
 * @param bottomOffset 距底部距离；默认 = 系统导航栏高度 + [OneHandedDefaultBottomOffset]
 * @param applyImePadding 是否避让输入法
 */
@Composable
fun BoxScope.OneHandedActionDock(
    visible: Boolean = LocalOneHandedConfig.current.enabled,
    side: OneHandedSide = LocalOneHandedConfig.current.side,
    bottomOffset: Dp? = null,
    applyImePadding: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val targetBottom = bottomOffset ?: (navBottom + OneHandedDefaultBottomOffset)
    val animatedBottom by animateDpAsState(
        targetValue = targetBottom.coerceAtLeast(0.dp),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "oneHandedDockBottom",
    )
    val alignment = when (side) {
        OneHandedSide.LEFT -> Alignment.BottomStart
        OneHandedSide.RIGHT -> Alignment.BottomEnd
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleIn(
                initialScale = 0.88f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleOut(
                targetScale = 0.90f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            ),
        modifier = modifier
            .align(alignment)
            .then(if (applyImePadding) Modifier.imePadding() else Modifier)
            .padding(
                start = OneHandedEdgeInset,
                end = OneHandedEdgeInset,
                bottom = animatedBottom,
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

/**
 * 单手模式纵向动作坞中的圆形按钮。
 *
 * - [emphasized] 为 true 时使用主色实心容器（替代 FAB / 主要操作）；
 * - 否则在 [backdrop] 有效且液态玻璃可用时渲染为液态玻璃圆形按钮；
 * - 玻璃不可用时回退为带细描边的半透明实心表面。
 */
@Composable
fun OneHandedActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    backdrop: Backdrop? = LocalPageContentBackdrop.current,
    showBadge: Boolean = false,
    size: Dp = OneHandedButtonSize,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val alphaMod = if (enabled) Modifier else Modifier.alpha(0.45f)

    Box(modifier = modifier.then(alphaMod)) {
        if (emphasized) {
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = CircleShape,
                color = colors.primary,
                contentColor = colors.onPrimary,
                shadowElevation = 8.dp,
                modifier = Modifier.size(size),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    content()
                }
            }
        } else if (liquidGlassSurfaceAvailable(backdrop)) {
            val isDark = isDarkSurface()
            val tintColor = colors.surface.copy(alpha = if (isDark) 0.48f else 0.54f)
            Box(
                modifier = Modifier
                    .size(size)
                    .glassSurface(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        tintColor = tintColor,
                        blurRadius = 22.dp,
                        refractionHeight = 12.dp,
                        refractionAmount = 28.dp,
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
                    .border(0.6.dp, colors.outlineVariant.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        } else {
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = CircleShape,
                color = colors.surface.copy(alpha = 0.94f),
                contentColor = colors.onSurface,
                border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.75f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(size),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }

        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (emphasized) colors.onPrimary else colors.onSurface),
            )
        }
    }
}

/**
 * 单手模式下的二级 / 三级页面返回按钮坞。
 */
@Composable
fun BoxScope.OneHandedBackDock(
    onBack: () -> Unit,
    visible: Boolean = LocalOneHandedConfig.current.enabled,
    enabled: Boolean = true,
    bottomOffset: Dp? = null,
    applyImePadding: Boolean = true,
    backdrop: Backdrop? = LocalPageContentBackdrop.current,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    OneHandedActionDock(
        visible = visible,
        bottomOffset = bottomOffset,
        applyImePadding = applyImePadding,
        modifier = modifier,
    ) {
        OneHandedActionButton(
            onClick = onBack,
            enabled = enabled,
            backdrop = backdrop,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = colors.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
