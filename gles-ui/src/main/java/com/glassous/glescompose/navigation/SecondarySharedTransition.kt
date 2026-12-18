package com.glassous.glescompose.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.glassous.glescompose.motion.GlesMotion

/**
 * 次级页面共享元素来源标识：每个可展开为次级页面的入口卡片 / 列表行 / 按钮对应一个来源实例。
 *
 * 应用通常用 `enum` 实现该接口，保留 [containerKey] / [titleKey] / [cornerRadius] /
 * [scaleOriginContent] 字段即可平滑迁移：
 * - [id]：来源的唯一标识（用于列表 key 与日志，枚举默认可用 `name`）；
 * - [containerKey]：容器共享键（入口容器 ↔ 次级页面 [SecondaryPageSurface]）；
 * - [titleKey]：标题共享键（入口标题 ↔ 顶栏标题）；为 null 表示仅共享容器；
 * - [cornerRadius]：入口容器的原始圆角半径，供共享裁剪参考；
 * - [scaleOriginContent]：为 false 时入口内容保持原尺寸不放大（如圆形图标按钮），仅共享边界轨迹。
 */
@Immutable
interface SecondarySharedOrigin {
    val id: String
    val containerKey: String
    val titleKey: String?
    val cornerRadius: Dp
    val scaleOriginContent: Boolean get() = true
}

/** 顶层 `SharedTransitionLayout` 提供的共享作用域。 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * 以稳定 State 暴露当前次级页面栈中所有已打开页面的共享来源集合，供 [SharedCardOriginContainer]
 * 配合 `derivedStateOf` 做按源精准订阅：
 * - 打开/关闭某一个次级页面时，仅对应那 1 个入口卡片重组，其余常驻卡片 0 重组；
 * - 多级页面压栈/出栈期间，父级入口的来源始终保留在集合中，避免下层卡片误翻回可见并触发幽灵转场。
 */
val LocalSecondaryActiveOriginsState = staticCompositionLocalOf<State<Set<SecondarySharedOrigin>>> {
    mutableStateOf(emptySet())
}

/**
 * 当前次级页面实例自身绑定的共享来源：
 * 在关闭退出动画期间 [LocalSecondaryActiveOriginsState] 已移除该来源以触发入口卡片回显，
 * 而次级页面内部（如固定顶栏）仍需读取自身来源以完成反向共享收折。
 */
val LocalSecondaryPageOrigin = compositionLocalOf<SecondarySharedOrigin?> { null }

/** 当前次级页面转场对应的 [AnimatedVisibilityScope]，供顶栏自动接入标题共享。 */
val LocalSecondaryAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * 返回收尾阶段因下层开始滑动而主动脱离 `sharedBounds` 接管的单个来源：
 * 仅当 `value == origin` 时，该入口卡片与对应退场页脱离共享边界，绝不影响其余卡片的坐标缓存。
 */
val LocalSuppressedReturnOriginState = staticCompositionLocalOf<State<SecondarySharedOrigin?>> {
    mutableStateOf(null)
}

/**
 * 当前组合子树所在的次级宿主层级深度：
 * - `0`：主页（一级页）内的入口卡片；
 * - `1`：二级页内的入口卡片（打开三级页）；
 * 用于按层级递增 `zIndexInOverlay`，防止多层连续转场时高一层级元素被低一层级不透明背景遮挡。
 */
val LocalSecondaryHostDepth = compositionLocalOf { 0 }

/** 单个宿主层级在 `SharedTransitionLayout` 叠加层中占用的 zIndex 步长。 */
internal const val SecondaryOverlayZStep = 10f

/**
 * 次级页面内部打开下级页面的能力。
 *
 * 由 [SecondaryPageHost] 提供：
 * - [push] 压栈，返回时回到当前页；
 * - [replace] 清栈替换（沿用打开新页面语义）；
 * - [replaceTop] 仅替换栈顶，保留父页面；
 * - [pop] 关闭栈顶。
 */
@Stable
class SecondaryPageNavigator(
    val push: (route: Any, origin: SecondarySharedOrigin?) -> Unit,
    val replace: (route: Any, origin: SecondarySharedOrigin?) -> Unit,
    val replaceTop: (route: Any, origin: SecondarySharedOrigin?) -> Unit = replace,
    val pop: () -> Unit
)

val LocalSecondaryPageNavigator = compositionLocalOf<SecondaryPageNavigator?> { null }

/**
 * 入口卡片 / 行 / 按钮的共享元素包装容器：
 * - 未打开时（`origin !in activeOrigins`）：渲染真实内容并挂载容器与标题的 `sharedBounds`；
 * - 已打开时（`origin in activeOrigins`）：在原位渲染等尺寸透明占位，避免瀑布流或列表重排抖动，
 *   并在预测性返回拖拽时于下层自然露出对应卡槽；松手关闭时与次级页面无缝配对飞回。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedCardOriginContainer(
    origin: SecondarySharedOrigin,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable (titleModifier: Modifier) -> Unit
) {
    val sharedScope = LocalSharedTransitionScope.current
    val activeOriginsState = LocalSecondaryActiveOriginsState.current
    val suppressedReturnOriginState = LocalSuppressedReturnOriginState.current
    val hostDepth = LocalSecondaryHostDepth.current

    if (sharedScope == null) {
        Box(modifier = modifier) {
            content(Modifier)
        }
        return
    }

    val isOpened by remember(origin, activeOriginsState) {
        derivedStateOf { origin in activeOriginsState.value }
    }
    val suppressShared by remember(origin, suppressedReturnOriginState) {
        derivedStateOf { suppressedReturnOriginState.value == origin }
    }
    val zBase = hostDepth * SecondaryOverlayZStep

    AnimatedContent(
        targetState = isOpened,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        modifier = modifier,
        label = "sharedCardOrigin_${origin.id}"
    ) { opened ->
        if (opened) {
            // 保持与真实卡片完全一致的测量尺寸，避免打开 / 返回时网格发生位移
            Box(modifier = Modifier.alpha(0f)) {
                content(Modifier)
            }
        } else {
            with(sharedScope) {
                val overlayClip = remember(shape) { OverlayClip(shape) }
                val containerModifier = if (suppressShared) {
                    Modifier
                } else if (!origin.scaleOriginContent) {
                    // 图标型入口：
                    // 保留与目标页的共享边界展开/收折轨迹，但源图标始终保持 1.0x 原尺寸不放大，
                    // 展开时快速原位淡出、收起落位时柔和淡入，彻底避免小图标被拉伸成整屏巨图。
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = origin.containerKey),
                        animatedVisibilityScope = this@AnimatedContent,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 140,
                                delayMillis = 80,
                                easing = GlesMotion.EmphasizedDecelerate
                            )
                        ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = 70,
                                easing = GlesMotion.EmphasizedAccelerate
                            )
                        ),
                        boundsTransform = GlesMotion.sharedBoundsTransform,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                            contentScale = ContentScale.None,
                            alignment = Alignment.Center
                        ),
                        clipInOverlayDuringTransition = overlayClip,
                        zIndexInOverlay = zBase
                    )
                } else {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = origin.containerKey),
                        animatedVisibilityScope = this@AnimatedContent,
                        enter = fadeIn(animationSpec = GlesMotion.sharedFadeInSpec),
                        exit = fadeOut(animationSpec = GlesMotion.sharedFadeOutSpec),
                        boundsTransform = GlesMotion.sharedBoundsTransform,
                        // 入口卡片必须用“整体缩放”而非“重新测量”：
                        // RemeasureToBounds 会把卡片内容按每一帧的动画 bounds 重新排版，
                        // 卡片在收起过程中高度不足，末行被挤出后再出现，形成高度弹跳。
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.TopStart
                        ),
                        clipInOverlayDuringTransition = overlayClip,
                        zIndexInOverlay = zBase
                    )
                }
                val titleKey = origin.titleKey
                val titleModifier = if (!suppressShared && titleKey != null) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = titleKey),
                        animatedVisibilityScope = this@AnimatedContent,
                        enter = fadeIn(animationSpec = GlesMotion.sharedFadeInSpec),
                        exit = fadeOut(animationSpec = GlesMotion.sharedFadeOutSpec),
                        boundsTransform = GlesMotion.sharedBoundsTransform,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart
                        ),
                        zIndexInOverlay = zBase + 1f
                    )
                } else {
                    Modifier
                }

                Box(modifier = containerModifier) {
                    content(titleModifier)
                }
            }
        }
    }
}
