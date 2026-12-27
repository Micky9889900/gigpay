package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.frostcoregames.gigpay.AppLanguages
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.components.PlatformPill
import com.frostcoregames.gigpay.ui.theme.LocalGigColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupWizardScreen(
    initialProfile: DriverProfile,
    onLanguageSelected: (String) -> Unit,
    onFinish: (DriverProfile) -> Unit
) {
    val colors = LocalGigColors.current
    var step by remember { mutableIntStateOf(0) }
    var age18 by remember { mutableStateOf(initialProfile.ageConfirmed18) }
    var lang by remember { mutableStateOf(initialProfile.languageTag.ifBlank { "en" }) }
    var countryCode by remember { mutableStateOf(initialProfile.countryCode) }
    var selectedPlatforms by remember { mutableStateOf(initialProfile.selectedPlatforms.toSet()) }
    var vehicle by remember { mutableStateOf(initialProfile.vehicleType) }
    var fuel by remember { mutableStateOf(initialProfile.fuelType) }
    var consumption by remember { mutableStateOf(initialProfile.consumptionPer100.toString()) }
    var fuelPrice by remember { mutableStateOf(initialProfile.fuelPricePerUnit.toString()) }
    var wearPerKm by remember { mutableStateOf(initialProfile.wearPerKm.toString()) }
    var targetHourly by remember { mutableStateOf(initialProfile.targetHourlyNet.toString()) }
    var dailyGoal by remember { mutableStateOf(initialProfile.dailyProfitGoal.toString()) }

    val countryRule = Countries.ruleFor(countryCode)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GIGPAY PRO",
                    color = colors.cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = when (step) {
                        0 -> stringResource(R.string.setup_step1_title)
                        1 -> stringResource(R.string.setup_step2_title)
                        else -> stringResource(R.string.setup_step3_title)
                    },
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "${step + 1}/3",
                color = colors.cyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
            color = colors.cyan,
            trackColor = colors.border
        )
        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step == 0) {
                item {
                    CockpitCard(accentColor = colors.cyan) {
                        Text(stringResource(R.string.setup_choose_language), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguages.ALL.forEach { (tag, label) ->
                                val active = lang == tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.cyan.copy(alpha = 0.2f) else colors.surfaceElevated)
                                        .border(1.dp, if (active) colors.cyan else colors.border, RoundedCornerShape(10.dp))
                                        .clickable {
                                            lang = tag
                                            onLanguageSelected(tag)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                item {
                    CockpitCard(accentColor = if (age18) colors.mint else colors.amber) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = age18,
                                onCheckedChange = { age18 = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.mint)
                            )
                            Column {
                                Text(stringResource(R.string.setup_age_gate_title), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.setup_age_gate_desc), color = colors.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else if (step == 1) {
                item {
                    CockpitCard(accentColor = colors.cyan) {
                        Text(stringResource(R.string.setup_country_tax), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${countryRule.taxSystemLabel} • ${countryRule.defaultTaxPct.toInt()}% tax reserve",
                            color = colors.mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Countries.RULES.forEach { rule ->
                                val active = rule.code == countryCode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.cyan.copy(alpha = 0.2f) else colors.surfaceElevated)
                                        .border(1.dp, if (active) colors.cyan else colors.border, RoundedCornerShape(10.dp))
                                        .clickable {
                                            countryCode = rule.code
                                            selectedPlatforms = rule.popularPlatforms.toSet()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "${rule.code} (${rule.currencySymbol})",
                                        color = colors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    CockpitCard {
                        Text(stringResource(R.string.setup_platforms_title), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.setup_platforms_desc), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GigPlatform.entries.forEach { p ->
                                val isSel = p in selectedPlatforms
                                PlatformPill(platform = p, selected = isSel) {
                                    selectedPlatforms = if (isSel && selectedPlatforms.size > 1) {
                                        selectedPlatforms - p
                                    } else {
                                        selectedPlatforms + p
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    CockpitCard(accentColor = colors.cyan) {
                        Text(stringResource(R.string.setup_vehicle_title), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(VehicleType.EBIKE_BIKE, VehicleType.SCOOTER_MOTO, VehicleType.CAR, VehicleType.VAN).forEach { v ->
                                val active = v == vehicle
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) colors.cyan.copy(alpha = 0.2f) else colors.surfaceElevated)
                                        .border(1.dp, if (active) colors.cyan else colors.border, RoundedCornerShape(12.dp))
                                        .clickable {
                                            vehicle = v
                                            consumption = v.defaultConsumptionPer100.toString()
                                            wearPerKm = v.defaultWearPerKm.toString()
                                            fuel = if (v == VehicleType.EBIKE_BIKE) FuelType.HUMAN else FuelType.PETROL
                                            fuelPrice = fuel.defaultPricePerUnit.toString()
                                            if (v == VehicleType.EBIKE_BIKE) consumption = "0.0"
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val icon = when (v) {
                                        VehicleType.CAR -> Icons.Rounded.DirectionsCar
                                        VehicleType.SCOOTER_MOTO -> Icons.Rounded.TwoWheeler
                                        VehicleType.EBIKE_BIKE -> Icons.Rounded.PedalBike
                                        VehicleType.VAN -> Icons.Rounded.LocalShipping
                                    }
                                    Icon(icon, contentDescription = null, tint = if (active) colors.cyan else colors.textSecondary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = when (v) {
                                            VehicleType.CAR -> stringResource(R.string.h_car)
                                            VehicleType.SCOOTER_MOTO -> stringResource(R.string.h_scooter)
                                            VehicleType.EBIKE_BIKE -> stringResource(R.string.h_bike)
                                            VehicleType.VAN -> stringResource(R.string.h_van)
                                        },
                                        color = colors.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.setup_fuel_type), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FuelType.entries.forEach { f ->
                                val active = f == fuel
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.mint.copy(alpha = 0.2f) else colors.surfaceElevated)
                                        .border(1.dp, if (active) colors.mint else colors.border, RoundedCornerShape(10.dp))
                                        .clickable {
                                            fuel = f
                                            fuelPrice = f.defaultPricePerUnit.toString()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(f.name, color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item {
                    CockpitCard {
                        Text(stringResource(R.string.setup_costs_targets), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = consumption,
                                onValueChange = { consumption = it },
                                label = { Text("L or kWh /100km", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fuelPrice,
                                onValueChange = { fuelPrice = it },
                                label = { Text("Fuel Price (${countryRule.currencySymbol})", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetHourly,
                                onValueChange = { targetHourly = it },
                                label = { Text("Target Net/hr (${countryRule.currencySymbol})", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dailyGoal,
                                onValueChange = { dailyGoal = it },
                                label = { Text("Daily Goal (${countryRule.currencySymbol})", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.btn_back))
                }
            }
            Button(
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        val rule = Countries.ruleFor(countryCode)
                        val dGoal = dailyGoal.toDoubleOrNull() ?: 100.0
                        onFinish(
                            initialProfile.copy(
                                setupDone = true,
                                ageConfirmed18 = true,
                                languageTag = lang,
                                countryCode = rule.code,
                                region = rule.region,
                                currencyCode = rule.currencyCode,
                                useMiles = rule.useMiles,
                                vehicleType = vehicle,
                                fuelType = fuel,
                                consumptionPer100 = consumption.toDoubleOrNull() ?: vehicle.defaultConsumptionPer100,
                                fuelPricePerUnit = fuelPrice.toDoubleOrNull() ?: fuel.defaultPricePerUnit,
                                wearPerKm = wearPerKm.toDoubleOrNull() ?: vehicle.defaultWearPerKm,
                                dailyFixedCost = vehicle.defaultDailyFixedCost,
                                targetHourlyNet = targetHourly.toDoubleOrNull() ?: 16.0,
                                dailyProfitGoal = dGoal,
                                weeklyProfitGoal = dGoal * 6.0,
                                taxSetAsidePct = rule.defaultTaxPct,
                                selectedPlatforms = selectedPlatforms.toList()
                            )
                        )
                    }
                },
                enabled = step > 0 || age18,
                modifier = Modifier.weight(2f).height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cyan, contentColor = colors.onAccent)
            ) {
                Text(
                    text = if (step < 2) stringResource(R.string.btn_continue) else stringResource(R.string.btn_launch_cockpit),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
