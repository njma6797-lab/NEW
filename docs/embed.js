/*!
 * NEGM_NES Free Watermarked News Syndication Widget & API
 * Official publisher: NEGM NEWS (https://negmnews.web.app)
 * Usage:
 *   <script src="https://negmnews.web.app/embed.js"
 *           data-negm-key="NEGM_NES_XXXXXXXXXXXX"
 *           data-limit="6"
 *           data-theme="dark"
 *           data-cat="all"
 *           async></script>
 */
(function () {
  "use strict";

  var PROJECT_ID = "gen-lang-client-0743326320";
  var HOST = "https://negmnews.web.app";
  var REST_QUERY_URL = "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID + "/databases/(default)/documents:runQuery";
  var KEY_REGEX = /^NEGM_NES_[A-Za-z0-9_-]{12,48}$/;
  var CACHE_TTL_MS = 60 * 1000;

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

  function buildArticleObject(doc) {
    var parts = String(doc.name || "").split("/");
    var id = parts[parts.length - 1] || "";
    var f = doc.fields || {};
    var title = String(decodeField(f.title) || "").trim();
    var summary = String(decodeField(f.summary) || decodeField(f.content) || "").trim();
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

  async function fetchArticles(options) {
    options = options || {};
    var key = String(options.key || "").trim();
    if (!KEY_REGEX.test(key)) {
      throw new Error("Invalid NEGM_NES API key format. Expected NEGM_NES_XXXXXXXXXXXX");
    }
    var limit = Math.max(1, Math.min(20, Number(options.limit) || 6));
    var category = String(options.category || "all").trim().toLowerCase();
    var cacheKey = "negm_nes_cache_" + category + "_" + limit;

    try {
      var rawCache = localStorage.getItem(cacheKey);
      if (rawCache) {
        var parsed = JSON.parse(rawCache);
        if (parsed && Date.now() - parsed.ts < CACHE_TTL_MS && Array.isArray(parsed.items)) {
          return parsed.items;
        }
      }
    } catch (_) {}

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
        limit: Math.min(40, limit * 3)
      }
    };

    var resp = await fetch(REST_QUERY_URL, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body)
    });
    if (!resp.ok) {
      throw new Error("NEGM_NES feed error: HTTP " + resp.status);
    }
    var rows = await resp.json();
    var items = [];
    for (var i = 0; i < rows.length; i++) {
      if (rows[i] && rows[i].document) {
        items.push(buildArticleObject(rows[i].document));
      }
    }
    if (category === "breaking") {
      items = items.filter(function (a) { return a.breaking; });
    }
    items.sort(function (a, b) {
      if (a.breaking !== b.breaking) return a.breaking ? -1 : 1;
      return String(b.publishedAt).localeCompare(String(a.publishedAt));
    });
    items = dedupeArticles(items).slice(0, limit);

    try {
      localStorage.setItem(cacheKey, JSON.stringify({ ts: Date.now(), items: items }));
    } catch (_) {}

    return items;
  }

  function injectStylesOnce() {
    if (document.getElementById("negm-nes-widget-style")) return;
    var css = [
      ".negm-nes-wrap{font-family:system-ui,-apple-system,'Segoe UI',Tahoma,Arial,sans-serif;direction:rtl;box-sizing:border-box;border-radius:14px;padding:14px;border:1px solid rgba(200,16,46,.38);background:#0c111e;color:#f8fafc;}",
      ".negm-nes-wrap.is-light{background:#fff;color:#0f172a;border-color:rgba(200,16,46,.28);}",
      ".negm-nes-head{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:12px;padding-bottom:8px;border-bottom:1px solid rgba(148,163,184,.22);}",
      ".negm-nes-brand{display:flex;align-items:center;gap:8px;font-weight:900;font-size:14px;color:#fff;}",
      ".negm-nes-wrap.is-light .negm-nes-brand{color:#0f172a;}",
      ".negm-nes-dot{width:8px;height:8px;border-radius:999px;background:#ff2252;box-shadow:0 0 10px #ff2252;}",
      ".negm-nes-head a{font-size:12px;color:#00e5ff;text-decoration:none;font-weight:700;}",
      ".negm-nes-wrap.is-light .negm-nes-head a{color:#c8102e;}",
      ".negm-nes-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(230px,1fr));gap:12px;}",
      ".negm-nes-card{display:flex;flex-direction:column;border-radius:12px;overflow:hidden;border:1px solid rgba(148,163,184,.22);background:rgba(255,255,255,.04);text-decoration:none;color:inherit;transition:transform .2s ease,border-color .2s ease;}",
      ".negm-nes-wrap.is-light .negm-nes-card{background:#f8fafc;}",
      ".negm-nes-card:hover{transform:translateY(-2px);border-color:#00e5ff;}",
      ".negm-nes-imgbox{position:relative;aspect-ratio:16/10;background:#070a12;overflow:hidden;}",
      ".negm-nes-imgbox img{width:100%;height:100%;object-fit:cover;display:block;}",
      ".negm-nes-wm{position:absolute;top:8px;right:8px;background:rgba(200,16,46,.92);color:#fff;font-size:10px;font-weight:900;padding:3px 7px;border-radius:5px;letter-spacing:.3px;box-shadow:0 2px 8px rgba(0,0,0,.45);}",
      ".negm-nes-wm-foot{position:absolute;bottom:0;left:0;right:0;background:linear-gradient(transparent,rgba(0,0,0,.78));color:#fff;font-size:10px;font-weight:700;padding:12px 8px 5px;}",
      ".negm-nes-body{padding:10px;display:flex;flex-direction:column;gap:6px;flex:1;}",
      ".negm-nes-cat{font-size:11px;font-weight:800;color:#ff4d72;}",
      ".negm-nes-title{font-size:13.5px;font-weight:800;line-height:1.4;margin:0;}",
      ".negm-nes-sum{font-size:12px;opacity:.82;line-height:1.45;margin:0;flex:1;}",
      ".negm-nes-attr{font-size:10.5px;color:#38bdf8;font-weight:700;padding-top:6px;border-top:1px dashed rgba(148,163,184,.25);}",
      ".negm-nes-wrap.is-light .negm-nes-attr{color:#c8102e;}",
      ".negm-nes-footer{margin-top:10px;font-size:11px;opacity:.8;text-align:center;}",
      ".negm-nes-footer a{color:#00e5ff;font-weight:700;text-decoration:none;}",
      ".negm-nes-wrap.is-light .negm-nes-footer a{color:#c8102e;}"
    ].join("");
    var style = document.createElement("style");
    style.id = "negm-nes-widget-style";
    style.textContent = css;
    (document.head || document.documentElement).appendChild(style);
  }

  function mountIntoContainer(containerEl, opts) {
    if (!containerEl) return;
    opts = opts || {};
    var key = String(opts.key || "").trim();
    if (!key) return;
    var limit = Math.max(1, Math.min(20, Number(opts.limit) || 6));
    var theme = String(opts.theme || "dark").toLowerCase();
    var category = String(opts.category || "all").toLowerCase();

    injectStylesOnce();
    var wrap = document.createElement("section");
    wrap.className = "negm-nes-wrap" + (theme === "light" ? " is-light" : "");

    var head = document.createElement("div");
    head.className = "negm-nes-head";
    var brand = document.createElement("div");
    brand.className = "negm-nes-brand";
    var dot = document.createElement("span");
    dot.className = "negm-nes-dot";
    var brandText = document.createElement("span");
    brandText.textContent = "NEGM NEWS • نجم نيوز (بث مباشر)";
    brand.appendChild(dot);
    brand.appendChild(brandText);

    var moreLink = document.createElement("a");
    moreLink.href = HOST;
    moreLink.target = "_blank";
    moreLink.rel = "noopener noreferrer";
    moreLink.textContent = "المصدر الرسمي ↗";
    head.appendChild(brand);
    head.appendChild(moreLink);
    wrap.appendChild(head);

    var status = document.createElement("div");
    status.textContent = "جاري تحميل أحدث الأخبار من شبكة نجم نيوز...";
    status.style.fontSize = "12px";
    status.style.opacity = "0.8";
    wrap.appendChild(status);

    containerEl.innerHTML = "";
    containerEl.appendChild(wrap);

    fetchArticles({ key: key, limit: limit, category: category })
      .then(function (items) {
        status.remove();
        if (!items.length) {
          var empty = document.createElement("div");
          empty.textContent = "لا توجد أخبار متاحة في هذا القسم حالياً.";
          empty.style.fontSize = "12px";
          wrap.appendChild(empty);
          return;
        }
        var grid = document.createElement("div");
        grid.className = "negm-nes-grid";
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
          cat.textContent = (art.breaking ? "🔴 عاجل • " : "") + art.categoryName;
          var h = document.createElement("h4");
          h.className = "negm-nes-title";
          h.textContent = art.title;
          var p = document.createElement("p");
          p.className = "negm-nes-sum";
          p.textContent = art.summary;
          var attr = document.createElement("div");
          attr.className = "negm-nes-attr";
          attr.textContent = "المصدر: نجم نيوز • Mohamed negm ✓";

          body.appendChild(cat);
          body.appendChild(h);
          body.appendChild(p);
          body.appendChild(attr);

          card.appendChild(imgBox);
          card.appendChild(body);
          grid.appendChild(card);
        });
        wrap.appendChild(grid);

        var foot = document.createElement("div");
        foot.className = "negm-nes-footer";
        foot.appendChild(document.createTextNode("تغذية إخبارية مجانية ومختومة عبر NEGM_NES API — "));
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

  function renderWidget(scriptEl) {
    var key = scriptEl.getAttribute("data-negm-key") || "";
    if (!key) return;
    var mount = document.createElement("div");
    scriptEl.parentNode.insertBefore(mount, scriptEl.nextSibling);
    mountIntoContainer(mount, {
      key: key,
      limit: scriptEl.getAttribute("data-limit"),
      theme: scriptEl.getAttribute("data-theme"),
      category: scriptEl.getAttribute("data-cat")
    });
  }

  window.NEGM_NES = {
    version: "1.1.0",
    host: HOST,
    fetchArticles: fetchArticles,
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
