package io.github.mashirojkb.pickupcode.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.ui.components.loadAppleRoundedIconBitmapForWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class WidgetBrandIconCache(
    val useOriginalBrandIcons: Boolean,
    val cainiaoApp: Bitmap,
    val cainiao: Bitmap,
    val taobao: Bitmap,
    val pinduoduo: Bitmap,
    val jd: Bitmap,
    val jdOrder: Bitmap,
    val douyin: Bitmap
) {
    fun isValid(): Boolean =
        !cainiaoApp.isRecycled &&
            !cainiao.isRecycled &&
            !taobao.isRecycled &&
            !pinduoduo.isRecycled &&
            !jd.isRecycled &&
            !jdOrder.isRecycled &&
            !douyin.isRecycled
}

internal enum class WidgetDisplayMode {
    STANDARD_4X4_TWO_COL,
    PURE_TWO_COL,
    PURE_SINGLE_COL
}

internal data class ShortcutBarLayoutSpec(
    val iconSizeDp: Float,
    val horizontalPaddingDp: Float
)

/**
 * 桌面 Apple iOS 26 小组件总管 Provider（4×4 标准顶栏双列版，并统一驱动 7 款固定尺寸小组件同步刷新）：
 * - 全部 7 款组件均锁定 resizeMode="none"，免疫国产桌面非法改写尺寸；
 * - 宽度 4 列表组件（4×4 / 4×3 / 4×2）统一采用双列独立等宽卡片 + 右上角圆形 ✓ 核销按钮；
 * - 宽度 3 列表组件（3×3 / 3×2）采用单列合并卡片 + 右侧圆形 ✓ 核销按钮；
 * - 4×1 / 3×1 快捷跳转栏独立固定大图标尺寸，7 款组件数据核销实时同步。
 */
class PickupWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        widgetRefreshScope.launch {
            try {
                widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    for (appWidgetId in appWidgetIds) {
                        updateAppWidgetWithSnapshot(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = appWidgetId,
                            snapshot = snapshot,
                            pendingCount = snapshot.totalPendingCount
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        widgetRefreshScope.launch {
            try {
                widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    updateAppWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = snapshot.totalPendingCount
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleShortcutLaunchBroadcast(
        context: Context,
        type: IdentityCodeType
    ) {
        var hadFallbackToast = false
        TaobaoDeepLinkLauncher.launchIdentityCode(
            context = context,
            type = type,
            onFeedbackMessage = { msg ->
                hadFallbackToast = true
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
        if (!hadFallbackToast) {
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            widgetRefreshScope.launch {
                try {
                    notifyWidgetDataChangedSync(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_LAUNCH_CAINIAO_APP -> handleShortcutLaunchBroadcast(context, IdentityCodeType.CAINIAO_APP)
            ACTION_LAUNCH_CAINIAO -> handleShortcutLaunchBroadcast(context, IdentityCodeType.CAINIAO)
            ACTION_LAUNCH_TAOBAO -> handleShortcutLaunchBroadcast(context, IdentityCodeType.TAOBAO)
            ACTION_LAUNCH_PINDUODUO -> handleShortcutLaunchBroadcast(context, IdentityCodeType.PINDUODUO)
            ACTION_LAUNCH_JD -> handleShortcutLaunchBroadcast(context, IdentityCodeType.JD)
            ACTION_LAUNCH_JD_ORDER -> handleShortcutLaunchBroadcast(context, IdentityCodeType.JD_ORDER)
            ACTION_LAUNCH_DOUYIN -> handleShortcutLaunchBroadcast(context, IdentityCodeType.DOUYIN)

            ACTION_ITEM_CLICK -> {
                val itemId = intent.getLongExtra(EXTRA_ITEM_ID, -1L)
                val isMarkDone = intent.getBooleanExtra(EXTRA_MARK_DONE, false)
                if (isMarkDone && itemId > 0L) {
                    val app = context.applicationContext as? PickupApplication ?: return
                    val pendingResult = goAsync()
                    widgetRefreshScope.launch {
                        try {
                            app.repository.confirmPickedUpBatch(listOf(itemId))
                            notifyWidgetDataChangedSync(context)
                            PickupLiveUpdateManager.syncLiveUpdateSync(context)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    try {
                        context.startActivity(openIntent)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_LAUNCH_CAINIAO_APP = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_CAINIAO_APP"
        const val ACTION_LAUNCH_CAINIAO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_CAINIAO"
        const val ACTION_LAUNCH_TAOBAO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_TAOBAO"
        const val ACTION_LAUNCH_PINDUODUO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_PINDUODUO"
        const val ACTION_LAUNCH_JD = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_JD"
        const val ACTION_LAUNCH_JD_ORDER = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_JD_ORDER"
        const val ACTION_LAUNCH_DOUYIN = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_DOUYIN"
        const val ACTION_ITEM_CLICK = "io.github.mashirojkb.pickupcode.widget.ACTION_ITEM_CLICK"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_MARK_DONE = "extra_mark_done"

        internal val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        internal val widgetUpdateMutex = Mutex()
        private val iconCacheLock = Any()

        @Volatile
        private var cachedIcons: WidgetBrandIconCache? = null

        internal fun getCachedBrandIcons(
            context: Context,
            useOriginalBrandIcons: Boolean = false
        ): WidgetBrandIconCache {
            val existing = cachedIcons
            if (existing != null && existing.isValid() && existing.useOriginalBrandIcons == useOriginalBrandIcons) {
                return existing
            }
            return synchronized(iconCacheLock) {
                val doubleChecked = cachedIcons
                if (doubleChecked != null && doubleChecked.isValid() && doubleChecked.useOriginalBrandIcons == useOriginalBrandIcons) {
                    doubleChecked
                } else {
                    val appContext = context.applicationContext
                    WidgetBrandIconCache(
                        useOriginalBrandIcons = useOriginalBrandIcons,
                        cainiaoApp = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.CAINIAO_APP, 192, useOriginalBrandIcons),
                        cainiao = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.CAINIAO, 192, useOriginalBrandIcons),
                        taobao = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.TAOBAO, 192, useOriginalBrandIcons),
                        pinduoduo = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.PINDUODUO, 192, useOriginalBrandIcons),
                        jd = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.JD, 192, useOriginalBrandIcons),
                        jdOrder = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.JD_ORDER, 192, useOriginalBrandIcons),
                        douyin = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.DOUYIN, 192, useOriginalBrandIcons)
                    ).also { cachedIcons = it }
                }
            }
        }

        internal fun resolveShortcutBinding(
            context: Context,
            type: IdentityCodeType,
            brandIcons: WidgetBrandIconCache
        ): Pair<Bitmap, PendingIntent> = when (type) {
            IdentityCodeType.CAINIAO_APP -> brandIcons.cainiaoApp to
                createDirectPackageLaunchOrFallbackPendingIntent(
                    context = context,
                    targetPackage = TaobaoDeepLinkLauncher.CAINIAO_APP_PACKAGE,
                    fallbackBroadcastAction = ACTION_LAUNCH_CAINIAO_APP,
                    requestCode = 100
                )
            IdentityCodeType.CAINIAO -> brandIcons.cainiao to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.CAINIAO_IDENTITY_DEEPLINK,
                    fallbackUri = TaobaoDeepLinkLauncher.TAOBAO_IDENTITY_DEEPLINK,
                    targetPackage = TaobaoDeepLinkLauncher.TAOBAO_PACKAGE,
                    allowImplicitFallback = false,
                    fallbackBroadcastAction = ACTION_LAUNCH_CAINIAO,
                    requestCode = 301
                )
            IdentityCodeType.TAOBAO -> brandIcons.taobao to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.TAOBAO_IDENTITY_DEEPLINK,
                    fallbackUri = TaobaoDeepLinkLauncher.CAINIAO_IDENTITY_DEEPLINK,
                    targetPackage = TaobaoDeepLinkLauncher.TAOBAO_PACKAGE,
                    allowImplicitFallback = false,
                    fallbackBroadcastAction = ACTION_LAUNCH_TAOBAO,
                    requestCode = 302
                )
            IdentityCodeType.PINDUODUO -> brandIcons.pinduoduo to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.PINDUODUO_IDENTITY_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.PINDUODUO_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_PINDUODUO,
                    requestCode = 303
                )
            IdentityCodeType.JD -> brandIcons.jd to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.JD_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_JD,
                    requestCode = 304
                )
            IdentityCodeType.JD_ORDER -> brandIcons.jdOrder to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.JD_ORDER_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.JD_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_JD_ORDER,
                    requestCode = 306
                )
            IdentityCodeType.DOUYIN -> brandIcons.douyin to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.DOUYIN_ORDER_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.DOUYIN_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_DOUYIN,
                    requestCode = 305
                )
        }

        internal fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun updateAppWidgetWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            mode: WidgetDisplayMode = WidgetDisplayMode.STANDARD_4X4_TWO_COL
        ) {
            val views = when (mode) {
                WidgetDisplayMode.STANDARD_4X4_TWO_COL -> {
                    val brandIcons = getCachedBrandIcons(context, snapshot.useOriginalBrandIcons)
                    buildStandardWidgetRemoteViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = pendingCount,
                        brandIcons = brandIcons
                    )
                }
                WidgetDisplayMode.PURE_TWO_COL -> {
                    buildPureListWidgetRemoteViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = pendingCount,
                        isTwoColumn = true
                    )
                }
                WidgetDisplayMode.PURE_SINGLE_COL -> {
                    buildPureListWidgetRemoteViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = pendingCount,
                        isTwoColumn = false
                    )
                }
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                @Suppress("DEPRECATION")
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list_view)
            }
        }

        internal fun updateShortcutWidgetWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            isThreeCell: Boolean = false
        ) {
            val brandIcons = getCachedBrandIcons(context, snapshot.useOriginalBrandIcons)
            val views = buildShortcutWidgetRemoteViews(
                context = context,
                snapshot = snapshot,
                brandIcons = brandIcons,
                isThreeCell = isThreeCell
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildShortcutWidgetRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            brandIcons: WidgetBrandIconCache,
            isThreeCell: Boolean
        ): RemoteViews {
            val layoutRes = if (isThreeCell) {
                R.layout.widget_pickup_shortcut_bar_3x1
            } else {
                R.layout.widget_pickup_shortcut_bar
            }
            val views = RemoteViews(context.packageName, layoutRes)
            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_shortcut_empty, openAppPendingIntent)

            val orderedEnabledTypes = snapshot.enabledIdentityTypes()
            val slotPairs = listOf(
                R.id.widget_shortcut_slot_0 to R.id.widget_shortcut_icon_0,
                R.id.widget_shortcut_slot_1 to R.id.widget_shortcut_icon_1,
                R.id.widget_shortcut_slot_2 to R.id.widget_shortcut_icon_2,
                R.id.widget_shortcut_slot_3 to R.id.widget_shortcut_icon_3,
                R.id.widget_shortcut_slot_4 to R.id.widget_shortcut_icon_4,
                R.id.widget_shortcut_slot_5 to R.id.widget_shortcut_icon_5,
                R.id.widget_shortcut_slot_6 to R.id.widget_shortcut_icon_6
            )

            val layoutSpec = resolveShortcutBarLayout(
                enabledCount = orderedEnabledTypes.size,
                isThreeCell = isThreeCell
            )
            val density = context.resources.displayMetrics.density
            val hPadPx = (layoutSpec.horizontalPaddingDp * density).toInt()
            val vPadPx = (5f * density).toInt()
            views.setViewPadding(android.R.id.background, hPadPx, vPadPx, hPadPx, vPadPx)

            if (orderedEnabledTypes.isEmpty()) {
                for ((slotId, _) in slotPairs) {
                    views.setViewVisibility(slotId, View.GONE)
                }
                views.setViewVisibility(R.id.widget_shortcut_empty, View.VISIBLE)
                val emptyText = if (isThreeCell) "开启快捷入口" else "前往设置开启快捷入口"
                views.setTextViewText(R.id.widget_shortcut_empty, emptyText)
                views.setTextViewTextSize(R.id.widget_shortcut_empty, TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                return views
            }

            views.setViewVisibility(R.id.widget_shortcut_empty, View.GONE)

            for (index in slotPairs.indices) {
                val (slotId, iconId) = slotPairs[index]
                val type = orderedEnabledTypes.getOrNull(index)
                if (type == null) {
                    views.setViewVisibility(slotId, View.GONE)
                    continue
                }
                val (bitmap, pendingIntent) = resolveShortcutBinding(context, type, brandIcons)
                views.setViewVisibility(slotId, View.VISIBLE)
                views.setOnClickPendingIntent(slotId, openAppPendingIntent)
                views.setImageViewBitmap(iconId, bitmap)
                views.setOnClickPendingIntent(iconId, pendingIntent)
                views.setContentDescription(iconId, type.title)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewPadding(iconId, 0, 0, 0, 0)
                    views.setViewLayoutWidth(iconId, layoutSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(iconId, layoutSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                }
            }

            return views
        }

        private fun buildStandardWidgetRemoteViews(
            context: Context,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            brandIcons: WidgetBrandIconCache
        ): RemoteViews {
            val rows = snapshot.rows
            val views = RemoteViews(context.packageName, R.layout.widget_pickup_code)

            val orderedEnabledTypes = snapshot.enabledIdentityTypes()
            val enabledShortcutCount = orderedEnabledTypes.size

            views.setTextViewText(R.id.widget_title, boldWidgetText("取件码"))
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 17f)
            val pendingLabel = if (enabledShortcutCount >= 4) "$pendingCount 件" else "待取 $pendingCount 件"
            views.setTextViewText(R.id.widget_pending_count, boldWidgetText(pendingLabel))
            views.setTextViewTextSize(R.id.widget_pending_count, TypedValue.COMPLEX_UNIT_DIP, 12f)
            views.setViewVisibility(
                R.id.widget_pending_count,
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && enabledShortcutCount >= 4) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
            )
            views.setTextViewTextSize(R.id.widget_empty_view, TypedValue.COMPLEX_UNIT_DIP, 13f)

            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_bar, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_title_area, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_list_container, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)

            val (iconSizeDp, iconGapDp, firstGapDp) = resolveWidgetShortcutLayout(enabledShortcutCount)
            var isFirstVisibleShortcut = true

            val shortcutSlotIds = listOf(
                R.id.widget_btn_cainiao_app,
                R.id.widget_btn_cainiao,
                R.id.widget_btn_taobao,
                R.id.widget_btn_pdd,
                R.id.widget_btn_jd,
                R.id.widget_btn_jd_order,
                R.id.widget_btn_douyin
            )
            for (slotIndex in shortcutSlotIds.indices) {
                val viewId = shortcutSlotIds[slotIndex]
                val type = orderedEnabledTypes.getOrNull(slotIndex)
                if (type == null) {
                    views.setViewVisibility(viewId, View.GONE)
                    continue
                }
                val (bitmap, pendingIntent) = resolveShortcutBinding(context, type, brandIcons)
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setImageViewBitmap(viewId, bitmap)
                views.setOnClickPendingIntent(viewId, pendingIntent)
                views.setContentDescription(viewId, type.title)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewLayoutWidth(viewId, iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(viewId, iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    val marginStart = if (isFirstVisibleShortcut) firstGapDp else iconGapDp
                    views.setViewLayoutMargin(
                        viewId,
                        RemoteViews.MARGIN_START,
                        marginStart,
                        TypedValue.COMPLEX_UNIT_DIP
                    )
                }
                isFirstVisibleShortcut = false
            }

            bindWidgetListAdapter(
                context = context,
                views = views,
                appWidgetId = appWidgetId,
                rows = rows,
                isTwoColumn = true,
                clickRequestCode = 200
            )

            return views
        }

        private fun buildPureListWidgetRemoteViews(
            context: Context,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            isTwoColumn: Boolean
        ): RemoteViews {
            val rows = snapshot.rows
            val views = RemoteViews(context.packageName, R.layout.widget_pickup_code_compact)

            // 4×3 / 4×2（双列）与 3×3 / 3×2（单列）共享纯净紧凑顶栏（无跳转图标）
            views.setTextViewText(R.id.widget_title, boldWidgetText("取件码"))
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 15f)
            views.setTextViewText(R.id.widget_pending_count, boldWidgetText("$pendingCount 件待取"))
            views.setTextViewTextSize(R.id.widget_pending_count, TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            views.setTextViewTextSize(R.id.widget_empty_view, TypedValue.COMPLEX_UNIT_DIP, 12.5f)

            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_bar, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_list_container, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)

            bindWidgetListAdapter(
                context = context,
                views = views,
                appWidgetId = appWidgetId,
                rows = rows,
                isTwoColumn = isTwoColumn,
                clickRequestCode = if (isTwoColumn) 201 else 202
            )

            return views
        }

        private fun bindWidgetListAdapter(
            context: Context,
            views: RemoteViews,
            appWidgetId: Int,
            rows: List<WidgetDisplayRow>,
            isTwoColumn: Boolean,
            clickRequestCode: Int
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isTwoColumn) {
                    val pairedRows = buildTwoColumnWidgetRows(rows)
                    val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                        .setHasStableIds(true)
                        .setViewTypeCount(1)
                    for (pairRow in pairedRows) {
                        itemsBuilder.addItem(
                            pairRow.stableCollectionId,
                            buildTwoColumnWidgetItemRemoteViews(context, pairRow)
                        )
                    }
                    views.setRemoteAdapter(R.id.widget_list_view, itemsBuilder.build())
                } else {
                    val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                        .setHasStableIds(true)
                        .setViewTypeCount(WidgetRowPosition.entries.size)
                    for (row in rows) {
                        itemsBuilder.addItem(
                            row.stableCollectionId,
                            buildCompactWidgetItemRemoteViews(context, row)
                        )
                    }
                    views.setRemoteAdapter(R.id.widget_list_view, itemsBuilder.build())
                }
                views.setViewVisibility(
                    R.id.widget_list_view,
                    if (rows.isEmpty()) View.GONE else View.VISIBLE
                )
                views.setViewVisibility(
                    R.id.widget_empty_view,
                    if (rows.isEmpty()) View.VISIBLE else View.GONE
                )
            } else {
                val serviceIntent = Intent(context, PickupWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_WIDGET_TWO_COLUMN, isTwoColumn)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)
                views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)
            }

            val itemClickIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = ACTION_ITEM_CLICK
            }
            val itemClickPendingIntent = PendingIntent.getBroadcast(
                context,
                clickRequestCode,
                itemClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list_view, itemClickPendingIntent)
        }

        /**
         * 4×4 顶栏按当前启用的身份码入口数量返回自适应 (图标尺寸dp, 图标间距dp, 首图标左间距dp)
         */
        internal fun resolveWidgetShortcutLayout(enabledCount: Int): Triple<Float, Float, Float> =
            when {
                enabledCount >= 7 -> Triple(22f, 3f, 5f)
                enabledCount == 6 -> Triple(25f, 4f, 6f)
                enabledCount == 5 -> Triple(28f, 6f, 6f)
                enabledCount == 4 -> Triple(32f, 9f, 8f)
                else -> Triple(36f, 12f, 8f)
            }

        /**
         * 固定 4×1 / 3×1 快捷跳转栏图标尺寸与外边距（dp），完全不依赖国产桌面可能误报的 minWidth/maxHeight：
         * - 4×1：外边距 8dp，1~4 枚 54dp / 5 枚 52dp / 6 枚 46dp / 7 枚 40dp
         * - 3×1：外边距 7dp，1~3 枚 52dp / 4 枚 46dp / 5 枚 38dp / 6 枚 32dp / 7 枚 27dp
         */
        internal fun resolveShortcutBarLayout(
            enabledCount: Int,
            isThreeCell: Boolean = false
        ): ShortcutBarLayoutSpec {
            val count = enabledCount.coerceAtLeast(1)
            return if (isThreeCell) {
                val iconSizeDp = when {
                    count >= 7 -> 27f
                    count == 6 -> 32f
                    count == 5 -> 38f
                    count == 4 -> 46f
                    else -> 52f
                }
                ShortcutBarLayoutSpec(
                    iconSizeDp = iconSizeDp,
                    horizontalPaddingDp = 7f
                )
            } else {
                val iconSizeDp = when {
                    count >= 7 -> 40f
                    count == 6 -> 46f
                    count == 5 -> 52f
                    else -> 54f
                }
                ShortcutBarLayoutSpec(
                    iconSizeDp = iconSizeDp,
                    horizontalPaddingDp = 8f
                )
            }
        }

        private fun createDirectPackageLaunchOrFallbackPendingIntent(
            context: Context,
            targetPackage: String,
            fallbackBroadcastAction: String,
            requestCode: Int
        ): PendingIntent {
            val launchIntent = try {
                context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Exception) {
                null
            }
            if (launchIntent != null) {
                return PendingIntent.getActivity(
                    context,
                    requestCode,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            val broadcastIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = fallbackBroadcastAction
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                broadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun createDirectLaunchOrFallbackPendingIntent(
            context: Context,
            primaryUri: String,
            fallbackUri: String?,
            targetPackage: String,
            allowImplicitFallback: Boolean,
            fallbackBroadcastAction: String,
            requestCode: Int
        ): PendingIntent {
            val pm = context.packageManager
            val candidates = listOfNotNull(primaryUri, fallbackUri)
            for (uri in candidates) {
                val intent = TaobaoDeepLinkLauncher.buildDeepLinkIntent(
                    uriString = uri,
                    targetPackage = targetPackage
                )
                if (intent.resolveActivity(pm) != null) {
                    return PendingIntent.getActivity(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
            if (allowImplicitFallback) {
                val implicitIntent = TaobaoDeepLinkLauncher.buildDeepLinkIntent(
                    uriString = primaryUri,
                    targetPackage = null
                )
                if (implicitIntent.resolveActivity(pm) != null) {
                    return PendingIntent.getActivity(
                        context,
                        requestCode,
                        implicitIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }

            // 未安装目标 App 时通过广播弹出轻提示
            val broadcastIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = fallbackBroadcastAction
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                broadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * 当本地取件码数据发生变化时，异步刷新所有桌面小组件（避免在主线程阻塞 120Hz 渲染）
         */
        fun notifyWidgetDataChanged(context: Context) {
            val appContext = context.applicationContext
            widgetRefreshScope.launch {
                notifyWidgetDataChangedSync(appContext)
            }
        }

        /**
         * 在后台线程同步刷新所有桌面小组件（串行化防乱序回写，且始终以最新快照计数为准保证顶栏与列表原子一致）
         */
        fun notifyWidgetDataChangedSync(context: Context) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val standard4x4Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidgetProvider::class.java)) ?: intArrayOf()
                val pure4x3Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidget4x3Provider::class.java)) ?: intArrayOf()
                val pure4x2Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidgetCompactProvider::class.java)) ?: intArrayOf()
                val pure3x3Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidget3x3Provider::class.java)) ?: intArrayOf()
                val pure3x2Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidget3x2Provider::class.java)) ?: intArrayOf()
                val shortcut4x1Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidgetShortcutProvider::class.java)) ?: intArrayOf()
                val shortcut3x1Ids = manager.getAppWidgetIds(ComponentName(appContext, PickupWidgetShortcut3x1Provider::class.java)) ?: intArrayOf()

                val hasAnyWidget = standard4x4Ids.isNotEmpty() ||
                    pure4x3Ids.isNotEmpty() ||
                    pure4x2Ids.isNotEmpty() ||
                    pure3x3Ids.isNotEmpty() ||
                    pure3x2Ids.isNotEmpty() ||
                    shortcut4x1Ids.isNotEmpty() ||
                    shortcut3x1Ids.isNotEmpty()

                if (hasAnyWidget) {
                    runBlocking(Dispatchers.IO) {
                        widgetUpdateMutex.withLock {
                            val snapshot = loadWidgetSnapshot(appContext)
                            val count = snapshot.totalPendingCount
                            for (id in standard4x4Ids) {
                                updateAppWidgetWithSnapshot(appContext, manager, id, snapshot, count, WidgetDisplayMode.STANDARD_4X4_TWO_COL)
                            }
                            for (id in pure4x3Ids) {
                                updateAppWidgetWithSnapshot(appContext, manager, id, snapshot, count, WidgetDisplayMode.PURE_TWO_COL)
                            }
                            for (id in pure4x2Ids) {
                                updateAppWidgetWithSnapshot(appContext, manager, id, snapshot, count, WidgetDisplayMode.PURE_TWO_COL)
                            }
                            for (id in pure3x3Ids) {
                                updateAppWidgetWithSnapshot(appContext, manager, id, snapshot, count, WidgetDisplayMode.PURE_SINGLE_COL)
                            }
                            for (id in pure3x2Ids) {
                                updateAppWidgetWithSnapshot(appContext, manager, id, snapshot, count, WidgetDisplayMode.PURE_SINGLE_COL)
                            }
                            for (id in shortcut4x1Ids) {
                                updateShortcutWidgetWithSnapshot(appContext, manager, id, snapshot, isThreeCell = false)
                            }
                            for (id in shortcut3x1Ids) {
                                updateShortcutWidgetWithSnapshot(appContext, manager, id, snapshot, isThreeCell = true)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
