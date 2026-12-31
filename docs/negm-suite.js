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

    // Suite studio is cleanly opened from the mobile "المزيد" tab & header drawer (zero overlap over news headlines).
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
        "@type": "NewsMediaOrganization",
        "name": "نجم نيوز | NEGM NEWS",
        "url": "https://negmnews.web.app/",
        "logo": {
          "@type": "ImageObject",
          "url": "https://negmnews.web.app/assets/logo.png"
        }
      },
      "datePublished": art.publishedAt || new Date().toISOString(),
      "mainEntityOfPage": `https://negmnews.web.app/news/${encodeURIComponent(art.id || "")}.html`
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

  // 6) Voice Search Injection (#128) — zero numeric codes, friendly Arabic messages
  function wireVoiceSearch() {
    const input = document.getElementById("searchInput");
    if (!input || document.getElementById("negmVoiceBtn")) return;
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    const btn = document.createElement("button");
    btn.id = "negmVoiceBtn";
    btn.type = "button";
    btn.className = "negm-suite-chip";
    btn.setAttribute("aria-label", "بحث صوتي");
    btn.textContent = "🎤 بحث صوتي";

    let feedbackEl = document.getElementById("negmVoiceFeedback");
    if (!feedbackEl) {
      feedbackEl = document.createElement("div");
      feedbackEl.id = "negmVoiceFeedback";
      feedbackEl.style.cssText = "display:none;margin-top:6px;padding:8px 12px;border-radius:8px;background:#fef2f2;border:1px solid #fecaca;color:#991b1b;font-size:0.88rem;font-weight:600";
      input.parentElement?.after(feedbackEl);
    }
    const showVoiceMsg = (msg) => {
      if (!msg) { feedbackEl.style.display = "none"; feedbackEl.textContent = ""; return; }
      feedbackEl.textContent = msg;
      feedbackEl.style.display = "block";
    };

    btn.addEventListener("click", () => {
      if (!SR) {
        showVoiceMsg("البحث الصوتي غير مدعوم في هذا المتصفح. يمكنك الكتابة مباشرة.");
        return;
      }
      showVoiceMsg("");
      let rec;
      try {
        rec = new SR();
      } catch {
        showVoiceMsg("تعذر تشغيل خدمة التعرف على الصوت الآن. حاول مرة أخرى.");
        return;
      }
      rec.lang = document.documentElement.dir === "ltr" ? "en-US" : "ar-EG";
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      btn.textContent = "⏹ جاري الاستماع...";
      rec.onresult = (ev) => {
        const txt = ev.results?.[0]?.[0]?.transcript || "";
        if (txt) {
          input.value = txt;
          input.dispatchEvent(new Event("input", { bubbles: true }));
          prefs.searchHistory = [txt, ...prefs.searchHistory.filter((x) => x !== txt)].slice(0, 15);
          savePrefs(prefs);
        }
        btn.textContent = "🎤 بحث صوتي";
      };
      rec.onerror = (ev) => {
        btn.textContent = "🎤 بحث صوتي";
        const err = String(ev?.error || "");
        if (err === "aborted") return;
        const map = {
          "not-allowed": "تم رفض إذن الميكروفون. اسمح للموقع باستخدام الميكروفون من إعدادات المتصفح.",
          "service-not-allowed": "خدمة البحث الصوتي غير متاحة حاليًا على هذا الجهاز.",
          "audio-capture": "تعذر العثور على ميكروفون متاح. تأكد من توصيله وعدم استخدامه في تطبيق آخر.",
          "no-speech": "لم أسمع صوتًا واضحًا. اضغط على الميكروفون وتحدث بوضوح.",
          "network": "تعذر الاتصال بخدمة الصوت. تأكد من اتصال الإنترنت وحاول مجددًا."
        };
        showVoiceMsg(map[err] || "حدث خلل مؤقت أثناء الاستماع. حاول مرة أخرى.");
      };
      rec.onend = () => {
        btn.textContent = "🎤 بحث صوتي";
      };
      try {
        rec.start();
      } catch {
        btn.textContent = "🎤 بحث صوتي";
        showVoiceMsg("تعذر بدء الاستماع الآن. تأكد من إذن الميكروفون ثم حاول مجددًا.");
      }
    });
    input.parentElement?.appendChild(btn);
  }

  // 6b) Header & Drawer Notifications Unread Counter Badge
  const NOTIF_READ_KEY = "negm_last_read_notif_ms";
  function updateUnreadBadges(count) {
    const safeCount = Math.max(0, Number(count) || 0);
    const label = safeCount > 99 ? "99+" : String(safeCount);
    let hBadge = document.getElementById("headerNotifBadge");
    if (hBadge) {
      hBadge.textContent = label;
      hBadge.style.display = safeCount > 0 ? "inline-flex" : "none";
    }
    let dBadge = document.getElementById("drawerNotifBadge");
    if (dBadge) {
      dBadge.textContent = label;
      dBadge.style.display = safeCount > 0 ? "inline-flex" : "none";
    }
  }
  window.negmSetUnreadCount = updateUnreadBadges;
  window.negmMarkNotificationsRead = function () {
    try { localStorage.setItem(NOTIF_READ_KEY, String(Date.now())); } catch {}
    updateUnreadBadges(0);
  };
  function wireNotificationBadges() {
    const headerBar = document.querySelector("header .header-actions, header .top-actions, header");
    if (headerBar && !document.getElementById("headerNotifBtn")) {
      const wrap = document.createElement("span");
      wrap.className = "negm-notif-wrap";
      const btn = document.createElement("button");
      btn.id = "headerNotifBtn";
      btn.type = "button";
      btn.className = "negm-notif-btn";
      btn.setAttribute("aria-label", "الإشعارات");
      btn.title = "الإشعارات";
      btn.innerHTML = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg><span id="headerNotifBadge" class="negm-notif-badge" style="display:none">0</span>';
      btn.addEventListener("click", () => {
        window.negmMarkNotificationsRead();
        if (typeof window.negmOpenNotifications === "function") window.negmOpenNotifications();
        else openSuiteDrawer();
      });
      wrap.appendChild(btn);
      headerBar.prepend(wrap);
    }
    // Wire drawer badge if a drawer notification button/link exists
    const drawerLink = document.querySelector("[data-drawer-notif], a[href*='notif'], #drawerNotificationsBtn");
    if (drawerLink && !document.getElementById("drawerNotifBadge")) {
      const b = document.createElement("span");
      b.id = "drawerNotifBadge";
      b.className = "drawer-notif-badge-inline";
      b.style.display = "none";
      b.textContent = "0";
      drawerLink.appendChild(b);
      drawerLink.addEventListener("click", () => window.negmMarkNotificationsRead());
    }
    const storedUnread = Number(localStorage.getItem("negm_unread_notif_count") || "0");
    if (storedUnread > 0) updateUnreadBadges(storedUnread);
  }

  // 6c) Web Speech TTS with voiceschanged + Sticky Mini Audio Player
  let ttsState = { active: false, paused: false, rate: 1, title: "", chunks: [], idx: 0, lang: "ar-EG" };
  function ensureTtsVoices(cb) {
    if (!("speechSynthesis" in window)) { cb([]); return; }
    const existing = window.speechSynthesis.getVoices();
    if (existing && existing.length > 0) { cb(existing); return; }
    let done = false;
    const finish = () => {
      if (done) return;
      done = true;
      cb(window.speechSynthesis.getVoices() || []);
    };
    window.speechSynthesis.onvoiceschanged = finish;
    setTimeout(finish, 900);
  }
  function chunkSpeechText(text, maxLen = 220) {
    const clean = String(text || "").replace(/\s+/g, " ").trim();
    if (!clean) return [];
    const parts = clean.split(/([.،!؟؛\n]+)/);
    const out = [];
    let buf = "";
    for (const p of parts) {
      if ((buf + p).length > maxLen && buf.trim()) {
        out.push(buf.trim());
        buf = p;
      } else {
        buf += p;
      }
    }
    if (buf.trim()) out.push(buf.trim());
    return out;
  }
  function renderMiniAudioPlayer(warningMsg) {
    let el = document.getElementById("negmMiniAudioPlayer");
    if (!el) {
      el = document.createElement("div");
      el.id = "negmMiniAudioPlayer";
      el.innerHTML = `
        <button type="button" id="negmTtsPlayPause" aria-label="تشغيل أو إيقاف">⏸</button>
        <div class="negm-tts-meta"><strong id="negmTtsTitle"></strong><small id="negmTtsSub"></small></div>
        <button type="button" id="negmTtsSpeed" aria-label="سرعة القراءة">1.0x</button>
        <button type="button" id="negmTtsClose" aria-label="إغلاق المشغل">✕</button>
      `;
      document.body.appendChild(el);
      document.getElementById("negmTtsPlayPause").addEventListener("click", () => {
        if (!("speechSynthesis" in window)) return;
        if (ttsState.paused) {
          ttsState.paused = false;
          speakNextChunk();
        } else {
          ttsState.paused = true;
          window.speechSynthesis.cancel();
        }
        renderMiniAudioPlayer();
      });
      document.getElementById("negmTtsSpeed").addEventListener("click", () => {
        const speeds = [0.8, 1.0, 1.25, 1.5];
        const nextIdx = (speeds.indexOf(ttsState.rate) + 1) % speeds.length;
        ttsState.rate = speeds[nextIdx];
        if (ttsState.active && !ttsState.paused) {
          window.speechSynthesis.cancel();
          speakNextChunk();
        }
        renderMiniAudioPlayer();
      });
      document.getElementById("negmTtsClose").addEventListener("click", () => {
        if ("speechSynthesis" in window) window.speechSynthesis.cancel();
        ttsState.active = false;
        ttsState.paused = false;
        el.style.display = "none";
      });
    }
    el.style.display = ttsState.active || warningMsg ? "flex" : "none";
    const tEl = document.getElementById("negmTtsTitle");
    const sEl = document.getElementById("negmTtsSub");
    const ppEl = document.getElementById("negmTtsPlayPause");
    const spEl = document.getElementById("negmTtsSpeed");
    if (tEl) tEl.textContent = ttsState.title || "نجم نيوز • استماع";
    if (sEl) sEl.textContent = warningMsg || (ttsState.paused ? "متوقف مؤقتًا" : "جاري القراءة الصوتية...");
    if (ppEl) ppEl.textContent = ttsState.paused ? "▶" : "⏸";
    if (spEl) spEl.textContent = ttsState.rate + "x";
  }
  function speakNextChunk() {
    if (!ttsState.active || ttsState.paused || ttsState.idx >= ttsState.chunks.length) {
      if (ttsState.idx >= ttsState.chunks.length) {
        ttsState.active = false;
        renderMiniAudioPlayer();
      }
      return;
    }
    const u = new SpeechSynthesisUtterance(ttsState.chunks[ttsState.idx]);
    u.lang = ttsState.lang;
    u.rate = ttsState.rate;
    const voices = window.speechSynthesis.getVoices() || [];
    const targetPrefix = ttsState.lang.slice(0, 2);
    const v = voices.find((item) => (item.lang || "").toLowerCase().startsWith(targetPrefix));
    if (v) u.voice = v;
    u.onend = () => {
      if (!ttsState.active || ttsState.paused) return;
      ttsState.idx += 1;
      speakNextChunk();
    };
    u.onerror = () => {
      ttsState.paused = true;
      renderMiniAudioPlayer("تعذر إكمال القراءة الصوتية على هذا المتصفح.");
    };
    window.speechSynthesis.speak(u);
  }
  window.negmPlayArticleAudio = function (title, bodyText, langCode) {
    if (!("speechSynthesis" in window)) {
      ttsState.active = false;
      renderMiniAudioPlayer("خاصية القراءة الصوتية غير مدعومة في هذا المتصفح.");
      return;
    }
    window.speechSynthesis.cancel();
    const isEn = String(langCode || "").toLowerCase().startsWith("en");
    ttsState = {
      active: true,
      paused: false,
      rate: ttsState.rate || 1.0,
      title: String(title || ""),
      chunks: chunkSpeechText(`${title || ""}. ${bodyText || ""}`),
      idx: 0,
      lang: isEn ? "en-US" : "ar-EG"
    };
    renderMiniAudioPlayer("جاري تجهيز الصوت...");
    ensureTtsVoices((voices) => {
      const hasMatch = voices.some((v) => (v.lang || "").toLowerCase().startsWith(isEn ? "en" : "ar"));
      if (!isEn && voices.length > 0 && !hasMatch) {
        ttsState.paused = true;
        renderMiniAudioPlayer("لا يوجد صوت عربي مثبت في المتصفح أو الجهاز.");
        return;
      }
      renderMiniAudioPlayer();
      speakNextChunk();
    });
  };

  // 6d) Mobile 5-Tab Bottom Navigation Bar
  function initMobileBottomNav() {
    if (document.getElementById("negmMobileBottomNav")) return;
    const nav = document.createElement("nav");
    nav.id = "negmMobileBottomNav";
    nav.setAttribute("aria-label", "التنقل الرئيسي");
    const items = [
      { id: "home", label: "الرئيسية", icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10h14V10"/></svg>', action: () => { const el = document.querySelector("[data-tab='home']"); if (el) el.click(); window.scrollTo({ top: 0, behavior: "smooth" }); } },
      { id: "breaking", label: "العاجل", icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 2 4 14h6l-1 8 9-12h-6z"/></svg>', action: () => { const el = document.querySelector("[data-cat='breaking'], [data-ticker-filter='all']"); if (el) el.click(); const grid = document.getElementById("breakingTickerBar") || document.getElementById("newsGrid"); grid?.scrollIntoView({ behavior: "smooth", block: "start" }); } },
      { id: "live", label: "مباشر", icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="3" fill="#c8102e" stroke="none"/><path d="M16.2 7.8a6 6 0 0 1 0 8.4"/><path d="M7.8 16.2a6 6 0 0 1 0-8.4"/><path d="M19.1 4.9a10 10 0 0 1 0 14.2"/><path d="M4.9 19.1a10 10 0 0 1 0-14.2"/></svg>', action: () => { const el = document.querySelector("[data-tab='live'], [data-cat='live'], [data-section='live']"); if (el) el.click(); } },
      { id: "bookmarks", label: "المحفوظات", icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"/></svg>', action: () => { const el = document.querySelector("[data-tab='bookmarks'], #bookmarksTabBtn"); if (el) el.click(); } },
      { id: "more", label: "المزيد", icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" aria-hidden="true"><line x1="4" y1="7" x2="20" y2="7"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="17" x2="20" y2="17"/></svg>', action: () => openSuiteDrawer() }
    ];
    nav.innerHTML = items.map((it, i) => `<button type="button" data-mobile-nav="${it.id}" class="${i === 0 ? "active" : ""}">${it.icon}<small>${it.label}</small></button>`).join("");
    nav.querySelectorAll("button").forEach((b, i) => {
      b.addEventListener("click", () => {
        nav.querySelectorAll("button").forEach((x) => x.classList.remove("active"));
        b.classList.add("active");
        items[i].action();
      });
    });
    document.body.appendChild(nav);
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
              <strong>خط العربي — العناوين (9 خطوط)</strong><br>
              <select id="negmHeadFontSel" style="width:100%;padding:8px;margin-top:6px">
                <option value="Alexandria" style="font-family:'Alexandria',sans-serif">Alexandria — نجم نيوز</option>
                <option value="Cairo" style="font-family:'Cairo',sans-serif">Cairo — نجم نيوز</option>
                <option value="Tajawal" style="font-family:'Tajawal',sans-serif">Tajawal — نجم نيوز</option>
                <option value="Almarai" style="font-family:'Almarai',sans-serif">Almarai — نجم نيوز</option>
                <option value="IBM Plex Sans Arabic" style="font-family:'IBM Plex Sans Arabic',sans-serif">IBM Plex Sans Arabic — نجم نيوز</option>
                <option value="Readex Pro" style="font-family:'Readex Pro',sans-serif">Readex Pro — نجم نيوز</option>
                <option value="El Messiri" style="font-family:'El Messiri',sans-serif">El Messiri — نجم نيوز</option>
                <option value="Amiri" style="font-family:'Amiri',serif">Amiri — نجم نيوز</option>
                <option value="Noto Naskh Arabic" style="font-family:'Noto Naskh Arabic',serif">Noto Naskh Arabic — نجم نيوز</option>
              </select>
              <strong style="display:block;margin-top:8px">خط العربي — النص (9 خطوط)</strong>
              <select id="negmBodyFontSel" style="width:100%;padding:8px;margin-top:4px">
                <option value="IBM Plex Sans Arabic" style="font-family:'IBM Plex Sans Arabic',sans-serif">IBM Plex Sans Arabic — نص القراءة</option>
                <option value="Alexandria" style="font-family:'Alexandria',sans-serif">Alexandria — نص القراءة</option>
                <option value="Cairo" style="font-family:'Cairo',sans-serif">Cairo — نص القراءة</option>
                <option value="Tajawal" style="font-family:'Tajawal',sans-serif">Tajawal — نص القراءة</option>
                <option value="Almarai" style="font-family:'Almarai',sans-serif">Almarai — نص القراءة</option>
                <option value="Readex Pro" style="font-family:'Readex Pro',sans-serif">Readex Pro — نص القراءة</option>
                <option value="El Messiri" style="font-family:'El Messiri',sans-serif">El Messiri — نص القراءة</option>
                <option value="Amiri" style="font-family:'Amiri',serif">Amiri — نص القراءة</option>
                <option value="Noto Naskh Arabic" style="font-family:'Noto Naskh Arabic',serif">Noto Naskh Arabic — نص القراءة</option>
              </select>
              <strong style="display:block;margin-top:10px">خط الإنجليزي — العناوين</strong>
              <select id="negmEnHeadFontSel" style="width:100%;padding:8px;margin-top:4px">
                <option value="Playfair Display" style="font-family:'Playfair Display',serif">Playfair Display</option>
                <option value="Merriweather" style="font-family:'Merriweather',serif">Merriweather</option>
                <option value="Source Serif 4" style="font-family:'Source Serif 4',serif">Source Serif 4</option>
                <option value="Inter" style="font-family:'Inter',sans-serif">Inter</option>
              </select>
              <strong style="display:block;margin-top:8px">خط الإنجليزي — النص</strong>
              <select id="negmEnBodyFontSel" style="width:100%;padding:8px;margin-top:4px">
                <option value="Inter" style="font-family:'Inter',sans-serif">Inter</option>
                <option value="Source Serif 4" style="font-family:'Source Serif 4',serif">Source Serif 4</option>
                <option value="Merriweather" style="font-family:'Merriweather',serif">Merriweather</option>
                <option value="Playfair Display" style="font-family:'Playfair Display',serif">Playfair Display</option>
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
      document.getElementById("negmEnHeadFontSel").addEventListener("change", (e) => { prefs.enHeadFont = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmEnBodyFontSel").addEventListener("change", (e) => { prefs.enBodyFont = e.target.value; savePrefs(prefs); applyPrefs(); });
      document.getElementById("negmResetFontsBtn").addEventListener("click", () => {
        prefs.headFont = "Alexandria"; prefs.bodyFont = "IBM Plex Sans Arabic";
        prefs.enHeadFont = "Playfair Display"; prefs.enBodyFont = "Inter";
        prefs.headScale = "1"; prefs.bodyScale = "1";
        savePrefs(prefs); applyPrefs();
        syncDrawerUi();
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
    setVal("negmEnHeadFontSel", prefs.enHeadFont);
    setVal("negmEnBodyFontSel", prefs.enBodyFont);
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
    wireNotificationBadges();
    initMobileBottomNav();
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
