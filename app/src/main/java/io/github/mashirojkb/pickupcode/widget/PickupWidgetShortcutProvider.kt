package io.github.mashirojkb.pickupcode.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * 4×1 固定大图标快捷跳转桌面小组件 Provider（严格锁定 4×1，resizeMode="none"）。
 */
class PickupWidgetShortcutProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedShortcutWidgets(context, appWidgetManager, appWidgetIds, isThreeCell = false)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedShortcutWidgets(context, appWidgetManager, intArrayOf(appWidgetId), isThreeCell = false)
    }
}

/**
 * 3×1 固定大图标快捷跳转桌面小组件 Provider（严格锁定 3×1，resizeMode="none"）。
 */
class PickupWidgetShortcut3x1Provider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateFixedShortcutWidgets(context, appWidgetManager, appWidgetIds, isThreeCell = true)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateFixedShortcutWidgets(context, appWidgetManager, intArrayOf(appWidgetId), isThreeCell = true)
    }
}

private fun AppWidgetProvider.updateFixedShortcutWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    isThreeCell: Boolean
) {
    if (appWidgetIds.isEmpty()) return
    val appContext = context.applicationContext
    val pendingResult = goAsync()
    PickupWidgetProvider.widgetRefreshScope.launch {
        try {
            PickupWidgetProvider.widgetUpdateMutex.withLock {
                val snapshot = loadWidgetSnapshot(appContext)
                for (appWidgetId in appWidgetIds) {
                    PickupWidgetProvider.updateShortcutWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        isThreeCell = isThreeCell
                    )
                }
            }
        } finally {
            pendingResult.finish()
        }
    }
}
