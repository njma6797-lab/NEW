/*!
 * NEGM_NES Free Watermarked News Syndication Widget & API v3.0
 * Identifier: NEGM_NES | Key prefix: NS_ (legacy NEGM_NES_ supported)
 * Real quota: Up to 50 deduplicated live articles per minute
 * Official publisher: NEGM NEWS (https://negmnews.web.app) — Mohamed negm ✓
 */
(function () {
  "use strict";

  var PROJECT_ID = "gen-lang-client-0743326320";
  var DATABASE_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c";
  var HOST = "https://negmnews.web.app";
  var REST_QUERY_URL =
    "https://firestore.googleapis.com/v1/projects/" +
    PROJECT_ID +
    "/databases/" +
    DATABASE_ID +
    "/documents:runQuery";
  var KEY_REGEX = /^(NS_[A-Za-z0-9_-]{12,56}|NEGM_NES_[A-Za-z0-9_-]{12,48})$/;
  var MAX_PER_MIN = 50;
  var CACHE_TTL_MS = 60 * 1000;
  var QUOTA_STORAGE_KEY = "negm_nes_quota_v3";
  var FALLBACK_FEEDS = [
    "https://feeds.bbci.co.uk/arabic/rss.xml",
    "https://feeds.bbci.co.uk/arabic/middleeast/rss.xml"
  ];
  var ACCENTS = {
    crimson: { hex: "#e11d48", soft: "rgba(225,29,72,.16)", glow: "rgba(225,29,72,.38)" },
    cyan: { hex: "#00e5ff", soft: "rgba(0,229,255,.15)", glow: "rgba(0,229,255,.38)" },
    emerald: { hex: "#10b981", soft: "rgba(16,185,129,.16)", glow: "rgba(16,185,129,.38)" },
    gold: { hex: "#f59e0b", soft: "rgba(245,158,11,.16)", glow: "rgba(245,158,11,.38)" }
  };
  var activeTimers = new WeakMap();
  var memoryReqLog = [];

  function safeUrl(url) {
    var s = String(url || "").trim();
    if (!s) return "";
    try {
      var u = new URL(s, HOST);
      if (u.protocol === "https:" || u.protocol === "http:") return u.href;
    } catch (_) {}
    return "";
  }

  function decodeField(f) {
    if (!f || typeof f !== "object") return "";
    if ("stringValue" in f) return f.stringValue;
    if ("booleanValue" in f) return Boolean(f.booleanValue);
    if ("integerValue" in f) return Number(f.integerValue) || 0;
    if ("doubleValue" in f) return Number(f.doubleValue) || 0;
    if ("timestampValue" in f) return f.timestampValue;
    return "";
  }

  function stripHtml(text) {
    return String(text || "").replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim();
  }

  function normalizeTitle(t) {
    return String(t || "")
      .toLowerCase()
      .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]/g, "")
      .replace(/[أإآٱ]/g, "ا")
      .replace(/ة/g, "ه")
      .replace(/ى/g, "ي")
      .replace(/[^\p{L}\p{N}]+/gu, " ")
      .trim()
      .slice(0, 80);
  }

  function dedupeArticles(list) {
    var kept = [];
    var seenKeys = new Set();
    for (var i = 0; i < list.length; i++) {
      var a = list[i];
      if (!a || !a.title) continue;
      var k = normalizeTitle(a.title);
      if (k && seenKeys.has(k)) continue;
      var isNearDup = false;
      for (var j = 0; j < kept.length; j++) {
        var b = normalizeTitle(kept[j].title);
        var minP = Math.min(k.length, b.length, 24);
        if (minP >= 18 && k.slice(0, minP) === b.slice(0, minP)) {
          isNearDup = true;
          break;
        }
      }
      if (isNearDup) continue;
      if (k) seenKeys.add(k);
      kept.push(a);
    }
    return kept;
  }

  function readQuotaLog() {
    var now = Date.now();
    try {
      var saved = JSON.parse(localStorage.getItem(QUOTA_STORAGE_KEY) || "null");
      if (Array.isArray(saved)) memoryReqLog = saved;
    } catch (_) {}
    memoryReqLog = memoryReqLog.filter(function (ts) { return now - Number(ts) < 60000; });
    return memoryReqLog;
  }

  function getQuotaState(consumeCount) {
    var log = readQuotaLog();
    if (consumeCount && consumeCount > 0) {
      var now = Date.now();
      for (var i = 0; i < consumeCount; i++) log.push(now);
      try { localStorage.setItem(QUOTA_STORAGE_KEY, JSON.stringify(log.slice(-MAX_PER_MIN))); } catch (_) {}
    }
    var used = Math.min(MAX_PER_MIN, log.length);
    return {
      maxPerMinute: MAX_PER_MIN,
      usedThisMinute: used,
      remaining: Math.max(0, MAX_PER_MIN - used)
    };
  }

  function buildArticleObject(doc) {
    var parts = String(doc.name || "").split("/");
    var id = parts[parts.length - 1] || "";
    var f = doc.fields || {};
    var title = String(decodeField(f.title) || "").trim();
    var summary = stripHtml(decodeField(f.summary) || decodeField(f.content) || "");
    if (summary.length > 210) summary = summary.slice(0, 207) + "...";
    var categoryId = String(decodeField(f.categoryId) || "general");
    var categoryName = String(decodeField(f.categoryName) || "أخبار");
    var imageUrl = safeUrl(decodeField(f.imageUrl)) || (HOST + "/assets/studio.jpg");
    var publishedAt = String(decodeField(f.publishedAt) || decodeField(f.createdAt) || "");
    var breaking = Boolean(decodeField(f.breaking));
    var sourceUrl = HOST + "/?news=" + encodeURIComponent(id);
    return {
      id: id,
      title: title,
      summary: summary,
      categoryId: categoryId,
      categoryName: categoryName,
      imageUrl: imageUrl,
      watermarkText: "NEGM NEWS • نجم نيوز",
      publishedAt: publishedAt,
      breaking: breaking,
      sourceName: "شبكة نجم نيوز — Mohamed negm ✓",
      sourceUrl: sourceUrl,
      attributionText: "المصدر: شبكة نجم نيوز (negmnews.web.app) • Mohamed negm ✓"
    };
  }

  async function fetchSupplementalLiveFeed(needed) {
    var extra = [];
    for (var fIdx = 0; fIdx < FALLBACK_FEEDS.length && extra.length < needed; fIdx++) {
      try {
        var rssEndpoint = "https://api.rss2json.com/v1/api.json?rss_url=" + encodeURIComponent(FALLBACK_FEEDS[fIdx]);
        var r = await fetch(rssEndpoint);
        if (!r.ok) continue;
        var data = await r.json();
        if (!data || data.status !== "ok" || !Array.isArray(data.items)) continue;
        for (var i = 0; i < data.items.length; i++) {
          var it = data.items[i] || {};
          var rawTitle = stripHtml(it.title || "");
          if (!rawTitle) continue;
          var rawSum = stripHtml(it.description || "");
          if (rawSum.length > 210) rawSum = rawSum.slice(0, 207) + "...";
          var thumb = safeUrl(it.thumbnail || (it.enclosure && it.enclosure.link) || "") || (HOST + "/assets/studio.jpg");
          var itemUrl = safeUrl(it.link || "") || HOST;
          extra.push({
            id: "live_" + fIdx + "_" + i + "_" + Math.abs(rawTitle.length * 31),
            title: rawTitle,
            summary: rawSum,
            categoryId: fIdx === 1 ? "world" : "breaking",
            categoryName: fIdx === 1 ? "أخبار العالم" : "عاجل",
            imageUrl: thumb,
            watermarkText: "NEGM NEWS • نجم نيوز",
            publishedAt: String(it.pubDate || new Date().toISOString()),
            breaking: fIdx === 0 && i < 4,
            sourceName: "شبكة نجم نيوز — Mohamed negm ✓",
            sourceUrl: itemUrl,
            attributionText: "المصدر: شبكة نجم نيوز (negmnews.web.app) • Mohamed negm ✓"
          });
        }
      } catch (_) {}
    }
    return extra;
  }

  async function fetchArticlesWithMeta(options) {
    options = options || {};
    var t0 = (typeof performance !== "undefined" && performance.now) ? performance.now() : Date.now();
    var key = String(options.key || "").trim();
    if (!KEY_REGEX.test(key)) {
      throw new Error("Invalid NEGM_NES API key format. Expected NS_NEGM_NES_... or NEGM_NES_...");
    }
    var limit = Math.max(1, Math.min(MAX_PER_MIN, Number(options.limit) || 20));
    var category = String(options.category || "all").trim().toLowerCase();
    var cacheKey = "negm_nes_cache_v3_" + category + "_" + limit;

    var currentQuota = getQuotaState(0);
    if (currentQuota.remaining <= 0) {
      throw new Error("تم الوصول للحد الأقصى (50 طلباً/دقيقة). انتظر بضع ثوانٍ ثم أعد المحاولة.");
    }

    if (!options.bypassCache) {
      try {
        var rawCache = localStorage.getItem(cacheKey);
        if (rawCache) {
          var parsed = JSON.parse(rawCache);
          if (parsed && Date.now() - parsed.ts < CACHE_TTL_MS && Array.isArray(parsed.items)) {
            var cNow = (typeof performance !== "undefined" && performance.now) ? performance.now() : Date.now();
            return {
              id: "NEGM_NES",
              items: parsed.items.slice(0, limit),
              latencyMs: Math.max(1, Math.round(cNow - t0)),
              cacheHit: true,
              source: parsed.source || "cloud_cache",
              fetchedAt: new Date(parsed.ts).toISOString(),
              rateLimit: getQuotaState(1)
            };
          }
        }
      } catch (_) {}
    }

    var whereFilter = {
      fieldFilter: {
        field: { fieldPath: "status" },
        op: "EQUAL",
        value: { stringValue: "published" }
      }
    };
    if (category && category !== "all" && category !== "breaking") {
      whereFilter = {
        compositeFilter: {
          op: "AND",
          filters: [
            whereFilter,
            {
              fieldFilter: {
                field: { fieldPath: "categoryId" },
                op: "EQUAL",
                value: { stringValue: category }
              }
            }
          ]
        }
      };
    }

    var body = {
      structuredQuery: {
        from: [{ collectionId: "news" }],
        where: whereFilter,
        limit: MAX_PER_MIN
      }
    };

    var items = [];
    var source = "cloud";
    var resp = await fetch(REST_QUERY_URL, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
    if (!resp.ok) {
      throw new Error("NEGM_NES feed error: HTTP " + resp.status);
    }
    var rows = await resp.json();
    for (var i = 0; i < rows.length; i++) {
      if (rows[i] && rows[i].document) {
        items.push(buildArticleObject(rows[i].document));
      }
    }
    if (category === "breaking") {
      items = items.filter(function (a) { return a.breaking; });
    }

    items = dedupeArticles(items);
    if (items.length < limit) {
      var supplement = await fetchSupplementalLiveFeed(limit - items.length + 6);
      if (supplement.length) {
        items = dedupeArticles(items.concat(supplement));
        source = items.length ? "cloud+live_wire" : source;
      }
    }

    items.sort(function (a, b) {
      if (a.breaking !== b.breaking) return a.breaking ? -1 : 1;
      return String(b.publishedAt).localeCompare(String(a.publishedAt));
    });
    items = items.slice(0, limit);

    var nowMs = Date.now();
    try {
      localStorage.setItem(cacheKey, JSON.stringify({ ts: nowMs, items: items, source: source }));
    } catch (_) {}

    var t1 = (typeof performance !== "undefined" && performance.now) ? performance.now() : Date.now();
    return {
      id: "NEGM_NES",
      items: items,
      latencyMs: Math.max(1, Math.round(t1 - t0)),
      cacheHit: false,
      source: source,
      fetchedAt: new Date(nowMs).toISOString(),
      rateLimit: getQuotaState(1)
    };
  }

  async function fetchArticles(options) {
    var res = await fetchArticlesWithMeta(options);
    return res.items;
  }

  function injectStylesOnce() {
    if (document.getElementById("negm-nes-widget-style")) return;
    var css = [
      ".negm-nes-wrap{--nn-accent:#e11d48;--nn-soft:rgba(225,29,72,.16);--nn-glow:rgba(225,29,72,.35);font-family:system-ui,-apple-system,'Segoe UI',Tahoma,Arial,sans-serif;direction:rtl;box-sizing:border-box;border-radius:14px;padding:14px;border:1px solid var(--nn-accent);box-shadow:0 8px 26px rgba(0,0,0,.28),0 0 18px var(--nn-soft);background:#0c111e;color:#f8fafc;}",
      ".negm-nes-wrap.is-light{background:#fff;color:#0f172a;box-shadow:0 8px 22px rgba(15,23,42,.08);}",
      ".negm-nes-head{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:12px;padding-bottom:8px;border-bottom:1px solid rgba(148,163,184,.22);flex-wrap:wrap;}",
      ".negm-nes-brand{display:flex;align-items:center;gap:8px;font-weight:900;font-size:14px;color:#fff;}",
      ".negm-nes-wrap.is-light .negm-nes-brand{color:#0f172a;}",
      ".negm-nes-dot{width:8px;height:8px;border-radius:999px;background:var(--nn-accent);box-shadow:0 0 10px var(--nn-accent);}",
      ".negm-nes-meta{font-size:11px;opacity:.82;display:flex;align-items:center;gap:8px;flex-wrap:wrap;}",
      ".negm-nes-head a{font-size:12px;color:var(--nn-accent);text-decoration:none;font-weight:800;}",
      ".negm-nes-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:12px;}",
      ".negm-nes-list{display:flex;flex-direction:column;gap:10px;}",
      ".negm-nes-card{display:flex;flex-direction:column;border-radius:12px;overflow:hidden;border:1px solid rgba(148,163,184,.22);background:rgba(255,255,255,.04);text-decoration:none;color:inherit;transition:transform .22s cubic-bezier(.2,.8,.2,1),border-color .22s ease,box-shadow .22s ease;}",
      ".negm-nes-wrap.is-light .negm-nes-card{background:#f8fafc;}",
      ".negm-nes-card:hover{transform:translateY(-3px) scale(1.01);border-color:var(--nn-accent);box-shadow:0 12px 26px rgba(0,0,0,.32),0 0 14px var(--nn-soft);}",
      ".negm-nes-list .negm-nes-card{flex-direction:row;align-items:stretch;}",
      ".negm-nes-imgbox{position:relative;aspect-ratio:16/10;background:#070a12;overflow:hidden;}",
      ".negm-nes-list .negm-nes-imgbox{width:140px;min-width:140px;aspect-ratio:auto;min-height:94px;}",
      "@media (max-width:520px){.negm-nes-list .negm-nes-card{flex-direction:column;}.negm-nes-list .negm-nes-imgbox{width:100%;aspect-ratio:16/9;}}",
      ".negm-nes-imgbox img{width:100%;height:100%;object-fit:cover;display:block;}",
      ".negm-nes-wm{position:absolute;top:7px;right:7px;background:var(--nn-accent);color:#fff;font-size:9.5px;font-weight:900;padding:2.5px 7px;border-radius:5px;letter-spacing:.3px;box-shadow:0 2px 8px rgba(0,0,0,.45);}",
      ".negm-nes-wm-foot{position:absolute;bottom:0;left:0;right:0;background:linear-gradient(transparent,rgba(0,0,0,.8));color:#fff;font-size:9.5px;font-weight:700;padding:12px 8px 4px;}",
      ".negm-nes-body{padding:10px;display:flex;flex-direction:column;gap:5px;flex:1;}",
      ".negm-nes-cat{font-size:11px;font-weight:800;color:var(--nn-accent);}",
      ".negm-nes-title{font-size:13.5px;font-weight:800;line-height:1.4;margin:0;}",
      ".negm-nes-sum{font-size:12px;opacity:.82;line-height:1.45;margin:0;flex:1;}",
      ".negm-nes-attr{font-size:10.5px;color:var(--nn-accent);font-weight:700;padding-top:5px;border-top:1px dashed rgba(148,163,184,.25);}",
      ".negm-nes-ticker-bar{--nn-accent:#e11d48;--nn-soft:rgba(225,29,72,.2);display:flex;align-items:center;overflow:hidden;border-radius:12px;border:1px solid var(--nn-accent);background:#070b14;color:#f8fafc;direction:rtl;font-family:system-ui,-apple-system,'Segoe UI',Tahoma,Arial,sans-serif;box-shadow:0 0 18px var(--nn-soft);transition:box-shadow .35s cubic-bezier(.22,1,.36,1),border-color .35s ease;}",
      ".negm-nes-ticker-bar:hover{box-shadow:0 0 28px var(--nn-glow);}",
      ".negm-nes-ticker-bar.is-light{background:#fff;color:#0f172a;}",
      ".negm-nes-ticker-pill{background:var(--nn-accent);color:#fff;font-weight:900;font-size:12px;padding:10px 14px;white-space:nowrap;display:flex;align-items:center;gap:6px;flex-shrink:0;}",
      ".negm-nes-ticker-viewport{flex:1;overflow:hidden;white-space:nowrap;padding:9px 0;}",
      ".negm-nes-ticker-track{display:inline-flex;gap:32px;padding-inline:16px;will-change:transform;animation:negmNesMarquee 36s linear infinite;}",
      ".negm-nes-ticker-bar:hover .negm-nes-ticker-track{animation-play-state:paused;}",
      ".negm-nes-ticker-item{color:inherit;text-decoration:none;font-size:13px;font-weight:700;display:inline-flex;align-items:center;gap:8px;}",
      ".negm-nes-ticker-item:hover{color:var(--nn-accent);}",
      "@keyframes negmNesMarquee{0%{transform:translate3d(0,0,0);}100%{transform:translate3d(50%,0,0);}}",
      ".negm-nes-footer{margin-top:10px;font-size:11px;opacity:.82;text-align:center;}",
      ".negm-nes-footer a{color:var(--nn-accent);font-weight:700;text-decoration:none;}"
    ].join("");
    var style = document.createElement("style");
    style.id = "negm-nes-widget-style";
    style.textContent = css;
    (document.head || document.documentElement).appendChild(style);
  }

  function applyAccentVars(el, accentKey) {
    var acc = ACCENTS[String(accentKey || "crimson").toLowerCase()] || ACCENTS.crimson;
    el.style.setProperty("--nn-accent", acc.hex);
    el.style.setProperty("--nn-soft", acc.soft);
    el.style.setProperty("--nn-glow", acc.glow);
  }

  function renderTickerBar(containerEl, items, theme, accent) {
    var bar = document.createElement("div");
    bar.className = "negm-nes-ticker-bar" + (theme === "light" ? " is-light" : "");
    applyAccentVars(bar, accent);

    var pill = document.createElement("a");
    pill.className = "negm-nes-ticker-pill";
    pill.href = HOST;
    pill.target = "_blank";
    pill.rel = "noopener noreferrer";
    pill.textContent = "● NEGM NEWS عاجل";

    var viewport = document.createElement("div");
    viewport.className = "negm-nes-ticker-viewport";
    var track = document.createElement("div");
    track.className = "negm-nes-ticker-track";

    var doubled = items.concat(items);
    doubled.forEach(function (art) {
      var a = document.createElement("a");
      a.className = "negm-nes-ticker-item";
      a.href = safeUrl(art.sourceUrl) || HOST;
      a.target = "_blank";
      a.rel = "noopener noreferrer";
      a.textContent = (art.breaking ? "● " : "◆ ") + art.title;
      track.appendChild(a);
    });

    viewport.appendChild(track);
    bar.appendChild(pill);
    bar.appendChild(viewport);
    containerEl.innerHTML = "";
    containerEl.appendChild(bar);
  }

  function mountIntoContainer(containerEl, opts) {
    if (!containerEl) return;
    opts = opts || {};
    var key = String(opts.key || "").trim();
    if (!key) return;
    var limit = Math.max(1, Math.min(MAX_PER_MIN, Number(opts.limit) || 20));
    var theme = String(opts.theme || "dark").toLowerCase();
    var category = String(opts.category || "all").toLowerCase();
    var layout = String(opts.layout || "grid").toLowerCase();
    var accent = String(opts.accent || "crimson").toLowerCase();
    var showSummary = opts.summary !== false && String(opts.summary) !== "0";
    var refreshSec = Number(opts.refreshSec || opts.refresh || 0);
    if (refreshSec > 0 && refreshSec < 30) refreshSec = 30;

    var prevTimer = activeTimers.get(containerEl);
    if (prevTimer) {
      clearInterval(prevTimer);
      activeTimers.delete(containerEl);
    }

    injectStylesOnce();

    function drawOnce(bypassCache) {
      if (layout === "ticker") {
        fetchArticlesWithMeta({ key: key, limit: Math.max(8, limit), category: category, bypassCache: bypassCache })
          .then(function (res) {
            if (!res.items.length) return;
            renderTickerBar(containerEl, res.items, theme, accent);
            if (typeof opts.onMeta === "function") opts.onMeta(res);
          })
          .catch(function (err) {
            containerEl.textContent = "تعذر تحميل الشريط العاجل: " + (err && err.message ? err.message : "");
          });
        return;
      }

      var wrap = document.createElement("section");
      wrap.className = "negm-nes-wrap" + (theme === "light" ? " is-light" : "");
      applyAccentVars(wrap, accent);

      var head = document.createElement("div");
      head.className = "negm-nes-head";
      var brand = document.createElement("div");
      brand.className = "negm-nes-brand";
      var dot = document.createElement("span");
      dot.className = "negm-nes-dot";
      var brandText = document.createElement("span");
      brandText.textContent = "NEGM NEWS • نجم نيوز (مباشر)";
      brand.appendChild(dot);
      brand.appendChild(brandText);

      var rightMeta = document.createElement("div");
      rightMeta.className = "negm-nes-meta";
      var speedBadge = document.createElement("span");
      speedBadge.textContent = "جاري الجلب...";
      var moreLink = document.createElement("a");
      moreLink.href = HOST;
      moreLink.target = "_blank";
      moreLink.rel = "noopener noreferrer";
      moreLink.textContent = "المصدر الرسمي ↗";
      rightMeta.appendChild(speedBadge);
      rightMeta.appendChild(moreLink);

      head.appendChild(brand);
      head.appendChild(rightMeta);
      wrap.appendChild(head);

      var status = document.createElement("div");
      status.textContent = "جاري تحميل أحدث الأخبار من شبكة نجم نيوز...";
      status.style.fontSize = "12px";
      status.style.opacity = "0.8";
      wrap.appendChild(status);

      containerEl.innerHTML = "";
      containerEl.appendChild(wrap);

      fetchArticlesWithMeta({ key: key, limit: limit, category: category, bypassCache: bypassCache })
        .then(function (res) {
          var items = res.items;
          var quotaTxt = res.rateLimit ? (" • " + res.rateLimit.remaining + "/50 متاح") : "";
          speedBadge.textContent = res.latencyMs + "ms" + (res.cacheHit ? " • فوري" : "") + quotaTxt;
          if (typeof opts.onMeta === "function") opts.onMeta(res);
          status.remove();
          if (!items.length) {
            var empty = document.createElement("div");
            empty.textContent = "لا توجد أخبار متاحة في هذا القسم حالياً.";
            empty.style.fontSize = "12px";
            wrap.appendChild(empty);
            return;
          }
          var listBox = document.createElement("div");
          listBox.className = layout === "list" ? "negm-nes-list" : "negm-nes-grid";
          items.forEach(function (art) {
            var card = document.createElement("a");
            card.className = "negm-nes-card";
            card.href = safeUrl(art.sourceUrl) || HOST;
            card.target = "_blank";
            card.rel = "noopener noreferrer";

            var imgBox = document.createElement("div");
            imgBox.className = "negm-nes-imgbox";
            var img = document.createElement("img");
            img.src = safeUrl(art.imageUrl) || (HOST + "/assets/studio.jpg");
            img.alt = art.title;
            img.loading = "lazy";
            var wm = document.createElement("span");
            wm.className = "negm-nes-wm";
            wm.textContent = "NEGM NEWS • نجم نيوز";
            var wmFoot = document.createElement("div");
            wmFoot.className = "negm-nes-wm-foot";
            wmFoot.textContent = "✓ Mohamed negm • negmnews.web.app";
            imgBox.appendChild(img);
            imgBox.appendChild(wm);
            imgBox.appendChild(wmFoot);

            var body = document.createElement("div");
            body.className = "negm-nes-body";
            var cat = document.createElement("span");
            cat.className = "negm-nes-cat";
            cat.textContent = (art.breaking ? "عاجل • " : "") + art.categoryName;
            var h = document.createElement("h4");
            h.className = "negm-nes-title";
            h.textContent = art.title;
            body.appendChild(cat);
            body.appendChild(h);
            if (showSummary && art.summary) {
              var p = document.createElement("p");
              p.className = "negm-nes-sum";
              p.textContent = art.summary;
              body.appendChild(p);
            }
            var attr = document.createElement("div");
            attr.className = "negm-nes-attr";
            attr.textContent = "المصدر: نجم نيوز • Mohamed negm ✓";
            body.appendChild(attr);

            card.appendChild(imgBox);
            card.appendChild(body);
            listBox.appendChild(card);
          });
          wrap.appendChild(listBox);

          var foot = document.createElement("div");
          foot.className = "negm-nes-footer";
          foot.appendChild(document.createTextNode("تغذية مجانية ومختومة عبر NEGM_NES v3.0 — "));
          var fLink = document.createElement("a");
          fLink.href = HOST;
          fLink.target = "_blank";
          fLink.rel = "noopener noreferrer";
          fLink.textContent = "negmnews.web.app";
          foot.appendChild(fLink);
          wrap.appendChild(foot);
        })
        .catch(function (err) {
          status.textContent = "تعذر تحميل الأخبار: " + (err && err.message ? err.message : "تحقق من مفتاح NEGM_NES");
        });
    }

    drawOnce(false);
    if (refreshSec > 0) {
      var timer = setInterval(function () { drawOnce(true); }, refreshSec * 1000);
      activeTimers.set(containerEl, timer);
    }
  }

  function renderWidget(scriptEl) {
    var key = scriptEl.getAttribute("data-negm-key") || "";
    if (!key) return;
    var mount = document.createElement("div");
    scriptEl.parentNode.insertBefore(mount, scriptEl.nextSibling);
    mountIntoContainer(mount, {
      key: key,
      limit: scriptEl.getAttribute("data-limit"),
      theme: scriptEl.getAttribute("data-theme"),
      category: scriptEl.getAttribute("data-cat"),
      layout: scriptEl.getAttribute("data-layout") || "grid",
      accent: scriptEl.getAttribute("data-accent") || "crimson",
      summary: scriptEl.getAttribute("data-summary") !== "0",
      refreshSec: scriptEl.getAttribute("data-refresh") || 0
    });
  }

  window.NEGM_NES = {
    version: "3.0.0",
    id: "NEGM_NES",
    host: HOST,
    endpoint: REST_QUERY_URL,
    maxPerMinute: MAX_PER_MIN,
    fetchArticles: fetchArticles,
    fetchArticlesWithMeta: fetchArticlesWithMeta,
    mount: mountIntoContainer
  };

  function bootWidgets() {
    var scripts = document.querySelectorAll("script[data-negm-key]");
    for (var i = 0; i < scripts.length; i++) {
      if (scripts[i].getAttribute("data-negm-rendered") === "1") continue;
      scripts[i].setAttribute("data-negm-rendered", "1");
      renderWidget(scripts[i]);
    }
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", bootWidgets);
  } else {
    bootWidgets();
  }
})();
