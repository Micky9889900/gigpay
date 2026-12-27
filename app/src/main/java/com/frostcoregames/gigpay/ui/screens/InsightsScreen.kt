package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun InsightsScreen(
    state: GigAppState,
    heatmapOnly: Boolean = false,
    insightsUnlocked: Boolean = false,
    onUnlockInsights: () -> Unit = {},
    onBonusInsights: () -> Unit = {}
) {
    val colors = LocalGigColors.current
    val profile = state.profile
    val cur = profile.currencyCode

    val platforms = remember(state.shifts, profile) {
        ProfitEngine.computePlatformBreakdown(state.shifts, profile)
    }
    val heatmap = remember(state.shifts, profile) {
        ProfitEngine.computeBestHoursHeatmap(state.shifts, profile)
    }
    val peaks = remember(heatmap) { ProfitEngine.topPeakWindows(heatmap, 3) }
    val maxNetHr = remember(heatmap) { heatmap.maxOfOrNull { it.avgNetPerHour }?.coerceAtLeast(1.0) ?: 1.0 }
    val maxPlatHr = remember(platforms) { platforms.maxOfOrNull { it.netPerHour }?.coerceAtLeast(1.0) ?: 1.0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(stringResource(if (heatmapOnly) R.string.h_heatmap else R.string.h_stats), color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text(stringResource(R.string.insights_header), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (!heatmapOnly) {
        item {
            val week = remember(state) { com.frostcoregames.gigpay.domain.HomeDashboard.week(state) }
            CockpitCard(accentColor = colors.cyan) {
                Text(stringResource(R.string.h_this_week), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.frostcoregames.gigpay.ui.components.StatTile(stringResource(R.string.h_net_profit), Countries.formatMoney(week.net, cur), colors.cyan, Modifier.weight(1f))
                    com.frostcoregames.gigpay.ui.components.StatTile(stringResource(R.string.h_net_hour), Countries.formatMoney(week.netPerHour, cur), colors.amber, Modifier.weight(1f))
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                ProfitSplitCard(platforms, Modifier.widthIn(max = 340.dp).fillMaxWidth())
            }
        }
        // Multi-App Net €/hr Leaderboard
        item {
            CockpitCard(accentColor = colors.cyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.insights_multiapp_title), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.insights_multiapp_desc), color = colors.textSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))

                if (platforms.isEmpty()) {
                    Text(stringResource(R.string.insights_empty), color = colors.textSecondary, fontSize = 13.sp)
                } else {
                    platforms.forEachIndexed { idx, stat ->
                        val platColor = Color(stat.platform.colorHex)
                        val barFrac = (stat.netPerHour / maxPlatHr).toFloat().coerceIn(0.08f, 1f)
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "#${idx + 1}  ${stat.platform.displayName}",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${Countries.formatMoney(stat.netPerHour, cur)}/h net  •  ${Countries.formatMoney(stat.netProfit, cur)}",
                                    color = colors.mint,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(colors.surfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(barFrac)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(platColor)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${stat.ordersCount} orders • Avg tip ${Countries.formatMoney(stat.avgTipPerOrder, cur)} • ${stat.shareOfNetPct.toInt()}% of net",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }


        item { com.frostcoregames.gigpay.ads.GigNativeAdCard() }
        item { ExtraInsightsCard(state, insightsUnlocked, onUnlockInsights, onBonusInsights) }
        }

        // Best Hours & Days Earnings Heatmap
        item {
            CockpitCard(accentColor = colors.mint) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.mint, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.insights_heatmap_title), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.insights_heatmap_desc), color = colors.textSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))

                // Peak Gold Windows pills
                if (peaks.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        peaks.forEach { cell ->
                            val dayShort = cell.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.mint.copy(alpha = 0.16f))
                                    .border(1.dp, colors.mint.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("$dayShort ${ProfitEngine.blockLabel(cell.blockIndex)}", color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${Countries.formatMoney(cell.avgNetPerHour, cur)}/h", color = colors.mint, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // 7x6 Heatmap Grid
                val cellMap = heatmap.associateBy { it.dayOfWeek to it.blockIndex }
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    Spacer(Modifier.width(34.dp))
                    for (b in 0..5) {
                        Text(
                            text = ProfitEngine.blockLabel(b).substringBefore("–"),
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                for (day in DayOfWeek.entries) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(34.dp)
                        )
                        for (b in 0..5) {
                            val cell = cellMap[day to b]
                            val intensity = if (cell != null && cell.sampleCount > 0) {
                                (cell.avgNetPerHour / maxNetHr).toFloat().coerceIn(0.15f, 1f)
                            } else 0f
                            val bg = when {
                                intensity <= 0f -> colors.surfaceElevated
                                intensity >= 0.80f -> colors.amber
                                intensity >= 0.50f -> colors.cyan.copy(alpha = 0.75f)
                                else -> colors.cyan.copy(alpha = 0.30f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell != null && cell.sampleCount > 0) {
                                    Text(
                                        text = cell.avgNetPerHour.toInt().toString(),
                                        color = if (intensity >= 0.65f) colors.onAccent else colors.textPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (heatmapOnly) {
            item { com.frostcoregames.gigpay.ads.GigNativeAdCard() }
        }
    }
}
