package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.frostcoregames.gigpay.AppLanguages
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.theme.LocalGigColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: DriverProfile,
    onUpdateProfile: (DriverProfile) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenPrivacyOptions: () -> Unit
) {
    val colors = LocalGigColors.current
    var targetHourly by remember(profile.targetHourlyNet) { mutableStateOf(profile.targetHourlyNet.toString()) }
    var dailyGoal by remember(profile.dailyProfitGoal) { mutableStateOf(profile.dailyProfitGoal.toString()) }
    var weeklyGoal by remember(profile.weeklyProfitGoal) { mutableStateOf(profile.weeklyProfitGoal.toString()) }
    var taxPct by remember(profile.taxSetAsidePct) { mutableStateOf(profile.taxSetAsidePct.toString()) }
    var fuelPrice by remember(profile.fuelPricePerUnit) { mutableStateOf(profile.fuelPricePerUnit.toString()) }
    var consumption by remember(profile.consumptionPer100) { mutableStateOf(profile.consumptionPer100.toString()) }
    var wearPerKm by remember(profile.wearPerKm) { mutableStateOf(profile.wearPerKm.toString()) }
    var dailyFixed by remember(profile.dailyFixedCost) { mutableStateOf(profile.dailyFixedCost.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("DRIVER PROFILE", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text(stringResource(R.string.settings_header), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Profit Targets & Tax Reserve
        item {
            CockpitCard(accentColor = colors.cyan) {
                Text(stringResource(R.string.settings_targets_tax), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetHourly,
                        onValueChange = { targetHourly = it },
                        label = { Text("Target Net/hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taxPct,
                        onValueChange = { taxPct = it },
                        label = { Text("Tax Reserve %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyGoal,
                        onValueChange = { dailyGoal = it },
                        label = { Text("Daily Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weeklyGoal,
                        onValueChange = { weeklyGoal = it },
                        label = { Text("Weekly Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Vehicle Cost Model
        item {
            CockpitCard {
                Text(stringResource(R.string.settings_vehicle_costs), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = consumption,
                        onValueChange = { consumption = it },
                        label = { Text("L or kWh/100km") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fuelPrice,
                        onValueChange = { fuelPrice = it },
                        label = { Text("Fuel Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wearPerKm,
                        onValueChange = { wearPerKm = it },
                        label = { Text("Wear/km") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyFixed,
                        onValueChange = { dailyFixed = it },
                        label = { Text("Daily Ins./Fixed") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onUpdateProfile(
                            profile.copy(
                                targetHourlyNet = targetHourly.toDoubleOrNull() ?: profile.targetHourlyNet,
                                dailyProfitGoal = dailyGoal.toDoubleOrNull() ?: profile.dailyProfitGoal,
                                weeklyProfitGoal = weeklyGoal.toDoubleOrNull() ?: profile.weeklyProfitGoal,
                                taxSetAsidePct = taxPct.toDoubleOrNull() ?: profile.taxSetAsidePct,
                                consumptionPer100 = consumption.toDoubleOrNull() ?: profile.consumptionPer100,
                                fuelPricePerUnit = fuelPrice.toDoubleOrNull() ?: profile.fuelPricePerUnit,
                                wearPerKm = wearPerKm.toDoubleOrNull() ?: profile.wearPerKm,
                                dailyFixedCost = dailyFixed.toDoubleOrNull() ?: profile.dailyFixedCost
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cyan, contentColor = colors.onAccent)
                ) {
                    Text(stringResource(R.string.btn_save_changes), fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Notifications
        item {
            CockpitCard {
                Text(stringResource(R.string.settings_notifications), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                ToggleRow("End-of-shift log reminder (21:00)", profile.dailyReminderEnabled) {
                    onUpdateProfile(profile.copy(dailyReminderEnabled = it))
                }
                ToggleRow("Goal reached celebration alert", profile.goalReachedAlertEnabled) {
                    onUpdateProfile(profile.copy(goalReachedAlertEnabled = it))
                }
                ToggleRow("Hustle streak protection (20:30)", profile.streakReminderEnabled) {
                    onUpdateProfile(profile.copy(streakReminderEnabled = it))
                }
                ToggleRow("Sunday weekly profit summary", profile.weeklySummaryEnabled) {
                    onUpdateProfile(profile.copy(weeklySummaryEnabled = it))
                }
            }
        }

        // Language & Theme
        item {
            CockpitCard {
                Text(stringResource(R.string.setup_choose_language), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguages.ALL.forEach { (tag, label) ->
                        val active = AppLanguages.currentLanguage(profile.languageTag) == tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.cyan.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.cyan else colors.border, RoundedCornerShape(10.dp))
                                .clickable { onLanguageChange(tag) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { pref ->
                        val active = pref == profile.themePreference
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.mint.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.mint else colors.border, RoundedCornerShape(10.dp))
                                .clickable { onUpdateProfile(profile.copy(themePreference = pref)) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pref.name, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenPrivacyOptions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.settings_privacy_ads))
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalGigColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
