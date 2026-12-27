package com.frostcoregames.gigpay.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.frostcoregames.gigpay.AppLanguages
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.ads.GigNativeAdCard
import com.frostcoregames.gigpay.domain.*
import com.frostcoregames.gigpay.ui.components.CockpitCard
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import java.time.DayOfWeek
import java.time.format.TextStyle as DayTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HomeTool {
    MILEAGE, TAX, GOALS, REPORTS, VOICE, WIDGET, SCOOTER, BIKE,
    SETTINGS, STATS, HEATMAP, OFFER
}

@Composable
fun CockpitScreen(
    state: GigAppState,
    onStartOrStopShift: () -> Unit,
    onOpenLogShift: () -> Unit,
    onOpenLogExpense: () -> Unit,
    onOpenOfferJudge: () -> Unit,
    onOpenShareCard: () -> Unit,
    onVoiceQuickLog: () -> Unit,
    nowMs: Long = System.currentTimeMillis(),
    onTool: (HomeTool) -> Unit = {},
    onLanguageChange: (String) -> Unit = {},
    onOfferJudged: () -> Unit = {},
    initialOffer: List<String> = listOf("", "", "")
) {
    val c = LocalGigColors.current
    val profile = state.profile
    val cur = profile.currencyCode
    val week = remember(state, nowMs) { HomeDashboard.week(state, nowMs) }
    val goal = remember(state, nowMs) { ProfitEngine.computeGoalProgress(state.shifts, state.expenses, profile, nowMs) }
    val heat = remember(state.shifts, profile) { ProfitEngine.computeBestHoursHeatmap(state.shifts, profile) }

    Box(Modifier.fillMaxSize().background(c.background)) {
        Canvas(Modifier.fillMaxWidth().height(650.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(
                Brush.radialGradient(listOf(c.cyan.copy(alpha = if (c.isDark) .20f else .08f), Color.Transparent),
                    center = Offset(w * .25f, h * .25f), radius = w * .65f),
                radius = w * .65f, center = Offset(w * .25f, h * .25f)
            )
            val wave = Path().apply {
                moveTo(-w * .1f, h * .22f)
                cubicTo(w * .02f, h * .34f, w * .12f, h * .40f, w * .35f, h * .43f)
                cubicTo(w * .65f, h * .46f, w * .85f, h * .43f, w * 1.1f, h * .36f)
            }
            drawPath(wave, Brush.horizontalGradient(listOf(c.cyan.copy(alpha=.15f), c.cyan.copy(alpha=.18f), c.amber.copy(alpha=.16f))), style=Stroke(18.dp.toPx()))
            drawPath(wave, Brush.horizontalGradient(listOf(c.cyan.copy(alpha=.8f), c.mint.copy(alpha=.7f), c.amber.copy(alpha=.85f))), style=Stroke(2.dp.toPx()))
            val top = Path().apply {
                moveTo(w*.48f, h*.10f)
                quadraticTo(w*.62f, h*.02f, w*.73f, -h*.02f)
                lineTo(w*.58f, h*.07f)
            }
            drawPath(top, c.cyan.copy(alpha=.55f), style=Stroke(2.dp.toPx()))
            val left = Path().apply {
                moveTo(-w*.03f,h*.18f)
                cubicTo(-w*.02f,h*.34f,w*.08f,h*.40f,w*.22f,h*.44f)
                lineTo(-w*.03f,h*.40f)
                close()
            }
            drawPath(left, Brush.verticalGradient(listOf(c.cyan.copy(alpha=.65f), c.cyan.copy(alpha=.08f))))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("home_list"),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item { HomeTopBar(profile, onLanguageChange) { onTool(HomeTool.SETTINGS) } }
            item {
                Row(
                    Modifier.fillMaxWidth().height(184.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoxWithConstraints(Modifier.weight(1.18f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val diameter = minOf(maxWidth, maxHeight)
                        Canvas(Modifier.size(diameter)) {
                            val stroke = size.minDimension * .115f
                            val inset = stroke / 2 + 5.dp.toPx()
                            val arcSize = Size(size.width - inset*2, size.height-inset*2)
                            val tl = Offset(inset, inset)
                            drawArc(c.border.copy(alpha=.65f), 125f, 300f, false, tl, arcSize, style=Stroke(stroke, cap=StrokeCap.Round))
                            val sweep = 300f * week.progress.coerceIn(0f,1f)
                            if (sweep > 0f) {
                                val brush = Brush.linearGradient(
                                    0f to c.cyan, .40f to c.mint, .62f to Color(0xFFFFD600), 1f to c.amber,
                                    start=Offset(size.width*.1f,size.height*.7f), end=Offset(size.width*.72f,size.height*.12f)
                                )
                                drawArc(brush,125f,sweep,false,tl,arcSize,alpha=.18f,style=Stroke(stroke+10.dp.toPx(),cap=StrokeCap.Round))
                                drawArc(brush,125f,sweep,false,tl,arcSize,style=Stroke(stroke,cap=StrokeCap.Round))
                            }
                        }
                        Column(Modifier.width(diameter*.76f), horizontalAlignment=Alignment.CenterHorizontally) {
                            val money = Countries.formatMoney(week.net,cur)
                            Text(money,color=c.textPrimary,fontSize=when {
                                money.length <= 7 -> 28.sp
                                money.length <= 9 -> 23.sp
                                else -> 17.sp
                            },fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text(stringResource(R.string.h_net_profit),color=c.textPrimary,fontSize=13.sp,textAlign=TextAlign.Center,lineHeight=15.sp)
                            Text(stringResource(R.string.h_this_week),color=c.textPrimary,fontSize=13.sp,textAlign=TextAlign.Center,lineHeight=15.sp)
                        }
                        Box(Modifier.size(diameter)) {
                            ProfitBars(Modifier.align(Alignment.BottomEnd).padding(end=diameter*.10f,bottom=2.dp).size(diameter*.23f),c.cyan)
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        val dist = if(profile.useMiles) week.distanceKm*.621371 else week.distanceKm
                        val distText = if(abs(dist-dist.roundToInt())<.05) dist.roundToInt().toString() else String.format(Locale.US,"%.1f",dist)
                        val mins=(week.hours*60).roundToInt()
                        HomeStat(Icons.Rounded.LocationOn,c.cyan,"$distText ${Countries.distanceUnitLabel(profile.useMiles)}",stringResource(R.string.h_distance),Modifier.weight(1f)) { onTool(HomeTool.MILEAGE) }
                        HomeStat(Icons.Rounded.Schedule,c.amber,"${mins/60}h ${mins%60}m",stringResource(R.string.h_drive_time),Modifier.weight(1f)) { onTool(HomeTool.MILEAGE) }
                        HomeStat(Icons.AutoMirrored.Rounded.TrendingUp,c.cyan,"${Countries.formatMoney(week.netPerHour,cur)}/h",stringResource(R.string.h_net_hour),Modifier.weight(1f)) { onTool(HomeTool.STATS) }
                    }
                }
            }
            item { HomeOfferCard(profile,initialOffer,onOfferJudged,onOpenOfferJudge) }
            item {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    ProfitSplitCard(week.platforms,Modifier.weight(1.65f).fillMaxHeight()) { onTool(HomeTool.STATS) }
                    MiniHeatCard(heat,Modifier.weight(1f).fillMaxHeight()) { onTool(HomeTool.HEATMAP) }
                }
            }
            item { HomeToolGrid { tool -> if(tool==HomeTool.VOICE) onVoiceQuickLog() else onTool(tool) } }
            item { StreakBanner(goal.streakDays) { if(goal.streakDays>0) onTool(HomeTool.GOALS) else onOpenLogShift() } }
            item {
                CockpitCard(accentColor=if(state.activeSession!=null) c.amber else null) {
                    val active=state.activeSession
                    Text(
                        if(active!=null) stringResource(R.string.shift_live_title,active.platform.displayName) else stringResource(R.string.zero_gps_title),
                        color=c.textPrimary,fontWeight=FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.zero_gps_desc),color=c.textSecondary,fontSize=12.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick=onStartOrStopShift,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp)) {
                        Icon(if(active!=null) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if(active!=null) R.string.btn_end_shift else R.string.btn_start_shift),fontWeight=FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick=onOpenLogShift,modifier=Modifier.weight(1f)) { Text(stringResource(R.string.action_log_shift),textAlign=TextAlign.Center) }
                        TextButton(onClick=onOpenLogExpense,modifier=Modifier.weight(1f)) { Text(stringResource(R.string.action_expense),textAlign=TextAlign.Center) }
                        TextButton(onClick=onOpenShareCard,modifier=Modifier.weight(1f)) { Text(stringResource(R.string.action_share),textAlign=TextAlign.Center) }
                    }
                }
            }
            item { GigNativeAdCard() }
        }
    }
}

@Composable
private fun ProfitBars(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val w=size.width; val h=size.height
        for(i in 0..3) {
            val bh=h*(.22f+i*.14f)
            drawRoundRect(color,Offset(w*(.08f+i*.22f),h-bh),Size(w*.15f,bh),CornerRadius(2.dp.toPx()))
        }
        val p=Path().apply {
            moveTo(w*.12f,h*.65f); lineTo(w*.43f,h*.40f); lineTo(w*.62f,h*.46f); lineTo(w*.91f,h*.10f)
        }
        drawPath(p,color,style=Stroke(3.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
        drawLine(color,Offset(w*.91f,h*.10f),Offset(w*.68f,h*.10f),3.dp.toPx(),StrokeCap.Round)
        drawLine(color,Offset(w*.91f,h*.10f),Offset(w*.91f,h*.32f),3.dp.toPx(),StrokeCap.Round)
    }
}

@Composable
fun HomeTopBar(profile: DriverProfile,onLanguageChange:(String)->Unit,onSettings:()->Unit) {
    val c=LocalGigColors.current
    var expanded by remember { mutableStateOf(false) }
    val locale=androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val lang=profile.languageTag.ifBlank { locale.language }.substringBefore('-').ifBlank { AppLanguages.currentLanguage("") }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Box(Modifier.weight(1f).height(46.dp),contentAlignment=Alignment.CenterStart) {
            Image(painterResource(R.drawable.gigpay_logo),contentDescription="GigPay Pro",
                modifier=Modifier.fillMaxSize().padding(end=6.dp),alignment=Alignment.CenterStart,contentScale=androidx.compose.ui.layout.ContentScale.Fit)
        }
        Box {
            Row(
                Modifier.height(38.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
                    .border(1.dp,c.border,RoundedCornerShape(14.dp)).clickable { expanded=true }
                    .padding(horizontal=9.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Language,stringResource(R.string.h_language),tint=c.textPrimary,modifier=Modifier.size(18.dp))
                Text(lang.uppercase(Locale.ROOT),color=c.textPrimary,fontSize=12.sp,fontWeight=FontWeight.Bold)
                Icon(Icons.Rounded.KeyboardArrowDown,null,tint=c.textPrimary,modifier=Modifier.size(16.dp))
            }
            DropdownMenu(expanded=expanded,onDismissRequest={expanded=false},modifier=Modifier.background(c.surfaceElevated)) {
                AppLanguages.ALL.forEach { (tag,label) ->
                    DropdownMenuItem(
                        text={Text(label,color=if(tag==lang)c.cyan else c.textPrimary)},
                        onClick={expanded=false;onLanguageChange(tag)}
                    )
                }
            }
        }
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface)
                .border(1.dp,c.border,RoundedCornerShape(13.dp)).clickable(onClick=onSettings),
            contentAlignment=Alignment.Center
        ) {
            Icon(Icons.Rounded.Settings,stringResource(R.string.h_settings),tint=c.textPrimary,modifier=Modifier.size(23.dp))
        }
    }
}

@Composable
private fun HomeStat(icon:ImageVector,tint:Color,value:String,label:String,modifier:Modifier,onClick:()->Unit) {
    val c=LocalGigColors.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(c.surfaceElevated,c.surface)))
            .border(1.dp,c.border,RoundedCornerShape(14.dp)).clickable(onClick=onClick).padding(horizontal=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)
    ) {
        Icon(icon,null,tint=tint,modifier=Modifier.size(27.dp))
        Column(Modifier.weight(1f)) {
            Text("\u2066"+value+"\u2069",color=c.textPrimary,fontSize=if(value.length>10)13.sp else 16.sp,fontWeight=FontWeight.ExtraBold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(label,color=c.textSecondary,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeOfferCard(profile:DriverProfile,initial:List<String>,onJudged:()->Unit,onMore:()->Unit) {
    val c=LocalGigColors.current
    val focus=LocalFocusManager.current
    var payout by rememberSaveable { mutableStateOf(initial.getOrElse(0){""}) }
    var distance by rememberSaveable { mutableStateOf(initial.getOrElse(1){""}) }
    var minutes by rememberSaveable { mutableStateOf(initial.getOrElse(2){""}) }
    var platformName by rememberSaveable { mutableStateOf((profile.selectedPlatforms.firstOrNull() ?: GigPlatform.UBER_EATS).name) }
    val platform=GigPlatform.fromName(platformName)
    var checked by rememberSaveable { mutableStateOf(initial.any { it.isNotBlank() }) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var platformMenu by remember { mutableStateOf(false) }
    val result=remember(checked,payout,distance,minutes,profile,platform) {
        if(checked) HomeDashboard.checkOffer(payout,distance,minutes,profile.copy(selectedPlatforms=listOf(platform))) else null
    }
    val unit=Countries.distanceUnitLabel(profile.useMiles)
    val shape=RoundedCornerShape(22.dp)
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    Column(
        Modifier.fillMaxWidth()
            .shadow(if(c.isDark)12.dp else 2.dp,shape,ambientColor=c.cyan,spotColor=c.cyan)
            .clip(shape).background(Brush.linearGradient(listOf(c.surface,c.surface,c.cyan.copy(alpha=.12f).compositeOver(c.surface))))
            .border(1.6.dp,Brush.linearGradient(listOf(c.cyan,c.mint,c.cyan)),shape)
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Column(Modifier.weight(1.85f).padding(start=10.dp,end=5.dp,top=10.dp,bottom=10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(c.cyan,c.mint.copy(alpha=.8f)))),contentAlignment=Alignment.Center) {
                        Icon(Icons.Rounded.Check,null,tint=c.onAccent,modifier=Modifier.size(28.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.h_worth_it),color=c.textPrimary,fontSize=23.sp,lineHeight=25.sp,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(stringResource(R.string.h_worth_sub),color=c.textPrimary,fontSize=10.sp,lineHeight=12.sp,maxLines=2)
                    }
                }
                Spacer(Modifier.height(9.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    OfferInput(payout,{payout=it;checked=false;invalid=false},stringResource(R.string.h_payout),
                        Icons.Rounded.MonetizationOn,c.amber,Countries.symbolFor(profile.currencyCode),true,"offer_payout",Modifier.weight(1f))
                    OfferInput(distance,{distance=it;checked=false;invalid=false},stringResource(R.string.h_distance),
                        Icons.Rounded.LocationOn,c.cyan,unit,false,"offer_distance",Modifier.weight(1f))
                    OfferInput(minutes,{minutes=it;checked=false;invalid=false},stringResource(R.string.h_time),
                        Icons.Rounded.Schedule,c.textPrimary,stringResource(R.string.h_min),false,"offer_time",Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(c.cyan,if(c.isDark)Color(0xFF20D900) else c.mint)))
                        .clickable {
                            focus.clearFocus()
                            val r=HomeDashboard.checkOffer(payout,distance,minutes,profile.copy(selectedPlatforms=listOf(platform)))
                            invalid=r==null
                            checked=r!=null
                            if(r!=null)onJudged()
                        }.testTag("check_profit"),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Bolt,null,tint=if(c.isDark)Color.White else c.onAccent,modifier=Modifier.size(24.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.h_check_profit),color=if(c.isDark)Color.White else c.onAccent,fontWeight=FontWeight.ExtraBold,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
            Box(
                Modifier.weight(1f).fillMaxHeight().padding(top=28.dp)
                    .drawBehind {
                        val w=size.width;val h=size.height
                        fun x(v:Float)=if(rtl)w-v else v
                        val p=Path().apply {
                            moveTo(x(w*.08f),h*.13f)
                            quadraticTo(x(w*.12f),h*.06f,x(w*.30f),h*.04f)
                            lineTo(x(w*.85f),0f)
                            quadraticTo(x(w),0f,x(w),h*.12f)
                            lineTo(x(w),h*.88f)
                            quadraticTo(x(w),h,x(w*.82f),h)
                            lineTo(x(w*.16f),h)
                            quadraticTo(x(0f),h,x(0f),h*.88f)
                            close()
                        }
                        drawPath(p,Brush.verticalGradient(listOf(c.surfaceElevated,c.surface)))
                        drawPath(p,c.cyan.copy(alpha=.2f),style=Stroke(7.dp.toPx()))
                        drawPath(p,c.cyan.copy(alpha=.85f),style=Stroke(1.2.dp.toPx()))
                    }.padding(start=5.dp,end=5.dp,top=10.dp,bottom=8.dp),
                contentAlignment=Alignment.Center
            ) {
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    val hourly=result?.let { Countries.formatMoney(it.netPerHour,profile.currencyCode)+"/h" } ?: "—/h"
                    Text("\u2066"+hourly+"\u2069",color=when(result?.verdict) {
                        OfferVerdict.DECLINE->c.coral
                        OfferVerdict.BORDERLINE->c.amber
                        else->c.cyan
                    },fontSize=if(hourly.length<=9)20.sp else 15.sp,lineHeight=23.sp,fontWeight=FontWeight.Black,textAlign=TextAlign.Center,maxLines=2)
                    Text("\u2066"+(result?.let { Countries.formatMoney(it.netPerUnit,profile.currencyCode)+"/"+unit } ?: ("—/" + unit))+"\u2069",
                        color=c.textPrimary,fontSize=14.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Spacer(Modifier.height(5.dp))
                    if(result!=null) {
                        val col=when(result.verdict){OfferVerdict.ACCEPT->c.cyan;OfferVerdict.BORDERLINE->c.amber;OfferVerdict.DECLINE->c.coral}
                        val label=when(result.verdict){OfferVerdict.ACCEPT->R.string.h_accept;OfferVerdict.BORDERLINE->R.string.h_borderline;OfferVerdict.DECLINE->R.string.h_decline}
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(col).padding(horizontal=3.dp,vertical=9.dp).testTag("offer_verdict"),
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center
                        ) {
                            Icon(when(result.verdict){OfferVerdict.ACCEPT->Icons.Rounded.Check;OfferVerdict.BORDERLINE->Icons.Rounded.Warning;OfferVerdict.DECLINE->Icons.Rounded.Close},
                                null,tint=c.onAccent,modifier=Modifier.size(16.dp))
                            Text(stringResource(label),color=c.onAccent,fontSize=if(result.verdict==OfferVerdict.BORDERLINE)9.sp else 12.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                    } else {
                        Text(stringResource(R.string.h_enter_order),color=c.textSecondary,fontSize=11.sp,textAlign=TextAlign.Center)
                    }
                    Box {
                        Text(platform.displayName+" ▾",color=c.textSecondary,fontSize=10.sp,maxLines=1,
                            modifier=Modifier.clip(RoundedCornerShape(6.dp)).clickable{platformMenu=true}.padding(horizontal=4.dp,vertical=3.dp))
                        DropdownMenu(expanded=platformMenu,onDismissRequest={platformMenu=false}) {
                            (profile.selectedPlatforms+GigPlatform.entries).distinct().forEach { p ->
                                DropdownMenuItem(text={Text(p.displayName)},onClick={platformName=p.name;platformMenu=false})
                            }
                        }
                    }
                }
            }
        }
        if(invalid) Text(stringResource(R.string.h_invalid_offer),color=c.coral,fontSize=11.sp,modifier=Modifier.padding(horizontal=12.dp,vertical=4.dp))
        Row(Modifier.fillMaxWidth().clickable(onClick=onMore).padding(horizontal=12.dp,vertical=3.dp),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
            Text(stringResource(R.string.h_advanced),color=c.textSecondary,fontSize=10.sp)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=c.textSecondary,modifier=Modifier.size(14.dp))
        }
    }
}

@Composable
private fun OfferInput(
    value:String,onChange:(String)->Unit,
    label:String,icon:ImageVector,tint:Color,unit:String,prefix:Boolean,tag:String,modifier:Modifier
) {
    val c=LocalGigColors.current
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(c.surface)
            .border(1.dp,c.border,RoundedCornerShape(10.dp)).padding(horizontal=3.dp,vertical=7.dp),
        horizontalAlignment=Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            Icon(icon,null,tint=tint,modifier=Modifier.size(15.dp))
            Spacer(Modifier.width(2.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                    if(prefix)Text(unit,color=c.textPrimary,fontSize=10.sp,maxLines=1)
                    BasicTextField(
                        value=value,onValueChange={v->if(v.length<=8)onChange(v)},
                        singleLine=true,
                        textStyle=TextStyle(color=c.textPrimary,fontSize=12.sp,fontWeight=FontWeight.Bold),
                        cursorBrush=SolidColor(c.cyan),
                        keyboardOptions=KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Decimal),
                        modifier=Modifier.widthIn(min=10.dp).width(IntrinsicSize.Min).testTag(tag),
                        decorationBox={inner->
                            Box {
                                if(value.isEmpty())Text("0",color=c.textSecondary,fontSize=12.sp)
                                inner()
                            }
                        }
                    )
                    if(!prefix)Text(unit,color=c.textPrimary,fontSize=9.sp,maxLines=1)
                }
            }
        }
        Text(label,color=c.textSecondary,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

fun splitColors(index:Int,c:com.frostcoregames.gigpay.ui.theme.GigColors):Color =
    listOf(c.cyan,c.amber,Color(0xFFFFE66D),Color(0xFF2E9E16),Color(0xFFFF8C00))[index%5]

@Composable
fun ProfitSplitCard(platforms:List<PlatformStats>,modifier:Modifier=Modifier,onClick:(()->Unit)?=null) {
    val c=LocalGigColors.current
    val positive=platforms.filter{it.netProfit>0}.sortedByDescending{it.netProfit}
    val other=stringResource(R.string.h_other)
    val total=positive.sumOf{it.netProfit}
    val parts:List<Pair<String,Double>> = if(positive.size<=3) positive.map{it.platform.displayName to it.netProfit}
        else positive.take(2).map{it.platform.displayName to it.netProfit}+listOf(other to positive.drop(2).sumOf{it.netProfit})
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp,c.border,RoundedCornerShape(16.dp))
            .then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier).padding(9.dp)
    ) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Rounded.BarChart,null,tint=c.amber,modifier=Modifier.size(20.dp))
            Text(stringResource(R.string.h_split),color=c.textPrimary,fontSize=12.sp,lineHeight=14.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=2)
            if(onClick!=null)Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=c.textSecondary,modifier=Modifier.size(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        if(total<=0) {
            Box(Modifier.fillMaxWidth().heightIn(min=100.dp),contentAlignment=Alignment.Center) {
                Text(stringResource(R.string.h_no_data),color=c.textSecondary,fontSize=11.sp,textAlign=TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(.85f).aspectRatio(1f),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                        val sw=size.minDimension*.20f
                        var start=-90f
                        parts.forEachIndexed { i,p ->
                            val sweep=(p.second/total*360).toFloat()
                            drawArc(splitColors(i,c),start,sweep,false,Offset(sw/2,sw/2),Size(size.width-sw,size.height-sw),style=Stroke(sw))
                            start+=sweep
                        }
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Text((parts.first().second/total*100).roundToInt().toString()+"%",color=c.textPrimary,fontSize=18.sp,fontWeight=FontWeight.Black)
                        Text(stringResource(R.string.h_best_app),color=c.textPrimary,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
                Column(Modifier.weight(1.05f),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    parts.forEachIndexed { i,p ->
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(splitColors(i,c)))
                            Text(p.first,color=c.textPrimary,fontSize=10.sp,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text((p.second/total*100).roundToInt().toString()+"%",color=c.textPrimary,fontSize=10.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniHeatCard(cells:List<HeatmapCell>,modifier:Modifier,onClick:()->Unit) {
    val c=LocalGigColors.current
    val locale=androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val peaks=ProfitEngine.topPeakWindows(cells,1)
    val best=peaks.firstOrNull()
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp,c.border,RoundedCornerShape(16.dp))
            .clickable(onClick=onClick).padding(9.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalFireDepartment,null,tint=c.amber,modifier=Modifier.size(19.dp))
            Text(stringResource(R.string.h_best_hours),color=c.textPrimary,fontSize=11.sp,lineHeight=13.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=2)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=c.textSecondary,modifier=Modifier.size(14.dp))
        }
        if(best!=null) {
            val related=cells.filter{it.blockIndex==best.blockIndex && it.sampleCount>0 && it.avgNetPerHour>=best.avgNetPerHour*.8 && it.avgNetPerHour>0}
                .sortedByDescending{it.avgNetPerHour}.take(3).ifEmpty{listOf(best)}.sortedBy{it.dayOfWeek.value}
            Text(related.joinToString(", "){it.dayOfWeek.getDisplayName(DayTextStyle.SHORT,locale)},color=c.textPrimary,fontSize=11.sp,lineHeight=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text("\u2066"+String.format(Locale.US,"%02d:00 – %02d:00",best.blockIndex*4,(best.blockIndex+1)*4)+"\u2069",color=c.textPrimary,fontSize=12.sp,lineHeight=14.sp,fontWeight=FontWeight.Bold,maxLines=1)
        } else {
            Text(stringResource(R.string.h_no_data),color=c.textSecondary,fontSize=10.sp,lineHeight=12.sp)
        }
        val max=(cells.maxOfOrNull{it.avgNetPerHour}?:0.0).coerceAtLeast(.01)
        val map=cells.associateBy{it.dayOfWeek to it.blockIndex}
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
            for(b in 0..5) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        val cell=map[d to b]
                        val v=if(cell!=null&&cell.sampleCount>0)(cell.avgNetPerHour/max).toFloat().coerceIn(.2f,1f) else 0f
                        val col=when {
                            v<=0f->if(c.isDark)Color(0xFF123D0B) else c.surfaceElevated
                            v>=.8f->c.amber
                            else->c.cyan.copy(alpha=.35f+.65f*v)
                        }
                        Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(2.dp)).background(col))
                    }
                }
            }
        }
    }
}

data class HomeToolItem(val tool:HomeTool,val label:Int,val icon:ImageVector)

fun homeTools()=listOf(
    HomeToolItem(HomeTool.MILEAGE,R.string.h_mileage,Icons.Rounded.Route),
    HomeToolItem(HomeTool.TAX,R.string.h_tax,Icons.Rounded.Calculate),
    HomeToolItem(HomeTool.GOALS,R.string.h_goals,Icons.Rounded.EmojiEvents),
    HomeToolItem(HomeTool.REPORTS,R.string.h_reports,Icons.Rounded.BarChart),
    HomeToolItem(HomeTool.VOICE,R.string.h_voice,Icons.Rounded.Mic),
    HomeToolItem(HomeTool.WIDGET,R.string.h_widget,Icons.Rounded.Widgets),
    HomeToolItem(HomeTool.SCOOTER,R.string.h_scooter_profile,Icons.Rounded.TwoWheeler),
    HomeToolItem(HomeTool.BIKE,R.string.h_bike_profile,Icons.Rounded.PedalBike)
)

@Composable
fun HomeToolGrid(onTool:(HomeTool)->Unit) {
    val c=LocalGigColors.current
    Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
        homeTools().chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                row.forEach { t ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min=56.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(c.surfaceElevated,c.surface)))
                            .border(1.dp,c.border,RoundedCornerShape(14.dp))
                            .clickable{onTool(t.tool)}.testTag("tool_"+t.tool.name).padding(horizontal=3.dp,vertical=5.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center
                    ) {
                        Icon(t.icon,null,tint=if(t.tool==HomeTool.GOALS)c.amber else c.cyan,modifier=Modifier.size(27.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(t.label),color=c.textPrimary,fontSize=10.sp,lineHeight=12.sp,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakBanner(days:Int,onClick:()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF211700),Color(0xFF090D05),Color(0xFF073D05),Color(0xFF168F00))))
            .border(1.3.dp,Brush.horizontalGradient(listOf(Color(0xFFFFD600),Color(0xFFFFC400),Color(0xFF39FF14))),shape)
            .clickable(onClick=onClick).padding(horizontal=12.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.AutoAwesome,null,tint=Color(0xFFFFD600),modifier=Modifier.size(14.dp))
        Icon(Icons.Rounded.EmojiEvents,null,tint=Color(0xFFFFCC00),modifier=Modifier.size(38.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.h_keep_going),color=Color(0xFFFFD600),fontSize=19.sp,lineHeight=21.sp,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic)
            Text(if(days>0)stringResource(R.string.h_streak,days)else stringResource(R.string.h_start_streak),color=Color.White,fontSize=12.sp,lineHeight=14.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=Color(0xFF39FF14),modifier=Modifier.size(28.dp))
    }
}
