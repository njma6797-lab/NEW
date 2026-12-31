/* NEGM NEWS — Newsroom Interactive Layer (Minute Brief Audio, Share Card PNG, Verification Badge, Timeline, Error Report, Catch-up, Interests Reorder, Live Currency/Gold/Prayer) */
(function () {
  "use strict";

  const LAST_VISIT_KEY = "negm_last_visit_ms";
  const CAT_ORDER_KEY = "negm_cat_order_v1";
  const MARKET_CACHE_KEY = "negm_market_prayer_cache_v1";
  const MARKET_CACHE_TTL_MS = 10 * 60 * 1000;

  let briefArticles = [];
  let briefSpeaking = false;
  let briefIndex = 0;
  let currentArticle = null;
  let cachedNewArticles = [];

  function escapeText(v) {
    return String(v ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function safeHttpUrl(raw) {
    try {
      const u = new URL(String(raw || ""), location.href);
      return u.protocol === "https:" || u.protocol === "http:" ? u.href : "";
    } catch (_) {
      return "";
    }
  }

  function relTimeAr(ms) {
    const num = Number(ms) || 0;
    if (!num) return "";
    const diff = Math.max(0, Date.now() - num);
    const min = Math.floor(diff / 60000);
    if (min < 1) return "الآن";
    if (min < 60) return `منذ ${min} د`;
    const hr = Math.floor(min / 60);
    if (hr < 24) return `منذ ${hr} س`;
    const days = Math.floor(hr / 24);
    return `منذ ${days} يوم`;
  }

  // 1) Header notifications button -> scrolls/opens push controls or notification drawer
  function wireHeaderNotifications() {
    const btn = document.getElementById("headerNotifBtn");
    if (!btn) return;
    if (typeof Notification !== "undefined" && Notification.permission === "default") {
      btn.classList.add("has-alerts");
    }
    btn.addEventListener("click", () => {
      const pushBtn = document.getElementById("pushEnableBtn");
      const menuBtn = document.getElementById("navMenuBtn");
      if (pushBtn) {
        if (menuBtn && menuBtn.getAttribute("aria-expanded") !== "true") {
          menuBtn.click();
        }
        setTimeout(() => pushBtn.scrollIntoView({ behavior: "smooth", block: "center" }), 180);
      }
    });
  }

  // 2) "موجز الدقيقة" (5 short stories + sequential Play-All audio)
  function stopBriefAudio() {
    briefSpeaking = false;
    briefIndex = 0;
    try {
      if ("speechSynthesis" in window) window.speechSynthesis.cancel();
    } catch (_) {}
    const btn = document.getElementById("playAllBriefBtn");
    const icon = document.getElementById("playAllBriefIcon");
    const label = document.getElementById("playAllBriefLabel");
    if (btn) {
      btn.classList.remove("is-playing");
      btn.setAttribute("aria-pressed", "false");
    }
    if (icon) icon.textContent = "▶";
    if (label) label.textContent = "تشغيل الموجز بالكامل";
    document.querySelectorAll(".minute-brief-item.is-speaking").forEach((el) => el.classList.remove("is-speaking"));
  }

  function speakBriefStep() {
    if (!briefSpeaking || !("speechSynthesis" in window)) return;
    if (briefIndex >= briefArticles.length) {
      stopBriefAudio();
      return;
    }
    const art = briefArticles[briefIndex];
    document.querySelectorAll(".minute-brief-item").forEach((el, idx) => {
      el.classList.toggle("is-speaking", idx === briefIndex);
    });
    const text = `الخبر رقم ${briefIndex + 1}. ${art.title}. ${String(art.summary || "").slice(0, 140)}`;
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = "ar-EG";
    utter.rate = 1.02;
    utter.onend = () => {
      if (!briefSpeaking) return;
      briefIndex += 1;
      speakBriefStep();
    };
    utter.onerror = () => {
      stopBriefAudio();
    };
    try {
      window.speechSynthesis.speak(utter);
    } catch (_) {
      stopBriefAudio();
    }
  }

  window.__negmRenderMinuteBrief = function (list) {
    const container = document.getElementById("minuteBriefList");
    const sec = document.getElementById("minuteBriefSection");
    if (!container || !sec) return;
    briefArticles = Array.isArray(list) ? list.slice(0, 5) : [];
    if (!briefArticles.length) {
      sec.style.display = "none";
      return;
    }
    sec.style.display = "";
    container.innerHTML = briefArticles
      .map((art, i) => {
        const shortSum = String(art.summary || art.content || "").replace(/\s+/g, " ").trim().slice(0, 96);
        return `
          <button type="button" class="minute-brief-item" data-brief-open="${escapeText(art.id)}" style="text-align:start;width:100%;">
            <span class="minute-brief-num">${i + 1}</span>
            <span class="minute-brief-copy">
              <strong>${escapeText(art.title)}</strong>
              <span>${escapeText(shortSum || art.sourceName || "نجم نيوز")}${art.publishedMs ? " • " + escapeText(relTimeAr(art.publishedMs)) : ""}</span>
            </span>
          </button>`;
      })
      .join("");
    container.querySelectorAll("[data-brief-open]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-brief-open");
        if (!id) return;
        const target = document.querySelector(`[data-open-id="${CSS.escape(id)}"]`);
        if (target) target.click();
        else location.search = `?news=${encodeURIComponent(id)}`;
      });
    });
  };

  function wireMinuteBriefPlayAll() {
    const btn = document.getElementById("playAllBriefBtn");
    if (!btn) return;
    btn.addEventListener("click", () => {
      if (briefSpeaking) {
        stopBriefAudio();
        return;
      }
      if (!briefArticles.length) return;
      if (!("speechSynthesis" in window)) {
        alert("المتصفح الحالي لا يدعم القراءة الصوتية.");
        return;
      }
      window.speechSynthesis.cancel();
      briefSpeaking = true;
      briefIndex = 0;
      btn.classList.add("is-playing");
      btn.setAttribute("aria-pressed", "true");
      const icon = document.getElementById("playAllBriefIcon");
      const label = document.getElementById("playAllBriefLabel");
      if (icon) icon.textContent = "■";
      if (label) label.textContent = "إيقاف الموجز الصوتي";
      speakBriefStep();
    });
  }

  // 3) "إيه اللي فاتك" Catch-up bar since last visit
  let catchupChecked = false;
  window.__negmCheckWhatYouMissed = function (items) {
    if (catchupChecked || !Array.isArray(items) || !items.length) return;
    catchupChecked = true;
    const now = Date.now();
    let lastVisit = 0;
    try {
      lastVisit = Number(localStorage.getItem(LAST_VISIT_KEY) || "0");
    } catch (_) {}
    if (lastVisit > 0) {
      cachedNewArticles = items.filter((a) => (Number(a.publishedMs) || 0) > lastVisit);
      const bar = document.getElementById("whatYouMissedBar");
      const txt = document.getElementById("whatYouMissedText");
      if (bar && txt && cachedNewArticles.length > 0) {
        txt.textContent = `نُشر ${cachedNewArticles.length} خبر جديد منذ زيارتك الأخيرة.`;
        bar.classList.remove("hidden");
      }
    }
    try {
      localStorage.setItem(LAST_VISIT_KEY, String(now));
    } catch (_) {}
  };

  function wireCatchupBar() {
    document.getElementById("whatYouMissedDismissBtn")?.addEventListener("click", () => {
      document.getElementById("whatYouMissedBar")?.classList.add("hidden");
    });
    document.getElementById("whatYouMissedShowBtn")?.addEventListener("click", () => {
      document.getElementById("whatYouMissedBar")?.classList.add("hidden");
      const first = cachedNewArticles[0];
      if (first) {
        const el = document.querySelector(`[data-open-id="${CSS.escape(first.id)}"]`);
        if (el) el.scrollIntoView({ behavior: "smooth", block: "center" });
      }
    });
  }

  // 4) "اهتماماتي" — reorder categories persisted in localStorage
  function applySavedCategoryOrder() {
    const strip = document.getElementById("categoryStrip");
    if (!strip) return;
    let saved = [];
    try {
      saved = JSON.parse(localStorage.getItem(CAT_ORDER_KEY) || "[]");
    } catch (_) {}
    if (!Array.isArray(saved) || !saved.length) return;
    const buttons = Array.from(strip.querySelectorAll("button, a"));
    if (!buttons.length) return;
    const map = new Map();
    buttons.forEach((b) => {
      const k = b.getAttribute("data-cat") || b.getAttribute("data-category") || b.textContent.trim();
      map.set(k, b);
    });
    saved.forEach((k) => {
      const el = map.get(k);
      if (el) strip.appendChild(el);
    });
  }

  function renderInterestsManager() {
    const strip = document.getElementById("categoryStrip");
    const list = document.getElementById("myInterestsList");
    if (!strip || !list) return;
    const buttons = Array.from(strip.querySelectorAll("button, a")).filter((b) => {
      const c = b.getAttribute("data-cat") || "";
      return c !== "all";
    });
    list.innerHTML = buttons
      .map((b, idx) => {
        const key = b.getAttribute("data-cat") || b.textContent.trim();
        return `
          <div class="interest-row" data-interest-key="${escapeText(key)}">
            <span>${escapeText(b.textContent.trim())}</span>
            <div class="interest-order-btns">
              <button type="button" data-move="up" data-idx="${idx}" aria-label="تقديم">▲</button>
              <button type="button" data-move="down" data-idx="${idx}" aria-label="تأخير">▼</button>
            </div>
          </div>`;
      })
      .join("");
    list.querySelectorAll("[data-move]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const idx = Number(btn.getAttribute("data-idx"));
        const dir = btn.getAttribute("data-move");
        const arr = buttons.map((b) => b.getAttribute("data-cat") || b.textContent.trim());
        const targetIdx = dir === "up" ? idx - 1 : idx + 1;
        if (targetIdx < 0 || targetIdx >= arr.length) return;
        const tmp = arr[idx];
        arr[idx] = arr[targetIdx];
        arr[targetIdx] = tmp;
        try {
          localStorage.setItem(CAT_ORDER_KEY, JSON.stringify(["all", ...arr]));
        } catch (_) {}
        applySavedCategoryOrder();
        renderInterestsManager();
      });
    });
  }

  function wireInterestsPanel() {
    const toggle = document.getElementById("toggleInterestsBtn");
    const panel = document.getElementById("myInterestsPanel");
    const resetBtn = document.getElementById("resetInterestsBtn");
    toggle?.addEventListener("click", () => {
      if (!panel) return;
      const open = panel.classList.toggle("hidden");
      if (!open) renderInterestsManager();
    });
    resetBtn?.addEventListener("click", () => {
      try { localStorage.removeItem(CAT_ORDER_KEY); } catch (_) {}
      location.reload();
    });
    const strip = document.getElementById("categoryStrip");
    if (strip) {
      const obs = new MutationObserver(() => applySavedCategoryOrder());
      obs.observe(strip, { childList: true });
    }
  }

  // 5) Article extras: editor-set verification badge + "تابع القصة" timeline + Share Card PNG + "بلّغ عن خطأ"
  window.__negmUpdateArticleExtras = function (art) {
    currentArticle = art || null;
    const badge = document.getElementById("modalVerificationBadge");
    if (badge) {
      const raw = String(art?.verificationStatus || art?.verificationBadge || "").trim().toLowerCase();
      badge.className = "verify-badge";
      if (raw === "confirmed" || raw === "مؤكد" || raw === "verified") {
        badge.classList.add("confirmed");
        badge.textContent = "✓ مؤكد";
      } else if (raw === "corrected" || raw === "تم التصحيح") {
        badge.classList.add("corrected");
        badge.textContent = "↻ تم التصحيح";
      } else if (raw === "verifying" || raw === "قيد التحقق" || raw === "pending") {
        badge.classList.add("verifying");
        badge.textContent = "⏳ قيد التحقق";
      } else {
        badge.classList.add("hidden");
        badge.textContent = "";
      }
    }

    const tlSec = document.getElementById("modalStoryTimelineSection");
    const tlList = document.getElementById("modalStoryTimeline");
    if (tlSec && tlList) {
      const updates = Array.isArray(art?.updates)
        ? art.updates
        : Array.isArray(art?.timeline)
        ? art.timeline
        : [];
      if (updates.length > 0) {
        tlSec.classList.remove("hidden");
        tlList.innerHTML = updates
          .map((u) => {
            const when = escapeText(u.time || u.date || "");
            const note = escapeText(u.text || u.title || String(u));
            return `<div class="story-timeline-item">${when ? `<div class="story-timeline-time">${when}</div>` : ""}<div>${note}</div></div>`;
          })
          .join("");
      } else {
        tlSec.classList.add("hidden");
        tlList.innerHTML = "";
      }
    }

    const errCard = document.getElementById("modalReportErrorCard");
    if (errCard) errCard.classList.add("hidden");
    const errStatus = document.getElementById("reportErrorStatus");
    if (errStatus) errStatus.textContent = "";
  };

  function wrapCanvasText(ctx, text, maxWidth, maxLines) {
    const words = String(text || "").split(/\s+/);
    const lines = [];
    let current = "";
    for (const w of words) {
      const test = current ? `${current} ${w}` : w;
      if (ctx.measureText(test).width > maxWidth && current) {
        lines.push(current);
        current = w;
        if (lines.length >= maxLines - 1) break;
      } else {
        current = test;
      }
    }
    if (current) lines.push(current);
    return lines;
  }

  function loadImage(src) {
    return new Promise((resolve) => {
      const img = new Image();
      img.crossOrigin = "anonymous";
      img.onload = () => resolve(img);
      img.onerror = () => resolve(null);
      img.src = src;
    });
  }

  async function generateShareCardPng() {
    if (!currentArticle) return;
    const canvas = document.createElement("canvas");
    canvas.width = 1080;
    canvas.height = 1080;
    const ctx = canvas.getContext("2d");

    // Navy Newsroom base
    ctx.fillStyle = "#0B1E45";
    ctx.fillRect(0, 0, 1080, 1080);

    // Article photo top area
    const imgUrl = safeHttpUrl(currentArticle.imageUrl) || "./assets/studio.jpg";
    const photo = await loadImage(imgUrl);
    if (photo) {
      const scale = Math.max(1080 / photo.width, 560 / photo.height);
      const dw = photo.width * scale;
      const dh = photo.height * scale;
      ctx.save();
      ctx.beginPath();
      ctx.rect(0, 0, 1080, 560);
      ctx.clip();
      ctx.drawImage(photo, (1080 - dw) / 2, (560 - dh) / 2, dw, dh);
      ctx.restore();
    } else {
      ctx.fillStyle = "#132C5F";
      ctx.fillRect(0, 0, 1080, 560);
    }

    // Gold divider strip
    ctx.fillStyle = "#D4A72C";
    ctx.fillRect(0, 560, 1080, 10);

    // Headline (RTL)
    ctx.direction = "rtl";
    ctx.textAlign = "right";
    ctx.fillStyle = "#FFFFFF";
    ctx.font = 'bold 46px "Cairo", sans-serif';
    const lines = wrapCanvasText(ctx, currentArticle.title || "", 940, 3);
    lines.forEach((line, i) => ctx.fillText(line, 1010, 650 + i * 68));

    // Meta line
    ctx.fillStyle = "#D4A72C";
    ctx.font = 'bold 28px "Cairo", sans-serif';
    const meta = `${currentArticle.sourceName || "نجم نيوز"}  •  ${relTimeAr(currentArticle.publishedMs) || "الآن"}`;
    ctx.fillText(meta, 1010, 895);

    // Bottom official brand bar + logo
    ctx.fillStyle = "#07142F";
    ctx.fillRect(0, 940, 1080, 140);
    const logo = await loadImage("./assets/logo.png");
    if (logo) {
      ctx.drawImage(logo, 930, 962, 96, 96);
    }
    ctx.fillStyle = "#FFFFFF";
    ctx.font = 'bold 34px "Cairo", sans-serif';
    ctx.fillText("NEGM NEWS | نجم نيوز", 905, 1005);
    ctx.fillStyle = "#D4A72C";
    ctx.font = '600 24px "Cairo", sans-serif';
    ctx.fillText("negmnews.web.app", 905, 1042);

    canvas.toBlob(async (blob) => {
      if (!blob) return;
      const file = new File([blob], `negm-news-${currentArticle.id || "card"}.png`, { type: "image/png" });
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        try {
          await navigator.share({ files: [file], title: currentArticle.title || "NEGM NEWS" });
          return;
        } catch (_) {}
      }
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = file.name;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
    }, "image/png");
  }

  function wireArticleExtraActions() {
    document.getElementById("modalShareCardBtn")?.addEventListener("click", generateShareCardPng);
    const errBtn = document.getElementById("modalReportErrorBtn");
    const errCard = document.getElementById("modalReportErrorCard");
    const cancelBtn = document.getElementById("cancelReportErrorBtn");
    const submitBtn = document.getElementById("submitReportErrorBtn");
    const statusEl = document.getElementById("reportErrorStatus");

    errBtn?.addEventListener("click", () => {
      if (!errCard) return;
      errCard.classList.toggle("hidden");
    });
    cancelBtn?.addEventListener("click", () => errCard?.classList.add("hidden"));
    submitBtn?.addEventListener("click", () => {
      const type = document.getElementById("reportErrorType")?.value || "ملاحظة تحريرية";
      const note = (document.getElementById("reportErrorNote")?.value || "").trim();
      if (note.length < 5) {
        if (statusEl) statusEl.textContent = "اكتب تفاصيل الملاحظة (5 أحرف على الأقل).";
        return;
      }
      const subject = `بلاغ خطأ: ${type} — ${(currentArticle?.title || "").slice(0, 60)}`;
      const body = `رابط الخبر: https://negmnews.web.app/?news=${encodeURIComponent(currentArticle?.id || "")}\nنوع الخطأ: ${type}\nالتفاصيل:\n${note}`;
      const mailto = `mailto:njma6797@gmail.com?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
      window.location.href = mailto;
      if (statusEl) statusEl.textContent = "تم تجهيز البلاغ للإرسال إلى التحرير (njma6797@gmail.com).";
    });
  }

  // 6) Live Currency, Gold & Prayer Times strip (real free APIs, zero fake numbers)
  function renderMarketPrayerCards(data) {
    const fxCard = document.getElementById("liveCurrencyCard");
    const goldCard = document.getElementById("liveGoldCard");
    const prayCard = document.getElementById("livePrayerCard");
    const timeStr = data.updatedAt ? new Date(data.updatedAt).toLocaleTimeString("ar-EG", { hour: "2-digit", minute: "2-digit" }) : "";

    if (fxCard) {
      const rows = fxCard.querySelector(".live-info-rows");
      const meta = fxCard.querySelector(".live-info-meta");
      if (data.fx && data.fx.EGP) {
        const egp = Number(data.fx.EGP);
        rows.innerHTML = `دولار (USD): <strong>${egp.toFixed(2)} ج.م</strong><br>يورو (EUR): <strong>${(egp / data.fx.EUR).toFixed(2)} ج.م</strong><br>ريال (SAR): <strong>${(egp / data.fx.SAR).toFixed(2)} ج.م</strong>`;
        meta.textContent = `المصدر: open.er-api.com • تحديث ${timeStr}`;
      } else {
        rows.textContent = "تعذر جلب أسعار العملات حالياً.";
        meta.textContent = "المصدر: open.er-api.com";
      }
    }

    if (goldCard) {
      const rows = goldCard.querySelector(".live-info-rows");
      const meta = goldCard.querySelector(".live-info-meta");
      if (data.goldUsd && data.fx && data.fx.EGP) {
        const g24 = (Number(data.goldUsd) / 31.1034768) * Number(data.fx.EGP);
        rows.innerHTML = `عيار 24: <strong>${Math.round(g24)} ج.م</strong><br>عيار 21: <strong>${Math.round((g24 * 21) / 24)} ج.م</strong><br>الأونصة: <strong>$${Math.round(Number(data.goldUsd))}</strong>`;
        meta.textContent = `المصدر: api.gold-api.com • تحديث ${timeStr}`;
      } else {
        rows.textContent = "تعذر جلب أسعار الذهب حالياً.";
        meta.textContent = "المصدر: api.gold-api.com";
      }
    }

    if (prayCard) {
      const rows = prayCard.querySelector(".live-info-rows");
      const meta = prayCard.querySelector(".live-info-meta");
      if (data.prayers) {
        const t = data.prayers;
        rows.innerHTML = `الفجر <strong>${escapeText(t.Fajr)}</strong> • الظهر <strong>${escapeText(t.Dhuhr)}</strong><br>العصر <strong>${escapeText(t.Asr)}</strong> • المغرب <strong>${escapeText(t.Maghrib)}</strong><br>العشاء <strong>${escapeText(t.Isha)}</strong>`;
        meta.textContent = `المصدر: api.aladhan.com (القاهرة) • تحديث ${timeStr}`;
      } else {
        rows.textContent = "تعذر جلب مواقيت الصلاة حالياً.";
        meta.textContent = "المصدر: api.aladhan.com";
      }
    }
  }

  async function loadLiveMarketPrayer() {
    if (!document.getElementById("liveMarketPrayerStrip")) return;
    try {
      const cached = JSON.parse(localStorage.getItem(MARKET_CACHE_KEY) || "null");
      if (cached && Date.now() - cached.updatedAt < MARKET_CACHE_TTL_MS) {
        renderMarketPrayerCards(cached);
        return;
      }
    } catch (_) {}

    const [fxR, goldR, prayR] = await Promise.allSettled([
      fetch("https://open.er-api.com/v6/latest/USD").then((r) => (r.ok ? r.json() : null)),
      fetch("https://api.gold-api.com/price/XAU").then((r) => (r.ok ? r.json() : null)),
      fetch("https://api.aladhan.com/v1/timingsByCity?city=Cairo&country=Egypt&method=5").then((r) => (r.ok ? r.json() : null))
    ]);

    const payload = {
      updatedAt: Date.now(),
      fx: fxR.status === "fulfilled" && fxR.value?.rates ? fxR.value.rates : null,
      goldUsd: goldR.status === "fulfilled" && goldR.value?.price ? goldR.value.price : null,
      prayers: prayR.status === "fulfilled" && prayR.value?.data?.timings ? prayR.value.data.timings : null
    };
    if (payload.fx || payload.goldUsd || payload.prayers) {
      try { localStorage.setItem(MARKET_CACHE_KEY, JSON.stringify(payload)); } catch (_) {}
    }
    renderMarketPrayerCards(payload);
  }

  function wireHeaderSearchToggle() {
    const btn = document.getElementById("headerSearchToggleBtn");
    const bar = document.getElementById("headerSearchBar");
    const input = document.getElementById("headerLiveSearchInput");
    if (!btn || !bar) return;
    btn.addEventListener("click", () => {
      const hidden = bar.classList.toggle("hidden");
      btn.setAttribute("aria-expanded", hidden ? "false" : "true");
      if (!hidden && input) {
        setTimeout(() => input.focus(), 60);
      }
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    wireHeaderNotifications();
    wireHeaderSearchToggle();
    wireMinuteBriefPlayAll();
    wireCatchupBar();
    wireInterestsPanel();
    wireArticleExtraActions();
  });
})();
