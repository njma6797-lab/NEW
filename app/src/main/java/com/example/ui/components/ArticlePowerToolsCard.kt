package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.NegmLocalExtrasStore
import com.example.data.model.NewsArticle
import com.example.ui.theme.LocalAppLanguage
import com.example.util.DateFormatters
import com.example.util.NegmAiHelper
import com.example.util.NegmCardImageGenerator
import kotlinx.coroutines.launch

private val JOURNALISM_GLOSSARY = mapOf(
    "التضخم" to "ارتفاع مستمر في المستوى العام للأسعار مما يقلل القوة الشرائية للعملة.",
    "الفائدة" to "تكلفة الاقتراض أو العائد على الودائع التي يحددها البنك المركزي.",
    "الناتج المحلي" to "إجمالي قيمة السلع والخدمات النهائية المنتجة داخل الدولة خلال فترة محددة.",
    "السيولة" to "قدرة السوق أو المؤسسة على توفير نقد جاهز لتغطية الالتزامات المالية فورًا.",
    "عجز الموازنة" to "تجاوز الإنفاق الحكومي لحجم الإيرادات العامة خلال سنة مالية.",
    "الذكاء الاصطناعي" to "أنظمة حاسوبية تحاكي قدرات بشرية مثل الفهم والتعلم والتحليل وتوليد النصوص.",
    "الاستثمار الأجنبي" to "تدفق رؤوس أموال من خارج الدولة لإنشاء أو تمويل مشروعات محلية.",
    "Inflation" to "Sustained rise in the general price level that reduces purchasing power.",
    "GDP" to "Total value of final goods and services produced inside a country in a period.",
    "Central Bank" to "The national monetary authority managing currency, inflation, and interest rates."
)

@Composable
fun ArticlePowerToolsCard(
    article: NewsArticle,
    extrasStore: NegmLocalExtrasStore,
    onReportError: (String) -> Unit,
    onOpenAuthorPage: (String) -> Unit = {},
    onOpenNextArticle: (() -> Unit)? = null,
    onMachineTranslated: (NegmAiHelper.TranslationResult) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = LocalAppLanguage.current == AppLanguage.EN

    var autoBullets by remember(article.id) { mutableStateOf<List<String>>(emptyList()) }
    var usedCloudSummary by remember(article.id) { mutableStateOf(false) }
    var summarizing by remember(article.id) { mutableStateOf(false) }
    var translating by remember(article.id) { mutableStateOf(false) }

    var reactions by remember(article.id) { mutableStateOf(extrasStore.getReactions(article.id)) }
    var myReaction by remember(article.id) { mutableStateOf(extrasStore.getUserReaction(article.id)) }
    var highlights by remember(article.id) { mutableStateOf(extrasStore.getHighlights(article.id)) }
    var newHighlight by remember(article.id) { mutableStateOf("") }
    var privateNote by remember(article.id) { mutableStateOf(extrasStore.getNote(article.id)) }
    var noteSaved by remember(article.id) { mutableStateOf(false) }
    var isReadLater by remember(article.id) { mutableStateOf(article.id in extrasStore.getReadLaterIds()) }

    var showReportDialog by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }
    var selectedGlossaryTerm by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(article.id) {
        extrasStore.recordRead(article.id, article.title, article.categoryName, article.imageUrl)
    }

    val matchedTerms = remember(article.content, article.title) {
        val hay = "${article.title} ${article.summary} ${article.content}"
        JOURNALISM_GLOSSARY.entries.filter { hay.contains(it.key, ignoreCase = true) }.map { it.key to it.value }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Source & Verification Status box (#55) + Last Updated (#57)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val badge = when (article.verificationStatus.lowercase()) {
                    "developing" -> if (isEn) "Developing Story" else "تحديث مستمر"
                    "checking" -> if (isEn) "Under Verification" else "قيد التحقق"
                    else -> if (isEn) "Verified Source" else "مصدر موثق"
                }
                Text(
                    "${if (isEn) "Source" else "المصدر"}: ${article.sourceName.ifBlank { "نجم نيوز" }}  •  $badge",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${if (isEn) "Reporter" else "الكاتب"}: ${article.verifiedJournalistDisplay()}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable { onOpenAuthorPage(article.verifiedJournalistDisplay()) }
                )
                val updMs = article.updatedAt?.toDate()?.time ?: article.effectivePublishedMs()
                if (updMs > 0) {
                    Text(
                        "${if (isEn) "Last Updated" else "آخر تحديث"}: ${DateFormatters.formatRelative(updMs, LocalAppLanguage.current)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (article.isMachineTranslated && !article.translationReviewed) {
                    Text(
                        if (isEn) "Machine Translation — Pending Editor Review" else "ترجمة آلية — قيد مراجعة التحرير",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Quick Action Chips: 3-Bullet Auto Summary (#53), Translate (#23), Quote PNG (#69), Article PNG (#70), Read Later (#83)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = {
                    if (!summarizing) {
                        summarizing = true
                        scope.launch {
                            val (pts, cloud) = NegmAiHelper.summarizeIn3Points(article.title, article.summary, article.content, isEn)
                            autoBullets = pts
                            usedCloudSummary = cloud
                            summarizing = false
                        }
                    }
                },
                label = { Text(if (summarizing) "..." else if (isEn) "3-Point Auto Summary" else "ملخص آلي (3 نقاط)") },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("detail_auto_summary_btn")
            )
            AssistChip(
                onClick = {
                    if (!translating) {
                        translating = true
                        scope.launch {
                            val target = if (article.languageCode == "en") "ar" else "en"
                            val res = NegmAiHelper.translateArticle(article.title, article.summary, article.content, target)
                            if (res != null) onMachineTranslated(res)
                            translating = false
                        }
                    }
                },
                label = { Text(if (translating) "..." else if (article.languageCode == "en") "ترجمة آلية للعربية" else "Machine Translate EN") },
                leadingIcon = { Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("detail_translate_btn")
            )
            AssistChip(
                onClick = {
                    scope.launch {
                        val quote = highlights.firstOrNull() ?: article.summary.ifBlank { article.title }
                        NegmCardImageGenerator.shareQuoteCard(
                            ctx, quote, "${article.sourceName} • ${article.verifiedJournalistDisplay()}", article.title
                        )
                    }
                },
                label = { Text(if (isEn) "Quote Card" else "صورة اقتباس") },
                leadingIcon = { Icon(Icons.Outlined.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {
                    scope.launch {
                        NegmCardImageGenerator.shareArticleCard(
                            ctx, article.title, article.categoryName, article.sourceName, article.imageUrl, article.permanentLink()
                        )
                    }
                },
                label = { Text(if (isEn) "Share Card" else "كارت مشاركة") },
                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = isReadLater,
                onClick = { isReadLater = extrasStore.toggleReadLater(article.id) },
                label = { Text(if (isReadLater) (if (isEn) "In Read Later" else "في اقرأ لاحقًا") else (if (isEn) "Read Later" else "اقرأ لاحقًا")) }
            )
        }

        // 3-Bullet Automated Summary display (#53)
        if (autoBullets.isNotEmpty()) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isEn) (if (usedCloudSummary) "Auto Summary (AI)" else "Auto Summary (Extractive)")
                        else (if (usedCloudSummary) "ملخص آلي (توليدي)" else "ملخص آلي (مستخلص من الخبر)"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    autoBullets.forEach { b ->
                        Text("• $b", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Event Timeline (#54)
        if (article.timelineNotes.isNotEmpty()) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isEn) "Event Timeline" else "الخط الزمني للحدث", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    article.timelineNotes.forEach { step ->
                        Text("▸ $step", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Corrections Log (#56)
        if (article.correctionsLog.isNotEmpty()) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (isEn) "Corrections Log" else "سجل التصحيحات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    article.correctionsLog.forEach { c ->
                        Text("• $c", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Glossary terms (#63)
        if (matchedTerms.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isEn) "Glossary:" else "مصطلحات:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterVertically))
                matchedTerms.forEach { pair ->
                    AssistChip(onClick = { selectedGlossaryTerm = pair }, label = { Text(pair.first) })
                }
            }
        }

        // Reactions (#93)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("like", if (isEn) "Like" else "إعجاب", reactions["like"] ?: 0),
                Triple("important", if (isEn) "Important" else "مهم", reactions["important"] ?: 0),
                Triple("agree", if (isEn) "Agree" else "أوافق", reactions["agree"] ?: 0),
                Triple("surprising", if (isEn) "Surprising" else "مفاجئ", reactions["surprising"] ?: 0)
            ).forEach { (key, label, count) ->
                FilterChip(
                    selected = myReaction == key,
                    onClick = {
                        reactions = extrasStore.toggleReaction(article.id, key)
                        myReaction = extrasStore.getUserReaction(article.id)
                    },
                    label = { Text("$label ($count)") },
                    modifier = Modifier.testTag("reaction_chip_$key")
                )
            }
        }

        // Highlights (#67) & Private Notes (#68)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isEn) "Highlights & Private Note" else "تظليلات وملاحظاتي الخاصة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newHighlight,
                        onValueChange = { newHighlight = it },
                        singleLine = true,
                        placeholder = { Text(if (isEn) "Paste excerpt to highlight..." else "أضف جملة لتظليلها وحفظها...") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (newHighlight.isNotBlank()) {
                            extrasStore.addHighlight(article.id, newHighlight)
                            highlights = extrasStore.getHighlights(article.id)
                            newHighlight = ""
                        }
                    }) { Text(if (isEn) "Pin" else "تظليل") }
                }
                highlights.forEach { hl ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("“$hl”", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            extrasStore.removeHighlight(article.id, hl)
                            highlights = extrasStore.getHighlights(article.id)
                        }) { Text("×") }
                    }
                }
                OutlinedTextField(
                    value = privateNote,
                    onValueChange = { privateNote = it; noteSaved = false },
                    label = { Text(if (isEn) "Private note (device only)" else "ملاحظة خاصة (محفوظة على جهازك)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showReportDialog = true }) {
                        Text(if (isEn) "Report Error" else "الإبلاغ عن خطأ بالخبر", color = MaterialTheme.colorScheme.primary)
                    }
                    Button(onClick = { extrasStore.saveNote(article.id, privateNote); noteSaved = true }) {
                        Text(if (noteSaved) (if (isEn) "Saved" else "تم الحفظ") else (if (isEn) "Save Note" else "حفظ الملاحظة"))
                    }
                }
            }
        }

        // Next Article quick swipe/jump (#74)
        if (onOpenNextArticle != null) {
            OutlinedButton(onClick = onOpenNextArticle, modifier = Modifier.fillMaxWidth()) {
                Text(if (isEn) "Next Story →" else "الخبر التالي ←")
            }
        }
    }

    selectedGlossaryTerm?.let { (term, def) ->
        AlertDialog(
            onDismissRequest = { selectedGlossaryTerm = null },
            title = { Text(term, fontWeight = FontWeight.Bold) },
            text = { Text(def) },
            confirmButton = { TextButton(onClick = { selectedGlossaryTerm = null }) { Text(if (isEn) "Close" else "إغلاق") } }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(if (isEn) "Report Error in Article" else "الإبلاغ عن خطأ في الخبر") },
            text = {
                OutlinedTextField(
                    value = reportText,
                    onValueChange = { reportText = it },
                    placeholder = { Text(if (isEn) "Describe the correction needed..." else "اشرح الخطأ المطلوب تصحيحه...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (reportText.isNotBlank()) onReportError(reportText.trim())
                    reportText = ""
                    showReportDialog = false
                }) { Text(if (isEn) "Send" else "إرسال") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text(if (isEn) "Cancel" else "إلغاء") } }
        )
    }
}
