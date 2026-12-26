package com.frostcoregames.gigpay.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AchievementsAndNotificationsTest {
    @Test
    fun badgesUnlockAsDriverLogsMultiAppShifts() {
        val zone = ZoneId.of("UTC")
        val t = ZonedDateTime.of(2026, 12, 26, 22, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = GigAppState(
            profile = DriverProfile(setupDone = true, dailyProfitGoal = 80.0, offersJudgedCount = 6),
            shifts = listOf(
                GigShift(platform = GigPlatform.UBER, startEpochMillis = t - 2 * 3_600_000L, endEpochMillis = t, baseFare = 95.0, tips = 20.0, distanceKm = 180.0),
                GigShift(platform = GigPlatform.BOLT, startEpochMillis = t - 3 * 3_600_000L, endEpochMillis = t, baseFare = 85.0, tips = 20.0, distanceKm = 180.0),
                GigShift(platform = GigPlatform.GLOVO, startEpochMillis = t - 4 * 3_600_000L, endEpochMillis = t, baseFare = 75.0, tips = 15.0, distanceKm = 150.0)
            )
        )
        val badges = GigAchievementEngine.evaluate(state, t, zone).associateBy { it.id }
        assertTrue(badges["first_shift"]!!.unlocked)
        assertTrue(badges["multi_app"]!!.unlocked)
        assertTrue(badges["offer_shark"]!!.unlocked)
        assertTrue(badges["tip_magnet"]!!.unlocked)
        assertTrue(badges["zero_gps_500"]!!.unlocked)
        assertTrue(badges["goal_crusher"]!!.unlocked)
    }

    @Test
    fun notificationDecisionsRespectActivityAndGoalCrossing() {
        val zone = ZoneId.of("UTC")
        val today = ZonedDateTime.of(2026, 12, 26, 21, 0, 0, 0, zone).toInstant().toEpochMilli()
        val yesterday = ZonedDateTime.of(2026, 12, 25, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        val stateWithYest = GigAppState(
            profile = DriverProfile(dailyReminderEnabled = true, streakReminderEnabled = true, goalReachedAlertEnabled = true, dailyProfitGoal = 100.0),
            shifts = listOf(GigShift(startEpochMillis = yesterday, endEpochMillis = yesterday + 3_600_000L, baseFare = 40.0))
        )
        assertTrue(GigNotificationDecisionEngine.shouldSendDailyLogReminder(stateWithYest, today, zone))
        assertTrue(GigNotificationDecisionEngine.shouldSendStreakAtRisk(stateWithYest, today, zone))
        assertTrue(GigNotificationDecisionEngine.shouldCelebrateGoalReached(85.0, 108.0, stateWithYest.profile))
        assertFalse(GigNotificationDecisionEngine.shouldCelebrateGoalReached(105.0, 120.0, stateWithYest.profile))
    }
}
