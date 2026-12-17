package io.github.mashirojkb.pickupcode.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * 4×2 纯净双列待取桌面小组件 Provider（保留原 ComponentName，覆盖升级无损继承）：
 * - 严格锁定 4×2（resizeMode="none"），无快捷跳转图标；
 * - 下方采用双列独立等宽卡片 + 圆形 ✓ 核销按钮。
 */
class PickupWidgetCompactProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedListWidgets(context, appWidgetManager, appWidgetIds, WidgetDisplayMode.PURE_TWO_COL)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedListWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WidgetDisplayMode.PURE_TWO_COL)
    }
}

/**
 * 4×3 纯净双列待取桌面小组件 Provider（无跳转图标，严格锁定 4×3）。
 */
class PickupWidget4x3Provider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedListWidgets(context, appWidgetManager, appWidgetIds, WidgetDisplayMode.PURE_TWO_COL)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedListWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WidgetDisplayMode.PURE_TWO_COL)
    }
}

/**
 * 3×3 纯净单列待取桌面小组件 Provider（无跳转图标，严格锁定 3×3）。
 */
class PickupWidget3x3Provider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedListWidgets(context, appWidgetManager, appWidgetIds, WidgetDisplayMode.PURE_SINGLE_COL)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedListWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WidgetDisplayMode.PURE_SINGLE_COL)
    }
}

/**
 * 3×2 纯净单列待取桌面小组件 Provider（无跳转图标，严格锁定 3×2）。
 */
class PickupWidget3x2Provider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedListWidgets(context, appWidgetManager, appWidgetIds, WidgetDisplayMode.PURE_SINGLE_COL)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedListWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WidgetDisplayMode.PURE_SINGLE_COL)
    }
}

private fun AppWidgetProvider.updateFixedListWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    mode: WidgetDisplayMode
) {
    if (appWidgetIds.isEmpty()) return
    val appContext = context.applicationContext
    val pendingResult = goAsync()
    PickupWidgetProvider.widgetRefreshScope.launch {
        try {
            PickupWidgetProvider.widgetUpdateMutex.withLock {
                val snapshot = loadWidgetSnapshot(appContext)
                for (appWidgetId in appWidgetIds) {
                    PickupWidgetProvider.updateAppWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = snapshot.totalPendingCount,
                        mode = mode
                    )
                }
            }
        } finally {
            pendingResult.finish()
        }
    }
}
