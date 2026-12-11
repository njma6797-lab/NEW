import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  query,
  where,
  limit,
  onSnapshot,
  serverTimestamp,
  increment
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  getStorage,
  ref as storageRef,
  uploadBytes,
  getDownloadURL
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-storage.js";

// --- FIREBASE CONFIG (SYNCS WITH NEGM NEWS ANDROID APP) ---
const FIREBASE_CONFIG = {
  apiKey: "AIzaSyB1JJrkvnZ4GgsQUq5l__h16jg6EjjA_nU",
  authDomain: "gen-lang-client-0743326320.firebaseapp.com",
  projectId: "gen-lang-client-0743326320",
  storageBucket: "gen-lang-client-0743326320.firebasestorage.app",
  messagingSenderId: "780734535134",
  appId: "1:780734535134:web:negmnewsweb"
};

const FIRESTORE_DB_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c";
const OWNER_EMAIL = "njma6797@gmail.com";
const VERIFIED_JOURNALIST = "Mohamed negm";
const OFFICIAL_FB_URL = "https://www.facebook.com/N3gmNews";
const SITE_ORIGIN_URL = "https://negmnews.duckdns.org";
const FONT_SCALE_MIN = 0.85;
const FONT_SCALE_MAX = 1.45;
const FONT_SCALE_STEP = 0.1;

function getShareBaseUrl() {
  if (typeof window !== "undefined" && window.location?.origin?.startsWith("http")) {
    const p = window.location.pathname || "/";
    if (p === "/docs" || p.startsWith("/docs/")) {
      return `${window.location.origin}/docs`;
    }
    return window.location.origin;
  }
  return `${SITE_ORIGIN_URL}/docs`;
}

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DB_ID);
const storage = getStorage(app);

// --- CANONICAL CATEGORIES ---
const DEFAULT_CATEGORIES = [
  { id: "breaking", ar: "الأخبار العاجلة", en: "Breaking News", order: 1 },
  { id: "local", ar: "الأخبار المحلية", en: "Local News", order: 2 },
  { id: "world", ar: "الأخبار العالمية", en: "World News", order: 3 },
  { id: "politics", ar: "السياسة", en: "Politics", order: 4 },
  { id: "economy", ar: "الاقتصاد", en: "Economy", order: 5 },
  { id: "tech", ar: "التكنولوجيا", en: "Technology", order: 6 },
  { id: "sports", ar: "الرياضة", en: "Sports", order: 7 },
  { id: "art", ar: "الفن", en: "Arts & Culture", order: 8 },
  { id: "accidents", ar: "الحوادث", en: "Incidents", order: 9 },
  { id: "variety", ar: "المنوعات", en: "Lifestyle", order: 10 },
  { id: "food", ar: "أكلتي", en: "Food & Kitchen", order: 11 }
];

// --- LIVE TV CHANNELS ---
const LIVE_TV_CHANNELS = [
  { id: "alarabiya", nameAr: "العربية مباشر", nameEn: "Al Arabiya 24/7", tag: "Al Arabiya", lang: "ar", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCahpxixMCwoANAftn6IxkTg&autoplay=1", extUrl: "https://m.youtube.com/@AlArabiya/live" },
  { id: "alhadath", nameAr: "الحدث مباشر", nameEn: "Al Hadath 24/7", tag: "Al Hadath", lang: "ar", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCrj5BGAhtWxDfqbza9T9hqA&autoplay=1", extUrl: "https://m.youtube.com/@AlHadath/live" },
  { id: "aljazeera_ar", nameAr: "الجزيرة مباشر", nameEn: "Al Jazeera Arabic", tag: "Al Jazeera", lang: "ar", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCfiwzLy-8yKzIbsmZTzxDgw&autoplay=1", extUrl: "https://m.youtube.com/@aljazeera/live" },
  { id: "skynews_arabia", nameAr: "سكاي نيوز عربية", nameEn: "Sky News Arabia", tag: "Sky News AR", lang: "ar", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCIJXOvggjKtCagMfxvcCzAA&autoplay=1", extUrl: "https://m.youtube.com/@SkyNewsArabia/live" },
  { id: "bbc_arabic", nameAr: "BBC عربي", nameEn: "BBC News Arabic", tag: "BBC Arabic", lang: "ar", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCelk6aHijZq-GJBBB9YpReA&autoplay=1", extUrl: "https://m.youtube.com/@BBCAra/live" },
  { id: "alqahera_news", nameAr: "القاهرة الإخبارية", nameEn: "Al Qahera News", tag: "Al Qahera", lang: "ar", embedUrl: "", extUrl: "https://m.youtube.com/@AlQaheranewstv/live" },
  { id: "france24_ar", nameAr: "فرانس 24 عربي", nameEn: "France 24 Arabic", tag: "France 24 AR", lang: "ar", embedUrl: "", extUrl: "https://m.youtube.com/@France24_ar/live" },
  { id: "dw_ar", nameAr: "DW عربية", nameEn: "DW Arabic", tag: "DW AR", lang: "ar", embedUrl: "", extUrl: "https://m.youtube.com/@dwarabic/live" },
  { id: "aljazeera_en", nameAr: "الجزيرة الإنجليزية", nameEn: "Al Jazeera English", tag: "AJE 24/7", lang: "en", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCNye-wNBqNL5ZzHSJj3l8Bg&autoplay=1", extUrl: "https://m.youtube.com/@aljazeeraenglish/live" },
  { id: "france24_en", nameAr: "فرانس 24 إنجليزي", nameEn: "FRANCE 24 English", tag: "F24 EN", lang: "en", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCQfwfsi5VrQ8yKZ-UWmAEFg&autoplay=1", extUrl: "https://m.youtube.com/@FRANCE24English/live" },
  { id: "dw_en", nameAr: "DW News English", nameEn: "DW News Live", tag: "DW EN", lang: "en", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCknLrEdhRCp1aegoMqRaCZg&autoplay=1", extUrl: "https://m.youtube.com/@dwnews/live" },
  { id: "skynews_en", nameAr: "Sky News UK Live", nameEn: "Sky News 24/7", tag: "Sky News", lang: "en", embedUrl: "https://www.youtube.com/embed/live_stream?channel=UCoMdktPbSTixAyNGwb-UYkQ&autoplay=1", extUrl: "https://m.youtube.com/@SkyNews/live" }
];

// --- LIVE RSS WIRE FEEDS ---
const RSS_FEEDS = {
  ar: [
    { name: "BBC عربي", url: "https://feeds.bbci.co.uk/arabic/rss.xml", catId: "world", catName: "الأخبار العالمية" },
    { name: "BBC الشرق الأوسط", url: "https://feeds.bbci.co.uk/arabic/middleeast/rss.xml", catId: "local", catName: "الأخبار المحلية" },
    { name: "الجزيرة نت", url: "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9", catId: "world", catName: "الأخبار العالمية" },
    { name: "فرانس 24", url: "https://www.france24.com/ar/top-stories/rss", catId: "politics", catName: "السياسة" },
    { name: "سكاي نيوز عربية", url: "https://www.skynewsarabia.com/rss.xml", catId: "world", catName: "الأخبار العالمية" }
  ],
  en: [
    { name: "BBC World News", url: "https://feeds.bbci.co.uk/news/world/rss.xml", catId: "world", catName: "World News" },
    { name: "Al Jazeera English", url: "https://www.aljazeera.com/xml/rss/all.xml", catId: "world", catName: "World News" },
    { name: "Sky News", url: "https://feeds.skynews.com/feeds/rss/world.xml", catId: "world", catName: "World News" }
  ]
};

const YOUTUBE_FEEDS = {
  ar: [
    { name: "العربية • Al Arabiya", id: "UCahpxixMCwoANAftn6IxkTg" },
    { name: "الحدث • Al Hadath", id: "UCrj5BGAhtWxDfqbza9T9hqA" },
    { name: "BBC عربي", id: "UCelk6aHijZq-GJBBB9YpReA" }
  ],
  en: [
    { name: "Al Jazeera English", id: "UCNye-wNBqNL5ZzHSJj3l8Bg" },
    { name: "FRANCE 24 English", id: "UCQfwfsi5VrQ8yKZ-UWmAEFg" },
    { name: "Sky News", id: "UCoMdktPbSTixAyNGwb-UYkQ" }
  ]
};

// --- STATE ---
const state = {
  lang: localStorage.getItem("negm_lang") || "ar",
  theme: localStorage.getItem("negm_theme") || "dark",
  fontScale: Math.min(FONT_SCALE_MAX, Math.max(FONT_SCALE_MIN, Number(localStorage.getItem("negm_font_scale")) || 1)),
  pushEnabled: localStorage.getItem("negm_push_enabled") === "1",
  authMode: "login",
  activeTab: "home",
  activeCategory: "all",
  sourceFilter: "all",
  searchQuery: "",
  user: null,
  isPrimaryOwner: false,
  cloudArticles: [],
  adminAllArticles: [],
  wireArticles: [],
  videoBulletins: [],
  breakingItems: [],
  categories: [...DEFAULT_CATEGORIES],
  bookmarksMap: new Map(),
  appSettings: { commentsEnabled: true, breakingTickerEnabled: true, aboutSummary: "" },
  activeChannelId: LIVE_TV_CHANNELS[0].id,
  openArticle: null,
  fbPosterArticle: null,
  unsubComments: null,
  unsubAdmin: [],
  swRegistration: null,
  initialCloudReady: false,
  initialBreakingReady: false,
  seenBreakingKeys: new Set()
};

const $ = (id) => document.getElementById(id);

function showToast(msg) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => t.classList.add("hidden"), 3400);
}

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function safeDocId(raw) {
  const cleaned = String(raw || "").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
  return cleaned || `item_${Date.now()}`;
}

function toEpochMs(val) {
  if (!val) return 0;
  if (typeof val === "number") return val;
  if (typeof val.toDate === "function") return val.toDate().getTime();
  if (val.seconds) return val.seconds * 1000;
  const parsed = Date.parse(val);
  return Number.isNaN(parsed) ? 0 : parsed;
}

function formatTimeAgo(ms) {
  if (!ms) return state.lang === "en" ? "Just now" : "الآن";
  const diffMin = Math.max(1, Math.floor((Date.now() - ms) / 60000));
  if (state.lang === "en") {
    if (diffMin < 60) return `${diffMin}m ago`;
    const h = Math.floor(diffMin / 60);
    if (h < 24) return `${h}h ago`;
    return `${Math.floor(h / 24)}d ago`;
  }
  if (diffMin < 60) return `منذ ${diffMin} دقيقة`;
  const h = Math.floor(diffMin / 60);
  if (h < 24) return `منذ ${h} ساعة`;
  return `منذ ${Math.floor(h / 24)} يوم`;
}

// --- WEB PUSH NOTIFICATIONS (SERVICE WORKER + REAL-TIME BREAKING ALERTS) ---
async function initServiceWorkerAndPush() {
  if ("serviceWorker" in navigator) {
    try {
      state.swRegistration = await navigator.serviceWorker.register("./sw.js");
      navigator.serviceWorker.addEventListener("message", (event) => {
        if (event.data?.type === "OPEN_NEWS" && event.data.newsId) {
          openArticleModal(event.data.newsId);
        }
      });
    } catch (e) {
      console.warn("ServiceWorker note:", e);
    }
  }
  updatePushButtonUI();
}

function updatePushButtonUI() {
  const btn = $("pushEnableBtn");
  const label = $("pushBtnLabel");
  if (!btn || !label) return;
  const granted = typeof Notification !== "undefined" && Notification.permission === "granted" && state.pushEnabled;
  btn.classList.toggle("active", granted);
  label.textContent = granted
    ? (state.lang === "en" ? "Alerts On" : "الإشعارات مفعّلة")
    : (state.lang === "en" ? "Enable Alerts" : "تفعيل الإشعارات");
}

async function requestWebPushPermission() {
  if (typeof Notification === "undefined") {
    showToast(state.lang === "en" ? "Notifications are not supported in this browser." : "المتصفح لا يدعم الإشعارات الفورية.");
    return;
  }
  if (!window.isSecureContext) {
    showToast(state.lang === "en" ? "Switch to HTTPS to enable Web Push alerts." : "يجب فتح الموقع عبر HTTPS لتفعيل إشعارات الأخبار العاجلة.");
    return;
  }
  const perm = await Notification.requestPermission();
  if (perm === "granted") {
    state.pushEnabled = true;
    localStorage.setItem("negm_push_enabled", "1");
    updatePushButtonUI();
    await dispatchBrowserNotification({
      title: state.lang === "en" ? "NEGM NEWS Alerts Enabled" : "تم تفعيل إشعارات نجم نيوز العاجلة",
      body: state.lang === "en" ? "You will be alerted instantly when breaking news is published." : "ستصلك تنبيهات فورية فور نشر أي خبر عاجل جديد.",
      newsId: ""
    });
    if (state.user) {
      updateDoc(doc(db, "users", state.user.uid), {
        notificationsEnabled: true,
        updatedAt: serverTimestamp()
      }).catch(() => {});
    }
  } else {
    state.pushEnabled = false;
    localStorage.setItem("negm_push_enabled", "0");
    updatePushButtonUI();
    showToast(state.lang === "en" ? "Notification permission denied." : "تم رفض إذن الإشعارات من المتصفح.");
  }
}

async function dispatchBrowserNotification({ title, body, newsId, image }) {
  if (typeof Notification === "undefined" || Notification.permission !== "granted" || !state.pushEnabled) {
    return;
  }
  const options = {
    body: body || "",
    icon: "./assets/n-icon.png",
    badge: "./assets/n-icon.png",
    image: image || undefined,
    dir: state.lang === "en" ? "ltr" : "rtl",
    lang: state.lang === "en" ? "en" : "ar",
    tag: newsId ? `negm-breaking-${newsId}` : "negm-breaking-live",
    renotify: true,
    data: { newsId: newsId || "" }
  };
  try {
    const reg = state.swRegistration || (await navigator.serviceWorker?.ready);
    if (reg && typeof reg.showNotification === "function") {
      await reg.showNotification(title, options);
      return;
    }
  } catch (_) {}
  try {
    const n = new Notification(title, options);
    n.onclick = () => {
      window.focus();
      if (newsId) openArticleModal(newsId);
    };
  } catch (_) {}
}

function handleIncomingBreakingAlert(key, payload) {
  if (!key || state.seenBreakingKeys.has(key)) return;
  state.seenBreakingKeys.add(key);
  showToast(`⚡ ${payload.title}`);
  dispatchBrowserNotification({
    title: state.lang === "en" ? `BREAKING • NEGM NEWS` : `عاجل • نجم نيوز`,
    body: payload.title,
    newsId: payload.newsId || "",
    image: payload.imageUrl || ""
  });
}

// --- THEME, LANGUAGE & DATE ---
function updateLiveDate() {
  const el = $("liveDateDisplay");
  if (!el) return;
  try {
    el.textContent = new Intl.DateTimeFormat(state.lang === "en" ? "en-US" : "ar-EG", {
      weekday: "long",
      day: "numeric",
      month: "long",
      year: "numeric"
    }).format(new Date());
  } catch (_) {
    el.textContent = "";
  }
}

function applyFontScale() {
  const clamped = Math.round(Math.min(FONT_SCALE_MAX, Math.max(FONT_SCALE_MIN, state.fontScale)) * 100) / 100;
  state.fontScale = clamped;
  document.documentElement.style.setProperty("--article-font-scale", String(clamped));
  const label = $("fontScaleLabel");
  if (label) label.textContent = `${Math.round(clamped * 100)}%`;
  const decBtn = $("fontDecreaseBtn");
  const incBtn = $("fontIncreaseBtn");
  if (decBtn) {
    decBtn.disabled = clamped <= FONT_SCALE_MIN + 0.001;
    decBtn.title = state.lang === "en" ? "Decrease article text size" : "تصغير حجم خط المقالات";
  }
  if (incBtn) {
    incBtn.disabled = clamped >= FONT_SCALE_MAX - 0.001;
    incBtn.title = state.lang === "en" ? "Increase article text size" : "تكبير حجم خط المقالات";
  }
}

function stepFontScale(delta) {
  const next = Math.round((state.fontScale + delta * FONT_SCALE_STEP) * 100) / 100;
  const clamped = Math.min(FONT_SCALE_MAX, Math.max(FONT_SCALE_MIN, next));
  if (Math.abs(clamped - state.fontScale) < 0.001) return;
  state.fontScale = clamped;
  localStorage.setItem("negm_font_scale", String(clamped));
  applyFontScale();
  const pct = `${Math.round(clamped * 100)}%`;
  showToast(state.lang === "en" ? `Article text size: ${pct}` : `حجم خط المقالات: ${pct}`);
}

function applyThemeAndLang() {
  document.documentElement.setAttribute("data-theme", state.theme);
  document.documentElement.setAttribute("lang", state.lang);
  document.documentElement.setAttribute("dir", state.lang === "en" ? "ltr" : "rtl");
  $("langToggleBtn").textContent = state.lang === "ar" ? "EN" : "AR";
  applyFontScale();

  const dict = state.lang === "en"
    ? {
        on_air: "LIVE 24/7",
        enable_push: "Enable Alerts",
        brand_tagline: "NEGM NEWS Broadcast Network",
        sign_in: "Sign In",
        tab_home: "Front Page",
        tab_live: "Live TV 24/7",
        tab_videos: "Video Reports",
        tab_bookmarks: "Saved",
        tab_about: "About",
        tab_owner: "Owner Desk",
        breaking_label: "BREAKING",
        refresh: "Refresh",
        trending_title: "Top Headlines Now",
        latest_reports: "Latest News & Reports",
        auth_modal_title: "Reader & Owner Account",
        auth_modal_desc: "All news is open without sign-in. Sign in with Google or create an optional reader account to save articles and comment. Publishing is strictly for the Owner.",
        google_login_btn: "Sign in with Google",
        or_email_account: "Or optional Email account",
        email_login_tab: "Sign In",
        email_signup_tab: "Create Account",
        full_name_label: "Full Name",
        email_label: "Email Address",
        password_label: "Password (6+ chars)",
        email_login_btn: "Sign in with Email"
      }
    : {
        on_air: "بث مباشر 24/7",
        enable_push: "تفعيل الإشعارات",
        brand_tagline: "شبكة نجم نيوز الإخبارية",
        sign_in: "دخول",
        tab_home: "الرئيسية",
        tab_live: "البث المباشر 24/7",
        tab_videos: "فيديو وتقارير",
        tab_bookmarks: "المحفوظات",
        tab_about: "عن نجم نيوز",
        tab_owner: "لوحة المالك",
        breaking_label: "عاجل",
        refresh: "تحديث",
        trending_title: "أهم العناوين الآن",
        latest_reports: "آخر الأخبار والتقارير",
        auth_modal_title: "حساب القارئ والمالك",
        auth_modal_desc: "التصفح متاح للجميع بدون تسجيل. يمكنك الدخول بحساب Google أو إنشاء حساب عادي اختياري لحفظ الأخبار والتعليق. النشر وإدارة الأخبار للمالك فقط.",
        google_login_btn: "تسجيل الدخول بحساب Google",
        or_email_account: "أو حساب عادي بالبريد (اختياري)",
        email_login_tab: "دخول بحساب",
        email_signup_tab: "إنشاء حساب جديد",
        full_name_label: "الاسم الكامل",
        email_label: "البريد الإلكتروني",
        password_label: "كلمة المرور (6 أحرف فأكثر)",
        email_login_btn: "دخول بالبريد الإلكتروني"
      };

  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const k = el.getAttribute("data-i18n");
    if (dict[k]) el.textContent = dict[k];
  });

  $("searchInput").placeholder = state.lang === "en"
    ? "Search headlines, reports, categories..."
    : "ابحث في العناوين، التقارير، الأقسام...";

  updateLiveDate();
  updatePushButtonUI();
  renderCategories();
  renderFeed();
  renderLiveChannels();
}

// --- CATEGORY HELPERS ---
function getCategoryLabel(catId, fallbackName) {
  const found = state.categories.find((c) => c.id === catId);
  if (found) return state.lang === "en" ? (found.en || found.name || catId) : (found.ar || found.name || catId);
  return fallbackName || catId;
}

function renderCategories() {
  const strip = $("categoryStrip");
  const allLabel = state.lang === "en" ? "All" : "الكل";
  let html = `<button class="cat-chip ${state.activeCategory === "all" ? "active" : ""}" data-cat="all" type="button">${allLabel}</button>`;
  for (const c of state.categories) {
    const label = state.lang === "en" ? (c.en || c.name) : (c.ar || c.name);
    html += `<button class="cat-chip ${state.activeCategory === c.id ? "active" : ""}" data-cat="${escapeHtml(c.id)}" type="button">${escapeHtml(label)}</button>`;
  }
  strip.innerHTML = html;

  const select = $("artCategory");
  if (select) {
    const prev = select.value;
    select.innerHTML = state.categories
      .map((c) => `<option value="${escapeHtml(c.id)}">${escapeHtml(c.ar || c.name)}</option>`)
      .join("");
    if (prev) select.value = prev;
  }
}

// --- MERGE & SORT ARTICLES ---
function getAllDisplayArticles() {
  const cloud = state.cloudArticles.map((a) => ({ ...a, isWire: false }));
  const wire = state.wireArticles.map((a) => ({ ...a, isWire: true }));

  let merged = [];
  if (state.sourceFilter === "cloud") merged = cloud;
  else if (state.sourceFilter === "wire") merged = wire;
  else merged = [...cloud, ...wire];

  const seen = new Set();
  merged = merged.filter((item) => {
    const key = (item.title || "").trim().toLowerCase();
    if (!key || seen.has(key)) return false;
    seen.add(key);
    return true;
  });

  merged.sort((a, b) => {
    if (Boolean(a.pinned) !== Boolean(b.pinned)) return a.pinned ? -1 : 1;
    if (Boolean(a.breaking) !== Boolean(b.breaking)) return a.breaking ? -1 : 1;
    return (b.publishedMs || 0) - (a.publishedMs || 0);
  });

  if (state.activeCategory !== "all") {
    merged = merged.filter((a) =>
      state.activeCategory === "breaking" ? (a.breaking || a.categoryId === "breaking") : a.categoryId === state.activeCategory
    );
  }

  const q = state.searchQuery.trim().toLowerCase();
  if (q) {
    merged = merged.filter((a) =>
      (a.title || "").toLowerCase().includes(q) ||
      (a.summary || "").toLowerCase().includes(q) ||
      (a.categoryName || "").toLowerCase().includes(q) ||
      (a.tags || []).some((t) => String(t).toLowerCase().includes(q))
    );
  }

  return merged;
}

// --- RENDER FRONT PAGE HERO, TRENDING SIDEBAR & GRID ---
function renderFeed() {
  const items = getAllDisplayArticles();
  const heroBox = $("heroContainer");
  const trendingBox = $("trendingList");
  const grid = $("newsGrid");
  const empty = $("feedEmptyState");

  if (!items.length) {
    heroBox.innerHTML = `<div class="hero-skeleton">${state.lang === "en" ? "Loading live newsroom headlines..." : "جاري تحميل أحدث العناوين من المصادر الموثوقة..."}</div>`;
    trendingBox.innerHTML = "";
    grid.innerHTML = "";
    if (state.wireArticles.length > 0 || state.cloudArticles.length > 0) {
      empty.classList.remove("hidden");
    }
    return;
  }
  empty.classList.add("hidden");

  // Prefer a hero item with an actual photo for maximum visual punch
  const heroIdx = items.findIndex((a) => a.imageUrl && !a.imageUrl.includes("news-fallback"));
  const hero = heroIdx >= 0 ? items[heroIdx] : items[0];
  const remaining = items.filter((a) => a.id !== hero.id);
  const trending = remaining.slice(0, 5);
  const gridItems = remaining.slice(5);

  const heroImg = hero.imageUrl || "./assets/studio.jpg";
  heroBox.innerHTML = `
    <article class="hero-card" data-open-id="${escapeHtml(hero.id)}">
      <img class="cover" src="${escapeHtml(heroImg)}" alt="${escapeHtml(hero.title)}" onerror="this.src='./assets/studio.jpg'" />
      <div class="hero-scrim"></div>
      <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
      <div class="hero-overlay-body">
        <div class="hero-badges">
          <span class="cat-badge">${escapeHtml(getCategoryLabel(hero.categoryId, hero.categoryName))}</span>
          ${hero.breaking ? `<span class="breaking-pill">${state.lang === "en" ? "BREAKING" : "عاجل"}</span>` : ""}
        </div>
        <h1 class="hero-title">${escapeHtml(hero.title)}</h1>
        <p class="hero-summary">${escapeHtml(hero.summary || (hero.content || "").slice(0, 160))}</p>
        <div class="hero-meta">
          <span>${escapeHtml(hero.sourceName || "نجم نيوز")}</span>
          <span>•</span>
          <span>${formatTimeAgo(hero.publishedMs)}</span>
          <span>•</span>
          <span>✓ ${escapeHtml(hero.authorName || VERIFIED_JOURNALIST)}</span>
        </div>
      </div>
    </article>
  `;

  trendingBox.innerHTML = trending
    .map(
      (t, i) => `
      <div class="trending-item" data-open-id="${escapeHtml(t.id)}">
        <div class="trending-num">0${i + 1}</div>
        <div>
          <h4>${escapeHtml(t.title)}</h4>
          <span>${escapeHtml(getCategoryLabel(t.categoryId, t.categoryName))} • ${formatTimeAgo(t.publishedMs)}</span>
        </div>
      </div>`
    )
    .join("");

  grid.innerHTML = gridItems.map((art) => renderArticleCardHtml(art)).join("");
}

function renderArticleCardHtml(art) {
  const isSaved = state.bookmarksMap.has(safeDocId(art.id));
  const hasPhoto = Boolean(art.imageUrl && art.imageUrl.trim());
  const mediaHtml = hasPhoto
    ? `<img class="cover" loading="lazy" src="${escapeHtml(art.imageUrl)}" alt="${escapeHtml(art.title)}" onerror="this.style.display='none';this.nextElementSibling.classList.remove('hidden');" />
       <div class="card-typo-fallback hidden">
         <span class="cat-badge">${escapeHtml(getCategoryLabel(art.categoryId, art.categoryName))}</span>
         <strong>${escapeHtml(art.title.slice(0, 90))}</strong>
       </div>`
    : `<div class="card-typo-fallback">
         <span class="cat-badge">${escapeHtml(getCategoryLabel(art.categoryId, art.categoryName))}</span>
         <strong>${escapeHtml(art.title.slice(0, 90))}</strong>
       </div>`;

  return `
    <article class="news-card">
      <div class="card-media" data-open-id="${escapeHtml(art.id)}">
        ${mediaHtml}
        <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
      </div>
      <div class="card-body">
        <div class="card-top-row">
          <span class="cat-badge">${escapeHtml(getCategoryLabel(art.categoryId, art.categoryName))}</span>
          <span class="card-time">${formatTimeAgo(art.publishedMs)}</span>
        </div>
        <h3 class="card-title" data-open-id="${escapeHtml(art.id)}">${escapeHtml(art.title)}</h3>
        <p class="card-summary">${escapeHtml(art.summary || (art.content || "").slice(0, 120))}</p>
        <div class="card-footer">
          <span class="journalist-mini">${escapeHtml(art.sourceName || "نجم نيوز")}</span>
          <div class="card-actions">
            <button class="icon-btn ${isSaved ? "bookmarked" : ""}" data-bookmark-id="${escapeHtml(art.id)}" type="button" title="حفظ">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="${isSaved ? "currentColor" : "none"}" stroke="currentColor" stroke-width="2"><path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"/></svg>
            </button>
            <button class="btn-fb-sm" data-fb-id="${escapeHtml(art.id)}" type="button" title="نشر على فيسبوك">f</button>
          </div>
        </div>
      </div>
    </article>
  `;
}

// --- BREAKING TICKER ---
function renderBreakingTicker() {
  const bar = $("breakingTickerBar");
  const track = $("breakingTickerTrack");
  if (!state.appSettings.breakingTickerEnabled) {
    bar.classList.add("hidden");
    return;
  }
  bar.classList.remove("hidden");

  const headlines = [];
  for (const b of state.breakingItems) {
    if (b.active && b.title) headlines.push({ title: b.title, newsId: b.newsId || "" });
  }
  for (const a of state.cloudArticles) {
    if (a.breaking && a.title) headlines.push({ title: a.title, newsId: a.id });
  }
  if (!headlines.length) {
    for (const w of state.wireArticles.slice(0, 8)) {
      headlines.push({ title: w.title, newsId: w.id });
    }
  }
  if (!headlines.length) return;

  const doubled = [...headlines, ...headlines];
  track.innerHTML = doubled
    .map((h) => `<span class="ticker-item" data-open-id="${escapeHtml(h.newsId)}">${escapeHtml(h.title)}</span>`)
    .join("");
}

// --- MULTI-PROXY RSS XML FETCHER (HIGH-RES IMAGES GUARANTEED) ---
async function fetchTextViaCorsProxies(targetUrl) {
  const proxies = [
    (u) => `https://api.allorigins.win/raw?url=${encodeURIComponent(u)}`,
    (u) => `https://api.codetabs.com/v1/proxy?quest=${encodeURIComponent(u)}`
  ];
  for (const build of proxies) {
    try {
      const res = await fetch(build(targetUrl), { signal: AbortSignal.timeout(9000) });
      if (res.ok) {
        const text = await res.text();
        if (text && text.includes("<")) return text;
      }
    } catch (_) {}
  }
  return null;
}

function extractBestImageFromXmlItem(itemEl, rawDesc) {
  const allEls = itemEl.getElementsByTagName("*");
  let best = "";
  for (let i = 0; i < allEls.length; i++) {
    const el = allEls[i];
    const tag = (el.localName || el.tagName || "").toLowerCase();
    if (tag === "content" || tag === "thumbnail" || tag === "enclosure") {
      const url = el.getAttribute("url") || "";
      if (url && !url.includes("pixel") && !url.endsWith(".mp3")) {
        if (url.includes("bbc") && url.includes("/240/")) {
          best = url.replace("/240/", "/976/");
        } else {
          best = url;
        }
        if (tag === "content") break;
      }
    }
  }
  if (!best && rawDesc) {
    const m = rawDesc.match(/<img[^>]+src=["']([^"']+)["']/i);
    if (m && m[1]) best = m[1];
  }
  return best;
}

async function fetchLiveWireFeeds() {
  const feeds = state.lang === "en" ? RSS_FEEDS.en : RSS_FEEDS.ar;
  const parser = new DOMParser();

  const xmlBatches = await Promise.all(
    feeds.map(async (f) => {
      const xmlText = await fetchTextViaCorsProxies(f.url);
      if (xmlText) {
        try {
          const docXml = parser.parseFromString(xmlText, "text/xml");
          const nodes = Array.from(docXml.querySelectorAll("item, entry")).slice(0, 10);
          return nodes.map((node, idx) => {
            const title = (node.querySelector("title")?.textContent || "").trim();
            const rawDesc = node.querySelector("description, summary, content")?.textContent || "";
            const cleanDesc = rawDesc.replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
            const link = node.querySelector("link")?.textContent?.trim() || node.querySelector("link")?.getAttribute("href") || "";
            const pub = node.querySelector("pubDate, published, updated")?.textContent || "";
            const imageUrl = extractBestImageFromXmlItem(node, rawDesc);
            return {
              id: `wire_${f.catId}_${idx}_${safeDocId(link || title).slice(-18)}`,
              title,
              summary: cleanDesc.slice(0, 260),
              content: cleanDesc,
              categoryId: f.catId,
              categoryName: f.catName,
              imageUrl,
              authorName: VERIFIED_JOURNALIST,
              sourceName: f.name,
              sourceUrl: link,
              tags: [f.catName, f.name],
              breaking: false,
              pinned: false,
              publishedMs: Date.parse(pub) || Date.now() - idx * 120000
            };
          });
        } catch (_) {}
      }

      // Backup via rss2json if XML proxy failed
      try {
        const res = await fetch(`https://api.rss2json.com/v1/api.json?rss_url=${encodeURIComponent(f.url)}`);
        if (!res.ok) return [];
        const json = await res.json();
        if (json.status !== "ok" || !Array.isArray(json.items)) return [];
        return json.items.slice(0, 8).map((item, idx) => {
          const cleanDesc = String(item.description || "").replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
          const img = item.enclosure?.link || item.thumbnail || "";
          return {
            id: `wire_${f.catId}_${idx}_${safeDocId(item.guid || item.link || item.title).slice(-18)}`,
            title: item.title || "",
            summary: cleanDesc.slice(0, 260),
            content: cleanDesc,
            categoryId: f.catId,
            categoryName: f.catName,
            imageUrl: img,
            authorName: VERIFIED_JOURNALIST,
            sourceName: f.name,
            sourceUrl: item.link || "",
            tags: [f.catName, f.name],
            breaking: false,
            pinned: false,
            publishedMs: Date.parse(item.pubDate) || Date.now() - idx * 120000
          };
        });
      } catch (_) {
        return [];
      }
    })
  );

  state.wireArticles = xmlBatches.flat().filter((a) => a.title);
  renderFeed();
  renderBreakingTicker();
}

// --- YOUTUBE VIDEO BULLETINS LOADER ---
async function fetchVideoBulletins() {
  const feeds = state.lang === "en" ? YOUTUBE_FEEDS.en : YOUTUBE_FEEDS.ar;
  const parser = new DOMParser();
  const batches = await Promise.all(
    feeds.map(async (src) => {
      const xml = await fetchTextViaCorsProxies(`https://www.youtube.com/feeds/videos.xml?channel_id=${src.id}`);
      if (!xml) return [];
      try {
        const docXml = parser.parseFromString(xml, "text/xml");
        return Array.from(docXml.querySelectorAll("entry")).slice(0, 6).map((entry) => {
          const videoId = entry.getElementsByTagName("yt:videoId")[0]?.textContent || "";
          const title = entry.querySelector("title")?.textContent || "";
          const published = Date.parse(entry.querySelector("published")?.textContent || "") || Date.now();
          return {
            videoId,
            title,
            channelName: src.name,
            publishedMs: published,
            thumb: videoId ? `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg` : "./assets/studio.jpg"
          };
        });
      } catch (_) {
        return [];
      }
    })
  );
  state.videoBulletins = batches.flat().filter((v) => v.videoId).sort((a, b) => b.publishedMs - a.publishedMs);
  renderVideoBulletins();
}

function renderVideoBulletins() {
  const grid = $("videosGrid");
  if (!grid) return;
  if (!state.videoBulletins.length) {
    grid.innerHTML = `<div class="empty-card"><p>جاري تحميل نشرات الفيديو والتقارير المصورة...</p></div>`;
    return;
  }
  grid.innerHTML = state.videoBulletins
    .map(
      (v) => `
      <article class="news-card" data-play-video="${escapeHtml(v.videoId)}" data-video-title="${escapeHtml(v.title)}">
        <div class="card-media">
          <img class="cover" loading="lazy" src="${escapeHtml(v.thumb)}" alt="${escapeHtml(v.title)}" />
          <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
        </div>
        <div class="card-body">
          <div class="card-top-row">
            <span class="cat-badge">${escapeHtml(v.channelName)}</span>
            <span class="card-time">${formatTimeAgo(v.publishedMs)}</span>
          </div>
          <h3 class="card-title">${escapeHtml(v.title)}</h3>
        </div>
      </article>`
    )
    .join("");
}

// --- ARTICLE READER & COMMENTS ---
function findArticleById(id) {
  return (
    state.cloudArticles.find((a) => a.id === id) ||
    state.wireArticles.find((a) => a.id === id) ||
    state.adminAllArticles.find((a) => a.id === id) ||
    state.bookmarksMap.get(safeDocId(id)) ||
    null
  );
}

async function openArticleModal(id) {
  let art = findArticleById(id);
  if (!art && id && !id.startsWith("wire_")) {
    try {
      const snap = await getDoc(doc(db, "news", id));
      if (snap.exists()) art = normalizeFirestoreArticle(snap.id, snap.data());
    } catch (_) {}
  }
  if (!art) {
    showToast("تعذر العثور على الخبر المطلوب.");
    return;
  }

  state.openArticle = art;
  const url = new URL(window.location.href);
  url.searchParams.set("news", art.id);
  window.history.replaceState({}, "", url.toString());

  $("modalCategoryPill").textContent = getCategoryLabel(art.categoryId, art.categoryName);
  $("modalArticleImg").src = art.imageUrl || "./assets/studio.jpg";
  $("modalArticleTitle").textContent = art.title;
  $("modalAuthor").textContent = `✓ ${art.authorName || VERIFIED_JOURNALIST}`;
  $("modalSource").textContent = art.sourceName || "نجم نيوز";
  $("modalDate").textContent = formatTimeAgo(art.publishedMs);
  const words = `${art.title} ${art.summary || ""} ${art.content || ""}`.trim().split(/\s+/).length;
  const mins = Math.max(1, Math.floor(words / 160));
  $("modalReadTime").textContent = state.lang === "en" ? `${mins} min read` : `${mins} دقائق قراءة`;

  const sumEl = $("modalSummary");
  if (art.summary && art.summary.trim() !== art.title.trim()) {
    sumEl.textContent = art.summary;
    sumEl.classList.remove("hidden");
  } else {
    sumEl.classList.add("hidden");
  }

  const paragraphs = String(art.content || art.summary || "")
    .split(/\n{2,}|\r\n\r\n/)
    .map((p) => p.trim())
    .filter(Boolean);
  $("modalContentBody").innerHTML = paragraphs.map((p) => `<p>${escapeHtml(p)}</p>`).join("");

  const extra = Array.isArray(art.additionalImages) ? art.additionalImages.filter(Boolean) : [];
  $("modalExtraGallery").innerHTML = extra.map((u) => `<img src="${escapeHtml(u)}" alt="" loading="lazy" />`).join("");

  const origLink = $("modalOriginalSourceLink");
  if (art.sourceUrl) {
    origLink.href = art.sourceUrl;
    origLink.classList.remove("hidden");
  } else {
    origLink.classList.add("hidden");
  }

  $("modalDownloadPosterBtn").classList.remove("hidden");
  updateModalBookmarkButton();

  $("articleModal").classList.remove("hidden");
  subscribeArticleComments(art.id);

  if (!art.isWire && state.user && !art.id.startsWith("wire_")) {
    updateDoc(doc(db, "news", art.id), { viewsCount: increment(1) }).catch(() => {});
  }
}

function closeArticleModal() {
  $("articleModal").classList.add("hidden");
  state.openArticle = null;
  if (state.unsubComments) {
    state.unsubComments();
    state.unsubComments = null;
  }
  const url = new URL(window.location.href);
  url.searchParams.delete("news");
  window.history.replaceState({}, "", url.toString());
}

function updateModalBookmarkButton() {
  if (!state.openArticle) return;
  const saved = state.bookmarksMap.has(safeDocId(state.openArticle.id));
  $("modalBookmarkBtn").classList.toggle("bookmarked", saved);
}

function subscribeArticleComments(newsId) {
  if (state.unsubComments) state.unsubComments();
  const sec = $("modalCommentsSection");
  if (!state.appSettings.commentsEnabled) {
    sec.classList.add("hidden");
    return;
  }
  sec.classList.remove("hidden");

  const q = query(
    collection(db, "article_comments"),
    where("newsId", "==", newsId),
    where("status", "==", "approved")
  );
  state.unsubComments = onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => toEpochMs(b.createdAt) - toEpochMs(a.createdAt));
      $("commentsCountLabel").textContent = String(items.length);
      $("commentsList").innerHTML = items.length
        ? items
            .map(
              (c) => `
          <div class="comment-item">
            <div class="comment-head">
              <span>${escapeHtml(c.authorName || "قارئ نجم نيوز")}</span>
              <span>${formatTimeAgo(toEpochMs(c.createdAt))}</span>
            </div>
            <div>${escapeHtml(c.text)}</div>
          </div>`
            )
            .join("")
        : `<p class="muted-note">لا توجد تعليقات بعد. كن أول من يشارك برأيه.</p>`;
    },
    () => {
      $("commentsList").innerHTML = `<p class="muted-note">التعليقات متاحة عند الاتصال بقاعدة البيانات.</p>`;
    }
  );
}

// --- BOOKMARKS ---
function loadGuestBookmarks() {
  try {
    const raw = JSON.parse(localStorage.getItem("negm_bookmarks") || "[]");
    state.bookmarksMap.clear();
    for (const b of raw) {
      if (b && b.newsId) state.bookmarksMap.set(safeDocId(b.newsId), b);
    }
  } catch (_) {}
  renderBookmarks();
}

function persistGuestBookmarks() {
  localStorage.setItem("negm_bookmarks", JSON.stringify(Array.from(state.bookmarksMap.values())));
}

async function toggleBookmark(artId) {
  const art = findArticleById(artId);
  if (!art) return;
  const docKey = safeDocId(art.id);
  const exists = state.bookmarksMap.has(docKey);

  if (exists) {
    state.bookmarksMap.delete(docKey);
    persistGuestBookmarks();
    if (state.user) {
      deleteDoc(doc(db, "users", state.user.uid, "bookmarks", docKey)).catch(() => {});
    }
    showToast("تمت إزالة الخبر من المحفوظات.");
  } else {
    const payload = {
      newsId: docKey,
      id: art.id,
      userId: state.user ? state.user.uid : "guest",
      title: (art.title || "خبر محفوظ").slice(0, 300),
      summary: (art.summary || "").slice(0, 1000),
      imageUrl: (art.imageUrl || "").slice(0, 1500),
      categoryId: (art.categoryId || "world").slice(0, 64),
      categoryName: (art.categoryName || "الأخبار العالمية").slice(0, 64),
      sourceName: (art.sourceName || "نجم نيوز").slice(0, 120),
      sourceUrl: (art.sourceUrl || "").slice(0, 1500),
      listName: "المفضلة",
      publishedMs: art.publishedMs || Date.now(),
      content: art.content || art.summary || ""
    };
    state.bookmarksMap.set(docKey, payload);
    persistGuestBookmarks();

    if (state.user) {
      setDoc(doc(db, "users", state.user.uid, "bookmarks", docKey), {
        newsId: docKey,
        userId: state.user.uid,
        title: payload.title,
        summary: payload.summary,
        imageUrl: payload.imageUrl,
        categoryId: payload.categoryId,
        categoryName: payload.categoryName,
        sourceName: payload.sourceName,
        sourceUrl: payload.sourceUrl,
        listName: "المفضلة",
        savedAt: serverTimestamp()
      }).catch(() => {});
    }
    showToast("تم حفظ الخبر ومزامنته.");
  }
  renderBookmarks();
  renderFeed();
  updateModalBookmarkButton();
}

function renderBookmarks() {
  const list = Array.from(state.bookmarksMap.values());
  $("bookmarksCountBadge").textContent = String(list.length);
  const grid = $("bookmarksGrid");
  const empty = $("bookmarksEmpty");
  if (!list.length) {
    grid.innerHTML = "";
    empty.classList.remove("hidden");
    return;
  }
  empty.classList.add("hidden");
  grid.innerHTML = list.map((b) => renderArticleCardHtml({ ...b, id: b.id || b.newsId })).join("");
}

// --- FACEBOOK VIRAL POST STUDIO ---
function buildViralCaption(art) {
  const shareUrl = `${getShareBaseUrl()}/?news=${encodeURIComponent(art.id)}`;
  const summary = (art.summary || art.content || "").trim().slice(0, 220);
  const catTag = "#" + getCategoryLabel(art.categoryId, art.categoryName).replace(/\s+/g, "_");
  const viralTags = [
    "#نجم_نيوز",
    "#NEGM_NEWS",
    catTag,
    art.breaking ? "#عاجل" : "#أخبار_اليوم",
    "#ترند",
    "#متابعة_الآن",
    "#أخبار_العالم",
    "#بث_مباشر"
  ].join(" ");

  return `${art.breaking ? "🔴 عاجل | " : "📰 "}${art.title}\n\n${summary ? summary + "\n\n" : ""}📌 التفاصيل الكاملة عبر نجم نيوز:\n${shareUrl}\n\nتابعونا على فيسبوك: ${OFFICIAL_FB_URL}\n\n${viralTags}`;
}

async function openFacebookStudio(art) {
  state.fbPosterArticle = art;
  $("fbCaptionTextarea").value = buildViralCaption(art);
  $("fbModal").classList.remove("hidden");
  await drawBrandedFacebookPoster($("fbPosterCanvas"), art);
}

function loadImageSafe(src) {
  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

async function drawBrandedFacebookPoster(canvas, art) {
  const ctx = canvas.getContext("2d");
  const W = canvas.width;
  const H = canvas.height;
  ctx.fillStyle = "#080c14";
  ctx.fillRect(0, 0, W, H);

  const coverImg = await loadImageSafe(art.imageUrl || "./assets/studio.jpg") || await loadImageSafe("./assets/studio.jpg");
  if (coverImg) {
    const scale = Math.max(W / coverImg.width, H / coverImg.height);
    const dw = coverImg.width * scale;
    const dh = coverImg.height * scale;
    ctx.drawImage(coverImg, (W - dw) / 2, (H - dh) / 2, dw, dh);
  }

  const grad = ctx.createLinearGradient(0, 0, 0, H);
  grad.addColorStop(0, "rgba(8,12,20,0.35)");
  grad.addColorStop(0.5, "rgba(8,12,20,0.55)");
  grad.addColorStop(1, "rgba(8,12,20,0.95)");
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, W, H);

  ctx.save();
  ctx.strokeStyle = "#0ea5e9";
  ctx.lineWidth = 7;
  ctx.beginPath();
  ctx.moveTo(0, H * 0.72);
  ctx.bezierCurveTo(W * 0.3, H * 0.54, W * 0.68, H * 0.88, W, H * 0.68);
  ctx.stroke();

  ctx.strokeStyle = "#d9261c";
  ctx.lineWidth = 5;
  ctx.beginPath();
  ctx.moveTo(0, H * 0.76);
  ctx.bezierCurveTo(W * 0.34, H * 0.58, W * 0.72, H * 0.92, W, H * 0.73);
  ctx.stroke();
  ctx.restore();

  const logoImg = await loadImageSafe("./assets/logo.png");
  if (logoImg) {
    ctx.save();
    ctx.beginPath();
    ctx.roundRect(W - 124, 28, 92, 92, 16);
    ctx.clip();
    ctx.drawImage(logoImg, W - 124, 28, 92, 92);
    ctx.restore();
  }

  const badgeText = art.breaking ? "عاجل • NEGM NEWS" : getCategoryLabel(art.categoryId, art.categoryName);
  ctx.fillStyle = art.breaking ? "#d9261c" : "#0ea5e9";
  ctx.beginPath();
  ctx.roundRect(36, 36, 260, 44, 18);
  ctx.fill();
  ctx.fillStyle = "#ffffff";
  ctx.font = "800 20px Cairo, sans-serif";
  ctx.textAlign = "center";
  ctx.fillText(badgeText, 166, 65);

  ctx.textAlign = "right";
  ctx.fillStyle = "#ffffff";
  ctx.font = "900 34px Cairo, sans-serif";
  wrapCanvasText(ctx, art.title, W - 44, H - 155, W - 88, 46, 2);

  ctx.fillStyle = "#f59e0b";
  ctx.font = "700 20px Cairo, sans-serif";
  ctx.fillText("fb.com/N3gmNews  •  negmnews.duckdns.org", W - 44, H - 36);
}

function wrapCanvasText(ctx, text, x, y, maxWidth, lineHeight, maxLines) {
  const words = String(text || "").split(" ");
  let line = "";
  let lineCount = 0;
  for (let i = 0; i < words.length; i++) {
    const testLine = line + words[i] + " ";
    if (ctx.measureText(testLine).width > maxWidth && i > 0) {
      ctx.fillText(line.trim(), x, y);
      line = words[i] + " ";
      y += lineHeight;
      lineCount++;
      if (lineCount >= maxLines - 1) {
        ctx.fillText((line + words.slice(i + 1).join(" ")).slice(0, 65), x, y);
        return;
      }
    } else {
      line = testLine;
    }
  }
  ctx.fillText(line.trim(), x, y);
}

// --- LIVE TV ---
function renderLiveChannels() {
  const grid = $("channelsGrid");
  const sorted = [...LIVE_TV_CHANNELS].sort((a, b) => (a.lang === state.lang ? -1 : 1));
  grid.innerHTML = sorted
    .map((ch) => {
      const name = state.lang === "en" ? ch.nameEn : ch.nameAr;
      return `
        <button class="channel-card ${ch.id === state.activeChannelId ? "active" : ""}" data-channel-id="${ch.id}" type="button">
          <strong>${escapeHtml(name)}</strong>
          <span>${escapeHtml(ch.tag)} • ${ch.lang.toUpperCase()}</span>
        </button>`;
    })
    .join("");
  selectLiveChannel(state.activeChannelId);
}

function selectLiveChannel(channelId) {
  state.activeChannelId = channelId;
  const ch = LIVE_TV_CHANNELS.find((c) => c.id === channelId) || LIVE_TV_CHANNELS[0];
  const name = state.lang === "en" ? ch.nameEn : ch.nameAr;
  $("activeChannelBadge").textContent = ch.tag;
  $("activeChannelName").textContent = name;
  $("activeChannelExtLink").href = ch.extUrl;
  $("liveExternalAnchor").href = ch.extUrl;
  $("liveFallbackTitle").textContent = name;

  const iframe = $("liveTvIframe");
  const fallback = $("liveFallbackBox");
  if (ch.embedUrl) {
    fallback.classList.add("hidden");
    if (iframe.getAttribute("data-current") !== ch.embedUrl) {
      iframe.src = ch.embedUrl;
      iframe.setAttribute("data-current", ch.embedUrl);
    }
  } else {
    iframe.src = "about:blank";
    iframe.removeAttribute("data-current");
    fallback.classList.remove("hidden");
  }

  document.querySelectorAll(".channel-card").forEach((el) => {
    el.classList.toggle("active", el.getAttribute("data-channel-id") === ch.id);
  });
}

// --- FIRESTORE REAL-TIME LISTENERS + WEB PUSH DISPATCH ---
function normalizeFirestoreArticle(id, d) {
  return {
    id,
    title: d.title || "",
    summary: d.summary || "",
    content: d.content || "",
    categoryId: d.categoryId || "world",
    categoryName: d.categoryName || "الأخبار العالمية",
    imageUrl: d.imageUrl || d.originalImageUrl || "",
    originalImageUrl: d.originalImageUrl || "",
    additionalImages: Array.isArray(d.additionalImages) ? d.additionalImages : [],
    authorName: d.authorName || VERIFIED_JOURNALIST,
    authorUid: d.authorUid || "",
    sourceName: d.sourceName || "نجم نيوز",
    sourceUrl: d.sourceUrl || "",
    tags: Array.isArray(d.tags) ? d.tags : [],
    viewsCount: d.viewsCount || 0,
    breaking: Boolean(d.breaking),
    pinned: Boolean(d.pinned),
    status: d.status || "published",
    publishedMs: toEpochMs(d.publishedAt) || toEpochMs(d.createdAt) || toEpochMs(d.updatedAt)
  };
}

function startPublicListeners() {
  onSnapshot(
    query(collection(db, "news"), where("status", "==", "published"), limit(100)),
    (snap) => {
      state.cloudArticles = snap.docs.map((d) => normalizeFirestoreArticle(d.id, d.data()));
      if (!state.initialCloudReady) {
        state.initialCloudReady = true;
        state.cloudArticles.filter((a) => a.breaking).forEach((a) => state.seenBreakingKeys.add(`news_${a.id}`));
      } else {
        for (const change of snap.docChanges()) {
          if (change.type === "added" || change.type === "modified") {
            const art = normalizeFirestoreArticle(change.doc.id, change.doc.data());
            if (art.breaking) {
              handleIncomingBreakingAlert(`news_${art.id}`, {
                title: art.title,
                newsId: art.id,
                imageUrl: art.imageUrl
              });
            }
          }
        }
      }
      renderFeed();
      renderBreakingTicker();
    },
    (err) => console.warn("Firestore news listener:", err)
  );

  onSnapshot(
    query(collection(db, "breaking_news"), where("active", "==", true), limit(30)),
    (snap) => {
      state.breakingItems = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.priority || 1) - (b.priority || 1));

      if (!state.initialBreakingReady) {
        state.initialBreakingReady = true;
        state.breakingItems.forEach((b) => state.seenBreakingKeys.add(`brk_${b.id}`));
      } else {
        for (const change of snap.docChanges()) {
          if (change.type === "added") {
            const b = change.doc.data();
            if (b.active && b.title) {
              handleIncomingBreakingAlert(`brk_${change.doc.id}`, {
                title: b.title,
                newsId: b.newsId || ""
              });
            }
          }
        }
      }
      renderBreakingTicker();
    },
    () => {}
  );

  onSnapshot(
    doc(db, "app_settings", "public"),
    (snap) => {
      if (snap.exists()) {
        const d = snap.data();
        state.appSettings = {
          commentsEnabled: d.commentsEnabled !== false,
          breakingTickerEnabled: d.breakingTickerEnabled !== false,
          aboutSummary: d.aboutSummary || ""
        };
        if (state.appSettings.aboutSummary) $("aboutSummaryText").textContent = state.appSettings.aboutSummary;
        $("settingBreakingTicker").checked = state.appSettings.breakingTickerEnabled;
        $("settingCommentsEnabled").checked = state.appSettings.commentsEnabled;
        renderBreakingTicker();
      }
    },
    () => {}
  );
}

// --- AUTH STATE & OWNER-ONLY PUBLISHING GATE ---
async function handleAuthChange(user) {
  state.user = user;
  state.isPrimaryOwner = false;
  state.unsubAdmin.forEach((u) => u());
  state.unsubAdmin = [];

  if (!user) {
    $("authBtnLabel").textContent = state.lang === "en" ? "Sign In" : "دخول";
    $("authAvatar").classList.add("hidden");
    $("authDefaultIcon").classList.remove("hidden");
    $("ownerTabBtn").classList.add("hidden");
    if (state.activeTab === "owner") switchTab("home");
    loadGuestBookmarks();
    return;
  }

  $("authBtnLabel").textContent = user.displayName ? user.displayName.split(" ")[0] : "حسابي";
  if (user.photoURL) {
    $("authAvatar").style.backgroundImage = `url('${user.photoURL}')`;
    $("authAvatar").classList.remove("hidden");
    $("authDefaultIcon").classList.add("hidden");
  }

  try {
    const uRef = doc(db, "users", user.uid);
    const uSnap = await getDoc(uRef);
    if (!uSnap.exists()) {
      await setDoc(uRef, {
        userId: user.uid,
        displayName: (user.displayName || "قارئ نجم نيوز").slice(0, 100),
        email: (user.email || "").slice(0, 150),
        photoUrl: (user.photoURL || "").slice(0, 1000),
        favoriteCategories: [],
        notificationsEnabled: state.pushEnabled,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } else {
      await updateDoc(uRef, {
        displayName: (user.displayName || "قارئ نجم نيوز").slice(0, 100),
        email: (user.email || "").slice(0, 150),
        photoUrl: (user.photoURL || "").slice(0, 1000),
        updatedAt: serverTimestamp()
      });
    }
  } catch (_) {}

  const unsubBm = onSnapshot(collection(db, "users", user.uid, "bookmarks"), (snap) => {
    for (const d of snap.docs) {
      const bm = d.data();
      state.bookmarksMap.set(d.id, { ...bm, id: bm.newsId || d.id });
    }
    renderBookmarks();
    renderFeed();
  });
  state.unsubAdmin.push(unsubBm);

  // Publishing strictly for the verified Owner
  const emailLower = (user.email || "").toLowerCase();
  if (emailLower === OWNER_EMAIL && user.emailVerified) {
    state.isPrimaryOwner = true;
    $("ownerTabBtn").classList.remove("hidden");
    $("moderatorsAdminCard").classList.remove("hidden");
    startAdminListeners();
  } else {
    $("ownerTabBtn").classList.add("hidden");
    if (state.activeTab === "owner") switchTab("home");
  }
}

// --- OWNER DASHBOARD ---
function startAdminListeners() {
  state.unsubAdmin.push(
    onSnapshot(query(collection(db, "news"), limit(150)), (snap) => {
      state.adminAllArticles = snap.docs
        .map((d) => normalizeFirestoreArticle(d.id, d.data()))
        .sort((a, b) => (b.publishedMs || 0) - (a.publishedMs || 0));
      $("ownerArticlesCount").textContent = String(state.adminAllArticles.length);
      renderOwnerArticlesList();
    })
  );

  state.unsubAdmin.push(
    onSnapshot(query(collection(db, "breaking_news"), limit(40)), (snap) => {
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      $("breakingAdminList").innerHTML = rows
        .map(
          (b) => `
        <div class="mini-row">
          <span>${b.active ? "🔴" : "⏸️"} ${escapeHtml(b.title)}</span>
          <button class="btn-outline-sm" data-del-breaking="${escapeHtml(b.id)}" type="button">حذف</button>
        </div>`
        )
        .join("");
    })
  );

  state.unsubAdmin.push(
    onSnapshot(query(collection(db, "contact_messages"), limit(50)), (snap) => {
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      $("contactMessagesList").innerHTML = rows.length
        ? rows
            .map(
              (m) => `
          <div class="mini-row">
            <div>
              <strong>${escapeHtml(m.subject)}</strong>
              <div class="muted-note">${escapeHtml(m.senderName)} (${escapeHtml(m.senderEmail)})</div>
              <div>${escapeHtml(m.message)}</div>
            </div>
            <button class="btn-outline-sm" data-del-msg="${escapeHtml(m.id)}" type="button">حذف</button>
          </div>`
            )
            .join("")
        : `<p class="muted-note">لا توجد رسائل جديدة.</p>`;
    })
  );

  state.unsubAdmin.push(
    onSnapshot(collection(db, "moderators"), (snap) => {
      const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      $("moderatorsList").innerHTML = rows.length
        ? rows
            .map(
              (m) => `
          <div class="mini-row">
            <span>${escapeHtml(m.displayName)} (${escapeHtml(m.email)}) • ${escapeHtml(m.role)}</span>
            <button class="btn-outline-sm" data-del-mod="${escapeHtml(m.id)}" type="button">إزالة</button>
          </div>`
            )
            .join("")
        : `<p class="muted-note">لا يوجد مشرفون مضافون حالياً.</p>`;
    })
  );
}

function renderOwnerArticlesList() {
  $("ownerArticlesList").innerHTML = state.adminAllArticles
    .map(
      (a) => `
    <div class="owner-art-row">
      <div>
        <strong>${escapeHtml(a.title)}</strong>
        <div class="muted-note">${escapeHtml(a.categoryName)} • ${escapeHtml(a.status)} • ${formatTimeAgo(a.publishedMs)}</div>
      </div>
      <div class="card-actions">
        <button class="btn-fb-sm" data-fb-id="${escapeHtml(a.id)}" type="button">فيسبوك</button>
        <button class="btn-outline-sm" data-edit-art="${escapeHtml(a.id)}" type="button">تعديل</button>
        <button class="btn-outline-sm" data-del-art="${escapeHtml(a.id)}" type="button">حذف</button>
      </div>
    </div>`
    )
    .join("");
}

async function applyWatermarkAndUpload(file) {
  const wrap = $("watermarkPreviewWrap");
  const prog = $("uploadProgressText");
  wrap.classList.remove("hidden");
  prog.textContent = "جاري دمج الشعار والقوس الإخباري...";

  const bitmapUrl = URL.createObjectURL(file);
  const img = await loadImageSafe(bitmapUrl);
  const logo = await loadImageSafe("./assets/logo.png");
  URL.revokeObjectURL(bitmapUrl);
  if (!img) return;

  const canvas = document.createElement("canvas");
  canvas.width = 1280;
  canvas.height = Math.round((img.height / img.width) * 1280) || 720;
  const ctx = canvas.getContext("2d");
  ctx.drawImage(img, 0, 0, canvas.width, canvas.height);

  ctx.strokeStyle = "#0ea5e9";
  ctx.lineWidth = 6;
  ctx.beginPath();
  ctx.moveTo(0, canvas.height * 0.88);
  ctx.quadraticCurveTo(canvas.width * 0.5, canvas.height * 0.78, canvas.width, canvas.height * 0.9);
  ctx.stroke();

  if (logo) {
    const size = Math.max(76, Math.round(canvas.width * 0.08));
    ctx.drawImage(logo, canvas.width - size - 24, 24, size, size);
  }

  $("watermarkPreviewImg").src = canvas.toDataURL("image/jpeg", 0.9);
  prog.textContent = "جاري الرفع إلى Firebase Storage...";

  const blob = await new Promise((res) => canvas.toBlob(res, "image/jpeg", 0.9));
  const id = `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
  const ref = storageRef(storage, `news_images/watermarked/web_${id}.jpg`);
  await uploadBytes(ref, blob, { contentType: "image/jpeg" });
  const downloadUrl = await getDownloadURL(ref);
  $("artImageUrl").value = downloadUrl;
  prog.textContent = "تم الرفع بنجاح ✓";
}

function switchTab(tabName) {
  state.activeTab = tabName;
  document.querySelectorAll(".nav-tab").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-tab") === tabName);
  });
  document.querySelectorAll(".view-section").forEach((s) => {
    s.classList.toggle("active", s.id === `view-${tabName}`);
  });
  if (tabName === "videos" && state.videoBulletins.length === 0) {
    fetchVideoBulletins();
  }
}

// --- EVENTS ---
function initEvents() {
  // HTTPS notice bar when opened on plain http://
  if (window.location.protocol === "http:" && window.location.hostname === "negmnews.duckdns.org") {
    $("httpsNoticeBar").classList.remove("hidden");
    $("switchHttpsBtn").addEventListener("click", () => {
      window.location.href = `https://${window.location.host}${window.location.pathname}${window.location.search}`;
    });
  }

  $("pushEnableBtn").addEventListener("click", requestWebPushPermission);

  $("themeToggleBtn").addEventListener("click", () => {
    state.theme = state.theme === "dark" ? "light" : "dark";
    localStorage.setItem("negm_theme", state.theme);
    applyThemeAndLang();
  });

  $("langToggleBtn").addEventListener("click", () => {
    state.lang = state.lang === "ar" ? "en" : "ar";
    localStorage.setItem("negm_lang", state.lang);
    applyThemeAndLang();
    fetchLiveWireFeeds();
    fetchVideoBulletins();
  });

  $("fontDecreaseBtn")?.addEventListener("click", () => stepFontScale(-1));
  $("fontIncreaseBtn")?.addEventListener("click", () => stepFontScale(1));

  $("searchToggleBtn").addEventListener("click", () => {
    $("searchDrawer").classList.toggle("hidden");
    if (!$("searchDrawer").classList.contains("hidden")) $("searchInput").focus();
  });

  $("authActionBtn").addEventListener("click", async () => {
    if (state.user) {
      if (confirm(state.lang === "en" ? "Sign out of your account?" : "هل تريد تسجيل الخروج؟")) {
        await signOut(auth);
        showToast("تم تسجيل الخروج.");
      }
      return;
    }
    $("authModal").classList.remove("hidden");
  });

  $("closeAuthModalBtn").addEventListener("click", () => $("authModal").classList.add("hidden"));
  $("authModal").addEventListener("click", (e) => {
    if (e.target === $("authModal")) $("authModal").classList.add("hidden");
  });

  $("googleSignInModalBtn").addEventListener("click", async () => {
    try {
      await signInWithPopup(auth, new GoogleAuthProvider());
      $("authModal").classList.add("hidden");
      showToast("تم تسجيل الدخول بحساب Google بنجاح.");
    } catch (e) {
      showToast(
        state.lang === "en"
          ? "Add negmnews.duckdns.org in Firebase Auth > Settings > Authorized domains."
          : "أضف الدومين negmnews.duckdns.org (بدون /docs/) في Firebase Authorized Domains."
      );
      console.error(e);
    }
  });

  $("tabEmailLogin").addEventListener("click", () => {
    state.authMode = "login";
    $("tabEmailLogin").classList.add("active");
    $("tabEmailSignup").classList.remove("active");
    $("signupNameWrap").classList.add("hidden");
    $("emailAuthSubmitBtn").textContent = state.lang === "en" ? "Sign in with Email" : "دخول بالبريد الإلكتروني";
  });

  $("tabEmailSignup").addEventListener("click", () => {
    state.authMode = "signup";
    $("tabEmailSignup").classList.add("active");
    $("tabEmailLogin").classList.remove("active");
    $("signupNameWrap").classList.remove("hidden");
    $("emailAuthSubmitBtn").textContent = state.lang === "en" ? "Create Reader Account" : "إنشاء حساب قارئ";
  });

  $("emailAuthForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const email = $("authEmailInput").value.trim();
    const password = $("authPasswordInput").value;
    const name = $("authNameInput").value.trim() || "قارئ نجم نيوز";
    try {
      if (state.authMode === "signup") {
        const cred = await createUserWithEmailAndPassword(auth, email, password);
        await updateProfile(cred.user, { displayName: name });
        showToast("تم إنشاء حسابك وتسجيل الدخول.");
      } else {
        await signInWithEmailAndPassword(auth, email, password);
        showToast("تم تسجيل الدخول بنجاح.");
      }
      $("authModal").classList.add("hidden");
    } catch (err) {
      showToast(err?.message || "تعذر إتمام العملية — تحقق من البريد وكلمة المرور.");
    }
  });

  document.querySelectorAll("[data-tab]").forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.getAttribute("data-tab")));
  });

  $("searchInput").addEventListener("input", (e) => {
    state.searchQuery = e.target.value;
    $("clearSearchBtn").classList.toggle("hidden", !state.searchQuery);
    renderFeed();
  });

  $("clearSearchBtn").addEventListener("click", () => {
    state.searchQuery = "";
    $("searchInput").value = "";
    $("clearSearchBtn").classList.add("hidden");
    renderFeed();
  });

  $("refreshFeedBtn").addEventListener("click", () => {
    fetchLiveWireFeeds();
    showToast("تم تحديث الأخبار الحية.");
  });

  $("refreshVideosBtn").addEventListener("click", fetchVideoBulletins);
  $("closeVideoPlayerBtn").addEventListener("click", () => {
    $("videoBulletinIframe").src = "about:blank";
    $("videoPlayerWrap").classList.add("hidden");
  });

  document.querySelectorAll("[data-source-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.sourceFilter = btn.getAttribute("data-source-filter");
      document.querySelectorAll("[data-source-filter]").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      renderFeed();
    });
  });

  document.body.addEventListener("click", (e) => {
    const catBtn = e.target.closest("[data-cat]");
    if (catBtn) {
      state.activeCategory = catBtn.getAttribute("data-cat");
      renderCategories();
      renderFeed();
      return;
    }

    const vidCard = e.target.closest("[data-play-video]");
    if (vidCard) {
      const vid = vidCard.getAttribute("data-play-video");
      $("videoPlayerTitle").textContent = vidCard.getAttribute("data-video-title") || "";
      $("videoBulletinIframe").src = `https://www.youtube.com/embed/${encodeURIComponent(vid)}?autoplay=1`;
      $("videoPlayerWrap").classList.remove("hidden");
      window.scrollTo({ top: 0, behavior: "smooth" });
      return;
    }

    const bmBtn = e.target.closest("[data-bookmark-id]");
    if (bmBtn) {
      e.stopPropagation();
      toggleBookmark(bmBtn.getAttribute("data-bookmark-id"));
      return;
    }

    const fbBtn = e.target.closest("[data-fb-id]");
    if (fbBtn) {
      e.stopPropagation();
      const art = findArticleById(fbBtn.getAttribute("data-fb-id"));
      if (art) openFacebookStudio(art);
      return;
    }

    const chBtn = e.target.closest("[data-channel-id]");
    if (chBtn) {
      selectLiveChannel(chBtn.getAttribute("data-channel-id"));
      return;
    }

    const editArtBtn = e.target.closest("[data-edit-art]");
    if (editArtBtn && state.isPrimaryOwner) {
      const art = findArticleById(editArtBtn.getAttribute("data-edit-art"));
      if (art) {
        $("editArticleId").value = art.id;
        $("artTitle").value = art.title;
        $("artCategory").value = art.categoryId;
        $("artStatus").value = art.status || "published";
        $("artSummary").value = art.summary || "";
        $("artContent").value = art.content || "";
        $("artSourceName").value = art.sourceName || "نجم نيوز";
        $("artAuthorName").value = art.authorName || VERIFIED_JOURNALIST;
        $("artImageUrl").value = art.imageUrl || "";
        $("artTags").value = (art.tags || []).join(", ");
        $("artBreaking").checked = Boolean(art.breaking);
        $("artPinned").checked = Boolean(art.pinned);
        $("editorFormTitle").textContent = "تعديل خبر منشور";
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
      return;
    }

    const delArtBtn = e.target.closest("[data-del-art]");
    if (delArtBtn && state.isPrimaryOwner) {
      if (confirm("حذف هذا الخبر نهائياً؟")) {
        deleteDoc(doc(db, "news", delArtBtn.getAttribute("data-del-art"))).then(() => showToast("تم حذف الخبر.")).catch(console.error);
      }
      return;
    }

    const delBrkBtn = e.target.closest("[data-del-breaking]");
    if (delBrkBtn && state.isPrimaryOwner) {
      deleteDoc(doc(db, "breaking_news", delBrkBtn.getAttribute("data-del-breaking"))).catch(console.error);
      return;
    }

    const delMsgBtn = e.target.closest("[data-del-msg]");
    if (delMsgBtn && state.isPrimaryOwner) {
      deleteDoc(doc(db, "contact_messages", delMsgBtn.getAttribute("data-del-msg"))).catch(console.error);
      return;
    }

    const delModBtn = e.target.closest("[data-del-mod]");
    if (delModBtn && state.isPrimaryOwner) {
      deleteDoc(doc(db, "moderators", delModBtn.getAttribute("data-del-mod"))).catch(console.error);
      return;
    }

    const openEl = e.target.closest("[data-open-id]");
    if (openEl) {
      const id = openEl.getAttribute("data-open-id");
      if (id) openArticleModal(id);
    }
  });

  $("closeModalBtn").addEventListener("click", closeArticleModal);
  $("articleModal").addEventListener("click", (e) => {
    if (e.target === $("articleModal")) closeArticleModal();
  });

  $("modalBookmarkBtn").addEventListener("click", () => {
    if (state.openArticle) toggleBookmark(state.openArticle.id);
  });

  $("modalShareBtn").addEventListener("click", async () => {
    if (!state.openArticle) return;
    const shareUrl = `${getShareBaseUrl()}/?news=${encodeURIComponent(state.openArticle.id)}`;
    if (navigator.share) {
      navigator.share({ title: state.openArticle.title, url: shareUrl }).catch(() => {});
    } else {
      await navigator.clipboard.writeText(shareUrl);
      showToast("تم نسخ رابط الخبر.");
    }
  });

  $("modalFbShareBtn").addEventListener("click", () => {
    if (state.openArticle) openFacebookStudio(state.openArticle);
  });

  $("modalDownloadPosterBtn").addEventListener("click", () => {
    if (state.openArticle) openFacebookStudio(state.openArticle);
  });

  $("commentForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      $("authModal").classList.remove("hidden");
      showToast("سجّل الدخول أولاً لإضافة تعليق.");
      return;
    }
    if (!state.openArticle) return;
    const text = $("commentInput").value.trim();
    if (!text) return;
    try {
      await addDoc(collection(db, "article_comments"), {
        newsId: safeDocId(state.openArticle.id),
        newsTitle: (state.openArticle.title || "").slice(0, 280),
        categoryId: (state.openArticle.categoryId || "world").slice(0, 64),
        userId: state.user.uid,
        authorName: (state.user.displayName || "قارئ نجم نيوز").slice(0, 80),
        authorPhotoUrl: (state.user.photoURL || "").slice(0, 1000),
        text: text.slice(0, 1000),
        parentCommentId: "",
        likesCount: 0,
        likedByUids: [],
        status: "approved",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      $("commentInput").value = "";
      showToast("تم نشر تعليقك.");
    } catch (err) {
      console.error(err);
      showToast("تعذر نشر التعليق.");
    }
  });

  $("closeFbModalBtn").addEventListener("click", () => $("fbModal").classList.add("hidden"));
  $("copyFbCaptionBtn").addEventListener("click", async () => {
    await navigator.clipboard.writeText($("fbCaptionTextarea").value);
    showToast("تم نسخ النص والهاشتاجات!");
  });
  $("downloadFbPosterBtn").addEventListener("click", () => {
    const link = document.createElement("a");
    link.download = `negm-news-poster-${Date.now()}.png`;
    link.href = $("fbPosterCanvas").toDataURL("image/png");
    link.click();
  });

  $("contactForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      $("authModal").classList.remove("hidden");
      showToast("سجّل الدخول لإرسال رسالة لغرفة التحرير.");
      return;
    }
    try {
      await addDoc(collection(db, "contact_messages"), {
        senderName: $("contactName").value.trim().slice(0, 100),
        senderEmail: $("contactEmail").value.trim().slice(0, 150),
        subject: $("contactSubject").value.trim().slice(0, 150),
        message: $("contactMessage").value.trim().slice(0, 2000),
        userId: auth.currentUser.uid,
        createdAt: serverTimestamp()
      });
      $("contactForm").reset();
      showToast("تم إرسال رسالتك إلى لوحة المالك بنجاح!");
    } catch (err) {
      console.error(err);
      showToast("تعذر إرسال الرسالة.");
    }
  });

  $("artImageFile").addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file && state.isPrimaryOwner) applyWatermarkAndUpload(file).catch(console.error);
  });

  $("resetEditorBtn").addEventListener("click", () => {
    $("articleEditorForm").reset();
    $("editArticleId").value = "";
    $("artSourceName").value = "نجم نيوز";
    $("artAuthorName").value = VERIFIED_JOURNALIST;
    $("editorFormTitle").textContent = "نشر أو تعديل خبر";
    $("watermarkPreviewWrap").classList.add("hidden");
  });

  $("fbStudioFromEditorBtn").addEventListener("click", () => {
    openFacebookStudio({
      id: $("editArticleId").value || "preview",
      title: $("artTitle").value.trim() || "خبر عاجل من نجم نيوز",
      summary: $("artSummary").value.trim(),
      content: $("artContent").value.trim(),
      categoryId: $("artCategory").value || "breaking",
      categoryName: getCategoryLabel($("artCategory").value, "الأخبار العاجلة"),
      imageUrl: $("artImageUrl").value.trim() || "./assets/studio.jpg",
      breaking: $("artBreaking").checked
    });
  });

  $("articleEditorForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user || !state.isPrimaryOwner) {
      showToast("النشر وإدارة الأخبار للمالك فقط.");
      return;
    }
    const editId = $("editArticleId").value.trim();
    const catId = $("artCategory").value;
    const catObj = state.categories.find((c) => c.id === catId);
    const catName = catObj ? catObj.ar : "الأخبار العالمية";
    const status = $("artStatus").value;
    const breaking = $("artBreaking").checked;
    const title = $("artTitle").value.trim();
    const tags = $("artTags").value.split(",").map((s) => s.trim()).filter(Boolean).slice(0, 20);

    try {
      if (!editId) {
        const docRef = await addDoc(collection(db, "news"), {
          title: title.slice(0, 300),
          summary: $("artSummary").value.trim().slice(0, 1000),
          content: $("artContent").value.trim().slice(0, 50000),
          categoryId: catId,
          categoryName: catName,
          imageUrl: $("artImageUrl").value.trim().slice(0, 1500),
          originalImageUrl: $("artImageUrl").value.trim().slice(0, 1500),
          additionalImages: [],
          authorName: ($("artAuthorName").value.trim() || VERIFIED_JOURNALIST).slice(0, 120),
          authorUid: state.user.uid,
          sourceName: ($("artSourceName").value.trim() || "نجم نيوز").slice(0, 120),
          sourceUrl: "",
          tags,
          viewsCount: 0,
          breaking,
          pinned: $("artPinned").checked,
          status,
          ...(status === "published" ? { publishedAt: serverTimestamp() } : {}),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        if (breaking && status === "published") {
          await setDoc(doc(db, "breaking_news", `brk_${safeDocId(docRef.id)}`), {
            title: title.slice(0, 250),
            newsId: docRef.id,
            active: true,
            priority: 1,
            authorUid: state.user.uid,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
        }
        showToast("تم نشر الخبر في التطبيق والموقع!");
      } else {
        await updateDoc(doc(db, "news", editId), {
          title: title.slice(0, 300),
          summary: $("artSummary").value.trim().slice(0, 1000),
          content: $("artContent").value.trim().slice(0, 50000),
          categoryId: catId,
          categoryName: catName,
          imageUrl: $("artImageUrl").value.trim().slice(0, 1500),
          originalImageUrl: $("artImageUrl").value.trim().slice(0, 1500),
          authorName: ($("artAuthorName").value.trim() || VERIFIED_JOURNALIST).slice(0, 120),
          sourceName: ($("artSourceName").value.trim() || "نجم نيوز").slice(0, 120),
          tags,
          breaking,
          pinned: $("artPinned").checked,
          status,
          ...(status === "published" ? { publishedAt: serverTimestamp() } : {}),
          updatedAt: serverTimestamp()
        });
        showToast("تم تحديث الخبر بنجاح!");
      }
      $("resetEditorBtn").click();
    } catch (err) {
      console.error(err);
      showToast("تعذر حفظ الخبر: تحقق من الصلاحيات.");
    }
  });

  $("breakingForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user || !state.isPrimaryOwner) return;
    const text = $("breakingTextInput").value.trim();
    if (text.length < 3) return;
    await addDoc(collection(db, "breaking_news"), {
      title: text.slice(0, 250),
      newsId: "",
      active: true,
      priority: 1,
      authorUid: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    $("breakingTextInput").value = "";
    showToast("تمت إضافة الخبر العاجل.");
  });

  $("saveSettingsBtn").addEventListener("click", async () => {
    if (!state.user || !state.isPrimaryOwner) return;
    await setDoc(doc(db, "app_settings", "public"), {
      commentsEnabled: $("settingCommentsEnabled").checked,
      breakingTickerEnabled: $("settingBreakingTicker").checked,
      aboutSummary: $("aboutSummaryText").textContent.trim().slice(0, 2000),
      contactEmail: OWNER_EMAIL,
      updatedAt: serverTimestamp()
    });
    showToast("تم حفظ إعدادات المنصة.");
  });

  $("moderatorForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.isPrimaryOwner || !state.user) return;
    const email = $("modEmailInput").value.trim().toLowerCase();
    const displayName = $("modNameInput").value.trim().slice(0, 80);
    const role = $("modRoleSelect").value;
    await setDoc(doc(db, "moderators", email), {
      email,
      displayName,
      role,
      active: true,
      addedByUid: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    $("moderatorForm").reset();
    showToast("تمت إضافة المشرف بنجاح.");
  });
}

// --- BOOTSTRAP ---
loadGuestBookmarks();
applyThemeAndLang();
initEvents();
initServiceWorkerAndPush();
startPublicListeners();
fetchLiveWireFeeds();
onAuthStateChanged(auth, handleAuthChange);

const params = new URLSearchParams(window.location.search);
const deepNewsId = params.get("news") || (window.location.hash.startsWith("#news/") ? window.location.hash.slice(6) : "");
if (deepNewsId) {
  setTimeout(() => openArticleModal(deepNewsId), 700);
}
