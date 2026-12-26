package com.frostcoregames.gigpay.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class OfferVerdict { ACCEPT, BORDERLINE, DECLINE }

enum class TimeRange { TODAY, WEEK_7D, MONTH_30D, ALL }

data class ShiftProfitBreakdown(
    val gross: Double,
    val platformFee: Double,
    val fuelCost: Double,
    val wearCost: Double,
    val fixedOverhead: Double,
    val otherExpense: Double,
    val totalCosts: Double,
    val netProfit: Double,
    val netPerHour: Double,
    val netPerDisplayUnit: Double,
    val tipRatioPct: Double,
    val taxSetAside: Double,
    val takeHomeAfterTax: Double,
    val deductibleMileageValue: Double
)

data class OfferJudgment(
    val gross: Double,
    val platformFee: Double,
    val fuelCost: Double,
    val wearCost: Double,
    val netProfit: Double,
    val netPerHour: Double,
    val netPerUnit: Double,
    val targetHourly: Double,
    val score: Int,
    val verdict: OfferVerdict,
    val deltaVsTargetPerHour: Double
)

data class PlatformStats(
    val platform: GigPlatform,
    val shiftsCount: Int,
    val ordersCount: Int,
    val hours: Double,
    val distanceKm: Double,
    val gross: Double,
    val tips: Double,
    val netProfit: Double,
    val netPerHour: Double,
    val avgTipPerOrder: Double,
    val shareOfNetPct: Double
)

data class HeatmapCell(
    val dayOfWeek: DayOfWeek,
    val blockIndex: Int,
    val avgNetPerHour: Double,
    val sampleCount: Int
)

data class GoalProgress(
    val todayNet: Double,
    val todayGross: Double,
    val todayTips: Double,
    val todayCosts: Double,
    val todayTax: Double,
    val todayDistanceKm: Double,
    val todayHours: Double,
    val todayOrders: Int,
    val dailyGoal: Double,
    val dailyProgress: Float,
    val weekNet: Double,
    val weeklyGoal: Double,
    val weeklyProgress: Float,
    val streakDays: Int
)

data class PeriodSummary(
    val gross: Double,
    val tips: Double,
    val costs: Double,
    val standaloneExpenses: Double,
    val netProfit: Double,
    val taxSetAside: Double,
    val takeHomeAfterTax: Double,
    val hours: Double,
    val distanceKm: Double,
    val ordersCount: Int,
    val netPerHour: Double,
    val netPerUnit: Double,
    val deductibleMileageValue: Double,
    val shiftCount: Int
)

object ProfitEngine {
    private const val KM_TO_MILES = 0.621371

    fun fuelCostForDistance(distanceKm: Double, profile: DriverProfile): Double {
        if (profile.fuelType == FuelType.HUMAN || distanceKm <= 0.0) return 0.0
        val units = (distanceKm / 100.0) * profile.consumptionPer100.coerceAtLeast(0.0)
        return units * profile.fuelPricePerUnit.coerceAtLeast(0.0)
    }

    fun calculateShiftProfit(shift: GigShift, profile: DriverProfile): ShiftProfitBreakdown {
        val gross = (shift.baseFare + shift.tips + shift.bonuses).coerceAtLeast(0.0)
        val commPct = (shift.platformFeePctOverride ?: profile.defaultCommissionPct).coerceIn(0.0, 60.0)
        val platformFee = (shift.baseFare.coerceAtLeast(0.0) * commPct) / 100.0
        val distKm = shift.effectiveDistanceKm
        val fuelCost = shift.fuelExpenseOverride ?: fuelCostForDistance(distKm, profile)
        val wearCost = distKm * profile.wearPerKm.coerceAtLeast(0.0)
        val fixedOverhead = profile.dailyFixedCost.coerceAtLeast(0.0) * (shift.durationHours / 8.0).coerceAtMost(1.0)
        val other = shift.otherExpense.coerceAtLeast(0.0)

        val totalCosts = platformFee + fuelCost + wearCost + fixedOverhead + other
        val netProfit = gross - totalCosts
        val hours = shift.durationHours.coerceAtLeast(1.0 / 60.0)
        val netPerHour = netProfit / hours
        val displayDist = if (profile.useMiles) distKm * KM_TO_MILES else distKm
        val netPerUnit = if (displayDist > 0.01) netProfit / displayDist else 0.0
        val tipRatio = if (gross > 0.01) (shift.tips.coerceAtLeast(0.0) / gross) * 100.0 else 0.0

        val taxPct = profile.taxSetAsidePct.coerceIn(0.0, 60.0)
        val taxSetAside = if (netProfit > 0.0) netProfit * (taxPct / 100.0) else 0.0
        val takeHome = netProfit - taxSetAside

        val countryRule = Countries.ruleFor(profile.countryCode)
        val mileageUnits = if (countryRule.useMiles) distKm * KM_TO_MILES else distKm
        val deductible = mileageUnits * countryRule.mileageDeductionPerUnit

        return ShiftProfitBreakdown(
            gross = gross,
            platformFee = platformFee,
            fuelCost = fuelCost,
            wearCost = wearCost,
            fixedOverhead = fixedOverhead,
            otherExpense = other,
            totalCosts = totalCosts,
            netProfit = netProfit,
            netPerHour = netPerHour,
            netPerDisplayUnit = netPerUnit,
            tipRatioPct = tipRatio,
            taxSetAside = taxSetAside,
            takeHomeAfterTax = takeHome,
            deductibleMileageValue = deductible
        )
    }

    fun judgeOffer(
        payout: Double,
        estimatedTip: Double,
        distanceInUserUnits: Double,
        estimatedMinutes: Int,
        platform: GigPlatform,
        profile: DriverProfile
    ): OfferJudgment {
        val safePayout = payout.coerceAtLeast(0.0)
        val safeTip = estimatedTip.coerceAtLeast(0.0)
        val safeDistUser = distanceInUserUnits.coerceAtLeast(0.0)
        val distKm = if (profile.useMiles) safeDistUser / KM_TO_MILES else safeDistUser
        val safeMins = estimatedMinutes.coerceAtLeast(1)
        val hours = safeMins / 60.0

        val gross = safePayout + safeTip
        val commPct = platform.defaultCommissionPct.coerceIn(0.0, 60.0)
        val platformFee = (safePayout * commPct) / 100.0
        val fuelCost = fuelCostForDistance(distKm, profile)
        val wearCost = distKm * profile.wearPerKm.coerceAtLeast(0.0)

        val netProfit = gross - platformFee - fuelCost - wearCost
        val netPerHour = netProfit / hours
        val netPerUnit = if (safeDistUser > 0.01) netProfit / safeDistUser else netProfit

        val target = profile.targetHourlyNet.coerceAtLeast(1.0)
        val delta = netPerHour - target
        val ratio = netPerHour / target

        val verdict = when {
            netProfit <= 0.0 || ratio < 0.80 -> OfferVerdict.DECLINE
            ratio >= 1.0 -> OfferVerdict.ACCEPT
            else -> OfferVerdict.BORDERLINE
        }

        val score = (ratio * 75.0).roundToInt().coerceIn(0, 100)

        return OfferJudgment(
            gross = gross,
            platformFee = platformFee,
            fuelCost = fuelCost,
            wearCost = wearCost,
            netProfit = netProfit,
            netPerHour = netPerHour,
            netPerUnit = netPerUnit,
            targetHourly = target,
            score = score,
            verdict = verdict,
            deltaVsTargetPerHour = delta
        )
    }

    fun computePlatformBreakdown(shifts: List<GigShift>, profile: DriverProfile): List<PlatformStats> {
        if (shifts.isEmpty()) return emptyList()
        val grouped = shifts.groupBy { it.platform }
        val raw = grouped.map { (platform, list) ->
            var gross = 0.0
            var tips = 0.0
            var net = 0.0
            var hours = 0.0
            var dist = 0.0
            var orders = 0
            for (s in list) {
                val b = calculateShiftProfit(s, profile)
                gross += b.gross
                tips += s.tips
                net += b.netProfit
                hours += s.durationHours
                dist += s.effectiveDistanceKm
                orders += s.ordersCount.coerceAtLeast(1)
            }
            PlatformStats(
                platform = platform,
                shiftsCount = list.size,
                ordersCount = orders,
                hours = hours,
                distanceKm = dist,
                gross = gross,
                tips = tips,
                netProfit = net,
                netPerHour = if (hours > 0.01) net / hours else 0.0,
                avgTipPerOrder = if (orders > 0) tips / orders else 0.0,
                shareOfNetPct = 0.0
            )
        }
        val totalPositiveNet = raw.sumOf { it.netProfit.coerceAtLeast(0.0) }.coerceAtLeast(0.01)
        return raw.map {
            it.copy(shareOfNetPct = (it.netProfit.coerceAtLeast(0.0) / totalPositiveNet) * 100.0)
        }.sortedByDescending { it.netPerHour }
    }

    fun computeBestHoursHeatmap(
        shifts: List<GigShift>,
        profile: DriverProfile,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<HeatmapCell> {
        val buckets = HashMap<Pair<DayOfWeek, Int>, MutableList<Double>>()
        for (s in shifts) {
            val zdt = Instant.ofEpochMilli(s.startEpochMillis).atZone(zone)
            val block = (zdt.hour / 4).coerceIn(0, 5)
            val key = zdt.dayOfWeek to block
            val netHr = calculateShiftProfit(s, profile).netPerHour
            buckets.getOrPut(key) { mutableListOf() }.add(netHr)
        }
        val cells = mutableListOf<HeatmapCell>()
        for (day in DayOfWeek.entries) {
            for (block in 0..5) {
                val samples = buckets[day to block]
                val avg = if (samples.isNullOrEmpty()) 0.0 else samples.average()
                cells.add(HeatmapCell(day, block, avg, samples?.size ?: 0))
            }
        }
        return cells
    }

    fun topPeakWindows(cells: List<HeatmapCell>, limit: Int = 3): List<HeatmapCell> =
        cells.filter { it.sampleCount > 0 }.sortedByDescending { it.avgNetPerHour }.take(limit)

    fun computeGoalProgress(
        shifts: List<GigShift>,
        expenses: List<GigExpense>,
        profile: DriverProfile,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): GoalProgress {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        var todayGross = 0.0
        var todayTips = 0.0
        var todayCosts = 0.0
        var todayNet = 0.0
        var todayTax = 0.0
        var todayDist = 0.0
        var todayHours = 0.0
        var todayOrders = 0
        var weekNet = 0.0

        val activeDates = HashSet<LocalDate>()

        for (s in shifts) {
            val d = Instant.ofEpochMilli(s.startEpochMillis).atZone(zone).toLocalDate()
            activeDates.add(d)
            val b = calculateShiftProfit(s, profile)
            if (d == today) {
                todayGross += b.gross
                todayTips += s.tips
                todayCosts += b.totalCosts
                todayNet += b.netProfit
                todayTax += b.taxSetAside
                todayDist += s.effectiveDistanceKm
                todayHours += s.durationHours
                todayOrders += s.ordersCount.coerceAtLeast(1)
            }
            if (!d.isBefore(weekStart) && !d.isAfter(today)) {
                weekNet += b.netProfit
            }
        }

        for (e in expenses) {
            val d = Instant.ofEpochMilli(e.epochMillis).atZone(zone).toLocalDate()
            if (e.category != ExpenseCategory.FUEL) {
                if (d == today) {
                    todayCosts += e.amount
                    todayNet -= e.amount
                }
                if (!d.isBefore(weekStart) && !d.isAfter(today)) {
                    weekNet -= e.amount
                }
            }
        }

        var streak = 0
        var cursor = if (today in activeDates) today else today.minusDays(1)
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val dGoal = profile.dailyProfitGoal.coerceAtLeast(1.0)
        val wGoal = profile.weeklyProfitGoal.coerceAtLeast(1.0)

        return GoalProgress(
            todayNet = todayNet,
            todayGross = todayGross,
            todayTips = todayTips,
            todayCosts = todayCosts,
            todayTax = todayTax.coerceAtLeast(0.0),
            todayDistanceKm = todayDist,
            todayHours = todayHours,
            todayOrders = todayOrders,
            dailyGoal = dGoal,
            dailyProgress = (todayNet / dGoal).toFloat().coerceAtLeast(0f),
            weekNet = weekNet,
            weeklyGoal = wGoal,
            weeklyProgress = (weekNet / wGoal).toFloat().coerceAtLeast(0f),
            streakDays = streak
        )
    }

    fun computePeriodSummary(
        shifts: List<GigShift>,
        expenses: List<GigExpense>,
        profile: DriverProfile,
        range: TimeRange,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): PeriodSummary {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val cutoffDate = when (range) {
            TimeRange.TODAY -> today
            TimeRange.WEEK_7D -> today.minusDays(6)
            TimeRange.MONTH_30D -> today.minusDays(29)
            TimeRange.ALL -> LocalDate.MIN
        }

        val filteredShifts = shifts.filter {
            val d = Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate()
            !d.isBefore(cutoffDate)
        }
        val filteredExpenses = expenses.filter {
            val d = Instant.ofEpochMilli(it.epochMillis).atZone(zone).toLocalDate()
            !d.isBefore(cutoffDate)
        }

        var gross = 0.0
        var tips = 0.0
        var costs = 0.0
        var hours = 0.0
        var dist = 0.0
        var orders = 0
        var deductible = 0.0

        for (s in filteredShifts) {
            val b = calculateShiftProfit(s, profile)
            gross += b.gross
            tips += s.tips
            costs += b.totalCosts
            hours += s.durationHours
            dist += s.effectiveDistanceKm
            orders += s.ordersCount.coerceAtLeast(1)
            deductible += b.deductibleMileageValue
        }

        val standaloneExp = filteredExpenses.filter { it.category != ExpenseCategory.FUEL }.sumOf { it.amount }
        val totalCosts = costs + standaloneExp
        val net = gross - totalCosts
        val tax = if (net > 0.0) net * (profile.taxSetAsidePct.coerceIn(0.0, 60.0) / 100.0) else 0.0
        val takeHome = net - tax
        val netHr = if (hours > 0.01) net / hours else 0.0
        val displayDist = if (profile.useMiles) dist * KM_TO_MILES else dist
        val netUnit = if (displayDist > 0.01) net / displayDist else 0.0

        return PeriodSummary(
            gross = gross,
            tips = tips,
            costs = totalCosts,
            standaloneExpenses = standaloneExp,
            netProfit = net,
            taxSetAside = tax,
            takeHomeAfterTax = takeHome,
            hours = hours,
            distanceKm = dist,
            ordersCount = orders,
            netPerHour = netHr,
            netPerUnit = netUnit,
            deductibleMileageValue = deductible,
            shiftCount = filteredShifts.size
        )
    }

    fun blockLabel(blockIndex: Int): String = when (blockIndex) {
        0 -> "00–04"
        1 -> "04–08"
        2 -> "08–12"
        3 -> "12–16"
        4 -> "16–20"
        else -> "20–24"
    }
}
