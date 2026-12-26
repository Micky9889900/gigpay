package com.frostcoregames.gigpay.domain

import java.time.Instant
import java.time.ZoneId

data class GigBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressText: String
)

object GigAchievementEngine {
    fun evaluate(
        state: GigAppState,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<GigBadge> {
        val shifts = state.shifts
        val profile = state.profile
        val goal = ProfitEngine.computeGoalProgress(shifts, state.expenses, profile, nowMs, zone)
        val totalKm = shifts.sumOf { it.effectiveDistanceKm }
        val totalTips = shifts.sumOf { it.tips }
        val uniquePlatforms = shifts.map { it.platform }.toSet().size
        val nightShifts = shifts.count {
            val h = Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).hour
            h >= 21 || h < 5
        }
        val bestDayNet = shifts
            .groupBy { Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate() }
            .values
            .maxOfOrNull { dayList -> dayList.sumOf { ProfitEngine.calculateShiftProfit(it, profile).netProfit } }
            ?: 0.0

        val goalPct = ((bestDayNet / profile.dailyProfitGoal.coerceAtLeast(1.0)) * 100.0).toInt().coerceIn(0, 100)

        return listOf(
            GigBadge(
                id = "first_shift",
                title = "Engine Warm",
                description = "Log your first gig shift",
                unlocked = shifts.isNotEmpty(),
                progressText = "${shifts.size.coerceAtMost(1)}/1"
            ),
            GigBadge(
                id = "multi_app",
                title = "Multi-App Pro",
                description = "Track earnings on 3+ platforms",
                unlocked = uniquePlatforms >= 3,
                progressText = "${uniquePlatforms.coerceAtMost(3)}/3"
            ),
            GigBadge(
                id = "goal_crusher",
                title = "Goal Crusher",
                description = "Hit your daily net profit target",
                unlocked = bestDayNet >= profile.dailyProfitGoal,
                progressText = "$goalPct%"
            ),
            GigBadge(
                id = "offer_shark",
                title = "Offer Shark",
                description = "Evaluate 5+ offers with Worth It?",
                unlocked = profile.offersJudgedCount >= 5,
                progressText = "${profile.offersJudgedCount.coerceAtMost(5)}/5"
            ),
            GigBadge(
                id = "tip_magnet",
                title = "Tip Magnet",
                description = "Collect 50+ in driver tips",
                unlocked = totalTips >= 50.0,
                progressText = "${totalTips.toInt().coerceAtMost(50)}/50"
            ),
            GigBadge(
                id = "zero_gps_500",
                title = "Zero-GPS Road Warrior",
                description = "Log 500 km with zero GPS battery drain",
                unlocked = totalKm >= 500.0,
                progressText = "${totalKm.toInt().coerceAtMost(500)}/500 km"
            ),
            GigBadge(
                id = "streak_7",
                title = "7-Day Hustle Streak",
                description = "Log shifts 7 days in a row",
                unlocked = goal.streakDays >= 7,
                progressText = "${goal.streakDays.coerceAtMost(7)}/7d"
            ),
            GigBadge(
                id = "night_owl",
                title = "Night Surge Specialist",
                description = "Complete 3+ late-night shifts (21:00–05:00)",
                unlocked = nightShifts >= 3,
                progressText = "${nightShifts.coerceAtMost(3)}/3"
            )
        )
    }
}
