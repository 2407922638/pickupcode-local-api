package io.github.mashirojkb.pickupcode.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 取件码本地数据库实体
 */
@Entity(
    tableName = "pickup_items",
    indices = [
        Index(value = ["code", "station_number", "created_at"]),
        Index(value = ["is_picked_up", "created_at"])
    ]
)
data class PickupItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "code")
    val code: String,

    /** 1~100 代表自定义快递房编号；0 代表 ？待分类 */
    @ColumnInfo(name = "station_number")
    val stationNumber: Int = 0,

    /** 原始识别到的驿站/快递房文本 */
    @ColumnInfo(name = "station_raw_name")
    val stationRawName: String = "",

    /** 预留字段（已不再展示快递品牌别名） */
    @ColumnInfo(name = "express_company")
    val expressCompany: String = "",

    /** 商品名称（用户点击备注或从短信中提取） */
    @ColumnInfo(name = "product_name")
    val productName: String = "",

    /** 是否由用户手动编辑过商品名称 */
    @ColumnInfo(name = "is_custom_remark")
    val isCustomRemark: Boolean = false,

    /** 原始短信全文（点击卡片右侧竖点按钮弹窗核对） */
    @ColumnInfo(name = "raw_message")
    val rawMessage: String,

    /** 消息来源："SMS" | "NOTIFICATION" | "MANUAL" */
    @ColumnInfo(name = "source")
    val source: String = SOURCE_SMS,

    /** 短信发送方号码 */
    @ColumnInfo(name = "sender_or_package")
    val senderOrPackage: String = "",

    /** 是否已确认取件（已取件记录永久保存在本地历史包裹中，自动扫描短信时跳过已取记录） */
    @ColumnInfo(name = "is_picked_up")
    val isPickedUp: Boolean = false,

    /** 确认已取件的时间戳 */
    @ColumnInfo(name = "picked_up_at")
    val pickedUpAt: Long? = null,

    /** 记录创建/短信接收时间戳 */
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    /** 最后更新时间戳 */
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SOURCE_SMS = "SMS"
        const val SOURCE_NOTIFICATION = "NOTIFICATION"
        const val SOURCE_MANUAL = "MANUAL"
        const val STATION_MANUAL_LOCK_TAG = "[MANUAL_STATION]"

        private sealed interface NaturalSortToken : Comparable<NaturalSortToken> {
            val typeRank: Int

            data class Number(val normalizedDigits: String) : NaturalSortToken {
                override val typeRank: Int = 0
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Number) return typeRank.compareTo(other.typeRank)
                    val lenCmp = normalizedDigits.length.compareTo(other.normalizedDigits.length)
                    if (lenCmp != 0) return lenCmp
                    return normalizedDigits.compareTo(other.normalizedDigits)
                }
            }

            data class Letter(val upperText: String) : NaturalSortToken {
                override val typeRank: Int = 1
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Letter) return typeRank.compareTo(other.typeRank)
                    return upperText.compareTo(other.upperText)
                }
            }

            data class Other(val text: String) : NaturalSortToken {
                override val typeRank: Int = 2
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Other) return typeRank.compareTo(other.typeRank)
                    return text.compareTo(other.text)
                }
            }
        }

        private fun normalizeAsciiForSort(ch: Char): Char = when (ch) {
            in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
            in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
            in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
            else -> ch
        }

        private fun isCodeSortSeparator(ch: Char): Boolean =
            ch.isWhitespace() || ch == '-' || ch == '_' || ch == '.' || ch == '/' ||
                ch == '—' || ch == '–' || ch == '·' || ch == '－'

        private fun tokenizeCodeForSort(code: String): List<NaturalSortToken> {
            val tokens = ArrayList<NaturalSortToken>()
            var index = 0
            val length = code.length
            while (index < length) {
                val ch = normalizeAsciiForSort(code[index])
                if (isCodeSortSeparator(ch)) {
                    index++
                    continue
                }
                when {
                    ch in '0'..'9' -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (c !in '0'..'9') break
                            sb.append(c)
                            index++
                        }
                        val normalized = sb.toString().trimStart('0').ifEmpty { "0" }
                        tokens.add(NaturalSortToken.Number(normalized))
                    }
                    ch in 'A'..'Z' || ch in 'a'..'z' -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (c !in 'A'..'Z' && c !in 'a'..'z') break
                            sb.append(c.uppercaseChar())
                            index++
                        }
                        tokens.add(NaturalSortToken.Letter(sb.toString()))
                    }
                    else -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (isCodeSortSeparator(c) || c in '0'..'9' || c in 'A'..'Z' || c in 'a'..'z') {
                                break
                            }
                            sb.append(c)
                            index++
                        }
                        tokens.add(NaturalSortToken.Other(sb.toString()))
                    }
                }
            }
            return tokens
        }

        /**
         * 自然顺序比较两个取件码：
         * - 逐段拆分数字段与字母段（忽略连字符、空白等分隔符）
         * - 数字段按真实数值从小到大（如 2 < 11 < 100，支持任意长度无溢出）
         * - 字母段按 A-Z 顺序（忽略大小写）
         * - 同位置数字段排在字母段前（如 2-1-5 < 11-1-2 < A2-1-5 < A11-1-2 < B1-1-1）
         */
        fun compareCodesNaturally(codeA: String, codeB: String): Int {
            val tokensA = tokenizeCodeForSort(codeA)
            val tokensB = tokenizeCodeForSort(codeB)
            val minSize = minOf(tokensA.size, tokensB.size)
            for (i in 0 until minSize) {
                val cmp = tokensA[i].compareTo(tokensB[i])
                if (cmp != 0) return cmp
            }
            if (tokensA.size != tokensB.size) {
                return tokensA.size.compareTo(tokensB.size)
            }
            val ignoreCaseCmp = codeA.compareTo(codeB, ignoreCase = true)
            if (ignoreCaseCmp != 0) return ignoreCaseCmp
            return codeA.compareTo(codeB)
        }

        /**
         * 同一快递房内取件码按 A-Z 字母序与数字大小自然排序（11 > 2）
         */
        val NaturalCodeComparator: Comparator<PickupItemEntity> = Comparator { a, b ->
            compareCodesNaturally(a.code, b.code)
        }

        /**
         * 按到站时间（收到短信的时间）从新到旧排序
         */
        val ArrivalTimeComparator: Comparator<PickupItemEntity> =
            compareByDescending<PickupItemEntity> { it.createdAt }
                .thenByDescending { it.id }

        /**
         * 根据用户设置的排序方式对同一快递房内的取件码进行排序：
         * - NAME_ASC：按名称（A~Z + 数字大小，如 11 > 2）自然升序
         * - ARRIVAL_TIME：按收到短信时间从新到旧
         */
        fun sortItems(
            items: List<PickupItemEntity>,
            sortMode: PickupSortMode
        ): List<PickupItemEntity> {
            if (items.size <= 1) return items
            return when (sortMode) {
                PickupSortMode.NAME_ASC -> items.sortedWith(NaturalCodeComparator)
                PickupSortMode.ARRIVAL_TIME -> items.sortedWith(ArrivalTimeComparator)
            }
        }

        fun stationCircleSymbolFor(number: Int): String = when (number) {
            in 1..20 -> (0x2460 + number - 1).toChar().toString() // ① ~ ⑳
            else -> "？"
        }
    }
}
