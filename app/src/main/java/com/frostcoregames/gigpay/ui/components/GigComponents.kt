package com.frostcoregames.gigpay.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.domain.Countries
import com.frostcoregames.gigpay.domain.GigPlatform
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CockpitCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalGigColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(
                width = 1.dp,
                color = accentColor?.copy(alpha = 0.45f) ?: colors.border,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
fun PlatformPill(
    platform: GigPlatform,
    selected: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalGigColors.current
    val platColor = Color(platform.colorHex)
    val bg = if (selected) platColor.copy(alpha = 0.18f) else colors.surfaceElevated
    val border = if (selected) platColor else colors.border
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(platColor)
        )
        Text(
            text = platform.displayName,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun GoalProgressRing(
    progress: Float,
    netValueText: String,
    goalLabel: String,
    size: Dp = 154.dp
) {
    val colors = LocalGigColors.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "goalRing"
    )
    val pct = (progress * 100f).toInt().coerceIn(0, 999)
    val ringColor = if (progress >= 1f) colors.mint else colors.cyan

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = colors.border,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(colors.cyan, colors.mint, ringColor)),
                startAngle = 135f,
                sweepAngle = 270f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                color = ringColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = netValueText,
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = goalLabel,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalGigColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = label, color = colors.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(text = value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
fun ConfettiBurstOverlay(visible: Boolean, onFinished: () -> Unit) {
    if (!visible) return
    val colors = LocalGigColors.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = tween(1400, easing = LinearOutSlowInEasing))
        onFinished()
    }
    val palette = listOf(colors.cyan, colors.mint, colors.amber, Color(0xFFFF6EC7), Color.White)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = anim.value
        val cx = size.width / 2f
        val cy = size.height * 0.30f
        for (i in 0 until 36) {
            val angle = (i * 10.0) * (Math.PI / 180.0)
            val dist = (90f + (i % 5) * 65f) * t
            val x = cx + (cos(angle) * dist).toFloat()
            val y = cy + (sin(angle) * dist).toFloat() + 180f * t * t
            drawCircle(
                color = palette[i % palette.size].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = 7f,
                center = Offset(x, y)
            )
        }
    }
}

data class GigNavTab(val labelRes: Int, val icon: ImageVector)

@Composable
fun GigBottomNav(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val colors = LocalGigColors.current
    val tabs = listOf(
        GigNavTab(R.string.nav_cockpit, Icons.Rounded.Speed),
        GigNavTab(R.string.nav_offer, Icons.Rounded.Calculate),
        GigNavTab(R.string.nav_shifts, Icons.Rounded.ReceiptLong),
        GigNavTab(R.string.nav_insights, Icons.Rounded.Insights),
        GigNavTab(R.string.nav_settings, Icons.Rounded.Tune)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .border(1.dp, colors.border)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, tab ->
            val active = idx == selectedIndex
            val tint = if (active) colors.cyan else colors.textSecondary
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(tab.labelRes),
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CountUpMoneyText(
    amount: Double,
    currencyCode: String,
    color: Color,
    fontSizeSp: Int = 30
) {
    val anim by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "moneyCount"
    )
    Text(
        text = Countries.formatMoney(anim.toDouble(), currencyCode),
        color = color,
        fontSize = fontSizeSp.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1
    )
}
