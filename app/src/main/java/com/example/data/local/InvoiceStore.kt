package com.example.data.local

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.negmInvoicesDataStore by preferencesDataStore(name = "negm_invoices_prefs")

data class InvoiceRecord(
    val id: String,
    val invoiceNumber: String,
    val clientName: String,
    val category: String,
    val amount: Double,
    val currency: String = "EGP",
    val isPaid: Boolean = false,
    val createdEpochMs: Long = System.currentTimeMillis(),
    val notes: String = ""
)

class InvoiceStore(private val context: Context) {

    private object Keys {
        val INVOICES_JSON = stringPreferencesKey("invoices_json")
    }

    val invoicesFlow: Flow<List<InvoiceRecord>> = context.negmInvoicesDataStore.data.map { prefs ->
        decodeInvoicesJson(prefs[Keys.INVOICES_JSON].orEmpty())
    }

    suspend fun addInvoice(
        clientName: String,
        category: String,
        amount: Double,
        currency: String = "EGP",
        notes: String = ""
    ): InvoiceRecord {
        val record = InvoiceRecord(
            id = UUID.randomUUID().toString().take(12),
            invoiceNumber = "INV-${(1000..9999).random()}",
            clientName = clientName.trim().ifBlank { "عميل نجم نيوز" },
            category = category.trim().ifBlank { "تغطية إخبارية" },
            amount = amount.coerceAtLeast(0.0),
            currency = currency.trim().ifBlank { "EGP" },
            isPaid = false,
            createdEpochMs = System.currentTimeMillis(),
            notes = notes.trim()
        )
        context.negmInvoicesDataStore.edit { prefs ->
            val current = decodeInvoicesJson(prefs[Keys.INVOICES_JSON].orEmpty()).toMutableList()
            current.add(0, record)
            prefs[Keys.INVOICES_JSON] = encodeInvoicesJson(current)
        }
        return record
    }

    suspend fun togglePaid(invoiceId: String) {
        context.negmInvoicesDataStore.edit { prefs ->
            val current = decodeInvoicesJson(prefs[Keys.INVOICES_JSON].orEmpty()).map { item ->
                if (item.id == invoiceId) item.copy(isPaid = !item.isPaid) else item
            }
            prefs[Keys.INVOICES_JSON] = encodeInvoicesJson(current)
        }
    }

    suspend fun deleteInvoice(invoiceId: String) {
        context.negmInvoicesDataStore.edit { prefs ->
            val current = decodeInvoicesJson(prefs[Keys.INVOICES_JSON].orEmpty())
                .filterNot { it.id == invoiceId }
            prefs[Keys.INVOICES_JSON] = encodeInvoicesJson(current)
        }
    }

    suspend fun upsertInvoice(record: InvoiceRecord) {
        context.negmInvoicesDataStore.edit { prefs ->
            val current = decodeInvoicesJson(prefs[Keys.INVOICES_JSON].orEmpty())
                .filterNot { it.id == record.id }
                .toMutableList()
            current.add(0, record)
            prefs[Keys.INVOICES_JSON] = encodeInvoicesJson(current.sortedByDescending { it.createdEpochMs })
        }
    }

    suspend fun replaceAllFromCloud(records: List<InvoiceRecord>) {
        context.negmInvoicesDataStore.edit { prefs ->
            prefs[Keys.INVOICES_JSON] = encodeInvoicesJson(records.sortedByDescending { it.createdEpochMs })
        }
    }

    companion object {
        fun encodeInvoicesJson(records: List<InvoiceRecord>): String {
            val arr = JSONArray()
            records.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("id", rec.id)
                        put("invoiceNumber", rec.invoiceNumber)
                        put("clientName", rec.clientName)
                        put("category", rec.category)
                        put("amount", rec.amount)
                        put("currency", rec.currency)
                        put("isPaid", rec.isPaid)
                        put("createdEpochMs", rec.createdEpochMs)
                        put("notes", rec.notes)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeInvoicesJson(raw: String): List<InvoiceRecord> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            InvoiceRecord(
                                id = obj.optString("id"),
                                invoiceNumber = obj.optString("invoiceNumber"),
                                clientName = obj.optString("clientName"),
                                category = obj.optString("category"),
                                amount = obj.optDouble("amount", 0.0),
                                currency = obj.optString("currency", "EGP"),
                                isPaid = obj.optBoolean("isPaid", false),
                                createdEpochMs = obj.optLong("createdEpochMs", 0L),
                                notes = obj.optString("notes", "")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun csvEscape(value: String): String {
            val normalized = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
            return "\"${normalized.replace("\"", "\"\"")}\""
        }

        fun buildInvoicesCsv(records: List<InvoiceRecord>): String {
            val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
            return buildString {
                append('\uFEFF')
                appendLine("invoice_number,client_name,category,amount,currency,status,created_at,notes")
                records.forEach { rec ->
                    append(csvEscape(rec.invoiceNumber)).append(',')
                    append(csvEscape(rec.clientName)).append(',')
                    append(csvEscape(rec.category)).append(',')
                    append(String.format(Locale.US, "%.2f", rec.amount)).append(',')
                    append(csvEscape(rec.currency)).append(',')
                    append(if (rec.isPaid) "PAID" else "UNPAID").append(',')
                    append(csvEscape(dateFmt.format(Date(rec.createdEpochMs)))).append(',')
                    appendLine(csvEscape(rec.notes))
                }
            }
        }

        fun exportInvoicesCsv(
            context: Context,
            records: List<InvoiceRecord>,
            launchChooser: Boolean = true
        ): Result<File> = runCatching {
            require(records.isNotEmpty()) { "لا توجد فواتير مسجلة للتصدير." }
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())
            val outFile = File(sharedDir, "negm_invoices_$stamp.csv")
            outFile.writeText(buildInvoicesCsv(records), Charsets.UTF_8)
            if (launchChooser) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "NEGM NEWS Invoices (${records.size})")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(sendIntent, "تصدير سجل فواتير نجم نيوز")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
            outFile
        }
    }
}
