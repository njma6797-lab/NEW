package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceRecord
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalNegmStrings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.Switch
import com.example.ui.theme.LocalNeonEffectsEnabled
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.util.NewsPrintHelper
import com.example.util.ShareHelper
import com.example.util.SplitVideoClip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioToolsScreen(
    invoices: List<InvoiceRecord> = emptyList(),
    isCloudSyncingInvoices: Boolean = false,
    isOwnerCloudSynced: Boolean = false,
    isSplittingVideo: Boolean = false,
    videoSplitProgress: Pair<Int, Int>? = null,
    splitVideoClips: List<SplitVideoClip> = emptyList(),
    onPickAndSplitVideo: (Uri) -> Unit = {},
    onPickAndSplitVideoOverlay: ((Uri, Boolean, String) -> Unit)? = null,
    onClearSplitClips: () -> Unit = {},
    onAddInvoice: (clientName: String, category: String, amount: Double, currency: String, notes: String) -> Unit = { _, _, _, _, _ -> },
    onToggleInvoicePaid: (String) -> Unit = {},
    onDeleteInvoice: (String) -> Unit = {},
    onExportInvoicesCsv: () -> Unit = {},
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalNegmStrings.current
    val isEn = strings.isEnglish
    val neonOn = LocalNeonEffectsEnabled.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var watermarkOverlayEnabled by remember { mutableStateOf(true) }
    var overlayHeadlineInput by remember { mutableStateOf("") }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (onPickAndSplitVideoOverlay != null) {
                onPickAndSplitVideoOverlay(uri, watermarkOverlayEnabled, overlayHeadlineInput)
            } else {
                onPickAndSplitVideo(uri)
            }
        }
    }

    var clientInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var currencyInput by remember { mutableStateOf("EGP") }
    var notesInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("studio_tools_screen")
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = if (isEn) "15s Video Splitter" else "تقسيم الفيديو 15 ث",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    icon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                    modifier = Modifier.testTag("studio_tab_video_splitter")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = if (isEn) "Invoice Registry (${invoices.size})" else "سجل الفواتير (${invoices.size})",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                    modifier = Modifier.testTag("studio_tab_invoices")
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = NegmCrimson)
                                    Text(
                                        text = if (isEn) "Split Any Video into 15-Second Stories & Reels" else "تقسيم الفيديو إلى مقاطع 15 ثانية للريلز والواتساب",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isEn) {
                                        "Pick any video safely via Android Photo Picker without storage permissions. Each MP4 segment is trimmed to at most 15 seconds for WhatsApp Status, Reels, and TikTok."
                                    } else {
                                        "اختر أي فيديو من جهازك بأمان وبدون أذونات تخزين ليتم تقسيمه فورياً إلى مقاطع MP4 مدة كل منها 15 ثانية جاهزة للنشر على واتساب وريلز وتيك توك."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEn) "Branded Logo & Breaking Bar Cover" else "إضافة شعار نجم نيوز وشريط عاجل",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isEn) "Generates a 1080×1920 newsroom cover per 15s clip" else "إنشاء غلاف إخباري 1080×1920 بالشعار لكل مقطع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = watermarkOverlayEnabled,
                                        onCheckedChange = { watermarkOverlayEnabled = it },
                                        modifier = Modifier.testTag("studio_watermark_overlay_switch")
                                    )
                                }
                                if (watermarkOverlayEnabled) {
                                    OutlinedTextField(
                                        value = overlayHeadlineInput,
                                        onValueChange = { overlayHeadlineInput = it },
                                        label = { Text(if (isEn) "Breaking Headline Overlay (optional)" else "عنوان الشريط العاجل على الغلاف (اختياري)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_overlay_headline_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    enabled = !isSplittingVideo,
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_pick_video_btn")
                                ) {
                                    Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Choose Video to Split (<=15s)" else "اختيار فيديو للتقسيم (15 ثانية)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (isSplittingVideo) {
                                    val progressPair = videoSplitProgress
                                    val frac = if (progressPair != null && progressPair.second > 0) {
                                        progressPair.first.toFloat() / progressPair.second.toFloat()
                                    } else 0f
                                    LinearProgressIndicator(
                                        progress = { frac.coerceIn(0f, 1f) },
                                        color = NegmCrimson,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = if (progressPair != null) {
                                            if (isEn) "Splitting segment ${progressPair.first} of ${progressPair.second}..."
                                            else "جاري تقسيم الجزء ${progressPair.first} من ${progressPair.second}..."
                                        } else {
                                            if (isEn) "Processing video..." else "جاري معالجة الفيديو..."
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NegmGoldAccent
                                    )
                                }

                                if (splitVideoClips.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onClearSplitClips,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isEn) "Clear Generated Clips" else "مسح المقاطع المقسمة")
                                    }
                                }
                            }
                        }
                    }

                    if (splitVideoClips.isEmpty() && !isSplittingVideo) {
                        item {
                            EmptyNewsState(
                                title = if (isEn) "No 15s segments yet" else "لا توجد مقاطع مقسمة بعد",
                                subtitle = if (isEn) "Tap Choose Video above to slice long footage into <=15s broadcast clips." else "اضغط «اختيار فيديو للتقسيم» بالأعلى لتحويل أي فيديو طويل إلى مقاطع 15 ثانية."
                            )
                        }
                    } else {
                        items(splitVideoClips, key = { "clip_${it.index}_${it.file.name}" }) { clip ->
                            val sec = ((clip.durationMs + 500L) / 1000L).coerceIn(1L, 15L)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("split_clip_card_${clip.index}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) {
                                                "Part ${clip.index} / ${clip.totalCount}"
                                            } else {
                                                "الجزء ${clip.index} من ${clip.totalCount}"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Surface(
                                            color = NegmLiveEmerald.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) "$sec sec MP4" else "$sec ثانية MP4",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmLiveEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                ShareHelper.shareMediaFileToPlatform(
                                                    context = context,
                                                    uri = clip.uri,
                                                    mimeType = "video/mp4",
                                                    caption = "NEGM NEWS • جزء ${clip.index}/${clip.totalCount}",
                                                    targetPackage = "com.whatsapp"
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(strings.shareWhatsApp, color = NegmWhite, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ShareHelper.shareMediaFileToPlatform(
                                                    context = context,
                                                    uri = clip.uri,
                                                    mimeType = "video/mp4",
                                                    caption = "NEGM NEWS • جزء ${clip.index}/${clip.totalCount}",
                                                    targetPackage = "com.facebook.katana"
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (isEn) "Facebook" else "فيسبوك")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ShareHelper.shareMediaFileToPlatform(
                                                    context = context,
                                                    uri = clip.uri,
                                                    mimeType = "video/mp4",
                                                    caption = "NEGM NEWS • جزء ${clip.index}/${clip.totalCount}",
                                                    targetPackage = null
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = strings.share, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    val posterUri = clip.posterUri
                                    if (posterUri != null) {
                                        OutlinedButton(
                                            onClick = {
                                                ShareHelper.shareMediaFileToPlatform(
                                                    context = context,
                                                    uri = posterUri,
                                                    mimeType = "image/jpeg",
                                                    caption = overlayHeadlineInput.ifBlank { "NEGM NEWS • غلاف الجزء ${clip.index}/${clip.totalCount}" },
                                                    targetPackage = null
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("split_clip_cover_btn_${clip.index}")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isEn) "Share Branded Newsroom Cover (JPG)" else "مشاركة غلاف نجم نيوز بالشعار (JPG)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val totalAmount = invoices.sumOf { it.amount }
                val collectedAmount = invoices.filter { it.isPaid }.sumOf { it.amount }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeaderRow(
                                    title = if (isEn) "Register Commercial Invoice" else "تسجيل فاتورة جديدة",
                                    badge = "${invoices.size}"
                                )
                                Surface(
                                    color = (if (isOwnerCloudSynced) NegmNeonEmerald else NegmGoldAccent).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.9.dp, (if (isOwnerCloudSynced) NegmNeonEmerald else NegmGoldAccent).copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("invoices_cloud_sync_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = null,
                                            tint = if (isOwnerCloudSynced) NegmNeonEmerald else NegmGoldAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = when {
                                                isCloudSyncingInvoices -> if (isEn) "Syncing owner invoices..." else "جاري مزامنة فواتير المالك..."
                                                isOwnerCloudSynced -> if (isEn) "Owner Cloud Sync Active" else "مزامنة سحابية نشطة (للمالك فقط)"
                                                else -> if (isEn) "Saved Locally on Device" else "محفوظة محلياً على الجهاز"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOwnerCloudSynced) NegmNeonEmerald else NegmGoldAccent
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = clientInput,
                                    onValueChange = { clientInput = it },
                                    label = { Text(if (isEn) "Client / Sponsor Name" else "اسم العميل أو الجهة") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_client_input")
                                )
                                OutlinedTextField(
                                    value = categoryInput,
                                    onValueChange = { categoryInput = it },
                                    label = { Text(if (isEn) "Service / Ad Campaign" else "نوع الخدمة أو البند الإعلاني") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_category_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = amountInput,
                                        onValueChange = { amountInput = it },
                                        label = { Text(if (isEn) "Amount" else "المبلغ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("invoice_amount_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf("EGP", "USD", "SAR").forEach { curr ->
                                            FilterChip(
                                                selected = currencyInput == curr,
                                                onClick = { currencyInput = curr },
                                                label = { Text(curr) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NegmSapphire,
                                                    selectedLabelColor = NegmWhite
                                                )
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = notesInput,
                                    onValueChange = { notesInput = it },
                                    label = { Text(if (isEn) "Notes (optional)" else "ملاحظات (اختياري)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val parsed = amountInput.trim().toDoubleOrNull()
                                        if (parsed == null || parsed <= 0.0) {
                                            onFeedback(
                                                if (isEn) "Enter a valid invoice amount" else "أدخل مبلغاً صحيحاً للفاتورة"
                                            )
                                        } else {
                                            onAddInvoice(clientInput, categoryInput, parsed, currencyInput, notesInput)
                                            clientInput = ""
                                            categoryInput = ""
                                            amountInput = ""
                                            notesInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_add_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isEn) "Save Invoice to Ledger" else "تسجيل الفاتورة في السجل",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isEn) "Total: ${String.format(Locale.US, "%.2f", totalAmount)}" else "الإجمالي: ${String.format(Locale.US, "%.2f", totalAmount)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (isEn) "Collected: ${String.format(Locale.US, "%.2f", collectedAmount)}" else "المحصّل: ${String.format(Locale.US, "%.2f", collectedAmount)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NegmLiveEmerald,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (invoices.isEmpty()) {
                                                onFeedback(if (isEn) "No invoices to print" else "لا توجد فواتير للطباعة")
                                            } else {
                                                NewsPrintHelper.printInvoiceLedger(context, invoices, isEn)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("invoice_print_btn")
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = strings.printArticle, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEn) "Print Ledger" else "طباعة الفواتير")
                                    }
                                    OutlinedButton(
                                        onClick = onExportInvoicesCsv,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("invoice_export_csv_btn")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEn) "Export CSV" else "تصدير CSV")
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (invoices.isEmpty()) {
                                            onFeedback(if (isEn) "No invoices to export" else "لا توجد فواتير لتصدير PDF")
                                        } else {
                                            val file = NewsPrintHelper.exportAndShareInvoicePdf(context, invoices, isEn)
                                            onFeedback(
                                                if (file != null) {
                                                    if (isEn) "PDF invoice registry exported successfully" else "تم تصدير سجل الفواتير بصيغة PDF بنجاح"
                                                } else {
                                                    if (isEn) "Could not generate PDF file" else "تعذر إنشاء ملف PDF للفواتير"
                                                }
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invoice_export_pdf_btn")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Export Registry as PDF" else "تصدير سجل الفواتير مباشرة PDF",
                                        color = NegmWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (invoices.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = if (isEn) "No invoices registered yet" else "لا توجد فواتير مسجلة بعد",
                                subtitle = if (isEn) "Use the form above to record ad deals and print or export CSV reports." else "سجّل الفواتير من النموذج بالأعلى لمتابعة المدفوعات والطباعة."
                            )
                        }
                    } else {
                        items(invoices, key = { it.id }) { inv ->
                            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date(inv.createdEpochMs))
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (inv.isPaid) NegmLiveEmerald.copy(alpha = 0.55f) else NegmGoldAccent.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_item_${inv.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${inv.invoiceNumber} • ${inv.clientName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${inv.category} • $dateFmt",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (inv.notes.isNotBlank()) {
                                            Text(
                                                text = inv.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${String.format(Locale.US, "%.2f", inv.amount)} ${inv.currency}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (inv.isPaid) NegmLiveEmerald else NegmGoldAccent
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        FilterChip(
                                            selected = inv.isPaid,
                                            onClick = { onToggleInvoicePaid(inv.id) },
                                            leadingIcon = {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                            },
                                            label = {
                                                Text(
                                                    if (inv.isPaid) (if (isEn) "Paid" else "مدفوعة")
                                                    else (if (isEn) "Pending" else "قيد التحصيل")
                                                )
                                            }
                                        )
                                        IconButton(onClick = { onDeleteInvoice(inv.id) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = if (isEn) "Delete invoice" else "حذف الفاتورة",
                                                tint = NegmCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
