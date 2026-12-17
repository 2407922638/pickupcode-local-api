package io.github.mashirojkb.pickupcode

import android.content.Intent
import android.content.pm.PackageManager
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.AppTab
import io.github.mashirojkb.pickupcode.ui.components.BrandCornerBadge
import io.github.mashirojkb.pickupcode.ui.components.CONTROL_POP_SPRING
import io.github.mashirojkb.pickupcode.ui.components.CONTROL_SETTLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.DOCK_TRAVEL_SPRING
import io.github.mashirojkb.pickupcode.ui.components.DockPhysicsController
import io.github.mashirojkb.pickupcode.ui.components.FADE_THROUGH_OUTGOING_RATIO
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.PhysicsSpring
import io.github.mashirojkb.pickupcode.ui.components.ROW_PRESS_SPRING
import io.github.mashirojkb.pickupcode.ui.components.ReorderItemInterval
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.ui.components.clampReorderDragOffset
import io.github.mashirojkb.pickupcode.ui.components.computeCheckmarkStrokeFraction
import io.github.mashirojkb.pickupcode.ui.components.computeRollingDigitDirection
import io.github.mashirojkb.pickupcode.ui.components.resolveBrandCornerBadge
import io.github.mashirojkb.pickupcode.util.AppIconCategory
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.PickupShareHelper
import io.github.mashirojkb.pickupcode.util.buildIconAliasSwitchPlan
import io.github.mashirojkb.pickupcode.util.filterAppIcons
import io.github.mashirojkb.pickupcode.util.groupAppIconsByCategory
import io.github.mashirojkb.pickupcode.util.pickNextRandomAppIconStyle
import io.github.mashirojkb.pickupcode.util.resolveAppIconStyleFromStates
import io.github.mashirojkb.pickupcode.util.shouldRotateDailyAppIcon
import io.github.mashirojkb.pickupcode.ui.components.computeLensRectPx
import io.github.mashirojkb.pickupcode.ui.components.computeLiquidSwitchThumbGeometry
import io.github.mashirojkb.pickupcode.ui.components.computeReorderNeighborTargetOffsets
import io.github.mashirojkb.pickupcode.ui.components.computeReorderSettleTarget
import io.github.mashirojkb.pickupcode.ui.components.computeSegmentedIndicatorGeometry
import io.github.mashirojkb.pickupcode.ui.components.computeStationElasticTransform
import io.github.mashirojkb.pickupcode.ui.components.computeWobbleTarget
import io.github.mashirojkb.pickupcode.ui.components.folmeSpringSpec
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.components.rubberBandDragOffset
import io.github.mashirojkb.pickupcode.ui.home.DIALOG_ENTER_SCALE_SPRING
import io.github.mashirojkb.pickupcode.ui.home.DIALOG_EXIT_SCALE_SPRING
import io.github.mashirojkb.pickupcode.ui.home.DIALOG_GLASS_FADE_IN_EASING
import io.github.mashirojkb.pickupcode.ui.home.DIALOG_GLASS_FADE_OUT_EASING
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHostState
import io.github.mashirojkb.pickupcode.ui.home.filterPickedUpHistoryItems
import io.github.mashirojkb.pickupcode.ui.home.hasOriginalSmsMessage
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import io.github.mashirojkb.pickupcode.widget.WidgetRowPosition
import io.github.mashirojkb.pickupcode.widget.WidgetSnapshot
import io.github.mashirojkb.pickupcode.widget.buildGroupedWidgetRows
import io.github.mashirojkb.pickupcode.widget.buildTwoColumnWidgetRows
import io.github.mashirojkb.pickupcode.widget.resolveCompactWidgetCodeFontSizeDp
import io.github.mashirojkb.pickupcode.widget.resolveStandardWidgetCodeFontSizeDp
import io.github.mashirojkb.pickupcode.widget.resolveWidgetStationColorBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentityCodeConfigTest {

    @Test
    fun `maintains exact seven-entry identity code ordering and corner badge mapping`() {
        assertEquals(
            listOf(
                IdentityCodeType.CAINIAO_APP,
                IdentityCodeType.CAINIAO,
                IdentityCodeType.TAOBAO,
                IdentityCodeType.PINDUODUO,
                IdentityCodeType.JD,
                IdentityCodeType.JD_ORDER,
                IdentityCodeType.DOUYIN
            ),
            IdentityCodeType.entries
        )
        assertEquals("菜鸟APP", IdentityCodeType.CAINIAO_APP.title)
        assertEquals("菜鸟身份码", IdentityCodeType.CAINIAO.title)
        assertEquals("淘宝身份码", IdentityCodeType.TAOBAO.title)
        assertEquals("拼多多取件码", IdentityCodeType.PINDUODUO.title)
        assertEquals("京东身份码", IdentityCodeType.JD.title)
        assertEquals("京东订单", IdentityCodeType.JD_ORDER.title)
        assertEquals("抖音订单", IdentityCodeType.DOUYIN.title)
        assertEquals("com.cainiao.wireless", TaobaoDeepLinkLauncher.CAINIAO_APP_PACKAGE)

        // 方案 A 极简角标区分与「共用原图标」开关校验
        assertEquals(BrandCornerBadge.NONE, resolveBrandCornerBadge(IdentityCodeType.CAINIAO_APP, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.QR_CODE, resolveBrandCornerBadge(IdentityCodeType.CAINIAO, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.QR_CODE, resolveBrandCornerBadge(IdentityCodeType.JD, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.ORDER_LIST, resolveBrandCornerBadge(IdentityCodeType.JD_ORDER, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.NONE, resolveBrandCornerBadge(IdentityCodeType.TAOBAO, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.NONE, resolveBrandCornerBadge(IdentityCodeType.PINDUODUO, useOriginalBrandIcons = false))
        assertEquals(BrandCornerBadge.NONE, resolveBrandCornerBadge(IdentityCodeType.DOUYIN, useOriginalBrandIcons = false))
        for (type in IdentityCodeType.entries) {
            assertEquals(BrandCornerBadge.NONE, resolveBrandCornerBadge(type, useOriginalBrandIcons = true))
        }
    }

    @Test
    fun `enables default identity shortcuts and disables cainiao identity and jd order by default`() {
        val defaults = AppSettings()
        assertTrue(defaults.showCainiaoAppIdentityBanner)
        assertFalse(defaults.showCainiaoIdentityBanner)
        assertTrue(defaults.showTaobaoIdentityBanner)
        assertTrue(defaults.showPinduoduoIdentityBanner)
        assertTrue(defaults.showJdIdentityBanner)
        assertFalse(defaults.showJdOrderIdentityBanner)
        assertTrue(defaults.showDouyinIdentityBanner)
        assertFalse(defaults.useOriginalBrandIcons)

        val widgetDefaults = WidgetSnapshot(totalPendingCount = 0, rows = emptyList())
        assertTrue(widgetDefaults.showCainiaoApp)
        assertFalse(widgetDefaults.showCainiao)
        assertTrue(widgetDefaults.showTaobao)
        assertTrue(widgetDefaults.showPinduoduo)
        assertTrue(widgetDefaults.showJd)
        assertFalse(widgetDefaults.showJdOrder)
        assertTrue(widgetDefaults.showDouyin)
        assertFalse(widgetDefaults.useOriginalBrandIcons)
    }

    @Test
    fun `exposes exact JD and Douyin deeplinks and packages`() {
        assertEquals("com.jingdong.app.mall", TaobaoDeepLinkLauncher.JD_PACKAGE)
        assertEquals(
            "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D",
            TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK
        )
        assertEquals(
            "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D",
            TaobaoDeepLinkLauncher.JD_ORDER_DEEPLINK
        )
        assertTrue(TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK.startsWith("openapp.jdmobile://virtual?"))
        assertTrue(TaobaoDeepLinkLauncher.JD_ORDER_DEEPLINK.startsWith("openapp.jdmobile://virtual?"))
        assertEquals("com.ss.android.ugc.aweme", TaobaoDeepLinkLauncher.DOUYIN_PACKAGE)
        assertEquals("snssdk1128://ecom_order_list", TaobaoDeepLinkLauncher.DOUYIN_ORDER_DEEPLINK)
    }

    @Test
    fun `adapts desktop widget shortcut icon sizes and spacing by enabled count`() {
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(1))
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(2))
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(3))
        assertEquals(Triple(32f, 9f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(4))
        assertEquals(Triple(28f, 6f, 6f), PickupWidgetProvider.resolveWidgetShortcutLayout(5))
        assertEquals(Triple(25f, 4f, 6f), PickupWidgetProvider.resolveWidgetShortcutLayout(6))
        assertEquals(Triple(22f, 3f, 5f), PickupWidgetProvider.resolveWidgetShortcutLayout(7))
    }

    @Test
    fun `includes clear-top flag on deeplink intents so warm background apps route to target screen`() {
        val flags = TaobaoDeepLinkLauncher.DEEPLINK_INTENT_FLAGS
        assertTrue(flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertTrue(flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
        assertEquals(0, flags and Intent.FLAG_ACTIVITY_SINGLE_TOP)
        assertEquals(0, flags and Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    @Test
    fun `parses and normalizes home section layout ordering`() {
        val defaultOrder = io.github.mashirojkb.pickupcode.data.local.HomeSectionType.DEFAULT_ORDER
        assertEquals(
            listOf(
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.IDENTITY_CODES,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES
            ),
            defaultOrder
        )
        assertEquals(
            listOf(
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.IDENTITY_CODES
            ),
            io.github.mashirojkb.pickupcode.data.local.HomeSectionType.parseOrder("history_packages,pickup_list,identity_codes")
        )
        // 残缺或重复键自动补齐且去重
        assertEquals(
            listOf(
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.IDENTITY_CODES,
                io.github.mashirojkb.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES
            ),
            io.github.mashirojkb.pickupcode.data.local.HomeSectionType.parseOrder("pickup_list,pickup_list,unknown")
        )
    }

    @Test
    fun `merges same-station widget rows and closes truncated groups cleanly`() {
        fun item(id: Long, station: Int, code: String) = PickupItemEntity(
            id = id,
            code = code,
            stationNumber = station,
            rawMessage = "test-$code"
        )

        val groups = listOf(
            "① 1号快递房" to listOf(item(1L, 1, "1-1-1001")),
            "② 2号快递房" to listOf(item(2L, 2, "2-1-1001"), item(3L, 2, "2-1-1002")),
            "③ 3号快递房" to listOf(item(4L, 3, "3-1-1001"), item(5L, 3, "3-1-1002"), item(6L, 3, "3-1-1003"))
        )

        val fullRows = buildGroupedWidgetRows(groups, maxRows = 100)
        assertEquals(6, fullRows.size)
        assertEquals(
            listOf(
                WidgetRowPosition.SINGLE,
                WidgetRowPosition.GROUP_TOP,
                WidgetRowPosition.GROUP_BOTTOM,
                WidgetRowPosition.GROUP_TOP,
                WidgetRowPosition.GROUP_MIDDLE,
                WidgetRowPosition.GROUP_BOTTOM
            ),
            fullRows.map { it.position }
        )
        assertEquals(listOf(1, 2, 2, 3, 3, 3), fullRows.map { it.groupCount })
        assertEquals(listOf(1, 2, 2, 3, 3, 3), fullRows.map { it.colorBucket })
        // 快递房色板桶与主界面 stationAccentColor 8 组映射一致（0待分类 + 1..7循环）
        assertEquals(0, resolveWidgetStationColorBucket(0))
        assertEquals(1, resolveWidgetStationColorBucket(1))
        assertEquals(7, resolveWidgetStationColorBucket(7))
        assertEquals(1, resolveWidgetStationColorBucket(8))
        assertEquals(6, resolveWidgetStationColorBucket(6))
        assertEquals(6, resolveWidgetStationColorBucket(13))
        // 同一条记录在分组位置变化时（如 GROUP_TOP -> SINGLE）拥有不同 collectionId，避免桌面视图复用错乱
        val singleAgain = buildGroupedWidgetRows(
            listOf("② 2号快递房" to listOf(item(2L, 2, "2-1-1001")))
        ).single()
        assertNotEquals(fullRows[1].stableCollectionId, singleAgain.stableCollectionId)

        // 命中 maxRows=4 截断时，3号快递房仅能放 1 条，应自动收敛为 SINGLE 封口
        val truncated4 = buildGroupedWidgetRows(groups, maxRows = 4)
        assertEquals(4, truncated4.size)
        assertEquals(WidgetRowPosition.SINGLE, truncated4[3].position)
        assertEquals(3, truncated4[3].groupCount)

        // 命中 maxRows=5 截断时，3号快递房能放 2 条，应自动收敛为 GROUP_TOP + GROUP_BOTTOM 封口
        val truncated5 = buildGroupedWidgetRows(groups, maxRows = 5)
        assertEquals(5, truncated5.size)
        assertEquals(WidgetRowPosition.GROUP_TOP, truncated5[3].position)
        assertEquals(WidgetRowPosition.GROUP_BOTTOM, truncated5[4].position)
    }

    @Test
    fun `validates v3 floating liquid glass dock springs, velocity-wobble, and raised lens geometry`() {
        assertEquals(listOf(AppTab.HOME, AppTab.SETTINGS), AppTab.entries)

        // 1. 速度拉伸（正）与刹车挤压（负）物理方向正确
        assertEquals(0f, computeWobbleTarget(velocity = 0f, acceleration = 0f), 0.0001f)
        val fastStretch = computeWobbleTarget(velocity = 4.0f, acceleration = 5.0f)
        assertTrue(fastStretch > 0.10f)
        val brakeSquash = computeWobbleTarget(velocity = 0.2f, acceleration = -40.0f)
        assertTrue(brakeSquash < -0.05f)

        // 2. 水滴透镜抬起时四周向外膨胀且果冻形变保持 1.4x 纵向反变形
        val restRect = computeLensRectPx(
            position = 0f,
            stretch = 0f,
            lift = 0f,
            tabWidthPx = 300f,
            innerHeightPx = 150f,
            maxLensOffsetPx = 500f,
            lensGrowthPx = 24f
        )
        assertEquals(300f, restRect.width, 0.01f)
        assertEquals(150f, restRect.height, 0.01f)

        val liftedStretched = computeLensRectPx(
            position = 0.5f,
            stretch = 0.15f,
            lift = 1f,
            tabWidthPx = 300f,
            innerHeightPx = 150f,
            maxLensOffsetPx = 500f,
            lensGrowthPx = 24f
        )
        // 抬起后基准宽 348 * 1.15 > 348，基准高 198 * (1 - 0.15*1.25) < 198，且上下严格对称居中于 innerHeightPx / 2
        assertTrue(liftedStretched.width > 348f)
        assertTrue(liftedStretched.height < 198f)
        assertEquals(75f, (liftedStretched.top + liftedStretched.bottom) * 0.5f, 0.01f)
        assertEquals(400f, (liftedStretched.left + liftedStretched.right) * 0.5f, 0.01f)

        // 3. 锚点解析时间弹簧在 60Hz 与 120Hz 任意帧长下轨迹完全一致，且长按松手具备同步柔和回弹缓冲
        val spring120 = PhysicsSpring(0f)
        val spring60 = PhysicsSpring(0f)
        spring120.springTo(1f, DOCK_TRAVEL_SPRING)
        spring60.springTo(1f, DOCK_TRAVEL_SPRING)
        repeat(24) { spring120.step(1f / 120f) }
        repeat(12) { spring60.step(1f / 60f) }
        assertEquals(spring120.value, spring60.value, 0.0005f)
        assertEquals(spring120.velocity, spring60.velocity, 0.005f)

        val spring = PhysicsSpring(0f)
        spring.springTo(1f, DOCK_TRAVEL_SPRING)
        var maxOvershoot = 0f
        repeat(180) {
            spring.step(1f / 120f)
            if (spring.value > 1f) {
                maxOvershoot = maxOf(maxOvershoot, spring.value - 1f)
            }
        }
        assertEquals(1f, spring.value, 0.005f)
        assertTrue(maxOvershoot < 0.025f)

        val longPressController = DockPhysicsController(0f)
        longPressController.onPointerDown(0f, androidx.compose.ui.geometry.Offset(50f, 50f))
        repeat(90) { longPressController.step(1f / 120f) }
        assertTrue(longPressController.lift.value >= 0.98f)
        assertTrue(longPressController.swell.value >= 0.98f)
        longPressController.onPointerRelease(0f)
        // 长按松手瞬间 lift 与 swell 立即同步进入回弹（目标均为 0）
        assertEquals(0f, longPressController.lift.target, 0.001f)
        assertEquals(0f, longPressController.swell.target, 0.001f)
        var minLiftDuringRebound = 1f
        repeat(180) {
            longPressController.step(1f / 120f)
            minLiftDuringRebound = minOf(minLiftDuringRebound, longPressController.lift.value)
        }
        // 具备柔和弹性落位缓冲（略低于 0 但无剧烈弹跳），最终收敛回 0
        assertTrue(minLiftDuringRebound < 0f && minLiftDuringRebound > -0.08f)
        assertEquals(0f, longPressController.lift.value, 0.01f)
        assertEquals(0f, longPressController.swell.value, 0.01f)

        val controller = DockPhysicsController(0f)
        controller.onPointerDown(1f, androidx.compose.ui.geometry.Offset(50f, 50f))
        controller.step(1f / 120f)
        controller.onPointerRelease(1f)
        // 刚松手时尚未升至 0.975 且未到站，lift 目标仍维持 1.0
        assertEquals(1f, controller.lift.target, 0.001f)
        repeat(240) { controller.step(1f / 120f) }
        // 抵达目标后自动触发回落，最终稳定在 (lens=1, lift=0)
        assertEquals(1f, controller.lens.value, 0.01f)
        assertEquals(0f, controller.lift.value, 0.01f)

        // 4. 越界拖拽橡皮筋阻尼单调收敛且不越过上限
        val limit = 18f
        val small = rubberBandDragOffset(10f, limit)
        val huge = rubberBandDragOffset(500f, limit)
        assertTrue(small > 0f && small < huge && huge < limit)
        assertEquals(-small, rubberBandDragOffset(-10f, limit), 0.0001f)
        assertEquals(0f, rubberBandDragOffset(0f, limit), 0.0001f)
    }

    @Test
    fun `validates Folme elastic station accordion spring spec and overshoot transforms`() {
        // 1. Folme 弹簧参数推导精确（stiffness = (2π / response)^2）
        val expandSpec = folmeSpringSpec(damping = 0.66f, response = 0.42f)
        assertEquals(0.66f, expandSpec.dampingRatio, 0.0001f)
        assertTrue(expandSpec.stiffness in 220f..228f)

        // 2. 静止展开（progress = 1）与静止收起（progress = 0）均为标准恒等变换
        val restExpanded = computeStationElasticTransform(1f)
        assertEquals(1f, restExpanded.heightFraction, 0.0001f)
        assertEquals(1f, restExpanded.contentScaleX, 0.0001f)
        assertEquals(1f, restExpanded.contentScaleY, 0.0001f)
        assertEquals(0f, restExpanded.contentOffsetDp, 0.0001f)
        assertEquals(1f, restExpanded.contentAlpha, 0.0001f)
        assertEquals(1f, restExpanded.cardSquishScaleY, 0.0001f)

        val restCollapsed = computeStationElasticTransform(0f)
        assertEquals(0f, restCollapsed.heightFraction, 0.0001f)
        assertEquals(0f, restCollapsed.contentAlpha, 0.0001f)
        assertEquals(1f, restCollapsed.cardSquishScaleY, 0.0001f)

        // 3. 展开过冲（progress = 1.06）触发高度拉长与内容同步微伸，杜绝底边空洞
        val overshoot = computeStationElasticTransform(1.06f)
        assertTrue(overshoot.heightFraction > 1.05f)
        assertTrue(overshoot.contentScaleY > 1.02f)
        assertTrue(overshoot.contentScaleX < 1f)
        assertEquals(1f, overshoot.cardSquishScaleY, 0.0001f)

        // 4. 收起落地负缓冲（progress = -0.04）保持高度 >= 0 同时触发整卡柔性微压回弹
        val squish = computeStationElasticTransform(-0.04f)
        assertEquals(0f, squish.heightFraction, 0.0001f)
        assertTrue(squish.cardSquishScaleY < 0.97f && squish.cardSquishScaleY > 0.90f)
        assertTrue(squish.cardSquishScaleX > 1.005f)
    }

    @Test
    fun `supports name arrival time and manual pickup code sorting modes`() {
        val items = listOf(
            PickupItemEntity(id = 1L, code = "A11-1-2", stationNumber = 1, rawMessage = "", createdAt = 1_000L),
            PickupItemEntity(id = 2L, code = "A2-1-5", stationNumber = 1, rawMessage = "", createdAt = 3_000L),
            PickupItemEntity(id = 3L, code = "B1-1-1", stationNumber = 1, rawMessage = "", createdAt = 2_000L),
            PickupItemEntity(id = 4L, code = "2-1-1", stationNumber = 1, rawMessage = "", createdAt = 4_000L)
        )

        // 1. 名称（A~Z）+ 数字大小自然排序
        assertEquals(
            listOf("2-1-1", "A2-1-5", "A11-1-2", "B1-1-1"),
            PickupItemEntity.sortItems(items, PickupSortMode.NAME_ASC).map { it.code }
        )

        // 2. 到站时间（按收到短信时间从新到旧）
        assertEquals(
            listOf(4L, 2L, 3L, 1L),
            PickupItemEntity.sortItems(items, PickupSortMode.ARRIVAL_TIME).map { it.id }
        )

        // 3. 排序模式仅保留「名称（A~Z）」与「到站时间」，历史遗留 manual 键值安全回退至 NAME_ASC
        assertEquals(listOf(PickupSortMode.NAME_ASC, PickupSortMode.ARRIVAL_TIME), PickupSortMode.entries)
        assertEquals(PickupSortMode.NAME_ASC, PickupSortMode.fromKey("unknown"))
        assertEquals(PickupSortMode.NAME_ASC, PickupSortMode.fromKey("manual"))
        assertEquals(PickupSortMode.ARRIVAL_TIME, PickupSortMode.fromKey("arrival_time"))
    }

    @Test
    fun `computes smooth reorder neighbor displacements settle targets and rubber band bounds`() {
        // 模拟 3 张不等高卡片（间距 10px）：0:[0..100], 1:[110..230], 2:[240..340]
        val intervals = listOf(
            ReorderItemInterval(start = 0f, size = 100f),
            ReorderItemInterval(start = 110f, size = 120f),
            ReorderItemInterval(start = 240f, size = 100f)
        )
        val spacing = 10f

        // 1. 第 0 项向下拖过第 1 项中线（center=170）：第 1 项平滑上移 -(100+10)=-110，松手落槽下标=1、偏移=230-100=130
        val downNeighbors = computeReorderNeighborTargetOffsets(intervals, draggingIndex = 0, draggingOffset = 100f, spacingPx = spacing)
        assertEquals(-110f, downNeighbors[1], 0.001f)
        assertEquals(0f, downNeighbors[2], 0.001f)
        val (downIdx, downSettle) = computeReorderSettleTarget(intervals, draggingIndex = 0, draggingOffset = 100f)
        assertEquals(1, downIdx)
        assertEquals(130f, downSettle, 0.001f)

        // 2. 第 2 项向上拖过第 1 项中线（center=170）：第 1 项平滑下移 +(100+10)=+110，松手落槽下标=1、偏移=110-240=-130
        val upNeighbors = computeReorderNeighborTargetOffsets(intervals, draggingIndex = 2, draggingOffset = -90f, spacingPx = spacing)
        assertEquals(0f, upNeighbors[0], 0.001f)
        assertEquals(110f, upNeighbors[1], 0.001f)
        val (upIdx, upSettle) = computeReorderSettleTarget(intervals, draggingIndex = 2, draggingOffset = -90f)
        assertEquals(1, upIdx)
        assertEquals(-130f, upSettle, 0.001f)

        // 3. 越界橡皮筋阻尼：范围内 1:1 跟手，越过首尾边界收敛在 overdragLimit 内绝不拖出外框裁切
        assertEquals(50f, clampReorderDragOffset(50f, minOffset = 0f, maxOffset = 200f, overdragLimitPx = 18f), 0.001f)
        val mildOverTop = clampReorderDragOffset(-30f, minOffset = 0f, maxOffset = 200f, overdragLimitPx = 18f)
        val extremeOverTop = clampReorderDragOffset(-500f, minOffset = 0f, maxOffset = 200f, overdragLimitPx = 18f)
        val extremeOverBottom = clampReorderDragOffset(800f, minOffset = 0f, maxOffset = 200f, overdragLimitPx = 18f)
        assertTrue(mildOverTop < 0f && mildOverTop > -18f)
        assertTrue(extremeOverTop <= mildOverTop && extremeOverTop >= -18f)
        assertTrue(extremeOverBottom > 200f && extremeOverBottom <= 218f)
    }

    @Test
    fun `computes exact scroll to top distance across variable height cards`() {
        // 模拟设置页变高卡片：0=180px, 1=340px, 2=780px, 3=1920px，间距 48px
        val known = mapOf(0 to 180, 1 to 340, 2 to 780, 3 to 1920)
        assertEquals(
            0f,
            computeExactScrollToTopDistancePx(0, 0, known, itemSpacingPx = 48, fallbackItemHeightPx = 500),
            0.001f
        )
        // 当前位于第 4 项且偏移 250px：精确距离 = (180+48) + (340+48) + (780+48) + (1920+48) + 250 = 3662
        assertEquals(
            3662f,
            computeExactScrollToTopDistancePx(4, 250, known, itemSpacingPx = 48, fallbackItemHeightPx = 500),
            0.001f
        )
        // 未记录高度项按 fallback 兜底
        assertEquals(
            180f + 48f + 500f + 48f + 100f,
            computeExactScrollToTopDistancePx(2, 100, mapOf(0 to 180), itemSpacingPx = 48, fallbackItemHeightPx = 500),
            0.001f
        )
    }

    @Test
    fun `validates LiquidSegmentedControl and LiquidSwitch geometry stay within bounds`() {
        // 1. 3 段滑动选择器：总宽 308px，间距 4px -> 单段 100px，索引 0/1/2 偏移精确为 0/104/208
        val (w0, x0) = computeSegmentedIndicatorGeometry(308f, itemCount = 3, selectedIndex = 0f, gapPx = 4f)
        val (w1, x1) = computeSegmentedIndicatorGeometry(308f, itemCount = 3, selectedIndex = 1f, gapPx = 4f)
        val (w2, x2) = computeSegmentedIndicatorGeometry(308f, itemCount = 3, selectedIndex = 2f, gapPx = 4f)
        assertEquals(100f, w0, 0.001f)
        assertEquals(0f, x0, 0.001f)
        assertEquals(104f, x1, 0.001f)
        assertEquals(208f, x2, 0.001f)
        assertEquals(308f, x2 + w2, 0.001f)

        // 2. 液态开关：50x30dp（150x90px @3x），内边距 9px，静止与按压拉伸态均绝不越出轨道边界
        val offRest = computeLiquidSwitchThumbGeometry(150f, 90f, 9f, progress = 0f, pressStretchFraction = 0f)
        val offPressed = computeLiquidSwitchThumbGeometry(150f, 90f, 9f, progress = 0f, pressStretchFraction = 1f)
        val onPressed = computeLiquidSwitchThumbGeometry(150f, 90f, 9f, progress = 1f, pressStretchFraction = 1f)
        assertEquals(9f, offRest.thumbLeftPx, 0.001f)
        assertEquals(72f, offRest.thumbWidthPx, 0.001f)
        assertTrue(offPressed.thumbWidthPx > offRest.thumbWidthPx)
        assertEquals(9f, offPressed.thumbLeftPx, 0.001f)
        assertEquals(141f, onPressed.thumbLeftPx + onPressed.thumbWidthPx, 0.001f)
    }

    @Test
    fun `validates page transition visuals and bidirectional dock pager sync`() {
        // 1. 切页物理弹簧必须保持临界阻尼（零过冲撞边停顿）
        assertEquals(1.0f, PAGE_SWITCH_SPRING_SPEC.dampingRatio, 0.0001f)
        assertTrue(PAGE_SWITCH_SPRING_SPEC.stiffness >= 300f)

        // 2. 静止页 100% 不透明与原尺寸，边缘呈对称微景深呼吸且锚点朝向两页接缝
        val rest = computePageTransitionVisuals(0f)
        assertEquals(1f, rest.alpha, 0.0001f)
        assertEquals(1f, rest.scale, 0.0001f)
        assertEquals(0.5f, rest.pivotFractionX, 0.0001f)

        val leftHalf = computePageTransitionVisuals(0.5f)
        val rightHalf = computePageTransitionVisuals(-0.5f)
        assertEquals(leftHalf.alpha, rightHalf.alpha, 0.0001f)
        assertEquals(leftHalf.scale, rightHalf.scale, 0.0001f)
        assertTrue(leftHalf.alpha in 0.90f..0.98f)
        assertTrue(leftHalf.scale in 0.98f..0.995f)
        assertEquals(0.85f, leftHalf.pivotFractionX, 0.0001f)
        assertEquals(0.15f, rightHalf.pivotFractionX, 0.0001f)

        val clampedEdge = computePageTransitionVisuals(3.5f)
        assertEquals(0.78f, clampedEdge.alpha, 0.0001f)
        assertEquals(0.976f, clampedEdge.scale, 0.0001f)

        // 3. 底栏点击切换至另一标签时触发液滴抬起并飞向目标位，同目标重复调用不触发多余回弹
        val dock = DockPhysicsController(initialPosition = 0f)
        dock.onExternalTabChanged(1f)
        assertTrue(dock.dropping)
        assertEquals(1f, dock.lens.target, 0.001f)
        assertEquals(1f, dock.lift.target, 0.001f)

        dock.dropping = false
        dock.lift.jumpTo(0f)
        dock.onExternalTabChanged(1f)
        assertEquals(0f, dock.lift.target, 0.001f)
        assertFalse(dock.dropping)
    }

    @Test
    fun `validates history search filter and dialog motion specs`() {
        val rules = listOf(
            StationRule(stationNumber = 2, displayName = "2号", keywords = listOf("2号房")),
            StationRule(stationNumber = 6, displayName = "6号极兔", keywords = listOf("6号房"))
        )
        val history = listOf(
            PickupItemEntity(id = 1L, code = "38-6-4013", stationNumber = 2, productName = "草莓果冻", rawMessage = "", isPickedUp = true),
            PickupItemEntity(id = 2L, code = "102-1-5122", stationNumber = 6, productName = "皇帝柑", rawMessage = "", isPickedUp = true),
            PickupItemEntity(id = 3L, code = "AB-9024", stationNumber = 0, productName = "手机壳", rawMessage = "", isPickedUp = true)
        )
        // 1. 历史包裹/未取快递搜索支持：空词全返、原码、去横杠紧凑码、商品备注、快递房名称、大小写不敏感
        assertEquals(3, filterPickedUpHistoryItems(history, "  ", rules).size)
        assertEquals(listOf(1L), filterPickedUpHistoryItems(history, "38-6", rules).map { it.id })
        assertEquals(listOf(1L), filterPickedUpHistoryItems(history, "3864013", rules).map { it.id })
        assertEquals(listOf(2L), filterPickedUpHistoryItems(history, "皇帝柑", rules).map { it.id })
        assertEquals(listOf(3L), filterPickedUpHistoryItems(history, "ab9024", rules).map { it.id })
        assertEquals(listOf(2L), filterPickedUpHistoryItems(history, "极兔", rules).map { it.id })
        assertTrue(filterPickedUpHistoryItems(history, "不存在的词", rules).isEmpty())

        // 2. 弹窗三通道 HyperOS 物理弹簧与对称 easeOutSine 曲线边界校验
        assertTrue(DIALOG_ENTER_SCALE_SPRING.dampingRatio in 0.78f..0.90f)
        assertTrue(DIALOG_EXIT_SCALE_SPRING.dampingRatio >= 0.95f)
        assertEquals(0f, DIALOG_GLASS_FADE_IN_EASING.transform(0f), 0.0001f)
        assertEquals(1f, DIALOG_GLASS_FADE_IN_EASING.transform(1f), 0.0001f)
        assertEquals(0f, DIALOG_GLASS_FADE_OUT_EASING.transform(0f), 0.0001f)
        assertEquals(1f, DIALOG_GLASS_FADE_OUT_EASING.transform(1f), 0.0001f)
    }

    @Test
    fun `validates custom identity code ordering, widget sync, overlay stacking, and capsule motion`() {
        // 1. 身份码/取件码自定义顺序解析、缺项自动补齐与序列化往返一致
        val customOrder = listOf(
            IdentityCodeType.DOUYIN,
            IdentityCodeType.TAOBAO,
            IdentityCodeType.CAINIAO_APP,
            IdentityCodeType.JD_ORDER,
            IdentityCodeType.JD,
            IdentityCodeType.PINDUODUO,
            IdentityCodeType.CAINIAO
        )
        val serialized = SettingsDataStore.serializeIdentityCodeOrder(customOrder)
        assertEquals(customOrder, SettingsDataStore.parseIdentityCodeOrder(serialized))

        // 部分顺序自动补齐剩余入口
        val partialParsed = SettingsDataStore.parseIdentityCodeOrder("DOUYIN,TAOBAO,INVALID_KEY")
        assertEquals(IdentityCodeType.DOUYIN, partialParsed[0])
        assertEquals(IdentityCodeType.TAOBAO, partialParsed[1])
        assertEquals(IdentityCodeType.entries.size, partialParsed.size)

        // AppSettings 与 WidgetSnapshot 启用列表均严格按自定义顺序输出
        val customSettings = AppSettings(
            showCainiaoAppIdentityBanner = true,
            showCainiaoIdentityBanner = false,
            showTaobaoIdentityBanner = true,
            showPinduoduoIdentityBanner = false,
            showJdIdentityBanner = true,
            showDouyinIdentityBanner = true,
            identityCodeOrder = customOrder
        )
        assertEquals(
            listOf(
                IdentityCodeType.DOUYIN,
                IdentityCodeType.TAOBAO,
                IdentityCodeType.CAINIAO_APP,
                IdentityCodeType.JD
            ),
            customSettings.enabledIdentityTypes()
        )
        val snapshot = WidgetSnapshot(
            totalPendingCount = 2,
            rows = emptyList(),
            showCainiaoApp = true,
            showCainiao = false,
            showTaobao = true,
            showPinduoduo = false,
            showJd = true,
            showDouyin = true,
            identityCodeOrder = customOrder
        )
        assertEquals(customSettings.enabledIdentityTypes(), snapshot.enabledIdentityTypes())

        // 2. 同窗口弹窗覆盖层支持嵌套递增 zIndex、景深进度聚合与干净卸载
        val host = DialogOverlayHostState()
        val id1 = host.register { }
        val id2 = host.register { }
        assertEquals(2, host.entries.size)
        assertTrue(host.entries[1].zIndex > host.entries[0].zIndex)
        host.updateDepth(id1, 0.8f)
        host.updateDepth(id2, 0.4f)
        assertEquals(0.8f, host.maxDepthProgress, 0.001f)
        host.unregister(id2)
        assertEquals(listOf(id1), host.entries.map { it.id })
        assertEquals(0.8f, host.maxDepthProgress, 0.001f)
        host.unregister(id1)
        assertTrue(host.entries.isEmpty())
        assertEquals(0f, host.maxDepthProgress, 0.001f)

        // 3. 全局统一 MaterialFadeThrough 顺序淡换（35% 退场 / 65% 进场，禁用 SizeTransform 杜绝重叠越界）
        assertEquals(0.35f, FADE_THROUGH_OUTGOING_RATIO, 0.0001f)
        val transform = materialFadeThrough(durationMillis = 240)
        assertEquals(null, transform.sizeTransform)
    }

    @Test
    fun `validates compact widget adaptive code font sizes and remark toggle`() {
        // 1. 4×4 与 4×2/3×2 长取件码自适应字号阶梯（均满足可读性要求）
        assertEquals(18f, resolveStandardWidgetCodeFontSizeDp("J6-3-7038"), 0.001f)
        assertEquals(16.5f, resolveStandardWidgetCodeFontSizeDp("102-12-5122"), 0.001f)
        assertEquals(15f, resolveStandardWidgetCodeFontSizeDp("1024-123-51228"), 0.001f)

        assertEquals(16f, resolveCompactWidgetCodeFontSizeDp("J6-3-7038"), 0.001f)
        assertEquals(14.5f, resolveCompactWidgetCodeFontSizeDp("102-12-5122"), 0.001f)
        assertEquals(13f, resolveCompactWidgetCodeFontSizeDp("1024-123-51228"), 0.001f)

        // 2. 显示与操作默认全部开启，且小组件隐藏备注开关生效并触发不同 stableCollectionId
        val defaults = AppSettings()
        assertTrue(defaults.enableStationCollapse)
        assertTrue(defaults.enableStationMarkAll)
        assertTrue(defaults.showWidgetProductRemark)

        val sampleItem = PickupItemEntity(
            id = 88L,
            code = "J6-3-7038",
            stationNumber = 1,
            productName = "钢化膜",
            rawMessage = "sample"
        )
        val withRemark = buildGroupedWidgetRows(
            listOf("1号京东" to listOf(sampleItem)),
            showProductRemark = true
        ).single()
        val withoutRemark = buildGroupedWidgetRows(
            listOf("1号京东" to listOf(sampleItem)),
            showProductRemark = false
        ).single()
        assertEquals("钢化膜", withRemark.productName)
        assertEquals("", withoutRemark.productName)
        assertNotEquals(withRemark.stableCollectionId, withoutRemark.stableCollectionId)
    }

    @Test
    fun `validates fixed 4x1 and 3x1 shortcut bar icon sizes and two-column widget pairing`() {
        // 1. 固定 4×1 快捷栏（外边距 8dp）：54/52/46/40dp 饱满大图标阶梯
        assertEquals(54f, PickupWidgetProvider.resolveShortcutBarLayout(1, isThreeCell = false).iconSizeDp, 0.001f)
        assertEquals(54f, PickupWidgetProvider.resolveShortcutBarLayout(4, isThreeCell = false).iconSizeDp, 0.001f)
        assertEquals(52f, PickupWidgetProvider.resolveShortcutBarLayout(5, isThreeCell = false).iconSizeDp, 0.001f)
        assertEquals(46f, PickupWidgetProvider.resolveShortcutBarLayout(6, isThreeCell = false).iconSizeDp, 0.001f)
        assertEquals(40f, PickupWidgetProvider.resolveShortcutBarLayout(7, isThreeCell = false).iconSizeDp, 0.001f)
        assertEquals(8f, PickupWidgetProvider.resolveShortcutBarLayout(5, isThreeCell = false).horizontalPaddingDp, 0.001f)

        // 2. 固定 3×1 快捷栏（外边距 7dp）：52/46/38/32/27dp 独立大图标阶梯，且总宽严守 3 格净宽
        assertEquals(52f, PickupWidgetProvider.resolveShortcutBarLayout(1, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(52f, PickupWidgetProvider.resolveShortcutBarLayout(3, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(46f, PickupWidgetProvider.resolveShortcutBarLayout(4, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(38f, PickupWidgetProvider.resolveShortcutBarLayout(5, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(32f, PickupWidgetProvider.resolveShortcutBarLayout(6, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(27f, PickupWidgetProvider.resolveShortcutBarLayout(7, isThreeCell = true).iconSizeDp, 0.001f)
        assertEquals(7f, PickupWidgetProvider.resolveShortcutBarLayout(4, isThreeCell = true).horizontalPaddingDp, 0.001f)
        for (count in 1..7) {
            val spec3x1 = PickupWidgetProvider.resolveShortcutBarLayout(count, isThreeCell = true)
            assertTrue(spec3x1.iconSizeDp * count <= 216f - spec3x1.horizontalPaddingDp * 2f)
            val spec4x1 = PickupWidgetProvider.resolveShortcutBarLayout(count, isThreeCell = false)
            assertTrue(spec4x1.iconSizeDp * count <= 296f - spec4x1.horizontalPaddingDp * 2f)
        }

        // 3. 宽度 4 双列独立卡片配对：奇数条末行右槽置空，stableCollectionId 互异且确定
        val rows = buildGroupedWidgetRows(
            groupedStations = listOf(
                "1号京东" to listOf(
                    PickupItemEntity(id = 1L, code = "J4-1-3108", stationNumber = 1, productName = "冰糖橙", rawMessage = "sample1"),
                    PickupItemEntity(id = 2L, code = "J6-3-7038", stationNumber = 1, productName = "钢化膜", rawMessage = "sample2")
                ),
                "3号" to listOf(
                    PickupItemEntity(id = 3L, code = "12-1-3011", stationNumber = 3, productName = "消毒液", rawMessage = "sample3")
                )
            )
        )
        val paired = buildTwoColumnWidgetRows(rows)
        assertEquals(2, paired.size)
        assertEquals("J4-1-3108", paired[0].left.code)
        assertEquals("J6-3-7038", paired[0].right?.code)
        assertEquals("12-1-3011", paired[1].left.code)
        assertEquals(null, paired[1].right)
        assertNotEquals(paired[0].stableCollectionId, paired[1].stableCollectionId)

        // 4. 无商品备注时的光学垂直居中补偿：有备注为 0dp，无备注双列 2dp / 单列 1.5dp
        assertEquals(0f, io.github.mashirojkb.pickupcode.widget.resolveWidgetCodeOpticalTopPaddingDp(hasRemark = true, isTwoColumn = true), 0.001f)
        assertEquals(0f, io.github.mashirojkb.pickupcode.widget.resolveWidgetCodeOpticalTopPaddingDp(hasRemark = true, isTwoColumn = false), 0.001f)
        assertEquals(2f, io.github.mashirojkb.pickupcode.widget.resolveWidgetCodeOpticalTopPaddingDp(hasRemark = false, isTwoColumn = true), 0.001f)
        assertEquals(1.5f, io.github.mashirojkb.pickupcode.widget.resolveWidgetCodeOpticalTopPaddingDp(hasRemark = false, isTwoColumn = false), 0.001f)
    }

    @Test
    fun `validates Apple checkbox stroke progress clamping and light-dark share image palettes`() {
        // 1. 笔触绘钩进度严格收敛在 0..1，勾选/开关弹簧阻尼合法，滚动计数器方向判定准确
        assertEquals(0f, computeCheckmarkStrokeFraction(-0.2f), 0.0001f)
        assertEquals(0.65f, computeCheckmarkStrokeFraction(0.65f), 0.0001f)
        assertEquals(1f, computeCheckmarkStrokeFraction(1.4f), 0.0001f)
        assertTrue(CONTROL_POP_SPRING.dampingRatio in 0.50f..0.70f)
        assertTrue(CONTROL_SETTLE_SPRING.dampingRatio in 0.75f..0.95f)
        assertTrue(ROW_PRESS_SPRING.dampingRatio in 0.70f..0.90f)
        assertEquals(1, computeRollingDigitDirection(previousCount = 3, currentCount = 4))
        assertEquals(-1, computeRollingDigitDirection(previousCount = 4, currentCount = 3))
        assertEquals(0, computeRollingDigitDirection(previousCount = 4, currentCount = 4))

        // 纯正 Apple iOS 开关（51×31dp @3x -> 153×93px, pad=6px）静止正圆与克制拉伸严守轨道边界
        val cupertinoOff = computeLiquidSwitchThumbGeometry(153f, 93f, 6f, progress = 0f, pressStretchFraction = 0f)
        val cupertinoOnStretch = computeLiquidSwitchThumbGeometry(153f, 93f, 6f, progress = 1f, pressStretchFraction = 0.72f)
        assertEquals(cupertinoOff.thumbHeightPx, cupertinoOff.thumbWidthPx, 0.001f)
        assertEquals(6f, cupertinoOff.thumbLeftPx, 0.001f)
        assertTrue(cupertinoOnStretch.thumbWidthPx > cupertinoOff.thumbWidthPx)
        assertEquals(147f, cupertinoOnStretch.thumbLeftPx + cupertinoOnStretch.thumbWidthPx, 0.001f)

        // 2. 分享长图浅色与深色色板严格对齐主界面 Theme.kt / LiquidGlass.kt
        val light = PickupShareHelper.resolveSharePalette(isDark = false)
        assertEquals(0xFFF2F2F7.toInt(), light.backgroundColor)
        assertEquals(0xFFFFFFFF.toInt(), light.cardFillColor)
        assertEquals(0xFF1C1C1E.toInt(), light.codeColor)
        assertEquals(0xFFF2F2F7.toInt(), light.countPillBgColor)

        val dark = PickupShareHelper.resolveSharePalette(isDark = true)
        assertEquals(0xFF000000.toInt(), dark.backgroundColor)
        assertEquals(0xFF1C1C1E.toInt(), dark.cardFillColor)
        assertEquals(0xFFFFFFFF.toInt(), dark.codeColor)
        assertEquals(0xFF2C2C2E.toInt(), dark.countPillBgColor)

        // 3. 手动录入取件码与旧版手动占位文案均不展示原始短信，真实短信及剪贴板粘贴短信正常展示
        val manualBlank = PickupItemEntity(
            id = 1L,
            code = "1-2-3045",
            stationNumber = 1,
            rawMessage = "",
            source = PickupItemEntity.SOURCE_MANUAL,
            senderOrPackage = "user"
        )
        val manualLegacy = manualBlank.copy(
            rawMessage = "【手动录入】取件码 1-2-3045，地点：1号京东"
        )
        val pastedSms = PickupItemEntity(
            id = 2L,
            code = "1-2-3045",
            stationNumber = 1,
            rawMessage = "【菜鸟驿站】凭1-2-3045到1号房取件",
            source = PickupItemEntity.SOURCE_MANUAL,
            senderOrPackage = "clipboard"
        )
        val realSms = pastedSms.copy(source = PickupItemEntity.SOURCE_SMS, senderOrPackage = "10690000")
        assertFalse(hasOriginalSmsMessage(manualBlank))
        assertFalse(hasOriginalSmsMessage(manualLegacy))
        assertTrue(hasOriginalSmsMessage(pastedSms))
        assertTrue(hasOriginalSmsMessage(realSms))

        // 4. 用户手动清空过的商品备注（isCustomRemark=true, productName=""）在短信重扫合并时不被回填
        val clearedByUser = realSms.copy(productName = "", isCustomRemark = true)
        val mergedCleared = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.mergeExistingRecordWithParsed(
            existing = clearedByUser,
            parsedStationNumber = 1,
            parsedStationRawName = "1号房",
            parsedProductName = "钢化膜",
            parsedRawMessage = realSms.rawMessage
        )
        assertEquals("", mergedCleared.productName)
        assertTrue(mergedCleared.isCustomRemark)

        // 未手动编辑过的空备注仍可由短信解析补全
        val neverEditedBlank = realSms.copy(productName = "", isCustomRemark = false)
        val mergedAutoFill = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.mergeExistingRecordWithParsed(
            existing = neverEditedBlank,
            parsedStationNumber = 1,
            parsedStationRawName = "1号房",
            parsedProductName = "钢化膜",
            parsedRawMessage = realSms.rawMessage
        )
        assertEquals("钢化膜", mergedAutoFill.productName)

        // 5. 截图二次识别可覆盖先前自动识别出的错误备注（isCustomRemark=false），但绝不覆盖用户手动编辑过的备注（isCustomRemark=true）
        val autoWrongRemark = realSms.copy(productName = "还剩8天0小时自动确认", isCustomRemark = false)
        val overwrittenByScreenshot = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.mergeExistingRecordWithParsed(
            existing = autoWrongRemark,
            parsedStationNumber = 7,
            parsedStationRawName = "7号房",
            parsedProductName = "示例品牌/泰式进口酸辣汤面",
            parsedRawMessage = realSms.rawMessage,
            allowOverwriteAutoRemark = true
        )
        assertEquals("示例品牌/泰式进口酸辣汤面", overwrittenByScreenshot.productName)

        val manualRemark = realSms.copy(productName = "自定义备注", isCustomRemark = true)
        val preservedManual = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.mergeExistingRecordWithParsed(
            existing = manualRemark,
            parsedStationNumber = 7,
            parsedStationRawName = "7号房",
            parsedProductName = "示例品牌/泰式进口酸辣汤面",
            parsedRawMessage = realSms.rawMessage,
            allowOverwriteAutoRemark = true
        )
        assertEquals("自定义备注", preservedManual.productName)
    }

    @Test
    fun `validates 63 artist app icons categories, search filtering, alias resolution, and switch plan`() {
        // 1. 63 款图标完整归属 6 大艺术流派，无重复 alias，原研哉默认归属平面与工业首位、蒙德里安归属几何与错视首位
        assertEquals(63, AppIconStyle.entries.size)
        assertEquals(63, AppIconStyle.entries.map { it.aliasClassName }.toSet().size)
        assertEquals(6, AppIconCategory.entries.size)
        assertEquals(
            mapOf(
                AppIconCategory.GRAPHIC_INDUSTRIAL to 15,
                AppIconCategory.GEOMETRIC_OP to 16,
                AppIconCategory.POP_STREET to 10,
                AppIconCategory.COLOR_SURREAL to 12,
                AppIconCategory.ARCHITECTURE to 5,
                AppIconCategory.EASTERN_CLASSIC to 5
            ),
            AppIconCategory.entries.associateWith { it.styles().size }
        )
        assertEquals(AppIconStyle.HARA, AppIconCategory.GRAPHIC_INDUSTRIAL.styles().first())
        assertTrue(AppIconStyle.HARA.isDefault)
        assertFalse(AppIconStyle.MONDRIAN.isDefault)
        assertEquals(AppIconStyle.MONDRIAN, AppIconCategory.GEOMETRIC_OP.styles().first())

        // 2. 流派筛选、关键词搜索与分组排序校验
        assertEquals(63, filterAppIcons(selectedCategory = null, query = "").size)
        assertEquals(5, filterAppIcons(selectedCategory = AppIconCategory.EASTERN_CLASSIC, query = "").size)
        assertEquals(listOf(AppIconStyle.VANGOGH), filterAppIcons(selectedCategory = null, query = "梵高"))
        assertEquals(listOf(AppIconStyle.KLEIN), filterAppIcons(selectedCategory = AppIconCategory.COLOR_SURREAL, query = "克莱因"))
        val grouped = groupAppIconsByCategory(AppIconStyle.entries)
        assertEquals(AppIconCategory.entries, grouped.map { it.first })
        assertEquals(63, grouped.sumOf { it.second.size })

        // 3. 首次安装全部 DEFAULT 状态默认解析为原研哉（HARA）
        val initialDefault = AppIconStyle.entries.associateWith { PackageManager.COMPONENT_ENABLED_STATE_DEFAULT }
        assertEquals(AppIconStyle.HARA, resolveAppIconStyleFromStates(initialDefault))

        // 4. 切换至任意艺术家（如蒙德里安、梵高）后准确解析
        val mondrianActive = AppIconStyle.entries.associateWith {
            if (it == AppIconStyle.MONDRIAN) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        assertEquals(AppIconStyle.MONDRIAN, resolveAppIconStyleFromStates(mondrianActive))

        val vanGoghActive = AppIconStyle.entries.associateWith {
            if (it == AppIconStyle.VANGOGH) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        assertEquals(AppIconStyle.VANGOGH, resolveAppIconStyleFromStates(vanGoghActive))

        // 5. 切换计划严格保证「先 ENABLE 目标，再 DISABLE 其余 62 项」防止桌面图标真空消失
        val toMondrian = buildIconAliasSwitchPlan(AppIconStyle.MONDRIAN)
        assertEquals(63, toMondrian.size)
        assertEquals(AppIconStyle.MONDRIAN to PackageManager.COMPONENT_ENABLED_STATE_ENABLED, toMondrian.first())
        assertTrue(toMondrian.drop(1).all { it.first != AppIconStyle.MONDRIAN && it.second == PackageManager.COMPONENT_ENABLED_STATE_DISABLED })

        val toHara = buildIconAliasSwitchPlan(AppIconStyle.HARA)
        assertEquals(63, toHara.size)
        assertEquals(AppIconStyle.HARA to PackageManager.COMPONENT_ENABLED_STATE_ENABLED, toHara.first())
        assertTrue(toHara.drop(1).all { it.first != AppIconStyle.HARA && it.second == PackageManager.COMPONENT_ENABLED_STATE_DISABLED })

        // 6. 每日随机轮换判定与抽选去重校验
        assertFalse(shouldRotateDailyAppIcon(enabled = false, lastRotateDate = "2026-12-14", todayDate = "2026-12-15"))
        assertFalse(shouldRotateDailyAppIcon(enabled = true, lastRotateDate = "2026-12-15", todayDate = "2026-12-15"))
        assertTrue(shouldRotateDailyAppIcon(enabled = true, lastRotateDate = "2026-12-14", todayDate = "2026-12-15"))
        assertTrue(shouldRotateDailyAppIcon(enabled = true, lastRotateDate = "", todayDate = "2026-12-15"))

        val seeded = kotlin.random.Random(42)
        repeat(30) {
            val next = pickNextRandomAppIconStyle(AppIconStyle.HARA, seeded)
            assertNotEquals(AppIconStyle.HARA, next)
        }
    }
}
