package com.frostcoregames.gigpay.domain

import com.frostcoregames.gigpay.ads.AdConfig
import com.frostcoregames.gigpay.ads.AdFrequency
import com.frostcoregames.gigpay.data.GigRepository
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeDashboardTest {
    private val zone = ZoneId.of("UTC")
    private fun time(day: Int, hour: Int = 12) =
        ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun newUsersStartWithBicycle() {
        val p = DriverProfile()
        assertEquals(VehicleType.EBIKE_BIKE, p.vehicleType)
        assertEquals(0.0, ProfitEngine.fuelCostForDistance(20.0, p), 0.001)
    }

    @Test fun legacySavedCarProfileIsPreserved() {
        val loaded = GigRepository.fromJson("""{"schemaVersion":1,"profile":{"setupDone":true,"vehicleType":"CAR","fuelType":"PETROL","consumptionPer100":7.2}}""")
        assertEquals(VehicleType.CAR, loaded.profile.vehicleType)
        assertEquals(7.2, loaded.profile.consumptionPer100, 0.001)
        val old = GigRepository.fromJson("""{"profile":{"setupDone":true}}""")
        assertEquals(VehicleType.CAR, old.profile.vehicleType)
    }

    @Test fun weeklyDashboardUsesOnlyCurrentCalendarWeek() {
        val p = DriverProfile()
        fun shift(day: Int, pay: Double, km: Double) = GigShift(
            platform = GigPlatform.GLOVO, startEpochMillis = time(day),
            endEpochMillis = time(day) + 3_600_000L, baseFare = pay, distanceKm = km
        )
        val a = shift(21, 30.0, 10.0)
        val b = shift(26, 40.0, 20.0)
        val old = shift(20, 100.0, 50.0)
        val state = GigAppState(profile = p, shifts = listOf(old, a, b),
            expenses = listOf(GigExpense(epochMillis = time(26), category = ExpenseCategory.MAINTENANCE, amount = 5.0)))
        val w = HomeDashboard.week(state, time(26, 20), zone)
        assertEquals(2, w.shifts.size)
        assertEquals(30.0, w.distanceKm, 0.001)
        assertEquals(2.0, w.hours, 0.001)
        val expected = ProfitEngine.calculateShiftProfit(a,p).netProfit + ProfitEngine.calculateShiftProfit(b,p).netProfit - 5.0
        assertEquals(expected,w.net,0.001)
        assertEquals(expected / 2,w.netPerHour,0.001)
    }

    @Test fun emptyWeekHasZeroValues() {
        val w = HomeDashboard.week(GigAppState(), time(26), zone)
        assertEquals(0.0,w.net,0.001)
        assertEquals(0.0,w.netPerHour,0.001)
        assertTrue(w.platforms.isEmpty())
    }

    @Test fun offerCheckerValidatesAndClassifiesOffers() {
        val p = DriverProfile(targetHourlyNet = 16.0)
        assertEquals(OfferVerdict.ACCEPT, HomeDashboard.checkOffer("18,50","12","28",p)!!.verdict)
        assertEquals(OfferVerdict.BORDERLINE, HomeDashboard.checkOffer("14","0","60",p)!!.verdict)
        assertEquals(OfferVerdict.DECLINE, HomeDashboard.checkOffer("2","10","60",p)!!.verdict)
        assertNull(HomeDashboard.checkOffer("","1","10",p))
        assertNull(HomeDashboard.checkOffer("5","1","0",p))
        assertNull(HomeDashboard.checkOffer("-5","1","10",p))
        assertNull(HomeDashboard.checkOffer("NaN","1","10",p))
        assertEquals(12.5,HomeDashboard.number("١٢٫٥")!!,0.001)
    }

    @Test fun switchingVehicleProfilesUpdatesCosts() {
        val bike = DriverProfile()
        val scooter = HomeDashboard.vehiclePreset(bike,VehicleType.SCOOTER_MOTO)
        assertEquals(VehicleType.SCOOTER_MOTO,scooter.vehicleType)
        assertTrue(ProfitEngine.fuelCostForDistance(10.0,scooter)>0)
        val custom = scooter.copy(wearPerKm=.09)
        assertEquals(custom,HomeDashboard.vehiclePreset(custom,VehicleType.SCOOTER_MOTO))
        assertEquals(VehicleType.EBIKE_BIKE,HomeDashboard.vehiclePreset(scooter,VehicleType.EBIKE_BIKE).vehicleType)
    }

    @Test fun adFrequencyCapAndTestIdsAreApplied() {
        assertTrue(AdFrequency.allowed(1000,0,75000))
        assertFalse(AdFrequency.allowed(2000,1000,75000))
        assertTrue(AdFrequency.allowed(76000,1000,75000))
        val ids = listOf(AdConfig.bannerId,AdConfig.interstitialId,AdConfig.rewardedId,
            AdConfig.rewardedInterstitialId,AdConfig.nativeId,AdConfig.appOpenId)
        // Debug uses Google's test units; release must use the real GigPay units.
        assertEquals(com.frostcoregames.gigpay.BuildConfig.DEBUG, AdConfig.USE_TEST_ADS)
        if (com.frostcoregames.gigpay.BuildConfig.DEBUG) {
            ids.forEach { assertTrue(it.startsWith("ca-app-pub-3940256099942544/")) }
        } else {
            assertEquals(listOf(
                "ca-app-pub-4164264064124693/8851919935",
                "ca-app-pub-4164264064124693/5842613214",
                "ca-app-pub-4164264064124693/1718012861",
                "ca-app-pub-4164264064124693/9979646260",
                "ca-app-pub-4164264064124693/7708706145",
                "ca-app-pub-4164264064124693/6204052783"), ids)
        }
    }
}
