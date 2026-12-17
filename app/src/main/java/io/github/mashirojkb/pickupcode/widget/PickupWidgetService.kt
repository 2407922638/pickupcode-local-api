package io.github.mashirojkb.pickupcode.widget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

internal enum class WidgetRowPosition {
    SINGLE,
    GROUP_TOP,
    GROUP_MIDDLE,
    GROUP_BOTTOM
}

/**
 * 与主界面 Color.kt `stationAccentColor` 完全一致的 8 组快递房色板索引：
 * 0 = 待分类琥珀黄；1..7 = 蓝/绿/橙/靛/青/紫/红循环映射
 */
internal fun resolveWidgetStationColorBucket(badgeOrStationNumber: Int): Int {
    if (badgeOrStationNumber <= 0) return 0
    return (badgeOrStationNumber - 1) % 7 + 1
}

internal data class WidgetDisplayRow(
    val id: Long,
    val stationHeaderText: String,
    val code: String,
    val productName: String,
    val groupCount: Int = 1,
    val position: WidgetRowPosition = WidgetRowPosition.SINGLE,
    val colorBucket: Int = 1
) {
    val stableCollectionId: Long
        get() = (id shl 6) or
            ((if (productName.isNotBlank()) 1L else 0L) shl 5) or
            ((colorBucket and 0x7).toLong() shl 2) or
            position.ordinal.toLong()
}

internal data class WidgetSnapshot(
    val totalPendingCount: Int,
    val rows: List<WidgetDisplayRow>,
    val showCainiaoApp: Boolean = true,
    val showCainiao: Boolean = false,
    val showTaobao: Boolean = true,
    val showPinduoduo: Boolean = true,
    val showJd: Boolean = true,
    val showJdOrder: Boolean = false,
    val showDouyin: Boolean = true,
    val useOriginalBrandIcons: Boolean = false,
    val identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries
) {
    fun enabledIdentityTypes(): List<IdentityCodeType> =
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder).filter { type ->
            when (type) {
                IdentityCodeType.CAINIAO_APP -> showCainiaoApp
                IdentityCodeType.CAINIAO -> showCainiao
                IdentityCodeType.TAOBAO -> showTaobao
                IdentityCodeType.PINDUODUO -> showPinduoduo
                IdentityCodeType.JD -> showJd
                IdentityCodeType.JD_ORDER -> showJdOrder
                IdentityCodeType.DOUYIN -> showDouyin
            }
        }
}

internal data class WidgetTwoColumnRow(
    val left: WidgetDisplayRow,
    val right: WidgetDisplayRow?
) {
    val stableCollectionId: Long
        get() = (left.stableCollectionId shl 1) xor ((right?.stableCollectionId ?: 0L) * 1315423911L)
}

internal fun buildTwoColumnWidgetRows(rows: List<WidgetDisplayRow>): List<WidgetTwoColumnRow> {
    if (rows.isEmpty()) return emptyList()
    val paired = ArrayList<WidgetTwoColumnRow>((rows.size + 1) / 2)
    var index = 0
    while (index < rows.size) {
        paired.add(
            WidgetTwoColumnRow(
                left = rows[index],
                right = rows.getOrNull(index + 1)
            )
        )
        index += 2
    }
    return paired
}

private const val MAX_WIDGET_ROWS = 100
internal const val EXTRA_WIDGET_TWO_COLUMN = "extra_widget_two_column"

/**
 * 将按快递房分好组的待取包裹转换为桌面小组件无缝合并卡片行列表：
 * - 单件快递房使用 SINGLE（四角圆角独立卡）
 * - 多件快递房首行使用 GROUP_TOP（展示快递房标题与件数徽章 + 首条取件码）
 * - 中间行使用 GROUP_MIDDLE，末行使用 GROUP_BOTTOM（底部圆角封口）
 * - 若命中 maxRows 截断上限，自动将最后一条可见行收敛为 SINGLE 或 GROUP_BOTTOM 避免开底
 */
internal fun buildGroupedWidgetRows(
    groupedStations: List<Pair<String, List<PickupItemEntity>>>,
    maxRows: Int = MAX_WIDGET_ROWS,
    showProductRemark: Boolean = true,
    colorKeyResolver: (PickupItemEntity) -> Int = { it.stationNumber }
): List<WidgetDisplayRow> {
    if (maxRows <= 0) return emptyList()
    val result = mutableListOf<WidgetDisplayRow>()
    for ((stationLabel, sortedItems) in groupedStations) {
        if (sortedItems.isEmpty()) continue
        val remaining = maxRows - result.size
        if (remaining <= 0) break

        val totalGroupCount = sortedItems.size
        val visibleItems = if (sortedItems.size > remaining) {
            sortedItems.take(remaining)
        } else {
            sortedItems
        }
        val visibleCount = visibleItems.size
        val groupColorBucket = resolveWidgetStationColorBucket(colorKeyResolver(visibleItems.first()))
        for (index in visibleItems.indices) {
            val item = visibleItems[index]
            val position = when {
                visibleCount == 1 -> WidgetRowPosition.SINGLE
                index == 0 -> WidgetRowPosition.GROUP_TOP
                index == visibleCount - 1 -> WidgetRowPosition.GROUP_BOTTOM
                else -> WidgetRowPosition.GROUP_MIDDLE
            }
            result.add(
                WidgetDisplayRow(
                    id = item.id,
                    stationHeaderText = stationLabel,
                    code = item.code,
                    productName = if (showProductRemark) item.productName else "",
                    groupCount = totalGroupCount,
                    position = position,
                    colorBucket = groupColorBucket
                )
            )
        }
    }
    return result
}

internal suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot =
    withContext(Dispatchers.IO) {
        val app = context.applicationContext as? PickupApplication
            ?: return@withContext WidgetSnapshot(0, emptyList())
        try {
            val allItems = app.repository.allItemsFlow.first().filter { !it.isPickedUp }
            val totalCount = allItems.size
            val settings = app.repository.settingsFlow.first()
            val rulesByNum = settings.stationRules.associateBy { it.stationNumber }
            val orderMap = settings.stationRules.mapIndexed { idx, r -> r.stationNumber to idx }.toMap()

            val sortedGroups = allItems
                .groupBy { it.stationNumber }
                .entries
                .sortedBy { (stationNum, _) ->
                    if (stationNum == 0) -1
                    else orderMap[stationNum] ?: (1000 + stationNum)
                }
                .map { (stationNum, groupItems) ->
                    val rule = rulesByNum[stationNum]
                    val stationLabel = if (stationNum > 0) {
                        rule?.displayName ?: "${stationNum}号快递房"
                    } else {
                        "待分类快递房"
                    }
                    stationLabel to PickupItemEntity.sortItems(
                        items = groupItems,
                        sortMode = settings.pickupSortMode
                    )
                }

            val rows = buildGroupedWidgetRows(
                groupedStations = sortedGroups,
                maxRows = MAX_WIDGET_ROWS,
                showProductRemark = settings.showWidgetProductRemark,
                colorKeyResolver = { item ->
                    if (item.stationNumber > 0) item.stationNumber else 0
                }
            )
            WidgetSnapshot(
                totalPendingCount = totalCount,
                rows = rows,
                showCainiaoApp = settings.showCainiaoAppIdentityBanner,
                showCainiao = settings.showCainiaoIdentityBanner,
                showTaobao = settings.showTaobaoIdentityBanner,
                showPinduoduo = settings.showPinduoduoIdentityBanner,
                showJd = settings.showJdIdentityBanner,
                showJdOrder = settings.showJdOrderIdentityBanner,
                showDouyin = settings.showDouyinIdentityBanner,
                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                identityCodeOrder = settings.identityCodeOrder
            )
        } catch (_: Exception) {
            WidgetSnapshot(0, emptyList())
        }
    }

/**
 * 为桌面小组件 RemoteViews 文本施加跨进程可序列化的 StyleSpan(Typeface.BOLD)：
 * 搭配 XML `textFontWeight` 双重保障，确保在各厂商桌面与第三方系统自定义字体下仍与 APP 主界面加粗视觉一致。
 */
internal fun boldWidgetText(text: String): CharSequence {
    if (text.isEmpty()) return text
    return SpannableString(text).apply {
        setSpan(StyleSpan(Typeface.BOLD), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

private fun widgetStationSpineDrawable(colorBucket: Int): Int = when (colorBucket) {
    0 -> R.drawable.widget_station_spine_c0
    1 -> R.drawable.widget_station_spine_c1
    2 -> R.drawable.widget_station_spine_c2
    3 -> R.drawable.widget_station_spine_c3
    4 -> R.drawable.widget_station_spine_c4
    5 -> R.drawable.widget_station_spine_c5
    6 -> R.drawable.widget_station_spine_c6
    else -> R.drawable.widget_station_spine_c7
}

internal fun resolveStandardWidgetCodeFontSizeDp(code: String): Float = when {
    code.length >= 14 -> 15f
    code.length >= 11 -> 16.5f
    else -> 18f
}

internal fun resolveCompactWidgetCodeFontSizeDp(code: String): Float = when {
    code.length >= 14 -> 13f
    code.length >= 11 -> 14.5f
    else -> 16f
}

/**
 * 无商品备注时的光学垂直居中补偿（dp）：
 * 抵消大写字母/数字缺少 descender 带来的视觉上浮，并与上方快递房抬头拉开舒适呼吸感。
 */
internal fun resolveWidgetCodeOpticalTopPaddingDp(
    hasRemark: Boolean,
    isTwoColumn: Boolean
): Float = when {
    hasRemark -> 0f
    isTwoColumn -> 2f
    else -> 1.5f
}

private fun dpToPx(context: Context, dp: Float): Int =
    (dp * context.resources.displayMetrics.density + 0.5f).toInt()

internal fun buildTwoColumnWidgetItemRemoteViews(
    context: Context,
    pairRow: WidgetTwoColumnRow
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_pickup_item_two_col)

    bindTwoColumnCardSlot(
        context = context,
        views = views,
        row = pairRow.left,
        cardId = R.id.widget_left_card,
        stationBarId = R.id.widget_left_station_bar,
        stationTextId = R.id.widget_left_station,
        codeTextId = R.id.widget_left_code,
        productTextId = R.id.widget_left_product,
        doneBtnId = R.id.widget_left_btn_done
    )

    val rightRow = pairRow.right
    if (rightRow != null) {
        views.setViewVisibility(R.id.widget_right_card, View.VISIBLE)
        bindTwoColumnCardSlot(
            context = context,
            views = views,
            row = rightRow,
            cardId = R.id.widget_right_card,
            stationBarId = R.id.widget_right_station_bar,
            stationTextId = R.id.widget_right_station,
            codeTextId = R.id.widget_right_code,
            productTextId = R.id.widget_right_product,
            doneBtnId = R.id.widget_right_btn_done
        )
    } else {
        views.setViewVisibility(R.id.widget_right_card, View.INVISIBLE)
    }

    return views
}

private fun bindTwoColumnCardSlot(
    context: Context,
    views: RemoteViews,
    row: WidgetDisplayRow,
    cardId: Int,
    stationBarId: Int,
    stationTextId: Int,
    codeTextId: Int,
    productTextId: Int,
    doneBtnId: Int
) {
    views.setImageViewResource(stationBarId, widgetStationSpineDrawable(row.colorBucket))
    views.setTextViewText(stationTextId, boldWidgetText(row.stationHeaderText))
    views.setTextViewTextSize(stationTextId, TypedValue.COMPLEX_UNIT_DIP, 11.5f)

    val hasRemark = row.productName.isNotBlank()
    val codeFontSizeDp = resolveCompactWidgetCodeFontSizeDp(row.code)
    views.setTextViewText(codeTextId, boldWidgetText(row.code))
    views.setTextViewTextSize(codeTextId, TypedValue.COMPLEX_UNIT_DIP, codeFontSizeDp)
    val opticalTopPx = dpToPx(
        context,
        resolveWidgetCodeOpticalTopPaddingDp(hasRemark = hasRemark, isTwoColumn = true)
    )
    views.setViewPadding(codeTextId, 0, opticalTopPx, 0, 0)
    views.setTextViewText(doneBtnId, boldWidgetText("已取"))
    views.setTextViewTextSize(doneBtnId, TypedValue.COMPLEX_UNIT_DIP, 10.5f)

    if (hasRemark) {
        views.setTextViewText(productTextId, row.productName.trim())
        views.setTextViewTextSize(productTextId, TypedValue.COMPLEX_UNIT_DIP, 11f)
        views.setViewVisibility(productTextId, View.VISIBLE)
    } else {
        views.setViewVisibility(productTextId, View.GONE)
    }

    val openFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, false)
    }
    views.setOnClickFillInIntent(cardId, openFillIn)

    val doneFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, true)
    }
    views.setOnClickFillInIntent(doneBtnId, doneFillIn)
}

internal fun buildCompactWidgetItemRemoteViews(
    context: Context,
    row: WidgetDisplayRow
): RemoteViews {
    val layoutRes = when (row.position) {
        WidgetRowPosition.SINGLE -> R.layout.widget_pickup_item_compact_single
        WidgetRowPosition.GROUP_TOP -> R.layout.widget_pickup_item_compact_top
        WidgetRowPosition.GROUP_MIDDLE -> R.layout.widget_pickup_item_compact_middle
        WidgetRowPosition.GROUP_BOTTOM -> R.layout.widget_pickup_item_compact_bottom
    }
    val views = RemoteViews(context.packageName, layoutRes)

    // 3×2 / 3×3 单列同快递房合并卡片：仅在 SINGLE / GROUP_TOP 展示快递房抬头与件数，右侧统一圆形 ✓ 核销按钮
    if (row.position == WidgetRowPosition.SINGLE || row.position == WidgetRowPosition.GROUP_TOP) {
        views.setImageViewResource(R.id.widget_item_station_bar, widgetStationSpineDrawable(row.colorBucket))
        views.setTextViewText(R.id.widget_item_station, boldWidgetText(row.stationHeaderText))
        views.setTextViewTextSize(R.id.widget_item_station, TypedValue.COMPLEX_UNIT_DIP, 11.5f)
        views.setTextViewText(R.id.widget_item_group_count, boldWidgetText("${row.groupCount} 件"))
        views.setTextViewTextSize(R.id.widget_item_group_count, TypedValue.COMPLEX_UNIT_DIP, 11f)
    }

    val hasRemark = row.productName.isNotBlank()
    val codeFontSizeDp = resolveCompactWidgetCodeFontSizeDp(row.code)
    views.setTextViewText(R.id.widget_item_code, boldWidgetText(row.code))
    views.setTextViewTextSize(R.id.widget_item_code, TypedValue.COMPLEX_UNIT_DIP, codeFontSizeDp)
    val opticalTopPx = dpToPx(
        context,
        resolveWidgetCodeOpticalTopPaddingDp(hasRemark = hasRemark, isTwoColumn = false)
    )
    views.setViewPadding(R.id.widget_item_code, 0, opticalTopPx, 0, 0)
    views.setTextViewText(R.id.widget_item_btn_done, boldWidgetText("已取"))
    views.setTextViewTextSize(R.id.widget_item_btn_done, TypedValue.COMPLEX_UNIT_DIP, 11f)

    if (hasRemark) {
        views.setTextViewText(R.id.widget_item_product, row.productName.trim())
        views.setTextViewTextSize(R.id.widget_item_product, TypedValue.COMPLEX_UNIT_DIP, 11f)
        views.setViewVisibility(R.id.widget_item_product, View.VISIBLE)
    } else {
        views.setViewVisibility(R.id.widget_item_product, View.GONE)
    }

    val openFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, false)
    }
    views.setOnClickFillInIntent(R.id.widget_item_root, openFillIn)

    val doneFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, true)
    }
    views.setOnClickFillInIntent(R.id.widget_item_btn_done, doneFillIn)

    return views
}

class PickupWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val isTwoColumn = intent.getBooleanExtra(EXTRA_WIDGET_TWO_COLUMN, true)
        return PickupRemoteViewsFactory(applicationContext, isTwoColumn = isTwoColumn)
    }
}

private class PickupRemoteViewsFactory(
    private val context: Context,
    private val isTwoColumn: Boolean = true
) : RemoteViewsService.RemoteViewsFactory {

    private var singleRows: List<WidgetDisplayRow> = emptyList()
    private var twoColRows: List<WidgetTwoColumnRow> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        val loaded = runBlocking(Dispatchers.IO) {
            loadWidgetSnapshot(context).rows
        }
        if (isTwoColumn) {
            twoColRows = buildTwoColumnWidgetRows(loaded)
            singleRows = emptyList()
        } else {
            singleRows = loaded
            twoColRows = emptyList()
        }
    }

    override fun onDestroy() {
        singleRows = emptyList()
        twoColRows = emptyList()
    }

    override fun getCount(): Int = if (isTwoColumn) twoColRows.size else singleRows.size

    override fun getViewAt(position: Int): RemoteViews? {
        return if (isTwoColumn) {
            val pairRow = twoColRows.getOrNull(position) ?: return null
            buildTwoColumnWidgetItemRemoteViews(context, pairRow)
        } else {
            val row = singleRows.getOrNull(position) ?: return null
            buildCompactWidgetItemRemoteViews(context, row)
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = if (isTwoColumn) 1 else WidgetRowPosition.entries.size

    override fun getItemId(position: Int): Long = if (isTwoColumn) {
        twoColRows.getOrNull(position)?.stableCollectionId ?: position.toLong()
    } else {
        singleRows.getOrNull(position)?.stableCollectionId ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
