package com.frostcoregames.gigpay.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.ads.GigNativeAdCard
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import com.frostcoregames.gigpay.widget.GigWidgetProvider
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DetailHeader(title:String,onBack:()->Unit) {
    val c=LocalGigColors.current
    Row(Modifier.fillMaxWidth().background(c.background).padding(horizontal=6.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
        IconButton(onClick=onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack,stringResource(R.string.h_back),tint=c.cyan)
        }
        Text(title,color=c.textPrimary,fontSize=20.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
fun MoreScreen(onTool:(HomeTool)->Unit) {
    val c=LocalGigColors.current
    LazyColumn(Modifier.fillMaxSize().background(c.background),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.h_more),color=c.textPrimary,fontSize=24.sp,fontWeight=FontWeight.ExtraBold) }
        item { HomeToolGrid(onTool) }
        val links=listOf(
            Triple(HomeTool.OFFER,R.string.h_worth_it,Icons.Rounded.CheckCircle),
            Triple(HomeTool.MILEAGE,R.string.shifts_header,Icons.Rounded.ReceiptLong),
            Triple(HomeTool.SETTINGS,R.string.h_settings,Icons.Rounded.Settings)
        )
        links.forEach { (tool,label,icon) ->
            item {
                CockpitCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable{onTool(tool)}) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Icon(icon,null,tint=c.cyan)
                        Text(stringResource(label),color=c.textPrimary,modifier=Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=c.textSecondary)
                    }
                }
            }
        }
        item { GigNativeAdCard() }
    }
}

@Composable
private fun ValueLine(label:String,value:String,highlight:Boolean=false) {
    val c=LocalGigColors.current
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=c.textSecondary,modifier=Modifier.weight(1f),fontSize=14.sp)
        Text(value,color=if(highlight)c.cyan else c.textPrimary,fontWeight=FontWeight.Bold,fontSize=if(highlight)20.sp else 15.sp)
    }
}

@Composable
private fun NumberField(value:String,onChange:(String)->Unit,label:String,enabled:Boolean=true) {
    OutlinedTextField(
        value=value,onValueChange=onChange,label={Text(label)},singleLine=true,enabled=enabled,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
        modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)
    )
}

@Composable
private fun PrimaryAction(label:String,onClick:()->Unit) {
    val c=LocalGigColors.current
    Button(onClick=onClick,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),
        colors=ButtonDefaults.buttonColors(containerColor=c.cyan,contentColor=c.onAccent)) {
        Text(label,fontWeight=FontWeight.Bold)
    }
}

@Composable
fun ToolDetailScreen(
    tool:HomeTool,
    state:GigAppState,
    onUpdateProfile:(DriverProfile)->Unit,
    onExportCsv:()->Unit={},
    onExportPdf:()->Unit={},
    onShare:()->Unit={}
) {
    val c=LocalGigColors.current
    val p=state.profile
    val context=LocalContext.current
    val week=remember(state){HomeDashboard.week(state)}
    val all=remember(state){ProfitEngine.computePeriodSummary(state.shifts,state.expenses,p,TimeRange.ALL)}
    fun money(v:Double)=Countries.formatMoney(v,p.currencyCode)

    LazyColumn(
        Modifier.fillMaxSize().background(c.background),
        contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)
    ) {
        when(tool) {
            HomeTool.TAX -> item {
                var rate by remember(p.taxSetAsidePct){mutableStateOf(p.taxSetAsidePct.toString())}
                var error by remember{mutableStateOf(false)}
                val rule=Countries.ruleFor(p.countryCode)
                val weekTax=week.net.coerceAtLeast(0.0)*p.taxSetAsidePct.coerceIn(0.0,60.0)/100.0
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    CockpitCard(accentColor=c.amber) {
                        Text(Countries.displayName(p.countryCode),color=c.textPrimary,fontWeight=FontWeight.Bold)
                        Text(rule.taxSystemLabel,color=c.textSecondary,fontSize=12.sp)
                        Spacer(Modifier.height(8.dp))
                        ValueLine(stringResource(R.string.h_this_week),money(weekTax),true)
                        ValueLine(stringResource(R.string.h_all_time),money(all.taxSetAside),true)
                        ValueLine(stringResource(R.string.h_take_home),money(all.takeHomeAfterTax))
                        ValueLine(stringResource(R.string.h_deduction),money(all.deductibleMileageValue))
                    }
                    CockpitCard {
                        NumberField(rate,{rate=it;error=false},stringResource(R.string.h_tax_rate))
                        if(error)Text(stringResource(R.string.h_invalid),color=c.coral)
                        Spacer(Modifier.height(8.dp))
                        PrimaryAction(stringResource(R.string.h_save)) {
                            val v=HomeDashboard.number(rate)
                            if(v==null||v<0||v>60)error=true else onUpdateProfile(p.copy(taxSetAsidePct=v))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.h_tax_note),color=c.textSecondary,fontSize=12.sp)
                    }
                }
            }
            HomeTool.GOALS -> {
                item {
                    val g=ProfitEngine.computeGoalProgress(state.shifts,state.expenses,p)
                    var daily by remember(p.dailyProfitGoal){mutableStateOf(p.dailyProfitGoal.toString())}
                    var weekly by remember(p.weeklyProfitGoal){mutableStateOf(p.weeklyProfitGoal.toString())}
                    var hourly by remember(p.targetHourlyNet){mutableStateOf(p.targetHourlyNet.toString())}
                    var error by remember{mutableStateOf(false)}
                    CockpitCard(accentColor=c.amber) {
                        Text(stringResource(R.string.h_streak,g.streakDays),color=c.amber,fontWeight=FontWeight.Bold)
                        ValueLine(stringResource(R.string.h_daily_goal),money(g.todayNet)+" / "+money(g.dailyGoal))
                        LinearProgressIndicator(progress={g.dailyProgress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=c.cyan)
                        ValueLine(stringResource(R.string.h_weekly_goal),money(g.weekNet)+" / "+money(g.weeklyGoal))
                        LinearProgressIndicator(progress={g.weeklyProgress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=c.amber)
                        Spacer(Modifier.height(8.dp))
                        NumberField(daily,{daily=it;error=false},stringResource(R.string.h_daily_goal))
                        NumberField(weekly,{weekly=it;error=false},stringResource(R.string.h_weekly_goal))
                        NumberField(hourly,{hourly=it;error=false},stringResource(R.string.h_target_hour))
                        if(error)Text(stringResource(R.string.h_invalid),color=c.coral)
                        Spacer(Modifier.height(8.dp))
                        PrimaryAction(stringResource(R.string.h_save)) {
                            val a=HomeDashboard.number(daily);val b=HomeDashboard.number(weekly);val d=HomeDashboard.number(hourly)
                            if(a==null||b==null||d==null||a<=0||b<=0||d<=0)error=true
                            else onUpdateProfile(p.copy(dailyProfitGoal=a,weeklyProfitGoal=b,targetHourlyNet=d))
                        }
                    }
                }
                item {
                    CockpitCard {
                        Text(stringResource(R.string.badges_title),color=c.textPrimary,fontWeight=FontWeight.Bold)
                        GigAchievementEngine.evaluate(state).forEach { b ->
                            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Icon(if(b.unlocked)Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,null,tint=if(b.unlocked)c.amber else c.textSecondary)
                                Column(Modifier.weight(1f)) {
                                    Text(b.title,color=c.textPrimary,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                                    Text(b.description,color=c.textSecondary,fontSize=12.sp)
                                }
                                Text(b.progressText,color=c.cyan,fontSize=12.sp)
                            }
                        }
                    }
                }
            }
            HomeTool.REPORTS -> item {
                CockpitCard(accentColor=c.cyan) {
                    ValueLine(stringResource(R.string.h_shifts),all.shiftCount.toString())
                    ValueLine(stringResource(R.string.h_net_profit),money(all.netProfit),true)
                    ValueLine(stringResource(R.string.h_distance),Countries.formatDistance(all.distanceKm,p.useMiles))
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        PrimaryAction(stringResource(if(System.currentTimeMillis()<state.pdfUnlockUntilMs)R.string.h_pdf else R.string.h_pdf_ad),onExportPdf)
                        OutlinedButton(onClick=onExportCsv,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.h_csv))}
                        OutlinedButton(onClick=onShare,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.h_share_week))}
                    }
                }
            }
            HomeTool.WIDGET -> item {
                val g=ProfitEngine.computeGoalProgress(state.shifts,state.expenses,p)
                CockpitCard(accentColor=c.cyan) {
                    Text("GigPay Pro",color=c.cyan,fontWeight=FontWeight.Bold)
                    Text(money(g.todayNet),color=c.textPrimary,fontSize=32.sp,fontWeight=FontWeight.Black)
                    Text(stringResource(R.string.range_today),color=c.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.h_widget_desc),color=c.textPrimary)
                    Spacer(Modifier.height(12.dp))
                    val mgr=remember(context){AppWidgetManager.getInstance(context)}
                    if(mgr.isRequestPinAppWidgetSupported) {
                        PrimaryAction(stringResource(R.string.h_add_widget)) {
                            GigWidgetProvider.updateAll(context)
                            runCatching { mgr.requestPinAppWidget(ComponentName(context,GigWidgetProvider::class.java),null,null) }
                                .onFailure {
                                    android.widget.Toast.makeText(context,context.getString(R.string.h_widget_manual),android.widget.Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.h_widget_manual),color=c.textSecondary,fontSize=12.sp)
                }
            }
            HomeTool.BIKE, HomeTool.SCOOTER -> item {
                VehicleProfileCard(if(tool==HomeTool.BIKE)VehicleType.EBIKE_BIKE else VehicleType.SCOOTER_MOTO,p,onUpdateProfile)
            }
            else -> Unit
        }
        item { GigNativeAdCard() }
    }
}

@Composable
private fun VehicleProfileCard(type:VehicleType,p:DriverProfile,onUpdate:(DriverProfile)->Unit) {
    val c=LocalGigColors.current
    val context=LocalContext.current
    val prefs=remember(context){context.getSharedPreferences("gigpay_vehicle_profiles",android.content.Context.MODE_PRIVATE)}
    val initial=remember(type,p) {
        if(p.vehicleType==type)p else {
            val base=HomeDashboard.vehiclePreset(p,type)
            runCatching {
                val raw=prefs.getString(type.name,null)
                if(raw==null)base else {
                    val o=JSONObject(raw)
                    base.copy(
                        fuelType=FuelType.fromName(o.getString("fuel")),
                        consumptionPer100=o.getDouble("consumption"),
                        fuelPricePerUnit=o.getDouble("price"),
                        wearPerKm=o.getDouble("wear"),
                        dailyFixedCost=o.getDouble("fixed")
                    )
                }
            }.getOrDefault(base)
        }
    }
    var fuel by remember(initial){mutableStateOf(initial.fuelType)}
    var consumption by remember(initial){mutableStateOf(initial.consumptionPer100.toString())}
    var price by remember(initial){mutableStateOf(initial.fuelPricePerUnit.toString())}
    var wear by remember(initial){mutableStateOf(initial.wearPerKm.toString())}
    var fixed by remember(initial){mutableStateOf(initial.dailyFixedCost.toString())}
    var error by remember{mutableStateOf(false)}

    val fuels=if(type==VehicleType.EBIKE_BIKE)listOf(FuelType.HUMAN,FuelType.ELECTRIC) else FuelType.entries.filter{it!=FuelType.HUMAN}
    CockpitCard(accentColor=c.cyan) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Icon(if(type==VehicleType.EBIKE_BIKE)Icons.Rounded.PedalBike else Icons.Rounded.TwoWheeler,null,tint=c.cyan,modifier=Modifier.size(48.dp))
            Column {
                Text(stringResource(if(type==VehicleType.EBIKE_BIKE)R.string.h_bike_profile else R.string.h_scooter_profile),color=c.textPrimary,fontSize=20.sp,fontWeight=FontWeight.Bold)
                if(p.vehicleType==type)Text(stringResource(R.string.h_active_profile),color=c.cyan,fontSize=12.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.h_profile_note),color=c.textSecondary,fontSize=12.sp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.h_energy),color=c.textPrimary)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            fuels.forEach { f ->
                FilterChip(selected=fuel==f,onClick={
                    if(fuel!=f) {
                        fuel=f
                        price=f.defaultPricePerUnit.toString()
                        consumption=when(f) {
                            FuelType.HUMAN->"0.0"
                            FuelType.ELECTRIC->if(type==VehicleType.EBIKE_BIKE)"1.0" else "3.0"
                            else->type.defaultConsumptionPer100.toString()
                        }
                    }
                },label={Text(stringResource(when(f) {
                    FuelType.HUMAN->R.string.h_human
                    FuelType.ELECTRIC->R.string.h_electric
                    FuelType.PETROL->R.string.h_petrol
                    FuelType.DIESEL->R.string.h_diesel
                    FuelType.HYBRID->R.string.h_hybrid
                    FuelType.LPG->R.string.h_lpg
                }))})
            }
        }
        NumberField(consumption,{consumption=it;error=false},stringResource(R.string.h_consumption),fuel!=FuelType.HUMAN)
        NumberField(price,{price=it;error=false},stringResource(R.string.h_fuel_price)+" ("+Countries.symbolFor(p.currencyCode)+")",fuel!=FuelType.HUMAN)
        NumberField(wear,{wear=it;error=false},stringResource(R.string.h_wear))
        NumberField(fixed,{fixed=it;error=false},stringResource(R.string.h_fixed))
        if(error)Text(stringResource(R.string.h_invalid),color=c.coral)
        Spacer(Modifier.height(8.dp))
        PrimaryAction(stringResource(R.string.h_use_profile)) {
            val a=if(fuel==FuelType.HUMAN)0.0 else HomeDashboard.number(consumption)
            val b=if(fuel==FuelType.HUMAN)0.0 else HomeDashboard.number(price)
            val d=HomeDashboard.number(wear);val e=HomeDashboard.number(fixed)
            if(a==null||b==null||d==null||e==null||listOf(a,b,d,e).any{it<0})error=true
            else {
                fun store(profile:DriverProfile) {
                    if(profile.vehicleType==VehicleType.EBIKE_BIKE||profile.vehicleType==VehicleType.SCOOTER_MOTO) {
                        val o=JSONObject().put("fuel",profile.fuelType.name).put("consumption",profile.consumptionPer100)
                            .put("price",profile.fuelPricePerUnit).put("wear",profile.wearPerKm).put("fixed",profile.dailyFixedCost)
                        prefs.edit().putString(profile.vehicleType.name,o.toString()).apply()
                    }
                }
                store(p)
                val next=p.copy(vehicleType=type,fuelType=fuel,consumptionPer100=a,fuelPricePerUnit=b,wearPerKm=d,dailyFixedCost=e)
                store(next)
                onUpdate(next)
            }
        }
    }
}

@Composable
fun ExtraInsightsCard(state:GigAppState,unlocked:Boolean,onRewarded:()->Unit,onRewardedInterstitial:()->Unit) {
    val c=LocalGigColors.current
    CockpitCard(accentColor=c.amber) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Icon(if(unlocked)Icons.Rounded.Insights else Icons.Rounded.Lock,null,tint=c.amber)
            Text(stringResource(R.string.h_extra),color=c.textPrimary,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        if(unlocked) {
            val p=state.profile
            val s=ProfitEngine.computePeriodSummary(state.shifts,state.expenses,p,TimeRange.ALL)
            ValueLine(stringResource(R.string.h_per_order),Countries.formatMoney(if(s.ordersCount>0)s.netProfit/s.ordersCount else 0.0,p.currencyCode))
            ValueLine(stringResource(R.string.h_per_distance),Countries.formatMoney(s.netPerUnit,p.currencyCode)+"/"+Countries.distanceUnitLabel(p.useMiles))
            ValueLine(stringResource(R.string.h_tip_share),String.format(java.util.Locale.US,"%.1f%%",if(s.gross>0)s.tips/s.gross*100 else 0.0))
            val best=state.shifts.groupBy{Instant.ofEpochMilli(it.startEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate()}
                .mapValues{(_,list)->list.sumOf{ProfitEngine.calculateShiftProfit(it,p).netProfit}}.maxByOrNull{it.value}
            if(best!=null)ValueLine(stringResource(R.string.h_best_day),best.key.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))+" · "+Countries.formatMoney(best.value,p.currencyCode))
        } else {
            PrimaryAction(stringResource(R.string.h_unlock_extra),onRewarded)
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick=onRewardedInterstitial,modifier=Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.h_bonus))
            }
        }
    }
}
