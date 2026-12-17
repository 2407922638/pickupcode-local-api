package io.github.mashirojkb.pickupcode.localapi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import kotlinx.coroutines.flow.first
import java.net.InetAddress

object PickupLocalApiServer {
    private const val TAG = "PickupLocalApi"

    @Volatile
    private var server: LocalHttpServer? = null

    @Volatile
    var lastError: String? = null
        private set

    fun isRunning(): Boolean = server?.isRunning == true

    fun start(
        context: Context,
        repository: PickupRepository,
        settingsDataStore: SettingsDataStore
    ) {
        synchronized(this) {
            if (server?.isRunning == true) return
            lastError = null
            try {
                val appContext = context.applicationContext
                val dataSource = RepositoryPickupLocalDataSource(
                    context = appContext,
                    repository = repository,
                    settingsDataStore = settingsDataStore
                )
                val controller = PickupLocalApiController(
                    dataSource = dataSource,
                    appVersion = resolveVersionName(appContext),
                    port = LOCAL_API_PORT
                )
                val httpServer = LocalHttpServer(
                    bindAddress = InetAddress.getByName("127.0.0.1"),
                    port = LOCAL_API_PORT,
                    handler = controller::handle
                )
                httpServer.start()
                server = httpServer
                Log.i(TAG, "local API started on 127.0.0.1:$LOCAL_API_PORT")
            } catch (error: Throwable) {
                lastError = error.message ?: error.javaClass.simpleName
                Log.w(TAG, "local API start failed", error)
            }
        }
    }

    fun stop() {
        synchronized(this) {
            try {
                server?.stop()
            } catch (_: Throwable) {
            }
            server = null
        }
    }

    private fun resolveVersionName(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty().ifBlank { "unknown" }
        } catch (_: Throwable) {
            "unknown"
        }
    }
}

private class RepositoryPickupLocalDataSource(
    private val context: Context,
    private val repository: PickupRepository,
    private val settingsDataStore: SettingsDataStore
) : PickupLocalDataSource {

    override suspend fun snapshot(): LocalApiSnapshot {
        val settings = settingsDataStore.settingsFlow.first()
        return LocalApiSnapshot(
            items = repository.allItemsFlow.first(),
            stationRules = settings.stationRules,
            smsPermissionGranted = hasSmsPermission()
        )
    }

    override suspend fun sync(): Int {
        return repository.scanRecentSmsInbox(context)
    }

    override suspend fun ingestMessage(rawText: String): Int {
        return repository.ingestRawMessage(
            rawText = rawText,
            source = PickupItemEntity.SOURCE_MANUAL,
            senderOrPackage = "local_api"
        )
    }

    override suspend fun addPickup(
        code: String,
        stationNumber: Int,
        productName: String
    ): MutationResult {
        val inserted = repository.addManualPickupCode(code, stationNumber, productName)
        val normalizedCode = code.trim().uppercase()
        val item = repository.allItemsFlow.first()
            .filter { !it.isPickedUp && it.stationNumber == stationNumber && it.code.equals(normalizedCode, ignoreCase = true) }
            .maxByOrNull { it.updatedAt }
        val message = if (inserted) {
            "已添加取件码 $normalizedCode"
        } else {
            "当前快递房已存在取件码 $normalizedCode，已合并备注"
        }
        return MutationResult(MutationStatus.OK, item, message)
    }

    override suspend fun updatePickup(
        id: Long,
        code: String?,
        stationNumber: Int?,
        productName: String?
    ): MutationResult {
        val current = repository.allItemsFlow.first().firstOrNull { it.id == id }
            ?: return MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
        val cleanCode = code?.trim()?.uppercase()
        if (cleanCode != null && cleanCode.isEmpty()) {
            return MutationResult(MutationStatus.INVALID, message = "code must not be empty")
        }
        val targetCode = cleanCode ?: current.code
        val targetStation = stationNumber ?: current.stationNumber
        val targetRemark = productName?.trim() ?: current.productName
        val codeChanged = targetCode != current.code
        val stationChanged = targetStation != current.stationNumber
        val remarkChanged = productName != null && targetRemark != current.productName
        if (!codeChanged && !stationChanged && !remarkChanged) {
            return MutationResult(MutationStatus.OK, current, "记录没有变化")
        }
        val outcome = repository.saveItemDetailChanges(
            itemId = id,
            code = targetCode,
            codeChanged = codeChanged,
            stationNumber = targetStation,
            stationChanged = stationChanged,
            productRemark = targetRemark,
            remarkChanged = remarkChanged
        )
        return when (outcome) {
            PickupRepository.DetailUpdateOutcome.UPDATED -> {
                val updated = repository.allItemsFlow.first().firstOrNull { it.id == id }
                if (updated == null) {
                    MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
                } else {
                    MutationResult(MutationStatus.OK, updated, "已更新取件码记录")
                }
            }
            PickupRepository.DetailUpdateOutcome.DUPLICATE_CONFLICT ->
                MutationResult(
                    MutationStatus.CONFLICT,
                    message = "同一快递房已存在取件码 $targetCode"
                )
            PickupRepository.DetailUpdateOutcome.NOT_FOUND ->
                MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
        }
    }

    override suspend fun setPicked(id: Long, picked: Boolean): MutationResult {
        val current = repository.allItemsFlow.first().firstOrNull { it.id == id }
            ?: return MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
        if (current.isPickedUp != picked) {
            if (picked) {
                repository.confirmPickedUpBatch(listOf(id))
            } else {
                repository.undoPickedUpBatch(listOf(id))
            }
        }
        val updated = repository.allItemsFlow.first().firstOrNull { it.id == id }
            ?: return MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
        return MutationResult(
            MutationStatus.OK,
            updated,
            if (picked) "已标记为已取：${updated.code}" else "已恢复为待取：${updated.code}"
        )
    }

    override suspend fun deletePickup(id: Long): MutationResult {
        val current = repository.allItemsFlow.first().firstOrNull { it.id == id }
            ?: return MutationResult(MutationStatus.NOT_FOUND, message = "pickup not found: $id")
        repository.deleteItem(id)
        return MutationResult(MutationStatus.OK, null, "已删除取件码：${current.code}")
    }

    override suspend fun clearHistory(): Int {
        return repository.clearAllPickedUpHistory()
    }

    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
