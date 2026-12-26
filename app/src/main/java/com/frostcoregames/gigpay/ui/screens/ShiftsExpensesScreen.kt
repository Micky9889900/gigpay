package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import com.frostcoregames.gigpay.ui.components.PlatformPill
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ShiftsExpensesScreen(
    state: GigAppState,
    onAddShift: () -> Unit,
    onAddExpense: () -> Unit,
    onDeleteShift: (String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    val colors = LocalGigColors.current
    val profile = state.profile
    val cur = profile.currencyCode
    var showExpenses by remember { mutableStateOf(false) }

    val summary30 = remember(state.shifts, state.expenses, profile) {
        ProfitEngine.computePeriodSummary(state.shifts, state.expenses, profile, TimeRange.MONTH_30D)
    }
    val rule = Countries.ruleFor(profile.countryCode)
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d • HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ZERO-GPS LEDGER", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                    Text(stringResource(R.string.shifts_header), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onExportCsv, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onExportPdf,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.cyan, contentColor = colors.onAccent)
                    ) {
                        Text("PDF", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Tax & Odometer summary card
        item {
            CockpitCard(accentColor = colors.cyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(rule.taxSystemLabel, color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "30d Tax Reserve: ${Countries.formatMoney(summary30.taxSetAside, cur)}",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Odometer: ${Countries.formatDistance(summary30.distanceKm, profile.useMiles)} • Deductible est: ${Countries.formatMoney(summary30.deductibleMileageValue, cur)}",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Toggle Shifts vs Expenses + Add buttons
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val shiftSel = !showExpenses
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (shiftSel) colors.cyan.copy(alpha = 0.18f) else colors.surface)
                        .border(1.dp, if (shiftSel) colors.cyan else colors.border, RoundedCornerShape(12.dp))
                        .clickable { showExpenses = false }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Shifts (${state.shifts.size})", color = if (shiftSel) colors.cyan else colors.textSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (showExpenses) colors.coral.copy(alpha = 0.18f) else colors.surface)
                        .border(1.dp, if (showExpenses) colors.coral else colors.border, RoundedCornerShape(12.dp))
                        .clickable { showExpenses = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Expenses (${state.expenses.size})", color = if (showExpenses) colors.coral else colors.textSecondary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onAddShift,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.mint, contentColor = colors.onAccent)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_log_shift), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onAddExpense,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_expense), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (!showExpenses) {
            items(state.shifts.sortedByDescending { it.startEpochMillis }, key = { it.id }) { shift ->
                val b = ProfitEngine.calculateShiftProfit(shift, profile)
                val dateText = Instant.ofEpochMilli(shift.startEpochMillis).atZone(ZoneId.systemDefault()).format(dateFmt)
                CockpitCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformPill(platform = shift.platform, selected = true)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(dateText, color = colors.textSecondary, fontSize = 11.sp)
                            IconButton(onClick = { onDeleteShift(shift.id) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("True Net Profit", color = colors.textSecondary, fontSize = 11.sp)
                            Text(
                                text = Countries.formatMoney(b.netProfit, cur),
                                color = if (b.netProfit >= 0) colors.mint else colors.coral,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${Countries.formatMoney(b.netPerHour, cur)}/h  •  ${String.format(Locale.US, "%.1f", shift.durationHours)}h",
                                color = colors.cyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${Countries.formatDistance(shift.effectiveDistanceKm, profile.useMiles)}  •  Tips ${Countries.formatMoney(shift.tips, cur)}  •  ${shift.ordersCount} orders",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (shift.odometerStart != null && shift.odometerEnd != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Odometer: ${shift.odometerStart.toInt()} → ${shift.odometerEnd.toInt()} (0% GPS drain)",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        } else {
            items(state.expenses.sortedByDescending { it.epochMillis }, key = { it.id }) { exp ->
                val dateText = Instant.ofEpochMilli(exp.epochMillis).atZone(ZoneId.systemDefault()).format(dateFmt)
                CockpitCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(exp.category.name, color = colors.coral, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            Text(dateText, color = colors.textSecondary, fontSize = 11.sp)
                            if (exp.note.isNotBlank()) {
                                Text(exp.note, color = colors.textPrimary, fontSize = 12.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("-" + Countries.formatMoney(exp.amount, cur), color = colors.coral, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            IconButton(onClick = { onDeleteExpense(exp.id) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
