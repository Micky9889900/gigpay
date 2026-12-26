package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.components.PlatformPill
import com.frostcoregames.gigpay.ui.components.StatTile
import com.frostcoregames.gigpay.ui.theme.LocalGigColors

@Composable
fun OfferJudgeScreen(
    profile: DriverProfile,
    initialPayout: String = "11.50",
    initialTip: String = "2.50",
    initialDistance: String = "6.2",
    initialMinutes: String = "24",
    initialPlatform: GigPlatform = profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER_EATS,
    onOfferJudged: () -> Unit,
    onLogAcceptedOffer: (GigShift) -> Unit
) {
    val colors = LocalGigColors.current
    val cur = profile.currencyCode
    val unit = Countries.distanceUnitLabel(profile.useMiles)

    var platform by remember { mutableStateOf(initialPlatform) }
    var payoutStr by remember { mutableStateOf(initialPayout) }
    var tipStr by remember { mutableStateOf(initialTip) }
    var distStr by remember { mutableStateOf(initialDistance) }
    var minsStr by remember { mutableStateOf(initialMinutes) }

    val payout = payoutStr.replace(',', '.').toDoubleOrNull() ?: 0.0
    val tip = tipStr.replace(',', '.').toDoubleOrNull() ?: 0.0
    val dist = distStr.replace(',', '.').toDoubleOrNull() ?: 0.0
    val mins = minsStr.toIntOrNull() ?: 15

    val result = remember(payout, tip, dist, mins, platform, profile) {
        ProfitEngine.judgeOffer(payout, tip, dist, mins, platform, profile)
    }

    val verdictColor = when (result.verdict) {
        OfferVerdict.ACCEPT -> colors.mint
        OfferVerdict.BORDERLINE -> colors.amber
        OfferVerdict.DECLINE -> colors.coral
    }
    val verdictTitle = when (result.verdict) {
        OfferVerdict.ACCEPT -> stringResource(R.string.verdict_accept)
        OfferVerdict.BORDERLINE -> stringResource(R.string.verdict_borderline)
        OfferVerdict.DECLINE -> stringResource(R.string.verdict_decline)
    }
    val verdictIcon = when (result.verdict) {
        OfferVerdict.ACCEPT -> Icons.Rounded.CheckCircle
        OfferVerdict.BORDERLINE -> Icons.Rounded.Warning
        OfferVerdict.DECLINE -> Icons.Rounded.Cancel
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("WORTH IT? OFFER JUDGE", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text(stringResource(R.string.offer_judge_subtitle), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Instant Hero Verdict Banner
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(verdictColor.copy(alpha = 0.14f))
                    .border(2.dp, verdictColor, RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(verdictIcon, contentDescription = null, tint = verdictColor, modifier = Modifier.size(34.dp))
                        Column {
                            Text(verdictTitle, color = verdictColor, fontSize = 24.sp, fontWeight = FontWeight.Black)
                            val deltaSign = if (result.deltaVsTargetPerHour >= 0) "+" else ""
                            Text(
                                text = "$deltaSign${Countries.formatMoney(result.deltaVsTargetPerHour, cur)}/h vs ${Countries.formatMoney(result.targetHourly, cur)}/h target",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(verdictColor)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("${result.score}/100", color = colors.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile(stringResource(R.string.offer_real_net), Countries.formatMoney(result.netProfit, cur), verdictColor, Modifier.weight(1f))
                    StatTile(stringResource(R.string.offer_net_hr), "${Countries.formatMoney(result.netPerHour, cur)}/h", colors.cyan, Modifier.weight(1f))
                    StatTile("Net/$unit", Countries.formatMoney(result.netPerUnit, cur), colors.textPrimary, Modifier.weight(1f))
                }
            }
        }

        // Platform picker
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val list = (profile.selectedPlatforms + GigPlatform.entries).distinct()
                items(list) { p ->
                    PlatformPill(platform = p, selected = p == platform) { platform = p }
                }
            }
        }

        // Fast thumb-friendly inputs
        item {
            CockpitCard {
                Text(stringResource(R.string.offer_inputs_title), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = payoutStr,
                        onValueChange = { payoutStr = it },
                        label = { Text("Base Payout (${Countries.symbolFor(cur)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tipStr,
                        onValueChange = { tipStr = it },
                        label = { Text("Est. Tip (${Countries.symbolFor(cur)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = distStr,
                        onValueChange = { distStr = it },
                        label = { Text("Total Distance ($unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = { minsStr = it },
                        label = { Text("Est. Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Cost breakdown card
        item {
            CockpitCard {
                Text(stringResource(R.string.offer_cost_breakdown), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                CostRow("Gross Offer (Base + Tip)", Countries.formatMoney(result.gross, cur), colors.textPrimary)
                CostRow("Fuel / Energy Cost", "-" + Countries.formatMoney(result.fuelCost, cur), colors.coral)
                CostRow("Vehicle Wear & Tires", "-" + Countries.formatMoney(result.wearCost, cur), colors.coral)
                if (result.platformFee > 0.01) {
                    CostRow("Platform Commission (${platform.defaultCommissionPct.toInt()}%)", "-" + Countries.formatMoney(result.platformFee, cur), colors.coral)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.border)
                CostRow("True Net Profit", Countries.formatMoney(result.netProfit, cur), verdictColor)
            }
        }

        // One-tap Accept & Log
        item {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val distKm = if (profile.useMiles) dist / 0.621371 else dist
                    onOfferJudged()
                    onLogAcceptedOffer(
                        GigShift(
                            platform = platform,
                            startEpochMillis = now - mins * 60_000L,
                            endEpochMillis = now,
                            baseFare = payout,
                            tips = tip,
                            ordersCount = 1,
                            distanceKm = distKm,
                            platformFeePctOverride = platform.defaultCommissionPct,
                            notes = "Logged via Worth It? Judge"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = verdictColor, contentColor = colors.onAccent)
            ) {
                Icon(Icons.Rounded.AddTask, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_accept_and_log), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun CostRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    val colors = LocalGigColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = colors.textSecondary, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
