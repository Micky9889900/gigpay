package com.frostcoregames.gigpay.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.frostcoregames.gigpay.domain.*
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object GigExporter {
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun exportCsv(context: Context, state: GigAppState): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "GigPay_Report.csv")
        val sb = StringBuilder()
        sb.appendLine("Date,Platform,Hours,Orders,Distance_km,BaseFare,Tips,Bonuses,Gross,Costs,NetProfit,TaxSetAside,Notes")
        val zone = ZoneId.systemDefault()
        for (s in state.shifts.sortedByDescending { it.startEpochMillis }) {
            val b = ProfitEngine.calculateShiftProfit(s, state.profile)
            val dateStr = Instant.ofEpochMilli(s.startEpochMillis).atZone(zone).format(dateFmt)
            val safeNote = s.notes.replace(",", ";").replace("\n", " ")
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%s,%s,%.2f,%d,%.1f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%s",
                    dateStr, s.platform.displayName, s.durationHours, s.ordersCount, s.effectiveDistanceKm,
                    s.baseFare, s.tips, s.bonuses, b.gross, b.totalCosts, b.netProfit, b.taxSetAside, safeNote
                )
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportPdf(context: Context, state: GigAppState): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "GigPay_Tax_Profit_Report.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply { color = Color.parseColor("#0B1320"); textSize = 20f; isFakeBoldText = true }
        val subPaint = Paint().apply { color = Color.parseColor("#475569"); textSize = 11f }
        val bodyPaint = Paint().apply { color = Color.parseColor("#0F172A"); textSize = 11f }
        val accentPaint = Paint().apply { color = Color.parseColor("#2E8B00"); textSize = 13f; isFakeBoldText = true }

        val summary = ProfitEngine.computePeriodSummary(state.shifts, state.expenses, state.profile, TimeRange.MONTH_30D)
        val cur = state.profile.currencyCode
        val rule = Countries.ruleFor(state.profile.countryCode)

        var y = 48f
        c.drawText("GigPay Pro — 30-Day Driver Profit & Tax Report", 36f, y, titlePaint)
        y += 20f
        c.drawText("Tax Profile: ${rule.taxSystemLabel} | Tax Reserve: ${state.profile.taxSetAsidePct.toInt()}%", 36f, y, subPaint)
        y += 28f

        c.drawText("Summary (Last 30 Days)", 36f, y, accentPaint)
        y += 20f
        val lines = listOf(
            "Gross Earnings: ${Countries.formatMoney(summary.gross, cur)}   (Tips: ${Countries.formatMoney(summary.tips, cur)})",
            "Total Costs (Fuel, Wear, Fees, Overhead): -${Countries.formatMoney(summary.costs, cur)}",
            "True Net Profit: ${Countries.formatMoney(summary.netProfit, cur)}   (${Countries.formatMoney(summary.netPerHour, cur)}/h)",
            "Estimated Tax Set-Aside: ${Countries.formatMoney(summary.taxSetAside, cur)}",
            "Take-Home After Tax: ${Countries.formatMoney(summary.takeHomeAfterTax, cur)}",
            "Odometer Distance: ${Countries.formatDistance(summary.distanceKm, state.profile.useMiles)}   |   Deductible Mileage Est: ${Countries.formatMoney(summary.deductibleMileageValue, cur)}"
        )
        for (line in lines) {
            c.drawText(line, 36f, y, bodyPaint)
            y += 18f
        }

        y += 16f
        c.drawText("Recent Shifts", 36f, y, accentPaint)
        y += 18f
        val zone = ZoneId.systemDefault()
        for (s in state.shifts.sortedByDescending { it.startEpochMillis }.take(24)) {
            if (y > 800f) break
            val b = ProfitEngine.calculateShiftProfit(s, state.profile)
            val d = Instant.ofEpochMilli(s.startEpochMillis).atZone(zone).format(dateFmt)
            val row = "$d  |  ${s.platform.displayName}  |  ${Countries.formatDistance(s.effectiveDistanceKm, state.profile.useMiles)}  |  Net: ${Countries.formatMoney(b.netProfit, cur)} (${Countries.formatMoney(b.netPerHour, cur)}/h)"
            c.drawText(row, 36f, y, bodyPaint)
            y += 16f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share GigPay Report"))
    }
}
