package com.frostcoregames.gigpay.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class ProfitEngineTest {

    private val euCarProfile = DriverProfile(
        setupDone = true,
        countryCode = "PT",
        currencyCode = "EUR",
        useMiles = false,
        vehicleType = VehicleType.CAR,
        fuelType = FuelType.PETROL,
        consumptionPer100 = 7.0,
        fuelPricePerUnit = 1.70,
        wearPerKm = 0.10,
        dailyFixedCost = 8.0,
        defaultCommissionPct = 0.0,
        targetHourlyNet = 16.0,
        dailyProfitGoal = 100.0,
        weeklyProfitGoal = 600.0,
        taxSetAsidePct = 20.0
    )

    @Test
    fun shiftProfitDeductsFuelWearCommissionAndFixedOverhead() {
        val now = 1_766_000_000_000L
        val shift = GigShift(
            platform = GigPlatform.UBER,
            startEpochMillis = now - 4 * 3_600_000L, // 4 hours
            endEpochMillis = now,
            baseFare = 80.0,
            tips = 12.0,
            bonuses = 8.0,
            ordersCount = 10,
            odometerStart = 10_000.0,
            odometerEnd = 10_100.0, // 100 km
            platformFeePctOverride = 25.0
        )
        val b = ProfitEngine.calculateShiftProfit(shift, euCarProfile)
        assertEquals(100.0, b.gross, 0.01)
        assertEquals(20.0, b.platformFee, 0.01) // 25% of 80 base
        assertEquals(11.90, b.fuelCost, 0.01)   // 7L * 1.70
        assertEquals(10.0, b.wearCost, 0.01)    // 100km * 0.10
        assertEquals(4.0, b.fixedOverhead, 0.01) // 4h/8h * 8.0
        assertEquals(54.10, b.netProfit, 0.01)
        assertEquals(13.525, b.netPerHour, 0.01)
        assertEquals(10.82, b.taxSetAside, 0.01)
        assertEquals(43.28, b.takeHomeAfterTax, 0.01)
        assertEquals(36.0, b.deductibleMileageValue, 0.01) // PT 0.36/km * 100km
    }

    @Test
    fun offerJudgeAcceptsProfitableOrderAndDeclinesLowball() {
        val good = ProfitEngine.judgeOffer(
            payout = 10.50,
            estimatedTip = 2.50,
            distanceInUserUnits = 5.0,
            estimatedMinutes = 25,
            platform = GigPlatform.GLOVO,
            profile = euCarProfile
        )
        assertEquals(OfferVerdict.ACCEPT, good.verdict)
        assertTrue(good.netPerHour >= euCarProfile.targetHourlyNet)
        assertTrue(good.score >= 75)

        val bad = ProfitEngine.judgeOffer(
            payout = 4.00,
            estimatedTip = 0.0,
            distanceInUserUnits = 11.0,
            estimatedMinutes = 35,
            platform = GigPlatform.UBER_EATS,
            profile = euCarProfile
        )
        assertEquals(OfferVerdict.DECLINE, bad.verdict)
        assertTrue(bad.netPerHour < euCarProfile.targetHourlyNet * 0.80)
    }

    @Test
    fun offerJudgeHandlesMilesForUsAndUkDrivers() {
        val usProfile = euCarProfile.copy(countryCode = "US", currencyCode = "USD", useMiles = true, targetHourlyNet = 22.0)
        val res = ProfitEngine.judgeOffer(
            payout = 14.0,
            estimatedTip = 4.0,
            distanceInUserUnits = 5.0, // 5 miles = ~8.05 km
            estimatedMinutes = 30,
            platform = GigPlatform.DOORDASH,
            profile = usProfile
        )
        assertEquals(OfferVerdict.ACCEPT, res.verdict)
        assertTrue(res.fuelCost > 0.9)
        assertTrue(res.wearCost > 0.75)
    }

    @Test
    fun multiAppBreakdownRanksHighestNetPerHourFirst() {
        val now = 1_766_000_000_000L
        val shifts = listOf(
            GigShift(platform = GigPlatform.GLOVO, startEpochMillis = now - 2 * 3_600_000L, endEpochMillis = now, baseFare = 45.0, tips = 10.0, ordersCount = 7, distanceKm = 20.0),
            GigShift(platform = GigPlatform.BOLT, startEpochMillis = now - 3 * 3_600_000L, endEpochMillis = now, baseFare = 50.0, tips = 4.0, ordersCount = 6, distanceKm = 60.0, platformFeePctOverride = 20.0)
        )
        val stats = ProfitEngine.computePlatformBreakdown(shifts, euCarProfile)
        assertEquals(2, stats.size)
        assertEquals(GigPlatform.GLOVO, stats[0].platform)
        assertTrue(stats[0].netPerHour > stats[1].netPerHour)
    }

    @Test
    fun heatmapIdentifiesPeakFridayDinnerWindow() {
        val zone = ZoneId.of("UTC")
        val fridayEvening = ZonedDateTime.of(2026, 12, 25, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        val mondayMorning = ZonedDateTime.of(2026, 12, 21, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val shifts = listOf(
            GigShift(platform = GigPlatform.UBER_EATS, startEpochMillis = fridayEvening, endEpochMillis = fridayEvening + 2 * 3_600_000L, baseFare = 65.0, tips = 15.0, distanceKm = 22.0),
            GigShift(platform = GigPlatform.UBER_EATS, startEpochMillis = mondayMorning, endEpochMillis = mondayMorning + 2 * 3_600_000L, baseFare = 24.0, tips = 2.0, distanceKm = 25.0)
        )
        val cells = ProfitEngine.computeBestHoursHeatmap(shifts, euCarProfile, zone)
        assertEquals(42, cells.size)
        val top = ProfitEngine.topPeakWindows(cells, 1).first()
        assertEquals(DayOfWeek.FRIDAY, top.dayOfWeek)
        assertEquals(4, top.blockIndex) // 16-20 block
    }

    @Test
    fun goalProgressTracksStreakAndStandaloneExpenses() {
        val zone = ZoneId.of("UTC")
        val todayNoon = ZonedDateTime.of(2026, 12, 26, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val yestNoon = ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val shifts = listOf(
            GigShift(platform = GigPlatform.GLOVO, startEpochMillis = todayNoon - 3_600_000L, endEpochMillis = todayNoon, baseFare = 60.0, tips = 10.0, distanceKm = 15.0),
            GigShift(platform = GigPlatform.GLOVO, startEpochMillis = yestNoon - 3_600_000L, endEpochMillis = yestNoon, baseFare = 50.0, tips = 5.0, distanceKm = 15.0)
        )
        val expenses = listOf(
            GigExpense(epochMillis = todayNoon, category = ExpenseCategory.PARKING_TOLLS, amount = 5.0)
        )
        val prog = ProfitEngine.computeGoalProgress(shifts, expenses, euCarProfile, todayNoon, zone)
        assertEquals(2, prog.streakDays)
        assertTrue(prog.todayNet > 55.0)
        assertTrue(prog.dailyProgress > 0.5f)
    }

    @Test
    fun humanBicycleHasZeroFuelCost() {
        val bikeProfile = euCarProfile.copy(vehicleType = VehicleType.EBIKE_BIKE, fuelType = FuelType.HUMAN)
        assertEquals(0.0, ProfitEngine.fuelCostForDistance(45.0, bikeProfile), 0.001)
    }
}
