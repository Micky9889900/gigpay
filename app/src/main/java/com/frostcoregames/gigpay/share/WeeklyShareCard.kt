package com.frostcoregames.gigpay.share

import android.content.Context
import android.graphics.*
import com.frostcoregames.gigpay.domain.*
import java.io.File
import java.io.FileOutputStream

object WeeklyShareCard {
    fun renderBitmap(state: GigAppState): Bitmap {
        val w = 1080
        val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#020403"), Color.parseColor("#0B2108"), Color.parseColor("#101506")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle cyan accent border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#39FF14")
        }
        c.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 42f, 42f, borderPaint)

        val summary = ProfitEngine.computePeriodSummary(state.shifts, state.expenses, state.profile, TimeRange.WEEK_7D)
        val topPlat = ProfitEngine.computePlatformBreakdown(state.shifts, state.profile).firstOrNull()
        val cur = state.profile.currencyCode

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#39FF14")
            textSize = 42f
            isFakeBoldText = true
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 34f
        }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CFC00")
            textSize = 132f
            isFakeBoldText = true
        }
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            isFakeBoldText = true
        }

        c.drawText("GIGPAY PRO  •  WEEKLY PROFIT", 88f, 130f, brandPaint)
        c.drawText("TRUE NET PROFIT (AFTER FUEL & WEAR)", 88f, 240f, labelPaint)
        c.drawText(Countries.formatMoney(summary.netProfit, cur), 88f, 385f, heroPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D140D") }
        val cols = listOf(
            "NET / HOUR" to Countries.formatMoney(summary.netPerHour, cur),
            "TIPS EARNED" to Countries.formatMoney(summary.tips, cur),
            "DISTANCE" to Countries.formatDistance(summary.distanceKm, state.profile.useMiles),
            "TOP APP" to (topPlat?.platform?.displayName ?: "Multi-App")
        )
        for (i in cols.indices) {
            val col = i % 2
            val row = i / 2
            val left = 88f + col * 468f
            val top = 470f + row * 220f
            c.drawRoundRect(RectF(left, top, left + 436f, top + 190f), 28f, 28f, cardPaint)
            c.drawText(cols[i].first, left + 32f, top + 64f, labelPaint)
            c.drawText(cols[i].second, left + 32f, top + 140f, statValPaint)
        }

        c.drawText("Zero-GPS Odometer Tracking • 100% Free", 88f, 990f, labelPaint)
        return bmp
    }

    fun saveCardPng(context: Context, state: GigAppState): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, "GigPay_Weekly_Card.png")
        val bmp = renderBitmap(state)
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return out
    }
}
