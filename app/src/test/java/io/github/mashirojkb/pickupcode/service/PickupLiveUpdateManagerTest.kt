package io.github.mashirojkb.pickupcode.service

import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PickupLiveUpdateManagerTest {

    private val shanghaiZone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun fakeItem(code: String, stationNumber: Int): PickupItemEntity =
        PickupItemEntity(
            code = code,
            stationNumber = stationNumber,
            rawMessage = "示例取件短信 $code"
        )

    private fun epochAt(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        ZonedDateTime.of(year, month, day, hour, minute, second, 0, shanghaiZone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun summaryReturnsNullWhenNoPendingItems() {
        assertNull(PickupLiveUpdateManager.formatLiveUpdateSummary(emptyList()))
    }

    @Test
    fun summaryHidesStationCountWhenSingleItemOrAllInOneStation() {
        val single = PickupLiveUpdateManager.formatLiveUpdateSummary(
            listOf(fakeItem("12-3-4567", 1))
        )
        assertNotNull(single)
        assertEquals("1件待取", single!!.chipText)
        assertEquals("1个待取", single.title)
        assertEquals("点击打开查看取件码", single.body)

        val sameStation = PickupLiveUpdateManager.formatLiveUpdateSummary(
            listOf(
                fakeItem("12-3-4567", 2),
                fakeItem("12-3-4568", 2),
                fakeItem("12-3-4569", 2)
            )
        )
        assertNotNull(sameStation)
        assertEquals("3件待取", sameStation!!.chipText)
        assertEquals("3个待取", sameStation.title)
        assertEquals(1, sameStation.distinctStationCount)
    }

    @Test
    fun summaryShowsStationCountWhenAcrossMultipleStations() {
        val multi = PickupLiveUpdateManager.formatLiveUpdateSummary(
            listOf(
                fakeItem("J2-3-4126", 1),
                fakeItem("J6-3-7038", 1),
                fakeItem("30-3-6024", 2)
            )
        )
        assertNotNull(multi)
        assertEquals("3件待取", multi!!.chipText)
        assertEquals("2个快递房 · 3个待取", multi.title)
        assertEquals(2, multi.distinctStationCount)
    }

    @Test
    fun scheduleWindowHandlesDaytimeAndCrossMidnightRanges() {
        val startDay = 17 * 60 + 30
        val endDay = 22 * 60
        assertFalse(PickupLiveUpdateManager.isWithinScheduleWindow(17 * 60 + 29, startDay, endDay))
        assertTrue(PickupLiveUpdateManager.isWithinScheduleWindow(17 * 60 + 30, startDay, endDay))
        assertTrue(PickupLiveUpdateManager.isWithinScheduleWindow(21 * 60 + 59, startDay, endDay))
        assertFalse(PickupLiveUpdateManager.isWithinScheduleWindow(22 * 60, startDay, endDay))

        val startNight = 22 * 60
        val endNight = 8 * 60
        assertFalse(PickupLiveUpdateManager.isWithinScheduleWindow(21 * 60 + 59, startNight, endNight))
        assertTrue(PickupLiveUpdateManager.isWithinScheduleWindow(22 * 60, startNight, endNight))
        assertTrue(PickupLiveUpdateManager.isWithinScheduleWindow(0, startNight, endNight))
        assertTrue(PickupLiveUpdateManager.isWithinScheduleWindow(7 * 60 + 59, startNight, endNight))
        assertFalse(PickupLiveUpdateManager.isWithinScheduleWindow(8 * 60, startNight, endNight))
    }

    @Test
    fun crossMidnightWindowKeyAnchorsToStartDate() {
        val beforeMidnight = epochAt(2026, 12, 16, 23, 15)
        val afterMidnight = epochAt(2026, 12, 17, 1, 20)
        val k1 = PickupLiveUpdateManager.computeCurrentWindowKey(beforeMidnight, shanghaiZone, 22 * 60, 8 * 60)
        val k2 = PickupLiveUpdateManager.computeCurrentWindowKey(afterMidnight, shanghaiZone, 22 * 60, 8 * 60)
        assertEquals("2026-12-16#1320-480", k1)
        assertEquals(k1, k2)
    }

    @Test
    fun nextAlarmTriggerComputesSameDayOrNextDayStrictlyInFuture() {
        val morning = epochAt(2026, 12, 16, 10, 0)
        assertEquals(
            epochAt(2026, 12, 16, 17, 30),
            PickupLiveUpdateManager.computeNextAlarmTriggerMillis(morning, shanghaiZone, 17 * 60 + 30)
        )

        val exactTrigger = epochAt(2026, 12, 16, 17, 30)
        assertEquals(
            epochAt(2026, 12, 17, 17, 30),
            PickupLiveUpdateManager.computeNextAlarmTriggerMillis(exactTrigger, shanghaiZone, 17 * 60 + 30)
        )
    }

    @Test
    fun shouldShowLiveUpdateRespectsModeDismissalAndManualPin() {
        val inWindow = epochAt(2026, 12, 16, 18, 0)
        val outWindow = epochAt(2026, 12, 16, 14, 0)
        val base = AppSettings(
            liveUpdateEnabled = true,
            liveUpdateMode = LiveUpdateMode.SCHEDULED,
            liveUpdateStartMinute = 17 * 60 + 30,
            liveUpdateEndMinute = 22 * 60
        )

        assertFalse(PickupLiveUpdateManager.shouldShowLiveUpdate(base.copy(liveUpdateEnabled = false), 2, inWindow, shanghaiZone))
        assertFalse(PickupLiveUpdateManager.shouldShowLiveUpdate(base, 0, inWindow, shanghaiZone))
        assertTrue(PickupLiveUpdateManager.shouldShowLiveUpdate(base, 2, inWindow, shanghaiZone))
        assertFalse(PickupLiveUpdateManager.shouldShowLiveUpdate(base, 2, outWindow, shanghaiZone))
        assertTrue(PickupLiveUpdateManager.shouldShowLiveUpdate(base.copy(liveUpdateManualPinned = true), 2, outWindow, shanghaiZone))

        val todayKey = PickupLiveUpdateManager.computeCurrentWindowKey(inWindow, shanghaiZone, 17 * 60 + 30, 22 * 60)
        val dismissedToday = base.copy(liveUpdateDismissedWindowKey = todayKey)
        assertFalse(PickupLiveUpdateManager.shouldShowLiveUpdate(dismissedToday, 2, inWindow, shanghaiZone))
        assertTrue(
            PickupLiveUpdateManager.shouldShowLiveUpdate(
                dismissedToday,
                2,
                epochAt(2026, 12, 17, 18, 0),
                shanghaiZone
            )
        )

        val alwaysOn = base.copy(liveUpdateMode = LiveUpdateMode.ALWAYS_ON)
        assertTrue(PickupLiveUpdateManager.shouldShowLiveUpdate(alwaysOn, 1, outWindow, shanghaiZone))
        assertFalse(
            PickupLiveUpdateManager.shouldShowLiveUpdate(
                alwaysOn.copy(liveUpdateDismissedWindowKey = PickupLiveUpdateManager.ALWAYS_DISMISSED_KEY),
                1,
                outWindow,
                shanghaiZone
            )
        )
    }

    @Test
    fun formatMinuteOfDayPadsLeadingZeros() {
        assertEquals("00:05", PickupLiveUpdateManager.formatMinuteOfDay(5))
        assertEquals("17:30", PickupLiveUpdateManager.formatMinuteOfDay(17 * 60 + 30))
        assertEquals("22:00", PickupLiveUpdateManager.formatMinuteOfDay(22 * 60))
    }

    @Test
    fun detectLiveUpdateRomStatusNamesCurrentSystemExplicitly() {
        val vivo = PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = false,
            manufacturer = "vivo",
            brand = "vivo",
            sdkInt = 37
        )
        assertFalse(vivo.isNativeIslandSupported)
        assertFalse(vivo.useIslandTerminology)
        assertEquals("vivo OriginOS", vivo.romName)
        assertEquals("暂不支持", vivo.badgeText)
        assertTrue(vivo.footerMessage.contains("vivo OriginOS"))
        assertTrue(vivo.footerMessage.contains("不支持第三方应用上岛"))

        val xiaomi = PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = false,
            manufacturer = "Xiaomi",
            brand = "Redmi",
            sdkInt = 36
        )
        assertFalse(xiaomi.isNativeIslandSupported)
        assertFalse(xiaomi.useIslandTerminology)
        assertEquals("小米澎湃 OS", xiaomi.romName)
        assertEquals("未放行", xiaomi.badgeText)
        assertTrue(xiaomi.footerMessage.contains("小米澎湃 OS"))

        val pixel = PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = true,
            manufacturer = "Google",
            brand = "google",
            sdkInt = 36
        )
        assertTrue(pixel.isNativeIslandSupported)
        assertTrue(pixel.useIslandTerminology)
        assertEquals("已支持", pixel.badgeText)

        val oppoPendingPermission = PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = false,
            manufacturer = "OPPO",
            brand = "OPPO",
            sdkInt = 36
        )
        assertFalse(oppoPendingPermission.isNativeIslandSupported)
        assertTrue(oppoPendingPermission.useIslandTerminology)
        assertEquals("待开启", oppoPendingPermission.badgeText)

        val oldAndroid = PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = true,
            manufacturer = "OPPO",
            brand = "OPPO",
            sdkInt = 35
        )
        assertFalse(oldAndroid.isNativeIslandSupported)
        assertFalse(oldAndroid.useIslandTerminology)
        assertEquals("需安卓 16", oldAndroid.badgeText)
        assertTrue(oldAndroid.footerMessage.contains("低于 Android 16"))
    }

    @Test
    fun defaultSettingsEnableLockscreenPersistence() {
        val defaults = AppSettings()
        assertTrue(defaults.liveUpdateEnabled)
        assertTrue(defaults.liveUpdateLockscreenPersistent)
        assertFalse(defaults.excludeFromRecents)
    }
}
