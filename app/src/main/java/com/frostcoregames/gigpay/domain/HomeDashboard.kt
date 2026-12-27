package com.frostcoregames.gigpay.domain

import java.time.*
import kotlin.math.roundToInt

data class WeekDashboard(
    val shifts: List<GigShift>,
    val net: Double,
    val distanceKm: Double,
    val hours: Double,
    val progress: Float,
    val platforms: List<PlatformStats>
) {
    val netPerHour: Double get() = if (hours > 0.0) net / hours else 0.0
}

object HomeDashboard {
    fun week(state: GigAppState, nowMs: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): WeekDashboard {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val start = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val shifts = state.shifts.filter {
            val d = Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate()
            !d.isBefore(start) && !d.isAfter(today)
        }
        val goal = ProfitEngine.computeGoalProgress(state.shifts, state.expenses, state.profile, nowMs, zone)
        return WeekDashboard(
            shifts = shifts,
            net = goal.weekNet,
            distanceKm = shifts.sumOf { it.effectiveDistanceKm },
            hours = shifts.sumOf { it.durationHours },
            progress = goal.weeklyProgress,
            platforms = ProfitEngine.computePlatformBreakdown(shifts, state.profile).sortedByDescending { it.netProfit }
        )
    }

    fun number(raw: String): Double? {
        val normalized = buildString {
            for (ch in raw.trim()) {
                val digit = Character.digit(ch, 10)
                when {
                    digit >= 0 -> append(digit)
                    ch == ',' || ch == '٫' -> append('.')
                    else -> append(ch)
                }
            }
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun checkOffer(payout: String, distance: String, minutes: String, profile: DriverProfile): OfferJudgment? {
        val p = number(payout) ?: return null
        val d = number(distance) ?: return null
        val m = number(minutes) ?: return null
        if (p < 0 || d < 0 || m <= 0 || m > 100_000) return null
        val platform = profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER_EATS
        return ProfitEngine.judgeOffer(p, 0.0, d, m.roundToInt().coerceAtLeast(1), platform, profile)
    }

    fun vehiclePreset(profile: DriverProfile, type: VehicleType): DriverProfile {
        if (profile.vehicleType == type) return profile
        val fuel = when (type) {
            VehicleType.EBIKE_BIKE -> FuelType.HUMAN
            else -> FuelType.PETROL
        }
        return profile.copy(
            vehicleType = type,
            fuelType = fuel,
            consumptionPer100 = if (fuel == FuelType.HUMAN) 0.0 else type.defaultConsumptionPer100,
            fuelPricePerUnit = fuel.defaultPricePerUnit,
            wearPerKm = type.defaultWearPerKm,
            dailyFixedCost = type.defaultDailyFixedCost
        )
    }
}
