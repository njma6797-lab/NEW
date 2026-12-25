package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.example.ui.components.NegmNewsImage
import com.example.ui.theme.LocalAppLanguage
import com.example.util.DateFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicOrAuthorPageScreen(
    mode: String, // "topic" | "author" | "archive"
    queryValue: String,
    articles: List<NewsArticle>,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onBack: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var selectedDateKey by remember { mutableStateOf("") }

    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val filtered = remember(mode, queryValue, articles, selectedDateKey) {
        when (mode) {
            "author" -> articles.filter {
                it.verifiedJournalistDisplay().equals(queryValue, ignoreCase = true) ||
                    it.authorName.contains(queryValue, ignoreCase = true)
            }
            "topic" -> articles.filter {
                it.title.contains(queryValue, ignoreCase = true) ||
                    it.summary.contains(queryValue, ignoreCase = true) ||
                    it.tags.any { t -> t.contains(queryValue, ignoreCase = true) }
            }
            else -> articles.filter { a ->
                selectedDateKey.isBlank() || dateFmt.format(Date(a.effectivePublishedMs())) == selectedDateKey
            }
        }
    }

    val availableDates = remember(articles) {
        articles.mapNotNull { a -> a.effectivePublishedMs().takeIf { it > 0 }?.let { dateFmt.format(Date(it)) } }
            .distinct().sortedDescending().take(20)
    }

    val titleText = when (mode) {
        "author" -> queryValue
        "topic" -> "#$queryValue"
        else -> if (isEn) "News Archive by Date" else "الأرشيف بالتاريخ"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                actions = {
                    if (mode == "author" || mode == "topic") {
                        TextButton(onClick = onToggleFollow) {
                            Text(if (isFollowed) (if (isEn) "Following" else "متابَع") else (if (isEn) "Follow" else "متابعة"))
                        }
                    }
                }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mode == "archive" && availableDates.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedDateKey.isBlank(), onClick = { selectedDateKey = "" }, label = { Text(if (isEn) "All Dates" else "كل التواريخ") })
                        availableDates.take(3).forEach { dk ->
                            FilterChip(selected = selectedDateKey == dk, onClick = { selectedDateKey = dk }, label = { Text(dk) })
                        }
                    }
                }
            }
            item {
                Text(
                    if (isEn) "${filtered.size} articles" else "${filtered.size} خبر",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(filtered, key = { "${mode}_${it.id}" }) { art ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenArticle(art) }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(art.categoryName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(art.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(DateFormatters.formatRelative(art.effectivePublishedMs(), LocalAppLanguage.current), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    NegmNewsImage(imageUrl = art.imageUrl, contentDescription = art.title, showWatermarkChip = false, modifier = Modifier.size(84.dp, 64.dp))
                }
                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorialPolicyScreen(onBack: () -> Unit) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEn) "Editorial & Corrections Policy" else "سياسة التحرير والتصحيح", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { pad ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val sections = if (isEn) listOf(
                "Verification Standards" to "Every story published on NEGM NEWS names its source and verification status (Verified / Under Verification / Developing).",
                "Corrections Policy" to "When a factual error is identified, we update the story immediately and append a dated entry in the Corrections Log.",
                "Automated Content Disclosure" to "Any machine-translated text is labeled 'Machine Translation' and any automated summary is labeled 'Auto Summary' pending editorial review.",
                "Independence & Submissions" to "Reader news tips submitted via 'Send Your News' are held in moderation and reviewed by editors before publication."
            ) else listOf(
                "معايير التحقق والمصادر" to "يُذكر المصدر وحالة التأكيد (موثق / قيد التحقق / تحديث مستمر) بوضوح داخل كل خبر منشور في نجم نيوز.",
                "سياسة التصحيح" to "عند رصد أي خطأ معلوماتي أو تحريري، يتم تصحيح النص فورًا وتدوين التعديل بتاريخ واضح داخل سجل التصحيحات أسفل الخبر.",
                "الإفصاح عن المحتوى الآلي" to "أي نص مترجم آليًا يُوسم بعبارة «ترجمة آلية»، وأي ملخص آلي يُوسم بعبارة «ملخص آلي» ويُراجع من هيئة التحرير.",
                "مساهمات القرّاء والاستقلالية" to "الأخبار المرسلة عبر «ابعت خبرك» تخضع لمراجعة تحريرية كاملة قبل النشر ولا تُنشر تلقائيًا."
            )
            items(sections) { (heading, body) ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
