package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pickup_settings")

/**
 * 单个快递房的映射规则配置
 * - stationNumber: 内部唯一标识编号 (1~20)
 * - badgeNumber: 显示在最前面的圆圈序号 (1~20 对应 ①~⑳；null 代表留空，渲染为实心等大圆)
 * - displayName: 快递房显示名称
 * - keywords: 匹配关键词列表
 */
data class StationRule(
    val stationNumber: Int,
    val displayName: String,
    val keywords: List<String>,
    val badgeNumber: Int? = stationNumber
) {
    val circleSymbol: String
        get() = badgeNumber?.takeIf { it in 1..20 }?.let {
            PickupItemEntity.stationCircleSymbolFor(it)
        } ?: "●"
}

/**
 * 同一快递房内取件码的排序方式
 */
enum class PickupSortMode(
    val key: String,
    val displayName: String
) {
    NAME_ASC(
        key = "name_asc",
        displayName = "名称（A~Z）"
    ),
    ARRIVAL_TIME(
        key = "arrival_time",
        displayName = "到站时间"
    );

    companion object {
        fun fromKey(raw: String?): PickupSortMode =
            entries.firstOrNull { it.key == raw } ?: NAME_ASC
    }
}

/**
 * 实况通知（Android 16 Live Updates）触发模式
 */
enum class LiveUpdateMode(
    val key: String,
    val displayName: String
) {
    SCHEDULED(
        key = "scheduled",
        displayName = "每日定时"
    ),
    ALWAYS_ON(
        key = "always_on",
        displayName = "有件常驻"
    );

    companion object {
        fun fromKey(raw: String?): LiveUpdateMode =
            entries.firstOrNull { it.key == raw } ?: SCHEDULED
    }
}

/**
 * 首页三大核心模块的展示顺序枚举（支持设置页长按拖动排序）
 */
enum class HomeSectionType(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    IDENTITY_CODES(
        key = "identity_codes",
        displayName = "身份码/取件码",
        subtitle = "快捷直达菜鸟/淘宝/拼多多/京东/抖音"
    ),
    PICKUP_LIST(
        key = "pickup_list",
        displayName = "取件码区域",
        subtitle = "按快递房分组的待取包裹列表"
    ),
    HISTORY_PACKAGES(
        key = "history_packages",
        displayName = "历史包裹",
        subtitle = "永久保存的已取件记录入口"
    );

    companion object {
        val DEFAULT_ORDER: List<HomeSectionType> = listOf(
            IDENTITY_CODES,
            PICKUP_LIST,
            HISTORY_PACKAGES
        )

        fun parseOrder(raw: String?): List<HomeSectionType> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val byKey = entries.associateBy { it.key }
            val parsed = raw.split(",")
                .mapNotNull { byKey[it.trim()] }
                .distinct()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            return parsed + missing
        }

        fun serializeOrder(order: List<HomeSectionType>): String {
            val normalized = order.distinct() + DEFAULT_ORDER.filterNot { it in order }
            return normalized.joinToString(",") { it.key }
        }
    }
}

/**
 * 应用全局设置快照
 * - stationCountPrompted: 新安装时是否已询问过快递房数量
 * - notificationAccessPrompted: 是否已在首次引导中询问过通知读取权限
 * - showCainiaoAppIdentityBanner: 是否开启「菜鸟APP」快捷入口（默认开启）
 * - showCainiaoIdentityBanner: 是否开启「菜鸟身份码」Banner（默认关闭）
 * - showTaobaoIdentityBanner: 是否开启「淘宝身份码」Banner（默认开启）
 * - showPinduoduoIdentityBanner: 是否开启「拼多多取件码」Banner（默认开启）
 * - showJdIdentityBanner: 是否开启「京东身份码」Banner（默认开启）
 * - showJdOrderIdentityBanner: 是否开启「京东订单」Banner（默认关闭）
 * - showDouyinIdentityBanner: 是否开启「抖音订单」Banner（默认开启）
 * - useOriginalBrandIcons: 是否关闭菜鸟/京东图标右下角区分角标并共用原图标（默认关闭，即默认显示角标）
 * - homeSectionOrder: 首页「身份码/取件码」「取件码区域」「历史包裹」模块展示顺序
 */
data class AppSettings(
    val stationCountPrompted: Boolean = false,
    val notificationAccessPrompted: Boolean = false,
    val postNotificationsPrompted: Boolean = false,
    val showCainiaoAppIdentityBanner: Boolean = true,
    val showCainiaoIdentityBanner: Boolean = false,
    val showTaobaoIdentityBanner: Boolean = true,
    val showPinduoduoIdentityBanner: Boolean = true,
    val showJdIdentityBanner: Boolean = true,
    val showJdOrderIdentityBanner: Boolean = false,
    val showDouyinIdentityBanner: Boolean = true,
    val identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    val pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    val enableStationCollapse: Boolean = true,
    val enableStationMarkAll: Boolean = true,
    val showWidgetProductRemark: Boolean = true,
    val useOriginalBrandIcons: Boolean = false,
    val autoDeleteScreenshotAfterOcr: Boolean = false,
    val dailyRandomAppIcon: Boolean = false,
    val lastDailyIconRotateDate: String = "",
    val liveUpdateEnabled: Boolean = true,
    val liveUpdateMode: LiveUpdateMode = LiveUpdateMode.SCHEDULED,
    val liveUpdateStartMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE,
    val liveUpdateEndMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE,
    val liveUpdateDismissedWindowKey: String = "",
    val liveUpdateManualPinned: Boolean = false,
    val liveUpdateLockscreenPersistent: Boolean = true,
    val excludeFromRecents: Boolean = false,
    val localApiEnabled: Boolean = false,
    val homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    val stationRules: List<StationRule> = SettingsDataStore.defaultStationRules(),
    val excludedCodeTokens: List<String> = emptyList()
) {
    fun isIdentityCodeEnabled(type: IdentityCodeType): Boolean = when (type) {
        IdentityCodeType.CAINIAO_APP -> showCainiaoAppIdentityBanner
        IdentityCodeType.CAINIAO -> showCainiaoIdentityBanner
        IdentityCodeType.TAOBAO -> showTaobaoIdentityBanner
        IdentityCodeType.PINDUODUO -> showPinduoduoIdentityBanner
        IdentityCodeType.JD -> showJdIdentityBanner
        IdentityCodeType.JD_ORDER -> showJdOrderIdentityBanner
        IdentityCodeType.DOUYIN -> showDouyinIdentityBanner
    }

    fun enabledIdentityTypes(): List<IdentityCodeType> =
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder)
            .filter(::isIdentityCodeEnabled)
}

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rulesJson = prefs[KEY_STATION_RULES_JSON]
        val stationCountPrompted = prefs[KEY_STATION_COUNT_PROMPTED] ?: (rulesJson != null)
        val notificationAccessPrompted = prefs[KEY_NOTIFICATION_ACCESS_PROMPTED] ?: false
        val postNotificationsPrompted = prefs[KEY_POST_NOTIFICATIONS_PROMPTED] ?: false
        val showCainiaoApp = prefs[KEY_SHOW_CAINIAO_APP_IDENTITY] ?: true
        val showCainiao = prefs[KEY_SHOW_CAINIAO_IDENTITY] ?: false
        val showTaobao = prefs[KEY_SHOW_TAOBAO_IDENTITY] ?: true
        val showPinduoduo = prefs[KEY_SHOW_PINDUODUO_IDENTITY] ?: true
        val showJd = prefs[KEY_SHOW_JD_IDENTITY] ?: true
        val showJdOrder = prefs[KEY_SHOW_JD_ORDER_IDENTITY] ?: false
        val showDouyin = prefs[KEY_SHOW_DOUYIN_IDENTITY] ?: true
        val identityCodeOrder = parseIdentityCodeOrder(prefs[KEY_IDENTITY_CODE_ORDER])
        val pickupSortMode = PickupSortMode.fromKey(prefs[KEY_PICKUP_SORT_MODE])
        val enableStationCollapse = prefs[KEY_ENABLE_STATION_COLLAPSE] ?: true
        val enableStationMarkAll = prefs[KEY_ENABLE_STATION_MARK_ALL] ?: true
        val showWidgetProductRemark = prefs[KEY_SHOW_WIDGET_PRODUCT_REMARK] ?: true
        val useOriginalBrandIcons = prefs[KEY_USE_ORIGINAL_BRAND_ICONS] ?: false
        val autoDeleteScreenshotAfterOcr = prefs[KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR] ?: false
        val dailyRandomAppIcon = prefs[KEY_DAILY_RANDOM_APP_ICON] ?: false
        val lastDailyIconRotateDate = prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE].orEmpty()
        val liveUpdateEnabled = prefs[KEY_LIVE_UPDATE_ENABLED] ?: true
        val liveUpdateMode = LiveUpdateMode.fromKey(prefs[KEY_LIVE_UPDATE_MODE])
        val liveUpdateStartMinute = (prefs[KEY_LIVE_UPDATE_START_MINUTE] ?: DEFAULT_LIVE_UPDATE_START_MINUTE).coerceIn(0, 1439)
        val liveUpdateEndMinute = (prefs[KEY_LIVE_UPDATE_END_MINUTE] ?: DEFAULT_LIVE_UPDATE_END_MINUTE).coerceIn(0, 1439)
        val liveUpdateDismissedWindowKey = prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY].orEmpty()
        val liveUpdateManualPinned = prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] ?: false
        val liveUpdateLockscreenPersistent = prefs[KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT] ?: true
        val excludeFromRecents = prefs[KEY_EXCLUDE_FROM_RECENTS] ?: false
        val localApiEnabled = prefs[KEY_LOCAL_API_ENABLED] ?: false
        val homeSectionOrder = HomeSectionType.parseOrder(prefs[KEY_HOME_SECTION_ORDER])
        val stationRules = if (rulesJson.isNullOrBlank()) {
            defaultStationRules()
        } else {
            parseStationRulesJson(rulesJson)
        }
        val excludedCodeTokens = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])

        AppSettings(
            stationCountPrompted = stationCountPrompted,
            notificationAccessPrompted = notificationAccessPrompted,
            postNotificationsPrompted = postNotificationsPrompted,
            showCainiaoAppIdentityBanner = showCainiaoApp,
            showCainiaoIdentityBanner = showCainiao,
            showTaobaoIdentityBanner = showTaobao,
            showPinduoduoIdentityBanner = showPinduoduo,
            showJdIdentityBanner = showJd,
            showJdOrderIdentityBanner = showJdOrder,
            showDouyinIdentityBanner = showDouyin,
            identityCodeOrder = identityCodeOrder,
            pickupSortMode = pickupSortMode,
            enableStationCollapse = enableStationCollapse,
            enableStationMarkAll = enableStationMarkAll,
            showWidgetProductRemark = showWidgetProductRemark,
            useOriginalBrandIcons = useOriginalBrandIcons,
            autoDeleteScreenshotAfterOcr = autoDeleteScreenshotAfterOcr,
            dailyRandomAppIcon = dailyRandomAppIcon,
            lastDailyIconRotateDate = lastDailyIconRotateDate,
            liveUpdateEnabled = liveUpdateEnabled,
            liveUpdateMode = liveUpdateMode,
            liveUpdateStartMinute = liveUpdateStartMinute,
            liveUpdateEndMinute = liveUpdateEndMinute,
            liveUpdateDismissedWindowKey = liveUpdateDismissedWindowKey,
            liveUpdateManualPinned = liveUpdateManualPinned,
            liveUpdateLockscreenPersistent = liveUpdateLockscreenPersistent,
            excludeFromRecents = excludeFromRecents,
            localApiEnabled = localApiEnabled,
            homeSectionOrder = homeSectionOrder,
            stationRules = stationRules,
            excludedCodeTokens = excludedCodeTokens
        )
    }

    suspend fun setStationCountPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_COUNT_PROMPTED] = prompted
        }
    }

    suspend fun setNotificationAccessPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_ACCESS_PROMPTED] = prompted
        }
    }

    suspend fun setPostNotificationsPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_POST_NOTIFICATIONS_PROMPTED] = prompted
        }
    }

    suspend fun setLiveUpdateEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_ENABLED] = enabled
            if (!enabled) {
                prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = false
            } else {
                prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
            }
        }
    }

    suspend fun setLiveUpdateMode(mode: LiveUpdateMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_MODE] = mode.key
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
            if (mode == LiveUpdateMode.ALWAYS_ON) {
                prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = false
            }
        }
    }

    suspend fun setLiveUpdateSchedule(startMinute: Int, endMinute: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_START_MINUTE] = startMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_END_MINUTE] = endMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
        }
    }

    suspend fun setLiveUpdateDismissedWindowKey(windowKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = windowKey
        }
    }

    suspend fun setLiveUpdateManualPinned(pinned: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = pinned
        }
    }

    suspend fun setLiveUpdateLockscreenPersistent(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT] = enabled
        }
    }

    suspend fun setExcludeFromRecents(exclude: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EXCLUDE_FROM_RECENTS] = exclude
        }
    }

    suspend fun setLocalApiEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOCAL_API_ENABLED] = enabled
        }
    }

    /**
     * 根据用户首次安装时输入的快递房数量生成对应识别规则
     */
    suspend fun configureStationRulesByCount(count: Int) {
        val safeCount = count.coerceIn(1, 20)
        val rules = defaultStationRules(safeCount)
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(rules)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
        }
    }

    suspend fun setShowCainiaoAppIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_CAINIAO_APP_IDENTITY] = enabled
        }
    }

    suspend fun setShowCainiaoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_CAINIAO_IDENTITY] = enabled
        }
    }

    suspend fun setShowTaobaoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_TAOBAO_IDENTITY] = enabled
        }
    }

    suspend fun setShowPinduoduoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_PINDUODUO_IDENTITY] = enabled
        }
    }

    suspend fun setShowJdIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_JD_IDENTITY] = enabled
        }
    }

    suspend fun setShowJdOrderIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_JD_ORDER_IDENTITY] = enabled
        }
    }

    suspend fun setShowDouyinIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_DOUYIN_IDENTITY] = enabled
        }
    }

    suspend fun setHomeSectionOrder(order: List<HomeSectionType>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HOME_SECTION_ORDER] = HomeSectionType.serializeOrder(order)
        }
    }

    suspend fun setIdentityCodeOrder(order: List<IdentityCodeType>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IDENTITY_CODE_ORDER] = serializeIdentityCodeOrder(order)
        }
    }

    suspend fun setPickupSortMode(mode: PickupSortMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PICKUP_SORT_MODE] = mode.key
        }
    }

    suspend fun setEnableStationCollapse(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_STATION_COLLAPSE] = enabled
        }
    }

    suspend fun setEnableStationMarkAll(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_STATION_MARK_ALL] = enabled
        }
    }

    suspend fun setShowWidgetProductRemark(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_WIDGET_PRODUCT_REMARK] = enabled
        }
    }

    suspend fun setUseOriginalBrandIcons(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USE_ORIGINAL_BRAND_ICONS] = enabled
        }
    }

    suspend fun setAutoDeleteScreenshotAfterOcr(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR] = enabled
        }
    }

    suspend fun setDailyRandomAppIcon(enabled: Boolean, todayDate: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DAILY_RANDOM_APP_ICON] = enabled
            if (enabled && todayDate.isNotBlank()) {
                prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE] = todayDate
            }
        }
    }

    suspend fun markDailyIconRotated(todayDate: String) {
        if (todayDate.isBlank()) return
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE] = todayDate
        }
    }

    suspend fun updateStationRule(
        stationNumber: Int,
        displayName: String,
        badgeNumber: Int?,
        keywords: List<String>
    ) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val cleanedKeywords = keywords
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val validBadge = badgeNumber?.takeIf { it in 1..20 }
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    rule.copy(
                        displayName = displayName.trim().ifEmpty { "${stationNumber}号快递房" },
                        badgeNumber = validBadge,
                        keywords = cleanedKeywords
                    )
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    /**
     * 保存拖拽排序后的识别规则顺序
     */
    suspend fun reorderStationRules(orderedRules: List<StationRule>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(orderedRules)
        }
    }

    /**
     * 新增快递房规则（追加至末尾，支持自定义序号或留空实心圆）
     */
    suspend fun addStationRule(
        customName: String,
        badgeNumber: Int?,
        initialKeywords: List<String>
    ): Int {
        var assignedNum = 1
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val usedNumbers = currentRules.map { it.stationNumber }.toSet()
            assignedNum = if (badgeNumber != null && badgeNumber in 1..20 && badgeNumber !in usedNumbers) {
                badgeNumber
            } else {
                (1..100).firstOrNull { it !in usedNumbers }
                    ?: ((usedNumbers.maxOrNull() ?: 20) + 1)
            }

            val trimmedCustomName = customName.trim()
            val finalName = trimmedCustomName.ifEmpty { "${assignedNum}号快递房" }
            val validBadge = badgeNumber?.takeIf { it in 1..20 }
            val extractedNameNum = Regex("""^(\d{1,2})号""")
                .find(trimmedCustomName)
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
                ?.takeIf { it in 1..20 }
            val cleanedInitial = initialKeywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val mergedKeywords = when {
                cleanedInitial.isNotEmpty() -> cleanedInitial
                validBadge != null -> (listOf(finalName) + defaultKeywordsForNumber(validBadge)).distinct()
                extractedNameNum != null -> (listOf(finalName) + defaultKeywordsForNumber(extractedNameNum)).distinct()
                trimmedCustomName.isNotEmpty() -> listOf(finalName)
                else -> defaultKeywordsForNumber(assignedNum)
            }

            val updated = currentRules + StationRule(
                stationNumber = assignedNum,
                displayName = finalName,
                keywords = mergedKeywords,
                badgeNumber = validBadge
            )

            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
        return assignedNum
    }

    /**
     * 删除指定快递房规则
     */
    suspend fun removeStationRule(stationNumber: Int) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.filterNot { it.stationNumber == stationNumber }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun addKeywordToStation(stationNumber: Int, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    val newKeywords = (rule.keywords + trimmed).distinct()
                    rule.copy(keywords = newKeywords)
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun removeKeywordFromStation(stationNumber: Int, keyword: String) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    rule.copy(keywords = rule.keywords.filterNot { it.equals(keyword, ignoreCase = true) })
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun addExcludedCodeToken(rawToken: String): Boolean {
        val cleaned = normalizeExcludedToken(rawToken)
        if (cleaned.isEmpty()) return false
        var added = false
        context.dataStore.edit { prefs ->
            val current = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                prefs[KEY_EXCLUDED_CODE_TOKENS_JSON] = serializeExcludedCodeTokensJson(current + cleaned)
                added = true
            }
        }
        return added
    }

    suspend fun removeExcludedCodeToken(token: String) {
        context.dataStore.edit { prefs ->
            val current = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])
            val updated = current.filterNot { it.equals(token, ignoreCase = true) }
            prefs[KEY_EXCLUDED_CODE_TOKENS_JSON] = serializeExcludedCodeTokensJson(updated)
        }
    }

    suspend fun resetStationRulesToDefault() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_STATION_RULES_JSON)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
        }
    }

    /**
     * 导出当前识别规则为纯文本口令，方便复制分享给他人导入
     */
    fun exportStationRulesToken(rules: List<StationRule>): String {
        val json = serializeStationRulesJson(rules)
        return "【取件码识别规则】$json"
    }

    /**
     * 从剪贴板或纯文本口令导入识别规则，返回成功导入的快递房数量（失败返回 0）
     */
    suspend fun importStationRulesToken(rawText: String): Int {
        val parsed = parseStationRulesTokenStrict(rawText) ?: return 0

        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(parsed)
        }
        return parsed.size
    }

    companion object {
        const val DEFAULT_SMS_SCAN_DAYS = 7
        const val DEFAULT_LIVE_UPDATE_START_MINUTE = 17 * 60 + 30
        const val DEFAULT_LIVE_UPDATE_END_MINUTE = 22 * 60

        private val KEY_STATION_COUNT_PROMPTED = booleanPreferencesKey("station_count_prompted")
        private val KEY_NOTIFICATION_ACCESS_PROMPTED = booleanPreferencesKey("notification_access_prompted_v1")
        private val KEY_POST_NOTIFICATIONS_PROMPTED = booleanPreferencesKey("post_notifications_prompted_v1")
        private val KEY_SHOW_CAINIAO_APP_IDENTITY = booleanPreferencesKey("show_cainiao_app_identity_banner")
        private val KEY_SHOW_CAINIAO_IDENTITY = booleanPreferencesKey("show_cainiao_identity_banner")
        private val KEY_SHOW_TAOBAO_IDENTITY = booleanPreferencesKey("show_taobao_identity_banner")
        private val KEY_SHOW_PINDUODUO_IDENTITY = booleanPreferencesKey("show_pinduoduo_identity_banner")
        private val KEY_SHOW_JD_IDENTITY = booleanPreferencesKey("show_jd_identity_banner")
        private val KEY_SHOW_JD_ORDER_IDENTITY = booleanPreferencesKey("show_jd_order_identity_banner")
        private val KEY_SHOW_DOUYIN_IDENTITY = booleanPreferencesKey("show_douyin_identity_banner")
        private val KEY_IDENTITY_CODE_ORDER = stringPreferencesKey("identity_code_order_v1")
        private val KEY_HOME_SECTION_ORDER = stringPreferencesKey("home_section_order_v1")
        private val KEY_PICKUP_SORT_MODE = stringPreferencesKey("pickup_sort_mode_v1")
        private val KEY_ENABLE_STATION_COLLAPSE = booleanPreferencesKey("enable_station_collapse")
        private val KEY_ENABLE_STATION_MARK_ALL = booleanPreferencesKey("enable_station_mark_all")
        private val KEY_SHOW_WIDGET_PRODUCT_REMARK = booleanPreferencesKey("show_widget_product_remark")
        private val KEY_USE_ORIGINAL_BRAND_ICONS = booleanPreferencesKey("use_original_brand_icons")
        private val KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR = booleanPreferencesKey("auto_delete_screenshot_after_ocr_v1")
        private val KEY_DAILY_RANDOM_APP_ICON = booleanPreferencesKey("daily_random_app_icon_v1")
        private val KEY_LAST_DAILY_ICON_ROTATE_DATE = stringPreferencesKey("last_daily_icon_rotate_date_v1")
        private val KEY_LIVE_UPDATE_ENABLED = booleanPreferencesKey("live_update_enabled_v1")
        private val KEY_LIVE_UPDATE_MODE = stringPreferencesKey("live_update_mode_v1")
        private val KEY_LIVE_UPDATE_START_MINUTE = intPreferencesKey("live_update_start_minute_v1")
        private val KEY_LIVE_UPDATE_END_MINUTE = intPreferencesKey("live_update_end_minute_v1")
        private val KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY = stringPreferencesKey("live_update_dismissed_window_key_v1")
        private val KEY_LIVE_UPDATE_MANUAL_PINNED = booleanPreferencesKey("live_update_manual_pinned_v1")
        private val KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT = booleanPreferencesKey("live_update_lockscreen_persistent_v1")
        private val KEY_EXCLUDE_FROM_RECENTS = booleanPreferencesKey("exclude_from_recents_v1")
        private val KEY_LOCAL_API_ENABLED = booleanPreferencesKey("local_api_enabled_v1")
        private val KEY_STATION_RULES_JSON = stringPreferencesKey("station_rules_json_v4")
        private val KEY_EXCLUDED_CODE_TOKENS_JSON = stringPreferencesKey("excluded_code_tokens_json_v1")

        internal fun normalizeExcludedToken(raw: String): String {
            val cleaned = raw.replace('\r', ' ').replace('\n', ' ').trim()
            if (cleaned.isEmpty()) return ""
            val sb = StringBuilder(cleaned.length)
            for (ch in cleaned) {
                val mapped = when (ch) {
                    in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                    in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                    in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                    '－' -> '-'
                    else -> ch
                }
                sb.append(mapped)
            }
            return sb.toString().take(32)
        }

        internal fun serializeExcludedCodeTokensJson(tokens: List<String>): String {
            val seen = hashSetOf<String>()
            val cleanedList = mutableListOf<String>()
            tokens.forEach { raw ->
                val cleaned = normalizeExcludedToken(raw)
                if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                    cleanedList.add(cleaned)
                }
            }
            return cleanedList.joinToString("\n")
        }

        internal fun parseExcludedCodeTokensJson(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            val trimmed = raw.trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                return try {
                    val array = JSONArray(trimmed)
                    val result = mutableListOf<String>()
                    val seen = hashSetOf<String>()
                    for (i in 0 until array.length()) {
                        val cleaned = normalizeExcludedToken(array.optString(i).orEmpty())
                        if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                            result.add(cleaned)
                        }
                    }
                    result
                } catch (_: Exception) {
                    emptyList()
                }
            }
            val result = mutableListOf<String>()
            val seen = hashSetOf<String>()
            trimmed.split("\n").forEach { line ->
                val cleaned = normalizeExcludedToken(line)
                if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                    result.add(cleaned)
                }
            }
            return result
        }

        internal fun normalizeIdentityCodeOrder(order: List<IdentityCodeType>): List<IdentityCodeType> {
            val distinct = order.distinct()
            val missing = IdentityCodeType.entries.filterNot { it in distinct }
            return distinct + missing
        }

        internal fun parseIdentityCodeOrder(raw: String?): List<IdentityCodeType> {
            if (raw.isNullOrBlank()) return IdentityCodeType.entries
            val byName = IdentityCodeType.entries.associateBy { it.name }
            val parsed = raw.split(",")
                .mapNotNull { byName[it.trim()] }
            return normalizeIdentityCodeOrder(parsed)
        }

        internal fun serializeIdentityCodeOrder(order: List<IdentityCodeType>): String =
            normalizeIdentityCodeOrder(order).joinToString(",") { it.name }

        private val CHINESE_NUMERALS = mapOf(
            1 to "一",
            2 to "二",
            3 to "三",
            4 to "四",
            5 to "五",
            6 to "六",
            7 to "七",
            8 to "八",
            9 to "九",
            10 to "十",
            11 to "十一",
            12 to "十二",
            13 to "十三",
            14 to "十四",
            15 to "十五",
            16 to "十六",
            17 to "十七",
            18 to "十八",
            19 to "十九",
            20 to "二十"
        )

        fun defaultKeywordsForNumber(num: Int): List<String> {
            val cn = CHINESE_NUMERALS[num]
            return buildList {
                add("${num}号快递房")
                add("${num}号房")
                add("${num}号驿站")
                add("${num}号快递点")
                add("${num}号快递站")
                add("${num}号快递超市")
                add("${num}号菜鸟驿站")
                add("${num}号菜鸟")
                add("${num}号代收点")
                add("${num}号服务点")
                add("${num}号站点")
                add("${num}号站")
                add("${num}号快递柜")
                add("${num}号柜")
                add("${num}号丰巢")
                add("${num}号兔喜")
                if (cn != null) {
                    add("${cn}号快递房")
                    add("${cn}号房")
                    add("${cn}号驿站")
                    add("${cn}号快递点")
                    add("${cn}号快递站")
                }
            }
        }

        fun defaultStationRules(count: Int = 8): List<StationRule> {
            val safeCount = count.coerceIn(1, 20)
            return (1..safeCount).map { num ->
                StationRule(
                    stationNumber = num,
                    displayName = "${num}号快递房",
                    keywords = defaultKeywordsForNumber(num),
                    badgeNumber = num
                )
            }
        }

        private fun serializeStationRulesJson(rules: List<StationRule>): String {
            val array = JSONArray()
            for (rule in rules) {
                val obj = JSONObject()
                obj.put("stationNumber", rule.stationNumber)
                obj.put("displayName", rule.displayName)
                if (rule.badgeNumber != null) {
                    obj.put("badgeNumber", rule.badgeNumber)
                } else {
                    obj.put("badgeNumber", JSONObject.NULL)
                }
                val kwArray = JSONArray()
                rule.keywords.forEach { kwArray.put(it) }
                obj.put("keywords", kwArray)
                array.put(obj)
            }
            return array.toString()
        }

        /**
         * 严格解析识别规则口令文本：不合法或无有效规则时返回 null（绝不误覆盖为默认规则）
         */
        fun parseStationRulesTokenStrict(rawText: String): List<StationRule>? {
            val trimmed = rawText.trim()
            val startIdx = trimmed.indexOf('[')
            val endIdx = trimmed.lastIndexOf(']')
            if (startIdx < 0 || endIdx <= startIdx) return null
            val jsonPart = trimmed.substring(startIdx, endIdx + 1)
            return parseStationRulesJsonOrNull(jsonPart)?.takeIf { it.isNotEmpty() }
        }

        private fun parseStationRulesJsonOrNull(json: String): List<StationRule>? {
            return try {
                val parsedList = mutableListOf<StationRule>()
                val seenNumbers = hashSetOf<Int>()
                val array = JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: return null
                    val num = obj.optInt("stationNumber", 0)
                    if (num in 1..100 && seenNumbers.add(num)) {
                        val name = obj.optString("displayName", "").trim().ifEmpty { "${num}号快递房" }
                        val badgeNumber = if (obj.has("badgeNumber")) {
                            if (obj.isNull("badgeNumber")) null
                            else obj.optInt("badgeNumber", num).takeIf { it in 1..20 }
                        } else {
                            num.takeIf { it in 1..20 }
                        }
                        val kwArray = obj.optJSONArray("keywords")
                        val kws = mutableListOf<String>()
                        if (kwArray != null) {
                            for (j in 0 until kwArray.length()) {
                                val kw = kwArray.optString(j)?.trim().orEmpty()
                                if (kw.isNotEmpty()) kws.add(kw)
                            }
                        }
                        parsedList.add(
                            StationRule(
                                stationNumber = num,
                                displayName = name,
                                keywords = kws.distinct(),
                                badgeNumber = badgeNumber
                            )
                        )
                    }
                }
                // 保持用户拖拽排序后的顺序，不再强制按 stationNumber 排序
                parsedList
            } catch (_: Exception) {
                null
            }
        }

        private fun parseStationRulesJson(json: String): List<StationRule> {
            return parseStationRulesJsonOrNull(json) ?: defaultStationRules()
        }
    }
}
