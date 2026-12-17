package io.github.mashirojkb.pickupcode.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

data class LiveUpdateSummary(
    val totalCount: Int,
    val distinctStationCount: Int,
    val chipText: String,
    val title: String,
    val body: String
)

data class LiveUpdateRomStatus(
    val romName: String,
    val isNativeIslandSupported: Boolean,
    val useIslandTerminology: Boolean,
    val badgeText: String,
    val footerMessage: String,
    val showSystemPromoSettingsButton: Boolean
)

/**
 * Android 16 (API 36) 标准 Live Updates（实况通知 / 上岛）与低版本置顶常驻通知管理器：
 * - 严格纯本地事件驱动，零联网、零后台常驻进程；
 * - Android 16+ 通过 POST_PROMOTED_NOTIFICATIONS + setShortCriticalText + EXTRA_REQUEST_PROMOTED_ONGOING 触发原生上岛；
 * - Android 10–15 或未对第三方开放标准 Live Updates 的定制 ROM 自动降级为静音置顶常驻通知；
 * - 胶囊统一展示「N件待取」，展开卡片极简汇总「X个快递房 · Y个待取」（单快递房或全在同一快递房时仅展示「Y个待取」），点击进 App，不置核销按钮防误触。
 */
object PickupLiveUpdateManager {

    const val CHANNEL_ID = "pickup_live_update_v2"
    const val CHANNEL_ID_NO_LOCKSCREEN = "pickup_live_update_no_lockscreen_v2"
    private const val LEGACY_CHANNEL_ID = "pickup_live_update_v1"
    const val NOTIFICATION_ID = 3601

    const val ACTION_ALARM_START = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_ALARM_START"
    const val ACTION_ALARM_END = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_ALARM_END"
    const val ACTION_DISMISS_WINDOW = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_DISMISS_WINDOW"

    const val ALWAYS_DISMISSED_KEY = "ALWAYS_DISMISSED"

    private const val EXTRA_REQUEST_PROMOTED_ONGOING_KEY = "android.requestPromotedOngoing"
    private const val ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS_COMPAT =
        "android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"

    private const val REQ_CODE_OPEN_APP = 3610
    private const val REQ_CODE_DISMISS_WINDOW = 3611
    private const val REQ_CODE_ALARM_START = 3612
    private const val REQ_CODE_ALARM_END = 3613

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureNotificationChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val publicChannel = NotificationChannel(
                CHANNEL_ID,
                "待取快递提醒（锁屏常驻）",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "用于灵动岛 / 实况通知及锁屏常驻提醒，静音更新不打扰"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(publicChannel)
        }
        if (nm.getNotificationChannel(CHANNEL_ID_NO_LOCKSCREEN) == null) {
            val hiddenLockscreenChannel = NotificationChannel(
                CHANNEL_ID_NO_LOCKSCREEN,
                "待取快递提醒（仅解锁显示）",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "用于灵动岛 / 实况通知，锁屏界面隐藏不显示"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            nm.createNotificationChannel(hiddenLockscreenChannel)
        }
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    /**
     * 动态控制是否在系统「最近任务（多任务卡片）」中隐藏本应用（参考 GKD / FlClash 方案，无需额外权限）
     */
    fun applyExcludeFromRecents(context: Context, exclude: Boolean) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        runCatching {
            am.appTasks.forEach { task ->
                task.setExcludeFromRecents(exclude)
            }
        }
    }

    fun isLiveUpdateActive(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            nm.activeNotifications.any { it.id == NOTIFICATION_ID }
        }.getOrDefault(false)
    }

    fun isLiveUpdatePromoted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            val active = nm.activeNotifications.firstOrNull { it.id == NOTIFICATION_ID }?.notification
                ?: return@runCatching false
            (active.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
        }.getOrDefault(false)
    }

    /**
     * 检测当前手机系统 / ROM 与 Android 16 标准实况上岛的实际支持状态，明确告知用户当前系统是否支持第三方上岛
     */
    fun detectLiveUpdateRomStatus(
        canPostPromotedNotifications: Boolean,
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
        sdkInt: Int = Build.VERSION.SDK_INT
    ): LiveUpdateRomStatus {
        val sig = "$manufacturer $brand".lowercase(Locale.ROOT)
        val romName = when {
            "vivo" in sig || "iqoo" in sig -> "vivo OriginOS"
            "xiaomi" in sig || "redmi" in sig || "poco" in sig -> if (sdkInt >= 34) "小米澎湃 OS" else "MIUI"
            "oneplus" in sig -> "一加 ColorOS / OxygenOS"
            "realme" in sig -> "真我 Realme UI"
            "oppo" in sig -> "OPPO ColorOS"
            "honor" in sig -> "荣耀 MagicOS"
            "huawei" in sig -> "华为 HarmonyOS"
            "samsung" in sig -> "三星 One UI"
            "meizu" in sig -> "魅族 Flyme"
            "nothing" in sig -> "Nothing OS"
            "google" in sig -> "原生 Android"
            else -> "Android"
        }

        val romLabel = if (romName.firstOrNull()?.code in 'A'.code..'z'.code) " $romName " else romName

        if (sdkInt < 36) {
            return LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = false,
                badgeText = "需安卓 16",
                footerMessage = "当前${romLabel}系统低于 Android 16，暂不支持第三方灵动岛，将使用常驻通知提醒。",
                showSystemPromoSettingsButton = false
            )
        }

        if (canPostPromotedNotifications) {
            return LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = true,
                useIslandTerminology = true,
                badgeText = "已支持",
                footerMessage = "当前${romLabel}系统已支持灵动岛，状态栏仅显示待取件数，点开可查看取件码。",
                showSystemPromoSettingsButton = false
            )
        }

        val isKnownWhitelistRestrictedRom = "vivo" in sig || "iqoo" in sig ||
            "honor" in sig || "huawei" in sig || "meizu" in sig
        val isXiaomiRom = "xiaomi" in sig || "redmi" in sig || "poco" in sig

        return when {
            isKnownWhitelistRestrictedRom -> LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = false,
                badgeText = "暂不支持",
                footerMessage = "当前为${romLabel}系统，不支持第三方应用上岛，将自动使用常驻通知提醒（定时与锁屏常驻均可用）。",
                showSystemPromoSettingsButton = true
            )
            isXiaomiRom -> LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = false,
                badgeText = "未放行",
                footerMessage = "当前为${romLabel}系统，国行版本暂未对第三方开放上岛，将自动使用常驻通知提醒。",
                showSystemPromoSettingsButton = true
            )
            else -> LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = true,
                badgeText = "待开启",
                footerMessage = "当前${romLabel}系统支持灵动岛，请在系统通知设置中允许「实况更新」。",
                showSystemPromoSettingsButton = true
            )
        }
    }

    /**
     * 格式化胶囊与极简展开卡片文案：
     * - 状态栏胶囊固定「N件待取」；
     * - 多个快递房存在待取包裹时标题「X个快递房 · Y个待取」；
     * - 仅一个快递房或全部包裹都在同一快递房内时标题「Y个待取」（不显示「X个快递房」）。
     */
    internal fun formatLiveUpdateSummary(pendingItems: List<PickupItemEntity>): LiveUpdateSummary? {
        if (pendingItems.isEmpty()) return null
        val totalCount = pendingItems.size
        val distinctStationCount = pendingItems.map { it.stationNumber }.distinct().size
        val chipText = "${totalCount}件待取"
        val title = if (distinctStationCount > 1) {
            "${distinctStationCount}个快递房 · ${totalCount}个待取"
        } else {
            "${totalCount}个待取"
        }
        return LiveUpdateSummary(
            totalCount = totalCount,
            distinctStationCount = distinctStationCount,
            chipText = chipText,
            title = title,
            body = "点击打开查看取件码"
        )
    }

    internal fun formatMinuteOfDay(minuteOfDay: Int): String {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        val hour = normalized / 60
        val minute = normalized % 60
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    internal fun isWithinScheduleWindow(
        nowMinuteOfDay: Int,
        startMinute: Int,
        endMinute: Int
    ): Boolean {
        val now = ((nowMinuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinute % 1440) + 1440) % 1440
        val end = ((endMinute % 1440) + 1440) % 1440
        return when {
            start == end -> true
            start < end -> now in start until end
            else -> now >= start || now < end
        }
    }

    internal fun computeCurrentWindowKey(
        nowMillis: Long,
        zoneId: ZoneId,
        startMinute: Int,
        endMinute: Int
    ): String {
        val start = ((startMinute % 1440) + 1440) % 1440
        val end = ((endMinute % 1440) + 1440) % 1440
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val nowMinute = zdt.hour * 60 + zdt.minute
        val anchorDate: LocalDate = if (start > end && nowMinute < end) {
            zdt.toLocalDate().minusDays(1)
        } else {
            zdt.toLocalDate()
        }
        return "$anchorDate#$start-$end"
    }

    internal fun computeNextAlarmTriggerMillis(
        nowMillis: Long,
        zoneId: ZoneId,
        targetMinute: Int
    ): Long {
        val normalized = ((targetMinute % 1440) + 1440) % 1440
        val hour = normalized / 60
        val minute = normalized % 60
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        var candidate: ZonedDateTime = nowZdt
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        if (!candidate.isAfter(nowZdt)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    internal fun shouldShowLiveUpdate(
        settings: AppSettings,
        pendingCount: Int,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!settings.liveUpdateEnabled || pendingCount <= 0) return false
        if (settings.liveUpdateManualPinned) return true
        return when (settings.liveUpdateMode) {
            LiveUpdateMode.ALWAYS_ON -> {
                settings.liveUpdateDismissedWindowKey != ALWAYS_DISMISSED_KEY
            }
            LiveUpdateMode.SCHEDULED -> {
                val zdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
                val nowMinute = zdt.hour * 60 + zdt.minute
                if (!isWithinScheduleWindow(nowMinute, settings.liveUpdateStartMinute, settings.liveUpdateEndMinute)) {
                    false
                } else {
                    val currentKey = computeCurrentWindowKey(
                        nowMillis = nowMillis,
                        zoneId = zoneId,
                        startMinute = settings.liveUpdateStartMinute,
                        endMinute = settings.liveUpdateEndMinute
                    )
                    settings.liveUpdateDismissedWindowKey != currentKey
                }
            }
        }
    }

    fun syncLiveUpdateAsync(context: Context, newParcelArrived: Boolean = false) {
        val appContext = context.applicationContext
        syncScope.launch {
            syncLiveUpdateSync(appContext, newParcelArrived = newParcelArrived)
        }
    }

    suspend fun syncLiveUpdateSync(
        context: Context,
        newParcelArrived: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        ensureNotificationChannel(appContext)

        var settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())

        scheduleNextAlarms(appContext, settings, nowMillis)

        if (pendingItems.isEmpty()) {
            cancelLiveUpdate(appContext)
            if (settings.liveUpdateManualPinned) {
                app.settingsDataStore.setLiveUpdateManualPinned(false)
            }
            return
        }

        if (newParcelArrived &&
            settings.liveUpdateEnabled &&
            settings.liveUpdateMode == LiveUpdateMode.ALWAYS_ON &&
            settings.liveUpdateDismissedWindowKey == ALWAYS_DISMISSED_KEY
        ) {
            app.settingsDataStore.setLiveUpdateDismissedWindowKey("")
            settings = settings.copy(liveUpdateDismissedWindowKey = "")
        }

        val shouldShow = shouldShowLiveUpdate(
            settings = settings,
            pendingCount = pendingItems.size,
            nowMillis = nowMillis
        )
        if (!shouldShow || !hasPostNotificationsPermission(appContext)) {
            cancelLiveUpdate(appContext)
            return
        }

        val summary = formatLiveUpdateSummary(pendingItems) ?: run {
            cancelLiveUpdate(appContext)
            return
        }
        postLiveUpdateNotification(
            context = appContext,
            summary = summary,
            lockscreenPersistent = settings.liveUpdateLockscreenPersistent
        )
    }

    suspend fun handleAlarmEnd(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        if (settings.liveUpdateManualPinned) {
            app.settingsDataStore.setLiveUpdateManualPinned(false)
        }
        if (settings.liveUpdateMode == LiveUpdateMode.SCHEDULED) {
            cancelLiveUpdate(appContext)
        }
        scheduleNextAlarms(appContext, settings.copy(liveUpdateManualPinned = false), nowMillis)
    }

    suspend fun handleUserDismissCurrentWindow(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        val dismissKey = when (settings.liveUpdateMode) {
            LiveUpdateMode.ALWAYS_ON -> ALWAYS_DISMISSED_KEY
            LiveUpdateMode.SCHEDULED -> computeCurrentWindowKey(
                nowMillis = nowMillis,
                zoneId = ZoneId.systemDefault(),
                startMinute = settings.liveUpdateStartMinute,
                endMinute = settings.liveUpdateEndMinute
            )
        }
        app.settingsDataStore.setLiveUpdateManualPinned(false)
        app.settingsDataStore.setLiveUpdateDismissedWindowKey(dismissKey)
        cancelLiveUpdate(appContext)
    }

    suspend fun triggerManualShowNow(context: Context): Boolean {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return false
        ensureNotificationChannel(appContext)
        if (!hasPostNotificationsPermission(appContext)) return false
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        if (pendingItems.isEmpty()) return false
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull()
        app.settingsDataStore.setLiveUpdateDismissedWindowKey("")
        app.settingsDataStore.setLiveUpdateManualPinned(true)
        val summary = formatLiveUpdateSummary(pendingItems) ?: return false
        postLiveUpdateNotification(
            context = appContext,
            summary = summary,
            lockscreenPersistent = settings?.liveUpdateLockscreenPersistent ?: true
        )
        return true
    }

    fun cancelLiveUpdate(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(NOTIFICATION_ID)
    }

    private fun postLiveUpdateNotification(
        context: Context,
        summary: LiveUpdateSummary,
        lockscreenPersistent: Boolean
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val targetChannelId = if (lockscreenPersistent) CHANNEL_ID else CHANNEL_ID_NO_LOCKSCREEN

        // 切换锁屏常驻开关时若渠道变更，先取消再重发以确保系统立刻迁移至新渠道
        val existingChannelId = runCatching {
            nm.activeNotifications.firstOrNull { it.id == NOTIFICATION_ID }?.notification?.channelId
        }.getOrNull()
        if (existingChannelId != null && existingChannelId != targetChannelId) {
            nm.cancel(NOTIFICATION_ID)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = Intent(context, LiveUpdateReceiver::class.java).apply {
            action = ACTION_DISMISS_WINDOW
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_DISMISS_WINDOW,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = Notification.Builder(context, targetChannelId)
            .setSmallIcon(R.drawable.ic_stat_pickup_box)
            .setContentTitle(summary.title)
            .setContentText(summary.body)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(
                if (lockscreenPersistent) Notification.VISIBILITY_PUBLIC else Notification.VISIBILITY_SECRET
            )
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .addAction(
                Notification.Action.Builder(null, "暂时收起", dismissPendingIntent).build()
            )

        if (lockscreenPersistent) {
            val publicVersion = Notification.Builder(context, targetChannelId)
                .setSmallIcon(R.drawable.ic_stat_pickup_box)
                .setContentTitle(summary.title)
                .setContentText(summary.body)
                .setOngoing(true)
                .setAutoCancel(false)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openPendingIntent)
                .build()
            builder.setPublicVersion(publicVersion)
        }

        if (Build.VERSION.SDK_INT >= 36) {
            builder.setShortCriticalText(summary.chipText)
            val extras = Bundle().apply {
                putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING_KEY, true)
            }
            builder.addExtras(extras)
        }

        val notification = builder.build().apply {
            if (lockscreenPersistent) {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
        }
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun scheduleNextAlarms(
        context: Context,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val startPi = buildAlarmPendingIntent(context, ACTION_ALARM_START, REQ_CODE_ALARM_START)
        val endPi = buildAlarmPendingIntent(context, ACTION_ALARM_END, REQ_CODE_ALARM_END)

        if (!settings.liveUpdateEnabled || settings.liveUpdateMode != LiveUpdateMode.SCHEDULED) {
            am.cancel(startPi)
            am.cancel(endPi)
            return
        }

        val zone = ZoneId.systemDefault()
        val nextStart = computeNextAlarmTriggerMillis(nowMillis, zone, settings.liveUpdateStartMinute)
        val nextEnd = computeNextAlarmTriggerMillis(nowMillis, zone, settings.liveUpdateEndMinute)
        scheduleSingleAlarm(context, am, nextStart, startPi)
        if (settings.liveUpdateStartMinute != settings.liveUpdateEndMinute) {
            scheduleSingleAlarm(context, am, nextEnd, endPi)
        } else {
            am.cancel(endPi)
        }
    }

    private fun scheduleSingleAlarm(
        context: Context,
        am: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = canScheduleExactAlarms(context)
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun buildAlarmPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LiveUpdateReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    fun openPromotedNotificationSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 36) {
            val promotedIntent = Intent(ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS_COMPAT).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(promotedIntent) }.isSuccess) return true
        }
        return openNotificationSettings(context)
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    /**
     * 申请忽略电池优化（允许后台高耗电）：优先拉起系统原生一键弹窗，不可达时依次回退电池列表与应用信息页
     */
    @SuppressLint("BatteryLife")
    fun requestIgnoreBatteryOptimizations(context: Context): Boolean {
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(directIntent) }.isSuccess) return true

        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(listIntent) }.isSuccess) return true

        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    /**
     * 跳转到「取件码」本应用的权限/自启动详情页：
     * 优先直达带包名参数的厂商单应用权限页（避免落到全量应用列表），不可达时直接打开本应用「应用信息」页
     */
    fun openBackgroundAutoStartSettings(context: Context): Boolean {
        val pkg = context.packageName
        val signature = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase(Locale.ROOT)
        val oemDirectCandidates = buildList {
            if ("vivo" in signature || "iqoo" in signature) {
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.vivo.permissionmanager",
                            "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity"
                        )
                        putExtra("packagename", pkg)
                        putExtra("packageName", pkg)
                    }
                )
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.iqoo.secure",
                            "com.iqoo.secure.safeguard.SoftPermissionDetailActivity"
                        )
                        putExtra("packagename", pkg)
                        putExtra("packageName", pkg)
                    }
                )
            }
            if ("xiaomi" in signature || "redmi" in signature || "poco" in signature) {
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        setClassName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.permissions.PermissionsEditorActivity"
                        )
                        putExtra("extra_pkgname", pkg)
                        putExtra("packageName", pkg)
                    }
                )
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        putExtra("extra_pkgname", pkg)
                    }
                )
            }
        }
        val pm = context.packageManager
        for (intent in oemDirectCandidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val exported = runCatching {
                pm.resolveActivity(intent, 0)?.activityInfo?.exported == true
            }.getOrDefault(false)
            if (exported && runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$pkg")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(appDetailsIntent) }.isSuccess
    }
}
