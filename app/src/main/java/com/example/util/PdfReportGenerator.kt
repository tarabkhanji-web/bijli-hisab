package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.domain.tariff.BillBreakdown
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun shareBillBreakdownPdf(
        context: Context,
        meterLabel: String,
        referenceNumber: String,
        breakdown: BillBreakdown
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(7, 20, 38)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(19, 130, 175)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(25, 45, 70)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(40, 50, 65)
            textSize = 11.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 115, 135)
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(210, 220, 232)
            strokeWidth = 1f
        }

        val pkr = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

        var y = 52f
        canvas.drawText("BIJLI HISAB — ELECTRICITY BILL ESTIMATE", 42f, y, titlePaint)
        y += 18f
        canvas.drawText("Your Smart Electricity & Solar Companion  •  Generated $dateStr", 42f, y, subtitlePaint)
        y += 16f
        canvas.drawLine(42f, y, 553f, y, linePaint)

        y += 24f
        canvas.drawText("Meter: $meterLabel   |   Ref: ${referenceNumber.ifBlank { "N/A" }}", 42f, y, headerPaint)
        y += 18f
        canvas.drawText(
            "DISCO: ${breakdown.disco.code}   •   Category: ${breakdown.category.titleEn}   •   Units: ${breakdown.unitsKwh} kWh",
            42f,
            y,
            bodyPaint
        )
        y += 16f
        canvas.drawText(
            "Tariff Source: ${breakdown.tariffSource} (Effective: ${breakdown.effectiveDate})",
            42f,
            y,
            mutedPaint
        )

        y += 24f
        canvas.drawText("SLAB BREAKDOWN", 42f, y, headerPaint)
        y += 14f
        breakdown.slabItems.forEach { slab ->
            y += 16f
            canvas.drawText("${slab.label} (${slab.unitsInSlab} u @ PKR ${String.format(Locale.US, "%.2f", slab.ratePkr)})", 42f, y, bodyPaint)
            canvas.drawText("PKR ${pkr.format(slab.amountPkr)}", 440f, y, bodyPaint)
        }

        y += 24f
        canvas.drawLine(42f, y, 553f, y, linePaint)
        y += 22f
        canvas.drawText("TAXES, SURCHARGES & ADJUSTMENTS", 42f, y, headerPaint)

        val rows = listOf(
            "Energy Charges" to breakdown.energyChargesPkr,
            "Fixed / Meter Charges" to breakdown.fixedChargesPkr,
            "Fuel Price Adjustment (FPA)" to breakdown.fpaChargesPkr,
            "Quarterly Adjustment (QTR)" to breakdown.qtrChargesPkr,
            "FC Surcharge" to breakdown.fcSurchargePkr,
            "Electricity Duty" to breakdown.electricityDutyPkr,
            "General Sales Tax (GST)" to breakdown.gstPkr,
            "PTV Fee" to breakdown.ptvFeePkr
        )
        rows.forEach { (label, amount) ->
            y += 18f
            canvas.drawText(label, 42f, y, bodyPaint)
            canvas.drawText("PKR ${pkr.format(amount)}", 440f, y, bodyPaint)
        }

        y += 20f
        canvas.drawLine(42f, y, 553f, y, linePaint)
        y += 26f
        canvas.drawText("TOTAL ESTIMATED PAYABLE", 42f, y, titlePaint)
        canvas.drawText("PKR ${pkr.format(breakdown.totalEstimatedBillPkr)}", 405f, y, titlePaint)
        y += 18f
        canvas.drawText(
            "After Due Date (Est. with LP Surcharge): PKR ${pkr.format(breakdown.totalAfterDueDatePkr)}",
            42f,
            y,
            bodyPaint
        )
        y += 30f
        canvas.drawText(
            "Note: Clearly labeled estimate based on configured schedule. Always verify against official DISCO bill.",
            42f,
            y,
            mutedPaint
        )

        doc.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "bijli_hisab_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Bijli Hisab Bill Estimate (${breakdown.disco.code})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Bill PDF Report"))
    }
}
