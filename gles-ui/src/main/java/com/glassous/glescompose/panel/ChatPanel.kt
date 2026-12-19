@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.glassous.glescompose.panel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.glassous.glescompose.glass.LocalPageContentBackdrop
import com.glassous.glescompose.glass.glassSurface
import com.glassous.glescompose.glass.isDarkSurface
import com.glassous.glescompose.layout.LocalTopContentInset
import com.glassous.glescompose.motion.GlesMotion
import com.glassous.glescompose.navigation.LocalSecondaryHostDepth
import com.glassous.glescompose.navigation.SecondaryPageSurface
import com.glassous.glescompose.topbar.GlassTopBarIconButton
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/** 聊天主页头像 / 昵称与面板顶栏共享元素所用的键。 */
object ChatPanelKeys {
    const val Avatar = "gles_chat_panel_avatar"
    const val Name = "gles_chat_panel_name"
}

/** 透明插画可完全跳过圆形裁切、填充和描边。 */
private fun Modifier.avatarFrame(enabled: Boolean, surface: Color, line: Color): Modifier =
    if (enabled) clip(CircleShape).background(surface).border(1.dp, line, CircleShape) else this

/** 头像与昵称使用和面板相同的缓动，拖动和取消时均能沿原路径定位。 */
val ChatPanelBoundsTransform = BoundsTransform { _, _ ->
    tween<Rect>(GlesMotion.ScreenMillis, easing = FastOutSlowInEasing)
}

/**
 * 聊天页头像 + 昵称入口（居中纵排），昵称使用液态玻璃胶囊。
 * [avatarSize] 控制入口头像的实际布局尺寸，便于与来源图片在共享转场时同步缩放。
 *
 * 必须放在 [SharedTransitionScope] 内并与面板的
 * `motion.transition.AnimatedVisibility { ChatPanelOverlay(...) }` 配合使用：
 * - 点击后打开面板，头像和昵称以 `sharedElement` 连续飞行到面板顶栏；
 * - 面板打开期间自身隐藏，返回 / 下滑收起时从面板顶栏飞回原位。
 */
@Composable
fun ChatProfileHeader(
    motion: ChatPanelMotion,
    sharedTransitionScope: SharedTransitionScope,
    title: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    showAvatarFrame: Boolean = true,
    avatarSize: Dp = 60.dp,
    avatar: @Composable (Modifier) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkSurface()
    val surface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val line = scheme.outlineVariant

    motion.transition.AnimatedVisibility(
        visible = { !it },
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = modifier,
    ) {
        val avatarSharedModifier = with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = motion to ChatPanelKeys.Avatar),
                animatedVisibilityScope = this@AnimatedVisibility,
                boundsTransform = ChatPanelBoundsTransform,
                zIndexInOverlay = 2f,
            )
        }
        val nameSharedModifier = with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = motion to ChatPanelKeys.Name),
                animatedVisibilityScope = this@AnimatedVisibility,
                boundsTransform = ChatPanelBoundsTransform,
                zIndexInOverlay = 2f,
            )
        }
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpen,
                )
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = avatarSharedModifier
                    .size(avatarSize)
                    .avatarFrame(showAvatarFrame, surface, line),
                contentAlignment = Alignment.Center,
            ) {
                avatar(Modifier.fillMaxSize())
            }
            Spacer(modifier = Modifier.height(6.dp))
            ChatNicknamePill(
                motion = motion,
                name = title,
                modifier = nameSharedModifier,
            )
        }
    }
}

/**
 * 聊天面板浮层（点击头像 / 昵称后展开的整页）：
 * - 与 [ChatProfileHeader] 通过同一组头像 / 昵称共享元素连续过渡；
 * - 面板头部在展开态为大头像纵排，上滑或滚动时压缩为紧凑顶栏并固定在顶部，
 *   贴顶后的顶栏高度、液态玻璃返回键与底部羽化与 demo 通用顶栏一致；
 * - 下滑先恢复大头像，继续下拉触发预测性返回（跟手缩小 / 圆角 / 背景景深），松手收起面板；
 * - 面板打开时对背后页面内容应用 [chatPanelBackdrop] 景深与渐进模糊；
 * - 下方内容完全由调用方通过 [content] 提供，不内置步骤 / 文件切换等业务功能。
 */
@Composable
fun AnimatedVisibilityScope.ChatPanelOverlay(
    motion: ChatPanelMotion,
    sharedTransitionScope: SharedTransitionScope,
    title: String,
    avatar: @Composable (Modifier) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onEditAvatar: (() -> Unit)? = null,
    onEditName: (() -> Unit)? = null,
    edgeFeatherEnabled: Boolean = true,
    showAvatarFrame: Boolean = true,
    content: @Composable () -> Unit = {},
) = ChatPanelOverlay(
    motion = motion,
    sharedTransitionScope = sharedTransitionScope,
    title = title,
    avatar = avatar,
    onDismiss = onDismiss,
    backgroundBackdrop = null,
    modifier = modifier,
    onEditAvatar = onEditAvatar,
    onEditName = onEditName,
    edgeFeatherEnabled = edgeFeatherEnabled,
    showAvatarFrame = showAvatarFrame,
    content = content,
)

/** Uses the chat content underneath the expanded panel as part of its glass backdrop. */
@Composable
fun AnimatedVisibilityScope.ChatPanelOverlay(
    motion: ChatPanelMotion,
    sharedTransitionScope: SharedTransitionScope,
    title: String,
    avatar: @Composable (Modifier) -> Unit,
    onDismiss: () -> Unit,
    backgroundBackdrop: Backdrop?,
    modifier: Modifier = Modifier,
    onEditAvatar: (() -> Unit)? = null,
    onEditName: (() -> Unit)? = null,
    edgeFeatherEnabled: Boolean = true,
    showAvatarFrame: Boolean = true,
    content: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkSurface()
    val canvas = scheme.background
    val surface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLow
    val line = scheme.outlineVariant
    val topInset = LocalTopContentInset.current
    val topInsetPx = with(LocalDensity.current) { topInset.toPx() }
    val topBarHeightPx = with(LocalDensity.current) { 56.dp.toPx() }
    // 面板内容层单独录制，供顶栏昵称胶囊与液态玻璃返回键采样；头部位于录制层外，避免自采样循环。
    val panelBackdrop = rememberLayerBackdrop()
    val headerBackdrop = if (backgroundBackdrop == null) panelBackdrop else rememberCombinedBackdrop(backgroundBackdrop, panelBackdrop)

    val avatarSharedModifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = motion to ChatPanelKeys.Avatar),
            animatedVisibilityScope = this@ChatPanelOverlay,
            boundsTransform = ChatPanelBoundsTransform,
            zIndexInOverlay = 2f,
        )
    }
    val nameSharedModifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = motion to ChatPanelKeys.Name),
            animatedVisibilityScope = this@ChatPanelOverlay,
            boundsTransform = ChatPanelBoundsTransform,
            zIndexInOverlay = 2f,
        )
    }
    val pinned = motion.pinned
    val expanded = 1f - motion.collapse
    val headerHeight = 56.dp + ChatHeaderRange * expanded
    val fadeHeight = 64.dp * expanded
    val fadePx = with(LocalDensity.current) { fadeHeight.toPx() }
    val cardBackground = remember(fadePx, canvas) {
        Brush.verticalGradient(
            0f to canvas.copy(alpha = 0f),
            0.2f to canvas.copy(alpha = 0.08f),
            0.5f to canvas.copy(alpha = 0.50f),
            0.8f to canvas.copy(alpha = 0.92f),
            1f to canvas,
            endY = fadePx.coerceAtLeast(1f),
        )
    }
    val bodyDrag = rememberDraggableState { delta -> motion.drag(delta) }
    val headerDrag = rememberDraggableState { delta -> motion.drag(delta, fromBody = false) }

    CompositionLocalProvider(LocalPageContentBackdrop provides headerBackdrop) {
        // 背景由面板自己连续绘制，贴顶时不切换到另一层不透明底色。
        SecondaryPageSurface(
            hostLevel = LocalSecondaryHostDepth.current,
            floating = !pinned,
            backgroundColor = Color.Transparent,
            predictiveProgress = { motion.back.value.coerceIn(0f, 1f) * motion.amount },
            predictiveSwipeEdge = motion.edge,
            predictiveTouchYOffsetPx = { motion.touchY * motion.amount },
            modifier = modifier.graphicsLayer {
                if (pinned) {
                    alpha = motion.amount
                    scaleX = 0.90f + 0.10f * motion.amount
                    scaleY = scaleX
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(motion),
            ) {
                // 内容层单独录制，头部在其外部绘制，玻璃采样不会形成自引用循环。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(panelBackdrop)
                        .drawBehind { drawRect(canvas, alpha = motion.collapse * if (pinned) 1f else motion.amount) },
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .draggable(
                                state = bodyDrag,
                                orientation = Orientation.Vertical,
                                enabled = motion.dragEnabled,
                                onDragStopped = { motion.settle(it) },
                            ),
                    ) {
                        // 让渐变延伸到昵称背后，保留原先的头像、昵称和首行位置。
                        Spacer(Modifier.statusBarsPadding().height(headerHeight - fadeHeight))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .graphicsLayer {
                                    if (!pinned) {
                                        val remaining = 1f - motion.amount
                                        translationY = size.height * remaining
                                        alpha = motion.amount
                                        val radius = 4.dp.toPx() * remaining
                                        renderEffect = if (radius > 0.5f) {
                                            BlurEffect(radius, radius, TileMode.Decal)
                                        } else {
                                            null
                                        }
                                    }
                                }
                                // 渐变和卡片共用位移、透明度与模糊，入场和返回时不会在头像下方留下横带。
                                .background(cardBackground)
                                .padding(top = fadeHeight),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                                content()
                            }
                        }
                    }
                    // 贴顶后模拟 demo 通用顶栏的底边羽化，让下方列表顶部柔和融入顶栏；关闭羽化时不绘制。
                    if (edgeFeatherEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(topInset + 56.dp + 16.dp)
                                .graphicsLayer {
                                    alpha = (((motion.collapse - 0.6f) / 0.4f).coerceIn(0f, 1f)) * motion.amount
                                }
                                .drawBehind {
                                    val headerBottom = topInsetPx + topBarHeightPx
                                    drawRect(canvas, size = Size(size.width, headerBottom))
                                    val fadeSize = (size.height - headerBottom).coerceAtLeast(0.01f)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(canvas, canvas.copy(alpha = 0f)),
                                            startY = headerBottom,
                                            endY = size.height,
                                        ),
                                        topLeft = Offset(0f, headerBottom),
                                        size = Size(size.width, fadeSize),
                                    )
                                },
                        )
                    }
                }
                ChatPanelHeader(
                    motion = motion,
                    modifier = Modifier.draggable(
                        state = headerDrag,
                        orientation = Orientation.Vertical,
                        enabled = motion.dragEnabled,
                        onDragStopped = { motion.settle(it) },
                    ),
                    height = headerHeight - 20.dp * expanded,
                    avatarModifier = avatarSharedModifier,
                    showAvatarFrame = showAvatarFrame,
                    nameModifier = nameSharedModifier,
                    title = title,
                    avatar = avatar,
                    onEditAvatar = onEditAvatar,
                    onEditName = onEditName,
                    onDismiss = onDismiss,
                    surface = surface,
                    line = line,
                )
            }
        }
    }
}

/** 只布局一次头像和昵称。由同一对共享元素从居中纵排连续过渡到紧凑标题栏。 */
@Composable
private fun ChatPanelHeader(
    motion: ChatPanelMotion,
    modifier: Modifier,
    height: Dp,
    avatarModifier: Modifier,
    showAvatarFrame: Boolean,
    nameModifier: Modifier,
    title: String,
    avatar: @Composable (Modifier) -> Unit,
    onEditAvatar: (() -> Unit)?,
    onEditName: (() -> Unit)?,
    onDismiss: () -> Unit,
    surface: androidx.compose.ui.graphics.Color,
    line: androidx.compose.ui.graphics.Color,
) {
    val t = motion.collapse
    val avatarSize = lerp(96.dp, 36.dp, t)
    Box(
        modifier
            .fillMaxWidth()
            .clickable(
                enabled = !motion.pinned,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .statusBarsPadding()
            .height(height),
    ) {
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                Box(
                    modifier = avatarModifier
                        .size(avatarSize)
                        .avatarFrame(showAvatarFrame, surface, line)
                        .then(if (onEditAvatar != null) Modifier.clickable(onClick = onEditAvatar) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    avatar(Modifier.fillMaxSize())
                }
                ChatNicknamePill(
                    motion = motion,
                    name = title,
                    modifier = nameModifier.widthIn(max = 260.dp),
                    fontSize = lerp(ExpandedNameSize, PinnedNameSize, t),
                    horizontalPadding = lerp(14.dp, 10.dp, t),
                    verticalPadding = lerp(5.dp, 2.dp, t),
                    maxWidth = ExpandedNameWidth,
                    onClick = onEditName,
                )
            },
        ) { children, constraints ->
            val width = constraints.maxWidth
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val avatarPlaceable = children[0].measure(loose)
            val inset = lerp(32.dp, 132.dp, t)
            val name = children[1].measure(loose.copy(maxWidth = (width - inset.roundToPx()).coerceAtLeast(0)))
            layout(width, constraints.maxHeight) {
                // 先让头像向返回键右侧靠拢，再让昵称升到同行，避免中途重叠。
                val xProgress = 1f - (1f - t) * (1f - t) * (1f - t)
                fun x(childWidth: Int, end: Dp): Int {
                    val start = (width - childWidth) / 2f
                    return (start + (end.toPx() - start) * xProgress).roundToInt()
                }
                avatarPlaceable.placeRelative(x(avatarPlaceable.width, 68.dp), lerp(24.dp, 10.dp, t).roundToPx())
                val y = 132.dp.toPx() * (1f - t) + (28.dp.toPx() - name.height / 2f) * t
                val nameX = x(name.width, 106.dp).coerceAtMost((width - name.width).coerceAtLeast(0))
                val nameY = (y + 44.dp.toPx() * t * (1f - t)).roundToInt()
                name.placeRelative(nameX, nameY.coerceAtMost((constraints.maxHeight - name.height).coerceAtLeast(0)))
            }
        }
        AnimatedVisibility(
            visible = motion.pinned,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(90)),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 6.dp),
        ) {
            // 与 demo 通用固定顶栏一致的液态玻璃圆形返回键（同行 56dp 高度居中）。
            GlassTopBarIconButton(
                onClick = onDismiss,
                size = 44.dp,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private val CompactNameSize = 15.5.sp
private val ExpandedNameSize = 22.sp
private val PinnedNameSize = 18.sp
private val CompactNameWidth = 200.dp
private val ExpandedNameWidth = 220.dp

/** 液态玻璃昵称胶囊：采样页面内容 backdrop，不可用时回退为不透明胶囊。 */
@Composable
private fun ChatNicknamePill(
    motion: ChatPanelMotion,
    name: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = CompactNameSize,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 4.dp,
    maxWidth: Dp = CompactNameWidth,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isDarkSurface()
    val surface = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val line = scheme.outlineVariant
    val backdrop = LocalPageContentBackdrop.current
    Box(
        modifier = modifier
            .glassSurface(
                backdrop = backdrop,
                shape = { CircleShape },
                tintColor = surface.copy(alpha = if (isDark) 0.60f else 0.68f),
                blurRadius = 16.dp,
                refractionHeight = 10.dp,
                refractionAmount = 20.dp,
                depthEffect = true,
                chromaticAberration = false,
            )
            .border(0.5.dp, line.copy(alpha = 0.65f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            fontSize = ExpandedNameSize,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            // 两端和折叠途中都用同一字号、同一行宽排版。共享边界的像素取整只影响
            // 绘制比例，不能用它反推 Text 的测量宽度，否则少一个像素就会截断群人数。
            modifier = Modifier.layout { measurable, constraints ->
                val baseSize = ExpandedNameSize.toPx()
                val lineWidth = CompactNameWidth.toPx() * baseSize / CompactNameSize.toPx()
                val text = measurable.measure(Constraints(maxWidth = lineWidth.roundToInt()))
                val animating = !isLookingAhead && motion.transition.currentState != motion.transition.targetState
                val size = if (animating) {
                    val panelSize = lerp(ExpandedNameSize, PinnedNameSize, motion.collapse)
                    lerp(CompactNameSize, panelSize, motion.amount)
                } else fontSize
                val limit = if (animating) lerp(CompactNameWidth, ExpandedNameWidth, motion.amount) else maxWidth
                val available = minOf(limit.toPx(), constraints.maxWidth.toFloat())
                val scale = minOf(size.toPx() / baseSize, available / text.width.coerceAtLeast(1))
                val height = constraints.constrainHeight(maxOf(24.sp.roundToPx(), (text.height * scale).roundToInt()))
                layout((text.width * scale).roundToInt(), height) {
                    text.placeWithLayer(0, (height - text.height) / 2) {
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        scaleX = scale
                        scaleY = scale
                    }
                }
            },
        )
    }
}
