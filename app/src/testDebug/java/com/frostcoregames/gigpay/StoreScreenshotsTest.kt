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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement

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

    @org.junit.Before
    fun useNeutralPlatformNames() {
        GigPlatform.screenshotNames = GigPlatform.entries.associateWith { p ->
            when (p) {
                GigPlatform.UBER_EATS -> "App A"
                GigPlatform.GLOVO -> "App B"
                GigPlatform.BOLT -> "App C"
                GigPlatform.UBER -> "App D"
                GigPlatform.BOLT_FOOD -> "App E"
                GigPlatform.DOORDASH -> "App F"
                GigPlatform.WOLT -> "App G"
                GigPlatform.JUST_EAT -> "App H"
                GigPlatform.DELIVEROO -> "App I"
                GigPlatform.LYFT -> "App J"
                GigPlatform.AMAZON_FLEX -> "App K"
                GigPlatform.IFOOD -> "App L"
                GigPlatform.NINETY_NINE -> "App M"
                GigPlatform.RAPPI -> "App N"
                GigPlatform.OTHER -> "Other"
            }
        }
    }

    @org.junit.After
    fun restorePlatformNames() {
        GigPlatform.screenshotNames = emptyMap()
    }

    private fun sampleState(): GigAppState {
        val profile = DriverProfile(
            setupDone = true,
            ageConfirmed18 = true,
            countryCode = "PT",
            currencyCode = "EUR",
            useMiles = false,
            vehicleType = VehicleType.SCOOTER_MOTO,
            fuelType = FuelType.PETROL,
            consumptionPer100 = 3.1,
            fuelPricePerUnit = 1.68,
            wearPerKm = 0.05,
            dailyFixedCost = 3.5,
            targetHourlyNet = 16.0,
            dailyProfitGoal = 100.0,
            weeklyProfitGoal = 1000.0,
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
            GigExpense(epochMillis = fixedNow - 3_600_000L, category = ExpenseCategory.FUEL, amount = 38.50, units = 22.9, note = "Fuel refill"),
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(0) {} } }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        CockpitScreen(st, {}, {}, {}, {}, {}, {}, nowMs = fixedNow, initialOffer = listOf("18.50", "12", "28"))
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(0) {} } }) { pad ->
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(0) {} } }) { pad ->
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(2) {} } }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        InsightsScreen(st, heatmapOnly = true)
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(3) {} } }) { pad ->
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
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(3) {} } }) { pad ->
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
                    Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { Column { GigBottomNav(0) {} } }) { pad ->
                        Box(Modifier.fillMaxSize().padding(pad)) {
                            CockpitScreen(st, {}, {}, {}, {}, {}, {}, nowMs = fixedNow, initialOffer = listOf("18.50", "12", "28"))
                        }
                    }
                }
            }
        }
        capture("08-arabic-rtl-cockpit.png")
    }

    @Test
    fun shot09_stats() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = {
                    Column { GigBottomNav(1) {} }
                }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) { InsightsScreen(st) }
                }
            }
        }
        capture("09-stats.png")
    }

    @Test
    fun homeOfferCheckerCalculatesAndRejectsInvalidInput() {
        val st = sampleState()
        var checks = 0
        val opened = mutableListOf<HomeTool>()
        var voice = 0
        composeRule.setContent {
            GigPayTheme {
                CockpitScreen(st, {}, {}, {}, {}, {}, { voice++ }, nowMs = fixedNow,
                    onTool = { opened.add(it) }, onOfferJudged = { checks++ })
            }
        }
        composeRule.onNodeWithTag("check_profit").performScrollTo().performClick()
        composeRule.onNodeWithTag("offer_verdict").assertDoesNotExist()
        org.junit.Assert.assertEquals(0, checks)
        composeRule.onNodeWithTag("offer_payout").performTextReplacement("18.50")
        composeRule.onNodeWithTag("offer_distance").performTextReplacement("12")
        composeRule.onNodeWithTag("offer_time").performTextReplacement("28")
        composeRule.onNodeWithTag("check_profit").performScrollTo().performClick()
        composeRule.onNodeWithTag("offer_verdict").assertExists()
        org.junit.Assert.assertEquals(1, checks)
        listOf(HomeTool.MILEAGE, HomeTool.TAX, HomeTool.GOALS, HomeTool.REPORTS, HomeTool.WIDGET, HomeTool.SCOOTER, HomeTool.BIKE).forEach { tool ->
            composeRule.onNodeWithTag("home_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("tool_" + tool.name))
            composeRule.onNodeWithTag("tool_" + tool.name).performClick()
        }
        org.junit.Assert.assertEquals(7, opened.size)
        composeRule.onNodeWithTag("tool_VOICE").performClick()
        org.junit.Assert.assertEquals(1, voice)
    }

    @Test
    @Config(application = Application::class, sdk = [34], qualifiers = "en-rGB-w360dp-h780dp-xhdpi")
    fun narrowPhoneHomeRenders() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = {
                    Column { GigBottomNav(0) {} }
                }) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        CockpitScreen(st, {}, {}, {}, {}, {}, {}, nowMs = fixedNow, initialOffer = listOf("18.50", "12", "28"))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val roots = composeRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().size - 1].captureRoboImage("/tmp/gigpay-narrow.png", opts)
    }


    @Test
    fun shot10_taxSetAside() {
        val st = sampleState()
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(3) {} }) { pad ->
                    Column(Modifier.fillMaxSize().padding(pad)) {
                        DetailHeader(androidx.compose.ui.res.stringResource(R.string.h_tax), {})
                        ToolDetailScreen(HomeTool.TAX, st, {})
                    }
                }
            }
        }
        capture("10-tax-set-aside.png")
    }

    @Test
    fun shot11_bikeProfile() {
        val base = sampleState()
        val st = base.copy(profile = HomeDashboard.vehiclePreset(base.profile, VehicleType.EBIKE_BIKE))
        composeRule.setContent {
            GigPayTheme {
                Scaffold(containerColor = LocalGigColors.current.background, bottomBar = { GigBottomNav(3) {} }) { pad ->
                    Column(Modifier.fillMaxSize().padding(pad)) {
                        DetailHeader(androidx.compose.ui.res.stringResource(R.string.h_bike_profile), {})
                        ToolDetailScreen(HomeTool.BIKE, st, {})
                    }
                }
            }
        }
        capture("11-bike-profile.png")
    }

}
