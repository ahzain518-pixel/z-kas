package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.remote.AdCampaignItem
import com.example.data.remote.BusinessTransaction
import com.example.data.remote.LedgerEntryItem
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LedgerTotals(
    val incomeTotal: Long,
    val expenseTotal: Long,
    val netProfit: Long,
    val debtOpenTotal: Long
)

object ReportExporter {
    private val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    private val idrFormat = NumberFormat.getCurrencyInstance(idLocale).apply {
        maximumFractionDigits = 0
    }
    private val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", idLocale)

    fun formatIdr(amount: Long): String = idrFormat.format(amount)

    fun computeLedgerTotals(ledgerEntries: List<LedgerEntryItem>): LedgerTotals {
        val incomeTotal = ledgerEntries
            .filter { it.entryType == "INCOME" || (it.entryType == "DEBT" && it.settled) }
            .sumOf { it.amountIdr }
        val expenseTotal = ledgerEntries.filter { it.entryType == "EXPENSE" }.sumOf { it.amountIdr } +
            ledgerEntries.filter { it.entryType == "INCOME" }.sumOf { it.costIdr }
        val debtOpenTotal = ledgerEntries
            .filter { it.entryType == "DEBT" && !it.settled }
            .sumOf { it.amountIdr }
        return LedgerTotals(
            incomeTotal = incomeTotal,
            expenseTotal = expenseTotal,
            netProfit = incomeTotal - expenseTotal,
            debtOpenTotal = debtOpenTotal
        )
    }

    fun csvEscape(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val cleaned = neutralized.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    fun exportCsvAndShare(
        context: Context,
        ledgerEntries: List<LedgerEntryItem>,
        transactions: List<BusinessTransaction>,
        campaigns: List<AdCampaignItem>,
        monthlyTargetIdr: Long
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "z-kas_Laporan_${System.currentTimeMillis()}.csv")

            val totals = computeLedgerTotals(ledgerEntries)
            val ownerRev = transactions.filter { it.status == "BERHASIL" }.sumOf { it.amountIdr } +
                campaigns.sumOf { it.revenueIdr }

            val sb = StringBuilder()
            sb.appendLine("LAPORAN PEMBUKUAN & ANALITIK Z-KAS")
            sb.appendLine("Tanggal Ekspor,${csvEscape(dateFormat.format(Date()))}")
            sb.appendLine("Total Pemasukan Usaha (IDR),${totals.incomeTotal}")
            sb.appendLine("Total Pengeluaran / HPP (IDR),${totals.expenseTotal}")
            sb.appendLine("Laba Bersih Usaha (IDR),${totals.netProfit}")
            sb.appendLine("Kasbon Belum Lunas (IDR),${totals.debtOpenTotal}")
            sb.appendLine("Pendapatan Monetisasi Owner (IDR),$ownerRev")
            sb.appendLine("Target Owner Bulanan (IDR),$monthlyTargetIdr")
            sb.appendLine()
            sb.appendLine("BUKU KAS HARIAN (PEMASUKAN, PENGELUARAN, KASBON)")
            sb.appendLine("ID,Tanggal,Judul,Kategori,Tipe,Metode,Nominal (IDR),Modal HPP (IDR),Status Lunas,Sinkron,E2E")
            ledgerEntries.forEach { item ->
                sb.appendLine(
                    listOf(
                        csvEscape(item.id),
                        csvEscape(dateFormat.format(Date(item.createdAtMs))),
                        csvEscape(item.title),
                        csvEscape(item.category),
                        csvEscape(item.entryType),
                        csvEscape(item.paymentMethod),
                        item.amountIdr.toString(),
                        item.costIdr.toString(),
                        if (item.settled) "Lunas" else "Belum Lunas",
                        if (item.synced) "Tersinkron" else "Antrean Offline",
                        if (item.isE2eEncrypted) "AES-256-GCM" else "Standar"
                    ).joinToString(",")
                )
            }
            sb.appendLine()
            sb.appendLine("TRANSAKSI LANGGANAN & IKLAN OWNER")
            sb.appendLine("ID,Tanggal,Pelanggan,Tipe,Paket,Metode,Nominal (IDR),Status")
            transactions.forEach { tx ->
                sb.appendLine(
                    listOf(
                        csvEscape(tx.id),
                        csvEscape(dateFormat.format(Date(tx.createdAtMs))),
                        csvEscape(tx.customerName),
                        csvEscape(tx.type),
                        csvEscape(tx.planTier),
                        csvEscape(tx.paymentMethod),
                        tx.amountIdr.toString(),
                        csvEscape(tx.status)
                    ).joinToString(",")
                )
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "Bagikan Laporan CSV z-kas")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportPdfAndShare(
        context: Context,
        businessName: String,
        ledgerEntries: List<LedgerEntryItem>,
        transactions: List<BusinessTransaction>,
        campaigns: List<AdCampaignItem>,
        monthlyTargetIdr: Long
    ): Result<File> {
        val pdf = PdfDocument()
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "z-kas_Laporan_${System.currentTimeMillis()}.pdf")

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            var canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.rgb(4, 120, 87)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 96f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("z-kas — Laporan Pembukuan & Bisnis", 32f, 44f, titlePaint)

            val subtitlePaint = Paint().apply {
                color = Color.rgb(209, 250, 229)
                textSize = 12f
            }
            canvas.drawText(
                "$businessName • Diekspor: ${dateFormat.format(Date())}",
                32f,
                70f,
                subtitlePaint
            )

            val sectionPaint = Paint().apply {
                color = Color.rgb(13, 31, 26)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(55, 65, 81)
                textSize = 11f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(209, 213, 219)
                strokeWidth = 1f
            }

            fun ensureSpace(neededHeight: Float, currentY: Float): Float {
                if (currentY + neededHeight <= 800f) return currentY
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                canvas = page.canvas
                return 48f
            }

            val totals = computeLedgerTotals(ledgerEntries)
            val ownerRev = transactions.filter { it.status == "BERHASIL" }.sumOf { it.amountIdr } +
                campaigns.sumOf { it.revenueIdr }

            var y = 130f
            canvas.drawText("1. Ringkasan Keuangan Usaha / Harian", 32f, y, sectionPaint)
            y += 22f
            canvas.drawText(
                "Total Pemasukan: ${formatIdr(totals.incomeTotal)} | Pengeluaran & HPP: ${formatIdr(totals.expenseTotal)}",
                32f,
                y,
                bodyPaint
            )
            y += 18f
            canvas.drawText(
                "Laba Bersih: ${formatIdr(totals.netProfit)} | Kasbon Belum Lunas: ${formatIdr(totals.debtOpenTotal)}",
                32f,
                y,
                bodyPaint
            )
            y += 18f
            canvas.drawText(
                "Pendapatan Monetisasi Owner (Langganan + Iklan): ${formatIdr(ownerRev)} / Target ${formatIdr(monthlyTargetIdr)}",
                32f,
                y,
                bodyPaint
            )

            y += 18f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 24f

            canvas.drawText("2. Catatan Buku Kas Terbaru", 32f, y, sectionPaint)
            y += 20f
            ledgerEntries.take(30).forEach { entry ->
                y = ensureSpace(18f, y)
                val typeTag = when (entry.entryType) {
                    "INCOME" -> "MASUK"
                    "EXPENSE" -> "KELUAR"
                    else -> if (entry.settled) "KASBON LUNAS" else "KASBON"
                }
                val row = "${dateFormat.format(Date(entry.createdAtMs))} | [$typeTag] ${entry.title.take(20)} | ${entry.paymentMethod} | ${formatIdr(entry.amountIdr)}"
                canvas.drawText(row, 32f, y, bodyPaint)
                y += 16f
            }
            if (ledgerEntries.isEmpty()) {
                canvas.drawText("Belum ada catatan kas harian.", 32f, y, bodyPaint)
                y += 16f
            }

            y = ensureSpace(44f, y + 16f)
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 24f

            canvas.drawText("3. Ringkasan Langganan & Kampanye Iklan Aplikasi", 32f, y, sectionPaint)
            y += 20f
            transactions.take(15).forEach { tx ->
                y = ensureSpace(18f, y)
                val row = "${tx.customerName.take(20)} | ${tx.planTier} | ${tx.paymentMethod} | ${formatIdr(tx.amountIdr)} | ${tx.status}"
                canvas.drawText(row, 32f, y, bodyPaint)
                y += 16f
            }

            pdf.finishPage(page)
            FileOutputStream(file).use { pdf.writeTo(it) }

            shareFile(context, file, "application/pdf", "Bagikan Laporan PDF z-kas")
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdf.close()
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
