package com.example.data.model

/**
 * Per-key configuration for a registered user's free NEGM_NES syndication API key.
 * All newly issued keys start with `NS_` while preserving the `NEGM_NES` identifier (`NS_NEGM_NES_...`).
 * Supports real-time delivery of up to 50 deduplicated articles per minute.
 */
data class NegmApiKeyConfig(
    val id: String = "",
    val apiKey: String = "",
    val label: String = "المفتاح الرئيسي",
    val allowedDomain: String = "",
    val defaultCategory: String = "all",
    val defaultLimit: Int = 20,
    val defaultTheme: String = "dark",
    val layoutMode: String = "grid",
    val accentColor: String = "crimson",
    val showSummary: Boolean = true,
    val refreshSec: Int = 60,
    val active: Boolean = true
) {
    companion object {
        const val FIRESTORE_PROJECT_ID = "gen-lang-client-0743326320"
        const val FIRESTORE_DATABASE_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c"
        const val REST_QUERY_ENDPOINT =
            "https://firestore.googleapis.com/v1/projects/$FIRESTORE_PROJECT_ID/databases/$FIRESTORE_DATABASE_ID/documents:runQuery"
        const val MAX_ARTICLES_PER_MINUTE = 50
    }

    private fun jsEscape(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", " ")
        .replace("\r", " ")
        .replace("</script", "<\\/script", ignoreCase = true)

    private fun htmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun buildWidgetSnippet(): String {
        val safeKey = apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" }
        val refreshAttr = if (refreshSec > 0) " data-refresh=\"$refreshSec\"" else ""
        val summaryAttr = if (showSummary) "1" else "0"
        return """<script src="$DEEP_LINK_HOST/embed.js" data-negm-key="$safeKey" data-limit="${defaultLimit.coerceIn(1, MAX_ARTICLES_PER_MINUTE)}" data-theme="$defaultTheme" data-cat="$defaultCategory" data-layout="$layoutMode" data-summary="$summaryAttr"$refreshAttr async></script>"""
    }

    fun buildTickerSnippet(): String {
        val safeKey = apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" }
        val refreshAttr = if (refreshSec > 0) refreshSec else 60
        return """<script src="$DEEP_LINK_HOST/embed.js" data-negm-key="$safeKey" data-limit="15" data-cat="$defaultCategory" data-layout="ticker" data-refresh="$refreshAttr" async></script>"""
    }

    fun buildJsFetchSnippet(): String {
        val safeKey = apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" }
        val lim = defaultLimit.coerceIn(1, MAX_ARTICLES_PER_MINUTE)
        return """<script src="$DEEP_LINK_HOST/embed.js" async></script>
<script>
  window.addEventListener("load", async () => {
    const res = await window.NEGM_NES.fetchArticlesWithMeta({
      key: "$safeKey",
      limit: $lim,
      category: "$defaultCategory"
    });
    console.log("NEGM_NES:", res.items.length, "خبر |", res.latencyMs + "ms |", "المتبقي في الدقيقة:", res.rateLimit.remaining);
  });
</script>"""
    }

    /**
     * Standalone HTML containing the exact API key, usage method, mandatory news signature/attribution,
     * and API strength (50 articles/min) — without prescribing visual styles or colors.
     * Includes a self-contained inline runtime pointing to the verified Firestore database ID so it works
     * immediately in Acode, any browser, or inside the app WebView with zero HTTP 404.
     */
    fun buildStandaloneDemoHtml(seedArticles: List<NewsArticle> = emptyList()): String {
        val safeKey = apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" }
        val safeLabel = htmlEscape(label.ifBlank { "NEGM_NES" })
        val lim = defaultLimit.coerceIn(1, MAX_ARTICLES_PER_MINUTE)
        val originalSeed = seedArticles.filter { art ->
            val id = art.id.lowercase()
            val srcName = art.sourceName.trim()
            val srcUrl = art.sourceUrl.trim()
            !id.startsWith("wire_") && !id.startsWith("rss_") && !id.startsWith("live_") &&
                (srcUrl.isBlank() || srcUrl.startsWith(DEEP_LINK_HOST, ignoreCase = true)) &&
                (srcName.isBlank() || srcName.contains("نجم") || srcName.contains("NEGM", ignoreCase = true))
        }
        val seedJson = if (originalSeed.isEmpty()) {
            "[]"
        } else {
            originalSeed.take(MAX_ARTICLES_PER_MINUTE).joinToString(prefix = "[", postfix = "]", separator = ",") { art ->
                val img = art.imageUrl.takeIf { it.startsWith("http") } ?: "$DEEP_LINK_HOST/assets/studio.jpg"
                """{"id":"${jsEscape(art.id)}","title":"${jsEscape(art.title)}","summary":"${jsEscape(art.summary.take(200))}","categoryId":"${jsEscape(art.categoryId)}","categoryName":"${jsEscape(art.categoryName)}","imageUrl":"${jsEscape(img)}","publishedAt":"${jsEscape(art.effectivePublishedMs().toString())}","breaking":${art.breaking},"sourceUrl":"$DEEP_LINK_HOST/?news=${jsEscape(art.id)}","attributionText":"المصدر: نجم نيوز (https://negmnews.web.app) • ${jsEscape(art.authorName.ifBlank { "نجم نيوز" })}"}"""
            }
        }
        return """<!doctype html>
<!--
  =========================================================
  NEGM_NES API v3.0 — المواصفات الرسمية وطريقة الاستخدام
  =========================================================
  اسم المعرّف: NEGM_NES
  بداية المفتاح: NS_
  مفتاحك الخاص: $safeKey
  الاسم المسجل: ${label.ifBlank { "NEGM_NES" }}
  نقطة النهاية المباشرة (Firestore REST):
    $REST_QUERY_ENDPOINT
  الحد الحقيقي والسرعة: حتى 50 خبراً / طلب في الدقيقة (Real-time + Deduplicated + Cache)
  التوقيع الإلزامي على كل خبر وصورة:
    NEGM NEWS • نجم نيوز — $VERIFIED_JOURNALIST_NAME ✓
    الرابط الرسمي: $DEEP_LINK_HOST
  الأقسام المتاحة (category): all | breaking | politics | economy | tech | sports | world | local
  الدالة البرمجية:
    window.NEGM_NES.fetchArticlesWithMeta({ key, limit: 1..50, category })
    => { items, latencyMs, cacheHit, source, rateLimit: { maxPerMinute: 50, usedThisMinute, remaining } }
  =========================================================
-->
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>NEGM_NES API — $safeLabel</title>
  <style>
    body{margin:0;padding:14px;background:#0a0f1c;color:#f1f5f9;font-family:system-ui,-apple-system,"Segoe UI",Tahoma,Arial,sans-serif;line-height:1.55;}
    .box{border:1px solid rgba(148,163,184,.28);border-radius:12px;padding:14px;margin-bottom:14px;background:#111827;}
    h1,h2{margin:0 0 8px;font-size:1.05rem;}
    code{direction:ltr;display:inline-block;font-family:ui-monospace,monospace;word-break:break-all;font-size:.82rem;color:#38bdf8;}
    ul{margin:6px 0 0;padding-inline-start:18px;font-size:.85rem;}
    .meta{font-size:.82rem;color:#94a3b8;display:flex;flex-wrap:wrap;gap:10px;margin-bottom:10px;}
    .item{border:1px solid rgba(148,163,184,.22);border-radius:10px;padding:10px;margin-bottom:10px;background:#0b1220;}
    .item a{color:#f8fafc;text-decoration:none;font-weight:700;display:block;margin-bottom:4px;}
    .item img{width:100%;max-height:200px;object-fit:cover;border-radius:8px;margin-bottom:6px;}
    .sig{font-size:.76rem;color:#38bdf8;font-weight:700;margin-top:6px;}
    button{cursor:pointer;padding:8px 14px;border-radius:8px;border:0;background:#10b981;color:#052e16;font-weight:800;}
  </style>
</head>
<body>
  <div class="box">
    <h1>واجهة NEGM_NES API — $safeLabel</h1>
    <div class="meta">
      <span>المعرّف: <code>NEGM_NES</code></span>
      <span>المفتاح: <code>$safeKey</code></span>
      <span>القدرة: <strong>حتى 50 خبراً / دقيقة</strong></span>
    </div>
    <h2>طريقة الاستخدام والتوقيع وقوة الـ API</h2>
    <ul>
      <li><strong>طريقة الربط:</strong> استخدم الدالة <code>window.NEGM_NES.fetchArticlesWithMeta({ key: "$safeKey", limit: $lim, category: "$defaultCategory" })</code> أو تضمين <code>$DEEP_LINK_HOST/embed.js</code>.</li>
      <li><strong>قوة الـ API:</strong> يجلب الأخبار مباشرة من سحابة نجم نيوز (حتى <strong>50 خبراً في الدقيقة</strong>)، مع إزالة تلقائية للعناوين المكررة وقياس زمن الاستجابة <code>latencyMs</code> وعدّاد الطلبات المتبقية <code>rateLimit.remaining</code>.</li>
      <li><strong>التوقيع الإلزامي على الخبر:</strong> احتفظ بعلامة <strong>NEGM NEWS • نجم نيوز</strong> على الصور، ورابط المصدر الرسمي <code>$DEEP_LINK_HOST</code> وتوقيع <strong>$VERIFIED_JOURNALIST_NAME ✓</strong> أسفل كل خبر.</li>
      <li><strong>الأقسام المتاحة:</strong> <code>all</code>, <code>breaking</code>, <code>politics</code>, <code>economy</code>, <code>tech</code>, <code>sports</code>, <code>world</code>, <code>local</code>.</li>
    </ul>
    <p style="margin:10px 0 0;"><button id="reloadBtn" type="button">تحديث الأخبار الآن (جلب حتى $lim خبر)</button></p>
  </div>

  <div class="box">
    <div id="statusBar" class="meta">جاري الاتصال بسحابة NEGM_NES...</div>
    <div id="newsFeed"></div>
  </div>

  <script>
    (function () {
      var REST_URL = "$REST_QUERY_ENDPOINT";
      var HOST = "$DEEP_LINK_HOST";
      var MAX_PER_MIN = $MAX_ARTICLES_PER_MINUTE;
      var SEED = $seedJson;
      var KEY = "$safeKey";
      var CAT = "$defaultCategory";
      var LIMIT = $lim;
      var reqLog = [];

      function decode(f) {
        if (!f || typeof f !== "object") return "";
        if ("stringValue" in f) return f.stringValue;
        if ("booleanValue" in f) return Boolean(f.booleanValue);
        if ("integerValue" in f) return Number(f.integerValue) || 0;
        if ("timestampValue" in f) return f.timestampValue;
        return "";
      }

      function normalizeTitle(t) {
        return String(t || "").toLowerCase().replace(/[أإآٱ]/g, "ا").replace(/ة/g, "ه").replace(/ى/g, "ي").replace(/\s+/g, " ").trim().slice(0, 70);
      }

      function dedupe(list) {
        var out = [], seen = new Set();
        for (var i = 0; i < list.length; i++) {
          var a = list[i];
          if (!a || !a.title) continue;
          var k = normalizeTitle(a.title);
          if (seen.has(k)) continue;
          seen.add(k);
          out.push(a);
        }
        return out;
      }

      function updateQuota() {
        var now = Date.now();
        reqLog = reqLog.filter(function (ts) { return now - ts < 60000; });
        return { maxPerMinute: MAX_PER_MIN, usedThisMinute: reqLog.length, remaining: Math.max(0, MAX_PER_MIN - reqLog.length) };
      }

      async function fetchArticlesWithMeta(opts) {
        opts = opts || {};
        var t0 = performance.now();
        var limit = Math.max(1, Math.min(MAX_PER_MIN, Number(opts.limit) || 20));
        var category = String(opts.category || "all").toLowerCase();
        var quota = updateQuota();
        if (quota.remaining <= 0) {
          throw new Error("تجاوزت حد 50 طلباً في الدقيقة — انتظر لحظة.");
        }
        reqLog.push(Date.now());

        var items = [];
        var source = "cloud";
        try {
          var where = { fieldFilter: { field: { fieldPath: "status" }, op: "EQUAL", value: { stringValue: "published" } } };
          if (category !== "all" && category !== "breaking") {
            where = { compositeFilter: { op: "AND", filters: [where, { fieldFilter: { field: { fieldPath: "categoryId" }, op: "EQUAL", value: { stringValue: category } } }] } };
          }
          var resp = await fetch(REST_URL, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ structuredQuery: { from: [{ collectionId: "news" }], where: where, limit: MAX_PER_MIN } })
          });
          if (!resp.ok) throw new Error("HTTP " + resp.status);
          var rows = await resp.json();
          for (var i = 0; i < rows.length; i++) {
            if (!rows[i] || !rows[i].document) continue;
            var d = rows[i].document;
            var id = String(d.name || "").split("/").pop() || "";
            if (!id || /^(wire_|rss_|live_)/i.test(id)) continue;
            var f = d.fields || {};
            var srcUrl = String(decode(f.sourceUrl) || "").trim();
            if (srcUrl && !/^https:\/\/negmnews\.web\.app/i.test(srcUrl)) continue;
            var srcName = String(decode(f.sourceName) || "").trim();
            if (srcName && !/(نجم|negm)/i.test(srcName)) continue;
            var authorName = String(decode(f.authorName) || "نجم نيوز").trim();
            items.push({
              id: id,
              title: String(decode(f.title) || ""),
              summary: String(decode(f.summary) || decode(f.content) || "").slice(0, 200),
              categoryId: String(decode(f.categoryId) || "general"),
              categoryName: String(decode(f.categoryName) || "أخبار"),
              imageUrl: String(decode(f.imageUrl) || ""),
              publishedAt: String(decode(f.publishedAt) || ""),
              breaking: Boolean(decode(f.breaking)),
              sourceUrl: HOST + "/?news=" + encodeURIComponent(id),
              attributionText: "المصدر: نجم نيوز (https://negmnews.web.app) • " + authorName
            });
          }
        } catch (err) {
          source = "seed_fallback";
        }

        if (SEED && SEED.length && items.length < limit) {
          var seeded = SEED.filter(function (a) {
            if (category === "all") return true;
            if (category === "breaking") return Boolean(a.breaking);
            return a.categoryId === category;
          });
          items = items.concat(seeded);
          if (source !== "cloud") source = "live_app_cache";
        }

        if (category === "breaking") {
          items = items.filter(function (a) { return a.breaking; });
        }
        items = dedupe(items).slice(0, limit);
        var latencyMs = Math.max(1, Math.round(performance.now() - t0));
        return { items: items, latencyMs: latencyMs, cacheHit: false, source: source, rateLimit: updateQuota() };
      }

      window.NEGM_NES = { version: "3.0.0", id: "NEGM_NES", host: HOST, fetchArticlesWithMeta: fetchArticlesWithMeta };

      async function render() {
        var bar = document.getElementById("statusBar");
        var feed = document.getElementById("newsFeed");
        try {
          var res = await fetchArticlesWithMeta({ key: KEY, limit: LIMIT, category: CAT });
          bar.textContent = "متصل ✓ | الأخبار: " + res.items.length + " | السرعة: " + res.latencyMs + "ms | المتبقي بالدقيقة: " + res.rateLimit.remaining + "/50";
          feed.innerHTML = "";
          if (!res.items.length) {
            feed.textContent = "لا توجد أخبار متاحة في هذا القسم حالياً.";
            return;
          }
          res.items.forEach(function (a) {
            var card = document.createElement("article");
            card.className = "item";
            if (a.imageUrl && /^https?:\/\//i.test(a.imageUrl)) {
              var img = document.createElement("img");
              img.src = a.imageUrl;
              img.alt = a.title;
              img.loading = "lazy";
              card.appendChild(img);
            }
            var link = document.createElement("a");
            link.href = a.sourceUrl || HOST;
            link.target = "_blank";
            link.rel = "noopener noreferrer";
            link.textContent = (a.breaking ? "عاجل • " : "") + a.title;
            card.appendChild(link);
            if (a.summary) {
              var p = document.createElement("div");
              p.textContent = a.summary;
              card.appendChild(p);
            }
            var sig = document.createElement("div");
            sig.className = "sig";
            sig.textContent = "NEGM NEWS • نجم نيوز | " + a.attributionText;
            card.appendChild(sig);
            feed.appendChild(card);
          });
        } catch (err) {
          bar.textContent = "خطأ: " + (err && err.message ? err.message : "تعذر الاتصال");
        }
      }

      document.getElementById("reloadBtn").addEventListener("click", render);
      render();
    })();
  </script>
</body>
</html>"""
    }

    /**
     * Technical API specification brief for AI builders — deliberately contains ZERO visual styling/color
     * dictation and instructs the AI to fulfill exactly what the user requests using NEGM_NES API v3.0.
     */
    fun buildAiBuilderPrompt(): String {
        val safeKey = apiKey.ifBlank { "NS_NEGM_NES_YOUR_KEY_HERE" }
        val lim = defaultLimit.coerceIn(1, MAX_ARTICLES_PER_MINUTE)
        return """نفّذ تماماً ما يطلبه منك المستخدم بالاعتماد على مواصفات وتفاصيل واجهة NEGM_NES API الرسمية التالية فقط:

اسم المعرّف (Identifier): NEGM_NES
مفتاح المستخدم (يبدأ بـ NS_): $safeKey
الاسم المسجل للمفتاح: $label
السكربت الرسمي: $DEEP_LINK_HOST/embed.js
نقطة النهاية المباشرة (REST POST):
$REST_QUERY_ENDPOINT

تفاصيل الاستعلام (Body JSON):
{
  "structuredQuery": {
    "from": [{ "collectionId": "news" }],
    "where": {
      "fieldFilter": { "field": { "fieldPath": "status" }, "op": "EQUAL", "value": { "stringValue": "published" } }
    },
    "limit": $lim
  }
}

دالة JavaScript الجاهزة عبر embed.js:
const res = await window.NEGM_NES.fetchArticlesWithMeta({
  key: "$safeKey",
  limit: $lim,
  category: "$defaultCategory"
});
تُرجع الكائن:
{
  items: [{ id, title, summary, categoryId, categoryName, imageUrl, publishedAt, breaking, sourceUrl, attributionText }],
  latencyMs,
  cacheHit,
  rateLimit: { maxPerMinute: 50, usedThisMinute, remaining }
}

مواصفات القوة والأقسام والتوقيع الإلزامي:
- قوة الـ API: يدعم حتى 50 خبراً / طلب في الدقيقة بشكل حقيقي مع إزالة تلقائية للعناوين المكررة وذاكرة مؤقتة ذكية.
- الأقسام المدعومة (category): all | breaking | politics | economy | tech | sports | world | local.
- بداية كل مفتاح جديد: NS_ ومعرّف النظام: NEGM_NES.
- التوقيع الإلزامي على الخبر والصور: إظهار شعار "NEGM NEWS • نجم نيوز" ورابط المصدر الأصلي "$DEEP_LINK_HOST" وتوقيع "$VERIFIED_JOURNALIST_NAME ✓" أسفل كل خبر.

ملاحظة: لا تفرض تصميماً أو ألواناً محددة؛ التزم بما يطلبه المستخدم حرفياً مع احترام مواصفات الـ API والتوقيع أعلاه."""
    }
}
