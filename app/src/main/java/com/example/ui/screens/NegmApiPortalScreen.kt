package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.model.AuthUserSession
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NegmApiKeyConfig
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.ui.components.negmBounceGlow
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmGold
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmWhite
import com.example.util.ShareHelper
import java.io.File

private fun accentHexColor(accent: String): Color = when (accent) {
    "cyan" -> NegmNeonCyan
    "emerald" -> NegmLiveEmerald
    "gold" -> NegmGold
    else -> NegmCrimson
}

private fun layoutLabel(layout: String, isEn: Boolean): String = when (layout) {
    "list" -> if (isEn) "List" else "قائمة"
    "ticker" -> if (isEn) "Ticker Bar" else "شريط عاجل"
    else -> if (isEn) "Cards Grid" else "بطاقات"
}

@Composable
fun NegmApiPortalScreen(
    session: AuthUserSession?,
    apiKey: String,
    initialSiteName: String,
    initialDomain: String,
    isSaving: Boolean,
    previewArticles: List<NewsArticle>,
    apiKeys: List<NegmApiKeyConfig> = emptyList(),
    onLoadExistingKey: () -> Unit,
    onGenerateOrSaveKey: (siteName: String, allowedDomain: String, regenerate: Boolean) -> Unit,
    onSaveKeyConfig: (config: NegmApiKeyConfig, regenerate: Boolean) -> Unit = { cfg, regen ->
        onGenerateOrSaveKey(cfg.label, cfg.allowedDomain, regen)
    },
    onToggleKeyActive: (NegmApiKeyConfig) -> Unit = {},
    onDeleteKey: (String) -> Unit = {},
    onRequestSignIn: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalNegmStrings.current.isEnglish

    val effectiveKeys = remember(apiKeys, apiKey, initialSiteName, initialDomain) {
        if (apiKeys.isNotEmpty()) apiKeys
        else if (apiKey.isNotBlank()) listOf(
            NegmApiKeyConfig(
                id = "legacy_primary",
                apiKey = apiKey,
                label = initialSiteName.ifBlank { if (isEn) "Primary Key" else "المفتاح الرئيسي" },
                allowedDomain = initialDomain
            )
        ) else emptyList()
    }

    var editingKeyId by remember { mutableStateOf("") }
    var editingApiKey by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf(initialSiteName.ifBlank { if (isEn) "Main Feed" else "واجهة الأخبار الرئيسية" }) }
    var domainInput by remember { mutableStateOf(initialDomain) }
    var selectedCategory by remember { mutableStateOf("all") }
    var selectedLimit by remember { mutableIntStateOf(20) }
    var selectedTheme by remember { mutableStateOf("dark") }
    var selectedLayout by remember { mutableStateOf("grid") }
    var selectedAccent by remember { mutableStateOf("crimson") }
    var selectedRefresh by remember { mutableIntStateOf(60) }
    var showSummary by remember { mutableStateOf(true) }
    var activeSnippetTab by remember { mutableStateOf("demo") }
    var webViewPreviewConfig by remember { mutableStateOf<NegmApiKeyConfig?>(null) }
    var generatedPackConfig by remember { mutableStateOf<NegmApiKeyConfig?>(null) }
    var awaitingCreatedKey by remember { mutableStateOf(false) }
    var knownKeyIdsBeforeCreate by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun loadConfigIntoEditor(cfg: NegmApiKeyConfig) {
        editingKeyId = cfg.id
        editingApiKey = cfg.apiKey
        labelInput = cfg.label
        domainInput = cfg.allowedDomain
        selectedCategory = cfg.defaultCategory
        selectedLimit = cfg.defaultLimit.coerceIn(1, NegmApiKeyConfig.MAX_ARTICLES_PER_MINUTE)
        selectedTheme = cfg.defaultTheme
        selectedLayout = cfg.layoutMode
        selectedAccent = cfg.accentColor
        selectedRefresh = cfg.refreshSec
        showSummary = cfg.showSummary
    }

    fun resetEditorForNewKey() {
        editingKeyId = ""
        editingApiKey = ""
        labelInput = if (isEn) "Custom Key #${effectiveKeys.size + 1}" else "مفتاح مخصص #${effectiveKeys.size + 1}"
        domainInput = ""
        selectedCategory = "all"
        selectedLimit = 20
        selectedTheme = "dark"
        selectedLayout = "grid"
        selectedAccent = "cyan"
        selectedRefresh = 60
        showSummary = true
    }

    LaunchedEffect(session?.uid) {
        if (session != null) onLoadExistingKey()
    }

    LaunchedEffect(effectiveKeys) {
        if (awaitingCreatedKey) {
            val newlyCreated = effectiveKeys.firstOrNull { it.id !in knownKeyIdsBeforeCreate }
                ?: effectiveKeys.firstOrNull()
            if (newlyCreated != null) {
                loadConfigIntoEditor(newlyCreated)
                generatedPackConfig = newlyCreated
                activeSnippetTab = "demo"
                awaitingCreatedKey = false
            }
        } else if (editingKeyId.isBlank() && editingApiKey.isBlank() && effectiveKeys.isNotEmpty()) {
            loadConfigIntoEditor(effectiveKeys.first())
        }
    }

    val draftConfig = remember(
        editingKeyId, editingApiKey, labelInput, domainInput, selectedCategory,
        selectedLimit, selectedTheme, selectedLayout, selectedAccent, selectedRefresh, showSummary
    ) {
        NegmApiKeyConfig(
            id = editingKeyId,
            apiKey = editingApiKey.ifBlank { apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" } },
            label = labelInput.trim().ifBlank { if (isEn) "My NEGM_NES Key" else "مفتاح نجم نيوز" },
            allowedDomain = domainInput.trim(),
            defaultCategory = selectedCategory,
            defaultLimit = selectedLimit.coerceIn(1, NegmApiKeyConfig.MAX_ARTICLES_PER_MINUTE),
            defaultTheme = selectedTheme,
            layoutMode = selectedLayout,
            accentColor = selectedAccent,
            showSummary = showSummary,
            refreshSec = selectedRefresh,
            active = true
        )
    }

    val activeAccentColor = accentHexColor(selectedAccent)
    fun shareAiPrompt(cfg: NegmApiKeyConfig) {
        val prompt = cfg.buildAiBuilderPrompt()
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "NEGM_NES API — ${cfg.label}")
                putExtra(Intent.EXTRA_TEXT, prompt)
            }
            context.startActivity(Intent.createChooser(send, if (isEn) "Send to AI / Share" else "إرسال للذكاء الاصطناعي / مشاركة"))
        }.onFailure {
            ShareHelper.copyPlainText(context, "NEGM_NES AI Prompt", prompt)
            onFeedback(if (isEn) "AI prompt copied to clipboard!" else "تم نسخ البرومبت للحافظة!")
        }
    }

    val snippetCode = when (activeSnippetTab) {
        "ticker" -> draftConfig.buildTickerSnippet()
        "js" -> draftConfig.buildJsFetchSnippet()
        "demo" -> draftConfig.buildStandaloneDemoHtml(previewArticles)
        "ai" -> draftConfig.buildAiBuilderPrompt()
        else -> draftConfig.buildWidgetSnippet()
    }

    fun exportDemoHtmlFile(cfg: NegmApiKeyConfig) {
        val html = cfg.buildStandaloneDemoHtml(previewArticles)
        runCatching {
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(sharedDir, "negm_nes_demo.html")
            outFile.writeText(html, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "NEGM_NES Demo — ${cfg.label}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, if (isEn) "Export Demo HTML" else "تصدير ملف HTML تجريبي"))
            onFeedback(if (isEn) "Demo HTML ready to save or share!" else "تم تجهيز ملف HTML التجريبي للمشاركة أو الحفظ!")
        }.onFailure {
            ShareHelper.copyPlainText(context, "NEGM_NES Demo HTML", html)
            onFeedback(if (isEn) "Full Demo HTML copied to clipboard!" else "تم نسخ كود HTML التجريبي الكامل للحافظة!")
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Header
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.3.dp, NegmNeonCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("negm_api_hero_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = NegmNeonCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = NegmNeonCyan,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "NEGM_NES Multi-Key Studio v3.0" else "استوديو NEGM_NES متعدد المفاتيح v3.0",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isEn) "Prefix NS_ • Up to 50 articles/min • Verified Attribution" else "بداية المفتاح NS_ • حتى 50 خبر/دقيقة حقيقي • توقيع موثق",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF047857),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (isEn) {
                            "Create multiple unique NS_NEGM_NES_ keys capable of fetching up to 50 deduplicated live news articles per minute. Entering a domain is 100% optional."
                        } else {
                            "أنشئ عدة مفاتيح فريدة تبدأ بـ NS_ وبمعرّف NEGM_NES، مع قدرة جلب حقيقية تصل إلى 50 خبراً في الدقيقة بدون تكرار، وإدخال رابط الموقع اختياري تماماً."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val demoBtnInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                val keyParam = draftConfig.apiKey.takeIf { (it.startsWith("NS_") || it.startsWith("NEGM_NES_")) && !it.contains("YOUR_KEY") }
                                val url = "$DEEP_LINK_HOST/demo-api.html" + (keyParam?.let { "?key=${Uri.encode(it)}" } ?: "")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            interactionSource = demoBtnInteraction,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(NegmNeonCyan, 10.dp, interactionSource = demoBtnInteraction)
                                .testTag("negm_api_open_demo_btn")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Live Demo HTML" else "صفحة التجربة الحية", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val portalInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = {
                                val keyParam = draftConfig.apiKey.takeIf { (it.startsWith("NS_") || it.startsWith("NEGM_NES_")) && !it.contains("YOUR_KEY") }
                                val url = "$DEEP_LINK_HOST/api.html" + (keyParam?.let { "?key=${Uri.encode(it)}" } ?: "")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            interactionSource = portalInteraction,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(NegmGold, 10.dp, interactionSource = portalInteraction)
                                .testTag("negm_api_open_portal_btn")
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Docs & Speed" else "التوثيق والسرعة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (session == null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NegmCrimson.copy(alpha = 0.10f)),
                    border = BorderStroke(1.dp, NegmCrimson),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isEn) "Sign in to issue unlimited free NEGM_NES keys" else "سجّل دخولك أولاً لإنشاء وإدارة مفاتيح NEGM_NES المجانية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val signInInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onRequestSignIn,
                            interactionSource = signInInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .negmBounceGlow(NegmCrimson, 10.dp, interactionSource = signInInteraction)
                                .testTag("negm_api_sign_in_btn")
                        ) {
                            Text(if (isEn) "Sign In / Register Free" else "تسجيل الدخول / حساب مجاني", color = NegmWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Saved Keys List
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("negm_api_keys_list_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) "Your NEGM_NES Keys (${effectiveKeys.size})" else "مفاتيح NEGM_NES الخاصة بك (${effectiveKeys.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val newKeyInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { resetEditorForNewKey() },
                                interactionSource = newKeyInteraction,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .negmBounceGlow(NegmLiveEmerald, 999.dp, interactionSource = newKeyInteraction)
                                    .testTag("negm_api_new_key_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "New Key" else "مفتاح جديد", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (effectiveKeys.isEmpty()) {
                            Text(
                                text = if (isEn) "No keys created yet. Configure settings below and tap Create." else "لم تُنشئ أي مفتاح بعد. خصّص الإعدادات بالأسفل واضغط «إنشاء مفتاح جديد».",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            effectiveKeys.forEach { item ->
                                val isSelected = editingKeyId == item.id
                                val itemAccent = accentHexColor(item.accentColor)
                                Surface(
                                    color = if (isSelected) itemAccent.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.4.dp else 0.8.dp,
                                        color = if (isSelected) itemAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("api_key_item_${item.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(itemAccent)
                                                )
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                color = if (item.active) NegmLiveEmerald.copy(alpha = 0.18f) else NegmCrimson.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = if (item.active) (if (isEn) "Active" else "مفعّل") else (if (isEn) "Paused" else "متوقف"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (item.active) NegmLiveEmerald else NegmCrimson,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            color = Color(0xFF070B14),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = item.apiKey,
                                                fontFamily = FontFamily.Monospace,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = NegmNeonCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                append(layoutLabel(item.layoutMode, isEn))
                                                append(" • ")
                                                append(item.defaultCategory)
                                                append(" • ")
                                                append("${item.defaultLimit} / 50")
                                                append(" • ")
                                                append(if (item.defaultTheme == "light") (if (isEn) "Light" else "نهاري") else (if (isEn) "Dark" else "ليلي"))
                                                if (item.allowedDomain.isNotBlank()) {
                                                    append(" • ${item.allowedDomain}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    generatedPackConfig = item
                                                    webViewPreviewConfig = item
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.testTag("api_key_run_${item.id}")
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF041F16), modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isEn) "Run Live" else "تشغيل ومعاينة", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF041F16))
                                            }
                                            Button(
                                                onClick = {
                                                    ShareHelper.copyPlainText(context, "NEGM_NES AI Prompt", item.buildAiBuilderPrompt())
                                                    onFeedback(if (isEn) "AI prompt copied! Paste it into Gemini/ChatGPT." else "تم نسخ برومبت مواصفات الـ API للذكاء الاصطناعي!")
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = NegmGold),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF1A1002), modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isEn) "Send to AI" else "للذكاء الاصطناعي", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1A1002))
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    ShareHelper.copyPlainText(context, item.label, item.apiKey)
                                                    onFeedback(if (isEn) "Key copied!" else "تم نسخ المفتاح!")
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isEn) "Key" else "نسخ المفتاح", fontSize = 11.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    ShareHelper.copyPlainText(context, "${item.label} Widget", item.buildWidgetSnippet())
                                                    onFeedback(if (isEn) "Embed code copied!" else "تم نسخ كود التضمين!")
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isEn) "Embed" else "الكود", fontSize = 11.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { loadConfigIntoEditor(item) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isEn) "Edit" else "تعديل", fontSize = 11.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { onToggleKeyActive(item) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(
                                                    if (item.active) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (item.active) (if (isEn) "Pause" else "إيقاف") else (if (isEn) "Resume" else "تفعيل"), fontSize = 11.sp)
                                            }
                                            if (item.id != "legacy_primary") {
                                                TextButton(
                                                    onClick = { onDeleteKey(item.id) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = NegmCrimson, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(2.dp))
                                                    Text(if (isEn) "Delete" else "حذف", color = NegmCrimson, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Create / Edit Key Form
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, activeAccentColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("negm_api_key_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (editingKeyId.isBlank()) {
                                if (isEn) "Create New NEGM_NES Key" else "إنشاء مفتاح NEGM_NES جديد"
                            } else {
                                if (isEn) "Edit Key Settings" else "تعديل إعدادات المفتاح المختار"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )

                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = { labelInput = it.take(80) },
                            label = { Text(if (isEn) "Key Label (e.g. Economy Widget)" else "مسمى المفتاح (مثال: ويدجت الاقتصاد أو شريط عاجل)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("negm_api_label_input")
                        )
                        OutlinedTextField(
                            value = domainInput,
                            onValueChange = { domainInput = it.take(160) },
                            label = { Text(if (isEn) "Website Domain (optional — not required)" else "نطاق الموقع (اختياري — ليس إجبارياً)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("negm_api_domain_input")
                        )

                        // Layout Mode Selector
                        Text(
                            text = if (isEn) "Widget Layout Mode" else "نمط العرض (Widget Layout)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf("grid", "list", "ticker").forEach { mode ->
                                FilterChip(
                                    selected = selectedLayout == mode,
                                    onClick = { selectedLayout = mode },
                                    label = { Text(layoutLabel(mode, isEn)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeAccentColor,
                                        selectedLabelColor = NegmWhite
                                    )
                                )
                            }
                        }

                        // Category Selector
                        Text(
                            text = if (isEn) "Default Category" else "القسم الافتراضي",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            val cats = listOf(
                                "all" to (if (isEn) "All" else "الكل"),
                                "breaking" to (if (isEn) "Breaking" else "عاجل"),
                                "politics" to (if (isEn) "Politics" else "سياسة"),
                                "economy" to (if (isEn) "Economy" else "اقتصاد"),
                                "tech" to (if (isEn) "Tech" else "تكنولوجيا"),
                                "sports" to (if (isEn) "Sports" else "رياضة"),
                                "world" to (if (isEn) "World" else "عالم")
                            )
                            cats.forEach { (id, name) ->
                                FilterChip(
                                    selected = selectedCategory == id,
                                    onClick = { selectedCategory = id },
                                    label = { Text(name) }
                                )
                            }
                        }

                        // Accent Color & Theme Row
                        Text(
                            text = if (isEn) "Accent Glow & Theme" else "لون التوهج والوضع",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf("crimson" to "أحمر", "cyan" to "سيان", "emerald" to "زمردي", "gold" to "ذهبي").forEach { (acc, arName) ->
                                val col = accentHexColor(acc)
                                FilterChip(
                                    selected = selectedAccent == acc,
                                    onClick = { selectedAccent = acc },
                                    label = { Text(if (isEn) acc.replaceFirstChar { it.uppercase() } else arName) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                        )
                                    }
                                )
                            }
                            listOf("dark" to (if (isEn) "Dark" else "ليلي"), "light" to (if (isEn) "Light" else "نهاري")).forEach { (th, label) ->
                                FilterChip(
                                    selected = selectedTheme == th,
                                    onClick = { selectedTheme = th },
                                    label = { Text(label) }
                                )
                            }
                        }

                        // Limit & Auto-Refresh Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = if (isEn) "Limit (max 50/min):" else "العدد (حتى 50/د):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            listOf(10, 20, 30, 50).forEach { n ->
                                FilterChip(
                                    selected = selectedLimit == n,
                                    onClick = { selectedLimit = n },
                                    label = { Text("$n") }
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Auto-Refresh:" else "تحديث:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            listOf(0 to (if (isEn) "Off" else "يدوي"), 60 to "60ث", 120 to "2د", 300 to "5د").forEach { (sec, lbl) ->
                                FilterChip(
                                    selected = selectedRefresh == sec,
                                    onClick = { selectedRefresh = sec },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) "Show article summary in widget" else "إظهار ملخص الخبر داخل الويدجت",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(checked = showSummary, onCheckedChange = { showSummary = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val saveInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    val isNew = editingKeyId.isBlank()
                                    if (isNew) {
                                        knownKeyIdsBeforeCreate = effectiveKeys.map { it.id }.toSet()
                                        awaitingCreatedKey = true
                                    } else {
                                        generatedPackConfig = draftConfig
                                    }
                                    onSaveKeyConfig(
                                        draftConfig.copy(
                                            id = editingKeyId,
                                            apiKey = if (isNew) "" else editingApiKey
                                        ),
                                        isNew
                                    )
                                },
                                enabled = !isSaving,
                                interactionSource = saveInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .negmBounceGlow(NegmLiveEmerald, 10.dp, interactionSource = saveInteraction)
                                    .testTag("negm_api_generate_btn")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(Modifier.size(16.dp), color = NegmWhite, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = Color(0xFF05130E), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (editingKeyId.isBlank()) {
                                            if (isEn) "Create Key" else "إنشاء المفتاح مجاناً"
                                        } else {
                                            if (isEn) "Save Settings" else "حفظ الإعدادات"
                                        },
                                        color = Color(0xFF05130E),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (editingKeyId.isNotBlank()) {
                                val regenInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = { onSaveKeyConfig(draftConfig, true) },
                                    enabled = !isSaving,
                                    interactionSource = regenInteraction,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .negmBounceGlow(NegmNeonCyan, 10.dp, interactionSource = regenInteraction)
                                        .testTag("negm_api_regen_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Rotate" else "تجديد")
                                }
                            }
                        }
                    }
                }
            }

            // Snippet Switcher + Export Demo HTML
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "demo" to (if (isEn) "Demo HTML + Specs" else "HTML تجريبي ومواصفات"),
                            "ai" to (if (isEn) "AI Builder Prompt" else "برومبت الذكاء الاصطناعي"),
                            "widget" to (if (isEn) "HTML Widget" else "كود الويدجت"),
                            "ticker" to (if (isEn) "Ticker Bar" else "الشريط العاجل"),
                            "js" to "JS JSON"
                        ).forEach { (id, lbl) ->
                            FilterChip(
                                selected = activeSnippetTab == id,
                                onClick = { activeSnippetTab = id },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeAccentColor,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("negm_api_tab_$id")
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFF070B14),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = snippetCode,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                            maxLines = 16,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val copyInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                ShareHelper.copyPlainText(context, "NEGM_NES Code", snippetCode)
                                onFeedback(if (isEn) "Code copied!" else "تم نسخ الكود بنجاح!")
                            },
                            interactionSource = copyInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = activeAccentColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(activeAccentColor, 10.dp, interactionSource = copyInteraction)
                                .testTag("negm_api_copy_widget_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Copy Code" else "نسخ الكود", color = NegmWhite, fontWeight = FontWeight.Bold)
                        }
                        val exportInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = { exportDemoHtmlFile(draftConfig) },
                            interactionSource = exportInteraction,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(NegmNeonCyan, 10.dp, interactionSource = exportInteraction)
                                .testTag("negm_api_export_demo_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Export Demo HTML" else "تصدير HTML تجريبي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val runInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { webViewPreviewConfig = draftConfig },
                            interactionSource = runInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(NegmLiveEmerald, 10.dp, interactionSource = runInteraction)
                                .testTag("negm_api_run_in_app_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF05130E), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Run Inside App" else "تشغيل ومعاينة داخل التطبيق", color = Color(0xFF05130E), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val aiInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { shareAiPrompt(draftConfig) },
                            interactionSource = aiInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .negmBounceGlow(NegmGold, 10.dp, interactionSource = aiInteraction)
                                .testTag("negm_api_send_ai_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF1A1002), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Send to AI" else "إرسال للذكاء الاصطناعي", color = Color(0xFF1A1002), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Live Watermarked Preview Card
            val sample = previewArticles.firstOrNull { it.imageUrl.startsWith("http") } ?: previewArticles.firstOrNull()
            if (sample != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, activeAccentColor.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "Live Watermarked Preview (${layoutLabel(selectedLayout, true)})" else "معاينة حية للشعار والتوقيع (${layoutLabel(selectedLayout, false)})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = activeAccentColor
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A0E18))
                        ) {
                            AsyncImage(
                                model = sample.imageUrl,
                                contentDescription = sample.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.74f))
                                        )
                                    )
                            )
                            Surface(
                                color = activeAccentColor.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "NEGM NEWS • نجم نيوز",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = sample.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NegmWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = NegmNeonCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = "المصدر: نجم نيوز • $VERIFIED_JOURNALIST_NAME — negmnews.web.app",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NegmNeonCyan
                            )
                        }
                    }
                }
            }

            // Step-by-step Guide
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isEn) "Quick Start & Power Features" else "شرح الاستخدام والمزايا الجديدة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    val steps = if (isEn) listOf(
                        "1. Create multiple named keys — one for each section, blog, or widget (no domain required).",
                        "2. Choose between Cards Grid, Editorial List, or embeddable Neon Breaking Ticker Bar.",
                        "3. Pick your accent glow (Crimson, Cyan, Emerald, Gold) and Auto-Refresh interval (60s–5m).",
                        "4. Tap 'Export Demo HTML' to get a standalone test page ready to open in any browser."
                    ) else listOf(
                        "1. أنشئ أكثر من مفتاح بمسمى مخصص لكل قسم أو موقع أو تجربة (بدون اشتراط إدخال رابط).",
                        "2. اختر نمط العرض المناسب: بطاقات أخبار، قائمة تحريرية، أو شريط أخبار عاجل متوهج.",
                        "3. خصّص لون التوهج (أحمر، سيان، زمردي، ذهبي) والتحديث التلقائي المباشر (كل دقيقة إلى 5 دقائق).",
                        "4. اضغط «تصدير HTML تجريبي» لتحصل على صفحة كاملة جاهزة للتشغيل الفوري في أي متصفح."
                    )
                    steps.forEach { line ->
                        Text(text = line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Automatic Post-Creation Demo Pack Dialog
    val readyPack = generatedPackConfig
    if (readyPack != null && webViewPreviewConfig == null) {
        Dialog(onDismissRequest = { generatedPackConfig = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, NegmLiveEmerald),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("negm_api_created_pack_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Your Key & Demo HTML Ready!" else "تم إنشاء المفتاح وصفحة HTML التجريبية جاهزة!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmLiveEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { generatedPackConfig = null }) {
                            Icon(Icons.Default.Close, contentDescription = if (isEn) "Close" else "إغلاق")
                        }
                    }
                    Surface(
                        color = Color(0xFF060911),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = readyPack.apiKey,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NegmNeonCyan,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = if (isEn) {
                            "Inside the generated HTML you get your key, full usage specs, live ticker, and watermarked news feed. Run it directly inside the app or send the prompt to any AI to build a site like it."
                        } else {
                            "ملف HTML التجريبي جاهز وبداخله مفتاحك ومواصفات الاستخدام كاملة والشريط العاجل والأخبار المختومة. شغّله الآن داخل التطبيق أو ابعته للذكاء الاصطناعي ليعملك موقعاً شبيهاً!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { webViewPreviewConfig = readyPack },
                        colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("negm_pack_run_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF05130E))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Run & Preview Inside App" else "تشغيل ومعاينة الصفحة داخل التطبيق", color = Color(0xFF05130E), fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = { shareAiPrompt(readyPack) },
                        colors = ButtonDefaults.buttonColors(containerColor = NegmGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("negm_pack_send_ai_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF1A1002))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Send Prompt + HTML to AI" else "إرسال للذكاء الاصطناعي ليعملك شبهه", color = Color(0xFF1A1002), fontWeight = FontWeight.ExtraBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ShareHelper.copyPlainText(context, "NEGM_NES Demo HTML", readyPack.buildStandaloneDemoHtml(previewArticles))
                                onFeedback(if (isEn) "Full Demo HTML copied!" else "تم نسخ كود HTML التجريبي الكامل!")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Copy HTML" else "نسخ HTML")
                        }
                        OutlinedButton(
                            onClick = { exportDemoHtmlFile(readyPack) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Save .html" else "حفظ .html")
                        }
                    }
                }
            }
        }
    }

    // Full-screen In-App WebView Live Runner Dialog
    val previewCfg = webViewPreviewConfig
    if (previewCfg != null) {
        NegmApiDemoWebViewDialog(
            config = previewCfg,
            previewArticles = previewArticles,
            isEn = isEn,
            onCopyHtml = {
                ShareHelper.copyPlainText(context, "NEGM_NES Demo HTML", previewCfg.buildStandaloneDemoHtml(previewArticles))
                onFeedback(if (isEn) "Demo HTML copied!" else "تم نسخ كود HTML التجريبي!")
            },
            onSendToAi = { shareAiPrompt(previewCfg) },
            onExportFile = { exportDemoHtmlFile(previewCfg) },
            onDismiss = { webViewPreviewConfig = null }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun NegmApiDemoWebViewDialog(
    config: NegmApiKeyConfig,
    previewArticles: List<NewsArticle>,
    isEn: Boolean,
    onCopyHtml: () -> Unit,
    onSendToAi: () -> Unit,
    onExportFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val demoHtml = remember(config, previewArticles) { config.buildStandaloneDemoHtml(previewArticles) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("negm_api_webview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = Color(0xFF0A1F44), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Live Demo Preview — ${config.label}" else "معاينة تشغيل حية — ${config.label}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = config.apiKey,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmNeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = if (isEn) "Close" else "إغلاق", tint = NegmWhite)
                            Spacer(Modifier.width(2.dp))
                            Text(if (isEn) "Close" else "إغلاق", color = NegmWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSendToAi,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmGold),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF1A1002), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Send to AI" else "إرسال للذكاء الاصطناعي", color = Color(0xFF1A1002), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCopyHtml,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Copy HTML" else "نسخ HTML")
                    }
                    OutlinedButton(
                        onClick = onExportFile,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Export .html" else "تصدير .html")
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = WebViewClient()
                            loadDataWithBaseURL(DEEP_LINK_HOST + "/", demoHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        if (webView.tag != demoHtml.hashCode()) {
                            webView.tag = demoHtml.hashCode()
                            webView.loadDataWithBaseURL(DEEP_LINK_HOST + "/", demoHtml, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}
