package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    suspend fun generateMonthlyPdfFile(
        context: Context,
        report: MonthlyReportSummary,
        accountFilterLabel: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeMonth = report.yearMonth.replace(Regex("[^0-9\\-]"), "")
            val outFile = File(reportsDir, "LedgerFlow_Report_$safeMonth.pdf")

            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint().apply {
                color = Color.parseColor("#0F4C5C")
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.parseColor("#535A5E")
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#161B1D")
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#161B1D")
                textSize = 10f
                isAntiAlias = true
            }
            val inwardPaint = Paint().apply {
                color = Color.parseColor("#0D7A5F")
                textSize = 11f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val outwardPaint = Paint().apply {
                color = Color.parseColor("#C83E2B")
                textSize = 11f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#D5CFC4")
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas: Canvas = page.canvas
            var y = 48f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 48f) {
                    document.finishPage(page)
                    pageNum += 1
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            canvas.drawText("LedgerFlow — Monthly Summary Report", margin, y, titlePaint)
            y += 18f
            canvas.drawText("Period: ${report.displayMonth}   |   Scope: $accountFilterLabel", margin, y, subtitlePaint)
            y += 12f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 22f

            // Summary KPI block
            canvas.drawText("Financial Overview", margin, y, sectionPaint)
            y += 18f
            val sym = report.currencySymbol
            canvas.drawText("Total Inward (${report.inwardCount}): ${Formatters.formatAmount(report.totalInward, sym)}", margin, y, inwardPaint)
            canvas.drawText("Total Outward (${report.outwardCount}): ${Formatters.formatAmount(report.totalOutward, sym)}", 290f, y, outwardPaint)
            y += 16f
            canvas.drawText("Net Cashflow: ${Formatters.formatAmount(report.netFlow, sym, includeSign = true)}", margin, y, sectionPaint)
            canvas.drawText("Total Entries: ${report.transactionCount}", 290f, y, bodyPaint)
            y += 16f
            canvas.drawText(
                "Proofs Attached: Payment ${report.paymentProofCount}/${report.transactionCount}  •  Purchase ${report.purchaseProofCount}/${report.transactionCount}  •  Both ${report.bothProofsCount}",
                margin,
                y,
                subtitlePaint
            )
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 22f

            // Account breakdown
            if (report.accountBreakdown.isNotEmpty()) {
                canvas.drawText("Account Breakdown", margin, y, sectionPaint)
                y += 16f
                report.accountBreakdown.forEach { acc ->
                    ensureSpace(20f)
                    val line = "${acc.accountName} (${acc.transactionCount} tx) — In: ${Formatters.formatAmount(acc.inwardTotal, acc.currencySymbol)}  |  Out: ${Formatters.formatAmount(acc.outwardTotal, acc.currencySymbol)}  |  Net: ${Formatters.formatAmount(acc.netFlow, acc.currencySymbol, includeSign = true)}"
                    canvas.drawText(line.take(92), margin, y, bodyPaint)
                    y += 15f
                }
                y += 10f
            }

            // Category breakdown
            if (report.outwardCategories.isNotEmpty()) {
                ensureSpace(36f)
                canvas.drawText("Outward Categories", margin, y, sectionPaint)
                y += 16f
                report.outwardCategories.forEach { cat ->
                    ensureSpace(18f)
                    val pct = (cat.shareFraction * 100).toInt()
                    canvas.drawText("${cat.category} (${cat.count}): ${Formatters.formatAmount(cat.totalAmount, sym)} ($pct%)", margin, y, bodyPaint)
                    y += 14f
                }
                y += 10f
            }

            // Transaction Ledger
            ensureSpace(40f)
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 18f
            canvas.drawText("Transactions (${report.transactions.size})", margin, y, sectionPaint)
            y += 18f

            report.transactions.forEach { tx ->
                ensureSpace(28f)
                val dateStr = Formatters.formatShortDate(tx.transactionEpochMs)
                val dir = if (tx.typeEnum == TransactionType.INWARD) "IN " else "OUT"
                val proofTag = buildString {
                    append(if (tx.hasPaymentProof) "[Pay✓]" else "[Pay-]")
                    append(if (tx.hasPurchaseProof) "[Pur✓]" else "[Pur-]")
                }
                val left = "$dateStr  $dir  ${tx.title.take(26)} (${tx.accountName.take(14)}) $proofTag"
                val right = Formatters.formatAmount(
                    if (tx.typeEnum == TransactionType.INWARD) tx.amount else -tx.amount,
                    sym,
                    includeSign = true
                )
                canvas.drawText(left, margin, y, bodyPaint)
                canvas.drawText(right, pageWidth - margin - 85f, y, if (tx.typeEnum == TransactionType.INWARD) inwardPaint else outwardPaint)
                y += 16f
            }

            document.finishPage(page)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateMonthlyCsvFile(
        context: Context,
        report: MonthlyReportSummary
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeMonth = report.yearMonth.replace(Regex("[^0-9\\-]"), "")
            val outFile = File(reportsDir, "LedgerFlow_Report_$safeMonth.csv")
            val sb = StringBuilder()
            sb.appendLine("Date,Type,Account,Title,Category,Tags,Counterparty,PaymentMethod,Amount,HasPaymentProof,PaymentProofName,HasPurchaseProof,PurchaseProofName,Notes")
            report.transactions.forEach { tx ->
                val row = listOf(
                    Formatters.formatShortDate(tx.transactionEpochMs),
                    tx.type,
                    tx.accountName,
                    tx.title,
                    tx.category,
                    tx.tags.joinToString("; "),
                    tx.counterparty.orEmpty(),
                    tx.paymentMethod.orEmpty(),
                    tx.amount.toString(),
                    tx.hasPaymentProof.toString(),
                    tx.paymentProofName.orEmpty(),
                    tx.hasPurchaseProof.toString(),
                    tx.purchaseProofName.orEmpty(),
                    tx.notes.orEmpty()
                ).joinToString(",") { cell ->
                    "\"${cell.replace("\"", "\"\"")}\""
                }
                sb.appendLine(row)
            }
            outFile.writeText(sb.toString())
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
