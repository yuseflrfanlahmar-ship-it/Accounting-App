package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportHelper {

    private val numberFormat = DecimalFormat("#,##0.00")
    private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

    fun formatMoney(amount: Double, currency: String = "ر.س"): String {
        return "${numberFormat.format(amount)} $currency"
    }

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun generateInvoicePdf(
        context: Context,
        settings: WorkspaceSettings,
        invoice: Invoice
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val emerald = Color.parseColor("#064E3B")
        val gold = Color.parseColor("#B8860B")
        val textDark = Color.parseColor("#0F241D")
        val textMuted = Color.parseColor("#476359")
        val bgLight = Color.parseColor("#F4FAF7")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 11.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CDE0D8")
            strokeWidth = 1f
        }

        // Header banner
        fillPaint.color = emerald
        canvas.drawRect(0f, 0f, 595f, 108f, fillPaint)
        fillPaint.color = gold
        canvas.drawRect(0f, 108f, 595f, 113f, fillPaint)

        canvas.drawText(settings.companyName, 555f, 48f, titlePaint)
        val docLabel = if (invoice.parsedType == InvoiceType.SALE) "فاتورة مبيعات ضريبية" else "فاتورة مشتريات"
        canvas.drawText("$docLabel  |  رقم: ${invoice.invoiceNumber}", 555f, 74f, subtitlePaint)
        if (settings.phone.isNotBlank() || settings.address.isNotBlank()) {
            canvas.drawText("${settings.address}  ${settings.phone}".trim(), 555f, 94f, subtitlePaint)
        }

        // Meta card
        fillPaint.color = bgLight
        canvas.drawRoundRect(40f, 134f, 555f, 204f, 10f, 10f, fillPaint)
        val partyTitle = if (invoice.parsedType == InvoiceType.SALE) "العميل" else "المورد"
        canvas.drawText("$partyTitle: ${invoice.partyName}", 535f, 160f, boldPaint)
        canvas.drawText("التاريخ: ${formatDate(invoice.dateMillis)}", 535f, 184f, bodyPaint)
        canvas.drawText("طريقة الدفع: ${invoice.parsedPayment.arabicLabel}", 250f, 160f, bodyPaint)
        canvas.drawText("الحالة: ${invoice.parsedStatus.arabicLabel}", 250f, 184f, boldPaint)

        // Table header
        var y = 235f
        fillPaint.color = emerald
        canvas.drawRoundRect(40f, y - 20f, 555f, y + 10f, 6f, 6f, fillPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("الصنف", 540f, y, thPaint)
        canvas.drawText("الكمية", 290f, y, thPaint)
        canvas.drawText("سعر الوحدة", 205f, y, thPaint)
        canvas.drawText("الإجمالي", 110f, y, thPaint)

        y += 32f
        val lineItems = invoice.parsedLineItems
        lineItems.take(20).forEach { item ->
            canvas.drawText(item.productName, 540f, y, bodyPaint)
            canvas.drawText(numberFormat.format(item.qty), 290f, y, bodyPaint)
            canvas.drawText(numberFormat.format(item.unitPrice), 205f, y, bodyPaint)
            canvas.drawText(numberFormat.format(item.total), 110f, y, boldPaint)
            canvas.drawLine(40f, y + 8f, 555f, y + 8f, linePaint)
            y += 26f
        }

        // Totals box
        y += 18f
        fillPaint.color = bgLight
        canvas.drawRoundRect(40f, y, 310f, y + 132f, 10f, 10f, fillPaint)
        canvas.drawText("المجموع الفرعي: ${formatMoney(invoice.subtotal, settings.currency)}", 292f, y + 26f, bodyPaint)
        canvas.drawText("الخصم: ${formatMoney(invoice.discount, settings.currency)}", 292f, y + 50f, bodyPaint)
        canvas.drawText("الضريبة: ${formatMoney(invoice.taxAmount, settings.currency)}", 292f, y + 74f, bodyPaint)
        val totalPaint = Paint(boldPaint).apply { color = emerald; textSize = 13f }
        canvas.drawText("الإجمالي: ${formatMoney(invoice.totalAmount, settings.currency)}", 292f, y + 102f, totalPaint)
        val remainPaint = Paint(bodyPaint).apply { color = textMuted }
        canvas.drawText(
            "المدفوع: ${formatMoney(invoice.paidAmount, settings.currency)}  |  المتبقي: ${formatMoney(invoice.remainingAmount, settings.currency)}",
            292f,
            y + 122f,
            remainPaint
        )

        if (invoice.notes.isNotBlank()) {
            canvas.drawText("ملاحظات: ${invoice.notes}", 550f, y + 26f, bodyPaint)
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(40f, 790f, 555f, 790f, linePaint)
        canvas.drawText("تم الإنشاء بواسطة نظام المحاسب الذكي - ${formatDate(System.currentTimeMillis())}", 297f, 812f, footerPaint)

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "invoice_${invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun generateFinancialReportPdf(
        context: Context,
        settings: WorkspaceSettings,
        metrics: DashboardMetrics,
        statementTitle: String? = null,
        statementRows: List<StatementRow> = emptyList()
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val emerald = Color.parseColor("#064E3B")
        val gold = Color.parseColor("#B8860B")
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
        canvas.drawRect(0f, 0f, 595f, 96f, fillPaint)
        fillPaint.color = gold
        canvas.drawRect(0f, 96f, 595f, 100f, fillPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 19f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5"); textSize = 11f; textAlign = Paint.Align.RIGHT
        }
        val title = statementTitle ?: "التقرير المالي الشامل"
        canvas.drawText(settings.companyName, 555f, 44f, headerPaint)
        canvas.drawText("$title  |  بتاريخ: ${formatDate(System.currentTimeMillis())}", 555f, 72f, subPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F241D"); textSize = 11.5f; textAlign = Paint.Align.RIGHT
        }
        val boldPaint = Paint(bodyPaint).apply { isFakeBoldText = true; color = emerald }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CDE0D8"); strokeWidth = 1f }

        var y = 136f
        if (statementRows.isNotEmpty()) {
            canvas.drawText("حركة كشف الحساب", 555f, y, boldPaint)
            y += 22f
            canvas.drawText("التاريخ", 545f, y, boldPaint)
            canvas.drawText("البيان", 455f, y, boldPaint)
            canvas.drawText("مدين", 240f, y, boldPaint)
            canvas.drawText("دائن", 165f, y, boldPaint)
            canvas.drawText("الرصيد", 95f, y, boldPaint)
            canvas.drawLine(40f, y + 6f, 555f, y + 6f, linePaint)
            y += 24f
            statementRows.take(24).forEach { row ->
                canvas.drawText(formatDate(row.dateMillis), 545f, y, bodyPaint)
                canvas.drawText(row.description.take(28), 455f, y, bodyPaint)
                canvas.drawText(numberFormat.format(row.debit), 240f, y, bodyPaint)
                canvas.drawText(numberFormat.format(row.credit), 165f, y, bodyPaint)
                canvas.drawText(numberFormat.format(row.runningBalance), 95f, y, boldPaint)
                canvas.drawLine(40f, y + 6f, 555f, y + 6f, linePaint)
                y += 22f
            }
        } else {
            val rows = listOf(
                "إجمالي المبيعات" to formatMoney(metrics.totalSales, settings.currency),
                "إجمالي المشتريات" to formatMoney(metrics.totalPurchases, settings.currency),
                "الإيرادات الأخرى" to formatMoney(metrics.otherRevenues, settings.currency),
                "إجمالي المصروفات" to formatMoney(metrics.totalExpenses, settings.currency),
                "صافي الأرباح" to formatMoney(metrics.netProfit, settings.currency),
                "رصيد الصندوق (النقدي)" to formatMoney(metrics.cashboxBalance, settings.currency),
                "رصيد البنك" to formatMoney(metrics.bankBalance, settings.currency),
                "الذمم المدينة (لنا عند العملاء)" to formatMoney(metrics.receivables, settings.currency),
                "الذمم الدائنة (علينا للموردين)" to formatMoney(metrics.payables, settings.currency),
                "قيمة المخزون بالتكلفة" to formatMoney(metrics.inventoryValue, settings.currency),
                "عدد العملاء" to metrics.customerCount.toString(),
                "عدد الموردين" to metrics.supplierCount.toString(),
                "إجمالي سندات القبض" to formatMoney(metrics.totalReceiptVouchers, settings.currency),
                "إجمالي سندات الصرف" to formatMoney(metrics.totalPaymentVouchers, settings.currency)
            )
            rows.forEach { (label, value) ->
                fillPaint.color = if (label == "صافي الأرباح") Color.parseColor("#ECFDF5") else Color.WHITE
                canvas.drawRect(40f, y - 16f, 555f, y + 10f, fillPaint)
                canvas.drawText(label, 540f, y, bodyPaint)
                canvas.drawText(value, 180f, y, boldPaint)
                canvas.drawLine(40f, y + 10f, 555f, y + 10f, linePaint)
                y += 30f
            }
        }

        pdf.finishPage(page)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun generateCsvFile(
        context: Context,
        fileName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${fileName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.csv")
        // UTF-8 BOM ensures Excel opens Arabic text cleanly without encoding garble
        val content = buildString {
            append("\uFEFF")
            append(headers.joinToString(",") { escapeCsv(it) })
            append("\r\n")
            rows.forEach { row ->
                append(row.joinToString(",") { escapeCsv(it) })
                append("\r\n")
            }
        }
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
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

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
