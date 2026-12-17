package io.github.mashirojkb.pickupcode

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import io.github.mashirojkb.pickupcode.ui.components.AppTab
import io.github.mashirojkb.pickupcode.ui.components.HomeBottomFloatingBar
import io.github.mashirojkb.pickupcode.ui.home.AddOrPastePickupDialog
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHostState
import io.github.mashirojkb.pickupcode.ui.home.EditProductRemarkDialog
import io.github.mashirojkb.pickupcode.ui.home.HomeScreen
import io.github.mashirojkb.pickupcode.ui.home.LocalDialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.LongPressQuickActionDialog
import io.github.mashirojkb.pickupcode.ui.home.MoveUnclassifiedStationDialog
import io.github.mashirojkb.pickupcode.ui.home.PickedUpHistoryDialog
import io.github.mashirojkb.pickupcode.ui.home.RawMessageDetailDialog
import io.github.mashirojkb.pickupcode.ui.home.SharePickupMethodDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingPermissionDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingStep
import io.github.mashirojkb.pickupcode.ui.home.StationCountSetupDialog
import io.github.mashirojkb.pickupcode.ui.home.copyPickupCodeToClipboard
import io.github.mashirojkb.pickupcode.ui.settings.AppIconPickerScreen
import io.github.mashirojkb.pickupcode.ui.settings.SettingsScreen
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdrop
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.LocalLiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeTheme
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.PickupShareHelper
import io.github.mashirojkb.pickupcode.util.pickNextRandomAppIconStyle
import io.github.mashirojkb.pickupcode.util.shouldRotateDailyAppIcon
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsState
import io.github.mashirojkb.pickupcode.util.ScreenshotDeleteOutcome
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: PickupViewModel by viewModels {
        val app = application as PickupApplication
        PickupViewModel.Factory(app.repository, app.settingsDataStore)
    }

    private var openHomeSignal by mutableIntStateOf(0)
    private var sharedImageUri by mutableStateOf<Uri?>(null)
    private var sharedImageSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        dispatchIncomingSharedImage(intent)

        setContent {
            val isDark = isSystemInDarkTheme()
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark }
                )
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
                onDispose {}
            }

            PickupCodeTheme(darkTheme = isDark) {
                PickupMainApp(
                    viewModel = viewModel,
                    openHomeSignal = openHomeSignal,
                    sharedImageUri = sharedImageUri,
                    sharedImageSignal = sharedImageSignal,
                    onConsumeSharedImage = { sharedImageUri = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openHomeSignal++
        dispatchIncomingSharedImage(intent)
    }

    private fun dispatchIncomingSharedImage(incomingIntent: Intent?) {
        val uri = extractSharedImageUri(incomingIntent) ?: return
        sharedImageUri = uri
        sharedImageSignal++
        incomingIntent?.removeExtra(Intent.EXTRA_STREAM)
    }

    private fun extractSharedImageUri(incomingIntent: Intent?): Uri? {
        if (incomingIntent == null) return null
        if (incomingIntent.action != Intent.ACTION_SEND) return null
        val mime = incomingIntent.type.orEmpty()
        if (!mime.startsWith("image/")) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM)
        } ?: incomingIntent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    /**
     * 适配 120Hz / 最高刷新率显示模式
     */
    private fun enableHighRefreshRate() {
        try {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val modes = currentDisplay.supportedModes
            val currentMode = currentDisplay.mode
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }

            if (bestMode != null) {
                val layoutParams = window.attributes
                if (layoutParams.preferredDisplayModeId != bestMode.modeId) {
                    layoutParams.preferredDisplayModeId = bestMode.modeId
                    layoutParams.preferredRefreshRate = bestMode.refreshRate
                    window.attributes = layoutParams
                }
            }
        } catch (_: Exception) {
        }
    }
}

@Composable
fun PickupMainApp(
    viewModel: PickupViewModel,
    openHomeSignal: Int = 0,
    sharedImageUri: Uri? = null,
    sharedImageSignal: Int = 0,
    onConsumeSharedImage: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()

    val items by viewModel.itemsState.collectAsState()
    val isItemsLoaded by viewModel.isItemsLoaded.collectAsState()
    val settings by viewModel.settingsState.collectAsState()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsState()
    val selectedItemIds by viewModel.selectedItemIds.collectAsState()
    val isRecognizingScreenshot by viewModel.isRecognizingScreenshot.collectAsState()
    val latestItemsLoaded by rememberUpdatedState(isItemsLoaded)
    val latestSettings by rememberUpdatedState(settings)

    // 统一将所有临时信息提示通过 Android 原生 Toast 展示（连续触发即时顶替，不排队不遮挡）
    LaunchedEffect(viewModel, context) {
        val appContext = context.applicationContext
        var activeToast: Toast? = null
        viewModel.toastEvents.collect { message ->
            activeToast?.cancel()
            activeToast = Toast.makeText(appContext, message, Toast.LENGTH_SHORT).also { it.show() }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val showSettingsScreen = currentTab == AppTab.SETTINGS
    var showAppIconPickerScreen by rememberSaveable { mutableStateOf(false) }
    var activeAppIconStyle by remember(context) {
        mutableStateOf(AppIconManager.getActiveIconStyle(context))
    }
    var isShareSelectionMode by remember { mutableStateOf(false) }
    var shareSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showShareMethodDialog by remember { mutableStateOf(false) }
    var shareDialogShouldDismiss by remember { mutableStateOf(false) }
    var isGeneratingShareImage by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(
        initialPage = currentTab.ordinal,
        pageCount = { AppTab.entries.size }
    )
    // 首帧仅渲染首页保证冷启动零延迟，首帧绘制完毕后立即预热设置页，确保每次左右切换零冷重组卡顿
    var isPagerWarmedUp by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        isPagerWarmedUp = true
    }
    var pageSwitchJob by remember { mutableStateOf<Job?>(null) }

    val navigateToTab: (AppTab) -> Unit = { targetTab ->
        if (targetTab == AppTab.SETTINGS) {
            viewModel.clearSelection()
            isShareSelectionMode = false
            shareSelectedIds = emptySet()
        }
        currentTab = targetTab
        val targetIndex = targetTab.ordinal
        val alreadySettled = pagerState.currentPage == targetIndex &&
            abs(pagerState.currentPageOffsetFraction) < 0.001f &&
            pageSwitchJob?.isActive != true
        if (!alreadySettled) {
            pageSwitchJob?.cancel()
            val job = coroutineScope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext[Job]
                try {
                    pagerState.springAnimateToPage(targetIndex)
                } finally {
                    if (pageSwitchJob === self) {
                        pageSwitchJob = null
                    }
                }
            }
            pageSwitchJob = job
            job.start()
        }
    }

    val homeListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val homeItemHeights = remember { mutableMapOf<Int, Int>() }
    val settingsItemHeights = remember { mutableMapOf<Int, Int>() }
    var scrollToTopJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(homeListState) {
        snapshotFlow { homeListState.layoutInfo.visibleItemsInfo }.collect { visible ->
            visible.forEach { info -> homeItemHeights[info.index] = info.size }
        }
    }
    LaunchedEffect(settingsListState) {
        snapshotFlow { settingsListState.layoutInfo.visibleItemsInfo }.collect { visible ->
            visible.forEach { info -> settingsItemHeights[info.index] = info.size }
        }
    }

    LaunchedEffect(openHomeSignal) {
        if (openHomeSignal > 0) {
            showAppIconPickerScreen = false
            if (currentTab != AppTab.HOME) {
                navigateToTab(AppTab.HOME)
            }
        }
    }

    BackHandler(enabled = showSettingsScreen && !showAppIconPickerScreen) {
        navigateToTab(AppTab.HOME)
    }
    BackHandler(enabled = showAppIconPickerScreen) {
        showAppIconPickerScreen = false
    }
    BackHandler(enabled = !showSettingsScreen && isShareSelectionMode) {
        isShareSelectionMode = false
        shareSelectedIds = emptySet()
    }

    var hasSmsPermission by remember {
        mutableStateOf(checkSmsPermission(context))
    }
    var hasNotificationAccess by remember {
        mutableStateOf(PickupNotificationListenerService.isNotificationAccessEnabled(context))
    }
    var hasPostNotificationsPermission by remember {
        mutableStateOf(PickupLiveUpdateManager.hasPostNotificationsPermission(context))
    }
    var canPostPromotedNotifications by remember {
        mutableStateOf(PickupLiveUpdateManager.canPostPromotedNotifications(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(PickupLiveUpdateManager.canScheduleExactAlarms(context))
    }
    var isIgnoringBatteryOptimizations by remember {
        mutableStateOf(PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context))
    }
    var isLiveUpdateActive by remember {
        mutableStateOf(PickupLiveUpdateManager.isLiveUpdateActive(context))
    }
    var hasRequestedPostNotifInSession by rememberSaveable { mutableStateOf(false) }

    // 弹窗控制状态
    var activeDetailItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeEditProductItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeLongPressItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeMoveUnclassifiedItems by remember { mutableStateOf<List<PickupItemEntity>?>(null) }
    var showAddOrPasteDialog by remember { mutableStateOf(false) }
    var quickAddTargetStation by remember { mutableStateOf<Int?>(null) }
    var pendingOcrTargetStation by remember { mutableStateOf<Int?>(null) }
    var showStationCountSetupDialog by remember { mutableStateOf(false) }

    val screenshotDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.showToast("已删除原截图")
        }
    }

    val maybeDeleteScreenshotAfterOcr: (Uri) -> Unit = { imageUri ->
        if (latestSettings.autoDeleteScreenshotAfterOcr) {
            when (val outcome = ScreenshotOcrHelper.prepareDeleteOriginalImage(context, imageUri)) {
                ScreenshotDeleteOutcome.DeletedDirectly -> {
                    viewModel.showToast("已删除原截图")
                }
                is ScreenshotDeleteOutcome.RequiresConfirmation -> {
                    runCatching {
                        screenshotDeleteLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build()
                        )
                    }
                }
                ScreenshotDeleteOutcome.UnsupportedSource -> Unit
            }
        }
    }

    val screenshotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        val targetStation = pendingOcrTargetStation
        pendingOcrTargetStation = null
        if (pickedUri != null) {
            viewModel.recognizeScreenshotAndIngest(
                context = context,
                imageUri = pickedUri,
                preferredStationNumber = targetStation
            ) { addedCount, _ ->
                if (addedCount > 0) {
                    showAddOrPasteDialog = false
                    quickAddTargetStation = null
                    if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
                    maybeDeleteScreenshotAfterOcr(pickedUri)
                }
            }
        }
    }

    LaunchedEffect(sharedImageSignal, sharedImageUri) {
        val uri = sharedImageUri ?: return@LaunchedEffect
        onConsumeSharedImage()
        if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
        viewModel.recognizeScreenshotAndIngest(
            context = context,
            imageUri = uri
        ) { addedCount, _ ->
            if (addedCount > 0) {
                maybeDeleteScreenshotAfterOcr(uri)
            }
        }
    }
    var showPickedUpHistoryDialog by remember { mutableStateOf(false) }

    // 首次打开与按需触发的权限引导状态（短信读取 + 通知读取，适配 Android 15/16 受限设置与各 ROM 指引）
    val romGuide = remember { RestrictedSettingsHelper.detectRomGuide() }
    var showSmsOnboardingDialog by rememberSaveable { mutableStateOf(false) }
    var smsOnboardingStepName by rememberSaveable { mutableStateOf(SmsOnboardingStep.SMS_PERMISSION.name) }
    val smsOnboardingStep = remember(smsOnboardingStepName) {
        runCatching { SmsOnboardingStep.valueOf(smsOnboardingStepName) }
            .getOrDefault(SmsOnboardingStep.SMS_PERMISSION)
    }
    var onboardingIncludeRestricted by rememberSaveable { mutableStateOf(false) }
    var onboardingIncludeSms by rememberSaveable { mutableStateOf(true) }
    var onboardingIncludeNotification by rememberSaveable { mutableStateOf(true) }
    var onboardingIncludePostNotifications by rememberSaveable { mutableStateOf(false) }
    val onboardingVisibleSteps = remember(
        onboardingIncludeRestricted,
        onboardingIncludeSms,
        onboardingIncludeNotification,
        onboardingIncludePostNotifications
    ) {
        buildList {
            if (onboardingIncludeRestricted) add(SmsOnboardingStep.RESTRICTED_SETTINGS)
            if (onboardingIncludeSms) add(SmsOnboardingStep.SMS_PERMISSION)
            if (onboardingIncludeNotification) add(SmsOnboardingStep.NOTIFICATION_ACCESS)
            if (onboardingIncludePostNotifications) add(SmsOnboardingStep.POST_NOTIFICATIONS)
        }.ifEmpty { listOf(SmsOnboardingStep.SMS_PERMISSION) }
    }
    var awaitingAppInfoReturn by rememberSaveable { mutableStateOf(false) }
    var awaitingNotifSettingsReturn by rememberSaveable { mutableStateOf(false) }
    var hasCompletedRestrictedStepInSession by rememberSaveable { mutableStateOf(false) }
    var returnedWithoutLift by remember { mutableStateOf(false) }
    var hasTriedDirectSmsAfterReturn by remember { mutableStateOf(false) }
    var justUnlockedRestricted by rememberSaveable { mutableStateOf(false) }
    var justGrantedSms by rememberSaveable { mutableStateOf(false) }
    var returnedFromNotifWithoutGrant by remember { mutableStateOf(false) }
    var hasRequestedSmsInSession by rememberSaveable { mutableStateOf(false) }
    var isSmsPermanentlyDenied by remember { mutableStateOf(false) }
    var awaitingStationSetupAfterOnboarding by rememberSaveable { mutableStateOf(false) }
    var hasTriggeredInitialPermissionFlow by rememberSaveable { mutableStateOf(false) }

    val completeOnboardingAndContinue: () -> Unit = {
        showSmsOnboardingDialog = false
        awaitingAppInfoReturn = false
        awaitingNotifSettingsReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = false
        justGrantedSms = false
        returnedFromNotifWithoutGrant = false
        if (onboardingIncludeNotification && !latestSettings.notificationAccessPrompted) {
            viewModel.markNotificationAccessPrompted()
        }
        if (onboardingIncludePostNotifications && !latestSettings.postNotificationsPrompted) {
            viewModel.markPostNotificationsPrompted()
        }
        if (awaitingStationSetupAfterOnboarding) {
            awaitingStationSetupAfterOnboarding = false
            if (!latestSettings.stationCountPrompted) {
                showStationCountSetupDialog = true
            }
        }
    }

    val openPermissionOnboardingDialog: (Boolean, Boolean, Boolean) -> Unit = { fromStartup, includeSms, includeNotif ->
        val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
        val needsRestricted = restrictedState == RestrictedSettingsState.RESTRICTED &&
            !hasCompletedRestrictedStepInSession
        val includePostNotif = fromStartup &&
            !latestSettings.stationCountPrompted &&
            !latestSettings.postNotificationsPrompted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PickupLiveUpdateManager.hasPostNotificationsPermission(context)
        onboardingIncludeRestricted = needsRestricted ||
            (includeSms && hasCompletedRestrictedStepInSession)
        onboardingIncludeSms = includeSms
        onboardingIncludeNotification = includeNotif
        onboardingIncludePostNotifications = includePostNotif
        smsOnboardingStepName = when {
            needsRestricted -> SmsOnboardingStep.RESTRICTED_SETTINGS.name
            includeSms -> SmsOnboardingStep.SMS_PERMISSION.name
            includeNotif -> SmsOnboardingStep.NOTIFICATION_ACCESS.name
            else -> SmsOnboardingStep.POST_NOTIFICATIONS.name
        }
        awaitingAppInfoReturn = false
        awaitingNotifSettingsReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = restrictedState == RestrictedSettingsState.ALLOWED ||
            hasCompletedRestrictedStepInSession
        justGrantedSms = false
        returnedFromNotifWithoutGrant = false
        isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
            context = context,
            hasRequestedBefore = hasRequestedSmsInSession
        )
        if (includeNotif && !latestSettings.notificationAccessPrompted) {
            viewModel.markNotificationAccessPrompted()
        }
        if (includePostNotif && !latestSettings.postNotificationsPrompted) {
            viewModel.markPostNotificationsPrompted()
        }
        if (fromStartup) {
            awaitingStationSetupAfterOnboarding = !latestSettings.stationCountPrompted
        }
        showSmsOnboardingDialog = true
    }

    val openNotificationSettingsPage: () -> Unit = {
        if (PickupNotificationListenerService.openNotificationAccessSettings(context)) {
            awaitingNotifSettingsReturn = true
        } else {
            viewModel.showToast("请在系统设置中搜索「通知使用权」开启")
        }
    }

    val postNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedPostNotifInSession = true
        val postNow = granted || PickupLiveUpdateManager.hasPostNotificationsPermission(context)
        hasPostNotificationsPermission = postNow
        canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
        if (postNow) {
            viewModel.showToast("通知权限已开启")
            coroutineScope.launch {
                PickupLiveUpdateManager.syncLiveUpdateSync(context)
                isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
            }
            if (showSmsOnboardingDialog && smsOnboardingStep == SmsOnboardingStep.POST_NOTIFICATIONS) {
                completeOnboardingAndContinue()
            }
        } else {
            if (showSmsOnboardingDialog && smsOnboardingStep == SmsOnboardingStep.POST_NOTIFICATIONS) {
                completeOnboardingAndContinue()
            } else {
                val activity = context as? Activity
                val shouldShowRationale = activity != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                if (!shouldShowRationale) {
                    PickupLiveUpdateManager.openNotificationSettings(context)
                }
            }
        }
    }

    val requestPostNotificationsPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context as? Activity
            val shouldShowRationale = activity != null &&
                androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (hasRequestedPostNotifInSession && !shouldShowRationale) {
                PickupLiveUpdateManager.openNotificationSettings(context)
            } else {
                postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasPostNotificationsPermission = true
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasRequestedSmsInSession = true
        val smsGranted = checkSmsPermission(context)
        hasSmsPermission = smsGranted
        if (smsGranted) {
            (context.applicationContext as? PickupApplication)?.ensureSmsObserverRegistered()
            viewModel.scanRecentSmsOnAppOpen(context)
            viewModel.showToast("短信读取权限已开启")
            val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
            hasNotificationAccess = notifNow
            val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
            hasPostNotificationsPermission = postNow
            if (showSmsOnboardingDialog && onboardingIncludeNotification && !notifNow) {
                justGrantedSms = true
                returnedFromNotifWithoutGrant = false
                smsOnboardingStepName = SmsOnboardingStep.NOTIFICATION_ACCESS.name
            } else if (showSmsOnboardingDialog && onboardingIncludePostNotifications && !postNow) {
                smsOnboardingStepName = SmsOnboardingStep.POST_NOTIFICATIONS.name
            } else {
                completeOnboardingAndContinue()
            }
        } else {
            val explicitlyRestrictedNow = RestrictedSettingsHelper.isRestrictedAppOpExplicitlyDenied(context)
            val permanentlyDeniedNow = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                context = context,
                hasRequestedBefore = true
            )
            isSmsPermanentlyDenied = permanentlyDeniedNow
            if (showSmsOnboardingDialog) {
                if (smsOnboardingStep == SmsOnboardingStep.RESTRICTED_SETTINGS) {
                    if (!explicitlyRestrictedNow) {
                        hasCompletedRestrictedStepInSession = true
                        justUnlockedRestricted = true
                        returnedWithoutLift = false
                        hasTriedDirectSmsAfterReturn = false
                        smsOnboardingStepName = if (onboardingIncludeSms) {
                            SmsOnboardingStep.SMS_PERMISSION.name
                        } else {
                            SmsOnboardingStep.NOTIFICATION_ACCESS.name
                        }
                    } else {
                        returnedWithoutLift = true
                        hasTriedDirectSmsAfterReturn = true
                    }
                } else if (explicitlyRestrictedNow) {
                    onboardingIncludeRestricted = true
                    returnedWithoutLift = true
                    hasTriedDirectSmsAfterReturn = true
                    smsOnboardingStepName = SmsOnboardingStep.RESTRICTED_SETTINGS.name
                }
            } else if (explicitlyRestrictedNow || permanentlyDeniedNow) {
                openPermissionOnboardingDialog(false, true, false)
                if (explicitlyRestrictedNow) {
                    returnedWithoutLift = true
                    hasTriedDirectSmsAfterReturn = true
                }
            }
        }
    }

    val launchRuntimeSmsRequest: () -> Unit = {
        smsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.RECEIVE_SMS
            )
        )
    }

    val requestSmsPermissions: () -> Unit = {
        val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
        val permanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
            context = context,
            hasRequestedBefore = hasRequestedSmsInSession
        )
        if ((restrictedState == RestrictedSettingsState.RESTRICTED && !hasCompletedRestrictedStepInSession) ||
            permanentlyDenied
        ) {
            openPermissionOnboardingDialog(false, true, false)
        } else {
            launchRuntimeSmsRequest()
        }
    }

    val requestNotificationAccess: () -> Unit = {
        openPermissionOnboardingDialog(false, false, true)
    }

    // 首次打开：若未获得短信或通知读取权限，自动在同一引导弹窗内按步骤索取；已授权后绝不打扰
    LaunchedEffect(isSettingsLoaded) {
        if (!isSettingsLoaded || hasTriggeredInitialPermissionFlow) return@LaunchedEffect
        hasTriggeredInitialPermissionFlow = true

        val smsNow = checkSmsPermission(context)
        val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
        val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
        hasSmsPermission = smsNow
        hasNotificationAccess = notifNow
        hasPostNotificationsPermission = postNow
        canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
        canScheduleExactAlarms = PickupLiveUpdateManager.canScheduleExactAlarms(context)
        isIgnoringBatteryOptimizations = PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context)
        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
        PickupLiveUpdateManager.applyExcludeFromRecents(context, settings.excludeFromRecents)

        val needsPostNotifOnFreshInstall = !settings.stationCountPrompted &&
            !settings.postNotificationsPrompted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !postNow

        if (!smsNow) {
            openPermissionOnboardingDialog(true, true, !notifNow)
        } else if (!notifNow && !settings.notificationAccessPrompted) {
            openPermissionOnboardingDialog(true, false, true)
        } else if (needsPostNotifOnFreshInstall) {
            openPermissionOnboardingDialog(true, false, false)
        } else if (!settings.stationCountPrompted) {
            showStationCountSetupDialog = true
        }
    }

    // 每日随机轮换图标：每天首次打开应用（含跨日回到前台）时立即更换一位新艺术大师图标
    var rotatedDateInSession by rememberSaveable { mutableStateOf("") }
    fun maybeRotateDailyIconNow(dailyEnabled: Boolean, lastRotateDate: String) {
        val todayKey = AppIconManager.currentLocalDateKey()
        if (rotatedDateInSession == todayKey) return
        if (shouldRotateDailyAppIcon(dailyEnabled, lastRotateDate, todayKey)) {
            rotatedDateInSession = todayKey
            val currentStyle = AppIconManager.getActiveIconStyle(context)
            val nextStyle = pickNextRandomAppIconStyle(currentStyle)
            AppIconManager.switchAppIcon(context, nextStyle)
            activeAppIconStyle = nextStyle
            viewModel.markDailyIconRotatedToday(todayKey)
        }
    }

    LaunchedEffect(isSettingsLoaded, settings.dailyRandomAppIcon, settings.lastDailyIconRotateDate) {
        if (!isSettingsLoaded) return@LaunchedEffect
        maybeRotateDailyIconNow(settings.dailyRandomAppIcon, settings.lastDailyIconRotateDate)
    }

    // 每次返回应用刷新短信/通知权限与受限设置状态：自动衔接下一步或收起弹窗，并在跨日回到前台时触发每日随机轮换
    val latestDailyRandomEnabled by rememberUpdatedState(settings.dailyRandomAppIcon)
    val latestLastRotateDate by rememberUpdatedState(settings.lastDailyIconRotateDate)
    val latestSettingsLoaded by rememberUpdatedState(isSettingsLoaded)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (latestSettingsLoaded) {
                    maybeRotateDailyIconNow(latestDailyRandomEnabled, latestLastRotateDate)
                }
                activeAppIconStyle = AppIconManager.getActiveIconStyle(context)
                val smsNow = checkSmsPermission(context)
                val wasSmsGranted = hasSmsPermission
                hasSmsPermission = smsNow

                val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
                val wasNotifGranted = hasNotificationAccess
                hasNotificationAccess = notifNow
                if (!wasNotifGranted && notifNow) {
                    viewModel.showToast("通知读取权限已开启")
                }

                val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
                hasPostNotificationsPermission = postNow
                canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
                canScheduleExactAlarms = PickupLiveUpdateManager.canScheduleExactAlarms(context)
                isIgnoringBatteryOptimizations = PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context)
                isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
                if (latestSettingsLoaded) {
                    PickupLiveUpdateManager.applyExcludeFromRecents(context, latestSettings.excludeFromRecents)
                }

                if (smsNow) {
                    (context.applicationContext as? PickupApplication)?.ensureSmsObserverRegistered()
                    viewModel.scanRecentSmsOnAppOpen(context)
                    if (!wasSmsGranted) {
                        viewModel.showToast("短信读取权限已开启")
                    }
                }

                if (showSmsOnboardingDialog) {
                    when (smsOnboardingStep) {
                        SmsOnboardingStep.RESTRICTED_SETTINGS -> {
                            val restrictedNow = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
                            val shouldAdvance = restrictedNow != RestrictedSettingsState.RESTRICTED ||
                                (awaitingAppInfoReturn && RestrictedSettingsHelper.shouldAdvancePastRestrictedStepOnReturn(context))
                            if (shouldAdvance) {
                                awaitingAppInfoReturn = false
                                hasCompletedRestrictedStepInSession = true
                                justUnlockedRestricted = true
                                returnedWithoutLift = false
                                hasTriedDirectSmsAfterReturn = false
                                smsOnboardingStepName = when {
                                    onboardingIncludeSms && !smsNow -> SmsOnboardingStep.SMS_PERMISSION.name
                                    onboardingIncludeNotification && !notifNow -> SmsOnboardingStep.NOTIFICATION_ACCESS.name
                                    else -> {
                                        completeOnboardingAndContinue()
                                        smsOnboardingStepName
                                    }
                                }
                            } else if (awaitingAppInfoReturn) {
                                awaitingAppInfoReturn = false
                                returnedWithoutLift = true
                            }
                        }
                        SmsOnboardingStep.SMS_PERMISSION -> {
                            awaitingAppInfoReturn = false
                            if (smsNow) {
                                if (onboardingIncludeNotification && !notifNow) {
                                    justGrantedSms = true
                                    returnedFromNotifWithoutGrant = false
                                    smsOnboardingStepName = SmsOnboardingStep.NOTIFICATION_ACCESS.name
                                } else {
                                    completeOnboardingAndContinue()
                                }
                            } else {
                                isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                                    context = context,
                                    hasRequestedBefore = hasRequestedSmsInSession
                                )
                            }
                        }
                        SmsOnboardingStep.NOTIFICATION_ACCESS -> {
                            awaitingAppInfoReturn = false
                            if (notifNow) {
                                awaitingNotifSettingsReturn = false
                                returnedFromNotifWithoutGrant = false
                                if (onboardingIncludePostNotifications && !postNow) {
                                    smsOnboardingStepName = SmsOnboardingStep.POST_NOTIFICATIONS.name
                                } else {
                                    completeOnboardingAndContinue()
                                }
                            } else if (awaitingNotifSettingsReturn) {
                                awaitingNotifSettingsReturn = false
                                returnedFromNotifWithoutGrant = true
                            }
                        }
                        SmsOnboardingStep.POST_NOTIFICATIONS -> {
                            awaitingAppInfoReturn = false
                            awaitingNotifSettingsReturn = false
                            if (postNow) {
                                completeOnboardingAndContinue()
                            }
                        }
                    }
                } else {
                    awaitingAppInfoReturn = false
                    awaitingNotifSettingsReturn = false
                }

                if (latestItemsLoaded) {
                    PickupWidgetProvider.notifyWidgetDataChanged(context)
                    coroutineScope.launch {
                        PickupLiveUpdateManager.syncLiveUpdateSync(context)
                        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 根据待取快递数量与设置页开关（识别规则、身份码跳转链路、实况通知与隐藏后台卡片）实时同步
    LaunchedEffect(isItemsLoaded, isSettingsLoaded, items, settings) {
        if (!isItemsLoaded || !isSettingsLoaded) return@LaunchedEffect
        PickupLiveUpdateManager.applyExcludeFromRecents(context, settings.excludeFromRecents)
        PickupWidgetProvider.notifyWidgetDataChanged(context)
        PickupLiveUpdateManager.syncLiveUpdateSync(context)
        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
    }

    val pendingItems = remember(items) {
        items.filter { !it.isPickedUp }
    }

    val activeSelectedItems = remember(pendingItems, selectedItemIds) {
        pendingItems.filter { it.id in selectedItemIds }
    }
    val activeSelectedCount = activeSelectedItems.size

    BackHandler(enabled = !showSettingsScreen && !isShareSelectionMode && activeSelectedCount > 0) {
        viewModel.clearSelection()
    }

    val activeShareSelectedItems = remember(pendingItems, shareSelectedIds) {
        pendingItems.filter { it.id in shareSelectedIds }
    }

    val dialogShareItems = if (isShareSelectionMode) activeShareSelectedItems else activeSelectedItems

    LaunchedEffect(items) {
        val pendingIdSet = items.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val allIdSet = items.asSequence().map { it.id }.toSet()
        if (shareSelectedIds.any { it !in pendingIdSet }) {
            shareSelectedIds = shareSelectedIds.intersect(pendingIdSet)
        }
        activeDetailItem?.let { current ->
            if (current.id !in pendingIdSet) activeDetailItem = null
        }
        activeLongPressItem?.let { current ->
            if (current.id !in pendingIdSet) activeLongPressItem = null
        }
        activeEditProductItem?.let { current ->
            if (current.id !in allIdSet) activeEditProductItem = null
        }
    }

    LaunchedEffect(pendingItems, isShareSelectionMode, dialogShareItems) {
        if (isShareSelectionMode && pendingItems.isEmpty()) {
            isShareSelectionMode = false
            shareSelectedIds = emptySet()
            showShareMethodDialog = false
        } else if (showShareMethodDialog && dialogShareItems.isEmpty() && !isGeneratingShareImage) {
            showShareMethodDialog = false
        }
    }

    // 实时液态玻璃背景采集层：录制底层页面内容，供同级悬浮底栏与轻提示实现真实 GPU 光学折射
    val backdropLayer = rememberGraphicsLayer()
    val backdropState = remember(backdropLayer) { LiquidGlassBackdropState(backdropLayer) }
    val dialogOverlayHost = remember { DialogOverlayHostState() }
    var backdropContentVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(items, settings, isDark) {
        backdropContentVersion++
    }
    backdropState.drawInvalidationProvider = {
        homeListState.firstVisibleItemIndex
        homeListState.firstVisibleItemScrollOffset
        homeListState.layoutInfo.visibleItemsInfo.lastOrNull()?.let { it.offset + it.size }
        settingsListState.firstVisibleItemIndex
        settingsListState.firstVisibleItemScrollOffset
        settingsListState.layoutInfo.visibleItemsInfo.lastOrNull()?.let { it.offset + it.size }
        pagerState.getOffsetDistanceInPages(0)
        backdropContentVersion
    }

    val dialogReducedMotion = rememberReducedMotionEnabled()

    CompositionLocalProvider(LocalDialogOverlayHost provides dialogOverlayHost) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else Color(0xFFE5E5EA))
    ) {
        // 景深承载层：弹窗弹出时同步做 iOS 26 景深微缩（1.0 -> 0.968）+ Android 12+ 实时 GPU 高斯模糊（0 -> 9dp）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val depth = dialogOverlayHost.maxDepthProgress
                    if (depth > 0.004f) {
                        if (!dialogReducedMotion) {
                            val depthScale = 1f - 0.032f * depth
                            scaleX = depthScale
                            scaleY = depthScale
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val blurPx = (9f * density * depth).coerceAtLeast(0.5f)
                            renderEffect = AndroidRenderEffect.createBlurEffect(
                                blurPx,
                                blurPx,
                                AndroidShader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    } else {
                        renderEffect = null
                    }
                }
        ) {
        // 层级 1：主内容与光影背景录制层（首页与设置平级水平滑动双页，借鉴 Miuix / KernelSU 预热 Pager + 临界阻尼弹簧）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    backdropState.hostRootOrigin = coords.positionInRoot()
                }
                .drawWithContent {
                    backdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropLayer)
                }
        ) {
            LiquidGlassBackdrop {
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val reducedMotion = rememberReducedMotionEnabled()
                // 主界面与设置页全屏贯通滚动，顶部状态栏与底部导航手势条区域叠加纯透明 DstIn 柔化渐隐（Apple HIG Scroll Edge Effect），
                // 彻底消除系统栏边缘直角硬切，且不影响底栏 64dp 液态玻璃的真实背景折射
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithCache {
                            val topPadPx = statusBarTop.toPx()
                            val fadeEndPx = topPadPx + 10.dp.toPx()
                            val topFadeBrush = if (fadeEndPx > 1f) {
                                val clearStop = ((topPadPx * 0.42f) / fadeEndPx).coerceIn(0f, 0.72f)
                                val midStop1 = (clearStop + (1f - clearStop) * 0.35f).coerceIn(clearStop, 0.99f)
                                val midStop2 = (clearStop + (1f - clearStop) * 0.72f).coerceIn(midStop1, 0.995f)
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    clearStop to Color.Transparent,
                                    midStop1 to Color.Black.copy(alpha = 0.28f),
                                    midStop2 to Color.Black.copy(alpha = 0.78f),
                                    1f to Color.Black,
                                    startY = 0f,
                                    endY = fadeEndPx
                                )
                            } else {
                                null
                            }
                            val bottomPadPx = navBarBottom.toPx()
                            val bottomFadeHeightPx = bottomPadPx + 12.dp.toPx()
                            val bottomFadeBrush = if (bottomFadeHeightPx > 1f && size.height > bottomFadeHeightPx) {
                                val bottomStartY = size.height - bottomFadeHeightPx
                                val solidEnd = ((12.dp.toPx() * 0.35f) / bottomFadeHeightPx).coerceIn(0.05f, 0.45f)
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    solidEnd to Color.Black.copy(alpha = 0.76f),
                                    0.74f to Color.Black.copy(alpha = 0.24f),
                                    1f to Color.Transparent,
                                    startY = bottomStartY,
                                    endY = size.height
                                )
                            } else {
                                null
                            }
                            onDrawWithContent {
                                drawContent()
                                if (topFadeBrush != null) {
                                    drawRect(
                                        brush = topFadeBrush,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, fadeEndPx),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                                if (bottomFadeBrush != null) {
                                    drawRect(
                                        brush = bottomFadeBrush,
                                        topLeft = Offset(0f, size.height - bottomFadeHeightPx),
                                        size = Size(size.width, bottomFadeHeightPx),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            }
                        }
                ) {
                    // 仅保留底栏切换与系统返回驱动的平滑弹簧切页，关闭手势水平滑动翻页
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = if (isPagerWarmedUp) 1 else 0,
                        pageSpacing = 12.dp,
                        userScrollEnabled = false,
                        key = { page -> AppTab.entries[page].name },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pageOffset = pagerState.getOffsetDistanceInPages(page)
                                    val visuals = computePageTransitionVisuals(pageOffset)
                                    alpha = visuals.alpha
                                    if (!reducedMotion) {
                                        scaleX = visuals.scale
                                        scaleY = visuals.scale
                                    }
                                    transformOrigin = TransformOrigin(visuals.pivotFractionX, 0.5f)
                                }
                        ) {
                                    when (AppTab.entries[page]) {
                                        AppTab.HOME -> {
                                            HomeScreen(
                                                items = items,
                                                stationRules = settings.stationRules,
                                                pickupSortMode = settings.pickupSortMode,
                                                enableStationCollapse = settings.enableStationCollapse,
                                                enableStationMarkAll = settings.enableStationMarkAll,
                                                homeSectionOrder = settings.homeSectionOrder,
                                                isDataReady = isItemsLoaded && isSettingsLoaded,
                                                selectedItemIds = selectedItemIds,
                                                isShareSelectionMode = isShareSelectionMode,
                                                shareSelectedIds = shareSelectedIds,
                                                showCainiaoAppIdentityBanner = settings.showCainiaoAppIdentityBanner,
                                                showCainiaoIdentityBanner = settings.showCainiaoIdentityBanner,
                                                showTaobaoIdentityBanner = settings.showTaobaoIdentityBanner,
                                                showPinduoduoIdentityBanner = settings.showPinduoduoIdentityBanner,
                                                showJdIdentityBanner = settings.showJdIdentityBanner,
                                                showJdOrderIdentityBanner = settings.showJdOrderIdentityBanner,
                                                showDouyinIdentityBanner = settings.showDouyinIdentityBanner,
                                                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                                                identityCodeOrder = settings.identityCodeOrder,
                                                isTabActive = currentTab == AppTab.HOME,
                                                hasSmsPermission = hasSmsPermission,
                                                onEnterShareMode = {
                                                    if (pendingItems.isEmpty()) {
                                                        viewModel.showToast("暂无待取快递可分享")
                                                    } else if (activeSelectedItems.isNotEmpty()) {
                                                        showShareMethodDialog = true
                                                    } else {
                                                        shareSelectedIds = emptySet()
                                                        isShareSelectionMode = true
                                                        viewModel.showToast("请勾选要分享的取件码")
                                                    }
                                                },
                                                onConfirmShare = {
                                                    if (activeShareSelectedItems.isNotEmpty()) {
                                                        showShareMethodDialog = true
                                                    }
                                                },
                                                onExitShareMode = {
                                                    isShareSelectionMode = false
                                                    shareSelectedIds = emptySet()
                                                },
                                                onToggleSelectAllForShare = {
                                                    val allIds = pendingItems.asSequence().map { it.id }.toSet()
                                                    shareSelectedIds = if (allIds.isNotEmpty() && allIds.all { it in shareSelectedIds }) {
                                                        emptySet()
                                                    } else {
                                                        allIds
                                                    }
                                                },
                                                onToggleSelectAllForPickup = viewModel::toggleSelectAllPending,
                                                onClearPickupSelection = viewModel::clearSelection,
                                                onToggleShareItem = { item ->
                                                    shareSelectedIds = if (item.id in shareSelectedIds) {
                                                        shareSelectedIds - item.id
                                                    } else {
                                                        shareSelectedIds + item.id
                                                    }
                                                },
                                                onRequestSmsPermission = requestSmsPermissions,
                                                onQuickAddClick = {
                                                    quickAddTargetStation = null
                                                    showAddOrPasteDialog = true
                                                },
                                                onQuickAddToStation = { stationNumber ->
                                                    quickAddTargetStation = stationNumber
                                                    showAddOrPasteDialog = true
                                                },
                                                onToggleSelectItem = viewModel::toggleSelectItem,
                                                onLongPressItem = { activeLongPressItem = it },
                                                onClickMoreActions = { activeDetailItem = it },
                                                onClickProductRemark = { activeEditProductItem = it },
                                                onMarkStationAllPickedUp = viewModel::markStationItemsPickedUp,
                                                onMoveUnclassifiedItems = { activeMoveUnclassifiedItems = it },
                                                onOpenHistoryPackages = { showPickedUpHistoryDialog = true },
                                                onFeedbackMessage = viewModel::showToast,
                                                listState = homeListState
                                            )
                                        }

                                        AppTab.SETTINGS -> {
                                            SettingsScreen(
                                                settings = settings,
                                                hasSmsPermission = hasSmsPermission,
                                                hasNotificationAccess = hasNotificationAccess,
                                                onRequestSmsPermission = requestSmsPermissions,
                                                onRequestNotificationAccess = requestNotificationAccess,
                                                onToggleCainiaoAppBanner = viewModel::setShowCainiaoAppIdentityBanner,
                                                onToggleCainiaoBanner = viewModel::setShowCainiaoIdentityBanner,
                                                onToggleTaobaoBanner = viewModel::setShowTaobaoIdentityBanner,
                                                onTogglePinduoduoBanner = viewModel::setShowPinduoduoIdentityBanner,
                                                onToggleJdBanner = viewModel::setShowJdIdentityBanner,
                                                onToggleJdOrderBanner = viewModel::setShowJdOrderIdentityBanner,
                                                onToggleDouyinBanner = viewModel::setShowDouyinIdentityBanner,
                                                onSelectPickupSortMode = viewModel::setPickupSortMode,
                                                onToggleStationCollapse = viewModel::setEnableStationCollapse,
                                                onToggleStationMarkAll = viewModel::setEnableStationMarkAll,
                                                onToggleWidgetProductRemark = viewModel::setShowWidgetProductRemark,
                                                onToggleUseOriginalBrandIcons = viewModel::setUseOriginalBrandIcons,
                                                onToggleAutoDeleteScreenshotAfterOcr = viewModel::setAutoDeleteScreenshotAfterOcr,
                                                hasPostNotificationsPermission = hasPostNotificationsPermission,
                                                canPostPromotedNotifications = canPostPromotedNotifications,
                                                canScheduleExactAlarms = canScheduleExactAlarms,
                                                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                                                isLiveUpdateActive = isLiveUpdateActive,
                                                onToggleLiveUpdateEnabled = { enabled ->
                                                    viewModel.setLiveUpdateEnabled(context, enabled)
                                                    if (enabled && !hasPostNotificationsPermission) {
                                                        requestPostNotificationsPermission()
                                                    }
                                                },
                                                onSelectLiveUpdateMode = { mode ->
                                                    viewModel.setLiveUpdateMode(context, mode)
                                                },
                                                onUpdateLiveUpdateSchedule = { startMin, endMin ->
                                                    viewModel.setLiveUpdateSchedule(context, startMin, endMin)
                                                },
                                                onToggleLiveUpdateLockscreenPersistent = { enabled ->
                                                    viewModel.setLiveUpdateLockscreenPersistent(context, enabled)
                                                },
                                                onToggleExcludeFromRecents = { exclude ->
                                                    viewModel.setExcludeFromRecents(context, exclude)
                                                },
                                                onToggleLocalApiEnabled = { enabled ->
                                                    viewModel.setLocalApiEnabled(context, enabled)
                                                },
                                                onToggleLiveUpdateManualPreview = {
                                                    if (!isLiveUpdateActive && !hasPostNotificationsPermission) {
                                                        requestPostNotificationsPermission()
                                                    } else {
                                                        viewModel.toggleLiveUpdateManualPreview(
                                                            context = context,
                                                            currentlyActive = isLiveUpdateActive,
                                                            onCompleted = { activeNow ->
                                                                isLiveUpdateActive = activeNow
                                                            }
                                                        )
                                                    }
                                                },
                                                onRequestPostNotificationsPermission = requestPostNotificationsPermission,
                                                onOpenPromotedNotificationSettings = {
                                                    PickupLiveUpdateManager.openPromotedNotificationSettings(context)
                                                },
                                                onOpenExactAlarmSettings = {
                                                    PickupLiveUpdateManager.openExactAlarmSettings(context)
                                                },
                                                onRequestIgnoreBatteryOptimizations = {
                                                    PickupLiveUpdateManager.requestIgnoreBatteryOptimizations(context)
                                                },
                                                onOpenBackgroundAutoStartSettings = {
                                                    PickupLiveUpdateManager.openBackgroundAutoStartSettings(context)
                                                },
                                                activeAppIconStyle = activeAppIconStyle,
                                                onOpenAppIconPicker = { showAppIconPickerScreen = true },
                                                onReorderIdentityCodes = viewModel::reorderIdentityCodes,
                                                onReorderHomeSections = viewModel::reorderHomeSections,
                                                onAddStation = viewModel::addStationRule,
                                                onDeleteStation = viewModel::deleteStationRule,
                                                onReorderStations = viewModel::reorderStationRules,
                                                onAddStationKeyword = viewModel::addStationKeyword,
                                                onRemoveStationKeyword = viewModel::removeStationKeyword,
                                                onUpdateStationRuleInfo = viewModel::updateStationRuleInfo,
                                                onResetStationRules = viewModel::resetStationRules,
                                                onAddExcludedCodeToken = viewModel::addExcludedCodeToken,
                                                onRemoveExcludedCodeToken = viewModel::removeExcludedCodeToken,
                                                onExportStationRules = { viewModel.exportStationRulesToClipboard(context) },
                                                onImportStationRules = viewModel::importStationRulesFromText,
                                                onFeedbackMessage = viewModel::showToast,
                                                listState = settingsListState
                                            )
                                        }
                                    }
                        }
                    }
                }
            }
        }

        // 层级 2：同级悬浮液态玻璃覆盖层（底部三段式悬浮导航底栏）
        CompositionLocalProvider(LocalLiquidGlassBackdropState provides backdropState) {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeBottomFloatingBar(
                    currentTab = currentTab,
                    selectedCount = activeSelectedCount,
                    isShareSelectionMode = isShareSelectionMode,
                    onSelectTab = navigateToTab,
                    onReselectTab = { tab ->
                        scrollToTopJob?.cancel()
                        scrollToTopJob = coroutineScope.launch {
                            when (tab) {
                                AppTab.HOME -> homeListState.smoothScrollToTop(homeItemHeights)
                                AppTab.SETTINGS -> settingsListState.smoothScrollToTop(settingsItemHeights)
                            }
                        }
                    },
                    onQuickAddClick = {
                        quickAddTargetStation = null
                        showAddOrPasteDialog = true
                    },
                    onConfirmPickedUp = viewModel::confirmSelectedPickedUp,
                    onDeleteSelected = viewModel::deleteSelectedItems,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                )
            }
        }
        }

        // 层级 2.5：应用图标分类挑选全屏二级页（右滑推入、覆盖并自然隐藏底部悬浮导航栏）
        AnimatedVisibility(
            visible = showAppIconPickerScreen,
            enter = slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 200)),
            exit = slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 160)),
            modifier = Modifier.fillMaxSize()
        ) {
            AppIconPickerScreen(
                activeStyle = activeAppIconStyle,
                dailyRandomEnabled = settings.dailyRandomAppIcon,
                onToggleDailyRandom = viewModel::setDailyRandomAppIcon,
                onApplyStyle = { targetStyle ->
                    val switched = AppIconManager.switchAppIcon(context, targetStyle)
                    activeAppIconStyle = targetStyle
                    viewModel.markDailyIconRotatedToday()
                    if (switched) {
                        viewModel.showToast("已切换为「${targetStyle.displayName}」图标，返回桌面稍候生效")
                    }
                },
                onBack = { showAppIconPickerScreen = false }
            )
        }

        // 系统分享截图直出识别时的顶部轻量状态胶囊（仅在未打开添加弹窗时显示）
        AnimatedVisibility(
            visible = isRecognizingScreenshot && !showAddOrPasteDialog,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .liquidGlass(cornerRadius = AppleCorners.Pill)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "正在本地离线识别截图…",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }

        // 层级 3：同窗口 120Hz 弹窗覆盖层（借鉴 Miuix OverlayDialog，零独立窗口黑幕闪烁）
        DialogOverlayHost(hostState = dialogOverlayHost)
    }

    // 1. 取件码详情与编辑弹窗（支持查看原始短信、编辑取件码、归属快递房、编辑商品备注与删除）
    activeDetailItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        RawMessageDetailDialog(
            item = latestItem,
            stationRules = settings.stationRules,
            onDismiss = { activeDetailItem = null },
            onSaveChanges = { newCode, codeChanged, newStation, stationChanged, newRemark, remarkChanged ->
                viewModel.saveItemDetailChanges(
                    itemId = latestItem.id,
                    code = newCode,
                    codeChanged = codeChanged,
                    stationNumber = newStation,
                    stationChanged = stationChanged,
                    productRemark = newRemark,
                    remarkChanged = remarkChanged
                )
            },
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showToast("已复制取件码 ${item.code}")
                }
            },
            onDelete = { viewModel.deleteItem(it) }
        )
    }

    // 2. 商品名称快速备注弹窗
    activeEditProductItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        EditProductRemarkDialog(
            item = latestItem,
            onDismiss = { activeEditProductItem = null },
            onConfirm = { newRemark ->
                viewModel.updateProductRemark(latestItem.id, newRemark)
            }
        )
    }

    // 2.5 待分类快递一键批量移动到指定快递房弹窗
    activeMoveUnclassifiedItems?.let { targetItems ->
        MoveUnclassifiedStationDialog(
            items = targetItems,
            stationRules = settings.stationRules,
            onDismiss = { activeMoveUnclassifiedItems = null },
            onSelectStation = { targetStationNumber ->
                viewModel.moveUnclassifiedItemsToStation(targetItems, targetStationNumber)
            }
        )
    }

    // 3. 长按取件码弹出「已取」「复制」「编辑」「删除」快捷弹窗
    activeLongPressItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        LongPressQuickActionDialog(
            item = latestItem,
            onDismiss = { activeLongPressItem = null },
            onConfirmPickedUp = viewModel::markSingleItemPickedUp,
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showToast("已复制取件码 ${item.code}")
                }
            },
            onEdit = { activeDetailItem = it },
            onDelete = viewModel::deleteItem
        )
    }

    // 4. 添加取件码弹窗（支持手动输入、粘贴短信解析、离线截图识别）
    if (showAddOrPasteDialog) {
        AddOrPastePickupDialog(
            stationRules = settings.stationRules,
            initialStationNumber = quickAddTargetStation,
            isRecognizingScreenshot = isRecognizingScreenshot,
            onDismiss = {
                if (!isRecognizingScreenshot) {
                    showAddOrPasteDialog = false
                    quickAddTargetStation = null
                }
            },
            onPasteParse = { rawText, preferredStation ->
                viewModel.pasteAndParseSms(rawText, preferredStation)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            },
            onEnterScreenshotTab = {
                ScreenshotOcrHelper.warmupAsync(context)
            },
            onPickScreenshot = { preferredStation ->
                ScreenshotOcrHelper.warmupAsync(context)
                pendingOcrTargetStation = preferredStation
                screenshotPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onManualAdd = { code, stationNumber, productName ->
                viewModel.addManualPickupCode(code, stationNumber, productName)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            }
        )
    }

    // 5. 首次打开权限分步引导弹窗（受限设置解除 → 短信读取 → 通知读取 → 实况提醒；已全部授权后不再弹出）
    if (showSmsOnboardingDialog && (!hasSmsPermission || !hasNotificationAccess || (onboardingIncludePostNotifications && !hasPostNotificationsPermission))) {
        SmsOnboardingPermissionDialog(
            step = smsOnboardingStep,
            visibleSteps = onboardingVisibleSteps,
            romGuide = romGuide,
            returnedWithoutLift = returnedWithoutLift,
            hasTriedDirectSmsAfterReturn = hasTriedDirectSmsAfterReturn,
            justUnlockedRestricted = justUnlockedRestricted,
            justGrantedSms = justGrantedSms,
            isSmsPermanentlyDenied = isSmsPermanentlyDenied,
            returnedFromNotifWithoutGrant = returnedFromNotifWithoutGrant,
            onDismiss = completeOnboardingAndContinue,
            onSelectStep = { targetStep ->
                smsOnboardingStepName = targetStep.name
                if (targetStep != SmsOnboardingStep.RESTRICTED_SETTINGS) {
                    hasCompletedRestrictedStepInSession = true
                    justUnlockedRestricted = true
                    returnedWithoutLift = false
                }
            },
            onOpenAppInfo = {
                if (RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                    awaitingAppInfoReturn = true
                } else {
                    viewModel.showToast("无法打开系统应用信息页面")
                }
            },
            onRequestSmsPermission = launchRuntimeSmsRequest,
            onOpenNotificationAccessSettings = openNotificationSettingsPage,
            onRequestPostNotificationsPermission = requestPostNotificationsPermission
        )
    }

    // 6. 新安装询问快递房数量引导弹窗
    if (showStationCountSetupDialog) {
        StationCountSetupDialog(
            onDismiss = {
                showStationCountSetupDialog = false
                viewModel.markStationCountPrompted()
            },
            onConfirmCount = { count ->
                showStationCountSetupDialog = false
                viewModel.configureInitialStationCount(count)
            }
        )
    }

    // 7. 分享取件码弹窗（仅图片分享，存在商品备注时才显示隐私排除勾选）
    if (showShareMethodDialog && dialogShareItems.isNotEmpty()) {
        SharePickupMethodDialog(
            selectedCount = dialogShareItems.size,
            hasAnyProductRemark = dialogShareItems.any { it.productName.isNotBlank() },
            isGeneratingImage = isGeneratingShareImage,
            shouldDismiss = shareDialogShouldDismiss,
            onDismiss = {
                if (!isGeneratingShareImage) {
                    showShareMethodDialog = false
                    shareDialogShouldDismiss = false
                }
            },
            onShareAsImage = { includeRemarks ->
                if (isGeneratingShareImage) return@SharePickupMethodDialog
                isGeneratingShareImage = true
                coroutineScope.launch {
                    val launched = PickupShareHelper.launchImageShare(
                        context = context,
                        items = dialogShareItems,
                        stationRules = settings.stationRules,
                        includeRemarks = includeRemarks,
                        sortMode = settings.pickupSortMode
                    )
                    isGeneratingShareImage = false
                    shareDialogShouldDismiss = true
                    if (launched) {
                        if (isShareSelectionMode) {
                            isShareSelectionMode = false
                            shareSelectedIds = emptySet()
                        } else {
                            viewModel.clearSelection()
                        }
                    } else {
                        viewModel.showToast("暂无可调用的图片分享应用")
                    }
                }
            }
        )
    }

    // 8. 历史包裹记录弹窗（首页最底部「历史包裹」入口触发，按短信收到时间倒序）
    if (showPickedUpHistoryDialog) {
        val pickedUpItems = remember(items) {
            items.filter { it.isPickedUp }
                .sortedByDescending { it.createdAt }
        }
        PickedUpHistoryDialog(
            pickedUpItems = pickedUpItems,
            stationRules = settings.stationRules,
            onDismiss = { showPickedUpHistoryDialog = false },
            onRestoreItem = viewModel::restorePickedUpItem,
            onDeleteItem = viewModel::deleteItem,
            onClearAllHistory = viewModel::clearAllPickedUpHistory
        )
    }
    }
}

private fun checkSmsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

private val SMOOTH_SCROLL_TOP_EASING = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 借鉴 compose-miuix-ui/miuix（HyperOS Folme）的页面切换物理弹簧参数：
 * 临界阻尼（dampingRatio = 1.0f）配合 stiffness = 380f，约 360ms 与底部液态玻璃导航栏同步落位，
 * 起步利落、减速丝滑、严格 0px 过冲撞边停顿。
 */
internal val PAGE_SWITCH_SPRING_SPEC: SpringSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 380f,
    visibilityThreshold = 0.5f
)

internal data class PageTransitionVisuals(
    val alpha: Float,
    val scale: Float,
    val pivotFractionX: Float
)

/**
 * 水平切页时仅在 GPU graphicsLayer 绘制阶段执行的微景深曲线（零重组、零 shadowElevation 白框）：
 * 静止时 100% 不透明与 1.0× 原尺寸，滑移边缘呈现柔和 2.4% 纵深呼吸与轻柔亮度退让。
 */
internal fun computePageTransitionVisuals(pageOffset: Float): PageTransitionVisuals {
    val clamped = pageOffset.coerceIn(-1f, 1f)
    val absOffset = abs(clamped)
    val alpha = (1f - absOffset * absOffset * 0.22f).coerceIn(0.78f, 1f)
    val scale = (1f - absOffset * 0.024f).coerceIn(0.976f, 1f)
    val pivotX = when {
        clamped > 0.0001f -> 0.85f
        clamped < -0.0001f -> 0.15f
        else -> 0.5f
    }
    return PageTransitionVisuals(
        alpha = alpha,
        scale = scale,
        pivotFractionX = pivotX
    )
}

/**
 * 借鉴 miuix PagerGestureUtils.springAnimateToPage：
 * 在 MutatePriority.UserInput 锁定下使用物理弹簧按精确像素差滑向目标页，
 * 支持飞行途中无缝反向切换与手指随时接管。
 */
private suspend fun PagerState.springAnimateToPage(targetPage: Int) {
    if (pageCount <= 0) return
    val destination = targetPage.coerceIn(0, pageCount - 1)
    scroll(MutatePriority.UserInput) {
        val pageSpan = layoutInfo.pageSize + layoutInfo.pageSpacing
        if (pageSpan > 0) {
            val distance = (destination - currentPage - currentPageOffsetFraction) * pageSpan
            if (abs(distance) > 0.5f) {
                var consumed = 0f
                animate(
                    initialValue = 0f,
                    targetValue = distance,
                    animationSpec = PAGE_SWITCH_SPRING_SPEC
                ) { value, _ ->
                    consumed += scrollBy(value - consumed)
                }
                val residual = distance - consumed
                if (abs(residual) > 0.01f) {
                    scrollBy(residual)
                }
            }
        }
    }
    if (currentPage != destination || abs(currentPageOffsetFraction) > 0.001f) {
        scrollToPage(destination)
    }
}

/**
 * 基于已记录的各列表项精确像素高度计算当前位置到顶部的总滚动距离，
 * 避免变高 LazyColumn 使用 animateScrollToItem(0) 时因估算误差触发 ItemFoundInScroll 中断与中途停顿。
 */
internal fun computeExactScrollToTopDistancePx(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    knownItemHeights: Map<Int, Int>,
    itemSpacingPx: Int,
    fallbackItemHeightPx: Int
): Float {
    if (firstVisibleItemIndex <= 0 && firstVisibleItemScrollOffset <= 0) return 0f
    var distance = firstVisibleItemScrollOffset.coerceAtLeast(0).toFloat()
    val safeSpacing = itemSpacingPx.coerceAtLeast(0)
    val safeFallback = fallbackItemHeightPx.coerceAtLeast(1)
    for (idx in 0 until firstVisibleItemIndex.coerceAtLeast(0)) {
        distance += (knownItemHeights[idx] ?: safeFallback) + safeSpacing
    }
    return distance
}

private suspend fun LazyListState.smoothScrollToTop(knownItemHeights: Map<Int, Int>) {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    val visible = layoutInfo.visibleItemsInfo
    val fallbackHeight = visible
        .takeIf { it.isNotEmpty() }
        ?.let { list -> list.sumOf { it.size } / list.size }
        ?: 240
    val distancePx = computeExactScrollToTopDistancePx(
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
        knownItemHeights = knownItemHeights,
        itemSpacingPx = layoutInfo.mainAxisItemSpacing,
        fallbackItemHeightPx = fallbackHeight
    )
    if (distancePx <= 0f) return
    val durationMs = (300 + (distancePx / 12f).toInt()).coerceIn(320, 520)
    animateScrollBy(
        value = -distancePx,
        animationSpec = tween(
            durationMillis = durationMs,
            easing = SMOOTH_SCROLL_TOP_EASING
        )
    )
    // 极少数场景下若上方某卡片在滚离后动态增高，平滑补齐最后残余像素
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        val remainingPx = computeExactScrollToTopDistancePx(
            firstVisibleItemIndex = firstVisibleItemIndex,
            firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
            knownItemHeights = knownItemHeights,
            itemSpacingPx = layoutInfo.mainAxisItemSpacing,
            fallbackItemHeightPx = fallbackHeight
        )
        if (remainingPx > 0.5f) {
            animateScrollBy(
                value = -remainingPx,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
            )
        }
    }
}
