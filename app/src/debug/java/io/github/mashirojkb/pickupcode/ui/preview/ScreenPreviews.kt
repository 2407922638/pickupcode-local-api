package io.github.mashirojkb.pickupcode.ui.preview

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.ui.home.HomeScreen
import io.github.mashirojkb.pickupcode.ui.home.RawMessageDetailDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingPermissionDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingStep
import io.github.mashirojkb.pickupcode.ui.settings.AppIconPickerScreen
import io.github.mashirojkb.pickupcode.ui.settings.SettingsScreen
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdrop
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeTheme
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.RomRestrictedGuide

/**
 * 仅在 Debug 构建中编译的 Android Studio Compose 实时预览合集（不会打包进 Release APK）。
 * 在 Android Studio 中打开本文件后，点击右上角「Split」或「Design」即可实时预览浅色 / 深色界面。
 */
private object PreviewFixtures {
    private const val BASE_TIME = 1_733_900_000_000L

    val settings: AppSettings = AppSettings(
        stationCountPrompted = true,
        notificationAccessPrompted = true,
        stationRules = SettingsDataStore.defaultStationRules(3)
    )

    val items: List<PickupItemEntity> = listOf(
        PickupItemEntity(
            id = 1L,
            code = "J2-3-4126",
            stationNumber = 1,
            stationRawName = "1号京东",
            productName = "钢化膜",
            isCustomRemark = true,
            rawMessage = "【京东快递】您的包裹已到达1号京东快递房，凭取件码 J2-3-4126 取件。",
            source = PickupItemEntity.SOURCE_SMS,
            createdAt = BASE_TIME
        ),
        PickupItemEntity(
            id = 2L,
            code = "J6-3-7038",
            stationNumber = 1,
            stationRawName = "1号京东",
            productName = "",
            rawMessage = "【京东快递】您的包裹已到达1号京东快递房，凭取件码 J6-3-7038 取件。",
            source = PickupItemEntity.SOURCE_SMS,
            createdAt = BASE_TIME - 300_000L
        ),
        PickupItemEntity(
            id = 3L,
            code = "30-3-6024",
            stationNumber = 2,
            stationRawName = "2号房",
            productName = "降噪耳机",
            rawMessage = "【多多代收点】包裹已到2号房，取货码30-3-6024。\n\n【通知】拼多多物流通知\n您购买的【降噪耳机】已到站，取件码 30-3-6024",
            source = PickupItemEntity.SOURCE_SMS,
            createdAt = BASE_TIME - 900_000L
        ),
        PickupItemEntity(
            id = 4L,
            code = "38-6-4013",
            stationNumber = 2,
            stationRawName = "2号房",
            productName = "擦拭布",
            isCustomRemark = true,
            rawMessage = "【菜鸟驿站】包裹已到2号房，请凭取件码 38-6-4013 领取。",
            source = PickupItemEntity.SOURCE_NOTIFICATION,
            createdAt = BASE_TIME - 1_800_000L
        ),
        PickupItemEntity(
            id = 5L,
            code = "6-2-7041",
            stationNumber = 3,
            stationRawName = "3号房",
            productName = "消毒液",
            isCustomRemark = true,
            rawMessage = "【菜鸟驿站】包裹已到3号快递房，取件码 6-2-7041。",
            source = PickupItemEntity.SOURCE_SMS,
            createdAt = BASE_TIME - 3_600_000L
        ),
        PickupItemEntity(
            id = 6L,
            code = "12-1-3011",
            stationNumber = 3,
            stationRawName = "3号房",
            productName = "笔记本",
            rawMessage = "【中通快递】包裹已到3号房，取件码 12-1-3011。",
            source = PickupItemEntity.SOURCE_SMS,
            isPickedUp = true,
            pickedUpAt = BASE_TIME - 7_200_000L,
            createdAt = BASE_TIME - 14_400_000L
        )
    )

    val romGuide: RomRestrictedGuide = RomRestrictedGuide(
        romName = "HyperOS / MIUI",
        stepTwoText = "点击页面右上角「⋮」并选择「允许受限设置」"
    )
}

@Composable
private fun PreviewHomeContent(
    items: List<PickupItemEntity> = PreviewFixtures.items,
    selectedIds: Set<Long> = emptySet(),
    hasSmsPermission: Boolean = true
) {
    val settings = PreviewFixtures.settings
    PickupCodeTheme {
        LiquidGlassBackdrop {
            HomeScreen(
                items = items,
                stationRules = settings.stationRules,
                pickupSortMode = settings.pickupSortMode,
                enableStationCollapse = settings.enableStationCollapse,
                enableStationMarkAll = settings.enableStationMarkAll,
                homeSectionOrder = settings.homeSectionOrder,
                isDataReady = true,
                selectedItemIds = selectedIds,
                isShareSelectionMode = false,
                shareSelectedIds = emptySet(),
                showCainiaoAppIdentityBanner = settings.showCainiaoAppIdentityBanner,
                showCainiaoIdentityBanner = settings.showCainiaoIdentityBanner,
                showTaobaoIdentityBanner = settings.showTaobaoIdentityBanner,
                showPinduoduoIdentityBanner = settings.showPinduoduoIdentityBanner,
                showJdIdentityBanner = settings.showJdIdentityBanner,
                showJdOrderIdentityBanner = settings.showJdOrderIdentityBanner,
                showDouyinIdentityBanner = settings.showDouyinIdentityBanner,
                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                identityCodeOrder = settings.identityCodeOrder,
                isTabActive = true,
                hasSmsPermission = hasSmsPermission,
                onEnterShareMode = {},
                onConfirmShare = {},
                onExitShareMode = {},
                onToggleSelectAllForShare = {},
                onToggleSelectAllForPickup = {},
                onClearPickupSelection = {},
                onToggleShareItem = {},
                onRequestSmsPermission = {},
                onQuickAddClick = {},
                onQuickAddToStation = {},
                onToggleSelectItem = {},
                onLongPressItem = {},
                onClickMoreActions = {},
                onClickProductRemark = {},
                onMarkStationAllPickedUp = { _, _ -> },
                onOpenHistoryPackages = {},
                onFeedbackMessage = {}
            )
        }
    }
}

@Composable
private fun PreviewSettingsContent(
    hasSmsPermission: Boolean = true,
    hasNotificationAccess: Boolean = true
) {
    PickupCodeTheme {
        LiquidGlassBackdrop {
            SettingsScreen(
                settings = PreviewFixtures.settings,
                hasSmsPermission = hasSmsPermission,
                hasNotificationAccess = hasNotificationAccess,
                onRequestSmsPermission = {},
                onRequestNotificationAccess = {},
                onToggleCainiaoAppBanner = {},
                onToggleCainiaoBanner = {},
                onToggleTaobaoBanner = {},
                onTogglePinduoduoBanner = {},
                onToggleJdBanner = {},
                onToggleJdOrderBanner = {},
                onToggleDouyinBanner = {},
                onSelectPickupSortMode = {},
                onToggleStationCollapse = {},
                onToggleStationMarkAll = {},
                onToggleWidgetProductRemark = {},
                onToggleUseOriginalBrandIcons = {},
                onReorderIdentityCodes = {},
                onReorderHomeSections = {},
                onAddStation = { _, _, _ -> },
                onDeleteStation = {},
                onReorderStations = {},
                onAddStationKeyword = { _, _ -> },
                onRemoveStationKeyword = { _, _ -> },
                onUpdateStationRuleInfo = { _, _, _, _, _ -> },
                onResetStationRules = {},
                onAddExcludedCodeToken = {},
                onRemoveExcludedCodeToken = {},
                onExportStationRules = {},
                onImportStationRules = {},
                onFeedbackMessage = {}
            )
        }
    }
}

@Preview(
    name = "首页 · 浅色",
    group = "主页面",
    showSystemUi = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun HomeScreenLightPreview() {
    PreviewHomeContent()
}

@Preview(
    name = "首页 · 深色",
    group = "主页面",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun HomeScreenDarkPreview() {
    PreviewHomeContent()
}

@Preview(
    name = "首页 · 勾选态",
    group = "主页面",
    showSystemUi = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun HomeScreenSelectionPreview() {
    PreviewHomeContent(selectedIds = setOf(1L, 3L))
}

@Preview(
    name = "首页 · 空状态",
    group = "主页面",
    showSystemUi = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun HomeScreenEmptyPreview() {
    PreviewHomeContent(items = emptyList())
}

@Preview(
    name = "设置页 · 浅色（已授权）",
    group = "设置页",
    showSystemUi = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun SettingsScreenLightPreview() {
    PreviewSettingsContent(hasSmsPermission = true, hasNotificationAccess = true)
}

@Preview(
    name = "设置页 · 深色（未授权卡片）",
    group = "设置页",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun SettingsScreenDarkUnauthPreview() {
    PreviewSettingsContent(hasSmsPermission = false, hasNotificationAccess = false)
}

@Preview(
    name = "二级页 · 应用图标画廊（浅色）",
    group = "设置页",
    showSystemUi = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun AppIconPickerLightPreview() {
    PickupCodeTheme {
        AppIconPickerScreen(
            activeStyle = AppIconStyle.HARA,
            onApplyStyle = {},
            onBack = {}
        )
    }
}

@Preview(
    name = "二级页 · 应用图标画廊（深色）",
    group = "设置页",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun AppIconPickerDarkPreview() {
    PickupCodeTheme {
        AppIconPickerScreen(
            activeStyle = AppIconStyle.VANGOGH,
            onApplyStyle = {},
            onBack = {}
        )
    }
}

@Preview(
    name = "弹窗 · 通知读取权限引导",
    group = "核心弹窗",
    showBackground = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun OnboardingNotificationDialogPreview() {
    PickupCodeTheme {
        LiquidGlassBackdrop {
            SmsOnboardingPermissionDialog(
                step = SmsOnboardingStep.NOTIFICATION_ACCESS,
                visibleSteps = listOf(
                    SmsOnboardingStep.SMS_PERMISSION,
                    SmsOnboardingStep.NOTIFICATION_ACCESS
                ),
                romGuide = PreviewFixtures.romGuide,
                returnedWithoutLift = false,
                hasTriedDirectSmsAfterReturn = false,
                justUnlockedRestricted = false,
                justGrantedSms = true,
                isSmsPermanentlyDenied = false,
                returnedFromNotifWithoutGrant = false,
                onDismiss = {},
                onSelectStep = {},
                onOpenAppInfo = {},
                onRequestSmsPermission = {},
                onOpenNotificationAccessSettings = {}
            )
        }
    }
}

@Preview(
    name = "弹窗 · 取件码详情编辑（双源合并）",
    group = "核心弹窗",
    showBackground = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
private fun RawMessageDetailDialogPreview() {
    PickupCodeTheme {
        LiquidGlassBackdrop {
            RawMessageDetailDialog(
                item = PreviewFixtures.items[2],
                stationRules = PreviewFixtures.settings.stationRules,
                onDismiss = {},
                onSaveChanges = { _, _, _, _, _, _ -> },
                onCopyCode = {},
                onDelete = {}
            )
        }
    }
}
