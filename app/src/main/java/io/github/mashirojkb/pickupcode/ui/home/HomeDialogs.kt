package io.github.mashirojkb.pickupcode.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.AppleAnimatedCheckCircle
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.folmeSpringSpec
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.RomRestrictedGuide
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 弹窗退场控制器：在弹窗内部调用 dismiss() 或 dismiss { action() } 时，
 * 先完整播放 115ms 中心微缩淡出动画，再执行回调并卸载弹窗，彻底消除点击关闭时的突兀消失。
 */
class SpringDialogScope internal constructor(
    private val dismissWithAction: (afterDismiss: (() -> Unit)?) -> Unit
) {
    fun dismiss(afterDismiss: (() -> Unit)? = null) {
        dismissWithAction(afterDismiss)
    }
}

internal fun copyPickupCodeToClipboard(context: Context, code: String): Boolean {
    val trimmed = code.trim()
    if (trimmed.isEmpty()) return false
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    clipboard.setPrimaryClip(ClipData.newPlainText("pickup_code", trimmed))
    return true
}

/**
 * 历史包裹关键词过滤（支持取件码、忽略横杠的紧凑码、商品备注、快递房名称大小写不敏感匹配）
 */
internal fun filterPickedUpHistoryItems(
    items: List<PickupItemEntity>,
    query: String,
    stationRules: List<StationRule>
): List<PickupItemEntity> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    val compactQuery = trimmed.replace("-", "").replace(" ", "")
    val rulesByNum = stationRules.associateBy { it.stationNumber }
    return items.filter { item ->
        val compactCode = item.code.replace("-", "").replace(" ", "")
        val stationName = if (item.stationNumber > 0) {
            rulesByNum[item.stationNumber]?.displayName ?: "${item.stationNumber}号快递房"
        } else {
            "待分类快递房"
        }
        item.code.contains(trimmed, ignoreCase = true) ||
            (compactQuery.isNotEmpty() && compactCode.contains(compactQuery, ignoreCase = true)) ||
            item.productName.contains(trimmed, ignoreCase = true) ||
            stationName.contains(trimmed, ignoreCase = true)
    }
}

/**
 * 借鉴 compose-miuix-ui/miuix（MiuixPopupUtils / OverlayDialog）的同窗口弹窗覆盖层宿主：
 * 彻底规避 Android 原生 DialogWindow 独立窗口创建延迟、默认黑幕闪烁及系统 windowAnimations 冲突，
 * 使全应用所有弹窗在主窗口内 120Hz 同步渲染并支持多层嵌套叠放。
 */
@Stable
class DialogOverlayEntry internal constructor(
    val id: Long,
    val zIndex: Float,
    val content: @Composable () -> Unit
)

@Stable
class DialogOverlayHostState {
    private var nextId = 1L
    private var nextZIndex = 1f
    val entries = mutableStateListOf<DialogOverlayEntry>()
    private val entryDepths = mutableStateMapOf<Long, Float>()

    val maxDepthProgress: Float
        get() = entryDepths.values.maxOrNull()?.coerceIn(0f, 1f) ?: 0f

    internal fun register(content: @Composable (entryId: Long) -> Unit): Long {
        val id = nextId++
        val z = nextZIndex++
        entryDepths[id] = 0f
        entries.add(DialogOverlayEntry(id = id, zIndex = z, content = { content(id) }))
        return id
    }

    internal fun updateDepth(id: Long, progress: Float) {
        if (id in entryDepths) {
            entryDepths[id] = progress.coerceIn(0f, 1f)
        }
    }

    internal fun unregister(id: Long) {
        entryDepths.remove(id)
        entries.removeAll { it.id == id }
    }
}

val LocalDialogOverlayHost = staticCompositionLocalOf<DialogOverlayHostState?> { null }

@Composable
fun DialogOverlayHost(
    hostState: DialogOverlayHostState,
    modifier: Modifier = Modifier
) {
    if (hostState.entries.isEmpty()) return
    Box(modifier = modifier.fillMaxSize()) {
        hostState.entries.forEach { entry ->
            key(entry.id) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(entry.zIndex)
                ) {
                    entry.content()
                }
            }
        }
    }
}

/**
 * 严格对齐 compose-miuix-ui/miuix（DialogMotion.Glass）的 HyperOS 液态玻璃弹窗多通道物理动效参数：
 * 缩放+轻浮（Folme 物理弹簧）、面板透明（167ms easeOutSine / 112ms 反向 easeInSine）与冷雾遮罩独立解耦驱动。
 */
internal val DIALOG_ENTER_SCALE_SPRING = folmeSpringSpec(
    damping = 0.84f,
    response = 0.30f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_EXIT_SCALE_SPRING = folmeSpringSpec(
    damping = 0.97f,
    response = 0.30f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_GLASS_FADE_IN_EASING: Easing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)
internal val DIALOG_GLASS_FADE_OUT_EASING: Easing = Easing { fraction ->
    1f - DIALOG_GLASS_FADE_IN_EASING.transform(1f - fraction)
}

/**
 * 全局统一的屏幕正中心液态玻璃弹窗容器：
 * 1. 优先挂载于同窗口 LocalDialogOverlayHost（零独立 DialogWindow 黑幕闪屏与系统动画打架）；
 * 2. 借鉴 miuix DialogMotion.Glass 将缩放/轻浮、面板显隐与冷雾遮罩三通道分离驱动；
 * 3. 所有动画值均仅在 drawBehind / graphicsLayer 绘制阶段读取，进退场全程 120Hz 零重组；
 * 4. 退场时自动收起软键盘，遮罩点击、系统返回键与按钮关闭均经统一 SpringDialogScope 丝滑退场。
 */
@Composable
fun SpringGlassDialog(
    onDismissRequest: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable SpringDialogScope.() -> Unit
) {
    val overlayHost = LocalDialogOverlayHost.current
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestDismissEnabled by rememberUpdatedState(dismissEnabled)
    val latestContent by rememberUpdatedState(content)

    if (overlayHost != null) {
        DisposableEffect(overlayHost) {
            val entryId = overlayHost.register { id ->
                SpringGlassDialogBody(
                    latestOnDismiss = { latestOnDismiss() },
                    latestDismissEnabled = { latestDismissEnabled },
                    interceptBack = true,
                    onDepthProgressChanged = { depth -> overlayHost.updateDepth(id, depth) },
                    content = { latestContent() }
                )
            }
            onDispose {
                overlayHost.unregister(entryId)
            }
        }
    } else {
        Dialog(
            onDismissRequest = { if (latestDismissEnabled) latestOnDismiss() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            LaunchedEffect(dialogWindow) {
                dialogWindow?.apply {
                    setDimAmount(0f)
                    setWindowAnimations(0)
                }
            }
            SpringGlassDialogBody(
                latestOnDismiss = { latestOnDismiss() },
                latestDismissEnabled = { latestDismissEnabled },
                interceptBack = false,
                onDepthProgressChanged = {},
                content = { latestContent() }
            )
        }
    }
}

@Composable
private fun SpringGlassDialogBody(
    latestOnDismiss: () -> Unit,
    latestDismissEnabled: () -> Boolean,
    interceptBack: Boolean,
    onDepthProgressChanged: (Float) -> Unit,
    content: @Composable SpringDialogScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val scale = remember { Animatable(1.07f) }
    val panelAlpha = remember { Animatable(0f) }
    val scrimAlpha = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val triggerDismiss: ((() -> Unit)?) -> Unit = { afterDismiss ->
        if (latestDismissEnabled() && !isDismissing) {
            isDismissing = true
            keyboardController?.hide()
            scope.launch {
                try {
                    coroutineScope {
                        launch {
                            scale.animateTo(
                                targetValue = 0.93f,
                                animationSpec = DIALOG_EXIT_SCALE_SPRING
                            )
                        }
                        launch {
                            panelAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = 110,
                                    easing = DIALOG_GLASS_FADE_OUT_EASING
                                )
                            )
                        }
                        launch {
                            scrimAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = 125,
                                    easing = DIALOG_GLASS_FADE_OUT_EASING
                                )
                            ) {
                                onDepthProgressChanged(value)
                            }
                        }
                    }
                } finally {
                    onDepthProgressChanged(0f)
                    afterDismiss?.invoke()
                    latestOnDismiss()
                }
            }
        }
    }

    if (interceptBack) {
        BackHandler(enabled = true) {
            triggerDismiss(null)
        }
    }

    val dialogScope = remember { SpringDialogScope(triggerDismiss) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = DIALOG_ENTER_SCALE_SPRING
            )
        }
        launch {
            panelAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 155,
                    easing = DIALOG_GLASS_FADE_IN_EASING
                )
            )
        }
        launch {
            scrimAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 155,
                    easing = DIALOG_GLASS_FADE_IN_EASING
                )
            ) {
                onDepthProgressChanged(value)
            }
        }
    }

    val scrimColor = if (isDark) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.26f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val currentScrim = scrimAlpha.value.coerceIn(0f, 1f)
                if (currentScrim > 0.001f) {
                    drawRect(color = scrimColor.copy(alpha = scrimColor.alpha * currentScrim))
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { triggerDismiss(null) }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    alpha = panelAlpha.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .liquidGlassDialog(cornerRadius = AppleCorners.OuterCard)
                .padding(20.dp)
        ) {
            dialogScope.content()
        }
    }
}

@Composable
private fun DialogCloseCircleButton(
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .background(closeBtnBg, CircleShape)
            .clip(CircleShape)
            .appleBounceClick(enabled = enabled, pressedScale = 0.90f, role = Role.Button, onClick = onClick)
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "关闭",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun DialogSquircleIconBadge(
    icon: ImageVector,
    containerColor: Color,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clipAppleIconSquircle()
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 1. 原始短信全文与归类编辑弹窗（点击取件码条右侧三个竖点按钮触发）
 * 支持一键复制取件码，以及待分类/重新归类时顺手记住驿站关键词。
 */
/**
 * 判断取件码记录是否存在真实原始短信（手动输入取件码及历史旧版手动占位文案均不展示原始短信栏）
 */
internal fun hasOriginalSmsMessage(item: PickupItemEntity): Boolean {
    val raw = item.rawMessage.trim()
    if (raw.isEmpty()) return false
    val isLegacyManualPlaceholder =
        item.source == PickupItemEntity.SOURCE_MANUAL &&
            item.senderOrPackage == "user" &&
            raw.startsWith("【手动录入】")
    return !isLegacyManualPlaceholder
}

/**
 * 归属/选择快递房胶囊芯片：
 * 始终保留前置色点占位（未选中为快递房主题色，选中平滑过渡为高对比前景色），
 * 彻底消除选中切换时圆点消失导致宽度突缩与横向列表动画冲突。
 */
@Composable
private fun StationSelectorChip(
    label: String,
    accentColor: Color,
    selected: Boolean,
    groupedSurface: Color,
    onClick: () -> Unit
) {
    val selectedForeground = accessibleOnAccentColor(accentColor)
    val chipBg by animateColorAsState(
        targetValue = if (selected) accentColor else groupedSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_bg"
    )
    val chipTextColor by animateColorAsState(
        targetValue = if (selected) selectedForeground else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_fg"
    )
    val dotColor by animateColorAsState(
        targetValue = if (selected) selectedForeground.copy(alpha = 0.88f) else accentColor,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_dot"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color = chipBg, shape = AppleCorners.PillShape)
            .clip(AppleCorners.PillShape)
            .appleBounceClick(
                pressedScale = 0.94f,
                highlightAlpha = 0.12f,
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = chipTextColor,
            softWrap = false,
            maxLines = 1
        )
    }
}

/**
 * 1. 取件码详情与编辑弹窗（支持查看原始短信、编辑取件码、改派归属快递房、编辑商品备注与删除）
 */
@Composable
fun RawMessageDetailDialog(
    item: PickupItemEntity,
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onSaveChanges: (
        code: String,
        codeChanged: Boolean,
        stationNumber: Int,
        stationChanged: Boolean,
        productRemark: String,
        remarkChanged: Boolean
    ) -> Unit,
    onCopyCode: (PickupItemEntity) -> Unit,
    onDelete: (PickupItemEntity) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val primaryColor = MaterialTheme.colorScheme.primary
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val stationRowState = rememberLazyListState()
    var codeInput by remember(item.id) { mutableStateOf(item.code) }
    var selectedStationNumber by remember(item.id) { mutableIntStateOf(item.stationNumber) }
    var productRemarkInput by remember(item.id) { mutableStateOf(item.productName) }
    val hasOriginalSms = remember(item.id, item.source, item.senderOrPackage, item.rawMessage) {
        hasOriginalSmsMessage(item)
    }

    val cleanCode = codeInput.trim().uppercase()
    val codeChanged = cleanCode.isNotEmpty() && cleanCode != item.code
    val stationChanged = selectedStationNumber != item.stationNumber
    val trimmedRemark = productRemarkInput.trim()
    val remarkChanged = trimmedRemark != item.productName.trim()
    val hasPendingChanges = codeChanged || stationChanged || remarkChanged
    val canConfirm = cleanCode.isNotEmpty()

    LaunchedEffect(item.id) {
        val targetIndex = if (item.stationNumber == 0) {
            stationRules.size
        } else {
            stationRules.indexOfFirst { it.stationNumber == item.stationNumber }
        }
        if (targetIndex >= 0) {
            stationRowState.scrollToItem(targetIndex)
        }
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = cleanCode.ifEmpty { item.code },
                            style = PickupCodeMonospaceStyle.copy(fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.92f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyCode(item.copy(code = cleanCode.ifEmpty { item.code }))
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "复制取件码",
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "复制",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = primaryColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateFormat.format(Date(item.createdAt)),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (hasOriginalSms) {
                    val originalLabel = when {
                        item.rawMessage.contains("\n\n【通知】") -> "原始短信与通知全文"
                        item.source == PickupItemEntity.SOURCE_NOTIFICATION -> "原始通知全文"
                        item.senderOrPackage == "screenshot_ocr" -> "截图识别全文"
                        else -> "原始短信全文"
                    }
                    Text(
                        text = originalLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                            .background(color = groupedSurface, shape = AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = item.rawMessage,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "取件码",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.take(20) },
                    placeholder = { Text("输入取件码", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = RoundedCornerShape(AppleCorners.InnerCard),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "归属快递房",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    state = stationRowState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = stationRules,
                        key = { "detail_station_${it.stationNumber}" }
                    ) { rule ->
                        val num = rule.stationNumber
                        StationSelectorChip(
                            label = rule.displayName,
                            accentColor = stationAccentColor(num, isDark),
                            selected = selectedStationNumber == num,
                            groupedSurface = groupedSurface,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStationNumber = num
                            }
                        )
                    }
                    item(key = "detail_station_0") {
                        StationSelectorChip(
                            label = "待分类快递房",
                            accentColor = stationAccentColor(0, isDark),
                            selected = selectedStationNumber == 0,
                            groupedSurface = groupedSurface,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStationNumber = 0
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "商品备注",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = productRemarkInput,
                    onValueChange = { productRemarkInput = it.replace("\n", " ").replace("\r", "").take(60) },
                    placeholder = { Text("输入商品备注（选填）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = productRemarkInput.isNotEmpty(),
                            enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                            ),
                            exit = fadeOut(tween(durationMillis = 80)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(durationMillis = 90)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(groupedSurface)
                                    .appleBounceClick(pressedScale = 0.88f) {
                                        productRemarkInput = ""
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "清空商品备注",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(AppleCorners.InnerCard),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val detailSaveBg by animateColorAsState(
                targetValue = if (canConfirm) primaryColor else groupedSurface,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "detail_save_bg"
            )
            val detailSaveFg by animateColorAsState(
                targetValue = if (canConfirm) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "detail_save_fg"
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onDelete(item) } },
                    containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 14.dp,
                    height = 42.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除记录",
                        tint = deleteRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = deleteRed,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = {
                        if (hasPendingChanges) {
                            dismiss {
                                onSaveChanges(
                                    cleanCode,
                                    codeChanged,
                                    selectedStationNumber,
                                    stationChanged,
                                    trimmedRemark,
                                    remarkChanged
                                )
                            }
                        } else {
                            dismiss()
                        }
                    },
                    enabled = canConfirm,
                    containerColor = detailSaveBg,
                    borderColor = Color.Transparent,
                    horizontalPadding = 14.dp,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedContent(
                        targetState = hasPendingChanges,
                        transitionSpec = { materialFadeThrough(durationMillis = 160, initialScale = 0.94f) },
                        contentAlignment = Alignment.Center,
                        label = "detail_save_label"
                    ) { pending ->
                        Text(
                            text = if (pending) "保存" else "完成",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = detailSaveFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. 商品名称快速备注弹窗
 */
@Composable
fun EditProductRemarkDialog(
    item: PickupItemEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    var text by remember(item.id) { mutableStateOf(item.productName) }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "编辑商品备注",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "取件码 ${item.code}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { text = it.replace("\n", " ").replace("\r", "").take(60) },
                label = { Text("输入商品备注") },
                maxLines = 3,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (text.isNotEmpty()) {
                    LiquidGlassCapsuleButton(
                        onClick = { text = "" },
                        containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                        borderColor = Color.Transparent,
                        horizontalPadding = 12.dp,
                        height = 42.dp
                    ) {
                        Text(
                            text = "清空",
                            style = MaterialTheme.typography.titleSmall,
                            color = deleteRed,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onConfirm(text.trim()) } },
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 批量将待分类快递房中的包裹移动至指定快递房弹窗
 */
@Composable
fun MoveUnclassifiedStationDialog(
    items: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onSelectStation: (Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "移动到指定快递房",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (items.size == 1) {
                            "将取件码 ${items.first().code} 移至目标快递房"
                        } else {
                            "将当前 ${items.size} 件待分类快递统一移至目标快递房"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                stationRules.forEach { rule ->
                    val stationColor = stationAccentColor(rule.stationNumber, isDark)
                    val rowShape = RoundedCornerShape(AppleCorners.InnerCard)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = groupedSurface, shape = rowShape)
                            .clip(rowShape)
                            .appleBounceClick(pressedScale = 0.975f, highlightAlpha = 0.06f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onSelectStation(rule.stationNumber) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(color = stationColor, shape = CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = rule.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "移入 ›",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3. 添加取件码弹窗（支持指定默认快递房直达添加，默认选中「手动输入取件码」，切换标签时高度固定不跳动）
 */
@Composable
fun AddOrPastePickupDialog(
    stationRules: List<StationRule>,
    initialStationNumber: Int? = null,
    isRecognizingScreenshot: Boolean = false,
    onDismiss: () -> Unit,
    onPasteParse: (String, Int?) -> Unit,
    onEnterScreenshotTab: () -> Unit = {},
    onPickScreenshot: (Int?) -> Unit = {},
    onManualAdd: (code: String, stationNumber: Int, productName: String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    // 默认 tabIndex = 0 即「手动输入」
    var tabIndex by remember { mutableIntStateOf(0) }
    var manualCode by remember { mutableStateOf("") }
    var manualStation by remember(initialStationNumber, stationRules) {
        mutableIntStateOf(initialStationNumber ?: stationRules.firstOrNull()?.stationNumber ?: 0)
    }
    var manualProduct by remember { mutableStateOf("") }
    var rawSmsInput by remember { mutableStateOf("") }

    LaunchedEffect(tabIndex) {
        if (tabIndex == 2) {
            onEnterScreenshotTab()
        }
    }

    val stationListState = rememberLazyListState()
    val targetRule = remember(initialStationNumber, stationRules) {
        initialStationNumber?.let { target ->
            stationRules.firstOrNull { it.stationNumber == target }
        }
    }
    val targetStationName = remember(initialStationNumber, targetRule) {
        when {
            initialStationNumber == null -> null
            initialStationNumber == 0 -> "待分类快递房"
            targetRule != null -> targetRule.displayName
            else -> "${initialStationNumber}号快递房"
        }
    }
    val targetStationAccent = remember(initialStationNumber, isDark) {
        initialStationNumber?.let { target ->
            stationAccentColor(target, isDark)
        } ?: primaryColor
    }

    LaunchedEffect(initialStationNumber, stationRules) {
        val target = initialStationNumber ?: return@LaunchedEffect
        val targetIndex = if (target == 0) {
            stationRules.size
        } else {
            stationRules.indexOfFirst { it.stationNumber == target }
        }
        if (targetIndex >= 0) {
            stationListState.scrollToItem(targetIndex)
        }
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "添加取件码",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    if (targetStationName != null && initialStationNumber != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .background(groupedSurface, AppleCorners.PillShape)
                                .clip(AppleCorners.PillShape)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(11.dp)
                                    .background(targetStationAccent, AppleCorners.PillShape)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = targetStationName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }
            Spacer(modifier = Modifier.height(12.dp))

            LiquidSegmentedControl(
                options = listOf("手动输入", "粘贴短信", "截图识别"),
                selectedIndex = tabIndex,
                onSelectIndex = { if (!isRecognizingScreenshot) tabIndex = it },
                accentColor = primaryColor,
                height = 40.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 8 else -fullWidth / 8 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 8 else fullWidth / 8 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)))
                },
                label = "add_dialog_tab_transition"
            ) { currentTab ->
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 276.dp)
                ) {
                    if (currentTab == 0) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = manualCode,
                                onValueChange = { manualCode = it.take(20) },
                                label = { Text("取件码") },
                                singleLine = true,
                                shape = RoundedCornerShape(AppleCorners.InnerCard),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "选择快递房",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                state = stationListState,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = stationRules,
                                    key = { "station_chip_${it.stationNumber}" }
                                ) { rule ->
                                    val num = rule.stationNumber
                                    StationSelectorChip(
                                        label = rule.displayName,
                                        accentColor = stationAccentColor(num, isDark),
                                        selected = manualStation == num,
                                        groupedSurface = groupedSurface,
                                        onClick = { manualStation = num }
                                    )
                                }
                                item(key = "station_chip_0") {
                                    StationSelectorChip(
                                        label = "待分类快递房",
                                        accentColor = stationAccentColor(0, isDark),
                                        selected = manualStation == 0,
                                        groupedSurface = groupedSurface,
                                        onClick = { manualStation = 0 }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = manualProduct,
                                onValueChange = { manualProduct = it.take(24) },
                                label = { Text("商品备注（选填）") },
                                singleLine = true,
                                shape = RoundedCornerShape(AppleCorners.InnerCard),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val canSaveManual = manualCode.isNotBlank()
                        val saveManualBg by animateColorAsState(
                            targetValue = if (canSaveManual) primaryColor else groupedSurface,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "save_manual_bg"
                        )
                        val saveManualFg by animateColorAsState(
                            targetValue = if (canSaveManual) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "save_manual_fg"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss() },
                                containerColor = groupedSurface,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss { onManualAdd(manualCode, manualStation, manualProduct) } },
                                enabled = canSaveManual,
                                containerColor = saveManualBg,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "保存取件码",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = saveManualFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (currentTab == 1) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (targetStationName != null) {
                                    "粘贴短信解析后将直接归入「$targetStationName」"
                                } else {
                                    "支持多码合并短信，自动拆分为独立记录"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = rawSmsInput,
                                onValueChange = { rawSmsInput = it },
                                placeholder = {
                                    Text("在此粘贴快递短信全文...")
                                },
                                minLines = 4,
                                maxLines = 5,
                                shape = RoundedCornerShape(AppleCorners.InnerCard),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val canParseSms = rawSmsInput.isNotBlank()
                        val parseSmsBg by animateColorAsState(
                            targetValue = if (canParseSms) primaryColor else groupedSurface,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "parse_sms_bg"
                        )
                        val parseSmsFg by animateColorAsState(
                            targetValue = if (canParseSms) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "parse_sms_fg"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss() },
                                containerColor = groupedSurface,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss { onPasteParse(rawSmsInput, initialStationNumber) } },
                                enabled = canParseSms,
                                containerColor = parseSmsBg,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "智能解析入库",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = parseSmsFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(groupedSurface, AppleCorners.InnerCardShape)
                                .clip(AppleCorners.InnerCardShape)
                                .padding(horizontal = 18.dp, vertical = 26.dp)
                        ) {
                            if (isRecognizingScreenshot) {
                                CircularProgressIndicator(
                                    color = primaryColor,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "正在本地离线识别截图…",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "首次加载本地模型约需 1 秒，图片绝不上传",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            } else {
                                DialogSquircleIconBadge(
                                    icon = Icons.Rounded.Image,
                                    containerColor = primaryColor
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (targetStationName != null) {
                                        "识别截图并归入「$targetStationName」"
                                    } else {
                                        "选择快递截图离线识别"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = "支持菜鸟、拼多多、京东及微信截图\n纯本地离线解析，也可从相册直接分享至取件码",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss() },
                                enabled = !isRecognizingScreenshot,
                                containerColor = groupedSurface,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                            LiquidGlassCapsuleButton(
                                onClick = { onPickScreenshot(initialStationNumber) },
                                enabled = !isRecognizingScreenshot,
                                containerColor = if (isRecognizingScreenshot) groupedSurface else primaryColor,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isRecognizingScreenshot) "识别中…" else "选择截图",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isRecognizingScreenshot) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        Color.White
                                    },
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. 长按取件码快捷操作弹窗（弹出「已取」「复制」「编辑」「删除」四项快捷按钮）
 */
@Composable
fun LongPressQuickActionDialog(
    item: PickupItemEntity,
    onDismiss: () -> Unit,
    onConfirmPickedUp: (PickupItemEntity) -> Unit,
    onCopyCode: (PickupItemEntity) -> Unit,
    onEdit: (PickupItemEntity) -> Unit,
    onDelete: (PickupItemEntity) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val checkGreen = if (isDark) AppleGreenButtonDark else AppleGreenLight
    val checkFg = accessibleOnAccentColor(checkGreen)
    val copyBlue = if (isDark) AppleBlueDark else AppleBlueLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = item.code,
                style = PickupCodeMonospaceStyle.copy(fontSize = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.productName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 遵循 Apple HIG Buttons › Style & Role：4 枚等宽等高胶囊按钮，仅主操作「已取」实心突出
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onConfirmPickedUp(item) } },
                    containerColor = checkGreen,
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = checkFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "已取",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = checkFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onCopyCode(item) } },
                    containerColor = copyBlue.copy(alpha = if (isDark) 0.18f else 0.11f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = copyBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "复制",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = copyBlue,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onEdit(item) } },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "编辑",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onDelete(item) } },
                    containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = deleteRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = deleteRed,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 首次安装/未授权时的分步权限引导阶段（受限设置解除 → 短信读取 → 通知读取 → 实况通知提醒）
 */
enum class SmsOnboardingStep {
    RESTRICTED_SETTINGS,
    SMS_PERMISSION,
    NOTIFICATION_ACCESS,
    POST_NOTIFICATIONS
}

/**
 * 5. 首次打开权限引导弹窗：
 * - Android 15+ 侧载受限时，先按当前系统 ROM 清晰指引解除「设置限制 / 受限设置」并一键直达应用信息；
 * - 返回检测到解除后，丝滑过渡至「授权短信读取权限」与「授权通知读取权限」步骤；
 * - 已有权限后自动收起并隐藏，无需在设置页手动开关。
 */
@Composable
fun SmsOnboardingPermissionDialog(
    step: SmsOnboardingStep,
    visibleSteps: List<SmsOnboardingStep>,
    romGuide: RomRestrictedGuide,
    returnedWithoutLift: Boolean,
    hasTriedDirectSmsAfterReturn: Boolean,
    justUnlockedRestricted: Boolean,
    justGrantedSms: Boolean,
    isSmsPermanentlyDenied: Boolean,
    returnedFromNotifWithoutGrant: Boolean,
    onDismiss: () -> Unit,
    onSelectStep: (SmsOnboardingStep) -> Unit = {},
    onOpenAppInfo: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (visibleSteps.size > 1) {
                OnboardingStepIndicatorRow(
                    step = step,
                    steps = visibleSteps,
                    primaryColor = primaryColor,
                    statusGreen = statusGreen,
                    onSelectStep = { target ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectStep(target)
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 5 else fullWidth / 5 }
                    ) + fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing))
                    (enter togetherWith exit).using(
                        SizeTransform(clip = false) { _, _ ->
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        }
                    )
                },
                label = "sms_onboarding_step_transition"
            ) { currentStep ->
                when (currentStep) {
                    SmsOnboardingStep.RESTRICTED_SETTINGS -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = Icons.Rounded.AdminPanelSettings,
                                        containerColor = statusAmber
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "先解除设置限制",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Android 15+ 侧载安全保护",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                                    .padding(horizontal = 14.dp, vertical = 13.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(AppleCorners.PillShape)
                                        .background(primaryColor.copy(alpha = if (isDark) 0.20f else 0.12f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "当前系统 · ${romGuide.romName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryColor,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(9.dp))

                                Text(
                                    text = "通过浏览器或安装包安装的应用\n需先解除系统保护，再开启短信权限",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                AppleInsetDivider()

                                Spacer(modifier = Modifier.height(12.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OnboardingNumberStepRow(
                                        stepNumber = "1",
                                        text = "点击下方「前往应用信息」",
                                        accentColor = primaryColor
                                    )
                                    OnboardingNumberStepRow(
                                        stepNumber = "2",
                                        text = romGuide.stepTwoText,
                                        accentColor = statusAmber
                                    )
                                    OnboardingNumberStepRow(
                                        stepNumber = "3",
                                        text = "返回本应用，继续授权短信读取",
                                        accentColor = statusGreen
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = returnedWithoutLift,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = if (hasTriedDirectSmsAfterReturn) {
                                            "已触发系统安全提示，请点「再次前往」\n在应用信息页解除限制后返回即可"
                                        } else {
                                            "暂未检测到解除，若未找到受限设置\n可先点「直接授权」激活后再前往设置"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (returnedWithoutLift) {
                                            onRequestSmsPermission()
                                        } else {
                                            onSelectStep(SmsOnboardingStep.SMS_PERMISSION)
                                        }
                                    },
                                    containerColor = groupedSurface,
                                    borderColor = Color.Transparent,
                                    horizontalPadding = 10.dp,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (returnedWithoutLift) "直接授权" else "已解除去授权",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAppInfo()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    horizontalPadding = 10.dp,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (returnedWithoutLift) "再次前往" else "前往应用信息",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.SMS_PERMISSION -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = Icons.Rounded.Sms,
                                        containerColor = primaryColor
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "授权短信读取权限",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (justUnlockedRestricted) {
                                                "已解除限制 · 开启后自动识别"
                                            } else {
                                                "自动扫描最近 7 天取件短信"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (justUnlockedRestricted) {
                                                statusGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.MarkEmailRead,
                                    title = "自动提取快递取件码",
                                    subtitle = "扫描最近 7 天短信，过滤验证码",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    title = "纯本地运行，绝不联网",
                                    subtitle = "无网络权限，短信绝不上传云端",
                                    accentColor = statusGreen
                                )
                            }

                            AnimatedVisibility(
                                visible = isSmsPermanentlyDenied,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "系统已限制弹窗，请点「前往应用信息」\n在「权限 → 短信」中允许读取即可",
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = { dismiss() },
                                    containerColor = groupedSurface,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "暂不设置",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSmsPermanentlyDenied) {
                                            onOpenAppInfo()
                                        } else {
                                            onRequestSmsPermission()
                                        }
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isSmsPermanentlyDenied) "前往应用信息" else "授权短信读取",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.NOTIFICATION_ACCESS -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = Icons.Rounded.NotificationsActive,
                                        containerColor = primaryColor
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "授权通知读取权限",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                justGrantedSms -> "短信已开启 · 再开通知不漏单"
                                                justUnlockedRestricted -> "已解除限制 · 开启后自动识别"
                                                else -> "识别拼多多与主流快递应用通知"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (justGrantedSms || justUnlockedRestricted) {
                                                statusGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = "识别拼多多与快递通知",
                                    subtitle = "仅监听主流电商与快递应用，与短信自动合并",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    title = "纯本地运行，绝不联网",
                                    subtitle = "忽略聊天与无关通知，内容绝不上传云端",
                                    accentColor = statusGreen
                                )
                            }

                            AnimatedVisibility(
                                visible = returnedFromNotifWithoutGrant && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "若开关置灰，请先前往应用信息允许受限设置",
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "应用信息",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = primaryColor,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(AppleCorners.PillShape)
                                            .appleBounceClick(pressedScale = 0.94f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenAppInfo()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = { dismiss() },
                                    containerColor = groupedSurface,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "暂不开启",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenNotificationAccessSettings()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "授权通知读取",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.POST_NOTIFICATIONS -> {
                        val onboardingContext = androidx.compose.ui.platform.LocalContext.current
                        val isIsland = remember(onboardingContext) {
                            val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                                .canPostPromotedNotifications(onboardingContext)
                            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                                .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
                                .useIslandTerminology
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = Icons.Rounded.NotificationsActive,
                                        containerColor = statusGreen
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIsland) "开启灵动岛提醒" else "开启实况通知",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isIsland) "下班定时上岛提醒，及时取件" else "下班锁屏常驻提醒，及时取件",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = if (isIsland) "定时灵动岛与锁屏提醒" else "定时与锁屏常驻提醒",
                                    subtitle = "默认每日 17:30～22:00 自动提醒，取完即消失",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    title = "本地静音刷新，不常驻耗电",
                                    subtitle = "无联网权限，可随时在设置中调整或关闭",
                                    accentColor = statusGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = { dismiss() },
                                    containerColor = groupedSurface,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "暂不开启",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRequestPostNotificationsPermission()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "开启通知提醒",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicatorRow(
    step: SmsOnboardingStep,
    steps: List<SmsOnboardingStep>,
    primaryColor: Color,
    statusGreen: Color,
    onSelectStep: (SmsOnboardingStep) -> Unit
) {
    val activeIdx = steps.indexOf(step).coerceAtLeast(0)
    val isUltraCompact = steps.size >= 4
    val isCompact = steps.size >= 3
    val mutedCircleBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        steps.forEachIndexed { index, itemStep ->
            val isDone = index < activeIdx
            val isActive = index == activeIdx
            val circleColor by animateColorAsState(
                targetValue = when {
                    isDone -> statusGreen
                    isActive -> primaryColor
                    else -> mutedCircleBg
                },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "onboarding_step_circle_$index"
            )
            val labelColor by animateColorAsState(
                targetValue = when {
                    isDone -> statusGreen
                    isActive -> MaterialTheme.colorScheme.onSurface
                    else -> mutedText
                },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "onboarding_step_label_$index"
            )
            val labelText = when (itemStep) {
                SmsOnboardingStep.RESTRICTED_SETTINGS -> when {
                    isUltraCompact -> "限制"
                    isCompact -> "解除限制"
                    isDone -> "已解除限制"
                    else -> "解除设置限制"
                }
                SmsOnboardingStep.SMS_PERMISSION -> when {
                    isUltraCompact -> "短信"
                    isCompact -> "短信权限"
                    else -> "授权短信读取"
                }
                SmsOnboardingStep.NOTIFICATION_ACCESS -> when {
                    isUltraCompact -> "读通知"
                    isCompact -> "通知权限"
                    else -> "授权通知读取"
                }
                SmsOnboardingStep.POST_NOTIFICATIONS -> {
                    val stepCtx = androidx.compose.ui.platform.LocalContext.current
                    val isIsland = remember(stepCtx) {
                        val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                            .canPostPromotedNotifications(stepCtx)
                        io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                            .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
                            .useIslandTerminology
                    }
                    when {
                        isUltraCompact -> if (isIsland) "灵动岛" else "实况"
                        isCompact -> if (isIsland) "灵动岛" else "实况通知"
                        else -> if (isIsland) "开启灵动岛" else "开启实况通知"
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(pressedScale = 0.94f) { onSelectStep(itemStep) }
                    .padding(horizontal = if (isCompact) 2.dp else 4.dp, vertical = 2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (isCompact) 18.dp else 20.dp)
                        .clip(CircleShape)
                        .background(circleColor)
                ) {
                    AnimatedContent(
                        targetState = isDone,
                        transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.80f) },
                        contentAlignment = Alignment.Center,
                        label = "onboarding_step_icon_$index"
                    ) { done ->
                        if (done) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 11.dp else 13.dp)
                            )
                        } else {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) Color.White else mutedText,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (isCompact) 12.sp else 12.5.sp,
                        fontWeight = if (isActive) FontWeight.Bold else if (isDone) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = labelColor,
                    softWrap = false,
                    maxLines = 1
                )
            }

            if (index < steps.lastIndex) {
                val connectorColor by animateColorAsState(
                    targetValue = if (index < activeIdx) {
                        statusGreen.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                    },
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    label = "onboarding_connector_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (isCompact) 5.dp else 10.dp)
                        .height(1.5.dp)
                        .clip(AppleCorners.PillShape)
                        .background(connectorColor)
                )
            }
        }
    }
}

@Composable
private fun OnboardingNumberStepRow(
    stepNumber: String,
    text: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                softWrap = false,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        DialogSquircleIconBadge(
            icon = icon,
            containerColor = accentColor,
            size = 32.dp,
            iconSize = 18.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 6. 分享取件码弹窗（仅图片分享，存在商品备注时才显示「不分享商品备注」隐私开关）
 */
@Composable
fun SharePickupMethodDialog(
    selectedCount: Int,
    hasAnyProductRemark: Boolean = true,
    isGeneratingImage: Boolean,
    shouldDismiss: Boolean = false,
    onDismiss: () -> Unit,
    onShareAsImage: (includeRemarks: Boolean) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val imageAccent = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    // 勾选表示「不分享商品备注」（默认勾选以保护隐私；取消勾选则附带商品备注）
    var excludeProductRemark by remember { mutableStateOf(true) }
    val idleControlAlpha by animateFloatAsState(
        targetValue = if (isGeneratingImage) 0.45f else 1f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "share_idle_control_alpha"
    )

    SpringGlassDialog(
        onDismissRequest = onDismiss,
        dismissEnabled = !isGeneratingImage
    ) {
        LaunchedEffect(shouldDismiss) {
            if (shouldDismiss) {
                dismiss()
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    DialogSquircleIconBadge(
                        icon = Icons.Rounded.Share,
                        containerColor = imageAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "分享取件码",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "已选 $selectedCount 件 · 可分享到微信等应用",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.graphicsLayer { alpha = idleControlAlpha }) {
                    DialogCloseCircleButton(
                        enabled = !isGeneratingImage,
                        onClick = { dismiss() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                ShareOptionCard(
                    icon = Icons.Rounded.Image,
                    title = if (isGeneratingImage) "正在准备清单图片..." else "以图片分享",
                    accent = imageAccent,
                    isLoading = isGeneratingImage,
                    enabled = !isGeneratingImage,
                    onClick = { onShareAsImage(hasAnyProductRemark && !excludeProductRemark) }
                )

                if (hasAnyProductRemark) {
                    AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = idleControlAlpha }
                            .appleBounceClick(
                                enabled = !isGeneratingImage,
                                pressedScale = 0.985f,
                                highlightAlpha = 0.05f
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                excludeProductRemark = !excludeProductRemark
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        AppleAnimatedCheckCircle(
                            isSelected = excludeProductRemark,
                            activeColor = imageAccent,
                            unselectedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            contentDescriptionText = if (excludeProductRemark) "取消勾选不分享商品备注" else "勾选不分享商品备注",
                            size = 22.dp,
                            enabled = !isGeneratingImage,
                            onToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                excludeProductRemark = !excludeProductRemark
                            }
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = "不分享商品备注",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LiquidGlassCapsuleButton(
                onClick = { dismiss() },
                enabled = !isGeneratingImage,
                containerColor = groupedSurface,
                borderColor = Color.Transparent,
                height = 42.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = idleControlAlpha }
            ) {
                Text(
                    text = "取消",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ShareOptionCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    isLoading: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .appleBounceClick(enabled = enabled, pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        DialogSquircleIconBadge(
            icon = icon,
            containerColor = accent,
            size = 32.dp,
            iconSize = 18.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        AnimatedContent(
            targetState = title,
            transitionSpec = { materialFadeThrough(durationMillis = 180) },
            label = "share_option_title",
            modifier = Modifier.weight(1f)
        ) { currentTitle ->
            Text(
                text = currentTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { materialFadeThrough(durationMillis = 180) },
            label = "share_option_trailing"
        ) { loading ->
            if (loading) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * 7. 新安装引导弹窗：询问快递房数量并一键生成对应识别规则
 */
@Composable
fun StationCountSetupDialog(
    onDismiss: () -> Unit,
    onConfirmCount: (Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var countText by remember { mutableStateOf("8") }
    val parsedCount = countText.trim().toIntOrNull()
    val isValidCount = parsedCount != null && parsedCount in 1..20
    val confirmBtnBg by animateColorAsState(
        targetValue = if (isValidCount) primaryColor else groupedSurface,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "station_count_confirm_bg"
    )
    val confirmBtnFg by animateColorAsState(
        targetValue = if (isValidCount) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "station_count_confirm_fg"
    )

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = Icons.Rounded.Storefront,
                    containerColor = primaryColor
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "有几个快递房？",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "将自动生成对应数量的识别规则",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(4, 6, 8, 10, 12).forEach { preset ->
                    val selected = parsedCount == preset
                    val presetBg by animateColorAsState(
                        targetValue = if (selected) primaryColor else groupedSurface,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "station_preset_bg_$preset"
                    )
                    val presetFg by animateColorAsState(
                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "station_preset_fg_$preset"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .background(color = presetBg, shape = AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.93f, highlightAlpha = 0.12f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                countText = preset.toString()
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "${preset}个",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = presetFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = countText,
                onValueChange = { input ->
                    countText = input.filter { it.isDigit() }.take(2)
                },
                label = { Text("输入快递房数量（1~20）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = countText.isNotEmpty() && !isValidCount,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "暂不设置",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        parsedCount?.let { count -> dismiss { onConfirmCount(count) } }
                    },
                    enabled = isValidCount,
                    containerColor = confirmBtnBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "确认配置",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = confirmBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 历史包裹记录弹窗（首页最底部「历史包裹」入口点击展开，支持搜索取件码/备注、一键清空、恢复待取与单条删除）
 */
@Composable
fun PickedUpHistoryDialog(
    pickedUpItems: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onRestoreItem: (PickupItemEntity) -> Unit,
    onDeleteItem: (PickupItemEntity) -> Unit,
    onClearAllHistory: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val sameYearFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val fullDateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val rulesByNum = remember(stationRules) { stationRules.associateBy { it.stationNumber } }
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filteredItems = remember(pickedUpItems, searchQuery, stationRules) {
        filterPickedUpHistoryItems(
            items = pickedUpItems,
            query = searchQuery,
            stationRules = stationRules
        )
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 顶部标题栏：Apple Sheet 标题 + 轻量化破坏性「清空」胶囊 + 圆形单色关闭按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "历史包裹",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedContent(
                        targetState = searchQuery.isNotBlank(),
                        transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.96f) },
                        label = "history_subtitle_transition"
                    ) { searching ->
                        if (searching) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RollingCounterText(
                                    count = filteredItems.size,
                                    prefix = "匹配 ",
                                    suffix = " / 共 ${pickedUpItems.size} 件",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            RollingCounterText(
                                count = pickedUpItems.size,
                                prefix = "共 ",
                                suffix = " 件 · 永久保存",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = pickedUpItems.isNotEmpty(),
                        enter = fadeIn(tween(durationMillis = 150)) + scaleIn(
                            initialScale = 0.88f,
                            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                        ),
                        exit = fadeOut(tween(durationMillis = 100)) + scaleOut(
                            targetScale = 0.88f,
                            animationSpec = tween(durationMillis = 110)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(32.dp)
                                .background(
                                    color = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.93f, role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showClearConfirm = true
                                }
                                .padding(horizontal = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "一键清空历史包裹",
                                tint = deleteRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = deleteRed,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .background(closeBtnBg, CircleShape)
                            .clip(CircleShape)
                            .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                dismiss()
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // 与首页完全一致的 Apple iOS 26 胶囊搜索栏
            AnimatedVisibility(
                visible = pickedUpItems.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(durationMillis = 160)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(durationMillis = 110))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(groupedSurface, AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .padding(start = 14.dp, end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索取件码、商品备注或快递房",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(36) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(primaryColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                            ),
                            exit = fadeOut(tween(durationMillis = 80)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(durationMillis = 90)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                        searchQuery = ""
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.18f else 0.10f),
                                            CircleShape
                                        )
                                        .clip(CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除搜索词",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val historyDisplayState = when {
                pickedUpItems.isEmpty() -> 0
                filteredItems.isEmpty() -> 1
                else -> 2
            }
            AnimatedContent(
                targetState = historyDisplayState,
                transitionSpec = {
                    materialFadeThrough(durationMillis = 200, initialScale = 0.97f) using
                        SizeTransform(clip = true) { _, _ ->
                            spring(dampingRatio = 0.88f, stiffness = 420f)
                        }
                },
                label = "history_body_state_transition"
            ) { stateCode ->
                if (stateCode == 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .padding(vertical = 36.dp)
                    ) {
                        Text(
                            text = "暂无历史包裹记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                } else if (stateCode == 1) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .padding(vertical = 32.dp)
                    ) {
                        Text(
                            text = "未找到匹配的历史包裹",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                } else {
                    // Apple iOS 26 Inset Grouped 无缝列表：单层同心圆角容器 + 左侧纵向快递房色标 + 发丝分割线
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp)
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                    ) {
                        itemsIndexed(
                            items = filteredItems,
                            key = { _, item -> item.id }
                        ) { itemIndex, item ->
                            val rule = rulesByNum[item.stationNumber]
                            val accent = stationAccentColor(item.stationNumber, isDark)
                            val stationName = if (item.stationNumber > 0) {
                                rule?.displayName ?: "${item.stationNumber}号快递房"
                            } else {
                                "待分类快递房"
                            }
                            val timestamp = item.createdAt
                            val timeText = remember(timestamp, currentYear) {
                                val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                                if (cal.get(Calendar.YEAR) == currentYear) {
                                    sameYearFormat.format(Date(timestamp))
                                } else {
                                    fullDateFormat.format(Date(timestamp))
                                }
                            }
                            val codeFontSize = when {
                                item.code.length >= 14 -> 16.sp
                                item.code.length >= 11 -> 18.sp
                                else -> 20.sp
                            }

                            Column(
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                    .fillMaxWidth()
                            ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                // 第一行：与主界面/桌面小组件 1:1 同源的纵向色标 + 主文本色快递房名 + 等宽时间戳
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.5.dp)
                                                .height(13.dp)
                                                .background(accent, AppleCorners.PillShape)
                                        )
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = stationName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = timeText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // 第二行：高对比特粗取件码 + 无框 iOS 胶囊操作按钮
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.code,
                                        style = PickupCodeMonospaceStyle.copy(
                                            fontSize = codeFontSize,
                                            lineHeight = 23.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .height(30.dp)
                                                .background(
                                                    primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                                    AppleCorners.PillShape
                                                )
                                                .clip(AppleCorners.PillShape)
                                                .appleBounceClick(pressedScale = 0.92f, role = Role.Button) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onRestoreItem(item)
                                                }
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                contentDescription = "恢复待取",
                                                tint = primaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "恢复",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = primaryColor,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .background(
                                                    deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f),
                                                    CircleShape
                                                )
                                                .clip(CircleShape)
                                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onDeleteItem(item)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "删除记录",
                                                tint = deleteRed,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }

                                // 第三行（可选）：商品备注
                                if (item.productName.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.productName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = Int.MAX_VALUE,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (itemIndex in 0 until filteredItems.lastIndex) {
                                AppleInsetDivider(startIndent = 14.dp, endIndent = 14.dp)
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showClearConfirm) {
        SpringGlassDialog(onDismissRequest = { showClearConfirm = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "清空全部历史包裹？",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "将永久删除全部 ${pickedUpItems.size} 条已取记录，删除后无法恢复。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                // Apple HIG Buttons › Style：同宽同高胶囊按钮，仅以样式区分取消与破坏性确认
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss() },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            dismiss {
                                searchQuery = ""
                                onClearAllHistory()
                            }
                        },
                        containerColor = deleteRed,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "确认清空",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
