package io.github.mashirojkb.pickupcode.ui.settings

import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.localapi.LOCAL_API_PORT
import io.github.mashirojkb.pickupcode.localapi.PickupLocalApiServer
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.AppBrandIcon
import io.github.mashirojkb.pickupcode.ui.components.CONTROL_POP_SPRING
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.REORDER_DISPLACE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.REORDER_SETTLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.ReorderItemInterval
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.clampReorderDragOffset
import io.github.mashirojkb.pickupcode.ui.components.computeReorderNeighborTargetOffsets
import io.github.mashirojkb.pickupcode.ui.components.computeReorderSettleTarget
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleContinuousCornerShape
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleContinuous
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val GITHUB_REPO_URL = "https://github.com/2407922638/pickupcode-local-api"
private const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
private const val GITHUB_API_DOC_URL = "$GITHUB_REPO_URL/blob/main/docs/LOCAL_API.md"

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasSmsPermission: Boolean,
    hasNotificationAccess: Boolean = false,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit = {},
    onToggleCainiaoAppBanner: (Boolean) -> Unit,
    onToggleCainiaoBanner: (Boolean) -> Unit,
    onToggleTaobaoBanner: (Boolean) -> Unit,
    onTogglePinduoduoBanner: (Boolean) -> Unit,
    onToggleJdBanner: (Boolean) -> Unit,
    onToggleJdOrderBanner: (Boolean) -> Unit = {},
    onToggleDouyinBanner: (Boolean) -> Unit,
    onSelectPickupSortMode: (PickupSortMode) -> Unit,
    onToggleStationCollapse: (Boolean) -> Unit = {},
    onToggleStationMarkAll: (Boolean) -> Unit = {},
    onToggleWidgetProductRemark: (Boolean) -> Unit = {},
    onToggleUseOriginalBrandIcons: (Boolean) -> Unit = {},
    onToggleAutoDeleteScreenshotAfterOcr: (Boolean) -> Unit = {},
    hasPostNotificationsPermission: Boolean = true,
    canPostPromotedNotifications: Boolean = true,
    canScheduleExactAlarms: Boolean = true,
    isIgnoringBatteryOptimizations: Boolean = false,
    isLiveUpdateActive: Boolean = false,
    onToggleLiveUpdateEnabled: (Boolean) -> Unit = {},
    onSelectLiveUpdateMode: (LiveUpdateMode) -> Unit = {},
    onUpdateLiveUpdateSchedule: (startMinute: Int, endMinute: Int) -> Unit = { _, _ -> },
    onToggleLiveUpdateLockscreenPersistent: (Boolean) -> Unit = {},
    onToggleExcludeFromRecents: (Boolean) -> Unit = {},
    onToggleLocalApiEnabled: (Boolean) -> Unit = {},
    onToggleLiveUpdateManualPreview: () -> Unit = {},
    onRequestPostNotificationsPermission: () -> Unit = {},
    onOpenPromotedNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onRequestIgnoreBatteryOptimizations: () -> Unit = {},
    onOpenBackgroundAutoStartSettings: () -> Unit = {},
    activeAppIconStyle: AppIconStyle = AppIconStyle.HARA,
    onOpenAppIconPicker: () -> Unit = {},
    onReorderIdentityCodes: (List<IdentityCodeType>) -> Unit = {},
    onReorderHomeSections: (List<HomeSectionType>) -> Unit,
    onAddStation: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit,
    onDeleteStation: (stationNumber: Int) -> Unit,
    onReorderStations: (List<StationRule>) -> Unit,
    onAddStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onRemoveStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onUpdateStationRuleInfo: (stationNumber: Int, newName: String, badgeNumber: Int?, keywords: List<String>, pendingNewKeyword: String) -> Unit,
    onResetStationRules: () -> Unit,
    onAddExcludedCodeToken: (String) -> Unit = {},
    onRemoveExcludedCodeToken: (String) -> Unit = {},
    onExportStationRules: () -> Unit,
    onImportStationRules: (String) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    val appVersionName = remember(context, isInspectionMode) {
        if (isInspectionMode) {
            "3.6.3"
        } else {
            try {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                info.versionName.orEmpty().ifBlank { "3.6.3" }
            } catch (_: Exception) {
                "3.6.3"
            }
        }
    }

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showLiveUpdateCompatDialog by remember { mutableStateOf(false) }
    var showExcludeRecentsConfirmDialog by remember { mutableStateOf(false) }
    val liveUpdateRomStatus = remember(canPostPromotedNotifications) {
        PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = canPostPromotedNotifications
        )
    }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(false) }
    var showExcludedTokensDialog by remember { mutableStateOf(false) }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showSupportPosterDialog by remember { mutableStateOf(false) }
    var showLocalApiInfoDialog by remember { mutableStateOf(false) }

    val itemSpacingPx = 0f
    val overdragLimitPx = remember(density) { with(density) { 6.dp.toPx() } }

    // 统一首页 Reorderable 弹簧手感：识别规则拖拽排序状态（邻居弹簧让位 + 落槽零闪烁提交）
    var localRules by remember { mutableStateOf(settings.stationRules) }
    var draggingStationNumber by remember { mutableStateOf<Int?>(null) }
    var settlingStationNumber by remember { mutableStateOf<Int?>(null) }
    var stationSettleJob by remember { mutableStateOf<Job?>(null) }
    val stationIntervals = remember { mutableMapOf<Int, ReorderItemInterval>() }
    val stationOffsets = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val isStationReorderActive = draggingStationNumber != null || settlingStationNumber != null
    val latestOnReorderStations by rememberUpdatedState(onReorderStations)
    val latestPersistedRules by rememberUpdatedState(settings.stationRules)
    fun stationOffsetAnimFor(num: Int): Animatable<Float, AnimationVector1D> =
        stationOffsets.getOrPut(num) { Animatable(0f) }

    LaunchedEffect(settings.stationRules, draggingStationNumber, settlingStationNumber) {
        if (draggingStationNumber == null && settlingStationNumber == null) {
            localRules = settings.stationRules
            val validNums = settings.stationRules.asSequence().map { it.stationNumber }.toSet()
            stationOffsets.keys.retainAll(validNums)
            stationIntervals.keys.retainAll(validNums)
            stationOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    // 统一首页 Reorderable 弹簧手感：首页模块顺序拖拽状态（身份码/取件码、取件码区域、历史包裹）
    var localHomeSections by remember { mutableStateOf(settings.homeSectionOrder) }
    var draggingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var settlingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var homeSectionSettleJob by remember { mutableStateOf<Job?>(null) }
    val homeSectionIntervals = remember { mutableMapOf<HomeSectionType, ReorderItemInterval>() }
    val homeSectionOffsets = remember { mutableMapOf<HomeSectionType, Animatable<Float, AnimationVector1D>>() }
    val isHomeSectionReorderActive = draggingHomeSection != null || settlingHomeSection != null
    val latestOnReorderHomeSections by rememberUpdatedState(onReorderHomeSections)
    val latestPersistedHomeSections by rememberUpdatedState(settings.homeSectionOrder)
    fun homeSectionOffsetAnimFor(type: HomeSectionType): Animatable<Float, AnimationVector1D> =
        homeSectionOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.homeSectionOrder, draggingHomeSection, settlingHomeSection) {
        if (draggingHomeSection == null && settlingHomeSection == null) {
            localHomeSections = settings.homeSectionOrder
            homeSectionOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    // 统一首页 Reorderable 弹簧手感：「身份码/取件码」自定义顺序拖拽状态
    var localIdentityOrder by remember { mutableStateOf(settings.identityCodeOrder) }
    var draggingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    var settlingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    var identitySettleJob by remember { mutableStateOf<Job?>(null) }
    val identityIntervals = remember { mutableMapOf<IdentityCodeType, ReorderItemInterval>() }
    val identityOffsets = remember { mutableMapOf<IdentityCodeType, Animatable<Float, AnimationVector1D>>() }
    val isIdentityReorderActive = draggingIdentityType != null || settlingIdentityType != null
    val latestOnReorderIdentityCodes by rememberUpdatedState(onReorderIdentityCodes)
    val latestPersistedIdentityOrder by rememberUpdatedState(settings.identityCodeOrder)
    fun identityOffsetAnimFor(type: IdentityCodeType): Animatable<Float, AnimationVector1D> =
        identityOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.identityCodeOrder, draggingIdentityType, settlingIdentityType) {
        if (draggingIdentityType == null && settlingIdentityType == null) {
            localIdentityOrder = settings.identityCodeOrder
            identityOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 顶部栏：与首页「取件码」Large Title 标题层级与基线 1:1 对齐
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Text(
                    text = "自定义首页布局、识别规则与快捷入口",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // 0. 未开启短信或通知读取权限时置顶展示授权卡片（对应权限开启后自动隐藏，全部开启后完全消失）
        if (!hasSmsPermission || !hasNotificationAccess) {
            item(key = "permissions_card") {
                val primaryColor = MaterialTheme.colorScheme.primary
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    if (!hasSmsPermission) {
                        PermissionStatusRow(
                            icon = Icons.Rounded.Sms,
                            title = "短信读取权限未开启",
                            subtitle = "开启后自动扫描最近 7 天短信",
                            accentColor = statusAmber,
                            buttonColor = primaryColor,
                            buttonText = "开启权限",
                            onClick = onRequestSmsPermission
                        )
                    }
                    if (!hasSmsPermission && !hasNotificationAccess) {
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                    }
                    if (!hasNotificationAccess) {
                        PermissionStatusRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "通知读取权限未开启",
                            subtitle = "开启后自动识别拼多多等应用通知",
                            accentColor = statusAmber,
                            buttonColor = primaryColor,
                            buttonText = "开启权限",
                            onClick = onRequestNotificationAccess
                        )
                    }
                }
            }
        }

        // 1. 取件码排序方式（iOS 26 原生全胶囊分段控制器）
        item(key = "pickup_sort_mode_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "取件码排序方式")
                LiquidSegmentedControl(
                    options = sortOptions,
                    selectedIndex = PickupSortMode.entries.indexOf(settings.pickupSortMode).coerceAtLeast(0),
                    onSelectIndex = { idx ->
                        PickupSortMode.entries.getOrNull(idx)?.let(onSelectPickupSortMode)
                    },
                    accentColor = blueAccent,
                    height = 42.dp
                )
            }
        }

        // 2. 显示与操作（快递房收起功能 + 快递房一键已取 + 桌面组件显示商品备注 + 共用原图标）
        item(key = "station_collapse_toggle_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "显示与操作")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationCollapse(!settings.enableStationCollapse)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.UnfoldLess,
                                containerColor = blueAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "快递房收起功能",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "显示顶栏收起与分组折叠按钮",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.enableStationCollapse,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationCollapse(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationMarkAll(!settings.enableStationMarkAll)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.DoneAll,
                                containerColor = statusGreen
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "快递房一键已取",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "在快递房标题栏显示一键已取",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.enableStationMarkAll,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationMarkAll(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWidgetProductRemark(!settings.showWidgetProductRemark)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.EditNote,
                                containerColor = statusAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "桌面组件显示商品备注",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "关闭后仅显示快递房与取件码",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.showWidgetProductRemark,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWidgetProductRemark(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(!settings.useOriginalBrandIcons)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.Apps,
                                containerColor = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "共用原图标",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "隐藏菜鸟与京东的区分角标",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.useOriginalBrandIcons,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoDeleteScreenshotAfterOcr(!settings.autoDeleteScreenshotAfterOcr)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.DeleteOutline,
                                containerColor = deleteRed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "识别后自动删除原图",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "识别成功后提示删除原图",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.autoDeleteScreenshotAfterOcr,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoDeleteScreenshotAfterOcr(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 应用桌面图标入口：单行展示当前图标，点击推入 64 款分类二级页
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAppIconPicker()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.Palette,
                                containerColor = Color(0xFFCC8E55)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "应用图标",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppIconArtworkThumb(
                                style = activeAppIconStyle,
                                size = 30.dp,
                                cornerRadius = 7.5.dp,
                                isDark = isDark
                            )
                            Text(
                                text = activeAppIconStyle.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = "选择应用图标",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2.5 灵动岛 / 实况通知（支持上岛的系统显示「灵动岛」，不支持的系统显示「实况通知」；统一 56dp 文本脊线）
        item(key = "live_update_settings_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
            val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
            val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
            val pillBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.055f)
            val isIsland = liveUpdateRomStatus.useIslandTerminology
            val startText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateStartMinute)
            val endText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateEndMinute)

            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = if (isIsland) "灵动岛" else "实况通知")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 1. 总开关（默认开启）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLiveUpdateEnabled(!settings.liveUpdateEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.NotificationsActive,
                                containerColor = statusGreen
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIsland) "灵动岛提醒" else "实况通知",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "有新件自动更新，取完消失",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiquidSwitch(
                            checked = settings.liveUpdateEnabled,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLiveUpdateEnabled(enabled)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = settings.liveUpdateEnabled,
                        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 2. 显示时机（统一 56dp 文本脊线 + 行内紧凑分段器）
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = Icons.Rounded.Tune,
                                        containerColor = blueAccent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "显示时机",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                LiquidSegmentedControl(
                                    options = LiveUpdateMode.entries.map { it.displayName },
                                    selectedIndex = LiveUpdateMode.entries.indexOf(settings.liveUpdateMode).coerceAtLeast(0),
                                    onSelectIndex = { idx ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectLiveUpdateMode(LiveUpdateMode.entries[idx])
                                    },
                                    accentColor = blueAccent,
                                    height = 34.dp,
                                    modifier = Modifier.width(164.dp)
                                )
                            }

                            // 3. 每日定时起止时段
                            AnimatedVisibility(
                                visible = settings.liveUpdateMode == LiveUpdateMode.SCHEDULED,
                                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 11.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AppleSettingsIconBadge(
                                                icon = Icons.Rounded.AccessTime,
                                                containerColor = tealAccent
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "显示时段",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(1.dp))
                                                Text(
                                                    text = "到点自动提醒",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(AppleCorners.PillShape)
                                                    .background(pillBg)
                                                    .appleBounceClick(pressedScale = 0.94f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        TimePickerDialog(
                                                            context,
                                                            { _, hour, minute ->
                                                                onUpdateLiveUpdateSchedule(
                                                                    hour * 60 + minute,
                                                                    settings.liveUpdateEndMinute
                                                                )
                                                            },
                                                            settings.liveUpdateStartMinute / 60,
                                                            settings.liveUpdateStartMinute % 60,
                                                            true
                                                        ).show()
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = startText,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = blueAccent,
                                                    softWrap = false,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = "～",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(AppleCorners.PillShape)
                                                    .background(pillBg)
                                                    .appleBounceClick(pressedScale = 0.94f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        TimePickerDialog(
                                                            context,
                                                            { _, hour, minute ->
                                                                onUpdateLiveUpdateSchedule(
                                                                    settings.liveUpdateStartMinute,
                                                                    hour * 60 + minute
                                                                )
                                                            },
                                                            settings.liveUpdateEndMinute / 60,
                                                            settings.liveUpdateEndMinute % 60,
                                                            true
                                                        ).show()
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = endText,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = blueAccent,
                                                    softWrap = false,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. 锁屏常驻显示（默认开启）
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleLiveUpdateLockscreenPersistent(!settings.liveUpdateLockscreenPersistent)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = Icons.Rounded.Lock,
                                        containerColor = purpleAccent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "锁屏常驻显示",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = "在锁屏界面持续显示提醒",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                LiquidSwitch(
                                    checked = settings.liveUpdateLockscreenPersistent,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleLiveUpdateLockscreenPersistent(enabled)
                                    }
                                )
                            }

                            // 5. 手动预览 / 收起
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = Icons.Rounded.Bolt,
                                        containerColor = statusAmber
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                isLiveUpdateActive && isIsland -> "灵动岛显示中"
                                                isLiveUpdateActive -> "实况通知显示中"
                                                else -> "手动预览"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = if (isLiveUpdateActive) {
                                                "取完消失，可随时收起"
                                            } else {
                                                "随时测试显示效果"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleLiveUpdateManualPreview()
                                    },
                                    containerColor = if (isLiveUpdateActive) {
                                        pillBg
                                    } else {
                                        blueAccent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                    },
                                    borderColor = Color.Transparent,
                                    horizontalPadding = 12.dp,
                                    height = 32.dp
                                ) {
                                    Text(
                                        text = when {
                                            isLiveUpdateActive -> "收起"
                                            isIsland -> "立即上岛"
                                            else -> "立即显示"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isLiveUpdateActive) MaterialTheme.colorScheme.onSurface else blueAccent,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }

                            // 按需标准权限行（仅缺失时显示，严格遵循 56dp 脊线）
                            if (!hasPostNotificationsPermission) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    badgeColor = statusAmber,
                                    title = "通知权限",
                                    subtitle = "开启后才能发送待取提醒",
                                    trailingText = "去开启",
                                    trailingColor = blueAccent,
                                    onClick = onRequestPostNotificationsPermission
                                )
                            } else if (settings.liveUpdateMode == LiveUpdateMode.SCHEDULED &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !canScheduleExactAlarms
                            ) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = Icons.Rounded.AccessTime,
                                    badgeColor = statusAmber,
                                    title = "闹钟与提醒权限",
                                    subtitle = "确保每天按时弹出提醒",
                                    trailingText = "去开启",
                                    trailingColor = blueAccent,
                                    onClick = onOpenExactAlarmSettings
                                )
                            }

                            // 6. 支持机型与系统说明（短标题 + 短状态徽标，绝不截断）
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            SettingsStandardActionRow(
                                icon = Icons.Rounded.Info,
                                badgeColor = if (liveUpdateRomStatus.isNativeIslandSupported) statusGreen else slateAccent,
                                title = "支持机型与系统",
                                subtitle = null,
                                trailingText = liveUpdateRomStatus.badgeText,
                                trailingColor = if (liveUpdateRomStatus.isNativeIslandSupported) {
                                    statusGreen
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                onClick = { showLiveUpdateCompatDialog = true }
                            )
                        }
                    }
                }

                // Apple 原生分组底部说明脚注：精准检测当前系统并明确提示是否支持第三方上岛
                Text(
                    text = liveUpdateRomStatus.footerMessage,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
                )
            }
        }

        // 2.6 后台运行（独立分组：在最近任务中隐藏 + 允许后台高耗电 + 允许自启动，全行对齐 56dp 脊线）
        item(key = "background_runtime_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
            val tealAccent = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)

            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "后台运行")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 1. 在最近任务中隐藏（开启前提醒先在系统多任务加锁固定后台）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (settings.excludeFromRecents) {
                                    onToggleExcludeFromRecents(false)
                                } else {
                                    showExcludeRecentsConfirmDialog = true
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.VisibilityOff,
                                containerColor = indigoAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "在最近任务中隐藏",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "建议先在多任务加锁后台",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiquidSwitch(
                            checked = settings.excludeFromRecents,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (target) {
                                    showExcludeRecentsConfirmDialog = true
                                } else {
                                    onToggleExcludeFromRecents(false)
                                }
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 2. 允许后台高耗电（关闭电池优化）
                    SettingsStandardActionRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        badgeColor = if (isIgnoringBatteryOptimizations) tealAccent else statusAmber,
                        title = "允许后台高耗电",
                        subtitle = "防止锁屏后停止后台刷新",
                        trailingText = if (isIgnoringBatteryOptimizations) "已开启" else "去开启",
                        trailingColor = if (isIgnoringBatteryOptimizations) tealAccent else blueAccent,
                        onClick = onRequestIgnoreBatteryOptimizations
                    )

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 3. 允许自启动（国产 ROM 专属跳转）
                    SettingsStandardActionRow(
                        icon = Icons.Rounded.PlayArrow,
                        badgeColor = blueAccent,
                        title = "允许自启动",
                        subtitle = "防止重启或清理后失效",
                        trailingText = null,
                        trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenBackgroundAutoStartSettings
                    )
                }

                Text(
                    text = "平时不占用后台内存，仅在收到新短信或到点时触发刷新；开启上述选项可减少系统拦截。",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
                )
            }
        }

        // 3. 身份码/取件码（iOS Inset Grouped 无缝列表 + 统一系统绿开关，完整保留原长按拖拽弹簧动效）
        item(key = "identity_code_switches_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "身份码/取件码")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    localIdentityOrder.forEachIndexed { index, type ->
                        key(type.name) {
                            val rowOffsetAnim = remember(type) { identityOffsetAnimFor(type) }
                            val isDragging = draggingIdentityType == type
                            val isElevated = isDragging || settlingIdentityType == type
                            val checked = settings.isIdentityCodeEnabled(type)
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "identity_drag_scale"
                            )
                            val dragBorderColor by animateColorAsState(
                                targetValue = if (isDragging) {
                                    type.primaryColor.copy(alpha = if (isDark) 0.50f else 0.36f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "identity_drag_border"
                            )

                            val longPressDragModifier = Modifier.pointerInput(type) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val longPress = awaitLongPressOrCancellation(down.id)
                                        ?: return@awaitEachGesture
                                    longPress.consume()
                                    if (draggingIdentityType != null || settlingIdentityType != null) {
                                        return@awaitEachGesture
                                    }
                                    val startList = localIdentityOrder
                                    val startIndex = startList.indexOf(type)
                                    if (startIndex == -1) return@awaitEachGesture

                                    val intervals = startList.mapIndexed { idx, entry ->
                                        identityIntervals[entry] ?: ReorderItemInterval(
                                            start = idx * (54.dp.toPx() + itemSpacingPx),
                                            size = 54.dp.toPx()
                                        )
                                    }
                                    val draggedInterval = intervals[startIndex]
                                    val minOffset = intervals.first().start - draggedInterval.start
                                    val maxOffset = intervals.last().end - draggedInterval.end

                                    draggingIdentityType = type
                                    settlingIdentityType = type
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPointerInputChange(longPress)
                                    var rawAccumulatedOffset = 0f
                                    var currentClampedOffset = 0f
                                    val lastDisplaced = MutableList(startList.size) { 0f }
                                    val pointerId = down.id

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == pointerId }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            val deltaY = change.positionChange().y
                                            change.consume()
                                            if (deltaY != 0f) {
                                                velocityTracker.addPointerInputChange(change)
                                                rawAccumulatedOffset += deltaY
                                                currentClampedOffset = clampReorderDragOffset(
                                                    rawOffset = rawAccumulatedOffset,
                                                    minOffset = minOffset,
                                                    maxOffset = maxOffset,
                                                    overdragLimitPx = overdragLimitPx
                                                )
                                                coroutineScope.launch {
                                                    rowOffsetAnim.snapTo(currentClampedOffset)
                                                }
                                                val neighborTargets = computeReorderNeighborTargetOffsets(
                                                    intervals = intervals,
                                                    draggingIndex = startIndex,
                                                    draggingOffset = currentClampedOffset,
                                                    spacingPx = itemSpacingPx
                                                )
                                                var moved = false
                                                for (j in startList.indices) {
                                                    if (j == startIndex) continue
                                                    val targetOffset = neighborTargets[j]
                                                    if (lastDisplaced[j] != targetOffset) {
                                                        lastDisplaced[j] = targetOffset
                                                        val neighborAnim = identityOffsetAnimFor(startList[j])
                                                        coroutineScope.launch {
                                                            neighborAnim.animateTo(
                                                                targetValue = targetOffset,
                                                                animationSpec = REORDER_DISPLACE_SPRING
                                                            )
                                                        }
                                                        moved = true
                                                    }
                                                }
                                                if (moved) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    } finally {
                                        val releaseVelocityY = velocityTracker.calculateVelocity().y
                                        val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                            intervals = intervals,
                                            draggingIndex = startIndex,
                                            draggingOffset = currentClampedOffset
                                        )
                                        draggingIdentityType = null
                                        identitySettleJob?.cancel()
                                        identitySettleJob = coroutineScope.launch {
                                            rowOffsetAnim.animateTo(
                                                targetValue = settleOffset,
                                                animationSpec = REORDER_SETTLE_SPRING,
                                                initialVelocity = releaseVelocityY
                                            )
                                            if (settlingIdentityType != type) return@launch
                                            if (targetIndex != startIndex &&
                                                localIdentityOrder == startList &&
                                                startIndex in localIdentityOrder.indices &&
                                                targetIndex in localIdentityOrder.indices
                                            ) {
                                                val reordered = localIdentityOrder.toMutableList()
                                                val movedItem = reordered.removeAt(startIndex)
                                                reordered.add(targetIndex, movedItem)
                                                for (entry in startList) {
                                                    identityOffsetAnimFor(entry).snapTo(0f)
                                                }
                                                localIdentityOrder = reordered
                                                settlingIdentityType = null
                                                if (reordered != latestPersistedIdentityOrder) {
                                                    latestOnReorderIdentityCodes(reordered)
                                                }
                                            } else {
                                                for (entry in startList) {
                                                    identityOffsetAnimFor(entry).snapTo(0f)
                                                }
                                                settlingIdentityType = null
                                            }
                                        }
                                    }
                                }
                            }

                            IdentitySwitchRow(
                                type = type,
                                checked = checked,
                                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                                isDragging = isDragging,
                                isElevated = isElevated,
                                dragBorderColor = dragBorderColor,
                                showDivider = index < localIdentityOrder.lastIndex && !isDragging,
                                longPressDragModifier = longPressDragModifier,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (type) {
                                        IdentityCodeType.CAINIAO_APP -> onToggleCainiaoAppBanner(enabled)
                                        IdentityCodeType.CAINIAO -> onToggleCainiaoBanner(enabled)
                                        IdentityCodeType.TAOBAO -> onToggleTaobaoBanner(enabled)
                                        IdentityCodeType.PINDUODUO -> onTogglePinduoduoBanner(enabled)
                                        IdentityCodeType.JD -> onToggleJdBanner(enabled)
                                        IdentityCodeType.JD_ORDER -> onToggleJdOrderBanner(enabled)
                                        IdentityCodeType.DOUYIN -> onToggleDouyinBanner(enabled)
                                    }
                                },
                                modifier = Modifier
                                    .zIndex(if (isElevated) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (!isIdentityReorderActive && coords.size.height > 0) {
                                            identityIntervals[type] = ReorderItemInterval(
                                                start = coords.positionInParent().y,
                                                size = coords.size.height.toFloat()
                                            )
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = rowOffsetAnim.value
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                            )
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整首页与桌面组件展示顺序")
            }
        }

        // 1. 首页布局排序（iOS Inset Grouped 无缝列表 + 发丝分割线，完整保留原长按拖拽弹簧动效）
        item(key = "home_layout_order_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "首页布局排序")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    localHomeSections.forEachIndexed { index, sectionType ->
                        key(sectionType.key) {
                            val rowOffsetAnim = remember(sectionType) { homeSectionOffsetAnimFor(sectionType) }
                            val isDragging = draggingHomeSection == sectionType
                            val isElevated = isDragging || settlingHomeSection == sectionType
                            val sectionAccent = when (sectionType) {
                                HomeSectionType.IDENTITY_CODES -> blueAccent
                                HomeSectionType.PICKUP_LIST -> statusAmber
                                HomeSectionType.HISTORY_PACKAGES -> statusGreen
                            }
                            val sectionIcon = when (sectionType) {
                                HomeSectionType.IDENTITY_CODES -> Icons.Rounded.QrCode2
                                HomeSectionType.PICKUP_LIST -> Icons.Rounded.Inventory2
                                HomeSectionType.HISTORY_PACKAGES -> Icons.Rounded.History
                            }
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "home_section_drag_scale"
                            )
                            val dragBgColor by animateColorAsState(
                                targetValue = if (isDragging) draggedRowBg else Color.Transparent,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "home_section_drag_bg"
                            )
                            val dragBorderColor by animateColorAsState(
                                targetValue = if (isDragging) {
                                    sectionAccent.copy(alpha = if (isDark) 0.50f else 0.36f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "home_section_drag_border"
                            )
                            val sectionDividerAlpha by animateFloatAsState(
                                targetValue = if (index < localHomeSections.lastIndex && !isDragging) 1f else 0f,
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                                label = "home_section_divider_alpha"
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isElevated) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (!isHomeSectionReorderActive && coords.size.height > 0) {
                                            homeSectionIntervals[sectionType] = ReorderItemInterval(
                                                start = coords.positionInParent().y,
                                                size = coords.size.height.toFloat()
                                            )
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = rowOffsetAnim.value
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                                    .then(
                                        if (isElevated) {
                                            Modifier
                                                .background(dragBgColor, AppleCorners.InnerCardShape)
                                                .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                                                .clip(AppleCorners.InnerCardShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerInput(sectionType) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                ?: return@awaitEachGesture
                                            longPress.consume()
                                            if (draggingHomeSection != null || settlingHomeSection != null) {
                                                return@awaitEachGesture
                                            }
                                            val startList = localHomeSections
                                            val startIndex = startList.indexOf(sectionType)
                                            if (startIndex == -1) return@awaitEachGesture

                                            val intervals = startList.mapIndexed { idx, entry ->
                                                homeSectionIntervals[entry] ?: ReorderItemInterval(
                                                    start = idx * (58.dp.toPx() + itemSpacingPx),
                                                    size = 58.dp.toPx()
                                                )
                                            }
                                            val draggedInterval = intervals[startIndex]
                                            val minOffset = intervals.first().start - draggedInterval.start
                                            val maxOffset = intervals.last().end - draggedInterval.end

                                            draggingHomeSection = sectionType
                                            settlingHomeSection = sectionType
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                            val velocityTracker = VelocityTracker()
                                            velocityTracker.addPointerInputChange(longPress)
                                            var rawAccumulatedOffset = 0f
                                            var currentClampedOffset = 0f
                                            val lastDisplaced = MutableList(startList.size) { 0f }
                                            val pointerId = down.id

                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                                        ?: event.changes.firstOrNull()
                                                        ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    val deltaY = change.positionChange().y
                                                    change.consume()
                                                    if (deltaY != 0f) {
                                                        velocityTracker.addPointerInputChange(change)
                                                        rawAccumulatedOffset += deltaY
                                                        currentClampedOffset = clampReorderDragOffset(
                                                            rawOffset = rawAccumulatedOffset,
                                                            minOffset = minOffset,
                                                            maxOffset = maxOffset,
                                                            overdragLimitPx = overdragLimitPx
                                                        )
                                                        coroutineScope.launch {
                                                            rowOffsetAnim.snapTo(currentClampedOffset)
                                                        }
                                                        val neighborTargets = computeReorderNeighborTargetOffsets(
                                                            intervals = intervals,
                                                            draggingIndex = startIndex,
                                                            draggingOffset = currentClampedOffset,
                                                            spacingPx = itemSpacingPx
                                                        )
                                                        var moved = false
                                                        for (j in startList.indices) {
                                                            if (j == startIndex) continue
                                                            val targetOffset = neighborTargets[j]
                                                            if (lastDisplaced[j] != targetOffset) {
                                                                lastDisplaced[j] = targetOffset
                                                                val neighborAnim = homeSectionOffsetAnimFor(startList[j])
                                                                coroutineScope.launch {
                                                                    neighborAnim.animateTo(
                                                                        targetValue = targetOffset,
                                                                        animationSpec = REORDER_DISPLACE_SPRING
                                                                    )
                                                                }
                                                                moved = true
                                                            }
                                                        }
                                                        if (moved) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                            } finally {
                                                val releaseVelocityY = velocityTracker.calculateVelocity().y
                                                val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                    intervals = intervals,
                                                    draggingIndex = startIndex,
                                                    draggingOffset = currentClampedOffset
                                                )
                                                draggingHomeSection = null
                                                homeSectionSettleJob?.cancel()
                                                homeSectionSettleJob = coroutineScope.launch {
                                                    rowOffsetAnim.animateTo(
                                                        targetValue = settleOffset,
                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                        initialVelocity = releaseVelocityY
                                                    )
                                                    if (settlingHomeSection != sectionType) return@launch
                                                    if (targetIndex != startIndex &&
                                                        localHomeSections == startList &&
                                                        startIndex in localHomeSections.indices &&
                                                        targetIndex in localHomeSections.indices
                                                    ) {
                                                        val reordered = localHomeSections.toMutableList()
                                                        val movedItem = reordered.removeAt(startIndex)
                                                        reordered.add(targetIndex, movedItem)
                                                        for (entry in startList) {
                                                            homeSectionOffsetAnimFor(entry).snapTo(0f)
                                                        }
                                                        localHomeSections = reordered
                                                        settlingHomeSection = null
                                                        if (reordered != latestPersistedHomeSections) {
                                                            latestOnReorderHomeSections(reordered)
                                                        }
                                                    } else {
                                                        for (entry in startList) {
                                                            homeSectionOffsetAnimFor(entry).snapTo(0f)
                                                        }
                                                        settlingHomeSection = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = sectionIcon,
                                        containerColor = sectionAccent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sectionType.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sectionType.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (index < localHomeSections.lastIndex) {
                                    Box(modifier = Modifier.graphicsLayer { alpha = sectionDividerAlpha }) {
                                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整首页各区域展示顺序")
            }
        }

        // 5. 识别规则（iOS Inset Grouped 分组头操作 + 顶部工具条 + 发丝分隔规则列表）
        item(key = "station_rules_card") {
            val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
            val actionIconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
            val verticalSepColor = if (isDark) Color(0xFF545458).copy(alpha = 0.55f) else Color(0xFF3C3C43).copy(alpha = 0.12f)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(
                    title = "识别规则",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showAddStationDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "添加快递房",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "添加快递房",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showResetRulesConfirmDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "重置默认",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "重置",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 识别规则模拟测试 / 导出规则 / 导入规则三联发丝操作栏
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showRuleTestDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                                contentDescription = "模拟测试",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "模拟测试",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportStationRules()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = "导出规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导出规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showImportRulesDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "导入规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导入规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    // 屏蔽误识别内容入口（地址含 "-" 等固定编号快捷排除）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showExcludedTokensDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.Block,
                                containerColor = statusAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "屏蔽误识别内容",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "排除驿站门牌或固定干扰编号",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (settings.excludedCodeTokens.isEmpty()) {
                                    "未设置"
                                } else {
                                    "已设 ${settings.excludedCodeTokens.size} 项"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    AnimatedContent(
                        targetState = localRules.isEmpty(),
                        transitionSpec = {
                            materialFadeThrough(durationMillis = 190, initialScale = 0.97f) using
                                SizeTransform(clip = false) { _, _ ->
                                    spring(dampingRatio = 0.88f, stiffness = 420f)
                                }
                        },
                        label = "station_rules_empty_transition"
                    ) { isRulesEmpty ->
                        if (isRulesEmpty) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                Text(
                                    text = "暂无快递房规则，可点击上方添加或重置",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isStationReorderActive) {
                                            Modifier.animateContentSize(
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                localRules.forEachIndexed { index, rule ->
                                    key(rule.stationNumber) {
                                        val rowOffsetAnim = remember(rule.stationNumber) { stationOffsetAnimFor(rule.stationNumber) }
                                        val isDragging = draggingStationNumber == rule.stationNumber
                                        val isElevated = isDragging || settlingStationNumber == rule.stationNumber
                                        val accent = stationAccentColor(rule.stationNumber, isDark)
                                        val dragScale by animateFloatAsState(
                                            targetValue = if (isDragging) 1.022f else 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 460f
                                            ),
                                            label = "station_drag_scale"
                                        )
                                        val dragBgColor by animateColorAsState(
                                            targetValue = if (isDragging) draggedRowBg else Color.Transparent,
                                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                            label = "station_drag_bg"
                                        )
                                        val dragBorderColor by animateColorAsState(
                                            targetValue = if (isDragging) {
                                                accent.copy(alpha = if (isDark) 0.50f else 0.36f)
                                            } else {
                                                Color.Transparent
                                            },
                                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                            label = "station_drag_border"
                                        )
                                        val ruleDividerAlpha by animateFloatAsState(
                                            targetValue = if (index < localRules.lastIndex && !isDragging) 1f else 0f,
                                            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                                            label = "station_rule_divider_alpha"
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isElevated) 2f else 0f)
                                                .onGloballyPositioned { coords ->
                                                    if (!isStationReorderActive && coords.size.height > 0) {
                                                        stationIntervals[rule.stationNumber] = ReorderItemInterval(
                                                            start = coords.positionInParent().y,
                                                            size = coords.size.height.toFloat()
                                                        )
                                                    }
                                                }
                                                .graphicsLayer {
                                                    translationY = rowOffsetAnim.value
                                                    scaleX = dragScale
                                                    scaleY = dragScale
                                                }
                                                .then(
                                                    if (isElevated) {
                                                        Modifier
                                                            .background(dragBgColor, AppleCorners.InnerCardShape)
                                                            .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                                                            .clip(AppleCorners.InnerCardShape)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                            .then(
                                                if (localRules.size > 1) {
                                                    Modifier.pointerInput(rule.stationNumber) {
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(requireUnconsumed = true)
                                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                                ?: return@awaitEachGesture
                                                            longPress.consume()
                                                            if (draggingStationNumber != null || settlingStationNumber != null) {
                                                                return@awaitEachGesture
                                                            }
                                                            val startList = localRules
                                                            val startIndex = startList.indexOfFirst { it.stationNumber == rule.stationNumber }
                                                            if (startIndex == -1) return@awaitEachGesture

                                                            val intervals = startList.mapIndexed { idx, entry ->
                                                                stationIntervals[entry.stationNumber] ?: ReorderItemInterval(
                                                                    start = idx * (54.dp.toPx() + itemSpacingPx),
                                                                    size = 54.dp.toPx()
                                                                )
                                                            }
                                                            val draggedInterval = intervals[startIndex]
                                                            val minOffset = intervals.first().start - draggedInterval.start
                                                            val maxOffset = intervals.last().end - draggedInterval.end

                                                            draggingStationNumber = rule.stationNumber
                                                            settlingStationNumber = rule.stationNumber
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                            val velocityTracker = VelocityTracker()
                                                            velocityTracker.addPointerInputChange(longPress)
                                                            var rawAccumulatedOffset = 0f
                                                            var currentClampedOffset = 0f
                                                            val lastDisplaced = MutableList(startList.size) { 0f }
                                                            val pointerId = down.id

                                                            try {
                                                                while (true) {
                                                                    val event = awaitPointerEvent()
                                                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                                                        ?: event.changes.firstOrNull()
                                                                        ?: break
                                                                    if (!change.pressed) {
                                                                        change.consume()
                                                                        break
                                                                    }
                                                                    val deltaY = change.positionChange().y
                                                                    change.consume()
                                                                    if (deltaY != 0f) {
                                                                        velocityTracker.addPointerInputChange(change)
                                                                        rawAccumulatedOffset += deltaY
                                                                        currentClampedOffset = clampReorderDragOffset(
                                                                            rawOffset = rawAccumulatedOffset,
                                                                            minOffset = minOffset,
                                                                            maxOffset = maxOffset,
                                                                            overdragLimitPx = overdragLimitPx
                                                                        )
                                                                        coroutineScope.launch {
                                                                            rowOffsetAnim.snapTo(currentClampedOffset)
                                                                        }
                                                                        val neighborTargets = computeReorderNeighborTargetOffsets(
                                                                            intervals = intervals,
                                                                            draggingIndex = startIndex,
                                                                            draggingOffset = currentClampedOffset,
                                                                            spacingPx = itemSpacingPx
                                                                        )
                                                                        var moved = false
                                                                        for (j in startList.indices) {
                                                                            if (j == startIndex) continue
                                                                            val targetOffset = neighborTargets[j]
                                                                            if (lastDisplaced[j] != targetOffset) {
                                                                                lastDisplaced[j] = targetOffset
                                                                                val neighborAnim = stationOffsetAnimFor(startList[j].stationNumber)
                                                                                coroutineScope.launch {
                                                                                    neighborAnim.animateTo(
                                                                                        targetValue = targetOffset,
                                                                                        animationSpec = REORDER_DISPLACE_SPRING
                                                                                    )
                                                                                }
                                                                                moved = true
                                                                            }
                                                                        }
                                                                        if (moved) {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                    }
                                                                }
                                                            } finally {
                                                                val releaseVelocityY = velocityTracker.calculateVelocity().y
                                                                val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                                    intervals = intervals,
                                                                    draggingIndex = startIndex,
                                                                    draggingOffset = currentClampedOffset
                                                                )
                                                                draggingStationNumber = null
                                                                stationSettleJob?.cancel()
                                                                stationSettleJob = coroutineScope.launch {
                                                                    rowOffsetAnim.animateTo(
                                                                        targetValue = settleOffset,
                                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                                        initialVelocity = releaseVelocityY
                                                                    )
                                                                    if (settlingStationNumber != rule.stationNumber) return@launch
                                                                    val startNums = startList.map { it.stationNumber }
                                                                    val currentNums = localRules.map { it.stationNumber }
                                                                    if (targetIndex != startIndex &&
                                                                        currentNums == startNums &&
                                                                        startIndex in localRules.indices &&
                                                                        targetIndex in localRules.indices
                                                                    ) {
                                                                        val reordered = localRules.toMutableList()
                                                                        val movedItem = reordered.removeAt(startIndex)
                                                                        reordered.add(targetIndex, movedItem)
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        localRules = reordered
                                                                        settlingStationNumber = null
                                                                        if (reordered != latestPersistedRules) {
                                                                            latestOnReorderStations(reordered)
                                                                        }
                                                                    } else {
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        settlingStationNumber = null
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .height(16.dp)
                                                        .background(accent, AppleCorners.PillShape)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = rule.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(actionIconBg, CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            editingStationNumber = rule.stationNumber
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "编辑识别规则",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }

                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f), CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            stationSettleJob?.cancel()
                                                            stationSettleJob = null
                                                            draggingStationNumber = null
                                                            settlingStationNumber = null
                                                            onDeleteStation(rule.stationNumber)
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "删除快递房",
                                                        tint = deleteRed,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (index < localRules.lastIndex) {
                                            Box(modifier = Modifier.graphicsLayer { alpha = ruleDividerAlpha }) {
                                                AppleInsetDivider(startIndent = 30.dp, endIndent = 16.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整快递房显示顺序")
            }
        }

        // 5.5 本地接口（CLI / MCP）：默认关闭，仅监听 127.0.0.1，通过 ADB 转发访问
        item(key = "local_api_card") {
            val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
            val localApiRunning = PickupLocalApiServer.isRunning()
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "本地接口（CLI / MCP）")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLocalApiEnabled(!settings.localApiEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = Icons.Rounded.Terminal,
                                containerColor = indigoAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "启用本地接口",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = if (settings.localApiEnabled && localApiRunning) {
                                        "运行中 · 仅监听 127.0.0.1:$LOCAL_API_PORT"
                                    } else if (settings.localApiEnabled) {
                                        "启动中 · 仅监听 127.0.0.1:$LOCAL_API_PORT"
                                    } else {
                                        "默认关闭 · 供命令行或 AI 调用"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiquidSwitch(
                            checked = settings.localApiEnabled,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLocalApiEnabled(target)
                            }
                        )
                    }

                    AnimatedVisibility(visible = settings.localApiEnabled) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            SettingsStandardActionRow(
                                icon = Icons.Rounded.Code,
                                badgeColor = statusGreen,
                                title = "连接与使用说明",
                                subtitle = "ADB 转发、CLI 命令与 MCP 接入示例",
                                trailingText = if (localApiRunning) "运行中" else "等待启动",
                                trailingColor = if (localApiRunning) statusGreen else statusAmber,
                                onClick = { showLocalApiInfoDialog = true }
                            )
                        }
                    }
                }

                SettingsSectionFooter(
                    text = "仅绑定手机本机回环地址，不暴露到局域网；开启后允许 CLI / MCP 读取并修改取件码数据。"
                )
            }
        }

        // 6. 检查更新（iOS Inset Grouped 双渠道合并分组）
        item(key = "check_update_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "检查更新")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdateAlt,
                        iconColor = blueAccent,
                        title = "GitHub Release",
                        subtitle = null,
                        trailingText = null,
                        isExternalLink = true,
                        showDivider = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_RELEASES_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Terminal,
                        iconColor = statusGreen,
                        title = "本地接口文档",
                        subtitle = "CLI / MCP 与 HTTP API 使用说明",
                        trailingText = null,
                        isExternalLink = true,
                        showDivider = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_API_DOC_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )
                }
            }
        }

        // 6. 关于与支持（iOS Inset Grouped 合并分组）
        item(key = "about_and_support_card") {
            val aboutAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
            val supportAccent = if (isDark) Color(0xFFFF375F) else Color(0xFFFF2D55)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "关于与支持")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Code,
                        iconColor = aboutAccent,
                        title = "关于",
                        subtitle = "GitHub 开源项目",
                        trailingText = "v$appVersionName",
                        isExternalLink = true,
                        showDivider = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_REPO_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Favorite,
                        iconColor = supportAccent,
                        title = "支持开发者",
                        subtitle = "扫码领红包，支持开发者",
                        trailingText = null,
                        isExternalLink = false,
                        showDivider = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSupportPosterDialog = true
                        }
                    )
                }
            }
        }
    }

    // 隐藏后台任务卡片二次确认弹窗（提醒先在多任务界面手动加锁后台）
    if (showExcludeRecentsConfirmDialog) {
        ExcludeFromRecentsConfirmDialog(
            onDismiss = { showExcludeRecentsConfirmDialog = false },
            onConfirmEnable = {
                showExcludeRecentsConfirmDialog = false
                onToggleExcludeFromRecents(true)
            }
        )
    }

    // 上岛系统支持说明弹窗（含当前系统精准检测结果）
    if (showLiveUpdateCompatDialog) {
        LiveUpdateCompatDialog(
            romStatus = liveUpdateRomStatus,
            onOpenSystemSettings = onOpenPromotedNotificationSettings,
            onDismiss = { showLiveUpdateCompatDialog = false }
        )
    }

    if (showLocalApiInfoDialog) {
        LocalApiHelpDialog(
            running = PickupLocalApiServer.isRunning(),
            onDismiss = { showLocalApiInfoDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 快递房识别规则编辑弹窗
    val activeEditingRule = editingStationNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeEditingRule != null) {
        EditStationRuleDialog(
            rule = activeEditingRule,
            onDismiss = { editingStationNumber = null },
            onAddKeyword = { newKw ->
                onAddStationKeyword(activeEditingRule.stationNumber, newKw)
            },
            onRemoveKeyword = { kw ->
                onRemoveStationKeyword(activeEditingRule.stationNumber, kw)
            },
            onSaveRuleInfo = { newName, newBadgeNum, updatedKeywords, pendingKw ->
                onUpdateStationRuleInfo(
                    activeEditingRule.stationNumber,
                    newName,
                    newBadgeNum,
                    updatedKeywords,
                    pendingKw
                )
            }
        )
    }

    // 添加新快递房弹窗
    if (showAddStationDialog) {
        AddNewStationDialog(
            onDismiss = { showAddStationDialog = false },
            onConfirm = { name, badgeNum, keywords ->
                onAddStation(name, badgeNum, keywords)
                showAddStationDialog = false
            }
        )
    }

    // 导入识别规则口令弹窗
    if (showImportRulesDialog) {
        ImportStationRulesDialog(
            onDismiss = { showImportRulesDialog = false },
            onImport = { tokenText ->
                onImportStationRules(tokenText)
                showImportRulesDialog = false
            },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 支持弹窗（支付宝扫码领红包海报）
    if (showSupportPosterDialog) {
        SupportPosterDialog(
            onDismiss = { showSupportPosterDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 识别规则模拟测试弹窗（实时离线预览提取结果与命中关键词）
    if (showRuleTestDialog) {
        RuleMatchTestDialog(
            stationRules = settings.stationRules,
            excludedCodeTokens = settings.excludedCodeTokens,
            onDismiss = { showRuleTestDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 误识别屏蔽词管理弹窗（排除含“-”的驿站门牌或固定干扰编号）
    if (showExcludedTokensDialog) {
        ExcludedCodeTokensDialog(
            excludedTokens = settings.excludedCodeTokens,
            onAddToken = onAddExcludedCodeToken,
            onRemoveToken = onRemoveExcludedCodeToken,
            onDismiss = { showExcludedTokensDialog = false }
        )
    }

    // 重置默认识别规则确认弹窗（防止误触直接清空自定义配置）
    if (showResetRulesConfirmDialog) {
        ResetStationRulesConfirmDialog(
            onDismiss = { showResetRulesConfirmDialog = false },
            onConfirmReset = {
                showResetRulesConfirmDialog = false
                onResetStationRules()
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    // 遵循 Apple HIG Typography › Large (default)：分区标题采用 Headline 17sp Bold 主文本色，
    // 严守 31sp 大标题 > 17sp 分区标题 > 15sp 行标题 > 13sp 脚注 的严格递增层级，杜绝中文分组标题倒挂
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 4.dp, bottom = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun SettingsSectionFooter(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
    )
}

@Composable
private fun AppleSettingsIconBadge(
    icon: ImageVector,
    containerColor: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clipAppleIconSquircle()
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String?,
    trailingText: String?,
    isExternalLink: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppleSettingsIconBadge(
                    icon = icon,
                    containerColor = iconColor
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    imageVector = if (isExternalLink) {
                        Icons.AutoMirrored.Rounded.OpenInNew
                    } else {
                        Icons.AutoMirrored.Rounded.ArrowForwardIos
                    },
                    contentDescription = if (isExternalLink) "在默认浏览器打开 $title" else "打开 $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(if (isExternalLink) 15.dp else 13.dp)
                )
            }
        }
        if (showDivider) {
            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
        }
    }
}

private fun openUrlInDefaultBrowser(
    context: Context,
    url: String
): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    buttonColor: Color,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AppleSettingsIconBadge(
                icon = icon,
                containerColor = accentColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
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

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .background(buttonColor, AppleCorners.PillShape)
                .clip(AppleCorners.PillShape)
                .appleBounceClick(pressedScale = 0.93f, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IdentitySwitchRow(
    type: IdentityCodeType,
    checked: Boolean,
    useOriginalBrandIcons: Boolean,
    isDragging: Boolean,
    isElevated: Boolean,
    dragBorderColor: Color,
    showDivider: Boolean,
    longPressDragModifier: Modifier,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
    val dragBgColor by animateColorAsState(
        targetValue = if (isDragging) draggedRowBg else Color.Transparent,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "identity_drag_bg"
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (showDivider) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "identity_divider_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isElevated) {
                    Modifier
                        .background(dragBgColor, AppleCorners.InnerCardShape)
                        .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            // 仅左侧图标与标题区域承载点击与长按拖拽排序，右侧开关区域彻底隔离，按住开关绝不触发排序
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                        onCheckedChange(!checked)
                    }
                    .then(longPressDragModifier)
                    .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp)
            ) {
                AppBrandIcon(
                    type = type,
                    size = 30.dp,
                    useOriginalBrandIcons = useOriginalBrandIcons
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 遵循 Apple HIG Toggles › Mobile：统一使用 iOS 系统绿原生开关，与左侧拖拽区域完全解耦
            Box(modifier = Modifier.padding(end = 16.dp)) {
                LiquidSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange
                )
            }
        }
        Box(modifier = Modifier.graphicsLayer { alpha = dividerAlpha }) {
            AppleInsetDivider(startIndent = 58.dp, endIndent = 16.dp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditStationRuleDialog(
    rule: StationRule,
    onDismiss: () -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onSaveRuleInfo: (newName: String, badgeNumber: Int?, keywords: List<String>, pendingNewKeyword: String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var displayName by remember(rule.stationNumber) { mutableStateOf(rule.displayName) }
    var newKeyword by remember(rule.stationNumber) { mutableStateOf("") }
    var editedKeywords by remember(rule.stationNumber) { mutableStateOf(rule.keywords) }

    val accent = stationAccentColor(rule.stationNumber, isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(accent, AppleCorners.PillShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "配置识别规则",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(18) },
                label = { Text("快递房显示名称") },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = newKeyword,
                onValueChange = { newKeyword = it.take(20) },
                label = { Text("新增匹配关键词", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                trailingIcon = {
                    AnimatedVisibility(
                        visible = newKeyword.isNotBlank(),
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
                                .padding(end = 6.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.92f) {
                                    val trimmed = newKeyword.trim()
                                    if (trimmed.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (editedKeywords.none { it.equals(trimmed, ignoreCase = true) }) {
                                            editedKeywords = editedKeywords + trimmed
                                        }
                                        onAddKeyword(trimmed)
                                        newKeyword = ""
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "添加",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "当前匹配关键词",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp, max = 160.dp)
                    .background(color = groupedSurface, shape = AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .animateContentSize(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                    )
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(
                    targetState = editedKeywords.isEmpty(),
                    transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.96f) },
                    label = "edit_rule_keywords_empty_transition"
                ) { isEmpty ->
                    if (isEmpty) {
                        Text(
                            text = "暂无匹配关键词",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            editedKeywords.forEach { kw ->
                                key(kw) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .background(
                                                color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFFFFFFF),
                                                shape = AppleCorners.PillShape
                                            )
                                            .clip(AppleCorners.PillShape)
                                            .padding(start = 11.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = kw,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .appleBounceClick(pressedScale = 0.85f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    editedKeywords = editedKeywords.filterNot { it == kw }
                                                    onRemoveKeyword(kw)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "删除关键词 $kw",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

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
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        val finalName = displayName.trim().ifEmpty { rule.displayName }
                        dismiss { onSaveRuleInfo(finalName, null, editedKeywords, newKeyword.trim()) }
                    },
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

@Composable
private fun AddNewStationDialog(
    onDismiss: () -> Unit,
    onConfirm: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var displayName by remember { mutableStateOf("") }
    var keywordsText by remember { mutableStateOf("") }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "添加快递房",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(18) },
                label = { Text("快递房名称") },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = keywordsText,
                onValueChange = { keywordsText = it },
                label = { Text("匹配关键词（留空使用默认）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text("多个词用空格或逗号分隔", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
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
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        val kws = keywordsText
                            .split(Regex("""[、,，/\s]+"""))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        dismiss { onConfirm(displayName.trim(), null, kws) }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "添加",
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

@Composable
private fun ResetStationRulesConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "恢复默认识别规则？",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "将恢复为默认 1～8 号快递房规则\n当前自定义名称与关键词将被覆盖",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onConfirmReset() } },
                    containerColor = deleteRed,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "确认重置",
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

@Composable
private fun LocalApiHelpDialog(
    running: Boolean,
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val commands = buildString {
        appendLine("adb forward tcp:$LOCAL_API_PORT tcp:$LOCAL_API_PORT")
        appendLine("python tools/pickup-cli.py health")
        appendLine("python tools/pickup-cli.py list")
        appendLine("python tools/pickup-cli.py add 1-2-3045 --station 1")
        appendLine("python tools/pickup-cli.py mcp summarize")
        append("python tools/pickup-cli.py mcp-server")
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "本地接口（CLI / MCP）",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (running) {
                    "状态：运行中，仅监听手机本机 127.0.0.1:$LOCAL_API_PORT。\n请先在电脑终端执行 ADB 端口转发："
                } else {
                    "状态：未启动。请先在上方开启“启用本地接口”，再执行："
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, RoundedCornerShape(AppleCorners.OuterCard))
                    .padding(12.dp)
            ) {
                Text(
                    text = commands,
                    style = PickupCodeMonospaceStyle.copy(
                        fontSize = 11.sp,
                        lineHeight = 17.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "MCP 客户端可使用 mcp-server 子命令通过 stdio 接入。接口仅绑定回环地址，不上传数据，也不会暴露到局域网。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("取件码本地接口命令", commands))
                        onFeedbackMessage("已复制本地接口命令")
                    },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "复制命令",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "关闭",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportStationRulesDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val primaryColor = MaterialTheme.colorScheme.primary
    var inputToken by remember { mutableStateOf("") }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "导入识别规则",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .background(primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f), AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.94f) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = clipboard?.primaryClip
                            val clipText = if (clip != null && clip.itemCount > 0) {
                                clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            } else {
                                ""
                            }
                            if (clipText.isNotBlank()) {
                                inputToken = clipText
                            } else {
                                onFeedbackMessage("剪贴板暂无内容")
                            }
                        }
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "粘贴",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = primaryColor,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = inputToken,
                onValueChange = { inputToken = it },
                placeholder = { Text("在此粘贴【取件码识别规则】口令...") },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            val canImport = inputToken.isNotBlank()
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
                val importBtnBg by animateColorAsState(
                    targetValue = if (canImport) primaryColor else groupedSurface,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "import_rules_btn_bg"
                )
                val importBtnFg by animateColorAsState(
                    targetValue = if (canImport) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "import_rules_btn_fg"
                )
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onImport(inputToken) } },
                    enabled = canImport,
                    containerColor = importBtnBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "导入规则",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = importBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExcludedCodeTokensDialog(
    excludedTokens: List<String>,
    onAddToken: (String) -> Unit,
    onRemoveToken: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var inputToken by remember { mutableStateOf("") }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "屏蔽误识别内容",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .background(groupedSurface, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) { dismiss() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "系统已自动屏蔽常见地址门牌；若仍有固定编号（如 24-101）被误识别，可在此添加排除，并自动清理当前误识别待取件。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            val canAdd = inputToken.trim().isNotEmpty()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = inputToken,
                    onValueChange = { if (it.length <= 32) inputToken = it },
                    placeholder = { Text("输入门牌或编号，如 24-101", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = RoundedCornerShape(AppleCorners.InnerCard),
                    modifier = Modifier.weight(1f)
                )

                val addBtnBg by animateColorAsState(
                    targetValue = if (canAdd) primaryColor else groupedSurface,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "excluded_add_btn_bg"
                )
                val addBtnFg by animateColorAsState(
                    targetValue = if (canAdd) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "excluded_add_btn_fg"
                )
                LiquidGlassCapsuleButton(
                    onClick = {
                        val cleaned = inputToken.trim()
                        if (cleaned.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddToken(cleaned)
                            inputToken = ""
                        }
                    },
                    enabled = canAdd,
                    containerColor = addBtnBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    horizontalPadding = 14.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = addBtnFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "添加",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = addBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(12.dp)
            ) {
                if (excludedTokens.isEmpty()) {
                    Text(
                        text = "暂无手动屏蔽项",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        excludedTokens.forEach { token ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        color = if (isDark) Color(0xFF3A3A3C) else Color.White,
                                        shape = AppleCorners.PillShape
                                    )
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRemoveToken(token)
                                    }
                                    .padding(start = 11.dp, end = 7.dp, top = 5.dp, bottom = 5.dp)
                            ) {
                                Text(
                                    text = token,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移除 $token",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LiquidGlassCapsuleButton(
                onClick = { dismiss() },
                containerColor = groupedSurface,
                borderColor = Color.Transparent,
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "完成",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleMatchTestDialog(
    stationRules: List<StationRule>,
    excludedCodeTokens: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val statusRed = if (isDark) AppleRedDark else AppleRedLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    var sampleText by remember { mutableStateOf("") }

    val diagnostic = remember(sampleText, stationRules, excludedCodeTokens) {
        PickupMessageParser.diagnose(sampleText, stationRules, excludedCodeTokens)
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "规则模拟测试",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .background(primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f), AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.94f) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = clipboard?.primaryClip
                            val clipText = if (clip != null && clip.itemCount > 0) {
                                clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            } else {
                                ""
                            }
                            if (clipText.isNotBlank()) {
                                sampleText = clipText
                            } else {
                                onFeedbackMessage("剪贴板暂无内容")
                            }
                        }
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "粘贴短信",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = primaryColor,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = sampleText,
                onValueChange = { sampleText = it },
                placeholder = { Text("粘贴任意快递短信，实时测试取件码提取与快递房归类...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            val targetResultAccent = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> primaryColor
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 ->
                    stationAccentColor(diagnostic.stationNumber, isDark)
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> statusAmber
                else -> statusRed
            }
            val resultAccent by animateColorAsState(
                targetValue = targetResultAccent,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "sim_result_accent"
            )
            val statusBadgeText = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> "等待输入"
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> "识别成功"
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> "待分类"
                else -> "未识别"
            }
            val targetBadgeColor = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> MaterialTheme.colorScheme.onSurfaceVariant
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> statusGreen
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> statusAmber
                else -> statusRed
            }
            val statusBadgeColor by animateColorAsState(
                targetValue = targetBadgeColor,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "sim_badge_color"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .animateContentSize(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "测试结果",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .background(statusBadgeColor.copy(alpha = if (isDark) 0.20f else 0.14f), AppleCorners.PillShape)
                            .animateContentSize(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        AnimatedContent(
                            targetState = statusBadgeText,
                            transitionSpec = { materialFadeThrough(durationMillis = 160, initialScale = 0.94f) },
                            contentAlignment = Alignment.Center,
                            label = "sim_test_badge_text"
                        ) { labelText ->
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = statusBadgeColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedContent(
                    targetState = diagnostic.reasonText,
                    transitionSpec = { materialFadeThrough(durationMillis = 160, initialScale = 0.98f) },
                    label = "sim_test_reason_text"
                ) { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = diagnostic.status == ParseDiagnoseStatus.MATCHED,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                    ) + fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 460f)
                    ) + fadeOut(animationSpec = tween(durationMillis = 120))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "归属快递房",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(
                                        color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFFFFFFF),
                                        shape = AppleCorners.PillShape
                                    )
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(12.dp)
                                        .background(resultAccent, AppleCorners.PillShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = diagnostic.stationDisplayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            diagnostic.codes.forEach { code ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFFFFFFF),
                                            shape = AppleCorners.SmallElementShape
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = code,
                                        style = PickupCodeMonospaceStyle.copy(fontSize = 15.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = diagnostic.productName.isNotBlank(),
                            enter = expandVertically(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) +
                                fadeIn(tween(durationMillis = 150)),
                            exit = shrinkVertically(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)) +
                                fadeOut(tween(durationMillis = 100))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "识别商品备注：${diagnostic.productName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = diagnostic.suggestedKeywords.isNotEmpty(),
                            enter = expandVertically(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) +
                                fadeIn(tween(durationMillis = 150)),
                            exit = shrinkVertically(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)) +
                                fadeOut(tween(durationMillis = 100))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "建议可添加到规则的关键词：${diagnostic.suggestedKeywords.joinToString("、")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusAmber
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = sampleText.isNotEmpty(),
                    enter = expandHorizontally(
                        expandFrom = Alignment.Start,
                        clip = true,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(durationMillis = 150, delayMillis = 40)),
                    exit = fadeOut(tween(durationMillis = 80)) +
                        shrinkHorizontally(
                            shrinkTowards = Alignment.Start,
                            clip = true,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidGlassCapsuleButton(
                            onClick = { sampleText = "" },
                            containerColor = groupedSurface,
                            borderColor = Color.Transparent,
                            height = 42.dp,
                            modifier = Modifier.width(96.dp)
                        ) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = primaryColor,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "完成",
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

@Composable
private fun SupportPosterDialog(
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    val configuration = LocalConfiguration.current
    val maxPosterHeight = remember(configuration.screenHeightDp) {
        (configuration.screenHeightDp * 0.56f).dp.coerceIn(280.dp, 460.dp)
    }
    var isSaving by remember { mutableStateOf(false) }
    var saveSucceeded by remember { mutableStateOf(false) }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "支持开发者",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(closeBtnBg, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) {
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

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxPosterHeight)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_support_alipay),
                    contentDescription = "支付宝扫码领红包",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .aspectRatio(705f / 1024f)
                        .clipAppleContinuous(AppleCorners.InnerCard)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val saveBtnBg by animateColorAsState(
                targetValue = if (saveSucceeded) {
                    statusGreen.copy(alpha = if (isDark) 0.20f else 0.14f)
                } else {
                    MaterialTheme.colorScheme.primary
                },
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "support_save_btn_bg"
            )
            val saveBtnFg by animateColorAsState(
                targetValue = if (saveSucceeded) statusGreen else Color.White,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "support_save_btn_fg"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(color = saveBtnBg, shape = AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(enabled = !isSaving, pressedScale = 0.97f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSaving = true
                        scope.launch {
                            val saved = saveSupportPosterToGallery(context)
                            isSaving = false
                            saveSucceeded = saved
                            onFeedbackMessage(
                                if (saved) "已保存到相册，可打开支付宝扫一扫" else "保存失败，请截图后在支付宝扫码"
                            )
                        }
                    }
                    .padding(horizontal = 16.dp)
            ) {
                val posterSaveState = when {
                    isSaving -> 1
                    saveSucceeded -> 2
                    else -> 0
                }
                AnimatedContent(
                    targetState = posterSaveState,
                    transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.95f) },
                    contentAlignment = Alignment.Center,
                    label = "support_poster_save_state"
                ) { state ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (state) {
                            1 -> CircularProgressIndicator(
                                color = saveBtnFg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            2 -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = saveBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = saveBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (state) {
                                1 -> "正在保存..."
                                2 -> "已保存 · 可打开支付宝扫码"
                                else -> "保存图片到相册"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = saveBtnFg,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private suspend fun saveSupportPosterToGallery(context: Context): Boolean =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val fileName = "pickupcode_support_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/取件码")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        var committed = false
        try {
            val wrote = resolver.openOutputStream(uri)?.use { out ->
                val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_support_alipay)
                    ?: return@use false
                try {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
                } finally {
                    bitmap.recycle()
                }
            } ?: false
            if (!wrote) return@withContext false

            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            committed = true
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!committed) {
                runCatching { resolver.delete(uri, null, null) }
            }
        }
    }

@Composable
private fun SettingsStandardActionRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String?,
    trailingText: String?,
    trailingColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AppleSettingsIconBadge(
                icon = icon,
                containerColor = badgeColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = trailingColor,
                    softWrap = false,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ExcludeFromRecentsConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmEnable: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppleSettingsIconBadge(
                    icon = Icons.Rounded.Lock,
                    containerColor = indigoAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "开启前请先加锁后台",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "隐藏后将无法在多任务界面找到卡片",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Text(
                    text = "1. 打开手机多任务界面，下拉或长按「取件码」卡片并点击加锁。",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppleInsetDivider()
                Text(
                    text = "2. 加锁后再开启本开关，既可防止一键清理误杀，也能保持多任务界面清爽。",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                        text = "取消",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dismiss { onConfirmEnable() }
                    },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "已加锁，开启",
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

@Composable
private fun LiveUpdateCompatDialog(
    romStatus: io.github.mashirojkb.pickupcode.service.LiveUpdateRomStatus,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.56f).coerceIn(240.dp, 460.dp)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppleSettingsIconBadge(
                    icon = Icons.Rounded.Info,
                    containerColor = if (romStatus.isNativeIslandSupported) statusGreen else slateAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "支持机型与系统",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "当前系统：${romStatus.romName}（${romStatus.badgeText}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (romStatus.isNativeIslandSupported) statusGreen else statusAmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxBodyHeight)
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Text(
                    text = romStatus.footerMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppleInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "支持灵动岛",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = statusGreen
                    )
                    Text(
                        text = "原生 / 类原生 Android 16+（Pixel、Nothing OS 等）、三星 One UI 8+、OPPO ColorOS 16+ / 一加 OxygenOS 16+、国际版小米澎湃 OS 3+。",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                AppleInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "仅支持常驻通知",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = statusAmber
                    )
                    Text(
                        text = "国行 vivo OriginOS 6 / 7（暂未对第三方开放上岛）、部分国行澎湃 OS 3 及 Android 10–15 设备；定时提醒与锁屏常驻均可用。",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (romStatus.showSystemPromoSettingsButton) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dismiss { onOpenSystemSettings() }
                        },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "通知设置",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "知道了",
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
