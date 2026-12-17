package io.github.mashirojkb.pickupcode.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PickupViewModel(
    private val repository: PickupRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _isItemsLoaded = MutableStateFlow(false)
    val isItemsLoaded: StateFlow<Boolean> = _isItemsLoaded.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val itemsState: StateFlow<List<PickupItemEntity>> = repository.allItemsFlow
        .onEach { list ->
            _isItemsLoaded.value = true
            val pendingIdSet = list.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
            val currentSelected = _selectedItemIds.value
            if (currentSelected.any { it !in pendingIdSet }) {
                _selectedItemIds.value = currentSelected.intersect(pendingIdSet)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settingsState: StateFlow<AppSettings> = repository.settingsFlow
        .onEach { _isSettingsLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    // 多选勾选的记录 ID 集合
    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    // 本地截图 OCR 识别状态（用于按钮加载态与防重复触发）
    private val _isRecognizingScreenshot = MutableStateFlow(false)
    val isRecognizingScreenshot: StateFlow<Boolean> = _isRecognizingScreenshot.asStateFlow()

    // 系统 Toast 瞬态提示事件流（所有临时反馈统一通过原生 Toast 展示，避免悬浮胶囊遮挡界面）
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var isSmsScanRunning: Boolean = false
    private var lastSmsScanCompletedAtMs: Long = 0L

    fun showToast(message: String) {
        if (message.isNotBlank()) {
            _toastEvents.tryEmit(message)
        }
    }

    /**
     * 每次打开应用（冷启动与热启动）自动扫描最近 7 天短信，自动排除已取快递
     */
    fun scanRecentSmsOnAppOpen(context: Context) {
        val now = System.currentTimeMillis()
        if (isSmsScanRunning || now - lastSmsScanCompletedAtMs < 1200L) return
        isSmsScanRunning = true
        viewModelScope.launch {
            try {
                val count = repository.scanRecentSmsInbox(context)
                lastSmsScanCompletedAtMs = System.currentTimeMillis()
                if (count > 0) {
                    showToast("已自动同步 $count 条新取件码")
                }
            } finally {
                isSmsScanRunning = false
            }
        }
    }

    /**
     * 切换单条记录的勾选状态（支持多选，不自动沉底）
     */
    fun toggleSelectItem(item: PickupItemEntity) {
        val current = _selectedItemIds.value.toMutableSet()
        if (item.id in current) {
            current.remove(item.id)
        } else {
            current.add(item.id)
        }
        _selectedItemIds.value = current
    }

    /**
     * 一键全选或取消全选所有待取快递
     */
    fun toggleSelectAllPending() {
        val pendingIds = itemsState.value.asSequence()
            .filter { !it.isPickedUp }
            .map { it.id }
            .toSet()
        if (pendingIds.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }
        val current = _selectedItemIds.value
        _selectedItemIds.value = if (pendingIds.all { it in current }) {
            emptySet()
        } else {
            pendingIds
        }
    }

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    /**
     * 点击底部「确认已取」按钮：标记已取并通过系统 Toast 提示（可在历史包裹中恢复）
     */
    fun confirmSelectedPickedUp() {
        val pendingIds = itemsState.value.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val idsToConfirm = _selectedItemIds.value.filter { it in pendingIds }
        if (idsToConfirm.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }

        _selectedItemIds.value = emptySet()
        viewModelScope.launch {
            repository.confirmPickedUpBatch(idsToConfirm)
            showToast("已标为已取 ${idsToConfirm.size} 件，可在历史包裹中恢复")
        }
    }

    /**
     * 长按单条取件码直接标记为已取，并通过系统 Toast 提示
     */
    fun markSingleItemPickedUp(item: PickupItemEntity) {
        _selectedItemIds.value = _selectedItemIds.value - item.id
        viewModelScope.launch {
            repository.confirmPickedUpBatch(listOf(item.id))
            showToast("已将 ${item.code} 标为已取，可在历史包裹中恢复")
        }
    }

    /**
     * 同快递房一键全部已取，并通过系统 Toast 提示
     */
    fun markStationItemsPickedUp(stationDisplayName: String, stationItems: List<PickupItemEntity>) {
        val idsToConfirm = stationItems.asSequence()
            .filter { !it.isPickedUp }
            .map { it.id }
            .toList()
        if (idsToConfirm.isEmpty()) return

        val idSet = idsToConfirm.toSet()
        _selectedItemIds.value = _selectedItemIds.value - idSet
        viewModelScope.launch {
            repository.confirmPickedUpBatch(idsToConfirm)
            showToast("已将「$stationDisplayName」全部 ${idsToConfirm.size} 件标为已取")
        }
    }

    /**
     * 从「历史包裹」中将单条已取快递恢复回待取列表
     */
    fun restorePickedUpItem(item: PickupItemEntity) {
        viewModelScope.launch {
            repository.undoPickedUpBatch(listOf(item.id))
            showToast("已将 ${item.code} 恢复至待取列表")
        }
    }

    fun moveUnclassifiedItemsToStation(
        items: List<PickupItemEntity>,
        targetStationNumber: Int
    ) {
        if (items.isEmpty() || targetStationNumber <= 0) return
        viewModelScope.launch {
            val moved = repository.moveItemsToStation(
                itemIds = items.map { it.id },
                targetStationNumber = targetStationNumber
            )
            val label = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == targetStationNumber }
                ?.displayName ?: "${targetStationNumber}号快递房"
            if (moved > 0) {
                val msg = if (items.size == 1) {
                    "已将 ${items.first().code} 移至「$label」"
                } else {
                    "已将 $moved 件待分类快递移至「$label」"
                }
                showToast(msg)
            } else {
                showToast("目标快递房已有相同取件码，未重复移动")
            }
        }
    }

    fun updateProductRemark(itemId: Long, productName: String) {
        viewModelScope.launch {
            repository.updateProductRemark(itemId, productName)
            showToast(if (productName.isBlank()) "已清空商品备注" else "已保存商品备注：${productName.trim()}")
        }
    }

    /**
     * 在详情/编辑弹窗中统一保存取件码、归属快递房与商品备注变更（单次合并提示，避免连续 Toast 冲突）
     */
    fun saveItemDetailChanges(
        itemId: Long,
        code: String,
        codeChanged: Boolean,
        stationNumber: Int,
        stationChanged: Boolean,
        productRemark: String,
        remarkChanged: Boolean
    ) {
        viewModelScope.launch {
            val cleanCode = code.trim().uppercase()
            val trimmedRemark = productRemark.trim()
            val outcome = repository.saveItemDetailChanges(
                itemId = itemId,
                code = cleanCode,
                codeChanged = codeChanged,
                stationNumber = stationNumber,
                stationChanged = stationChanged,
                productRemark = trimmedRemark,
                remarkChanged = remarkChanged
            )
            if (outcome == PickupRepository.DetailUpdateOutcome.DUPLICATE_CONFLICT) {
                showToast("该快递房已存在取件码 $cleanCode")
                return@launch
            }
            if (outcome == PickupRepository.DetailUpdateOutcome.NOT_FOUND) return@launch

            val label = if (stationNumber > 0) {
                val rule = settingsState.value.stationRules.firstOrNull { it.stationNumber == stationNumber }
                rule?.displayName ?: "${stationNumber}号快递房"
            } else {
                "待分类快递房"
            }

            val changedCount = listOf(codeChanged && cleanCode.isNotEmpty(), stationChanged, remarkChanged).count { it }
            when {
                changedCount > 1 -> showToast("已保存修改")
                codeChanged && cleanCode.isNotEmpty() -> showToast("已更新取件码：$cleanCode")
                stationChanged -> showToast("已归入 $label")
                remarkChanged -> showToast(
                    if (trimmedRemark.isEmpty()) "已清空商品备注" else "已保存商品备注：$trimmedRemark"
                )
            }
        }
    }

    /**
     * 清空全部已取历史包裹
     */
    fun clearAllPickedUpHistory() {
        viewModelScope.launch {
            val deleted = repository.clearAllPickedUpHistory()
            if (deleted > 0) {
                showToast("已清空 $deleted 条历史包裹")
            } else {
                showToast("暂无历史包裹可清空")
            }
        }
    }

    fun deleteItem(item: PickupItemEntity) {
        viewModelScope.launch {
            _selectedItemIds.value = _selectedItemIds.value - item.id
            repository.deleteItem(item.id)
            showToast("已删除取件码 ${item.code}")
        }
    }

    /**
     * 批量删除当前选中的待取件记录
     */
    fun deleteSelectedItems() {
        val pendingIds = itemsState.value.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val idsToDelete = _selectedItemIds.value.filter { it in pendingIds }
        if (idsToDelete.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }

        _selectedItemIds.value = emptySet()
        viewModelScope.launch {
            repository.deleteItemsBatch(idsToDelete)
            showToast("已删除 ${idsToDelete.size} 条取件码")
        }
    }

    fun pasteAndParseSms(
        rawText: String,
        preferredStationNumber: Int? = null
    ) {
        viewModelScope.launch {
            val count = repository.ingestRawMessage(
                rawText = rawText,
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "clipboard",
                preferredStationNumber = preferredStationNumber
            )
            if (count > 0) {
                showToast("智能解析成功：提取 $count 个取件码")
            } else {
                showToast("未识别到新的有效取件码")
            }
        }
    }

    fun recognizeScreenshotAndIngest(
        context: Context,
        imageUri: Uri,
        preferredStationNumber: Int? = null,
        onFinished: (addedCount: Int, recognizedText: String) -> Unit = { _, _ -> }
    ) {
        if (_isRecognizingScreenshot.value) {
            showToast("正在离线识别截图，请稍候…")
            return
        }
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isRecognizingScreenshot.value = true
            try {
                val ocrResult = ScreenshotOcrHelper.recognizeFromUri(appContext, imageUri)
                val recognizedText = ocrResult.text.trim()
                if (recognizedText.isEmpty()) {
                    showToast("未在截图中识别到文字内容")
                    onFinished(0, "")
                    return@launch
                }
                val count = repository.ingestRawMessage(
                    rawText = recognizedText,
                    source = PickupItemEntity.SOURCE_MANUAL,
                    senderOrPackage = "screenshot_ocr",
                    preferredStationNumber = preferredStationNumber
                )
                if (count > 0) {
                    showToast("截图识别成功：提取 $count 个取件码")
                } else {
                    showToast("未在截图中识别到新的有效取件码")
                }
                onFinished(count, recognizedText)
            } catch (_: Exception) {
                showToast("截图识别失败，请换一张清晰截图重试")
                onFinished(0, "")
            } finally {
                _isRecognizingScreenshot.value = false
            }
        }
    }

    fun addManualPickupCode(code: String, stationNumber: Int, productName: String) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) return
        viewModelScope.launch {
            val added = repository.addManualPickupCode(
                code = cleanCode,
                stationNumber = stationNumber,
                productName = productName
            )
            showToast(
                if (added) "已添加取件码 $cleanCode" else "取件码 $cleanCode 已在待取列表中"
            )
        }
    }

    fun markStationCountPrompted() {
        viewModelScope.launch {
            settingsDataStore.setStationCountPrompted(true)
        }
    }

    fun configureInitialStationCount(count: Int) {
        val safeCount = count.coerceIn(1, 20)
        viewModelScope.launch {
            settingsDataStore.configureStationRulesByCount(safeCount)
            repository.reapplyStationRules()
            showToast("已配置 $safeCount 个快递房识别规则")
        }
    }

    fun setShowCainiaoAppIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoAppIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：菜鸟APP" else "已关闭：菜鸟APP"
            )
        }
    }

    fun setShowCainiaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：菜鸟身份码" else "已关闭：菜鸟身份码"
            )
        }
    }

    fun setShowTaobaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowTaobaoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：淘宝身份码" else "已关闭：淘宝身份码"
            )
        }
    }

    fun setShowPinduoduoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowPinduoduoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：拼多多取件码" else "已关闭：拼多多取件码"
            )
        }
    }

    fun setShowJdIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowJdIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：京东身份码" else "已关闭：京东身份码"
            )
        }
    }

    fun setShowJdOrderIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowJdOrderIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：京东订单" else "已关闭：京东订单"
            )
        }
    }

    fun setShowDouyinIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowDouyinIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：抖音订单" else "已关闭：抖音订单"
            )
        }
    }

    fun reorderHomeSections(orderedSections: List<io.github.mashirojkb.pickupcode.data.local.HomeSectionType>) {
        viewModelScope.launch {
            settingsDataStore.setHomeSectionOrder(orderedSections)
        }
    }

    fun setEnableStationCollapse(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setEnableStationCollapse(enabled)
            showToast(if (enabled) "已开启：快递房收起功能" else "已关闭：快递房收起功能")
        }
    }

    fun setEnableStationMarkAll(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setEnableStationMarkAll(enabled)
            showToast(if (enabled) "已开启：快递房一键已取" else "已关闭：快递房一键已取")
        }
    }

    fun setShowWidgetProductRemark(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowWidgetProductRemark(enabled)
            showToast(if (enabled) "已开启：桌面组件显示商品备注" else "已关闭：桌面组件显示商品备注")
        }
    }

    fun setUseOriginalBrandIcons(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setUseOriginalBrandIcons(enabled)
            showToast(if (enabled) "已开启：共用原图标" else "已关闭：共用原图标")
        }
    }

    fun setAutoDeleteScreenshotAfterOcr(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoDeleteScreenshotAfterOcr(enabled)
            showToast(if (enabled) "已开启：识别后自动删除原图" else "已关闭：识别后自动删除原图")
        }
    }

    fun setDailyRandomAppIcon(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDailyRandomAppIcon(
                enabled = enabled,
                todayDate = io.github.mashirojkb.pickupcode.util.AppIconManager.currentLocalDateKey()
            )
            showToast(
                if (enabled) "已开启每日随机轮换，明日起打开应用时自动换新图标"
                else "已关闭：每日随机轮换图标"
            )
        }
    }

    fun markDailyIconRotatedToday(
        dateKey: String = io.github.mashirojkb.pickupcode.util.AppIconManager.currentLocalDateKey()
    ) {
        viewModelScope.launch {
            settingsDataStore.markDailyIconRotated(dateKey)
        }
    }

    fun markNotificationAccessPrompted() {
        viewModelScope.launch {
            settingsDataStore.setNotificationAccessPrompted(true)
        }
    }

    fun markPostNotificationsPrompted() {
        viewModelScope.launch {
            settingsDataStore.setPostNotificationsPrompted(true)
        }
    }

    private fun isIslandTerminology(context: Context): Boolean {
        val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
            .canPostPromotedNotifications(context)
        return io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
            .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
            .useIslandTerminology
    }

    fun setLiveUpdateEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateEnabled(enabled)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(context)
            val name = if (isIslandTerminology(context)) "灵动岛提醒" else "实况通知"
            showToast(if (enabled) "已开启$name" else "已关闭$name")
        }
    }

    fun setLiveUpdateMode(context: Context, mode: io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode) {
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateMode(mode)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(context)
            showToast("已切换为：${mode.displayName}")
        }
    }

    fun setLiveUpdateSchedule(context: Context, startMinute: Int, endMinute: Int) {
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateSchedule(startMinute, endMinute)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(context)
            val startText = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.formatMinuteOfDay(startMinute)
            val endText = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.formatMinuteOfDay(endMinute)
            showToast("显示时段已更新：$startText ～ $endText")
        }
    }

    fun setLiveUpdateLockscreenPersistent(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateLockscreenPersistent(enabled)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(context)
            showToast(if (enabled) "已开启锁屏常驻显示" else "已关闭锁屏常驻显示")
        }
    }

    fun setExcludeFromRecents(context: Context, exclude: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setExcludeFromRecents(exclude)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.applyExcludeFromRecents(context, exclude)
            showToast(if (exclude) "已在最近任务中隐藏" else "已恢复最近任务显示")
        }
    }

    fun setLocalApiEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setLocalApiEnabled(enabled)
            if (enabled) {
                val appContext = context.applicationContext
                io.github.mashirojkb.pickupcode.localapi.PickupLocalApiServer.start(
                    context = appContext,
                    repository = repository,
                    settingsDataStore = settingsDataStore
                )
                if (io.github.mashirojkb.pickupcode.localapi.PickupLocalApiServer.isRunning()) {
                    showToast("已开启本地接口：127.0.0.1:${io.github.mashirojkb.pickupcode.localapi.LOCAL_API_PORT}")
                } else {
                    val reason = io.github.mashirojkb.pickupcode.localapi.PickupLocalApiServer.lastError
                    showToast("本地接口启动失败${reason?.let { "：$it" }.orEmpty()}")
                }
            } else {
                io.github.mashirojkb.pickupcode.localapi.PickupLocalApiServer.stop()
                showToast("已关闭本地接口")
            }
        }
    }

    fun toggleLiveUpdateManualPreview(
        context: Context,
        currentlyActive: Boolean,
        onCompleted: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val isIsland = isIslandTerminology(context)
            val name = if (isIsland) "灵动岛" else "实况通知"
            if (currentlyActive) {
                io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.handleUserDismissCurrentWindow(context)
                showToast("已收起$name")
                onCompleted(false)
            } else {
                val pendingCount = itemsState.value.count { !it.isPickedUp }
                if (pendingCount <= 0) {
                    showToast("当前暂无待取快递")
                    onCompleted(false)
                    return@launch
                }
                if (!io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.hasPostNotificationsPermission(context)) {
                    showToast("请先开启通知权限")
                    onCompleted(false)
                    return@launch
                }
                val shown = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.triggerManualShowNow(context)
                if (shown) {
                    showToast(if (isIsland) "已上岛显示" else "已显示实况通知")
                } else {
                    showToast("无法显示，请检查通知权限")
                }
                onCompleted(shown)
            }
        }
    }

    fun reorderIdentityCodes(orderedTypes: List<io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType>) {
        viewModelScope.launch {
            settingsDataStore.setIdentityCodeOrder(orderedTypes)
        }
    }

    fun setPickupSortMode(mode: io.github.mashirojkb.pickupcode.data.local.PickupSortMode) {
        viewModelScope.launch {
            settingsDataStore.setPickupSortMode(mode)
            showToast("已切换为：${mode.displayName}")
        }
    }

    fun exportStationRulesToClipboard(context: Context) {
        val rules = settingsState.value.stationRules
        val token = settingsDataStore.exportStationRulesToken(rules)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("取件码识别规则", token))
        showToast("已复制规则口令，可直接分享给他人导入")
    }

    fun importStationRulesFromText(rawText: String) {
        viewModelScope.launch {
            val count = settingsDataStore.importStationRulesToken(rawText)
            if (count > 0) {
                repository.reapplyStationRules()
                showToast("成功导入 $count 个快递房识别规则")
            } else {
                showToast("未识别到有效的识别规则口令")
            }
        }
    }

    fun addStationRule(displayName: String, badgeNumber: Int?, keywords: List<String>) {
        viewModelScope.launch {
            val num = settingsDataStore.addStationRule(displayName, badgeNumber, keywords)
            repository.reapplyStationRules()
            val trimmedName = displayName.trim().ifEmpty { "${num}号快递房" }
            showToast("已添加 $trimmedName")
        }
    }

    fun reorderStationRules(orderedRules: List<io.github.mashirojkb.pickupcode.data.local.StationRule>) {
        viewModelScope.launch {
            settingsDataStore.reorderStationRules(orderedRules)
        }
    }

    fun deleteStationRule(stationNumber: Int) {
        viewModelScope.launch {
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            settingsDataStore.removeStationRule(stationNumber)
            repository.reapplyStationRules()
            showToast("已删除 $name 规则")
        }
    }

    fun addStationKeyword(stationNumber: Int, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        val existingKeywords = settingsState.value.stationRules
            .firstOrNull { it.stationNumber == stationNumber }
            ?.keywords
            .orEmpty()
        if (existingKeywords.any { it.equals(trimmed, ignoreCase = true) }) {
            showToast("关键词「$trimmed」已存在")
            return
        }
        viewModelScope.launch {
            settingsDataStore.addKeywordToStation(stationNumber, trimmed)
            repository.reapplyStationRules()
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            showToast("已将「$trimmed」添加至 $name")
        }
    }

    fun removeStationKeyword(stationNumber: Int, keyword: String) {
        viewModelScope.launch {
            settingsDataStore.removeKeywordFromStation(stationNumber, keyword)
            repository.reapplyStationRules()
            showToast("已移除关键词「$keyword」")
        }
    }

    fun updateStationRuleInfo(
        stationNumber: Int,
        displayName: String,
        badgeNumber: Int?,
        keywords: List<String>,
        pendingNewKeyword: String = ""
    ) {
        viewModelScope.launch {
            val extra = pendingNewKeyword.trim()
            val mergedKeywords = if (extra.isNotEmpty() && keywords.none { it.equals(extra, ignoreCase = true) }) {
                keywords + extra
            } else {
                keywords
            }
            settingsDataStore.updateStationRule(stationNumber, displayName, badgeNumber, mergedKeywords)
            repository.reapplyStationRules()
            showToast("已保存规则修改")
        }
    }

    fun addExcludedCodeToken(rawToken: String) {
        val cleaned = SettingsDataStore.normalizeExcludedToken(rawToken)
        if (cleaned.isEmpty()) {
            showToast("请输入需要屏蔽的门牌或编号")
            return
        }
        viewModelScope.launch {
            val added = settingsDataStore.addExcludedCodeToken(cleaned)
            if (!added) {
                showToast("屏蔽词「$cleaned」已存在")
                return@launch
            }
            val purged = repository.purgePendingItemsMatchingExcludedToken(cleaned)
            if (purged > 0) {
                showToast("已屏蔽「$cleaned」，并清理 $purged 条误识别记录")
            } else {
                showToast("已添加屏蔽词「$cleaned」")
            }
        }
    }

    fun removeExcludedCodeToken(token: String) {
        viewModelScope.launch {
            settingsDataStore.removeExcludedCodeToken(token)
            showToast("已移除屏蔽词「$token」")
        }
    }

    fun resetStationRules() {
        viewModelScope.launch {
            settingsDataStore.resetStationRulesToDefault()
            repository.reapplyStationRules()
            showToast("已恢复默认识别规则")
        }
    }

    class Factory(
        private val repository: PickupRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PickupViewModel(repository, settingsDataStore) as T
        }
    }
}
