package io.github.mashirojkb.pickupcode

import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupMessageParserTest {

    private val defaultRules = SettingsDataStore.defaultStationRules()

    @Test
    fun `rejects verification codes and completed or marketing messages`() {
        val verificationSms = "【淘宝】您的验证码为 392014，请勿泄露给他人。"
        val signedSms = "【菜鸟驿站】您的包裹（取件码 1-2-3045）已出库，已签收完成，感谢使用。"
        val marketingSms = "【京东】双11优惠券即将到期，快来直播间抢购！"

        assertTrue(PickupMessageParser.parse(verificationSms, defaultRules).isEmpty())
        assertTrue(PickupMessageParser.parse(signedSms, defaultRules).isEmpty())
        assertTrue(PickupMessageParser.parse(marketingSms, defaultRules).isEmpty())
    }

    @Test
    fun `splits multi-code sms into independent pickup records`() {
        val multiCodeSms = "【菜鸟驿站】凭取件码 1-2-3045、102-2-3046 或 J8-5-1008 到3号房取件，营业时间08:30-21:00。"
        val results = PickupMessageParser.parse(multiCodeSms, defaultRules)

        assertEquals(3, results.size)
        assertEquals(listOf("1-2-3045", "102-2-3046", "J8-5-1008"), results.map { it.code })
        assertTrue(results.all { it.stationNumber == 3 })
    }

    @Test
    fun `matches custom station keyword aliases and respects deleted stations`() {
        val customRules = defaultRules
            .filterNot { it.stationNumber == 7 }
            .map { rule ->
                if (rule.stationNumber == 1) {
                    rule.copy(keywords = rule.keywords + listOf("西区菜鸟", "一食堂旁"))
                } else {
                    rule
                }
            }

        val sms1 = "【中通快递】您的包裹已到西区菜鸟，请凭取件码 A12-3098 及时取件。"
        val results1 = PickupMessageParser.parse(sms1, customRules)
        assertEquals(1, results1.size)
        assertEquals("A12-3098", results1[0].code)
        assertEquals(1, results1[0].stationNumber)
        assertEquals("西区菜鸟", results1[0].stationRawName)

        // 7号房被删除后不再匹配为 7
        val sms7 = "您的包裹已到7号快递房，请凭取件码 9-1-4022 领取。"
        val results7 = PickupMessageParser.parse(sms7, customRules)
        assertEquals(1, results7.size)
        assertEquals(0, results7[0].stationNumber)
    }

    @Test
    fun `extracts product name when explicitly present`() {
        val smsText = "您购买的【高数教材同济第八版】已到达2号快递房，请凭提货码 6-3-1024 前往领取。"
        val results = PickupMessageParser.parse(
            rawText = smsText,
            stationRules = defaultRules
        )

        assertEquals(1, results.size)
        assertEquals("6-3-1024", results[0].code)
        assertEquals(2, results[0].stationNumber)
        assertEquals("高数教材同济第八版", results[0].productName)
    }

    @Test
    fun `assigns station 0 when station is unclassified`() {
        val sms = "【极兔速递】您的包裹已到学校南门服务点，请凭取件码 9-1-4022 领取，详询13800138000。"
        val results = PickupMessageParser.parse(sms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("9-1-4022", results[0].code)
        assertEquals(0, results[0].stationNumber)
    }

    @Test
    fun `matches station via custom badgeNumber`() {
        val customRules = listOf(
            io.github.mashirojkb.pickupcode.data.local.StationRule(
                stationNumber = 1,
                displayName = "自定义驿站",
                keywords = listOf("自定义驿站"),
                badgeNumber = 4
            )
        )
        val sms = "您的包裹已到4号快递房，请凭取件码 2-1-8844 领取。"
        val results = PickupMessageParser.parse(sms, customRules)

        assertEquals(1, results.size)
        assertEquals(1, results[0].stationNumber)
    }

    @Test
    fun `sorts pickup codes naturally by shelf and layer numbers`() {
        val codes = listOf("100-1-1", "30-3-2", "2-1-5", "94-3-2", "1-4-10")
        val items = codes.map {
            io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
                code = it,
                stationNumber = 1,
                rawMessage = it
            )
        }
        val sortedCodes = items
            .sortedWith(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.NaturalCodeComparator)
            .map { it.code }

        assertEquals(listOf("1-4-10", "2-1-5", "30-3-2", "94-3-2", "100-1-1"), sortedCodes)
    }

    @Test
    fun `sorts alphanumeric pickup codes naturally by A to Z and numeric value`() {
        val codes = listOf(
            "B1-2-1001",
            "A11-1-2",
            "2-B-1",
            "J8-5-1008",
            "11-1-2",
            "a2-1-5",
            "10A-1-1",
            "2-1-5",
            "Z1-1-1",
            "10-2-5",
            "2-A-5",
            "A-2-1001",
            "A-11-1001",
            "10B-1-1",
            "1-4-10"
        )
        val items = codes.map {
            io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
                code = it,
                stationNumber = 1,
                rawMessage = it
            )
        }
        val sortedCodes = items
            .sortedWith(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.NaturalCodeComparator)
            .map { it.code }

        assertEquals(
            listOf(
                "1-4-10",
                "2-1-5",
                "2-A-5",
                "2-B-1",
                "10-2-5",
                "10A-1-1",
                "10B-1-1",
                "11-1-2",
                "a2-1-5",
                "A-2-1001",
                "A11-1-2",
                "A-11-1001",
                "B1-2-1001",
                "J8-5-1008",
                "Z1-1-1"
            ),
            sortedCodes
        )

        // 验证核心规则：11 > 2、A < B、忽略大小写与严格反对称
        assertTrue(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally("2-1-5", "11-1-2") < 0)
        assertTrue(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally("A2-1-5", "A11-1-2") < 0)
        assertTrue(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally("A11-1-2", "B1-1-1") < 0)
        assertTrue(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally("B1-1-1", "A11-1-2") > 0)
        assertEquals(0, io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally("A2-1-5", "A2-1-5"))
    }

    @Test
    fun `parses multiline sms with cross-line locker pickup code`() {
        val lockerSms = """
            丰巢快递柜
            取件码
            839201
            凭此码开箱取件
        """.trimIndent()
        val lockerResults = PickupMessageParser.parse(lockerSms, defaultRules)
        assertEquals(listOf("839201"), lockerResults.map { it.code })
    }

    @Test
    fun `provides default rules for stations 1 through 8`() {
        assertEquals((1..8).toList(), defaultRules.map { it.stationNumber })
        assertEquals((1..8).map { "${it}号快递房" }, defaultRules.map { it.displayName })

        val sms4 = PickupMessageParser.parse("您的包裹已到4号快递房，凭取件码 3-1-2088 取件。", defaultRules)
        val sms8 = PickupMessageParser.parse("【菜鸟】请凭取件码 8-2-9012 前往8号房领取。", defaultRules)

        assertEquals(4, sms4.single().stationNumber)
        assertEquals(8, sms8.single().stationNumber)
    }

    @Test
    fun `groups and naturally sorts pickup items for share image export`() {
        val now = System.currentTimeMillis()
        val items = listOf(
            io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
                id = 1L,
                code = "10-1-2",
                stationNumber = 1,
                productName = "数据线",
                rawMessage = "",
                createdAt = now
            ),
            io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
                id = 2L,
                code = "2-1-5",
                stationNumber = 1,
                productName = "",
                rawMessage = "",
                createdAt = now
            ),
            io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
                id = 3L,
                code = "8-1-1",
                stationNumber = 1,
                isPickedUp = true,
                rawMessage = "",
                createdAt = now
            )
        )
        val groups = io.github.mashirojkb.pickupcode.util.PickupShareHelper.groupItemsForShare(items, defaultRules)

        assertEquals(1, groups.size)
        assertEquals("1号快递房", groups[0].displayName)
        assertEquals("", groups[0].circleSymbol)
        assertEquals(listOf("2-1-5", "10-1-2"), groups[0].items.map { it.code })
        assertEquals("数据线", groups[0].items[1].productName)
        assertEquals(3.0f, io.github.mashirojkb.pickupcode.util.PickupShareHelper.resolveShareDpScale(1080, 360f), 0.001f)
        assertEquals(1080f / 412f, io.github.mashirojkb.pickupcode.util.PickupShareHelper.resolveShareDpScale(1080, 412f), 0.001f)
    }

    @Test
    fun `masks chinese dates and quantities without misreading them as pickup codes`() {
        val sms = "【菜鸟驿站】您的2件包裹于2026年11月17日到3号房，请于11月19日前24小时内凭取件码 5-2-8019 取件，超时2026号柜不收费。"
        val results = PickupMessageParser.parse(sms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("5-2-8019", results[0].code)
        assertEquals(3, results[0].stationNumber)
    }

    @Test
    fun `does not confuse large locker or room numbers with contextual pickup codes`() {
        val sms = "【丰巢】请凭取件码 682914 到1024号柜领取，共1件包裹，营业时间08:00-22:00。"
        val results = PickupMessageParser.parse(sms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("682914", results[0].code)
    }

    @Test
    fun `matches extended station keywords and chinese numerals up to 20`() {
        val rules15 = SettingsDataStore.defaultStationRules(15)
        val sms12 = "您的包裹已放至十二号快递点，请凭自提码 4-1-9023 及时取件。"
        val sms15 = "【兔喜】已入库15号快递超市，提取码 A8-3021 请及时领取。"
        val smsHash = "已到达3#快递房，货架号 2-3-1180 请及时自提。"

        val r12 = PickupMessageParser.parse(sms12, rules15)
        val r15 = PickupMessageParser.parse(sms15, rules15)
        val rHash = PickupMessageParser.parse(smsHash, rules15)

        assertEquals(12, r12.single().stationNumber)
        assertEquals("4-1-9023", r12.single().code)
        assertEquals(15, r15.single().stationNumber)
        assertEquals("A8-3021", r15.single().code)
        assertEquals(3, rHash.single().stationNumber)
        assertEquals("2-3-1180", rHash.single().code)
    }

    @Test
    fun `prevents numeric prefix collision such as station 12 matching station 2`() {
        val smsPrefix = "您的包裹已到达12号快递房，请凭取件码 7-2-6610 领取。"
        val resultsPrefix = PickupMessageParser.parse(smsPrefix, defaultRules) // defaultRules only has 1..8
        assertEquals(1, resultsPrefix.size)
        assertEquals("7-2-6610", resultsPrefix[0].code)
        assertEquals(0, resultsPrefix[0].stationNumber)

        val smsSuffix = "您的包裹已到达快递房12，请凭取件码 7-2-6611 领取。"
        val resultsSuffix = PickupMessageParser.parse(smsSuffix, defaultRules)
        assertEquals(1, resultsSuffix.size)
        assertEquals("7-2-6611", resultsSuffix[0].code)
        assertEquals(0, resultsSuffix[0].stationNumber)

        val smsChinese = "您的包裹已到达十二号快递房，请凭取件码 7-2-6612 领取。"
        val resultsChinese = PickupMessageParser.parse(smsChinese, defaultRules)
        assertEquals(1, resultsChinese.size)
        assertEquals("7-2-6612", resultsChinese[0].code)
        assertEquals(0, resultsChinese[0].stationNumber)
    }

    @Test
    fun `extracts bracketed and quoted pickup codes`() {
        val sms1 = "【丰巢】您的包裹已投递，请凭取件码【682914】到1号快递房领取。"
        val sms2 = "【兔喜】包裹已到2号房，提货码「520131」请及时自提。"
        val sms3 = "【菜鸟驿站】请凭开箱码(889900)到快递柜取件。"

        val r1 = PickupMessageParser.parse(sms1, defaultRules)
        val r2 = PickupMessageParser.parse(sms2, defaultRules)
        val r3 = PickupMessageParser.parse(sms3, defaultRules)

        assertEquals(listOf("682914"), r1.map { it.code })
        assertEquals(1, r1.single().stationNumber)
        assertEquals(listOf("520131"), r2.map { it.code })
        assertEquals(2, r2.single().stationNumber)
        assertEquals(listOf("889900"), r3.map { it.code })
    }

    @Test
    fun `extracts multi-bracketed, semicolon-separated, locker-password, and full-width codes`() {
        val multiBracketSms = "【丰巢】您的2件包裹已入柜，请凭取件码【682914】、【682915】到1号丰巢领取。"
        val semicolonSms = "【菜鸟驿站】凭取件码 520314；520315 到3号快递房领取。"
        val lockerPwdSms = "【丰巢】您的快件已存入2号丰巢快递柜，请凭密码839204取件。"
        val fullWidthSms = "【菜鸟驿站】您的包裹已到4号房，请凭取件码 Ａ１－３０４８ 领取。"
        val adjacentUnitSms = "【菜鸟驿站】凭取件码1-2-3045件已到5号快递房，请及时取件（1001室）。"
        val bankPwdSms = "【银行通知】您的交易密码已重置，凭新支付密码839204办理业务。"

        val rMultiBracket = PickupMessageParser.parse(multiBracketSms, defaultRules)
        val rSemicolon = PickupMessageParser.parse(semicolonSms, defaultRules)
        val rLockerPwd = PickupMessageParser.parse(lockerPwdSms, defaultRules)
        val rFullWidth = PickupMessageParser.parse(fullWidthSms, defaultRules)
        val rAdjacent = PickupMessageParser.parse(adjacentUnitSms, defaultRules)

        assertEquals(listOf("682914", "682915"), rMultiBracket.map { it.code })
        assertEquals(1, rMultiBracket.first().stationNumber)
        assertEquals(listOf("520314", "520315"), rSemicolon.map { it.code })
        assertEquals(3, rSemicolon.first().stationNumber)
        assertEquals(listOf("839204"), rLockerPwd.map { it.code })
        assertEquals(2, rLockerPwd.single().stationNumber)
        assertEquals(listOf("A1-3048"), rFullWidth.map { it.code })
        assertEquals(4, rFullWidth.single().stationNumber)
        assertEquals(listOf("1-2-3045"), rAdjacent.map { it.code })
        assertEquals(5, rAdjacent.single().stationNumber)
        assertTrue(PickupMessageParser.parse(bankPwdSms, defaultRules).isEmpty())
    }

    @Test
    fun `parses duoduo pickup sms with qr mention and normalizes mms timestamps and reused picked-up codes`() {
        val duoduoSms =
            "【多多代收点】包裹已到东门快递服务点2号房，取货码12-3-4008。到店扫“取货二维码”，线上查询更方便！地址：某校区东门2号房快递服务中心"
        val results = PickupMessageParser.parse(duoduoSms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("12-3-4008", results[0].code)
        assertEquals(2, results[0].stationNumber)

        // MMS 秒级时间戳归一化为毫秒，毫秒级保持不变
        val fallbackNow = 1_764_000_000_000L
        assertEquals(1_764_000_000_000L, io.github.mashirojkb.pickupcode.data.repository.PickupRepository.normalizeProviderTimestampMillis(1_764_000_000L, fallbackNow))
        assertEquals(1_764_000_000_123L, io.github.mashirojkb.pickupcode.data.repository.PickupRepository.normalizeProviderTimestampMillis(1_764_000_000_123L, fallbackNow))
        assertEquals(fallbackNow, io.github.mashirojkb.pickupcode.data.repository.PickupRepository.normalizeProviderTimestampMillis(0L, fallbackNow))

        // 重扫旧已取短信必须跳过，取件之后到达的新同码短信允许重新入库
        val pickedUpAt = 1_764_000_000_000L
        assertTrue(io.github.mashirojkb.pickupcode.data.repository.PickupRepository.shouldSkipPickedUpDuplicate(pickedUpAt - 3_600_000L, pickedUpAt))
        assertTrue(io.github.mashirojkb.pickupcode.data.repository.PickupRepository.shouldSkipPickedUpDuplicate(pickedUpAt + 30_000L, pickedUpAt))
        assertEquals(false, io.github.mashirojkb.pickupcode.data.repository.PickupRepository.shouldSkipPickedUpDuplicate(pickedUpAt + 120_000L, pickedUpAt))
    }

    @Test
    fun `parses multi-parenthesized codes, full-width station names, and isolates old picked-up rescan from new pending parcel`() {
        val multiParenSms = "【丰巢】请凭取件码(682914)、(682915)到２号快递房领取。"
        val results = PickupMessageParser.parse(multiParenSms, defaultRules)
        assertEquals(listOf("682914", "682915"), results.map { it.code })
        assertEquals(2, results.first().stationNumber)

        val fullWidthChineseParenSms = "【兔喜】凭取件码（520131）、（520132）到３号房取件。"
        val r2 = PickupMessageParser.parse(fullWidthChineseParenSms, defaultRules)
        assertEquals(listOf("520131", "520132"), r2.map { it.code })
        assertEquals(3, r2.first().stationNumber)

        // 当同取件码历史包裹已取，且后续又有同码新待取包裹时，重扫旧短信必须命中旧已取记录并跳过，不能污染新待取包裹
        val day1Ts = 1_764_000_000_000L
        val day1PickedAt = day1Ts + 3_600_000L
        val day3Ts = day1Ts + 2 * 86_400_000L
        val oldPickedUpRow = io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
            id = 10L,
            code = "1-2-3045",
            stationNumber = 1,
            productName = "旧包裹",
            rawMessage = "old",
            isPickedUp = true,
            pickedUpAt = day1PickedAt,
            createdAt = day1Ts
        )
        val newPendingRow = io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
            id = 20L,
            code = "1-2-3045",
            stationNumber = 1,
            productName = "",
            rawMessage = "new",
            isPickedUp = false,
            pickedUpAt = null,
            createdAt = day3Ts
        )
        // DAO 按 created_at DESC 返回：[newPendingRow, oldPickedUpRow]
        val candidatesDesc = listOf(newPendingRow, oldPickedUpRow)

        // 重扫 Day 1 旧短信 -> 必须优先命中 oldPickedUpRow（已取件跳过），绝不能匹配到 newPendingRow
        val matchForOldSms = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.resolveDuplicateMatch(
            recentCandidates = candidatesDesc,
            parsedStationNumber = 1,
            messageTimestamp = day1Ts
        )
        assertEquals(oldPickedUpRow.id, matchForOldSms?.id)
        assertTrue(matchForOldSms?.isPickedUp == true)

        // 重扫 Day 3 新短信 -> 必须命中 newPendingRow 用于合并更新
        val matchForNewSms = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.resolveDuplicateMatch(
            recentCandidates = candidatesDesc,
            parsedStationNumber = 1,
            messageTimestamp = day3Ts
        )
        assertEquals(newPendingRow.id, matchForNewSms?.id)
        assertEquals(false, matchForNewSms?.isPickedUp)

        // 满 7 天后再次收到同取件码新短信（即使 7 天前旧包裹尚未点已取或已取无时间戳），必须返回 null 作为新快递正常录入
        val day10Ts = day3Ts + io.github.mashirojkb.pickupcode.data.repository.PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val matchAfterSevenDays = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.resolveDuplicateMatch(
            recentCandidates = candidatesDesc,
            parsedStationNumber = 1,
            messageTimestamp = day10Ts
        )
        assertEquals(null, matchAfterSevenDays)
    }

    @Test
    fun `diagnoses rule simulation and suggests station keywords accurately`() {
        val rules = listOf(
            io.github.mashirojkb.pickupcode.data.local.StationRule(
                stationNumber = 2,
                displayName = "2号驿站",
                keywords = listOf("南门菜鸟驿站", "2号房")
            )
        )

        // 1. 命中自定义关键词
        val matched = PickupMessageParser.diagnose(
            "【菜鸟驿站】您的包裹已到南门菜鸟驿站，请凭取件码 38-6-4013 领取。",
            rules
        )
        assertEquals(io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus.MATCHED, matched.status)
        assertEquals(listOf("38-6-4013"), matched.codes)
        assertEquals(2, matched.stationNumber)
        assertEquals("南门菜鸟驿站", matched.matchedKeyword)
        assertEquals(false, matched.matchedByBuiltinRegex)

        // 2. 未命中关键词归入待分类，同时自动推荐驿站关键词（绝不包含取件码）
        val unclassified = PickupMessageParser.diagnose(
            "【北苑自提站】包裹已放至北苑东门丰巢柜，取件码 882310 请及时领取。",
            rules
        )
        assertEquals(io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus.MATCHED, unclassified.status)
        assertEquals(0, unclassified.stationNumber)
        assertEquals(listOf("882310"), unclassified.codes)
        assertTrue(unclassified.suggestedKeywords.any { it.contains("丰巢柜") || it.contains("北苑") })
        assertTrue(unclassified.suggestedKeywords.none { it == "882310" })

        // 3. 验证码被精准诊断过滤
        val verification = PickupMessageParser.diagnose("【某平台】您的登录验证码是 682914，请勿泄露。", rules)
        assertEquals(
            io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus.FILTERED_VERIFICATION,
            verification.status
        )
    }

    @Test
    fun `ignores hyphenated station addresses via fallback strategy B, address masking, and custom excluded tokens`() {
        // 1. 策略 A 命中取件码时，策略 B 不再误抓驿站地址里的带横杠门牌（如 24-101）
        val smsWithExplicitCode = "【驿小哥】您的包裹已到达阳光花园24-101，请凭取件码 8-2-1024 及时领取。"
        val r1 = PickupMessageParser.parse(smsWithExplicitCode, defaultRules)
        assertEquals(listOf("8-2-1024"), r1.map { it.code })

        // 2. 即使短信无“取件码”关键字必须走策略 B 兜底，地址前缀/后缀门牌掩码也能精准屏蔽 24-101 而不误伤真实货架码
        val smsFallbackSuffix = "【驿小哥】您的包裹已放至24-101号铺，货架 3-2-1048 请及时到2号房领取。"
        val r2 = PickupMessageParser.parse(smsFallbackSuffix, defaultRules)
        assertEquals(listOf("3-2-1048"), r2.map { it.code })
        assertEquals(2, r2.single().stationNumber)

        val smsFallbackPrefix = "【驿小哥】地址：学府路24-101，包裹已入库 12-4-2088 请尽快自提。"
        val r3 = PickupMessageParser.parse(smsFallbackPrefix, defaultRules)
        assertEquals(listOf("12-4-2088"), r3.map { it.code })

        // 3. 快递房自定义关键词含 "-"（如 "24-101"）时，自动归类到该快递房且不把 "24-101" 当取件码
        val stationWithHyphenKeyword = listOf(
            io.github.mashirojkb.pickupcode.data.local.StationRule(
                stationNumber = 1,
                displayName = "东门驿小哥",
                keywords = listOf("24-101")
            )
        )
        val smsStationKw = "【驿小哥】24-101 提醒您：包裹已入库 6-1-3099 请及时自提。"
        val r4 = PickupMessageParser.parse(smsStationKw, stationWithHyphenKeyword)
        assertEquals(listOf("6-1-3099"), r4.map { it.code })
        assertEquals(1, r4.single().stationNumber)

        // 4. 用户自定义「屏蔽误识别内容」精准过滤固定干扰编号（含全角归一化，且不误截断更长合法码 24-1018）
        val smsWeird = "【驿小哥】24-101 包裹已到站，请凭 24-101、24-1018 领取。"
        val r5 = PickupMessageParser.parse(smsWeird, defaultRules, excludedCodeTokens = listOf("２４－１０１"))
        assertEquals(listOf("24-1018"), r5.map { it.code })

        val diag = PickupMessageParser.diagnose(smsWeird, defaultRules, excludedCodeTokens = listOf("24-101"))
        assertEquals(listOf("24-1018"), diag.codes)

        // 5. DataStore 屏蔽词序列化/反序列化去重与空串容错
        val serialized = SettingsDataStore.serializeExcludedCodeTokensJson(listOf(" 24-101 ", "２４－１０１", "A-102", ""))
        assertEquals(listOf("24-101", "A-102"), SettingsDataStore.parseExcludedCodeTokensJson(serialized))
        assertTrue(SettingsDataStore.parseExcludedCodeTokensJson("   ").isEmpty())
    }

    @Test
    fun `extracts whitelist notification text and merges overlapping notification with sms`() {
        // 1. 通知文本多字段提取（优先保留更完整的 bigText，不重复拼接）
        val combined = io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService.combineNotificationTextParts(
            title = "拼多多物流通知",
            text = "您的包裹已到站...",
            bigText = "您购买的【降噪耳机】已到站，取件码 12-3-4008，请及时凭码取件",
            subText = null
        )
        val parsedFromNotif = PickupMessageParser.parse(combined, defaultRules)
        assertEquals(1, parsedFromNotif.size)
        assertEquals("12-3-4008", parsedFromNotif[0].code)
        assertEquals("降噪耳机", parsedFromNotif[0].productName)
        assertEquals(0, parsedFromNotif[0].stationNumber)

        // 2. 通知先到（含商品备注但未含站房）+ 短信后到（含2号房但无商品备注）-> 自动合并补全站房、保留商品备注、合并双源原文并升级来源为 SMS
        val notifItem = io.github.mashirojkb.pickupcode.data.local.PickupItemEntity(
            id = 50L,
            code = "12-3-4008",
            stationNumber = 0,
            stationRawName = "",
            productName = "降噪耳机",
            isCustomRemark = false,
            rawMessage = combined,
            source = io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.SOURCE_NOTIFICATION,
            senderOrPackage = "com.xunmeng.pinduoduo"
        )
        val smsBody = "【多多代收点】包裹已到2号房，取货码12-3-4008，请及时取件。"
        val merged = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.mergeExistingRecordWithParsed(
            existing = notifItem,
            parsedStationNumber = 2,
            parsedStationRawName = "2号房",
            parsedProductName = "",
            parsedRawMessage = smsBody,
            parsedSource = io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.SOURCE_SMS
        )
        assertEquals(2, merged.stationNumber)
        assertEquals("2号房", merged.stationRawName)
        assertEquals("降噪耳机", merged.productName)
        assertEquals(io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.SOURCE_SMS, merged.source)
        assertTrue(merged.rawMessage.contains(smsBody))
        assertTrue(merged.rawMessage.contains("【通知】"))
        assertTrue(merged.rawMessage.contains("降噪耳机"))

        // 3. 内置通知白名单包名校验（含拼多多与主流快递/电商，排除聊天等无关应用）
        val allPkgs = io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService.ALLOWED_PACKAGES
        assertTrue("com.xunmeng.pinduoduo" in allPkgs)
        assertTrue("com.cainiao.wireless" in allPkgs)
        assertTrue("com.taobao.taobao" in allPkgs)
        assertTrue("com.jingdong.app.mall" in allPkgs)
        assertTrue("com.sf.activity" in allPkgs)
        assertEquals(false, "com.tencent.mm" in allPkgs)
        assertEquals(false, "com.tencent.mobileqq" in allPkgs)
    }

    @Test
    fun `assembles split ocr blocks by reading order and extracts pickup code`() {
        val blocks = listOf(
            io.github.mashirojkb.pickupcode.util.OcrTextBlock(
                text = "J2-3-4126",
                left = 260.0,
                centerY = 182.0,
                height = 46.0,
                confidence = 0.98f
            ),
            io.github.mashirojkb.pickupcode.util.OcrTextBlock(
                text = "菜鸟驿站 · 2号房",
                left = 40.0,
                centerY = 96.0,
                height = 36.0,
                confidence = 0.96f
            ),
            io.github.mashirojkb.pickupcode.util.OcrTextBlock(
                text = "取件码",
                left = 42.0,
                centerY = 180.0,
                height = 42.0,
                confidence = 0.97f
            ),
            io.github.mashirojkb.pickupcode.util.OcrTextBlock(
                text = "您购买的【无线鼠标】已到站",
                left = 40.0,
                centerY = 265.0,
                height = 34.0,
                confidence = 0.95f
            ),
            io.github.mashirojkb.pickupcode.util.OcrTextBlock(
                text = "噪点9999",
                left = 500.0,
                centerY = 40.0,
                height = 20.0,
                confidence = 0.20f
            )
        )

        val assembled = io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper.assembleBlocksToText(blocks)
        assertEquals("菜鸟驿站 · 2号房\n取件码 J2-3-4126\n您购买的【无线鼠标】已到站", assembled)

        val parsed = PickupMessageParser.parse(assembled, defaultRules)
        assertEquals(1, parsed.size)
        assertEquals("J2-3-4126", parsed[0].code)
        assertEquals(2, parsed[0].stationNumber)
        assertEquals("无线鼠标", parsed[0].productName)
    }

    @Test
    fun `parses pinduoduo multi-code app screenshot with return badge and history footer`() {
        val pddScreenshotText = """
            17:07:44
            取快递 投诉反馈
            2个快递待取，如有未展示快递可添加快递
            支持退换货 极兔快递 导航 电话
            东门快递服务点6号房
            取件码 13-4-2012
            极兔速递 JT0000111122223
            尾号0001 的快递
            取件码 19-4-2031
            极兔速递 JT0000111122224
            尾号0001 的快递
            全选 找人代取 通知站长取件
            近一周已取出快递
            取件码 11-2-9999
        """.trimIndent()

        val results = PickupMessageParser.parseScreenshot(pddScreenshotText, defaultRules)
        assertEquals(2, results.size)
        assertEquals(listOf("13-4-2012", "19-4-2031"), results.map { it.code })
        assertTrue(results.all { it.stationNumber == 6 })
        assertTrue(results.all { it.productName.isEmpty() })
    }

    @Test
    fun `parses multi-station logistics screenshot with per-package product remarks`() {
        val multiAppScreenshot = """
            菜鸟驿站 1号快递房
            取件码 J2-3-4126
            【百亿补贴】苹果16Pro高清防窥钢化膜2片装...
            中通快递 75892341234567
            取件码 J6-3-7038
            维达超韧抽纸24包整箱实惠装
            圆通速递 YT2345678901234
            东门快递服务点6号房
            取件码
            382910
            良品铺子原味虎皮蛋糕卷早餐零食
            近一周已取出快递
            取件码 88-1-1234
        """.trimIndent()

        val results = PickupMessageParser.parseScreenshot(multiAppScreenshot, defaultRules)
        assertEquals(3, results.size)

        assertEquals("J2-3-4126", results[0].code)
        assertEquals(1, results[0].stationNumber)
        assertEquals("苹果16Pro高清防窥钢化膜2片装", results[0].productName)

        assertEquals("J6-3-7038", results[1].code)
        assertEquals(1, results[1].stationNumber)
        assertEquals("维达超韧抽纸24包整箱实惠装", results[1].productName)

        assertEquals("382910", results[2].code)
        assertEquals(6, results[2].stationNumber)
        assertEquals("良品铺子原味虎皮蛋糕卷早餐零食", results[2].productName)
    }

    @Test
    fun `parses douyin logistics detail screenshot and extracts anchored product remark without address or ads`() {
        val douyinDetailScreenshot = """
            13:23:37
            待取件
            已按预计时间为您准时送达 联系快递员
            如有疑问，请联系快递员
            圆通快递 YT0000222233334 复制 物流电话
            待取件 今天 12:31
            东门快递服务点2号房
            某校区东门2号房快递服务中心
            取件码：22-2-1032 复制
            联系驿站
            您的快件已到达【代收点】(东门快递服务点2号房)某校区
            东门2号房快递服务中心，请及时取件，如有取件...展开
            查看更多物流信息
            某某大学示范校区A栋
            张 138******01 号码保护中 已通过虚拟号码发货
            示例电商官方自营店 >
            TWS 5 【自营】降噪无线蓝牙耳机标准版...
            电光白 TWS 5/官方标配 x1
            7天无理由退货
            虞姬数码
            是耳机壳!也是手机支架
            70型 恒恬牌 鱼油软胶囊
        """.trimIndent()

        val results = PickupMessageParser.parseScreenshot(douyinDetailScreenshot, defaultRules)
        assertEquals(1, results.size)
        assertEquals("22-2-1032", results[0].code)
        assertEquals(2, results[0].stationNumber)
        assertEquals("降噪无线蓝牙耳机标准版", results[0].productName)
    }

    @Test
    fun `parses pinduoduo smart light station tail-number pickup sms without false hotline masking or duplicate tail codes`() {
        // 1. 真实 GitHub issue 短信：95 开头的 5 位尾号 95012 不被 95xxx 客服热线误杀，且自动去重仅提取 1 条
        val issueSms = "【多多代收点】尾号95012包裹已到xx小区xx栋拼多多服务站（），到店输入95012或扫码亮灯取货"
        val defaultParsed = PickupMessageParser.parse(issueSms, defaultRules)
        assertEquals(1, defaultParsed.size)
        assertEquals("95012", defaultParsed[0].code)
        assertEquals(0, defaultParsed[0].stationNumber)
        // 位置关键词建议包含“拼多多服务站”相关词条，方便用户一键归类
        val suggestions = PickupMessageParser.suggestStationKeywords(issueSms)
        assertTrue(suggestions.any { it.contains("拼多多服务站") })

        // 用户配置对应拼多多服务站规则后精准归类
        val customRules = defaultRules + StationRule(
            stationNumber = 7,
            displayName = "拼多多服务站",
            keywords = listOf("拼多多服务站")
        )
        val matched = PickupMessageParser.parse(issueSms, customRules)
        assertEquals(1, matched.size)
        assertEquals("95012", matched[0].code)
        assertEquals(7, matched[0].stationNumber)

        // 2. 4 位尾号到店输入变体 & 无“到店输入”字样的纯亮灯尾号变体
        val fourDigitLightSms = "【拼多多服务站】尾号0001包裹已到东门3号服务站，到店输入0001或扫码亮灯取货"
        val fourDigitParsed = PickupMessageParser.parse(fourDigitLightSms, defaultRules)
        assertEquals(1, fourDigitParsed.size)
        assertEquals("0001", fourDigitParsed[0].code)
        assertEquals(3, fourDigitParsed[0].stationNumber)

        val scanOnlyTailSms = "【多多代收点】尾号95012包裹已到xx小区xx栋拼多多服务站，请到店扫码亮灯取货"
        val scanOnlyParsed = PickupMessageParser.parse(scanOnlyTailSms, customRules)
        assertEquals(1, scanOnlyParsed.size)
        assertEquals("95012", scanOnlyParsed[0].code)
        assertEquals(7, scanOnlyParsed[0].stationNumber)

        // 3. 防回归：短信中已有传统取件码时，绝不把其中的“尾号0001”或客服热线“致电95338”误抽成取件码
        val traditionalWithTailAndHotline = "【多多代收点】尾号0001包裹已到2号房，取货码12-3-4008，如有疑问请致电95338。"
        val traditionalParsed = PickupMessageParser.parse(traditionalWithTailAndHotline, defaultRules)
        assertEquals(1, traditionalParsed.size)
        assertEquals("12-3-4008", traditionalParsed[0].code)
        assertEquals(2, traditionalParsed[0].stationNumber)
    }

    @Test
    fun `parses cainiao app arrived screenshot with single-char remark and platform icon label without leaking next card`() {
        val rulesWithStation7 = defaultRules + StationRule(
            stationNumber = 7,
            displayName = "7号房",
            keywords = listOf("7号房")
        )

        // 1. 菜鸟 APP 实图排布 A：「12-3-2006」下方紧邻单字备注「茶」与左图水印「拼多多」分行出现
        val cainiaoShotSeparateLines = """
            15:44:37
            包裹管理 去寄件 叫闪送 扫一扫 身份码
            查包裹 寄退包裹·0
            全部·9 待取件·2 派送中·0 运输中·3 待发货·0
            到站包裹·2
            菜鸟驿站 东门7号房菜鸟驿站 >
            12-3-2006
            茶
            拼多多
            中通快递 | 今日入站
            身份码取件
            代收点 代收点 >
            待取件
            天猫 | 示例糕点零食礼盒装
            可能是大重件 菜鸟速递 | 已入站1天
            去取件
            运输中·3
            运输中
            冰红茶
        """.trimIndent()
        val resA = PickupMessageParser.parseScreenshot(cainiaoShotSeparateLines, rulesWithStation7)
        assertEquals(1, resA.size)
        assertEquals("12-3-2006", resA[0].code)
        assertEquals(7, resA[0].stationNumber)
        assertEquals("茶", resA[0].productName)

        // 2. 菜鸟 APP 排布 B：「拼多多」排在「茶」之前或与「茶」同水平拼成一行（「拼多多 茶」）
        val cainiaoShotMergedLine = """
            到站包裹·2
            菜鸟驿站 东门7号房菜鸟驿站 >
            12-3-2006
            拼多多 茶
            中通快递 | 今日入站
            身份码取件
        """.trimIndent()
        val resB = PickupMessageParser.parseScreenshot(cainiaoShotMergedLine, rulesWithStation7)
        assertEquals(1, resB.size)
        assertEquals("12-3-2006", resB[0].code)
        assertEquals(7, resB[0].stationNumber)
        assertEquals("茶", resB[0].productName)

        val cainiaoShotPlatformFirst = """
            到站包裹·2
            菜鸟驿站 东门7号房菜鸟驿站 >
            12-3-2006
            拼多多
            茶
            中通快递 | 今日入站
            身份码取件
        """.trimIndent()
        val resC = PickupMessageParser.parseScreenshot(cainiaoShotPlatformFirst, rulesWithStation7)
        assertEquals(1, resC.size)
        assertEquals("茶", resC[0].productName)

        // 3. 菜鸟 APP 排布 C：若第一张卡片没有备注，窗口在「身份码取件」处截断，绝不跨卡片误抓下一张卡片的「示例品牌...」
        val cainiaoShotNoRemark = """
            到站包裹·2
            菜鸟驿站 东门7号房菜鸟驿站 >
            12-3-2006
            拼多多
            中通快递 | 今日入站
            身份码取件
            代收点 代收点 >
            待取件
            天猫 | 示例糕点零食礼盒装
            去取件
        """.trimIndent()
        val resD = PickupMessageParser.parseScreenshot(cainiaoShotNoRemark, rulesWithStation7)
        assertEquals(1, resD.size)
        assertEquals("12-3-2006", resD[0].code)
        assertEquals("", resD[0].productName)
    }

    @Test
    fun `parses cainiao map detail, cainiao list, and taobao order screenshots for samplebrand without false 86-138 code`() {
        val rulesWithStation7 = defaultRules + StationRule(
            stationNumber = 7,
            displayName = "7号中通",
            keywords = listOf("7号房", "7号中通")
        )

        // 图一：菜鸟地图找件详情页（顶部商品栏 + 地图气泡与底部卡片重复出现 16-3-3009 + 隐私小号 13800001111-2345）
        val img1CainiaoMap = """
            09:21:57
            示例品牌/泰式进口酸辣汤... 管家
            天猫 查看商品 >
            55号 56号 57号 58号 70号
            16-3-3009
            62号 63号 64号 65号 66号 67号 68号
            地图
            中通快递 70000000000001 复制 分享
            超时享 服务已结束>
            待取件 旧物回收
            东门7号房菜鸟... 打电话
            畅通 周一至周日09点00分...
            某省某市某区示范街道某...
            16-3-3009 取件码 查看
            找人代取 实景找件
            送至 某市 某区 示范街道 某某大学示范校区A栋
            张*三 13800001111-2345 隐私小号
            展开
        """.trimIndent()
        val res1 = PickupMessageParser.parseScreenshot(img1CainiaoMap, rulesWithStation7)
        assertEquals(1, res1.size)
        assertEquals("16-3-3009", res1[0].code)
        assertEquals(7, res1[0].stationNumber)
        assertEquals("示例品牌/泰式进口酸辣汤", res1[0].productName)

        // 图二：菜鸟首页双包裹列表（12-3-2006 茶 + 16-3-3009 天猫 | 示例品牌/泰式进口酸辣汤面 + 盖章水印 超时享保障中）
        val img2CainiaoList = """
            到站包裹·3
            菜鸟驿站 东门7号房菜鸟驿站 >
            12-3-2006
            茶
            拼多多 中通快递 | 已入站1天
            16-3-3009
            天猫 | 示例品牌/泰式进口酸辣汤面 超时享 保障中
            中通快递 | 今日入站
            身份码取件
            代收点 代收点 >
            待取件
            天猫 | 示例糕点零食礼盒装
            可能是大重件 菜鸟速递 | 已入站2天
            去取件
        """.trimIndent()
        val res2 = PickupMessageParser.parseScreenshot(img2CainiaoList, rulesWithStation7)
        assertEquals(2, res2.size)
        assertEquals("12-3-2006", res2[0].code)
        assertEquals("茶", res2[0].productName)
        assertEquals("16-3-3009", res2[1].code)
        assertEquals(7, res2[1].stationNumber)
        assertEquals("示例品牌/泰式进口酸辣汤面", res2[1].productName)

        // 图三：淘宝/天猫订单详情页（实测 RapidOCR 原文，含缩略图误识 LogoText 与 86-138****0001 打码手机号）
        val img3TaobaoOrder = """
            09:25:13 ( 1台
            仓库已发货 自 ：
            还剩8天0小时自动确认
            待取件取件码16-3-3009「菜鸟驿站]您的..
            某某大学示范校区A栋
            张三86-138****0001号码保护中 取件出示虚拟号>
            晚到必赔 承诺12月14日发货，今天送达>
            天猫超市 直播中>
            88VIP好评率98%，平均9小时退款
            示例品牌/泰式进口酸辣汤面￥23.89
            LogoText 酸辣虾浓汤面方便面速食袋装泡
            面拉面
            【5袋】冬阴功酸辣虾浓汤面 ×1
            15天价保破损包退 7天无理由退换
            实付价￥0价格明细>
            加入购物车 申请售后
            商品总价共1件 ￥23.89
            订单信息共6项 5000000000000000001|复制
        """.trimIndent()
        val res3 = PickupMessageParser.parseScreenshot(img3TaobaoOrder, rulesWithStation7)
        assertEquals(1, res3.size)
        assertEquals("16-3-3009", res3[0].code)
        assertEquals("示例品牌/泰式进口酸辣汤面酸辣虾浓汤面方便面速食袋装泡面拉面", res3[0].productName)
    }
}
