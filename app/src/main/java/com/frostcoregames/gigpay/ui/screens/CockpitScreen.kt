package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.ads.GigBannerAd
import com.frostcoregames.gigpay.ads.GigNativeAdCard
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.*
import com.frostcoregames.gigpay.ui.theme.LocalGigColors

@Composable
fun CockpitScreen(
    state: GigAppState,
    onStartOrStopShift: () -> Unit,
    onOpenLogShift: () -> Unit,
    onOpenLogExpense: () -> Unit,
    onOpenOfferJudge: () -> Unit,
    onOpenShareCard: () -> Unit,
    onVoiceQuickLog: () -> Unit,
    nowMs: Long = System.currentTimeMillis()
) {
    val colors = LocalGigColors.current
    val profile = state.profile
    val cur = profile.currencyCode
    var range by remember { mutableStateOf(TimeRange.TODAY) }

    val goal = remember(state.shifts, state.expenses, profile, nowMs) {
        ProfitEngine.computeGoalProgress(state.shifts, state.expenses, profile, nowMs)
    }
    val summary = remember(state.shifts, state.expenses, profile, range, nowMs) {
        ProfitEngine.computePeriodSummary(state.shifts, state.expenses, profile, range, nowMs)
    }
    val badges = remember(state, nowMs) {
        GigAchievementEngine.evaluate(state, nowMs)
    }
    val unlockedCount = badges.count { it.unlocked }
    val active = state.activeSession

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top cockpit header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "GIGPAY PRO",
                        color = colors.cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = stringResource(R.string.cockpit_subtitle),
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (goal.streakDays > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(colors.amber.copy(alpha = 0.18f))
                                .border(1.dp, colors.amber.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                            Text("${goal.streakDays}d", color = colors.amber, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    IconButton(
                        onClick = onVoiceQuickLog,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice Log", tint = colors.cyan, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Period selector pills
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    TimeRange.TODAY to stringResource(R.string.range_today),
                    TimeRange.WEEK_7D to stringResource(R.string.range_7d),
                    TimeRange.MONTH_30D to stringResource(R.string.range_30d)
                ).forEach { (r, label) ->
                    val sel = r == range
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.cyan.copy(alpha = 0.18f) else colors.surface)
                            .border(1.dp, if (sel) colors.cyan else colors.border, RoundedCornerShape(12.dp))
                            .clickable { range = r }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) colors.cyan else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Hero Net Profit + Live Goal Ring Card
        item {
            CockpitCard(accentColor = if (goal.dailyProgress >= 1f) colors.mint else colors.cyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.true_net_profit),
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        CountUpMoneyText(
                            amount = summary.netProfit,
                            currencyCode = cur,
                            color = if (summary.netProfit >= 0) colors.mint else colors.coral,
                            fontSizeSp = 30
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cyan.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${Countries.formatMoney(summary.netPerHour, cur)}/h",
                                    color = colors.cyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "${Countries.formatMoney(summary.netPerUnit, cur)}/${Countries.distanceUnitLabel(profile.useMiles)}",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(
                                R.string.weekly_goal_line,
                                Countries.formatMoney(goal.weekNet, cur),
                                Countries.formatMoney(goal.weeklyGoal, cur)
                            ),
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { goal.weeklyProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(0.9f).height(6.dp).clip(RoundedCornerShape(99.dp)),
                            color = colors.mint,
                            trackColor = colors.border
                        )
                    }
                    GoalProgressRing(
                        progress = goal.dailyProgress,
                        netValueText = Countries.formatMoney(goal.todayNet, cur, 0),
                        goalLabel = stringResource(R.string.daily_goal_short, Countries.formatMoney(goal.dailyGoal, cur, 0)),
                        size = 128.dp
                    )
                }
            }
        }

        // Zero-GPS Shift Session Card (Start / End Shift)
        item {
            CockpitCard(accentColor = if (active != null) colors.mint else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (active != null) Icons.Rounded.RadioButtonChecked else Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (active != null) colors.mint else colors.cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (active != null) stringResource(R.string.shift_live_title, active.platform.displayName) else stringResource(R.string.zero_gps_title),
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (active != null) {
                                val mins = ((nowMs - active.startEpochMillis).coerceAtLeast(0L) / 60_000L)
                                "${mins / 60}h ${mins % 60}m • Odometer: ${active.startOdometer?.toInt() ?: "—"}"
                            } else {
                                stringResource(R.string.zero_gps_desc)
                            },
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = onStartOrStopShift,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active != null) colors.coral else colors.cyan,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Text(
                            text = if (active != null) stringResource(R.string.btn_end_shift) else stringResource(R.string.btn_start_shift),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 4-Tile Financial Reality Breakdown
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(stringResource(R.string.stat_gross), Countries.formatMoney(summary.gross, cur), colors.textPrimary, Modifier.weight(1f))
                StatTile(stringResource(R.string.stat_tips), Countries.formatMoney(summary.tips, cur), colors.amber, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(stringResource(R.string.stat_costs), "-" + Countries.formatMoney(summary.costs, cur), colors.coral, Modifier.weight(1f))
                StatTile(stringResource(R.string.stat_tax_reserve), Countries.formatMoney(summary.taxSetAside, cur), colors.cyan, Modifier.weight(1f))
            }
        }

        // Quick Actions Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuickActionButton(Icons.Rounded.AddCircle, stringResource(R.string.action_log_shift), colors.mint, Modifier.weight(1f), onOpenLogShift)
                QuickActionButton(Icons.Rounded.LocalGasStation, stringResource(R.string.action_expense), colors.coral, Modifier.weight(1f), onOpenLogExpense)
                QuickActionButton(Icons.Rounded.Calculate, stringResource(R.string.action_worth_it), colors.cyan, Modifier.weight(1f), onOpenOfferJudge)
                QuickActionButton(Icons.Rounded.Share, stringResource(R.string.action_share), colors.amber, Modifier.weight(1f), onOpenShareCard)
            }
        }

        // Badges Strip
        item {
            CockpitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.badges_title), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("$unlockedCount/${badges.size}", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(badges) { b ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (b.unlocked) colors.mint.copy(alpha = 0.16f) else colors.surfaceElevated)
                                .border(1.dp, if (b.unlocked) colors.mint else colors.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (b.unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (b.unlocked) colors.mint else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(b.title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(b.progressText, color = colors.textSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Native Ad + Adaptive Banner
        item { GigNativeAdCard() }
        item { GigBannerAd() }
    }
}

@Composable
private fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = LocalGigColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
