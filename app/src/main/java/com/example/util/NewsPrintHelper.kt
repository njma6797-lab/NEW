package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.local.InvoiceRecord
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NewsPrintHelper {
    private const val TAG = "NewsPrintHelper"

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    fun buildPrintableArticleHtml(
        article: NewsArticle,
        isEnglish: Boolean = article.languageCode == "en"
    ): String {
        val dir = if (isEnglish) "ltr" else "rtl"
        val lang = if (isEnglish) "en" else "ar"
        val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
            .format(Date(article.effectivePublishedMs().takeIf { it > 0L } ?: System.currentTimeMillis()))
        val bodyParagraphs = article.content
            .replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n") { "<p>${escapeHtml(it)}</p>" }

        val badgeHtml = if (article.breaking) {
            """<span class="breaking">${if (isEnglish) "BREAKING NEWS" else "خبر عاجل"}</span>"""
        } else ""

        return """
            <!DOCTYPE html>
            <html lang="$lang" dir="$dir">
            <head>
              <meta charset="utf-8" />
              <title>${escapeHtml(article.title)} - NEGM NEWS</title>
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Arial, sans-serif; color: #111827; margin: 28px; line-height: 1.75; }
                .header { border-bottom: 3px solid #C8102E; padding-bottom: 12px; margin-bottom: 18px; display: flex; justify-content: space-between; align-items: center; }
                .brand { font-size: 20px; font-weight: 800; color: #C8102E; }
                .sub { font-size: 12px; color: #4B5563; }
                .breaking { display: inline-block; background: #C8102E; color: #fff; font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 4px; margin-bottom: 8px; }
                h1 { font-size: 22px; margin: 6px 0 10px 0; color: #0F172A; }
                .meta { font-size: 12px; color: #475569; margin-bottom: 16px; border-bottom: 1px solid #E2E8F0; padding-bottom: 10px; }
                .summary { background: #F8FAFC; border-inline-start: 4px solid #C6933A; padding: 10px 14px; font-weight: 600; margin-bottom: 14px; }
                p { margin: 0 0 12px 0; font-size: 14px; }
                .footer { margin-top: 24px; padding-top: 10px; border-top: 1px solid #CBD5E1; font-size: 11px; color: #64748B; }
              </style>
            </head>
            <body>
              <div class="header">
                <div>
                  <div class="brand">NEGM NEWS | نجم نيوز</div>
                  <div class="sub">${if (isEnglish) "Verified Editorial Edition" else "النسخة التحريرية الموثقة للطباعة"}</div>
                </div>
                <div class="sub">$dateText</div>
              </div>
              $badgeHtml
              <h1>${escapeHtml(article.title)}</h1>
              <div class="meta">
                ${escapeHtml(article.categoryName)} • ${escapeHtml(article.sourceName.ifBlank { "NEGM NEWS" })} • $VERIFIED_JOURNALIST_NAME ✓
              </div>
              ${if (article.summary.isNotBlank() && article.summary.trim() != article.title.trim()) """<div class="summary">${escapeHtml(article.summary)}</div>""" else ""}
              $bodyParagraphs
              <div class="footer">
                ${escapeHtml(article.permanentLink())} • © NEGM NEWS
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun buildPrintableInvoiceHtml(
        invoices: List<InvoiceRecord>,
        isEnglish: Boolean = false
    ): String {
        val dir = if (isEnglish) "ltr" else "rtl"
        val total = invoices.sumOf { it.amount }
        val paidTotal = invoices.filter { it.isPaid }.sumOf { it.amount }
        val rows = invoices.joinToString("\n") { inv ->
            val statusLabel = if (inv.isPaid) {
                if (isEnglish) "Paid" else "مدفوعة"
            } else {
                if (isEnglish) "Pending" else "قيد التحصيل"
            }
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date(inv.createdEpochMs))
            """
                <tr>
                  <td>${escapeHtml(inv.invoiceNumber)}</td>
                  <td>${escapeHtml(inv.clientName)}</td>
                  <td>${escapeHtml(inv.category)}</td>
                  <td>${String.format(Locale.US, "%.2f", inv.amount)} ${escapeHtml(inv.currency)}</td>
                  <td>$statusLabel</td>
                  <td>$dateStr</td>
                </tr>
            """.trimIndent()
        }
        return """
            <!DOCTYPE html>
            <html dir="$dir">
            <head>
              <meta charset="utf-8" />
              <title>NEGM NEWS Invoices</title>
              <style>
                body { font-family: Arial, sans-serif; margin: 24px; color: #111827; }
                .head { border-bottom: 3px solid #C8102E; padding-bottom: 10px; margin-bottom: 16px; }
                h1 { margin: 0; color: #C8102E; font-size: 20px; }
                table { width: 100%; border-collapse: collapse; margin-top: 12px; font-size: 13px; }
                th, td { border: 1px solid #CBD5E1; padding: 8px; text-align: start; }
                th { background: #F1F5F9; }
                .totals { margin-top: 14px; font-weight: bold; }
              </style>
            </head>
            <body>
              <div class="head">
                <h1>NEGM NEWS | ${if (isEnglish) "Commercial Invoice Ledger" else "سجل فواتير شبكة نجم نيوز"}</h1>
                <div>${if (isEnglish) "Owner" else "المالك"}: $VERIFIED_JOURNALIST_NAME • njma6797@gmail.com</div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>${if (isEnglish) "Client" else "العميل"}</th>
                    <th>${if (isEnglish) "Service" else "البند"}</th>
                    <th>${if (isEnglish) "Amount" else "المبلغ"}</th>
                    <th>${if (isEnglish) "Status" else "الحالة"}</th>
                    <th>${if (isEnglish) "Date" else "التاريخ"}</th>
                  </tr>
                </thead>
                <tbody>$rows</tbody>
              </table>
              <div class="totals">
                ${if (isEnglish) "Total" else "الإجمالي"}: ${String.format(Locale.US, "%.2f", total)} |
                ${if (isEnglish) "Collected" else "المحصل"}: ${String.format(Locale.US, "%.2f", paidTotal)}
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun printArticle(
        context: Context,
        article: NewsArticle,
        isEnglish: Boolean = article.languageCode == "en"
    ): Boolean {
        val html = buildPrintableArticleHtml(article, isEnglish)
        val jobName = "NEGM_NEWS_${article.id.ifBlank { "article" }}"
        return printHtmlDocument(context, jobName, html)
    }

    fun printInvoiceLedger(
        context: Context,
        invoices: List<InvoiceRecord>,
        isEnglish: Boolean = false
    ): Boolean {
        val html = buildPrintableInvoiceHtml(invoices, isEnglish)
        return printHtmlDocument(context, "NEGM_NEWS_Invoices", html)
    }

    /** Generates a real A4 PDF file for the commercial invoice registry and returns it. */
    fun exportInvoicesPdf(
        context: Context,
        invoices: List<InvoiceRecord>,
        isEnglish: Boolean = false
    ): File? {
        if (invoices.isEmpty()) return null
        return runCatching {
            val doc = PdfDocument()
            val pageW = 595
            val pageH = 842
            val margin = 36f
            val rowHeight = 28f
            val maxRowsPerPage = 22

            val headerBarPaint = Paint().apply { color = Color.rgb(200, 16, 46) }
            val brandPaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.rgb(241, 245, 249)
                textSize = 10f
                isAntiAlias = true
            }
            val thBgPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
            val thPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val cellPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            val paidPaint = Paint(cellPaint).apply { color = Color.rgb(16, 185, 129); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val pendingPaint = Paint(cellPaint).apply { color = Color.rgb(217, 119, 6); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            val totalPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
            val chunks = invoices.chunked(maxRowsPerPage)
            val total = invoices.sumOf { it.amount }
            val collected = invoices.filter { it.isPaid }.sumOf { it.amount }

            chunks.forEachIndexed { pageIdx, rows ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas: Canvas = page.canvas

                // Top crimson broadcast header
                canvas.drawRect(0f, 0f, pageW.toFloat(), 74f, headerBarPaint)
                canvas.drawText(
                    if (isEnglish) "NEGM NEWS | Commercial Invoice Registry" else "NEGM NEWS | سجل الفواتير التجارية",
                    margin,
                    32f,
                    brandPaint
                )
                canvas.drawText(
                    "Owner: $VERIFIED_JOURNALIST_NAME • njma6797@gmail.com • $stamp • Page ${pageIdx + 1}/${chunks.size}",
                    margin,
                    54f,
                    subPaint
                )

                var y = 104f
                canvas.drawRect(margin, y, pageW - margin, y + 26f, thBgPaint)
                val colX = floatArrayOf(margin + 6f, margin + 88f, margin + 235f, margin + 350f, margin + 432f, margin + 492f)
                val headers = if (isEnglish) {
                    arrayOf("Invoice #", "Client", "Service", "Amount", "Status", "Date")
                } else {
                    arrayOf("الرقم", "العميل", "البند", "المبلغ", "الحالة", "التاريخ")
                }
                headers.forEachIndexed { i, h ->
                    canvas.drawText(h, colX[i], y + 17f, thPaint)
                }
                y += 26f

                rows.forEach { inv ->
                    val statusText = if (inv.isPaid) {
                        if (isEnglish) "Paid" else "مدفوعة"
                    } else {
                        if (isEnglish) "Pending" else "قيد التحصيل"
                    }
                    canvas.drawText(inv.invoiceNumber.take(12), colX[0], y + 18f, cellPaint)
                    canvas.drawText(inv.clientName.take(22), colX[1], y + 18f, cellPaint)
                    canvas.drawText(inv.category.take(18), colX[2], y + 18f, cellPaint)
                    canvas.drawText("${String.format(Locale.US, "%.2f", inv.amount)} ${inv.currency}", colX[3], y + 18f, cellPaint)
                    canvas.drawText(statusText, colX[4], y + 18f, if (inv.isPaid) paidPaint else pendingPaint)
                    canvas.drawText(dateFmt.format(Date(inv.createdEpochMs)), colX[5] - 18f, y + 18f, cellPaint)
                    y += rowHeight
                    canvas.drawLine(margin, y, pageW - margin, y, linePaint)
                }

                if (pageIdx == chunks.lastIndex) {
                    y += 26f
                    canvas.drawText(
                        "${if (isEnglish) "Total" else "الإجمالي"}: ${String.format(Locale.US, "%.2f", total)}   |   " +
                            "${if (isEnglish) "Collected" else "المحصّل"}: ${String.format(Locale.US, "%.2f", collected)}   |   " +
                            "${if (isEnglish) "Pending" else "المتبقي"}: ${String.format(Locale.US, "%.2f", (total - collected).coerceAtLeast(0.0))}",
                        margin,
                        y,
                        totalPaint
                    )
                }
                doc.finishPage(page)
            }

            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(dir, "NEGM_NEWS_Invoices_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()
            outFile
        }.onFailure {
            Log.w(TAG, "PDF export error: ${it.message}")
        }.getOrNull()
    }

    fun exportAndShareInvoicePdf(
        context: Context,
        invoices: List<InvoiceRecord>,
        isEnglish: Boolean = false
    ): File? {
        val file = exportInvoicesPdf(context, invoices, isEnglish) ?: return null
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "NEGM NEWS Commercial Invoice Registry")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                if (isEnglish) "Share or Save Invoice PDF" else "مشاركة أو حفظ ملف الفواتير PDF"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Log.w(TAG, "PDF share chooser error: ${it.message}")
        }
        return file
    }

    private fun printHtmlDocument(context: Context, jobName: String, html: String): Boolean {
        return runCatching {
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    val webView = WebView(context)
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            if (printManager != null) {
                                val adapter = view.createPrintDocumentAdapter(jobName)
                                printManager.print(
                                    jobName,
                                    adapter,
                                    PrintAttributes.Builder().build()
                                )
                            }
                        }
                    }
                    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
                }.onFailure {
                    Log.w(TAG, "Print WebView error: ${it.message}")
                }
            }
            true
        }.getOrDefault(false)
    }
}
