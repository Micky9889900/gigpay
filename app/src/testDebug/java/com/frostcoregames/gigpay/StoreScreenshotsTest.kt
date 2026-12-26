package com.frostcoregames.gigpay

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.share.WeeklyShareCard
import com.frostcoregames.gigpay.ui.components.GigBottomNav
import com.frostcoregames.gigpay.ui.screens.*
import com.frostcoregames.gigpay.ui.theme.GigPayTheme
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import android.app.Application
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [34], qualifiers = "en-rGB-w540dp-h960dp-xhdpi")
class StoreScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val outDir = File("/workspace/gigpay/docs/store/screenshots-916").apply { mkdirs() }
    private val opts = RoborazziOptions(taskType = RoborazziTaskType.Record)

    private val fixedZone = ZoneId.of("UTC")
    private val fixedNow = ZonedDateTime.of(2026, 12, 26, 20, 0, 0, 0, fixedZone).toInstant().toEpochMilli()

    private fun sampleState(): GigAppState {
        val profile = DriverProfile(
            setupDone = true,
            ageConfirmed18 = true,
            countryCode = "PT",
            currencyCode = "EUR",
            useMiles = false,
            vehicleType = VehicleType.CAR,
            fuelType = FuelType.PETROL,
            consumptionPer100 = 6.8,
            fuelPricePerUnit = 1.68,
            wearPerKm = 0.10,
            dailyFixedCost = 7.0,
            targetHourlyNet = 16.0,
            dailyProfitGoal = 100.0,
            weeklyProfitGoal = 600.0,
            taxSetAsidePct = 20.0,
            selectedPlatforms = listOf(GigPlatform.UBER_EATS, GigPlatform.BOLT, GigPlatform.GLOVO, GigPlatform.UBER),
            lastOdometer = 84512.0,
            offersJudgedCount = 12
        )

        fun shiftAt(daysAgo: Long, hour: Int, durH: Double, plat: GigPlatform, base: Double, tips: Double, km: Double, orders: Int, odoStart: Double? = null): GigShift {
            val start = ZonedDateTime.of(2026, 12, 26, hour, 0, 0, 0, fixedZone).minusDays(daysAgo).toInstant().toEpochMilli()
            return GigShift(
                platform = plat,
                startEpochMillis = start,
                endEpochMillis = start + (durH * 3_600_000L).toLong(),
                baseFare = base,
                tips = tips,
                ordersCount = orders,
                distanceKm = km,
                odometerStart = odoStart,
                odometerEnd = odoStart?.plus(km),
                platformFeePctOverride = plat.defaultCommissionPct
            )
        }

        val shifts = listOf(
            shiftAt(0, 12, 3.0, GigPlatform.GLOVO, 48.0, 11.5, 28.0, 9, 84420.0),
            shiftAt(0, 17, 2.5, GigPlatform.UBER_EATS, 52.0, 14.0, 26.0, 8, 84486.0),
            shiftAt(1, 18, 4.0, GigPlatform.UBER_EATS, 88.0, 22.0, 42.0, 14),
            shiftAt(1, 12, 3.0, GigPlatform.BOLT, 76.0, 8.0, 58.0, 9),
            shiftAt(2, 19, 3.5, GigPlatform.GLOVO, 72.0, 16.0, 35.0, 12),
            shiftAt(3, 17, 4.0, GigPlatform.UBER, 98.0, 11.0, 68.0, 11),
            shiftAt(4, 13, 3.0, GigPlatform.BOLT, 62.0, 6.0, 46.0, 8),
            shiftAt(5, 20, 3.5, GigPlatform.UBER_EATS, 84.0, 19.0, 38.0, 13),
            shiftAt(6, 18, 4.0, GigPlatform.GLOVO, 80.0, 18.0, 41.0, 14)
        )

        val expenses = listOf(
            GigExpense(epochMillis = fixedNow - 3_600_000L, category = ExpenseCategory.FUEL, amount = 38.50, units = 22.9, note = "Galp 95"),
            GigExpense(epochMillis = fixedNow - 86_400_000L, category = ExpenseCategory.PARKING_TOLLS, amount = 4.20, note = "City center")
        )

        return GigAppState(
            profile = profile,
            shifts = shifts,
            expenses = expenses,
            activeSession = ActiveSession(
                startEpochMillis = fixedNow - 95 * 60_000L,
                platform = GigPlatform.UBER_EATS,
                startOdometer = 84512.0
            )
        )
    }

    private fun capture(filename: String) {
        composeRule.waitForIdle()
        val roots = composeRule.onAllNodes(isRoot())
        val count = roots.fetchSemanticsNodes().size
        roots[count - 1].captureRoboImage(File(outDir, filename).path, opts)
    }

    @Test
    fun shot01_cockpitHome() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(0) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        CockpitScreen(st, {}, {}, {}, {}, {}, {}, nowMs = fixedNow)
                    }
                }
            }
        }
        capture("01-cockpit-home.png")
    }

    @Test
    fun shot02_offerJudgeAccept() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(1) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        OfferJudgeScreen(st.profile, "11.50", "3.00", "5.4", "24", GigPlatform.GLOVO, {}, {})
                    }
                }
            }
        }
        capture("02-offer-judge-accept.png")
    }

    @Test
    fun shot03_offerJudgeDecline() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(1) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        OfferJudgeScreen(st.profile, "4.20", "0.00", "11.5", "34", GigPlatform.UBER_EATS, {}, {})
                    }
                }
            }
        }
        capture("03-offer-judge-decline.png")
    }

    @Test
    fun shot04_insightsHeatmap() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(3) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        InsightsScreen(st)
                    }
                }
            }
        }
        capture("04-insights-heatmap.png")
    }

    @Test
    fun shot05_shiftsOdometer() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(2) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        ShiftsExpensesScreen(st, {}, {}, {}, {}, {}, {})
                    }
                }
            }
        }
        capture("05-shifts-odometer.png")
    }

    @Test
    fun shot06_settingsProfile() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(4) {} }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        SettingsScreen(st.profile, {}, {}, {})
                    }
                }
            }
        }
        capture("06-settings-profile.png")
    }

    @Test
    fun shot07_weeklyShareCard() {
        val st = sampleState()
        val bmp: Bitmap = WeeklyShareCard.renderBitmap(st)
        composeRule.setContent {
            GigPayTheme {
                val colors = LocalGigColors.current
                Column(
                    modifier = Modifier.fillMaxSize().background(colors.background).padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("SHARE YOUR WEEKLY PROFIT", color = colors.cyan, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
                    Spacer(Modifier.height(14.dp))
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                }
            }
        }
        capture("07-weekly-share-card.png")
    }

    @Test
    @Config(application = Application::class, sdk = [34], qualifiers = "ar-ldrtl-w540dp-h960dp-xhdpi")
    fun shot08_arabicRtlCockpit() {
        val st = sampleState()
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GigPayTheme {
                    Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(0) {} }) { pad ->
                        Box(Modifier.fillMaxSize().padding(pad)) {
                            CockpitScreen(st, {}, {}, {}, {}, {}, {}, nowMs = fixedNow)
                        }
                    }
                }
            }
        }
        capture("08-arabic-rtl-cockpit.png")
    }
}
