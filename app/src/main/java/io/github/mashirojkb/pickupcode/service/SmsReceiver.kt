package io.github.mashirojkb.pickupcode.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 引擎一（广播部分）：监听新短信到达广播 SMS_RECEIVED，实现秒级解析入库
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // 将同一发送方的多段长短信拼接为完整正文并保留各自时间戳
        val groupedBySender = linkedMapOf<String, Pair<StringBuilder, Long>>()
        val fallbackNow = System.currentTimeMillis()

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: "SMS"
            val body = sms.displayMessageBody ?: continue
            val ts = if (sms.timestampMillis > 0) sms.timestampMillis else fallbackNow
            val existing = groupedBySender[sender]
            if (existing == null) {
                groupedBySender[sender] = StringBuilder(body) to ts
            } else {
                existing.first.append(body)
                if (ts > existing.second) {
                    groupedBySender[sender] = existing.first to ts
                }
            }
        }

        if (groupedBySender.isEmpty()) return

        val app = context.applicationContext as? PickupApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                var totalAffected = 0
                for ((sender, entry) in groupedBySender) {
                    totalAffected += app.repository.ingestRawMessage(
                        rawText = entry.first.toString(),
                        source = PickupItemEntity.SOURCE_SMS,
                        senderOrPackage = sender,
                        messageTimestamp = entry.second
                    )
                }
                if (totalAffected > 0) {
                    PickupWidgetProvider.notifyWidgetDataChangedSync(context)
                    PickupLiveUpdateManager.syncLiveUpdateSync(context, newParcelArrived = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * 引擎一（数据库监听部分）：监听 content://sms 变化，补充部分 ROM 限制广播的场景
 */
class SmsContentObserver(
    private val context: Context,
    private val repository: PickupRepository
) : ContentObserver(Handler(Looper.getMainLooper())) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var isRegistered = false
    private var pendingScanJob: Job? = null

    fun register() {
        if (isRegistered) return
        var anyRegistered = false
        for (uriString in listOf("content://sms", "content://mms-sms/")) {
            try {
                context.contentResolver.registerContentObserver(
                    Uri.parse(uriString),
                    true,
                    this
                )
                anyRegistered = true
            } catch (_: SecurityException) {
                // 尚未授予 READ_SMS 时静默忽略，授权后会再次触发扫描
            } catch (_: Exception) {
            }
        }
        isRegistered = anyRegistered
    }

    override fun onChange(selfChange: Boolean) {
        super.onChange(selfChange)
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        // 尾部防抖（600ms）：合并单条短信/彩信落库过程中的连续多次 onChange 通知，
        // 避免前缘节流吞掉正文或 MMS part 真正提交后的最后一次变更通知
        pendingScanJob?.cancel()
        pendingScanJob = scope.launch {
            delay(600L)
            val added = repository.scanRecentSmsInbox(context = context, daysOverride = 1)
            if (added > 0) {
                PickupWidgetProvider.notifyWidgetDataChangedSync(context)
                PickupLiveUpdateManager.syncLiveUpdateSync(context, newParcelArrived = true)
            }
        }
    }
}
