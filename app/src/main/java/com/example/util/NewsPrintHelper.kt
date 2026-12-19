package com.example.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.local.InvoiceRecord
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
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
