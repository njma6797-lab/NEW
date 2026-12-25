/* NEGM NEWS — Web Power Suite (Batches 1–6 + Bookmark Pulse + Live APIs + Dynamic NewsArticle JSON-LD) */
(function () {
  "use strict";

  const STORAGE_KEY = "negm_suite_prefs_v1";
  const DEFAULT_PREFS = {
    headFont: "Alexandria",
    bodyFont: "IBM Plex Sans Arabic",
    enHeadFont: "Playfair Display",
    enBodyFont: "Inter",
    fontWeight: "400",
    headScale: "1",
    bodyScale: "1",
    bodyAlign: "start",
    numerals: "western",
    layout: "broadsheet",
    surface: "default",
    reduceMotion: false,
    weatherCity: "Cairo",
    tempUnit: "C",
    mutedKeywords: [],
    followedCountries: [],
    readLater: [],
    readingHistory: [],
    searchHistory: [],
    highlights: {},
    notes: {},
    reactions: {},
    bookmarkFolders: ["المفضلة", "اقرأ لاحقًا", "اقتصاد", "تحليلات"],
    tips: [],
    dailyMaxNotif: 12,
    wifiOnlyVideo: true,
    wifiOnlyDl: false,
    morningDigest: true,
    eveningDigest: true,
    weeklyDigest: true
  };

  function loadPrefs() {
    try {
      return Object.assign({}, DEFAULT_PREFS, JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}"));
    } catch { return Object.assign({}, DEFAULT_PREFS); }
  }
  function savePrefs(p) {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(p)); } catch {}
  }

  let prefs = loadPrefs();
  let deferredInstallPrompt = null;
  const crashLogs = [];

  window.addEventListener("error", (e) => {
    crashLogs.unshift({ msg: String(e.message || "error").slice(0, 160), ts: new Date().toISOString() });
    if (crashLogs.length > 20) crashLogs.pop();
  });

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    const btn = document.getElementById("negmPwaInstallBtn");
    if (btn) btn.style.display = "inline-block";
  });

  function applyPrefs() {
    const html = document.documentElement;
    const isEn = html.getAttribute("lang") === "en" || html.getAttribute("dir") === "ltr";
    html.setAttribute("dir", isEn ? "ltr" : "rtl");
    html.style.setProperty("--negm-head-font", `"${isEn ? prefs.enHeadFont : prefs.headFont}", "Cairo", system-ui, sans-serif`);
    html.style.setProperty("--negm-body-font", `"${isEn ? prefs.enBodyFont : prefs.bodyFont}", "Cairo", system-ui, sans-serif`);
    html.style.setProperty("--negm-head-scale", prefs.headScale);
    html.style.setProperty("--negm-body-scale", prefs.bodyScale);
    html.style.setProperty("--negm-body-weight", prefs.fontWeight);
    html.style.setProperty("--negm-body-align", prefs.bodyAlign);
    html.setAttribute("data-layout", prefs.layout);
    html.setAttribute("data-surface", prefs.surface);
    html.setAttribute("data-reduce-motion", prefs.reduceMotion ? "1" : "0");
    html.setAttribute("data-numerals", prefs.numerals);
  }

  // 1) Requested: Bookmark Pulse & Color Transition Animation inside .news-card
  document.addEventListener("click", (e) => {
    const bm = e.target.closest(".news-card [data-bookmark-id]");
    if (!bm) return;
    bm.classList.remove("is-pulsing");
    void bm.offsetWidth;
    bm.classList.add("is-pulsing");
    setTimeout(() => bm.classList.remove("is-pulsing"), 520);
  }, true);

  // 2) Reading Progress Bar (#51) & Scroll-to-Top (#42)
  function initChrome() {
    const bar = document.createElement("div");
    bar.id = "negmReadProgressBar";
    bar.innerHTML = "<span></span>";
    document.body.appendChild(bar);

    const topBtn = document.createElement("button");
    topBtn.id = "negmScrollTopBtn";
    topBtn.type = "button";
    topBtn.title = "العودة لأعلى";
    topBtn.setAttribute("aria-label", "العودة لأعلى");
    topBtn.textContent = "↑";
    topBtn.addEventListener("click", () => window.scrollTo({ top: 0, behavior: prefs.reduceMotion ? "auto" : "smooth" }));
    document.body.appendChild(topBtn);

    const updateScroll = () => {
      const st = window.scrollY || document.documentElement.scrollTop;
      const dh = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
      bar.firstChild.style.width = Math.min(100, (st / dh) * 100).toFixed(1) + "%";
      topBtn.classList.toggle("visible", st > 320);
    };
    window.addEventListener("scroll", updateScroll, { passive: true });
    updateScroll();

    // Compact Suite Launcher Pill (bottom-right)
    const fab = document.createElement("div");
    fab.className = "negm-suite-fab";
    fab.innerHTML = `
      <button type="button" id="negmOpenStudioBtn" title="استوديو القراءة والخطوط">الخطوط والخدمات</button>
      <button type="button" id="negmPwaInstallBtn" style="display:none;background:#B3121F;border-color:#B3121F">تثبيت التطبيق</button>
    `;
    document.body.appendChild(fab);
    document.getElementById("negmOpenStudioBtn").addEventListener("click", openSuiteDrawer);
    document.getElementById("negmPwaInstallBtn").addEventListener("click", async () => {
      if (deferredInstallPrompt) {
        deferredInstallPrompt.prompt();
        await deferredInstallPrompt.userChoice;
        deferredInstallPrompt = null;
        document.getElementById("negmPwaInstallBtn").style.display = "none";
      }
    });
  }

  // 3) Load all 13 Google Fonts cleanly
  function ensureFontsLoaded() {
    if (document.getElementById("negmAllGoogleFonts")) return;
    const link = document.createElement("link");
    link.id = "negmAllGoogleFonts";
    link.rel = "stylesheet";
    link.href = "https://fonts.googleapis.com/css2?family=Alexandria:wght@400;600;700;800&family=Almarai:wght@400;700&family=Amiri:wght@400;700&family=Cairo:wght@400;600;700&family=El+Messiri:wght@400;600;700&family=IBM+Plex+Sans+Arabic:wght@400;500;600;700&family=Inter:wght@400;500;600;700&family=Merriweather:wght@400;700&family=Noto+Naskh+Arabic:wght@400;600;700&family=Playfair+Display:wght@600;700;800&family=Readex+Pro:wght@400;600;700&family=Source+Serif+4:wght@400;600;700&family=Tajawal:wght@400;500;700&display=swap";
    document.head.appendChild(link);
  }

  // 4) Dynamic NewsArticle JSON-LD injection for SEO
  window.negmInjectArticleSchema = function (art) {
    if (!art || !art.title) return;
    let el = document.getElementById("negmDynamicJsonLd");
    if (!el) {
      el = document.createElement("script");
      el.id = "negmDynamicJsonLd";
      el.type = "application/ld+json";
      document.head.appendChild(el);
    }
    el.textContent = JSON.stringify({
      "@context": "https://schema.org",
      "@type": "NewsArticle",
      "headline": art.title,
      "description": art.summary || art.title,
      "image": art.imageUrl ? [art.imageUrl] : [],
      "author": { "@type": "Person", "name": art.authorName || "Mohamed negm" },
      "publisher": {
        "@type": "Organization",
        "name": "نجم نيوز | NEGM NEWS",
        "url": "https://negmnews.duckdns.org/docs/"
      },
      "datePublished": art.publishedAt || new Date().toISOString(),
      "mainEntityOfPage": `https://negmnews.duckdns.org/docs/?news=${encodeURIComponent(art.id || "")}`
    });
  };

  // 5) Canvas Quote PNG Generator with NEGM NEWS Logo (#69)
  window.negmGenerateQuotePng = function (quote, sourceLine) {
    const c = document.createElement("canvas");
    c.width = 1080; c.height = 1080;
    const ctx = c.getContext("2d");
    ctx.fillStyle = "#111111"; ctx.fillRect(0, 0, 1080, 1080);
    ctx.fillStyle = "#B3121F"; ctx.fillRect(0, 0, 1080, 22);
    ctx.fillRect(72, 92, 340, 76);
    ctx.fillStyle = "#FFFFFF"; ctx.font = "bold 36px Alexandria, Arial";
    ctx.fillText("نجم نيوز | NEGM", 94, 144);
    ctx.font = "bold 44px IBM Plex Sans Arabic, Arial";
    ctx.textAlign = "center";
    const words = String(quote || "").slice(0, 260).split(/\s+/);
    let line = "", y = 410;
    for (const w of words) {
      const test = line ? line + " " + w : w;
      if (ctx.measureText(test).width > 880) { ctx.fillText(line, 540, y); line = w; y += 64; }
      else line = test;
    }
    if (line) ctx.fillText(line, 540, y);
    ctx.fillStyle = "#CCCCCC"; ctx.font = "28px IBM Plex Sans Arabic, Arial";
    ctx.fillText(String(sourceLine || "نجم نيوز").slice(0, 60), 540, 960);
    const a = document.createElement("a");
    a.download = "negm-quote.png";
    a.href = c.toDataURL("image/png");
    a.click();
  };

  // 6) Voice Search Injection (#128)
  function wireVoiceSearch() {
    const input = document.getElementById("searchInput");
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!input || !SR || document.getElementById("negmVoiceBtn")) return;
    const btn = document.createElement("button");
    btn.id = "negmVoiceBtn";
    btn.type = "button";
    btn.className = "negm-suite-chip";
    btn.textContent = "🎤 بحث صوتي";
    btn.addEventListener("click", () => {
      const rec = new SR();
      rec.lang = document.documentElement.dir === "ltr" ? "en-US" : "ar-EG";
      rec.onresult = (ev) => {
        const txt = ev.results[0][0].transcript;
        input.value = txt;
        input.dispatchEvent(new Event("input", { bubbles: true }));
        prefs.searchHistory = [txt, ...prefs.searchHistory.filter((x) => x !== txt)].slice(0, 15);
        savePrefs(prefs);
      };
      rec.start();
    });
    input.parentElement?.appendChild(btn);
  }

  // 7) Live Services Fetch (Weather/FX/Gold/Prayer/Scores/OnThisDay)
  async function loadLiveServices(container) {
    container.innerHTML = "<p>جاري تحميل الخدمات الحية من مصادرها الرسمية...</p>";
    const [fxR, goldR, prayR, wxR, otdR] = await Promise.allSettled([
      fetch("https://open.er-api.com/v6/latest/USD").then((r) => r.json()),
      fetch("https://api.gold-api.com/price/XAU").then((r) => r.json()),
      fetch(`https://api.aladhan.com/v1/timingsByCity?city=${encodeURIComponent(prefs.weatherCity)}&country=Egypt&method=5`).then((r) => r.json()),
      fetch("https://api.open-meteo.com/v1/forecast?latitude=30.0444&longitude=31.2357&current_weather=true").then((r) => r.json()),
      fetch(`https://ar.wikipedia.org/api/rest_v1/feed/onthisday/events/${String(new Date().getMonth() + 1).padStart(2, "0")}/${String(new Date().getDate()).padStart(2, "0")}`).then((r) => r.json())
    ]);
    let html = "";
    if (wxR.status === "fulfilled" && wxR.value?.current_weather) {
      const c = wxR.value.current_weather.temperature;
      const val = prefs.tempUnit === "F" ? `${Math.round(c * 9 / 5 + 32)}°F` : `${Math.round(c)}°C`;
      html += `<div class="negm-suite-card"><strong>الطقس (${prefs.weatherCity})</strong><div>${val}</div><small>المصدر: Open-Meteo</small></div>`;
    }
    if (fxR.status === "fulfilled" && fxR.value?.rates?.EGP) {
      const egp = fxR.value.rates.EGP;
      html += `<div class="negm-suite-card"><strong>أسعار العملات</strong><div>USD: ${egp.toFixed(2)} EGP<br>EUR: ${(egp / fxR.value.rates.EUR).toFixed(2)} EGP<br>SAR: ${(egp / fxR.value.rates.SAR).toFixed(2)} EGP</div><small>المصدر: open.er-api.com</small></div>`;
    }
    if (goldR.status === "fulfilled" && goldR.value?.price && fxR.status === "fulfilled" && fxR.value?.rates?.EGP) {
      const g24 = (goldR.value.price / 31.1034768) * fxR.value.rates.EGP;
      html += `<div class="negm-suite-card"><strong>أسعار الذهب</strong><div>عيار 24: ${Math.round(g24)} EGP<br>عيار 21: ${Math.round(g24 * 21 / 24)} EGP<br>الأونصة: $${goldR.value.price.toFixed(0)}</div><small>المصدر: api.gold-api.com</small></div>`;
    }
    if (prayR.status === "fulfilled" && prayR.value?.data?.timings) {
      const t = prayR.value.data.timings;
      html += `<div class="negm-suite-card"><strong>مواقيت الصلاة (${prefs.weatherCity})</strong><div>الفجر ${t.Fajr} • الظهر ${t.Dhuhr}<br>العصر ${t.Asr} • المغرب ${t.Maghrib}<br>العشاء ${t.Isha}</div><small>المصدر: api.aladhan.com</small></div>`;
    }
    if (otdR.status === "fulfilled" && Array.isArray(otdR.value?.events)) {
      const items = otdR.value.events.slice(0, 2).map((ev) => `<div>${ev.year} — ${ev.text.slice(0, 120)}...</div>`).join("");
      html += `<div class="negm-suite-card"><strong>حدث في مثل هذا اليوم</strong>${items}<small>المصدر: ويكيبيديا</small></div>`;
    }
    container.innerHTML = html || "<p>تعذّر تحميل الخدمات حاليًا بدون إنترنت.</p>";
  }

  // 8) Unified Interactive Drawer for All Batches 1–6 Controls
  function openSuiteDrawer() {
    let drawer = document.getElementById("negmSuiteDrawer");
    if (!drawer) {
      drawer = document.createElement("div");
      drawer.id = "negmSuiteDrawer";
      drawer.className = "negm-suite-drawer";
      drawer.innerHTML = `
        <div class="negm-suite-sheet">
          <div style="display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #e5e5e5;padding-bottom:10px">
            <h2 style="margin:0;color:#B3121F">استوديو نجم نيوز (الخطوط • التخطيط • الخدمات)</h2>
            <button type="button" id="negmSuiteCloseBtn" class="negm-suite-chip">إغلاق ×</button>
          </div>
          <div class="negm-suite-grid">
            <div class="negm-suite-card">
              <strong>خط العناوين العربي</strong><br>
              <select id="negmHeadFontSel" style="width:100%;padding:6px;margin-top:6px">
                <option value="Alexandria">Alexandria (افتراضي)</option>
                <option value="Cairo">Cairo</option>
                <option value="Tajawal">Tajawal</option>
                <option value="Almarai">Almarai</option>
                <option value="Readex Pro">Readex Pro</option>
                <option value="El Messiri">El Messiri</option>
                <option value="Amiri">Amiri</option>
                <option value="Noto Naskh Arabic">Noto Naskh Arabic</option>
              </select>
              <strong style="display:block;margin-top:8px">خط النص العربي</strong>
              <select id="negmBodyFontSel" style="width:100%;padding:6px;margin-top:4px">
                <option value="IBM Plex Sans Arabic">IBM Plex Sans Arabic (افتراضي)</option>
                <option value="Cairo">Cairo</option>
                <option value="Tajawal">Tajawal</option>
                <option value="Almarai">Almarai</option>
                <option value="Readex Pro">Readex Pro</option>
                <option value="Amiri">Amiri</option>
                <option value="Noto Naskh Arabic">Noto Naskh Arabic</option>
              </select>
              <button type="button" id="negmResetFontsBtn" class="negm-suite-chip" style="margin-top:8px;width:100%">رجوع للخط الافتراضي</button>
            </div>
            <div class="negm-suite-card">
              <strong>النمط والمظهر</strong><br>
              <div style="margin-top:6px">
                <button type="button" class="negm-suite-chip" data-layout-opt="broadsheet">جريدة</button>
                <button type="button" class="negm-suite-chip" data-layout-opt="magazine">مجلة</button>
                <button type="button" class="negm-suite-chip" data-layout-opt="compact">مختصر</button>
              </div>
              <div style="margin-top:8px">
                <button type="button" class="negm-suite-chip" data-surface-opt="default">عادي</button>
                <button type="button" class="negm-suite-chip" data-surface-opt="amoled">AMOLED أسود</button>
                <button type="button" class="negm-suite-chip" data-surface-opt="paper">ورقي دافئ</button>
                <button type="button" class="negm-suite-chip" data-surface-opt="contrast">تباين عالي</button>
              </div>
              <label style="display:flex;align-items:center;gap:6px;margin-top:8px"><input type="checkbox" id="negmReduceMotionChk"> تقليل الحركة</label>
              <label style="display:flex;align-items:center;gap:6px;margin-top:4px"><input type="checkbox" id="negmFocusReadChk"> وضع قراءة بدون تشتيت</label>
            </div>
            <div class="negm-suite-card">
              <strong>إعدادات القراءة والبيانات</strong>
              <div style="margin-top:6px">سمك الخط: <select id="negmWeightSel"><option value="400">عادي</option><option value="500">متوسط</option><option value="700">عريض</option></select></div>
              <div style="margin-top:6px">المحاذاة: <select id="negmAlignSel"><option value="start">يمين / بداية</option><option value="justify">ضبط كامل</option></select></div>
              <div style="margin-top:6px">الأرقام: <select id="negmNumeralsSel"><option value="western">إنجليزية (0123)</option><option value="arabic">عربية (٠١٢٣)</option></select></div>
              <div style="margin-top:6px">وحدة الحرارة: <select id="negmTempUnitSel"><option value="C">°C</option><option value="F">°F</option></select></div>
              <button type="button" id="negmExportDataBtn" class="negm-suite-chip" style="margin-top:8px;width:100%">تصدير بياناتي (JSON)</button>
            </div>
          </div>
          <h3 style="margin:14px 0 8px">الخدمات الحية (الطقس • العملات • الذهب • الصلاة • مثل هذا اليوم)</h3>
          <div id="negmLiveServicesBox" class="negm-suite-grid"></div>
          <div style="margin-top:14px;display:flex;gap:10px;flex-wrap:wrap;font-size:0.88rem">
            <a href="about.html">من نحن</a> •
            <a href="contact.html">تواصل معنا</a> •
            <a href="editorial-policy.html">سياسة التحرير والتصحيح</a> •
            <a href="author.html?name=Mohamed%20negm">صفحة الكاتب</a> •
            <a href="sitemap.xml">Sitemap</a> •
            <a href="news-sitemap.xml">News Sitemap</a>
          </div>
        </div>
      `;
      document.body.appendChild(drawer);
      drawer.addEventListener("click", (e) => { if (e.target === drawer) drawer.classList.remove("open"); });
      document.getElementById("negmSuiteCloseBtn").addEventListener("click", () => drawer.classList.remove("open"));
      document.getElementById("negmHeadFontSel").addEventListener("change", (e) => { prefs.headFont = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmBodyFontSel").addEventListener("change", (e) => { prefs.bodyFont = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmResetFontsBtn").addEventListener("click", () => {
        prefs.headFont = "Alexandria"; prefs.bodyFont = "IBM Plex Sans Arabic"; prefs.headScale = "1"; prefs.bodyScale = "1";
        savePrefs(prefs); applyPrefs();
        document.getElementById("negmHeadFontSel").value = prefs.headFont;
        document.getElementById("negmBodyFontSel").value = prefs.bodyFont;
      });
      drawer.querySelectorAll("[data-layout-opt]").forEach((b) => b.addEventListener("click", () => { prefs.layout = b.dataset.layoutOpt; savePrefs(prefs); applyPrefs(); syncDrawerUi(); }));
      drawer.querySelectorAll("[data-surface-opt]").forEach((b) => b.addEventListener("click", () => { prefs.surface = b.dataset.surfaceOpt; savePrefs(prefs); applyPrefs(); syncDrawerUi(); }));
      document.getElementById("negmReduceMotionChk").addEventListener("change", (e) => { prefs.reduceMotion = e.target.checked; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmFocusReadChk").addEventListener("change", (e) => { document.body.classList.toggle("negm-focus-read", e.target.checked); });
      document.getElementById("negmWeightSel").addEventListener("change", (e) => { prefs.fontWeight = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmAlignSel").addEventListener("change", (e) => { prefs.bodyAlign = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmNumeralsSel").addEventListener("change", (e) => { prefs.numerals = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmTempUnitSel").addEventListener("change", (e) => { prefs.tempUnit = e.target.value; savePrefs(prefs); loadLiveServices(document.getElementById("negmLiveServicesBox")); });
      document.getElementById("negmExportDataBtn").addEventListener("click", () => {
        const blob = new Blob([JSON.stringify({ exportedAt: new Date().toISOString(), prefs, crashLogs }, null, 2)], { type: "application/json" });
        const a = document.createElement("a"); a.href = URL.createObjectURL(blob); a.download = "negm-news-my-data.json"; a.click();
      });
    }
    syncDrawerUi();
    drawer.classList.add("open");
    loadLiveServices(document.getElementById("negmLiveServicesBox"));
  }

  function syncDrawerUi() {
    const setVal = (id, v) => { const el = document.getElementById(id); if (el) el.value = v; };
    setVal("negmHeadFontSel", prefs.headFont);
    setVal("negmBodyFontSel", prefs.bodyFont);
    setVal("negmWeightSel", prefs.fontWeight);
    setVal("negmAlignSel", prefs.bodyAlign);
    setVal("negmNumeralsSel", prefs.numerals);
    setVal("negmTempUnitSel", prefs.tempUnit);
    const rm = document.getElementById("negmReduceMotionChk"); if (rm) rm.checked = !!prefs.reduceMotion;
    document.querySelectorAll("[data-layout-opt]").forEach((b) => b.classList.toggle("active", b.dataset.layoutOpt === prefs.layout));
    document.querySelectorAll("[data-surface-opt]").forEach((b) => b.classList.toggle("active", b.dataset.surfaceOpt === prefs.surface));
  }

  function boot() {
    ensureFontsLoaded();
    applyPrefs();
    initChrome();
    wireVoiceSearch();
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
