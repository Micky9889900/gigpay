package com.frostcoregames.gigpay

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.frostcoregames.gigpay.ads.AdConfig
import com.frostcoregames.gigpay.ads.AdManager
import com.frostcoregames.gigpay.ads.ConsentManager
import com.frostcoregames.gigpay.data.GigRepository
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.export.GigExporter
import com.frostcoregames.gigpay.share.WeeklyShareCard
import com.frostcoregames.gigpay.ui.components.ConfettiBurstOverlay
import com.frostcoregames.gigpay.ui.components.GigBottomNav
import com.frostcoregames.gigpay.ui.components.PlatformPill
import com.frostcoregames.gigpay.ui.screens.*
import com.frostcoregames.gigpay.ui.theme.GigPayTheme
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import com.frostcoregames.gigpay.voice.GigVoiceParser
import com.frostcoregames.gigpay.widget.GigWidgetProvider

class MainActivity : AppCompatActivity() {
    private lateinit var repo: GigRepository
    private var voiceCallback: ((String) -> Unit)? = null

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            voiceCallback?.invoke(spoken)
        }
    }

    private val notifPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = GigRepository(applicationContext)
        val initial = repo.load()
        if (initial.profile.languageTag.isNotBlank()) {
            AppLanguages.apply(initial.profile.languageTag)
        }

        // Gather UMP GDPR consent before initializing AdMob
        ConsentManager.gatherConsent(this) { canRequest ->
            if (canRequest) {
                AdManager.initialize(applicationContext)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            var state by remember { mutableStateOf(initial) }
            var selectedTab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
            var returnTab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
            val insightPrefs = remember { getSharedPreferences("gigpay_rewards", android.content.Context.MODE_PRIVATE) }
            var insightsUntil by remember { mutableLongStateOf(insightPrefs.getLong("insights_until", 0L)) }
            var showBonusIntro by remember { mutableStateOf(false) }

            fun persist(next: GigAppState) {
                state = next
                repo.save(next)
                GigWidgetProvider.updateAll(applicationContext)
                GigNotificationScheduler.scheduleAll(applicationContext, next.profile)
            }

            fun navigate(tab: Int) {
                if (selectedTab == tab) return
                val leavingReports = selectedTab == 9
                selectedTab = tab
                if (leavingReports) AdManager.showInterstitialIfReady(this@MainActivity)
            }
            fun goBack() {
                navigate(if (selectedTab in listOf(1, 2, 4, 7, 8, 9, 10, 11, 12)) returnTab else 0)
            }
            fun unlockInsights() {
                insightsUntil = System.currentTimeMillis() + AdConfig.PDF_REWARD_UNLOCK_MS
                insightPrefs.edit().putLong("insights_until", insightsUntil).apply()
            }
            fun adUnavailable() {
                Toast.makeText(this@MainActivity, getString(R.string.h_ad_unavailable), Toast.LENGTH_SHORT).show()
            }
            fun openTool(tool: HomeTool) {
                returnTab = when (selectedTab) {
                    0, 3, 5, 6 -> selectedTab
                    else -> 0
                }
                val target = when (tool) {
                    HomeTool.MILEAGE -> 2
                    HomeTool.TAX -> 7
                    HomeTool.GOALS -> 8
                    HomeTool.REPORTS -> 9
                    HomeTool.WIDGET -> 10
                    HomeTool.SCOOTER -> 11
                    HomeTool.BIKE -> 12
                    HomeTool.SETTINGS -> 4
                    HomeTool.STATS -> 3
                    HomeTool.HEATMAP -> 5
                    HomeTool.OFFER -> 1
                    HomeTool.VOICE -> selectedTab
                }
                navigate(target)
            }
            fun exportCsv() {
                val f = GigExporter.exportCsv(this@MainActivity, state)
                AdManager.suppressAppOpenOnce()
                GigExporter.shareFile(this@MainActivity, f, "text/csv")
            }
            fun exportPdf() {
                fun share() {
                    val f = GigExporter.exportPdf(this@MainActivity, state)
                    AdManager.suppressAppOpenOnce()
                    GigExporter.shareFile(this@MainActivity, f, "application/pdf")
                }
                if (System.currentTimeMillis() < state.pdfUnlockUntilMs) {
                    share()
                } else {
                    AdManager.showRewarded(
                        this@MainActivity,
                        onRewarded = {
                            persist(state.copy(pdfUnlockUntilMs = System.currentTimeMillis() + AdConfig.PDF_REWARD_UNLOCK_MS))
                            share()
                        },
                        onUnavailable = { share() }
                    )
                }
            }
            fun changeLanguage(tag: String) {
                persist(state.copy(profile = state.profile.copy(languageTag = tag)))
                AppLanguages.apply(tag)
            }
            var showAddShiftDialog by remember { mutableStateOf(false) }
            var showAddExpenseDialog by remember { mutableStateOf(false) }
            var showShareDialog by remember { mutableStateOf(false) }
            var showConfetti by remember { mutableStateOf(false) }
            var prefillShift by remember { mutableStateOf<GigShift?>(null) }

            fun addShiftAndCelebrate(shift: GigShift) {
                val prevGoal = ProfitEngine.computeGoalProgress(state.shifts, state.expenses, state.profile)
                val updated = state.copy(
                    shifts = state.shifts + shift,
                    profile = state.profile.copy(lastOdometer = shift.odometerEnd ?: state.profile.lastOdometer)
                )
                persist(updated)
                val nextGoal = ProfitEngine.computeGoalProgress(updated.shifts, updated.expenses, updated.profile)
                if (GigNotificationDecisionEngine.shouldCelebrateGoalReached(prevGoal.todayNet, nextGoal.todayNet, updated.profile)) {
                    showConfetti = true
                    GigNotificationScheduler.postNow(
                        this, 3004,
                        getString(R.string.notif_goal_title),
                        getString(R.string.notif_goal_body, Countries.formatMoney(nextGoal.todayNet, updated.profile.currencyCode))
                    )
                }
                AdManager.showInterstitialIfReady(this)
            }

            var voiceRequest by remember { mutableIntStateOf(0) }
            fun startVoice() {
                                            voiceCallback = { spoken ->
                                                val parsed = GigVoiceParser.parse(spoken)
                                                val now = System.currentTimeMillis()
                                                val hrs = parsed.durationHours ?: 2.0
                                                prefillShift = GigShift(
                                                    platform = parsed.platform ?: (state.profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER),
                                                    startEpochMillis = now - (hrs * 3_600_000L).toLong(),
                                                    endEpochMillis = now,
                                                    baseFare = parsed.baseFare ?: 0.0,
                                                    tips = parsed.tips ?: 0.0,
                                                    distanceKm = parsed.distanceKm ?: 0.0,
                                                    notes = "Voice: $spoken"
                                                )
                                                showAddShiftDialog = true
                                            }
                                            runCatching {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "e.g. Uber 65 euros 12 tips 40 km 3 hours")
                                                }
                                                AdManager.suppressAppOpenOnce()
                                                voiceLauncher.launch(intent)
                                            }.onFailure {
                                                Toast.makeText(this@MainActivity, getString(R.string.h_voice_unavailable), Toast.LENGTH_SHORT).show()
                                            }
                                        }
            LaunchedEffect(voiceRequest) {
                if (voiceRequest > 0) startVoice()
            }

            val selectedLanguage = state.profile.languageTag
            val direction = if (selectedLanguage.isBlank()) androidx.compose.ui.platform.LocalLayoutDirection.current
                else if (selectedLanguage.startsWith("ar")) androidx.compose.ui.unit.LayoutDirection.Rtl
                else androidx.compose.ui.unit.LayoutDirection.Ltr
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) {
            GigPayTheme(preference = state.profile.themePreference) {
                val colors = LocalGigColors.current
                if (!state.profile.setupDone) {
                  Column(Modifier.fillMaxSize().background(colors.background)) {
                    Box(Modifier.weight(1f)) {
                    SetupWizardScreen(
                        initialProfile = remember {
                            val old = state.profile
                            if (!old.setupDone && old.vehicleType == VehicleType.CAR &&
                                old.fuelType == FuelType.PETROL && old.consumptionPer100 == 7.2 &&
                                old.wearPerKm == 0.12 && old.dailyFixedCost == 8.0)
                                HomeDashboard.vehiclePreset(old, VehicleType.EBIKE_BIKE)
                            else old
                        },
                        onLanguageSelected = { tag ->
                            AppLanguages.apply(tag)
                            persist(state.copy(profile = state.profile.copy(languageTag = tag)))
                        },
                        onFinish = { doneProfile ->
                            persist(state.copy(profile = doneProfile))
                        }
                    )
                    }
                    com.frostcoregames.gigpay.ads.GigBannerAd(Modifier.navigationBarsPadding())
                  }
                } else {
                    androidx.activity.compose.BackHandler(enabled = selectedTab != 0) { goBack() }
                    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
                        Scaffold(
                            containerColor = colors.background,
                            bottomBar = {
                                Column(Modifier.fillMaxWidth().background(colors.surface)) {
                                    com.frostcoregames.gigpay.ads.GigBannerAd()
                                    val navIndex = when (selectedTab) {
                                        0 -> 0
                                        3 -> 1
                                        5 -> 2
                                        else -> 3
                                    }
                                    GigBottomNav(selectedIndex = navIndex, onSelect = { idx ->
                                        navigate(when (idx) { 0 -> 0; 1 -> 3; 2 -> 5; else -> 6 })
                                    })
                                }
                            }
                        ) { pad ->
                            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                                when (selectedTab) {
                                    0 -> CockpitScreen(
                                        state = state,
                                        onStartOrStopShift = {
                                            val act = state.activeSession
                                            if (act == null) {
                                                val plat = state.profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER
                                                persist(
                                                    state.copy(
                                                        activeSession = ActiveSession(
                                                            startEpochMillis = System.currentTimeMillis(),
                                                            platform = plat,
                                                            startOdometer = state.profile.lastOdometer
                                                        )
                                                    )
                                                )
                                            } else {
                                                prefillShift = GigShift(
                                                    platform = act.platform,
                                                    startEpochMillis = act.startEpochMillis,
                                                    endEpochMillis = System.currentTimeMillis(),
                                                    odometerStart = act.startOdometer
                                                )
                                                persist(state.copy(activeSession = null))
                                                showAddShiftDialog = true
                                            }
                                        },
                                        onOpenLogShift = {
                                            prefillShift = null
                                            showAddShiftDialog = true
                                        },
                                        onOpenLogExpense = { showAddExpenseDialog = true },
                                        onOpenOfferJudge = { openTool(HomeTool.OFFER) },
                                        onOpenShareCard = { showShareDialog = true },
                                        onVoiceQuickLog = { startVoice() },
                                        onTool = { tool -> openTool(tool) },
                                        onLanguageChange = { tag -> changeLanguage(tag) },
                                        onOfferJudged = {
                                            persist(state.copy(profile = state.profile.copy(offersJudgedCount = state.profile.offersJudgedCount + 1)))
                                        }
                                    )
                                    1 -> DetailPage(androidx.compose.ui.res.stringResource(R.string.h_worth_it), { goBack() }) {
                                    OfferJudgeScreen(
                                        profile = state.profile,
                                        onOfferJudged = {
                                            persist(state.copy(profile = state.profile.copy(offersJudgedCount = state.profile.offersJudgedCount + 1)))
                                        },
                                        onLogAcceptedOffer = { shift ->
                                            addShiftAndCelebrate(shift)
                                            Toast.makeText(this@MainActivity, "Order logged to shifts!", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    }
                                    2 -> DetailPage(androidx.compose.ui.res.stringResource(R.string.h_mileage), { goBack() }) {
                                        ShiftsExpensesScreen(
                                            state = state,
                                            onAddShift = {
                                                prefillShift = null
                                                showAddShiftDialog = true
                                            },
                                            onAddExpense = { showAddExpenseDialog = true },
                                            onDeleteShift = { id ->
                                                persist(state.copy(shifts = state.shifts.filterNot { it.id == id }))
                                            },
                                            onDeleteExpense = { id ->
                                                persist(state.copy(expenses = state.expenses.filterNot { it.id == id }))
                                            },
                                            onExportCsv = { exportCsv() },
                                            onExportPdf = { exportPdf() }
                                        )
                                    }
                                    3, 5 -> InsightsScreen(
                                        state = state,
                                        heatmapOnly = selectedTab == 5,
                                        insightsUnlocked = System.currentTimeMillis() < insightsUntil,
                                        onUnlockInsights = {
                                            AdManager.showRewarded(
                                                this@MainActivity,
                                                onRewarded = { unlockInsights() },
                                                onUnavailable = { adUnavailable() }
                                            )
                                        },
                                        onBonusInsights = { showBonusIntro = true }
                                    )
                                    4 -> DetailPage(androidx.compose.ui.res.stringResource(R.string.h_settings), { goBack() }) {
                                        SettingsScreen(
                                            profile = state.profile,
                                            onUpdateProfile = { p ->
                                                persist(state.copy(profile = p))
                                                Toast.makeText(this@MainActivity, getString(R.string.h_saved), Toast.LENGTH_SHORT).show()
                                            },
                                            onLanguageChange = { tag -> changeLanguage(tag) },
                                            onOpenPrivacyOptions = {
                                                ConsentManager.showPrivacyOptionsForm(this@MainActivity)
                                            }
                                        )
                                    }
                                    6 -> MoreScreen(onTool = { tool ->
                                        if (tool == HomeTool.VOICE) {
                                            // Voice logging is also available from the home tool grid.
                                            navigate(0)
                                            voiceRequest++
                                        } else openTool(tool)
                                    })
                                    else -> {
                                        val tool = when (selectedTab) {
                                            7 -> HomeTool.TAX
                                            8 -> HomeTool.GOALS
                                            9 -> HomeTool.REPORTS
                                            10 -> HomeTool.WIDGET
                                            11 -> HomeTool.SCOOTER
                                            else -> HomeTool.BIKE
                                        }
                                        val title = when (tool) {
                                            HomeTool.TAX -> R.string.h_tax
                                            HomeTool.GOALS -> R.string.h_goals
                                            HomeTool.REPORTS -> R.string.h_reports
                                            HomeTool.WIDGET -> R.string.h_widget
                                            HomeTool.SCOOTER -> R.string.h_scooter_profile
                                            else -> R.string.h_bike_profile
                                        }
                                        DetailPage(androidx.compose.ui.res.stringResource(title), { goBack() }) {
                                            ToolDetailScreen(
                                                tool = tool,
                                                state = state,
                                                onUpdateProfile = { p ->
                                                    persist(state.copy(profile = p))
                                                    Toast.makeText(this@MainActivity, getString(R.string.h_saved), Toast.LENGTH_SHORT).show()
                                                },
                                                onExportCsv = { exportCsv() },
                                                onExportPdf = { exportPdf() },
                                                onShare = { showShareDialog = true }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showBonusIntro) {
                            AlertDialog(
                                onDismissRequest = { showBonusIntro = false },
                                containerColor = colors.surface,
                                title = { Text(androidx.compose.ui.res.stringResource(R.string.h_bonus), color = colors.textPrimary) },
                                text = { Text(androidx.compose.ui.res.stringResource(R.string.h_bonus_intro), color = colors.textSecondary) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showBonusIntro = false
                                        AdManager.showRewardedInterstitialIfReady(
                                            this@MainActivity,
                                            onUnavailable = { adUnavailable() },
                                            onRewarded = { unlockInsights() }
                                        )
                                    }) { Text(androidx.compose.ui.res.stringResource(R.string.h_watch)) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showBonusIntro = false }) {
                                        Text(androidx.compose.ui.res.stringResource(R.string.h_skip))
                                    }
                                }
                            )
                        }
                        ConfettiBurstOverlay(visible = showConfetti, onFinished = { showConfetti = false })
                    }

                    if (showAddShiftDialog) {
                        AddShiftDialog(
                            profile = state.profile,
                            prefill = prefillShift,
                            onDismiss = { showAddShiftDialog = false },
                            onSave = { shift ->
                                showAddShiftDialog = false
                                addShiftAndCelebrate(shift)
                            }
                        )
                    }

                    if (showAddExpenseDialog) {
                        AddExpenseDialog(
                            currencyCode = state.profile.currencyCode,
                            onDismiss = { showAddExpenseDialog = false },
                            onSave = { exp ->
                                showAddExpenseDialog = false
                                persist(state.copy(expenses = state.expenses + exp))
                            }
                        )
                    }

                    if (showShareDialog) {
                        val bmp = remember(state) { WeeklyShareCard.renderBitmap(state) }
                        Dialog(onDismissRequest = { showShareDialog = false }) {
                            Surface(shape = RoundedCornerShape(20.dp), color = colors.surface) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Weekly Profit Card", color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Weekly Profit Card", modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { showShareDialog = false }, modifier = Modifier.weight(1f)) {
                                            Text("Close")
                                        }
                                        Button(
                                            onClick = {
                                                val file = WeeklyShareCard.saveCardPng(this@MainActivity, state)
                                                AdManager.suppressAppOpenOnce()
                                                GigExporter.shareFile(this@MainActivity, file, "image/png")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Share PNG")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    private var wasStopped = false

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) wasStopped = true
    }

    override fun onResume() {
        super.onResume()
        if (wasStopped) {
            wasStopped = false
            if (::repo.isInitialized && repo.load().profile.setupDone) {
                AdManager.showAppOpenIfReady(this)
            }
        }
    }
}

@Composable
private fun DetailPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        DetailHeader(title, onBack)
        Box(Modifier.weight(1f)) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddShiftDialog(
    profile: DriverProfile,
    prefill: GigShift?,
    onDismiss: () -> Unit,
    onSave: (GigShift) -> Unit
) {
    val colors = LocalGigColors.current
    var platform by remember { mutableStateOf(prefill?.platform ?: profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER) }
    var baseFare by remember { mutableStateOf(if ((prefill?.baseFare ?: 0.0) > 0) prefill!!.baseFare.toString() else "") }
    var tips by remember { mutableStateOf(if ((prefill?.tips ?: 0.0) > 0) prefill!!.tips.toString() else "") }
    var bonuses by remember { mutableStateOf("") }
    var orders by remember { mutableStateOf((prefill?.ordersCount ?: 8).toString()) }
    var hours by remember { mutableStateOf(String.format(java.util.Locale.US, "%.1f", prefill?.durationHours ?: 4.0)) }
    var dist by remember { mutableStateOf(if ((prefill?.distanceKm ?: 0.0) > 0) prefill!!.distanceKm.toString() else "") }
    var odoStart by remember { mutableStateOf((prefill?.odometerStart ?: profile.lastOdometer)?.toInt()?.toString() ?: "") }
    var odoEnd by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Log Gig Shift", color = colors.textPrimary, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (profile.selectedPlatforms.take(5)).forEach { p ->
                        PlatformPill(platform = p, selected = p == platform) { platform = p }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = baseFare, onValueChange = { baseFare = it }, label = { Text("Base Fare") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = tips, onValueChange = { tips = it }, label = { Text("Tips") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Hours") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = orders, onValueChange = { orders = it }, label = { Text("Orders") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = odoStart, onValueChange = { odoStart = it }, label = { Text("Odo Start") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = odoEnd, onValueChange = { odoEnd = it }, label = { Text("Odo End") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dist, onValueChange = { dist = it }, label = { Text("Or Dist (${Countries.distanceUnitLabel(profile.useMiles)})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bonuses, onValueChange = { bonuses = it }, label = { Text("Bonus/Quest") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val h = (hours.replace(',', '.').toDoubleOrNull() ?: 3.0).coerceAtLeast(0.1)
                    val os = odoStart.replace(',', '.').toDoubleOrNull()
                    val oe = odoEnd.replace(',', '.').toDoubleOrNull()
                    val dRaw = dist.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val dKm = if (profile.useMiles) dRaw / 0.621371 else dRaw
                    onSave(
                        GigShift(
                            platform = platform,
                            startEpochMillis = now - (h * 3_600_000L).toLong(),
                            endEpochMillis = now,
                            baseFare = baseFare.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            tips = tips.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            bonuses = bonuses.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            ordersCount = orders.toIntOrNull() ?: 1,
                            distanceKm = dKm,
                            odometerStart = os,
                            odometerEnd = oe,
                            platformFeePctOverride = platform.defaultCommissionPct,
                            notes = prefill?.notes ?: ""
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.mint, contentColor = colors.onAccent)
            ) {
                Text("Save Shift", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (GigExpense) -> Unit
) {
    val colors = LocalGigColors.current
    var cat by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Log Driver Expense", color = colors.textPrimary, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { c ->
                        FilterChip(selected = c == cat, onClick = { cat = c }, label = { Text(c.name, maxLines = 1) })
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (${Countries.symbolFor(currencyCode)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onSave(GigExpense(category = cat, amount = amt, note = note.trim()))
                    } else onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.coral, contentColor = colors.onAccent)
            ) {
                Text("Save Expense", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
