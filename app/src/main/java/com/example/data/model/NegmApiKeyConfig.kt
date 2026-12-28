package com.example.data.model

/**
 * Per-key configuration for a registered user's free NEGM_NES syndication API key.
 * Each user can own multiple named keys with distinct layout, category, accent, and refresh settings.
 * Entering a website domain is completely optional.
 */
data class NegmApiKeyConfig(
    val id: String = "",
    val apiKey: String = "",
    val label: String = "المفتاح الرئيسي",
    val allowedDomain: String = "",
    val defaultCategory: String = "all",
    val defaultLimit: Int = 6,
    val defaultTheme: String = "dark",
    val layoutMode: String = "grid",
    val accentColor: String = "crimson",
    val showSummary: Boolean = true,
    val refreshSec: Int = 120,
    val active: Boolean = true
) {
    fun buildWidgetSnippet(): String {
        val safeKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
        val refreshAttr = if (refreshSec > 0) " data-refresh=\"$refreshSec\"" else ""
        val summaryAttr = if (showSummary) "1" else "0"
        return """<script src="$DEEP_LINK_HOST/embed.js" data-negm-key="$safeKey" data-limit="$defaultLimit" data-theme="$defaultTheme" data-cat="$defaultCategory" data-layout="$layoutMode" data-accent="$accentColor" data-summary="$summaryAttr"$refreshAttr async></script>"""
    }

    fun buildTickerSnippet(): String {
        val safeKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
        val refreshAttr = if (refreshSec > 0) refreshSec else 120
        return """<script src="$DEEP_LINK_HOST/embed.js" data-negm-key="$safeKey" data-limit="10" data-theme="$defaultTheme" data-cat="$defaultCategory" data-layout="ticker" data-accent="$accentColor" data-refresh="$refreshAttr" async></script>"""
    }

    fun buildJsFetchSnippet(): String {
        val safeKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
        return """<script src="$DEEP_LINK_HOST/embed.js" async></script>
<script>
  window.addEventListener("load", async () => {
    const res = await window.NEGM_NES.fetchArticlesWithMeta({
      key: "$safeKey",
      limit: $defaultLimit,
      category: "$defaultCategory"
    });
    console.log("Speed:", res.latencyMs + "ms", "Items:", res.items);
  });
</script>"""
    }

    fun buildStandaloneDemoHtml(): String {
        val safeKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
        val safeLabel = label.ifBlank { "نجم نيوز" }
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        val bg = if (defaultTheme == "light") "#f1f5f9" else "#060911"
        val cardBg = if (defaultTheme == "light") "#ffffff" else "#0e1424"
        val fg = if (defaultTheme == "light") "#0f172a" else "#f8fafc"
        val muted = if (defaultTheme == "light") "#475569" else "#94a3b8"
        val border = if (defaultTheme == "light") "rgba(15,23,42,.15)" else "rgba(148,163,184,.26)"
        val accentHex = when (accentColor) {
            "cyan" -> "#00e5ff"
            "emerald" -> "#10b981"
            "gold" -> "#f59e0b"
            else -> "#e11d48"
        }
        val refreshLabel = if (refreshSec > 0) "كل $refreshSec ثانية" else "يدوي"
        return """<!doctype html>
<!--
  NEGM_NES Free News Syndication API v2.0 — Standalone Demo Page
  Key: $safeKey
  Label: $safeLabel
  Script: $DEEP_LINK_HOST/embed.js
  Layouts: grid | list | ticker
  Accents: crimson | cyan | emerald | gold
  Categories: all | breaking | politics | economy | tech | sports | world
  Auto-refresh: data-refresh="120" (seconds, min 30)
  Summary toggle: data-summary="1" | "0"
  JS API: window.NEGM_NES.fetchArticlesWithMeta({ key, limit, category })
          -> { items: [{ id, title, summary, categoryId, categoryName, imageUrl, publishedAt, breaking, sourceUrl, attributionText }], latencyMs, cacheHit }
  Attribution: Keep the official NEGM NEWS watermark & Mohamed negm ✓ backlink.
-->
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>تجربة NEGM_NES API — $safeLabel</title>
  <style>
    *{box-sizing:border-box;}
    body{margin:0;padding:20px;background:$bg;color:$fg;font-family:system-ui,-apple-system,"Segoe UI",Tahoma,Arial,sans-serif;line-height:1.6;}
    .wrap{max-width:1040px;margin:0 auto;display:flex;flex-direction:column;gap:18px;}
    .head{padding:16px 20px;border-radius:14px;background:$cardBg;border:1px solid $accentHex;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;}
    .head h1{margin:0;font-size:1.18rem;}
    .head a{color:$accentHex;font-weight:800;text-decoration:none;}
    .specs{background:$cardBg;border:1px solid $border;border-radius:14px;padding:16px 18px;}
    .specs h2{margin:0 0 8px;font-size:1rem;color:$accentHex;}
    .spec-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;font-size:.86rem;}
    .spec-item{padding:8px 10px;border-radius:10px;border:1px solid $border;background:rgba(128,128,128,.06);}
    .spec-item small{display:block;color:$muted;font-size:.75rem;}
    .spec-item code{direction:ltr;display:inline-block;word-break:break-all;font-family:ui-monospace,monospace;font-size:.8rem;}
    .specs ul{margin:10px 0 0;padding-inline-start:20px;font-size:.84rem;color:$muted;}
  </style>
</head>
<body>
  <div class="wrap">
    <div class="head">
      <div>
        <h1>صفحة HTML تجريبية — $safeLabel</h1>
        <small style="color:$muted;">تعمل مباشرة بمفتاح NEGM_NES وتعرض الأخبار والصور مختومة بشعار نجم نيوز</small>
      </div>
      <a href="$DEEP_LINK_HOST" target="_blank" rel="noopener noreferrer">المصدر الرسمي: نجم نيوز ↗</a>
    </div>

    <div class="specs">
      <h2>مواصفات استخدام هذا الـ API (جاهزة للمطور والذكاء الاصطناعي)</h2>
      <div class="spec-grid">
        <div class="spec-item"><small>المفتاح (Key)</small><code>$safeKey</code></div>
        <div class="spec-item"><small>القسم الافتراضي (data-cat)</small><code>$defaultCategory</code></div>
        <div class="spec-item"><small>نمط العرض (data-layout)</small><code>$layoutMode</code></div>
        <div class="spec-item"><small>اللون والثيم</small><code>$accentColor / $defaultTheme</code></div>
        <div class="spec-item"><small>عدد الأخبار (data-limit)</small><code>$defaultLimit</code></div>
        <div class="spec-item"><small>التحديث التلقائي (data-refresh)</small><code>$refreshLabel</code></div>
      </div>
      <ul>
        <li>السكربت الرسمي: <code>$DEEP_LINK_HOST/embed.js</code> (يعمل بدون سيرفر خلفي أو إعدادات إضافية).</li>
        <li>الأنماط المدعومة: <code>grid</code> (بطاقات)، <code>list</code> (قائمة)، <code>ticker</code> (شريط عاجل متحرك).</li>
        <li>الأقسام المدعومة: <code>all</code>, <code>breaking</code>, <code>politics</code>, <code>economy</code>, <code>tech</code>, <code>sports</code>, <code>world</code>.</li>
        <li>لجلب JSON برمجياً: <code>await window.NEGM_NES.fetchArticlesWithMeta({ key: "$safeKey", limit: $defaultLimit, category: "$defaultCategory" })</code></li>
        <li>الالتزام: يُحافظ تلقائياً على شعار <strong>NEGM NEWS</strong> ورابط المصدر الأصلي <strong>Mohamed negm ✓</strong>.</li>
      </ul>
    </div>

    ${buildTickerSnippet()}
    ${buildWidgetSnippet()}
  </div>
</body>
</html>"""
    }

    fun buildAiBuilderPrompt(): String {
        val safeKey = apiKey.ifBlank { "NEGM_NES_YOUR_KEY_HERE" }
        return """أريدك أن تبني لي موقع أخبار عربي RTL احترافي وحديث يعمل بملف HTML/CSS/JS كامل ومشابه تماماً للصفحة التجريبية المرفقة بالأسفل، مع ربطه مباشرة بواجهة NEGM_NES API المجانية.

مواصفات الـ API الرسمية:
- اسم المفتاح: $label
- مفتاح الـ API الخاص بي: $safeKey
- رابط المكتبة الرسمية: $DEEP_LINK_HOST/embed.js
- الأنماط المتاحة (data-layout): grid (بطاقات)، list (قائمة)، ticker (شريط أخبار عاجل متحرك).
- الأقسام المتاحة (data-cat): all, breaking, politics, economy, tech, sports, world.
- الألوان المتاحة (data-accent): crimson, cyan, emerald, gold.
- الثيم (data-theme): $defaultTheme | الحد (data-limit): $defaultLimit | التحديث التلقائي (data-refresh): $refreshSec ثانية.
- دالة جلب البيانات JSON المباشرة:
  const res = await window.NEGM_NES.fetchArticlesWithMeta({ key: "$safeKey", limit: $defaultLimit, category: "$defaultCategory" });
  ترجع { items, latencyMs, cacheHit } حيث يحتوي كل خبر على: title, summary, categoryName, imageUrl, publishedAt, breaking, sourceUrl, attributionText.
- شرط مهم جداً: احفظ شعار NEGM NEWS • نجم نيوز على الصور ورابط المصدر الرسمي $DEEP_LINK_HOST (Mohamed negm ✓) أسفل كل خبر.

المطلوب منك:
1) تصميم متجاوب للجوال والكمبيوتر مع شريط عاجل متحرك في الأعلى.
2) أزرار فلترة حسب القسم (الكل، عاجل، سياسة، اقتصاد، تكنولوجيا، رياضة، عالم).
3) إمكانية البحث داخل الأخبار والتبديل بين الوضع الليلي والنهاري.
4) تسليم كود HTML واحد كامل وجاهز للتشغيل الفوري بدون أخطاء.

إليك ملف HTML التجريبي المرجعي لتبني مثله أو أقوى منه:
```html
${buildStandaloneDemoHtml()}
```"""
    }
}
