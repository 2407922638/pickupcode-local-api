package io.github.mashirojkb.pickupcode.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.theme.buildAndroidAppleContinuousRectPath
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ShareStationGroup(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val circleSymbol: String,
    val displayName: String,
    val items: List<PickupItemEntity>
)

/**
 * 与主界面 Theme.kt / LiquidGlass.kt / StationGroupCard.kt 像素同源的 Apple iOS 26 浅色/深色色板
 */
internal data class ShareImagePalette(
    val backgroundColor: Int,
    val cardFillColor: Int,
    val cardBorderColor: Int,
    val titleColor: Int,
    val stationTitleColor: Int,
    val codeColor: Int,
    val remarkColor: Int,
    val headerPillBgColor: Int,
    val headerPillTextColor: Int,
    val countPillBgColor: Int,
    val countPillTextColor: Int
)

object PickupShareHelper {

    internal fun resolveSharePalette(isDark: Boolean): ShareImagePalette =
        if (isDark) {
            ShareImagePalette(
                backgroundColor = 0xFF000000.toInt(),
                cardFillColor = 0xFF1C1C1E.toInt(),
                cardBorderColor = 0x16FFFFFF,
                titleColor = 0xFFFFFFFF.toInt(),
                stationTitleColor = 0xFFFFFFFF.toInt(),
                codeColor = 0xFFFFFFFF.toInt(),
                remarkColor = 0xFF98989F.toInt(),
                headerPillBgColor = 0xFF173054.toInt(),
                headerPillTextColor = 0xFFD6E8FF.toInt(),
                countPillBgColor = 0xFF2C2C2E.toInt(),
                countPillTextColor = 0xFFD1D1D6.toInt()
            )
        } else {
            ShareImagePalette(
                backgroundColor = 0xFFF2F2F7.toInt(),
                cardFillColor = 0xFFFFFFFF.toInt(),
                cardBorderColor = 0x0E1C1C1E,
                titleColor = 0xFF1C1C1E.toInt(),
                stationTitleColor = 0xFF1C1C1E.toInt(),
                codeColor = 0xFF1C1C1E.toInt(),
                remarkColor = 0xFF636366.toInt(),
                headerPillBgColor = 0xFFE5F1FF.toInt(),
                headerPillTextColor = 0xFF007AFF.toInt(),
                countPillBgColor = 0xFFF2F2F7.toInt(),
                countPillTextColor = 0xFF48484A.toInt()
            )
        }

    fun groupItemsForShare(
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        sortMode: PickupSortMode = PickupSortMode.NAME_ASC
    ): List<ShareStationGroup> {
        val rulesByNum = stationRules.associateBy { it.stationNumber }
        val orderMap = stationRules.mapIndexed { index, rule -> rule.stationNumber to index }.toMap()

        return items
            .filter { !it.isPickedUp }
            .groupBy { it.stationNumber }
            .entries
            .sortedBy { (stationNum, _) ->
                if (stationNum == 0) -1
                else orderMap[stationNum] ?: (1000 + stationNum)
            }
            .map { (stationNum, groupItems) ->
                val rule = rulesByNum[stationNum]
                val displayName = if (stationNum > 0) {
                    rule?.displayName ?: "${stationNum}号快递房"
                } else {
                    "待分类快递房"
                }
                ShareStationGroup(
                    stationNumber = stationNum,
                    badgeNumber = null,
                    circleSymbol = "",
                    displayName = displayName,
                    items = PickupItemEntity.sortItems(
                        items = groupItems,
                        sortMode = sortMode
                    )
                )
            }
    }

    internal fun resolveShareDpScale(bitmapWidthPx: Int, screenWidthDp: Float): Float {
        val safeScreenWidthDp = if (screenWidthDp.isFinite() && screenWidthDp > 0f) {
            screenWidthDp.coerceIn(340f, 430f)
        } else {
            360f
        }
        return bitmapWidthPx.toFloat() / safeScreenWidthDp
    }

    suspend fun launchImageShare(
        context: Context,
        items: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        includeRemarks: Boolean,
        sortMode: PickupSortMode = PickupSortMode.NAME_ASC
    ): Boolean = withContext(Dispatchers.IO) {
        val groups = groupItemsForShare(items, stationRules, sortMode)
        if (groups.isEmpty()) return@withContext false

        val metrics = context.resources.displayMetrics
        val screenWidthDp = if (metrics.density > 0f) {
            metrics.widthPixels / metrics.density
        } else {
            360f
        }
        val uiModeNight = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = uiModeNight == Configuration.UI_MODE_NIGHT_YES

        val uri = try {
            val bitmap = renderShareBitmap(
                groups = groups,
                includeRemarks = includeRemarks,
                screenWidthDp = screenWidthDp,
                isDark = isDark
            )
            try {
                val cacheDir = File(context.cacheDir, "shared_images").apply {
                    mkdirs()
                    listFiles()?.forEach { oldFile ->
                        if (oldFile.isFile) oldFile.delete()
                    }
                }
                val file = File(cacheDir, "pickup_codes_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } finally {
                bitmap.recycle()
            }
        } catch (_: Throwable) {
            null
        } ?: return@withContext false

        withContext(Dispatchers.Main) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "取件码清单图片", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "分享取件码图片").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(chooser)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun renderShareBitmap(
        groups: List<ShareStationGroup>,
        includeRemarks: Boolean,
        screenWidthDp: Float = 360f,
        isDark: Boolean = false
    ): Bitmap {
        // 严格对齐主界面 Apple iOS 26 Inset Grouped 视觉语言（浅/深色自动跟随系统）：
        // - 纯净系统分组背景（#F2F2F7 / #000000），无渐变光晕；
        // - 纯净分组外卡（#FFFFFF / #1C1C1E，22dp 连续超椭圆圆角 + 0.6dp 发丝描边）；
        // - 左侧 4dp×18dp 快递房识别色标 + 粗体站名 + 右侧中性件数胶囊；
        // - 卡片内无双层套盒、无灰色分隔条，直接以舒适留白排布特粗等宽取件码与备注。
        val palette = resolveSharePalette(isDark)
        val width = 1080
        val dp = resolveShareDpScale(width, screenWidthDp)
        val outerPad = 16f * dp
        val cardWidth = width - outerPad * 2f
        val headerHeight = 40f * dp
        val headerGap = 14f * dp
        val groupGap = 12f * dp
        val cardTopPad = 13f * dp
        val groupHeaderH = 32f * dp
        val groupHeaderBottomGap = 8f * dp
        val cardBottomPad = 12f * dp
        val itemRowGap = 10f * dp

        val totalCount = groups.sumOf { it.items.size }

        fun rowHeightFor(item: PickupItemEntity): Float {
            return if (includeRemarks && item.productName.isNotBlank()) 50f * dp else 32f * dp
        }

        var contentHeight = outerPad + headerHeight + headerGap
        groups.forEachIndexed { idx, group ->
            if (idx > 0) contentHeight += groupGap
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowGap
            contentHeight += cardTopPad + groupHeaderH + groupHeaderBottomGap + itemsHeight + cardBottomPad
        }
        contentHeight += outerPad

        val height = contentHeight.toInt().coerceAtLeast((150f * dp).toInt())
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 纯净 Apple System Grouped Background
        canvas.drawColor(palette.backgroundColor)

        // 顶部标题栏（对齐 HomeTopHeader 极简高对比样式）
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.titleColor
            textSize = 25f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12.5f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }

        val headerLeft = outerPad + 2f * dp
        val headerRight = width - outerPad - 2f * dp
        val titleCenterY = outerPad + headerHeight / 2f
        val titleBaseY = titleCenterY - (titlePaint.descent() + titlePaint.ascent()) / 2f
        canvas.drawText("待取快递清单", headerLeft, titleBaseY, titlePaint)

        val countLabel = "共 $totalCount 件"
        val countTextW = pillTextPaint.measureText(countLabel)
        val countPillPadX = 12f * dp
        val countPillW = countTextW + countPillPadX * 2f
        val countPillH = 28f * dp
        val countPillRect = RectF(
            headerRight - countPillW,
            titleCenterY - countPillH / 2f,
            headerRight,
            titleCenterY + countPillH / 2f
        )
        pillBgPaint.color = palette.headerPillBgColor
        canvas.drawRoundRect(countPillRect, countPillH / 2f, countPillH / 2f, pillBgPaint)
        pillTextPaint.color = palette.headerPillTextColor
        val pillBaseY = countPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
        canvas.drawText(countLabel, countPillRect.left + countPillPadX, pillBaseY, pillTextPaint)

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = palette.cardFillColor
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f * dp
            color = palette.cardBorderColor
        }
        val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val stationTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.stationTitleColor
            textSize = 16f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.codeColor
            textSize = 23f * dp
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.03f
            fontFeatureSettings = "tnum"
        }
        val remarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.remarkColor
            textSize = 13f * dp
        }

        val outerCornerPx = 22f * dp
        val halfStroke = cardBorderPaint.strokeWidth * 0.5f

        var cursorY = outerPad + headerHeight + headerGap
        groups.forEach { group ->
            val accentColor = stationAccentColor(group.stationNumber, isDark = isDark).toArgb()
            val itemsHeight = group.items.sumOf { rowHeightFor(it).toDouble() }.toFloat() +
                (group.items.size - 1).coerceAtLeast(0) * itemRowGap
            val cardH = cardTopPad + groupHeaderH + groupHeaderBottomGap + itemsHeight + cardBottomPad

            val cardPath = buildAndroidAppleContinuousRectPath(
                left = outerPad,
                top = cursorY,
                right = outerPad + cardWidth,
                bottom = cursorY + cardH,
                cornerRadiusPx = outerCornerPx
            )
            val borderPath = buildAndroidAppleContinuousRectPath(
                left = outerPad + halfStroke,
                top = cursorY + halfStroke,
                right = outerPad + cardWidth - halfStroke,
                bottom = cursorY + cardH - halfStroke,
                cornerRadiusPx = (outerCornerPx - halfStroke).coerceAtLeast(0f)
            )
            canvas.drawPath(cardPath, cardFillPaint)
            canvas.drawPath(borderPath, cardBorderPaint)

            // 快递房标题行：左侧 4dp×18dp 纵向胶囊色标 + 粗体名称 + 右侧中性灰件数胶囊（与 StationGroupCard 一致）
            val headerCenterY = cursorY + cardTopPad + groupHeaderH / 2f
            val spineLeft = outerPad + 14f * dp
            val spineW = 4f * dp
            val spineH = 18f * dp
            val spineRect = RectF(
                spineLeft,
                headerCenterY - spineH / 2f,
                spineLeft + spineW,
                headerCenterY + spineH / 2f
            )
            spinePaint.color = accentColor
            canvas.drawRoundRect(spineRect, spineW / 2f, spineW / 2f, spinePaint)

            val countText = "${group.items.size} 件"
            pillTextPaint.textSize = 11.5f * dp
            val groupPillPadX = 8f * dp
            val groupPillW = pillTextPaint.measureText(countText) + groupPillPadX * 2f
            val groupPillH = 22f * dp
            val groupPillRight = outerPad + cardWidth - 14f * dp
            val groupPillRect = RectF(
                groupPillRight - groupPillW,
                headerCenterY - groupPillH / 2f,
                groupPillRight,
                headerCenterY + groupPillH / 2f
            )
            pillBgPaint.color = palette.countPillBgColor
            canvas.drawRoundRect(groupPillRect, groupPillH / 2f, groupPillH / 2f, pillBgPaint)
            pillTextPaint.color = palette.countPillTextColor
            val gpBaseY = groupPillRect.centerY() - (pillTextPaint.descent() + pillTextPaint.ascent()) / 2f
            canvas.drawText(countText, groupPillRect.left + groupPillPadX, gpBaseY, pillTextPaint)

            val titleStartX = spineRect.right + 8f * dp
            val maxTitleW = (groupPillRect.left - titleStartX - 8f * dp).coerceAtLeast(80f * dp)
            val ellipsizedStation = TextUtils.ellipsize(
                group.displayName,
                stationTitlePaint,
                maxTitleW,
                TextUtils.TruncateAt.END
            ).toString()
            val stBaseY = headerCenterY - (stationTitlePaint.descent() + stationTitlePaint.ascent()) / 2f
            canvas.drawText(ellipsizedStation, titleStartX, stBaseY, stationTitlePaint)

            // 取件码清爽直排（无双层嵌套框、无灰色分隔条）
            var rowY = cursorY + cardTopPad + groupHeaderH + groupHeaderBottomGap
            val rowLeft = outerPad + 16f * dp
            val rowRight = outerPad + cardWidth - 16f * dp
            val maxCodeWidth = (rowRight - rowLeft).coerceAtLeast(120f * dp)

            group.items.forEach { item ->
                val rh = rowHeightFor(item)
                val showRemark = includeRemarks && item.productName.isNotBlank()

                codePaint.textSize = when {
                    item.code.length >= 14 -> 19f * dp
                    item.code.length >= 11 -> 21f * dp
                    else -> 23f * dp
                }
                val codeText = TextUtils.ellipsize(
                    item.code,
                    codePaint,
                    maxCodeWidth,
                    TextUtils.TruncateAt.END
                ).toString()

                val codeCenterY = if (showRemark) rowY + 15f * dp else rowY + rh * 0.5f
                val codeBaseY = codeCenterY - (codePaint.descent() + codePaint.ascent()) / 2f
                canvas.drawText(codeText, rowLeft, codeBaseY, codePaint)

                if (showRemark) {
                    val ellipsizedRemark = TextUtils.ellipsize(
                        item.productName,
                        remarkPaint,
                        maxCodeWidth,
                        TextUtils.TruncateAt.END
                    ).toString()
                    val remarkCenterY = rowY + 38f * dp
                    val remarkBaseY = remarkCenterY - (remarkPaint.descent() + remarkPaint.ascent()) / 2f
                    canvas.drawText(ellipsizedRemark, rowLeft, remarkBaseY, remarkPaint)
                }

                rowY += rh + itemRowGap
            }

            cursorY += cardH + groupGap
        }

        return bitmap
    }
}
