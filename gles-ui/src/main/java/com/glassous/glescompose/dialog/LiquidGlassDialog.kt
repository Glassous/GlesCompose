package com.glassous.glescompose.dialog

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.glassous.glescompose.glass.LocalFloatingSheetBackdrop
import com.glassous.glescompose.glass.LocalLiquidGlassEnabled
import com.glassous.glescompose.glass.LocalRootBackdrop
import com.glassous.glescompose.glass.defaultTonalCardColor
import com.glassous.glescompose.glass.glassSurface
import com.glassous.glescompose.glass.isDarkSurface
import com.glassous.glescompose.motion.GlesMotion
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val LocalDialogActionBackdrop = compositionLocalOf<Backdrop?> { null }

/** 液态玻璃弹窗配置参数。 */
@Immutable
data class LiquidGlassDialogProperties(
    val dismissOnBackPress: Boolean = true,
    val dismissOnClickOutside: Boolean = true,
)

/** 液态玻璃弹窗默认尺寸、形状与底色。 */
object LiquidGlassDialogDefaults {
    val Shape: Shape = RoundedCornerShape(28.dp)
    val MaxWidth = 560.dp

    val containerColor: Color
        @Composable get() = defaultTonalCardColor()

    val scrimColor: Color
        @Composable get() = MaterialTheme.colorScheme.scrim.copy(alpha = 0.34f)
}

@Stable
internal class LiquidGlassDialogEntry(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    properties: LiquidGlassDialogProperties,
    content: @Composable ColumnScope.() -> Unit,
) {
    val id: Any = Any()
    var onDismissRequest by mutableStateOf(onDismissRequest)
    var modifier by mutableStateOf(modifier)
    var shape by mutableStateOf(shape)
    var containerColor by mutableStateOf(containerColor)
    var contentColor by mutableStateOf(contentColor)
    var properties by mutableStateOf(properties)
    var content by mutableStateOf(content)
    var closing by mutableStateOf(false)

    fun update(
        onDismissRequest: () -> Unit,
        modifier: Modifier,
        shape: Shape,
        containerColor: Color,
        contentColor: Color,
        properties: LiquidGlassDialogProperties,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        this.onDismissRequest = onDismissRequest
        this.modifier = modifier
        this.shape = shape
        this.containerColor = containerColor
        this.contentColor = contentColor
        this.properties = properties
        this.content = content
    }
}

/** 同窗口内液态玻璃弹窗宿主状态。 */
@Stable
class LiquidGlassDialogHostState {
    internal val entries = mutableStateListOf<LiquidGlassDialogEntry>()

    internal fun attach(entry: LiquidGlassDialogEntry) {
        entry.closing = false
        if (entries.none { it.id == entry.id }) entries.add(entry)
    }

    internal fun detach(entry: LiquidGlassDialogEntry) {
        // 先标记关闭，交由 Overlay 播放退场动画后再真正从 entries 移除。
        entry.closing = true
    }

    internal fun remove(entry: LiquidGlassDialogEntry) {
        entries.removeAll { it.id == entry.id }
    }
}

@Composable
fun rememberLiquidGlassDialogHostState(): LiquidGlassDialogHostState =
    remember { LiquidGlassDialogHostState() }

val LocalLiquidGlassDialogHost = compositionLocalOf<LiquidGlassDialogHostState?> { null }

/** 供弹窗内容中的按钮请求关闭。宿主先播放退出动画，再回调 onDismissRequest。 */
val LocalLiquidGlassDialogDismiss = compositionLocalOf<() -> Unit> {
    error("No LiquidGlassDialog in this composition")
}

/**
 * 放置在根布局最顶层的液态玻璃弹窗宿主容器（位于 [com.glassous.glescompose.sheet.FloatingBottomSheetHost] 之上）。
 */
@Composable
fun LiquidGlassDialogHost(
    hostState: LiquidGlassDialogHostState,
    modifier: Modifier = Modifier,
) {
    if (hostState.entries.isEmpty()) return
    Box(modifier = modifier.fillMaxSize().zIndex(110f)) {
        hostState.entries.forEach { entry ->
            key(entry.id) {
                LiquidGlassDialogOverlay(
                    onDismissRequest = entry.onDismissRequest,
                    modifier = entry.modifier,
                    shape = entry.shape,
                    containerColor = entry.containerColor,
                    contentColor = entry.contentColor,
                    properties = entry.properties,
                    closing = entry.closing,
                    onExitComplete = { hostState.remove(entry) },
                    content = entry.content,
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassDialogOverlay(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    properties: LiquidGlassDialogProperties,
    closing: Boolean,
    onExitComplete: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestOnExitComplete by rememberUpdatedState(onExitComplete)
    val latestProperties by rememberUpdatedState(properties)
    val progress = remember { Animatable(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }

    val isDark = isDarkSurface()
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current
    val backdrop = LocalRootBackdrop.current ?: LocalFloatingSheetBackdrop.current
    val exportedBackdrop = rememberLayerBackdrop()
    val translucentContainerColor = if (containerColor == Color.Transparent) {
        Color.Transparent
    } else {
        containerColor.copy(alpha = if (isDark) 0.76f else 0.80f)
    }
    val scrimColor = LiquidGlassDialogDefaults.scrimColor
    val density = LocalDensity.current
    val maxWidth = LiquidGlassDialogDefaults.MaxWidth

    fun dismiss() {
        if (dismissing || closing) return
        dismissing = true
        dismissJob = scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 170,
                    easing = GlesMotion.EmphasizedAccelerate,
                ),
            )
            latestOnDismiss()
        }
    }

    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        val running = dismissJob
        if (running != null) {
            running.join()
        } else if (!dismissing) {
            dismissing = true
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 170,
                    easing = GlesMotion.EmphasizedAccelerate,
                ),
            )
        }
        latestOnExitComplete()
    }

    LaunchedEffect(Unit) {
        if (!closing && !dismissing) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
            )
        }
    }

    BackHandler(enabled = properties.dismissOnBackPress && !closing && !dismissing) { dismiss() }

    Box(modifier = Modifier.fillMaxSize().imePadding()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(progress.value.coerceIn(0f, 1f))
                .background(scrimColor)
                .then(
                    if (properties.dismissOnClickOutside && !closing && !dismissing) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { dismiss() },
                        )
                    } else {
                        Modifier
                    }
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .then(modifier)
                    .graphicsLayer {
                        val rawP = progress.value
                        val clampedP = rawP.coerceIn(0f, 1f)
                        // 不对 rawP 做 1f 截断，完整保留弹簧过冲回弹的 Q 弹幅度
                        val scale = (0.84f + 0.16f * rawP).coerceAtLeast(0.5f)
                        scaleX = scale
                        scaleY = scale
                        translationY = with(density) { 18.dp.toPx() } * (1f - rawP)
                        alpha = (clampedP * 1.4f).coerceIn(0f, 1f)
                        shadowElevation = with(density) { 24.dp.toPx() } * clampedP
                        this.shape = shape
                        clip = true
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
            ) {
                // Refract only the glass layer, leaving scrolling content and
                // the button lenses independent from the outer bevel.
                Box(
                    Modifier.matchParentSize()
                        .dialogGlassEdge(shape, liquidGlassEnabled)
                        .glassSurface(
                            backdrop = backdrop,
                            shape = { shape },
                            tintColor = translucentContainerColor,
                            blurRadius = 26.dp,
                            refractionHeight = DialogRefractionHeight,
                            refractionAmount = DialogRefractionAmount,
                            edgeSamplingMargin = true,
                            liquidGlassEnabled = liquidGlassEnabled,
                            exportedBackdrop = exportedBackdrop,
                            depthEffect = true,
                        )
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = Color.Transparent,
                    contentColor = contentColor,
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides contentColor,
                        LocalLiquidGlassDialogDismiss provides { dismiss() },
                        LocalDialogActionBackdrop provides if (liquidGlassEnabled && backdrop != null) exportedBackdrop else null,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 液态玻璃弹窗容器：在主窗口内录制根内容作为采样源，渲染半透明模糊折射玻璃卡片。
 * 自定义按钮使用 [LiquidGlassDialogAction] 包裹。确认弹窗会自动为两个操作槽位添加胶囊。
 * 需要在根布局提供 [LocalRootBackdrop] 与 [LiquidGlassDialogHost]；未提供宿主时回退为系统 Dialog。
 */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = LiquidGlassDialogDefaults.Shape,
    containerColor: Color = LiquidGlassDialogDefaults.containerColor,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    properties: LiquidGlassDialogProperties = LiquidGlassDialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val hostState = LocalLiquidGlassDialogHost.current
    if (hostState == null) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                dismissOnBackPress = properties.dismissOnBackPress,
                dismissOnClickOutside = properties.dismissOnClickOutside,
            ),
        ) {
            Surface(
                modifier = modifier.dialogGlassEdge(shape, LocalLiquidGlassEnabled.current),
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
            ) {
                CompositionLocalProvider(
                    LocalLiquidGlassDialogDismiss provides onDismissRequest,
                    LocalDialogActionBackdrop provides null,
                ) {
                    Column(content = content)
                }
            }
        }
        return
    }
    val entry = remember {
        LiquidGlassDialogEntry(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            properties = properties,
            content = content,
        )
    }
    SideEffect {
        entry.update(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            properties = properties,
            content = content,
        )
    }
    DisposableEffect(entry) {
        hostState.attach(entry)
        onDispose { hostState.detach(entry) }
    }
}

/**
 * 液态玻璃 AlertDialog：与 Material3 [androidx.compose.material3.AlertDialog] 槽位布局一致，
 * 卡片本体使用液态玻璃材质。
 */
@Composable
fun LiquidGlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = LiquidGlassDialogDefaults.containerColor,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = LiquidGlassDialogDefaults.Shape,
    properties: LiquidGlassDialogProperties = LiquidGlassDialogProperties(),
) {
    LiquidGlassDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        properties = properties,
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            if (icon != null) {
                Box(Modifier.padding(bottom = 16.dp)) { icon() }
            }
            if (title != null) {
                ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
            }
            if (text != null) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                        Box(Modifier.padding(top = if (title != null) 16.dp else 0.dp)) { text() }
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (dismissButton != null) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        LiquidGlassDialogAction(content = dismissButton)
                    }
                }
                LiquidGlassDialogAction(content = confirmButton)
            }
        }
    }
}
