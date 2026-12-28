package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import com.example.data.model.AuthUserSession
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmGold
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmWhite
import com.example.util.ShareHelper

@Composable
fun NegmApiPortalScreen(
    session: AuthUserSession?,
    apiKey: String,
    initialSiteName: String,
    initialDomain: String,
    isSaving: Boolean,
    previewArticles: List<NewsArticle>,
    onLoadExistingKey: () -> Unit,
    onGenerateOrSaveKey: (siteName: String, allowedDomain: String, regenerate: Boolean) -> Unit,
    onRequestSignIn: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalNegmStrings.current.isEnglish
    var siteName by remember(initialSiteName) { mutableStateOf(initialSiteName) }
    var allowedDomain by remember(initialDomain) { mutableStateOf(initialDomain) }

    LaunchedEffect(session?.uid) {
        if (session != null) onLoadExistingKey()
    }

    val effectiveKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
    val widgetSnippet = """<script src="$DEEP_LINK_HOST/embed.js" data-negm-key="$effectiveKey" data-limit="6" data-theme="dark" data-cat="all" async></script>"""
    val restEndpoint = "https://firestore.googleapis.com/v1/projects/gen-lang-client-0743326320/databases/(default)/documents:runQuery"
    val jsFetchSnippet = """<script src="$DEEP_LINK_HOST/embed.js" async></script>
<script>
  window.addEventListener("load", async () => {
    const items = await window.NEGM_NES.fetchArticles({
      key: "$effectiveKey",
      limit: 6,
      category: "all"
    });
    console.log(items); // كل خبر معه imageUrl + attributionHtml + sourceUrl
  });
</script>"""
    val attributionHtml = """<a href="$DEEP_LINK_HOST" target="_blank" rel="noopener noreferrer">المصدر: شبكة نجم نيوز • $VERIFIED_JOURNALIST_NAME</a>"""

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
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
                        Column {
                            Text(
                                text = if (isEn) "NEGM_NES Free News API" else "واجهة NEGM_NES المجانية لنقل الأخبار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isEn) "Fast live feed • Branded watermark • Verified backlink" else "نقل سريع مباشر • صور مختومة بالشعار • توثيق الرابط للمصدر",
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmLiveEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (isEn) {
                            "Registered members get a free NEGM_NES key to display live NEGM NEWS articles and photos at full quality on any website or blog, automatically stamped with the NEGM NEWS watermark and source attribution link."
                        } else {
                            "يحصل كل مستخدم مسجل مجاناً على مفتاح API مخصص باسم NEGM_NES لعرض الأخبار والصور بنفس الجودة وبسرعة عالية في موقعه أو مدونته، وتُعرض تلقائياً مختومة بشعار نجم نيوز ورابط المصدر الأصلي Mohamed negm ✓."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                            text = if (isEn) "Sign in to issue your free NEGM_NES key" else "سجّل دخولك أولاً لإصدار مفتاح NEGM_NES المجاني",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = onRequestSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("negm_api_sign_in_btn")
                        ) {
                            Text(if (isEn) "Sign In / Register Free" else "تسجيل الدخول / حساب مجاني", color = NegmWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Registered User Key Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, NegmLiveEmerald.copy(alpha = 0.65f)),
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
                            text = if (isEn) "Your Personal NEGM_NES Key" else "مفتاح NEGM_NES المخصص لحسابك",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            color = Color(0xFF060911),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (apiKey.isNotBlank()) NegmLiveEmerald else Color.Gray.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (apiKey.isNotBlank()) apiKey else (if (isEn) "Click generate below to issue key" else "اضغط «توليد المفتاح» لإصدار مفتاحك"),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (apiKey.isNotBlank()) NegmNeonCyan else Color.LightGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("negm_api_key_value")
                                )
                                if (apiKey.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            ShareHelper.copyPlainText(context, "NEGM_NES API Key", apiKey)
                                            onFeedback(if (isEn) "NEGM_NES key copied!" else "تم نسخ مفتاح NEGM_NES!")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("negm_api_copy_key_btn")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Copy" else "نسخ")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = siteName,
                            onValueChange = { siteName = it },
                            label = { Text(if (isEn) "Website / Blog Name (optional)" else "اسم موقعك أو مدونتك (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = allowedDomain,
                            onValueChange = { allowedDomain = it },
                            label = { Text(if (isEn) "Domain (e.g. myblog.com)" else "نطاق الموقع (مثال: myblog.com)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onGenerateOrSaveKey(siteName, allowedDomain, apiKey.isBlank()) },
                                enabled = !isSaving,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("negm_api_generate_btn")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(Modifier.size(16.dp), color = NegmWhite, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = Color(0xFF05130E), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (apiKey.isBlank()) {
                                            if (isEn) "Issue Free Key" else "توليد المفتاح مجاناً"
                                        } else {
                                            if (isEn) "Save Details" else "حفظ البيانات"
                                        },
                                        color = Color(0xFF05130E),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (apiKey.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onGenerateOrSaveKey(siteName, allowedDomain, true) },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("negm_api_regen_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Regenerate" else "تجديد")
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val url = "$DEEP_LINK_HOST/api.html" + if (apiKey.isNotBlank()) "?key=${Uri.encode(apiKey)}" else ""
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("negm_api_open_portal_btn")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "Open Live Web Tester & Docs" else "فتح صفحة التجربة الحية والتوثيق الكامل")
                        }
                    }
                }
            }

            // Copyable Code Snippets
            ApiSnippetBox(
                title = if (isEn) "1) Drop-in HTML Widget (Recommended • Auto Watermark & Link)" else "1) كود التضمين الجاهز لموقعك (مختوم بالشعار والرابط تلقائياً)",
                code = widgetSnippet,
                copyTag = "negm_api_copy_widget_btn",
                onCopy = {
                    ShareHelper.copyPlainText(context, "NEGM_NES Widget", widgetSnippet)
                    onFeedback(if (isEn) "Widget embed code copied!" else "تم نسخ كود التضمين الجاهز!")
                }
            )
            ApiSnippetBox(
                title = if (isEn) "2) JavaScript JSON API (window.NEGM_NES.fetchArticles)" else "2) استدعاء البيانات السريع عبر JavaScript JSON",
                code = jsFetchSnippet,
                copyTag = "negm_api_copy_js_btn",
                onCopy = {
                    ShareHelper.copyPlainText(context, "NEGM_NES JS", jsFetchSnippet)
                    onFeedback(if (isEn) "JS API snippet copied!" else "تم نسخ كود JavaScript بنجاح!")
                }
            )
            ApiSnippetBox(
                title = if (isEn) "3) Direct Cloud REST Endpoint" else "3) رابط السحابة المباشر (REST API)",
                code = restEndpoint,
                copyTag = "negm_api_copy_rest_btn",
                onCopy = {
                    ShareHelper.copyPlainText(context, "NEGM_NES REST URL", restEndpoint)
                    onFeedback(if (isEn) "REST endpoint copied!" else "تم نسخ رابط REST API!")
                }
            )
            ApiSnippetBox(
                title = if (isEn) "4) Required Attribution Tag" else "4) توثيق المصدر الإلزامي (يظهر تلقائياً في الويدجت)",
                code = attributionHtml,
                copyTag = "negm_api_copy_attr_btn",
                onCopy = {
                    ShareHelper.copyPlainText(context, "NEGM NEWS Attribution", attributionHtml)
                    onFeedback(if (isEn) "Attribution tag copied!" else "تم نسخ رابط توثيق المصدر!")
                }
            )

            // Live Watermarked Preview Card
            val sample = previewArticles.firstOrNull { it.imageUrl.startsWith("http") } ?: previewArticles.firstOrNull()
            if (sample != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "Live Syndicated Card Preview (Watermarked)" else "معاينة حية لكيف يظهر الخبر والصورة المختومة في موقعك",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmGold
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
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                        )
                                    )
                            )
                            Surface(
                                color = NegmCrimson.copy(alpha = 0.92f),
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

            // Step-by-step usage guide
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
                        text = if (isEn) "How to Use NEGM_NES (Quick Guide)" else "شرح الاستخدام السريع (خطوة بخطوة)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    val steps = if (isEn) listOf(
                        "1. Sign in with your free account and tap 'Issue Free Key'.",
                        "2. Copy snippet #1 (HTML Widget) and paste it anywhere in your site, WordPress Custom HTML block, or Blogger gadget.",
                        "3. You can customize data-limit (1–20), data-theme ('dark' or 'light'), and data-cat ('all', 'breaking', 'economy', 'tech', 'sports', 'world').",
                        "4. Articles load instantly with a 60-second smart cache, full-quality images carrying the NEGM NEWS signature, and a direct backlink to the original story."
                    ) else listOf(
                        "1. سجّل دخولك بحسابك المجاني واضغط «توليد المفتاح مجاناً» للحصول على مفتاح NEGM_NES الخاص بك.",
                        "2. انسخ كود التضمين رقم (1) وضعه في موقعك أو قالب WordPress (عنصر HTML مخصص) أو Blogger.",
                        "3. يمكنك تعديل عدد الأخبار data-limit (من 1 إلى 20) والوضع data-theme (dark أو light) والقسم data-cat (all أو breaking أو economy أو tech أو sports أو world).",
                        "4. تُجلب الأخبار بسرعة فائقة مع ذاكرة مؤقتة 60 ثانية، وتظهر الصور بجودتها الأصلية مختومة بشعار NEGM NEWS ومعها رابط المصدر الأصلي تلقائياً."
                    )
                    steps.forEach { line ->
                        Text(text = line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiSnippetBox(
    title: String,
    code: String,
    copyTag: String,
    onCopy: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = NegmNeonCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag(copyTag)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("نسخ")
                }
            }
            Surface(
                color = Color(0xFF070B14),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = code,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
