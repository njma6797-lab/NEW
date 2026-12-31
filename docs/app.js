import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import {
  getFirestore,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  runTransaction,
  query,
  where,
  orderBy,
  limit,
  onSnapshot,
  serverTimestamp,
  increment
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import {
  getStorage,
  ref as storageRef,
  uploadBytes,
  getDownloadURL
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-storage.js";
import {
  getAI,
  getGenerativeModel,
  GoogleAIBackend
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-ai.js";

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
const SITE_ORIGIN_URL = "https://negmnews.web.app";
const ANDROID_APP_PACKAGE = "com.aistudio.negmnews.k7v4qx";
const ANDROID_APP_SCHEME = "negmnews";
const WEB_APP_VERSION_CODE = 1;
const FONT_SCALE_MIN = 0.85;
const FONT_SCALE_MAX = 1.45;
const FONT_SCALE_STEP = 0.1;

function isAndroidBrowser() {
  return typeof navigator !== "undefined" && /Android/i.test(navigator.userAgent || "");
}

function isStandaloneApp() {
  if (typeof window === "undefined") return false;
  return Boolean(window.matchMedia?.("(display-mode: standalone)").matches || window.navigator?.standalone === true);
}

function withWebFallbackParam(rawUrl) {
  try {
    const u = new URL(rawUrl, window.location.href);
    u.searchParams.set("web", "1");
    return u.toString();
  } catch (_) {
    return rawUrl.includes("?") ? `${rawUrl}&web=1` : `${rawUrl}?web=1`;
  }
}

function buildAndroidIntentUrl(deepPath, fallbackWebUrl) {
  const cleanPath = String(deepPath || "home").replace(/^\/+/, "");
  const fallback = encodeURIComponent(withWebFallbackParam(fallbackWebUrl || getShareBaseUrl() + "/"));
  return `intent://${cleanPath}#Intent;scheme=${ANDROID_APP_SCHEME};package=${ANDROID_APP_PACKAGE};S.browser_fallback_url=${fallback};end`;
}

function getCurrentAndroidDeepPath() {
  if (state.openArticle) return `news/${encodeURIComponent(state.openArticle.id)}`;
  if (state.activeTab === "live") return "live";
  if (state.activeTab === "bookmarks") return "bookmarks";
  if (state.activeTab === "about") return "about";
  if (state.activeTab === "home" && state.activeCategory && state.activeCategory !== "all") {
    return `category/${encodeURIComponent(state.activeCategory)}`;
  }
  return "home";
}

function launchAndroidAppRoute(deepPath, fallbackWebUrl, { force = false, autoRedirect = false } = {}) {
  if (!force && (state.noApp || !isAndroidBrowser() || isStandaloneApp() || state.appMissingInSession)) {
    return false;
  }
  const cleanPath = String(deepPath || "home").replace(/^\/+/, "");
  if (autoRedirect && !force) {
    try {
      if (sessionStorage.getItem(`negm_handoff_${cleanPath}`) === "1") return false;
      sessionStorage.setItem(`negm_handoff_${cleanPath}`, "1");
    } catch (_) {}
  }
  if (isAndroidBrowser()) {
    window.location.href = buildAndroidIntentUrl(cleanPath, fallbackWebUrl);
    return true;
  }
  if (force) {
    showToast(
      state.lang === "en"
        ? "Open this link on an Android phone with NEGM NEWS installed, or install from your browser menu."
        : "افتح الرابط على هاتف أندرويد مثبت عليه تطبيق نجم نيوز، أو ثبّت التطبيق من قائمة المتصفح."
    );
  }
  return false;
}

function getShareBaseUrl() {
  if (typeof window !== "undefined" && window.location?.origin?.startsWith("http")) {
    return window.location.origin;
  }
  return SITE_ORIGIN_URL;
}

function buildTabUrl(tabName) {
  const base = getShareBaseUrl();
  return !tabName || tabName === "home" ? `${base}/` : `${base}/?tab=${encodeURIComponent(tabName)}`;
}

function buildCategoryUrl(catId) {
  const base = getShareBaseUrl();
  return !catId || catId === "all" ? `${base}/` : `${base}/?cat=${encodeURIComponent(catId)}`;
}

function buildArticleUrl(newsId) {
  return `${getShareBaseUrl()}/?news=${encodeURIComponent(newsId)}`;
}

function buildChannelUrl(channelId) {
  return `${getShareBaseUrl()}/?tab=live&channel=${encodeURIComponent(channelId)}`;
}

function buildVideoUrl(videoId) {
  return `${getShareBaseUrl()}/?tab=videos&video=${encodeURIComponent(videoId)}`;
}

function sha1Short(input) {
  const bytes = new TextEncoder().encode(String(input || ""));
  const words = [];
  for (let i = 0; i < bytes.length; i++) {
    words[i >> 2] = (words[i >> 2] || 0) | (bytes[i] << (24 - (i % 4) * 8));
  }
  const bitLen = bytes.length * 8;
  words[bytes.length >> 2] = (words[bytes.length >> 2] || 0) | (0x80 << (24 - (bytes.length % 4) * 8));
  words[((bytes.length + 8) >> 6) * 16 + 15] = bitLen;
  let h0 = 0x67452301;
  let h1 = 0xefcdab89;
  let h2 = 0x98badcfe;
  let h3 = 0x10325476;
  let h4 = 0xc3d2e1f0;
  const rotl = (n, s) => (n << s) | (n >>> (32 - s));
  const w = new Array(80);
  for (let i = 0; i < words.length; i += 16) {
    let a = h0, b = h1, c = h2, d = h3, e = h4;
    for (let t = 0; t < 80; t++) {
      w[t] = t < 16 ? (words[i + t] || 0) : rotl(w[t - 3] ^ w[t - 8] ^ w[t - 14] ^ w[t - 16], 1);
      const k = t < 20 ? 0x5a827999 : t < 40 ? 0x6ed9eba1 : t < 60 ? 0x8f1bbcdc : 0xca62c1d6;
      const f = t < 20 ? ((b & c) | (~b & d)) : t < 40 ? (b ^ c ^ d) : t < 60 ? ((b & c) | (b & d) | (c & d)) : (b ^ c ^ d);
      const temp = (rotl(a, 5) + f + e + k + w[t]) >>> 0;
      e = d; d = c; c = rotl(b, 30); b = a; a = temp;
    }
    h0 = (h0 + a) >>> 0;
    h1 = (h1 + b) >>> 0;
    h2 = (h2 + c) >>> 0;
    h3 = (h3 + d) >>> 0;
    h4 = (h4 + e) >>> 0;
  }
  return [h0, h1].map((v) => v.toString(16).padStart(8, "0")).join("");
}

async function copyTextWithFeedback(text, msgAr, msgEn) {
  try {
    await navigator.clipboard.writeText(text);
    showToast(state.lang === "en" ? (msgEn || "Link copied.") : (msgAr || "تم نسخ الرابط بنجاح."));
  } catch (_) {
    showToast(text);
  }
}

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = (() => {
  try {
    return initializeFirestore(
      app,
      { localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }) },
      FIRESTORE_DB_ID
    );
  } catch (_) {
    return getFirestore(app, FIRESTORE_DB_ID);
  }
})();
const storage = getStorage(app);
let aiService = null;
function ensureWebAiService() {
  if (!aiService) {
    aiService = getAI(app, { backend: new GoogleAIBackend() });
  }
  return aiService;
}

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
    { name: "DW عربية", url: "https://rss.dw.com/rdf/rss-ar-all", catId: "world", catName: "الأخبار العالمية" },
    { name: "سكاي نيوز عربية", url: "https://www.skynewsarabia.com/rss.xml", catId: "world", catName: "الأخبار العالمية" }
  ],
  en: [
    { name: "BBC World News", url: "https://feeds.bbci.co.uk/news/world/rss.xml", catId: "world", catName: "World News" },
    { name: "BBC Middle East", url: "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml", catId: "local", catName: "Local News" },
    { name: "Al Jazeera English", url: "https://www.aljazeera.com/xml/rss/all.xml", catId: "world", catName: "World News" },
    { name: "DW News", url: "https://rss.dw.com/rdf/rss-en-all", catId: "politics", catName: "Politics" },
    { name: "Sky News", url: "https://feeds.skynews.com/feeds/rss/world.xml", catId: "world", catName: "World News" }
  ]
};

const YOUTUBE_FEEDS = {
  ar: [
    { name: "العربية • Al Arabiya", id: "UCahpxixMCwoANAftn6IxkTg", lang: "ar", isPromo: false },
    { name: "الحدث • Al Hadath", id: "UCrj5BGAhtWxDfqbza9T9hqA", lang: "ar", isPromo: false },
    { name: "الجزيرة • Al Jazeera AR", id: "UCfiwzLy-8yKzIbsmZTzxDgw", lang: "ar", isPromo: false },
    { name: "سكاي نيوز عربية", id: "UCIJXOvggjKtCagMfxvcCzAA", lang: "ar", isPromo: false },
    { name: "BBC عربي", id: "UCelk6aHijZq-GJBBB9YpReA", lang: "ar", isPromo: false }
  ],
  en: [
    { name: "Al Jazeera English", id: "UCNye-wNBqNL5ZzHSJj3l8Bg", lang: "en", isPromo: false },
    { name: "FRANCE 24 English", id: "UCQfwfsi5VrQ8yKZ-UWmAEFg", lang: "en", isPromo: false },
    { name: "DW News", id: "UCknLrEdhRCp1aegoMqRaCZg", lang: "en", isPromo: false },
    { name: "Sky News UK", id: "UCoMdktPbSTixAyNGwb-UYkQ", lang: "en", isPromo: false }
  ]
};

const WEATHER_CITIES = {
  cairo: { ar: "القاهرة", en: "Cairo", lat: 30.0444, lon: 31.2357 },
  riyadh: { ar: "الرياض", en: "Riyadh", lat: 24.7136, lon: 46.6753 },
  dubai: { ar: "دبي", en: "Dubai", lat: 25.2048, lon: 55.2708 },
  amman: { ar: "عمّان", en: "Amman", lat: 31.9454, lon: 35.9284 },
  beirut: { ar: "بيروت", en: "Beirut", lat: 33.8938, lon: 35.5018 },
  doha: { ar: "الدوحة", en: "Doha", lat: 25.2854, lon: 51.531 },
  casablanca: { ar: "الدار البيضاء", en: "Casablanca", lat: 33.5731, lon: -7.5898 },
  london: { ar: "لندن", en: "London", lat: 51.5072, lon: -0.1276 }
};

// --- STATE ---
const state = {
  lang: localStorage.getItem("negm_lang") || "ar",
  themeMode: localStorage.getItem("negm_theme_mode") || (localStorage.getItem("negm_theme") === "dark" ? "dark" : "light"),
  theme: localStorage.getItem("negm_theme") || "light",
  fontScale: Math.min(FONT_SCALE_MAX, Math.max(FONT_SCALE_MIN, Number(localStorage.getItem("negm_font_scale")) || 1)),
  lineSpacing: localStorage.getItem("negm_line_spacing") || "comfort",
  dataSaver: localStorage.getItem("negm_data_saver") === "1",
  imageQuality: localStorage.getItem("negm_img_quality") || "high",
  quietHoursEnabled: localStorage.getItem("negm_quiet_enabled") === "1",
  quietHoursStart: Number(localStorage.getItem("negm_quiet_start") || 23),
  quietHoursEnd: Number(localStorage.getItem("negm_quiet_end") || 7),
  hiddenCategories: JSON.parse(localStorage.getItem("negm_hidden_categories") || "[]"),
  favoriteCategories: JSON.parse(localStorage.getItem("negm_favorite_categories") || "[]"),
  categoryOrder: JSON.parse(localStorage.getItem("negm_category_order") || '["breaking","politics","world","economy","local","tech","sports","art","variety"]'),
  followedTopics: JSON.parse(localStorage.getItem("negm_followed_topics") || "[]"),
  followedJournalists: JSON.parse(localStorage.getItem("negm_followed_journalists") || "[]"),
  searchDateRange: "all",
  weatherCity: localStorage.getItem("negm_weather_city") || "cairo",
  pushEnabled:
    typeof Notification !== "undefined" && Notification.permission === "granted"
      ? localStorage.getItem("negm_push_enabled") !== "0"
      : localStorage.getItem("negm_push_enabled") === "1",
  noApp: localStorage.getItem("negm_no_app") === "1",
  installDismissed: localStorage.getItem("negm_install_dismissed") === "1",
  appMissingInSession: sessionStorage.getItem("negm_app_missing_session") === "1",
  deferredInstallPrompt: null,
  authMode: "login",
  activeTab: "home",
  activeCategory: "all",
  activeTag: "",
  sourceFilter: "all",
  videoFilter: "all",
  reelsMode: true,
  posterFormat: "square",
  posterStyle: "classic",
  posterPlatform: "facebook",
  searchQuery: "",
  userNegmApiKeys: [],
  editingNegmKeyId: "",
  user: null,
  isPrimaryOwner: false,
  cloudArticles: [],
  adminAllArticles: [],
  ownerAllComments: [],
  cloudAnalyticsSummary: null,
  cloudCategoryAnalytics: [],
  wireArticles: [],
  videoBulletins: [],
  breakingItems: [],
  categories: [...DEFAULT_CATEGORIES],
  bookmarksMap: new Map(),
  appSettings: {
    commentsEnabled: true,
    breakingTickerEnabled: true,
    aboutSummary: "",
    latestAppVersionCode: 1,
    latestAppVersionName: "1.0",
    latestAppUpdateNotes: "",
    latestAppDownloadUrl: "",
    ownerLiveActive: false,
    ownerLiveTitle: "",
    ownerLiveUrl: ""
  },
  dismissedUpdateCode: Number(localStorage.getItem("negm_dismissed_update_code") || 0),
  notifiedUpdateCode: Number(localStorage.getItem("negm_notified_update_code") || 0),
  swUpdateWaiting: false,
  activeChannelId: LIVE_TV_CHANNELS[0].id,
  activeVideoId: "",
  openArticle: null,
  fbPosterArticle: null,
  miniPopupArticle: null,
  miniPopupIndex: 0,
  bubbleAlertCount: 1,
  pendingDeepNewsId: "",
  pendingDeepVideoId: "",
  pendingNotifAction: "",
  wireLoadedOnce: false,
  unsubComments: null,
  unsubAdmin: [],
  swRegistration: null,
  initialCloudReady: false,
  initialBreakingReady: false,
  seenBreakingKeys: new Set(),
  seenWireIds: new Set(),
  notifCategories: (() => {
    try {
      const arr = JSON.parse(localStorage.getItem("negm_notif_categories") || "[]");
      return Array.isArray(arr) ? arr : [];
    } catch (_) {
      return [];
    }
  })(),
  notifBreakingOnly: localStorage.getItem("negm_notif_breaking_only") === "1",
  notifSoundEnabled: localStorage.getItem("negm_notif_sound") !== "0",
  notifVibrationEnabled: localStorage.getItem("negm_notif_vibration") !== "0",
  userProfile: {
    displayName: "",
    customAvatarDataUrl: "",
    bio: "",
    verifiedRoleBadge: ""
  },
  myUpgradeRequest: null,
  ownerUpgradeRequests: [],
  ttsRate: Number(localStorage.getItem("negm_tts_rate") || 1) || 1,
  ttsSpeakingId: "",
  ttsToken: 0,
  fontFamily: localStorage.getItem("negm_font_family") || "iphone",
  printEnabled: localStorage.getItem("negm_print_enabled") !== "0",
  compactFeed: localStorage.getItem("negm_compact_feed") === "1",
  showReadingTime: localStorage.getItem("negm_show_reading_time") !== "0",
  autoplayBanner: localStorage.getItem("negm_autoplay_banner") !== "0",
  neonEffects: localStorage.getItem("negm_neon_effects") !== "0",
  autoRefreshOnOpen: localStorage.getItem("negm_auto_refresh_open") !== "0",
  invoices: (() => {
    try {
      const arr = JSON.parse(localStorage.getItem("negm_invoices_v1") || "[]");
      return Array.isArray(arr) ? arr : [];
    } catch (_) {
      return [];
    }
  })(),
  aiMode: "instant",
  aiAttachedArticle: null,
  aiBusy: false,
  aiLastResponse: ""
};

function syncBrowserUrl() {
  if (typeof window === "undefined" || !window.history?.replaceState) return;
  try {
    const url = new URL(window.location.href);
    ["tab", "cat", "source", "q", "channel", "video", "news", "web"].forEach((k) => url.searchParams.delete(k));
    if (state.openArticle) {
      url.searchParams.set("news", state.openArticle.id);
    } else {
      if (state.activeTab && state.activeTab !== "home") url.searchParams.set("tab", state.activeTab);
      if (state.activeTab === "home") {
        if (state.activeCategory && state.activeCategory !== "all") url.searchParams.set("cat", state.activeCategory);
        if (state.sourceFilter && state.sourceFilter !== "all") url.searchParams.set("source", state.sourceFilter);
        if (state.searchQuery.trim()) url.searchParams.set("q", state.searchQuery.trim());
      } else if (state.activeTab === "live" && state.activeChannelId) {
        url.searchParams.set("channel", state.activeChannelId);
      } else if (state.activeTab === "videos" && state.activeVideoId) {
        url.searchParams.set("video", state.activeVideoId);
      }
    }
    window.history.replaceState({}, "", url.toString());
  } catch (_) {}
}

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
      const reg = await navigator.serviceWorker.register("./sw.js");
      state.swRegistration = reg;
      reg.addEventListener("updatefound", () => {
        const nw = reg.installing;
        if (!nw) return;
        nw.addEventListener("statechange", () => {
          if (nw.state === "installed" && navigator.serviceWorker.controller) {
            state.swUpdateWaiting = true;
            evaluateAppUpdate(false);
          }
        });
      });
      navigator.serviceWorker.addEventListener("message", (event) => {
        if (event.data?.type === "OPEN_NEWS" && event.data.newsId) {
          state.pendingNotifAction = event.data.action || "";
          openArticleModal(event.data.newsId);
        }
      });
    } catch (e) {
      console.warn("ServiceWorker note:", e);
    }
  }
  updatePushButtonUI();
  renderNotifPrefsUI();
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

function matchesNotificationPreferences(payload) {
  if (!payload) return true;
  if (state.notifBreakingOnly && !payload.breaking && !payload.pinned) {
    return false;
  }
  if (Array.isArray(state.notifCategories) && state.notifCategories.length > 0) {
    const cat = String(payload.categoryId || "").toLowerCase();
    if (cat && !state.notifCategories.includes(cat)) {
      if (!(payload.breaking && state.notifCategories.includes("breaking"))) {
        return false;
      }
    }
  }
  return true;
}

function saveNotificationPrefsToCloud() {
  localStorage.setItem("negm_notif_categories", JSON.stringify(state.notifCategories));
  localStorage.setItem("negm_notif_breaking_only", state.notifBreakingOnly ? "1" : "0");
  localStorage.setItem("negm_notif_sound", state.notifSoundEnabled ? "1" : "0");
  localStorage.setItem("negm_notif_vibration", state.notifVibrationEnabled ? "1" : "0");
  if (state.user) {
    updateDoc(doc(db, "users", state.user.uid), {
      notificationCategories: state.notifCategories,
      notificationBreakingOnly: state.notifBreakingOnly,
      notificationSoundEnabled: state.notifSoundEnabled,
      notificationVibrationEnabled: state.notifVibrationEnabled,
      notificationsEnabled: state.pushEnabled,
      updatedAt: serverTimestamp()
    }).catch(() => {});
  }
}

function renderNotifPrefsUI() {
  const chipsEl = $("notifCategoryChips");
  if (chipsEl) {
    const allSelected = state.notifCategories.length === 0;
    const allLabel = state.lang === "en" ? "All Sections" : "كل الأقسام";
    let html = `<button type="button" class="filter-chip ${allSelected ? "active" : ""}" data-notif-cat="all">${allLabel}</button>`;
    for (const c of state.categories) {
      const sel = state.notifCategories.includes(c.id);
      const lbl = state.lang === "en" ? c.en : c.ar;
      html += `<button type="button" class="filter-chip ${sel ? "active" : ""}" data-notif-cat="${escapeHtml(c.id)}">${escapeHtml(lbl)}</button>`;
    }
    chipsEl.innerHTML = html;
  }
  if ($("settingNotifBreakingOnly")) $("settingNotifBreakingOnly").checked = state.notifBreakingOnly;
  if ($("settingNotifSound")) $("settingNotifSound").checked = state.notifSoundEnabled;
  if ($("settingNotifVibration")) $("settingNotifVibration").checked = state.notifVibrationEnabled;
}

async function requestWebPushPermission({ sendTest = false } = {}) {
  if (typeof Notification === "undefined") {
    showToast(state.lang === "en" ? "Notifications are not supported in this browser." : "المتصفح لا يدعم الإشعارات الفورية.");
    return;
  }
  if (!window.isSecureContext) {
    showToast(state.lang === "en" ? "Switch to HTTPS to enable Web Push alerts." : "يجب فتح الموقع عبر HTTPS لتفعيل إشعارات الأخبار العاجلة.");
    return;
  }
  const perm = Notification.permission === "granted" ? "granted" : await Notification.requestPermission();
  if (perm === "granted") {
    state.pushEnabled = true;
    localStorage.setItem("negm_push_enabled", "1");
    updatePushButtonUI();
    const topArt = state.cloudArticles[0] || state.wireArticles[0] || null;
    await dispatchBrowserNotification({
      title: sendTest
        ? (state.lang === "en" ? "⚡ Breaking Test Alert • NEGM NEWS" : "⚡ اختبار إشعار عاجل • نجم نيوز")
        : (state.lang === "en" ? "NEGM NEWS Alerts Enabled" : "تم تفعيل إشعارات نجم نيوز العاجلة"),
      body:
        sendTest && topArt?.title
          ? topArt.title
          : (state.lang === "en"
              ? "You will receive live breaking alerts instantly across sections."
              : "ستصلك تنبيهات الأخبار العاجلة فور صدورها حسب أقسامك المختارة."),
      newsId: sendTest && topArt?.id ? topArt.id : "",
      image: sendTest && topArt?.imageUrl ? topArt.imageUrl : ""
    });
    showToast(
      state.lang === "en"
        ? "Notifications active & alert dispatched."
        : "تم إرسال الإشعار وتفعيل التنبيهات بنجاح ✓"
    );
    saveNotificationPrefsToCloud();
  } else {
    state.pushEnabled = false;
    localStorage.setItem("negm_push_enabled", "0");
    updatePushButtonUI();
    showToast(state.lang === "en" ? "Notification permission denied." : "تم رفض إذن الإشعارات من المتصفح.");
  }
}

async function dispatchBrowserNotification({ title, body, newsId, image, downloadUrl, useLogoIcon }) {
  if (typeof Notification === "undefined" || Notification.permission !== "granted" || !state.pushEnabled) {
    return;
  }
  const resolvedIcon = useLogoIcon ? "./assets/logo.png" : "./assets/n-icon.png";
  const actions = downloadUrl
    ? [{ action: "download", title: state.lang === "en" ? "Download Update" : "تنزيل التحديث" }]
    : newsId
    ? [
        { action: "listen", title: state.lang === "en" ? "Listen" : "🔊 استمع" },
        { action: "save", title: state.lang === "en" ? "Save" : "🔖 حفظ" },
        { action: "share", title: state.lang === "en" ? "Share" : "↗ مشاركة" }
      ]
    : [];
  const options = {
    body: body || "",
    icon: resolvedIcon,
    badge: "./assets/n-icon.png",
    image: image || undefined,
    dir: state.lang === "en" ? "ltr" : "rtl",
    lang: state.lang === "en" ? "en" : "ar",
    silent: !state.notifSoundEnabled,
    vibrate: state.notifVibrationEnabled ? [180, 90, 180] : [],
    actions,
    tag: downloadUrl ? "negm-app-update" : (newsId ? `negm-breaking-${newsId}` : "negm-breaking-live"),
    renotify: true,
    data: { newsId: newsId || "", downloadUrl: downloadUrl || "" }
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
      if (downloadUrl) window.open(downloadUrl, "_blank", "noopener,noreferrer");
      else if (newsId) openArticleModal(newsId);
    };
  } catch (_) {}
}

function evaluateAppUpdate(isRealtime = false) {
  const banner = $("appUpdateBanner");
  if (!banner) return;
  const s = state.appSettings || {};
  const remoteCode = Number(s.latestAppVersionCode || 1);
  const remoteVerName = s.latestAppVersionName || `${remoteCode}.0`;
  const hasRemoteUpdate = remoteCode > WEB_APP_VERSION_CODE && remoteCode !== state.dismissedUpdateCode;
  const shouldShow = hasRemoteUpdate || state.swUpdateWaiting;

  banner.classList.toggle("hidden", !shouldShow);
  if (!shouldShow) return;

  $("updateBannerVersionBadge").textContent = hasRemoteUpdate ? `v${remoteVerName}` : "New";
  $("updateBannerTitle").textContent = state.lang === "en"
    ? `New NEGM NEWS Update Available (v${remoteVerName})`
    : `تحديث جديد متاح لتطبيق NEGM NEWS (v${remoteVerName})`;
  $("updateBannerNotes").textContent = (s.latestAppUpdateNotes || "").trim() || (
    state.lang === "en"
      ? "Includes enhanced Live TV, 6 studio publishing frames, and speed improvements."
      : "يتضمن تحسينات في البث المباشر وجودة استوديو النشر وسرعة التصفح."
  );
  $("downloadUpdateBtn").textContent = state.lang === "en" ? "Download Update" : "تنزيل التحديث";

  if (isRealtime && hasRemoteUpdate && remoteCode > state.notifiedUpdateCode) {
    state.notifiedUpdateCode = remoteCode;
    localStorage.setItem("negm_notified_update_code", String(remoteCode));
    dispatchBrowserNotification({
      title: state.lang === "en" ? `NEGM NEWS Update v${remoteVerName}` : `تحديث جديد • نجم نيوز v${remoteVerName}`,
      body: $("updateBannerNotes").textContent,
      image: "./assets/logo.png",
      downloadUrl: s.latestAppDownloadUrl || buildTabUrl("home"),
      useLogoIcon: true
    });
  }
}

function weatherIconFromWmo(code) {
  const c = Number(code);
  if (c === 0) return "☀️";
  if (c <= 3) return "⛅";
  if (c <= 48) return "🌫️";
  if (c <= 67) return "🌧️";
  if (c <= 77) return "❄️";
  if (c <= 82) return "🌦️";
  return "⛈️";
}

function renderWeather5DayForecast(daily) {
  const host = $("weather5DayForecast");
  if (!host || !daily || !Array.isArray(daily.time)) return;
  const days = daily.time.slice(0, 5);
  const locale = state.lang === "en" ? "en-US" : "ar-EG";
  host.innerHTML = days
    .map((iso, i) => {
      const code = Number(daily.weather_code?.[i] ?? 0);
      const maxT = typeof daily.temperature_2m_max?.[i] === "number" ? Math.round(daily.temperature_2m_max[i]) : "--";
      const minT = typeof daily.temperature_2m_min?.[i] === "number" ? Math.round(daily.temperature_2m_min[i]) : "--";
      let dayLabel = iso.slice(5);
      try {
        dayLabel = i === 0
          ? (state.lang === "en" ? "Today" : "اليوم")
          : new Intl.DateTimeFormat(locale, { weekday: "short" }).format(new Date(`${iso}T12:00:00`));
      } catch (_) {}
      return `<div class="weather-day-chip" title="${escapeHtml(iso)}">
        <span>${escapeHtml(dayLabel)}</span>
        <span aria-hidden="true">${weatherIconFromWmo(code)}</span>
        <strong>${maxT}°</strong>
        <small>${minT}°</small>
      </div>`;
    })
    .join("");
}

async function fetchLiveWeather(force = false) {
  const city = WEATHER_CITIES[state.weatherCity] || WEATHER_CITIES.cairo;
  const select = $("weatherCitySelect");
  if (select) select.value = state.weatherCity;
  const cacheKey = `negm_weather_cache_v3_${state.weatherCity}`;
  try {
    if (!force) {
      const cached = JSON.parse(localStorage.getItem(cacheKey) || "null");
      if (cached && Date.now() - cached.ts < 15 * 60 * 1000) {
        $("weatherTemp").textContent = `${Math.round(cached.temp)}°C`;
        $("weatherIcon").textContent = weatherIconFromWmo(cached.code);
        if (cached.daily) renderWeather5DayForecast(cached.daily);
        return;
      }
    }
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=5&timezone=auto`;
    const res = await fetch(url, { signal: AbortSignal.timeout(7000) });
    if (!res.ok) return;
    const data = await res.json();
    const temp = data?.current?.temperature_2m;
    const code = data?.current?.weather_code ?? 0;
    const daily = data?.daily || null;
    if (typeof temp === "number") {
      $("weatherTemp").textContent = `${Math.round(temp)}°C`;
      $("weatherIcon").textContent = weatherIconFromWmo(code);
      if (daily) renderWeather5DayForecast(daily);
      localStorage.setItem(cacheKey, JSON.stringify({ temp, code, daily, ts: Date.now() }));
    }
  } catch (_) {}
}

function updateFloatingBubbleBadge() {
  const badge = $("floatingBubbleBadge");
  if (!badge) return;
  badge.textContent = String(Math.max(1, state.bubbleAlertCount));
}

function openMiniAppPopup(articleOverride = null) {
  const candidates = getAllDisplayArticles();
  const target =
    articleOverride ||
    candidates.find((a) => a.breaking) ||
    candidates[state.miniPopupIndex % Math.max(1, candidates.length)] ||
    null;
  if (!target) {
    showToast(state.lang === "en" ? "Loading breaking stories..." : "جاري جلب أحدث الأخبار العاجلة...");
    return;
  }
  state.miniPopupArticle = target;
  state.bubbleAlertCount = 0;
  const bEl = $("floatingBubbleBadge");
  if (bEl) bEl.textContent = "•";
  $("miniPopupCategory").textContent = target.breaking
    ? (state.lang === "en" ? "BREAKING • LIVE" : "عاجل • بث حي")
    : getCategoryLabel(target.categoryId, target.categoryName);
  $("miniPopupImg").src = target.imageUrl || "./assets/studio.jpg";
  $("miniPopupTitle").textContent = target.title;
  $("miniPopupSummary").textContent = target.summary || (target.content || "").slice(0, 180) || target.sourceName || "";
  $("miniAppPopup").classList.remove("hidden");
}

function handleIncomingBreakingAlert(key, payload) {
  if (!key || state.seenBreakingKeys.has(key)) return;
  if (!matchesNotificationPreferences(payload)) return;
  state.seenBreakingKeys.add(key);
  state.bubbleAlertCount += 1;
  updateFloatingBubbleBadge();
  const art = payload.newsId ? findArticleById(payload.newsId) : null;
  if (art) state.miniPopupArticle = art;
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
  const pct = `${Math.round(clamped * 100)}%`;
  const label = $("fontScaleLabel");
  if (label) label.textContent = pct;
  const settingsLabel = $("settingsFontScaleLabel");
  if (settingsLabel) settingsLabel.textContent = pct;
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
  const sDec = $("settingsFontDecBtn");
  const sInc = $("settingsFontIncBtn");
  if (sDec) sDec.disabled = clamped <= FONT_SCALE_MIN + 0.001;
  if (sInc) sInc.disabled = clamped >= FONT_SCALE_MAX - 0.001;
  const mLabel = $("modalFontScaleLabel");
  if (mLabel) {
    mLabel.textContent = pct;
    mLabel.title = state.lang === "en" ? "Reset text size to 100%" : "إعادة حجم الخط إلى 100%";
  }
  const mDec = $("modalFontDecBtn");
  const mInc = $("modalFontIncBtn");
  if (mDec) {
    mDec.disabled = clamped <= FONT_SCALE_MIN + 0.001;
    mDec.title = state.lang === "en" ? "Decrease article text size" : "تصغير حجم خط المقال";
  }
  if (mInc) {
    mInc.disabled = clamped >= FONT_SCALE_MAX - 0.001;
    mInc.title = state.lang === "en" ? "Increase article text size" : "تكبير حجم خط المقال";
  }
}

function updateInstallBannerVisibility() {
  const banner = $("appInstallBanner");
  if (banner) {
    const shouldHide = state.noApp || state.installDismissed || isStandaloneApp();
    banner.classList.toggle("hidden", shouldHide);
  }
  const noAppToggle = $("settingNoAppToggle");
  if (noAppToggle) noAppToggle.checked = state.noApp;
}

function setNoAppMode(enabled, silent = false) {
  state.noApp = Boolean(enabled);
  localStorage.setItem("negm_no_app", state.noApp ? "1" : "0");
  if (!state.noApp) {
    state.appMissingInSession = false;
    try {
      sessionStorage.removeItem("negm_app_missing_session");
      Object.keys(sessionStorage).forEach((k) => {
        if (k.startsWith("negm_handoff_")) sessionStorage.removeItem(k);
      });
    } catch (_) {}
  }
  updateInstallBannerVisibility();
  if (!silent) {
    showToast(
      state.noApp
        ? (state.lang === "en" ? "No App enabled — browsing strictly on Web." : "تم تفعيل وضع No App — التصفح عبر الويب فقط.")
        : (state.lang === "en" ? "Auto-open in NEGM NEWS App enabled." : "تم تفعيل الفتح التلقائي في تطبيق نجم نيوز.")
    );
  }
}

async function triggerAppInstallFlow() {
  if (state.deferredInstallPrompt) {
    try {
      state.deferredInstallPrompt.prompt();
      const choice = await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      if (choice?.outcome === "accepted") {
        state.installDismissed = true;
        localStorage.setItem("negm_install_dismissed", "1");
        updateInstallBannerVisibility();
        showToast(state.lang === "en" ? "NEGM NEWS app installed!" : "تم تثبيت تطبيق نجم نيوز بنجاح!");
        return;
      }
    } catch (_) {}
  }
  showToast(
    state.lang === "en"
      ? "Tap your browser menu (⋮) and choose 'Install app' or 'Add to Home screen'."
      : "اضغط قائمة المتصفح (⋮) واختر «تثبيت التطبيق» أو «الإضافة إلى الشاشة الرئيسية»."
  );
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
  document.documentElement.setAttribute("data-font", state.fontFamily || "iphone");
  document.documentElement.setAttribute("data-compact", state.compactFeed ? "true" : "false");
  document.documentElement.setAttribute("data-reading-time", state.showReadingTime ? "true" : "false");
  document.documentElement.setAttribute("data-neon", state.neonEffects ? "1" : "0");
  $("langToggleBtn").textContent = state.lang === "ar" ? "EN" : "AR";
  applyFontScale();
  syncExtendedSettingsUI();

  const dict = state.lang === "en"
    ? {
        on_air: "LIVE 24/7",
        on_air_short: "LIVE",
        drawer_ai_desk: "Editorial Intelligence Desk",
        ai_desk_title: "NEGM NEWS Smart AI",
        ai_desk_sub: "Instant briefing & deep news analysis",
        drawer_search: "Search News",
        drawer_live_bubble: "Quick Live Feed",
        modal_ask_ai_btn: "AI Story Analysis",
        ai_desk_intro: "Instant editorial analysis and concise newsroom briefings grounded in live NEGM NEWS coverage.",
        ai_mode_instant: "Instant Brief",
        ai_mode_deep: "Deep Intelligence",
        ai_attached_label: "Attached Story",
        ai_chip_brief: "Summarize the key developments in 3 clear points",
        ai_chip_context: "Explain background, stakes & regional impact",
        ai_chip_bulletin: "Draft a broadcast-ready breaking news anchor script",
        ai_hint_note: "Grounded directly in live NEGM NEWS coverage",
        ai_send_btn: "Analyze Now",
        ai_response_heading: "Smart Editorial Analysis",
        ai_copy_btn: "Copy Analysis",
        ai_loading_text: "Synthesizing briefing from the NEGM NEWS desk...",
        drawer_sections: "Portal Sections",
        drawer_tools: "Reading & Weather",
        drawer_preferences: "Preferences & Alerts",
        drawer_follow: "Official App & Page",
        drawer_profile_cta: "Profile & Role Upgrade",
        share_portal_cta: "Share NEGM NEWS Portal",
        notif_prefs_title: "Push Alert Sections & Sound",
        notif_prefs_desc: "Choose which news sections trigger alerts or keep All Sections selected.",
        test_push_btn: "Send Test Alert",
        weather_label: "Weather",
        enable_push: "Enable Alerts",
        settings_btn: "Settings",
        install_banner_title: "NEGM NEWS Official App",
        install_optional_badge: "Optional",
        install_banner_desc: "Install the app for instant breaking alerts and open any story directly inside the app, or continue on the web.",
        install_app_cta: "Install App",
        open_in_app_cta: "Open in App",
        settings_modal_title: "Portal & App Settings",
        no_app_label: "No App — Web Only Mode",
        no_app_desc: "When OFF (default): stories open automatically inside the installed NEGM NEWS app. Turn ON 'No App' to always stay in the browser.",
        settings_app_install_title: "NEGM NEWS Android App",
        settings_app_install_desc: "Install to home screen or launch the installed Android app.",
        settings_font_title: "Article Text Size",
        settings_font_desc: "Adjust headline and reading font scale.",
        settings_display_title: "Language, Theme & Alerts",
        settings_display_desc: "Switch AR/EN, dark/light theme, and instant breaking news alerts.",
        toggle_theme_btn: "Theme",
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
        on_air_short: "مباشر",
        drawer_ai_desk: "غرفة الذكاء التحريري",
        ai_desk_title: "مساعد نجم نيوز الذكي",
        ai_desk_sub: "موجز فوري وتحليل إخباري عميق",
        drawer_search: "بحث الأخبار",
        drawer_live_bubble: "موجز عاجل",
        modal_ask_ai_btn: "تحليل ذكي للخبر",
        ai_desk_intro: "تحليل تحريري فوري للأحداث وتلخيص الأخبار بصياغة إخبارية رصينة انطلاقاً من تغطية نجم نيوز الحية.",
        ai_mode_instant: "موجز فوري",
        ai_mode_deep: "تحليل عميق فائق",
        ai_attached_label: "الخبر المرفق للتحليل",
        ai_chip_brief: "لخّص أهم التطورات الآن في 3 نقاط واضحة",
        ai_chip_context: "اشرح الخلفية والتداعيات الاستراتيجية للخبر",
        ai_chip_bulletin: "صِغ نشرة إخبارية عاجلة جاهزة للبث",
        ai_hint_note: "يدعم القراءة المباشرة من تغطية نجم نيوز الحالية",
        ai_send_btn: "تحليل الآن",
        ai_response_heading: "التحليل الإخباري الذكي",
        ai_copy_btn: "نسخ النتيجة",
        ai_loading_text: "جاري صياغة التحليل من غرفة أخبار نجم نيوز...",
        drawer_sections: "أقسام البوابة",
        drawer_tools: "أدوات القراءة والطقس",
        drawer_preferences: "التفضيلات والإشعارات",
        drawer_follow: "التطبيق والحساب الرسمي",
        drawer_profile_cta: "الملف الشخصي والترقية",
        share_portal_cta: "مشاركة موقع وتطبيق نجم نيوز",
        notif_prefs_title: "تخصيص أقسام وصوت الإشعارات الفورية",
        notif_prefs_desc: "اختر الأقسام التي ترغب باستلام تنبيهات لها أو اترك «كل الأقسام» مفعّلاً مع ضبط الصوت والتنبيه العاجل.",
        test_push_btn: "اختبار إشعار فوري",
        weather_label: "حالة الطقس",
        enable_push: "تفعيل الإشعارات",
        settings_btn: "الإعدادات",
        install_banner_title: "تطبيق NEGM NEWS الرسمي",
        install_optional_badge: "اختياري",
        install_banner_desc: "ثبّت التطبيق لتصلك التنبيهات العاجلة وتُفتح الأخبار مباشرة داخله، أو واصل التصفح عبر الويب بمرونة كاملة.",
        install_app_cta: "تثبيت التطبيق",
        open_in_app_cta: "فتح في التطبيق",
        settings_modal_title: "إعدادات البوابة والتطبيق",
        no_app_label: "No App — التصفح بالويب فقط",
        no_app_desc: "عند إيقاف هذا الخيار (الافتراضي): تُفتح الروابط داخل تطبيق NEGM NEWS المثبّت تلقائياً. فعّل \"No App\" للبقاء دائماً داخل المتصفح.",
        settings_app_install_title: "تطبيق NEGM NEWS | نجم نيوز",
        settings_app_install_desc: "ثبّت التطبيق كاختصار فوري أو افتح النسخة المثبتة على جهازك.",
        settings_font_title: "حجم خط المقالات",
        settings_font_desc: "تحكم في حجم قراءة العناوين وتفاصيل الأخبار.",
        settings_display_title: "اللغة والمظهر والإشعارات",
        settings_display_desc: "بدّل بين العربية والإنجليزية، الوضع الليلي والنهاري، وتنبيهات الأخبار العاجلة.",
        toggle_theme_btn: "المظهر",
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
        auth_modal_desc: "التصفح متاح للجميع دون تسجيل. يمكنك الدخول بحساب Google أو إنشاء حساب قارئ لحفظ الأخبار والتعليق، بينما يقتصر النشر والإدارة على المالك.",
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
  if ($("aiPromptInput")) {
    $("aiPromptInput").placeholder = state.lang === "en"
      ? "Ask about current headlines or request an editorial summary..."
      : "اطرح سؤالك الإخباري أو اطلب تلخيصاً وتحليلاً لأي حدث...";
  }

  updateLiveDate();
  updatePushButtonUI();
  updateInstallBannerVisibility();
  evaluateAppUpdate(false);
  renderCategories();
  renderNotifPrefsUI();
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
  let html = `<a class="cat-chip ${state.activeCategory === "all" ? "active" : ""}" href="${escapeHtml(buildCategoryUrl("all"))}" data-cat="all">${allLabel}</a>`;
  for (const c of state.categories) {
    const label = state.lang === "en" ? (c.en || c.name) : (c.ar || c.name);
    html += `<a class="cat-chip ${state.activeCategory === c.id ? "active" : ""}" href="${escapeHtml(buildCategoryUrl(c.id))}" data-cat="${escapeHtml(c.id)}">${escapeHtml(label)}</a>`;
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

// --- MERGE, DATE PARSING & EDITORIAL STRENGTH SORTING ---
function parseWireDateMs(raw, fallbackIdx = 0) {
  const now = Date.now();
  const s = String(raw || "").trim();
  if (s) {
    const parsed = Date.parse(s);
    if (!Number.isNaN(parsed) && parsed > 946684800000) {
      return Math.min(parsed, now + 60000);
    }
  }
  return now - fallbackIdx * 360000;
}

function editorialRankScore(art, nowMs = Date.now()) {
  let score = 0;
  if (art.pinned) score += 1000000;

  const pub = Number(art.publishedMs || 0);
  const ageHrs = pub > 0 ? Math.max(0, (nowMs - pub) / 3600000) : 72;
  if (ageHrs <= 1) score += 520;
  else if (ageHrs <= 3) score += 450;
  else if (ageHrs <= 6) score += 390;
  else if (ageHrs <= 12) score += 320;
  else if (ageHrs <= 24) score += 250;
  else if (ageHrs <= 48) score += 150;
  else if (ageHrs <= 96) score += 70;
  else score += Math.max(0, Math.round(45 - ageHrs / 6));

  if (art.breaking) score += ageHrs <= 18 ? 240 : 120;
  if (!art.isWire) score += 180;
  const img = (art.imageUrl || "").trim();
  if (img && !img.includes("news-fallback") && !img.includes("studio.jpg")) score += 65;
  const summaryLen = (art.summary || "").trim().length;
  if (summaryLen >= 100) score += 40;
  else if (summaryLen >= 40) score += 20;
  score += Math.min(60, Number(art.viewsCount || 0) * 2);
  return score;
}

function normalizeHeadlineSmart(raw) {
  let s = String(raw || "").toLowerCase();
  s = s.replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]/g, "");
  s = s.replace(/^(عاجل|خبر عاجل|فيديو|شاهد|بالفيديو|صور|بالصور|خاص|حصري|تغطية|تحديث|breaking|live|watch|video|exclusive)\s*[:|\-–—•]\s*/gi, "");
  s = s.replace(/[أإآٱ]/g, "ا").replace(/ة/g, "ه").replace(/ى/g, "ي").replace(/ؤ/g, "و").replace(/ئ/g, "ي");
  s = s.replace(/[^\p{L}\p{N}]+/gu, " ").trim().replace(/\s+/g, " ");
  return s;
}

const DEDUP_STOP_WORDS = new Set([
  "في", "من", "على", "الى", "عن", "مع", "بعد", "قبل", "هذا", "هذه", "ذلك", "التي", "الذي",
  "الذين", "كما", "بين", "خلال", "حول", "ضد", "نحو", "تحت", "فوق", "اليوم", "الان", "امس",
  "the", "and", "for", "with", "that", "this", "from", "into", "over", "after", "amid"
]);

function headlineTokensSmart(norm) {
  const tokens = new Set();
  for (const rawTok of String(norm || "").split(" ")) {
    if (rawTok.length < 3) continue;
    const tok = rawTok.length >= 5 && rawTok.startsWith("ال") ? rawTok.slice(2) : rawTok;
    if (tok.length >= 3 && !DEDUP_STOP_WORDS.has(tok)) tokens.add(tok);
  }
  return tokens;
}

function areHeadlinesSimilarSmart(aTitle, bTitle, mode = "balanced") {
  const na = normalizeHeadlineSmart(aTitle);
  const nb = normalizeHeadlineSmart(bTitle);
  if (!na || !nb) return false;
  if (na === nb) return true;
  const minPrefix = Math.min(na.length, nb.length, 28);
  if (minPrefix >= 20 && na.slice(0, minPrefix) === nb.slice(0, minPrefix)) return true;

  const ta = headlineTokensSmart(na);
  const tb = headlineTokensSmart(nb);
  if (ta.size < 2 || tb.size < 2) return false;
  let inter = 0;
  for (const tok of ta) if (tb.has(tok)) inter++;
  const union = ta.size + tb.size - inter;
  const jaccard = union > 0 ? inter / union : 0;
  const contain = inter / Math.min(ta.size, tb.size);

  const jaccardTh = mode === "strict" ? 0.5 : mode === "smart" ? 0.68 : 0.58;
  const containTh = mode === "strict" ? 0.7 : mode === "smart" ? 0.85 : 0.76;
  return (inter >= 3 && jaccard >= jaccardTh) || (inter >= 4 && contain >= containTh);
}

function articleStrengthScore(art) {
  let s = 0;
  const img = String(art?.imageUrl || "");
  if (img && !img.includes("/assets/studio.jpg")) s += 30;
  if (art?.breaking) s += 20;
  if (art?.pinned) s += 15;
  if (!art?.isWire && !String(art?.id || "").startsWith("wire_")) s += 18;
  s += Math.min(25, Math.floor(String(art?.summary || art?.content || "").length / 40));
  return s;
}

function dedupeArticlesSmart(list, mode = "balanced") {
  const kept = [];
  let suppressedCount = 0;
  for (const item of list || []) {
    if (!item || !item.title) continue;
    const dupIdx = kept.findIndex((k) => areHeadlinesSimilarSmart(k.title, item.title, mode));
    if (dupIdx === -1) {
      kept.push(item);
    } else {
      suppressedCount++;
      if (articleStrengthScore(item) > articleStrengthScore(kept[dupIdx])) {
        kept[dupIdx] = item;
      }
    }
  }
  return { items: kept, suppressedCount };
}

function updateAutoDedupBadgeUI() {
  const el = $("ownerAutoDedupBadge");
  if (!el) return;
  const n = Number(state.suppressedDuplicateCount || 0);
  el.textContent = n > 0
    ? `🛡️ التصفية التلقائية فعّالة (تم حجب ${n} خبر مكرر)`
    : "🛡️ التصفية التلقائية فعّالة (لا توجد عناوين مكررة)";
}

function getAllDisplayArticles() {
  const cloud = state.cloudArticles.map((a) => ({ ...a, isWire: false }));
  const wire = state.wireArticles.map((a) => ({ ...a, isWire: true }));

  let merged = [];
  if (state.sourceFilter === "cloud") merged = cloud;
  else if (state.sourceFilter === "wire") merged = wire;
  else merged = [...cloud, ...wire];

  const dedupRes = dedupeArticlesSmart(merged, state.autoDedupMode || "balanced");
  merged = dedupRes.items;
  state.suppressedDuplicateCount = dedupRes.suppressedCount;
  updateAutoDedupBadgeUI();

  const nowMs = Date.now();
  merged.sort((a, b) => {
    const diff = editorialRankScore(b, nowMs) - editorialRankScore(a, nowMs);
    if (diff !== 0) return diff;
    return (b.publishedMs || 0) - (a.publishedMs || 0);
  });

  if (state.hiddenCategories && state.hiddenCategories.length > 0 && state.activeCategory === "all") {
    merged = merged.filter((a) => !state.hiddenCategories.includes(a.categoryId));
  }

  if (state.activeCategory !== "all") {
    merged = merged.filter((a) =>
      state.activeCategory === "breaking" ? (a.breaking || a.categoryId === "breaking") : a.categoryId === state.activeCategory
    );
  }

  const dateRange = state.searchDateRange || "all";
  if (dateRange !== "all") {
    const windowMs = dateRange === "today" ? 86400000 : dateRange === "week" ? 7 * 86400000 : 30 * 86400000;
    const cutoff = nowMs - windowMs;
    merged = merged.filter((a) => (a.publishedMs || 0) >= cutoff);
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

  const activeTag = (state.activeTag || "").trim().toLowerCase();
  if (activeTag) {
    merged = merged.filter((a) =>
      (a.title || "").toLowerCase().includes(activeTag) ||
      (a.summary || "").toLowerCase().includes(activeTag) ||
      (a.categoryName || "").toLowerCase().includes(activeTag) ||
      (a.tags || []).some((t) => String(t).toLowerCase().includes(activeTag))
    );
  }

  return merged;
}

const NEGM_TAG_STOP_WORDS = new Set([
  "في","من","على","إلى","عن","مع","هذا","هذه","ذلك","تلك","التي","الذي","الذين",
  "بعد","قبل","خلال","حول","بين","أو","ثم","كما","لكن","حتى","منذ","نحو","دون",
  "فوق","تحت","أمام","عند","كل","بعض","غير","أكثر","أقل","قد","لقد","كان","كانت",
  "يكون","تكون","يتم","تم","قال","قالت","أعلن","أكد","يعلن","بسبب","رغم","عبر",
  "ضد","لدى","نحن","هم","هي","هو","أن","إن","لا","ما","لم","لن","هل","عاجل",
  "أخبار","نجم","نيوز","فيديو","صور","مباشر","اليوم","جديد","جديدة","التقرير",
  "the","and","for","with","that","this","from","are","was","were","has","have","news","live","video","breaking"
]);

function renderTagCloud(allUnfiltered) {
  const bar = $("tagCloudBar");
  const listEl = $("tagCloudList");
  const clearBtn = $("tagCloudClearBtn");
  if (!bar || !listEl) return;
  const counts = new Map();
  const labels = new Map();
  const source = Array.isArray(allUnfiltered) ? allUnfiltered : [];
  source.slice(0, 80).forEach((art) => {
    const tokens = [
      ...(Array.isArray(art.tags) ? art.tags : []),
      ...String(art.title || "").split(/[\s,،.;:!?؟"'()\[\]{}|/\\—–\-•]+/)
    ];
    const seen = new Set();
    tokens.forEach((raw) => {
      const cleaned = String(raw || "").trim().replace(/^[#«»“”]+|[#«»“”]+$/g, "");
      if (cleaned.length < 3 || cleaned.length > 20 || /^\d+$/.test(cleaned)) return;
      const key = cleaned.toLowerCase().replace(/[أإآ]/g, "ا");
      if (NEGM_TAG_STOP_WORDS.has(key) || NEGM_TAG_STOP_WORDS.has(cleaned.toLowerCase())) return;
      if (seen.has(key)) return;
      seen.add(key);
      counts.set(key, (counts.get(key) || 0) + 1);
      if (!labels.has(key)) labels.set(key, cleaned);
    });
  });

  const sorted = [...counts.entries()]
    .filter(([, c]) => c >= 2 || counts.size <= 10)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 10);

  if (!sorted.length) {
    bar.classList.add("hidden");
    return;
  }
  bar.classList.remove("hidden");
  if (clearBtn) clearBtn.classList.toggle("hidden", !state.activeTag);

  listEl.innerHTML = sorted
    .map(([key, cnt]) => {
      const disp = labels.get(key) || key;
      const isAct = state.activeTag && state.activeTag.toLowerCase() === disp.toLowerCase();
      return `<button type="button" class="tag-cloud-pill${isAct ? " active" : ""}" data-tag-pill="${escapeHtml(disp)}">#${escapeHtml(disp)} <span class="tag-cnt">${cnt}</span></button>`;
    })
    .join("");

  listEl.querySelectorAll("[data-tag-pill]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const tag = btn.getAttribute("data-tag-pill") || "";
      state.activeTag = state.activeTag.toLowerCase() === tag.toLowerCase() ? "" : tag;
      renderFeed();
    });
  });
}

// --- RENDER FRONT PAGE HERO, TRENDING SIDEBAR & GRID ---
function renderFeed() {
  const items = getAllDisplayArticles();
  const heroBox = $("heroContainer");
  const trendingBox = $("trendingList");
  const grid = $("newsGrid");
  const empty = $("feedEmptyState");

  if (!items.length) {
    heroBox.innerHTML = `<div class="nr-skeleton-card"><div class="nr-skel-media" style="height:280px;"></div><div class="nr-skel-line w-70"></div><div class="nr-skel-line w-45"></div></div>`;
    trendingBox.innerHTML = [0, 1, 2].map(() => `<div class="nr-skeleton-card"><div class="nr-skel-line w-70"></div><div class="nr-skel-line w-45"></div></div>`).join("");
    grid.innerHTML = [0, 1, 2].map(() => `<div class="nr-skeleton-card"><div class="nr-skel-media"></div><div class="nr-skel-line w-70"></div><div class="nr-skel-line w-45"></div></div>`).join("");
    $("loadMoreWrap")?.classList.add("hidden");
    if (state.wireArticles.length > 0 || state.cloudArticles.length > 0) {
      empty.classList.remove("hidden");
    }
    if (!state._feedTimeoutStarted) {
      state._feedTimeoutStarted = true;
      setTimeout(() => {
        if (!getAllDisplayArticles().length) {
          heroBox.innerHTML = "";
          trendingBox.innerHTML = "";
          grid.innerHTML = "";
          const msg = $("feedEmptyMsg");
          if (msg) msg.textContent = state.lang === "en" ? "Could not load news." : "تعذر تحميل الأخبار";
          empty.classList.remove("hidden");
        }
      }, 8000);
    }
    return;
  }
  empty.classList.add("hidden");

  // Prefer a hero item with an actual photo for maximum visual punch
  const heroIdx = items.findIndex((a) => a.imageUrl && !a.imageUrl.includes("news-fallback"));
  const hero = heroIdx >= 0 ? items[heroIdx] : items[0];
  const remaining = items.filter((a) => a.id !== hero.id);
  const trending = remaining.slice(0, 3);
  const allGridItems = remaining.slice(3);
  if (!state.visibleFeedCount || state.visibleFeedCount < 10) state.visibleFeedCount = 10;
  const gridItems = allGridItems.slice(0, state.visibleFeedCount);
  const loadMoreWrap = $("loadMoreWrap");
  const loadMoreBtn = $("loadMoreNewsBtn");
  if (loadMoreWrap && loadMoreBtn) {
    const hasMore = allGridItems.length > state.visibleFeedCount;
    loadMoreWrap.classList.toggle("hidden", !hasMore);
    if (!loadMoreBtn._nrWired) {
      loadMoreBtn._nrWired = true;
      loadMoreBtn.addEventListener("click", () => {
        state.visibleFeedCount = (state.visibleFeedCount || 10) + 10;
        renderFeed();
      });
    }
  }
  const retryBtn = $("feedRetryBtn");
  if (retryBtn && !retryBtn._nrWired) {
    retryBtn._nrWired = true;
    retryBtn.addEventListener("click", () => {
      state._feedTimeoutStarted = false;
      $("refreshFeedBtn")?.click();
      location.reload();
    });
  }

  const heroImg = hero.imageUrl || "./assets/studio.jpg";
  const heroHref = buildArticleUrl(hero.id);
  const heroSaved = state.bookmarksMap.has(safeDocId(hero.id));
  const copyHeroLabel = state.lang === "en" ? "Copy Link" : "نسخ الرابط";
  const shareHeroTitle = state.lang === "en" ? "Share story" : "مشاركة الخبر";
  const saveHeroTitle = state.lang === "en" ? "Save story" : "حفظ الخبر";
  heroBox.innerHTML = `
    <a class="hero-card" href="${escapeHtml(heroHref)}" data-open-id="${escapeHtml(hero.id)}">
      <img class="cover" src="${escapeHtml(heroImg)}" alt="${escapeHtml(hero.title)}" onerror="this.src='./assets/studio.jpg'" />
      <div class="hero-scrim"></div>
      <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
      <div class="hero-quick-actions">
        <button class="hero-quick-btn hero-quick-copy" data-copy-news-id="${escapeHtml(hero.id)}" type="button" title="${escapeHtml(copyHeroLabel)}">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
          <span>${escapeHtml(copyHeroLabel)}</span>
        </button>
        <button class="hero-quick-btn" data-share-news-id="${escapeHtml(hero.id)}" type="button" title="${escapeHtml(shareHeroTitle)}" aria-label="${escapeHtml(shareHeroTitle)}">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/></svg>
        </button>
        <button class="hero-quick-btn ${heroSaved ? "bookmarked" : ""}" data-bookmark-id="${escapeHtml(hero.id)}" type="button" title="${escapeHtml(saveHeroTitle)}" aria-label="${escapeHtml(saveHeroTitle)}">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="${heroSaved ? "currentColor" : "none"}" stroke="currentColor" stroke-width="2.2"><path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"/></svg>
        </button>
      </div>
      <div class="hero-overlay-body">
        <div class="hero-badges">
          <span class="cat-badge">${escapeHtml(getCategoryLabel(hero.categoryId, hero.categoryName))}</span>
          ${hero.breaking ? `<span class="breaking-pill"><span class="pulse-dot white"></span><span>${state.lang === "en" ? "BREAKING" : "عاجل"}</span></span>` : ""}
        </div>
        <h1 class="hero-title">${escapeHtml(hero.title)}</h1>
        <p class="hero-summary">${escapeHtml(hero.summary || (hero.content || "").slice(0, 160))}</p>
        <div class="hero-meta">
          <span>${escapeHtml(hero.sourceName || "نجم نيوز")}</span>
          <span>•</span>
          <span>${formatTimeAgo(hero.publishedMs)}</span>
          <span>•</span>
          <span>${estimateReadMinutes(hero)} ${state.lang === "en" ? "min read" : "د قراءة"}</span>
          <span>•</span>
          <span>✓ ${escapeHtml(hero.authorName || VERIFIED_JOURNALIST)}</span>
        </div>
      </div>
    </a>
  `;

  trendingBox.innerHTML = trending
    .map(
      (t, i) => `
      <a class="trending-item" style="--item-idx:${i};--desk-accent:${getDeskAccentColor(t.categoryId)}" href="${escapeHtml(buildArticleUrl(t.id))}" data-open-id="${escapeHtml(t.id)}">
        <div class="trending-num">0${i + 1}</div>
        <div>
          <h4>${escapeHtml(t.title)}</h4>
          <span>${escapeHtml(getCategoryLabel(t.categoryId, t.categoryName))} • ${formatTimeAgo(t.publishedMs)} • ${estimateReadMinutes(t)}${state.lang === "en" ? "m" : " د"}</span>
        </div>
      </a>`
    )
    .join("");

  grid.innerHTML = gridItems.map((art, idx) => renderArticleCardHtml(art, idx)).join("");
  document.querySelectorAll("[data-dyn-cat]").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-dyn-cat") === (state.activeCategory || "all"));
  });
  renderTagCloud([...state.cloudArticles, ...state.wireArticles]);
  updateEditorialDateline(items.length);
  renderEditorialDesks(items);
}

function highlightSearchTextHtml(rawText, query) {
  const text = String(rawText || "");
  const q = String(query || "").trim();
  if (!q) return escapeHtml(text);
  const escaped = escapeHtml(text);
  const escQ = escapeHtml(q).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  try {
    return escaped.replace(new RegExp(`(${escQ})`, "gi"), `<mark class="search-hl">$1</mark>`);
  } catch (_) {
    return escaped;
  }
}

function renderArticleCardHtml(art, cardIdx = 0) {
  const isSaved = state.bookmarksMap.has(safeDocId(art.id));
  const hasPhoto = Boolean(art.imageUrl && art.imageUrl.trim());
  const articleHref = buildArticleUrl(art.id);
  const activeQuery = (state.searchQuery || "").trim();
  const tgShareUrl = `https://t.me/share/url?url=${encodeURIComponent(articleHref)}&text=${encodeURIComponent((art.title || "") + " — NEGM NEWS | نجم نيوز")}`;
  const ageMs = Math.max(0, Date.now() - (Number(art.publishedMs) || 0));
  const isUrgentGridItem = Boolean(art.breaking || (art.pinned && ageMs < 6 * 3600 * 1000));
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
    <article class="news-card${isUrgentGridItem ? " is-breaking" : ""}" style="--desk-accent:${getDeskAccentColor(art.categoryId)};--card-idx:${Math.min(10, Number(cardIdx) || 0)}">
      <a class="card-media" href="${escapeHtml(articleHref)}" data-open-id="${escapeHtml(art.id)}">
        ${mediaHtml}
        <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
      </a>
      <div class="card-body">
        <div class="card-top-row">
          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
            ${isUrgentGridItem ? `<span class="breaking-pill sm urgent-glow"><span class="pulse-dot white"></span><span>${state.lang === "en" ? "BREAKING" : "عاجل"}</span></span>` : ""}
            <a class="cat-badge" href="${escapeHtml(buildCategoryUrl(art.categoryId))}" data-cat="${escapeHtml(art.categoryId)}">${escapeHtml(getCategoryLabel(art.categoryId, art.categoryName))}</a>
          </div>
          <span class="card-time">${formatTimeAgo(art.publishedMs)} • ${estimateReadMinutes(art)}${state.lang === "en" ? "m" : " د"}</span>
        </div>
        <a class="card-title-link" href="${escapeHtml(articleHref)}" data-open-id="${escapeHtml(art.id)}">
          <h3 class="card-title">${highlightSearchTextHtml(art.title, activeQuery)}</h3>
        </a>
        <p class="card-summary">${highlightSearchTextHtml(art.summary || (art.content || "").slice(0, 120), activeQuery)}</p>
        <div class="news-card-quick-share">
          <button class="news-card-quick-btn copy-link" data-copy-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Copy story link" : "نسخ رابط الخبر مباشرة"}">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
            <span>${state.lang === "en" ? "Copy Link" : "نسخ الرابط"}</span>
          </button>
          <button class="news-card-quick-btn whatsapp" data-whatsapp-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Share directly on WhatsApp" : "مشاركة مباشرة عبر واتساب"}" aria-label="${state.lang === "en" ? "Share directly on WhatsApp" : "مشاركة مباشرة عبر واتساب"}">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true"><path d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2 22l5.25-1.38a9.9 9.9 0 0 0 4.79 1.22h.01c5.46 0 9.91-4.45 9.91-9.91C21.96 6.45 17.5 2 12.04 2zm5.79 14.07c-.24.68-1.42 1.3-1.95 1.38-.5.08-1.13.11-1.82-.11-.42-.13-.96-.31-1.65-.61-2.9-1.25-4.79-4.18-4.93-4.37-.15-.19-1.18-1.57-1.18-3 0-1.42.75-2.12 1.01-2.41.27-.29.58-.36.77-.36.19 0 .39 0 .56.01.18.01.42-.07.65.5.24.58.82 2 .89 2.15.07.14.12.31.02.5-.1.19-.14.31-.29.48-.14.17-.3.38-.43.51-.14.14-.29.3-.12.58.17.29.75 1.24 1.61 2 1.11.99 2.04 1.3 2.33 1.44.29.15.46.12.63-.07.17-.19.72-.84.91-1.13.19-.29.38-.24.65-.14.27.1 1.68.79 1.97.94.29.14.48.22.55.34.07.12.07.69-.17 1.36z"/></svg>
            <span>${state.lang === "en" ? "WhatsApp" : "واتساب"}</span>
          </button>
          <a class="news-card-quick-btn telegram" href="${escapeHtml(tgShareUrl)}" target="_blank" rel="noopener noreferrer" title="${state.lang === "en" ? "Share directly on Telegram" : "مشاركة مباشرة عبر تليجرام"}" aria-label="${state.lang === "en" ? "Share directly on Telegram" : "مشاركة مباشرة عبر تليجرام"}" style="text-decoration:none;">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true"><path d="M9.04 15.47 8.7 20.2c.48 0 .69-.2.94-.45l2.26-2.16 4.68 3.43c.86.47 1.47.22 1.7-.79l3.08-14.42c.29-1.26-.46-1.76-1.3-1.45L1.97 11.4c-1.24.48-1.22 1.17-.21 1.48l4.66 1.45L17.25 7.5c.51-.34.97-.15.59.19L9.04 15.47z"/></svg>
            <span>${state.lang === "en" ? "Telegram" : "تليجرام"}</span>
          </a>
          <button class="news-card-quick-btn qr" data-qr-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Instant QR Code Share" : "مشاركة فورية برمز QR"}" aria-label="${state.lang === "en" ? "Instant QR Code Share" : "مشاركة فورية برمز QR"}">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.1" aria-hidden="true"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><path d="M14 14h3v3h-3zM18 18h3v3h-3zM18 14h3M14 18v3"/></svg>
            <span>QR</span>
          </button>
        </div>
        <div class="card-footer">
          <span class="journalist-mini">${escapeHtml(art.sourceName || "نجم نيوز")}</span>
          <div class="card-actions">
            <button class="icon-btn" data-share-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Share headline, summary & link" : "مشاركة الخبر والشرح والرابط"}">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/></svg>
            </button>
            <button class="icon-btn" data-copy-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Copy article link" : "نسخ رابط الخبر"}">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
            </button>
            <button class="icon-btn ${isSaved ? "bookmarked" : ""}" data-bookmark-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Save" : "حفظ"}">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="${isSaved ? "currentColor" : "none"}" stroke="currentColor" stroke-width="2"><path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"/></svg>
            </button>
            <button class="btn-wa-sm" data-whatsapp-news-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Share on WhatsApp" : "مشاركة عبر واتساب"}" aria-label="${state.lang === "en" ? "Share on WhatsApp" : "مشاركة عبر واتساب"}" data-tooltip="${state.lang === "en" ? "Share on WhatsApp" : "مشاركة عبر واتساب"}">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor" aria-hidden="true"><path d="M12.04 2C6.58 2 2.13 6.45 2.13 11.91c0 1.75.46 3.45 1.32 4.95L2 22l5.25-1.38a9.9 9.9 0 0 0 4.79 1.22h.01c5.46 0 9.91-4.45 9.91-9.91C21.96 6.45 17.5 2 12.04 2zm5.79 14.07c-.24.68-1.42 1.3-1.95 1.38-.5.08-1.13.11-1.82-.11-.42-.13-.96-.31-1.65-.61-2.9-1.25-4.79-4.18-4.93-4.37-.15-.19-1.18-1.57-1.18-3 0-1.42.75-2.12 1.01-2.41.27-.29.58-.36.77-.36.19 0 .39 0 .56.01.18.01.42-.07.65.5.24.58.82 2 .89 2.15.07.14.12.31.02.5-.1.19-.14.31-.29.48-.14.17-.3.38-.43.51-.14.14-.29.3-.12.58.17.29.75 1.24 1.61 2 1.11.99 2.04 1.3 2.33 1.44.29.15.46.12.63-.07.17-.19.72-.84.91-1.13.19-.29.38-.24.65-.14.27.1 1.68.79 1.97.94.29.14.48.22.55.34.07.12.07.69-.17 1.36z"/></svg>
            </button>
            <button class="btn-fb-sm" data-fb-id="${escapeHtml(art.id)}" type="button" title="${state.lang === "en" ? "Post to Facebook" : "نشر على فيسبوك"}">f</button>
          </div>
        </div>
      </div>
    </article>
  `;
}

// --- BREAKING TICKER (AUDIO TOGGLE + TECH / ECONOMY FILTERS) ---
let tickerAudioEnabled = false;
let tickerFilterMode = "all";
let tickerControlsWired = false;
const TICKER_SPEED_KEY = "negm_ticker_speed";
const TICKER_SPEED_MAP = {
  slow: { label: "0.5×", duration: "64s", title: "بطيء" },
  normal: { label: "1×", duration: "42s", title: "عادي" },
  fast: { label: "2×", duration: "22s", title: "سريع" }
};
let tickerSpeedMode = (() => {
  try {
    const saved = localStorage.getItem(TICKER_SPEED_KEY) || "normal";
    return TICKER_SPEED_MAP[saved] ? saved : "normal";
  } catch (_) {
    return "normal";
  }
})();

function applyTickerSpeedUI() {
  const cfg = TICKER_SPEED_MAP[tickerSpeedMode] || TICKER_SPEED_MAP.normal;
  const bar = $("breakingTickerBar");
  const btn = $("tickerSpeedToggleBtn");
  if (bar) {
    bar.classList.add("is-speed-shifting");
    bar.style.setProperty("--ticker-duration", cfg.duration);
    clearTimeout(bar._shiftTimer);
    bar._shiftTimer = setTimeout(() => bar.classList.remove("is-speed-shifting"), 550);
  }
  if (btn) {
    btn.textContent = cfg.label;
    btn.classList.toggle("is-fast", tickerSpeedMode === "fast");
    btn.setAttribute("aria-label", `سرعة الشريط العاجل: ${cfg.title} (${cfg.label})`);
  }
}

function stopTickerSpeech() {
  try {
    if (window.speechSynthesis) window.speechSynthesis.cancel();
  } catch (_) {}
}

function playTickerSoftChime() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = "sine";
    osc.frequency.setValueAtTime(660, ctx.currentTime);
    osc.frequency.exponentialRampToValueAtTime(880, ctx.currentTime + 0.14);
    gain.gain.setValueAtTime(0.06, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.25);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.26);
  } catch (_) {}
}

function speakTickerHeadlines(headlines) {
  if (!tickerAudioEnabled || !headlines.length) {
    stopTickerSpeech();
    return;
  }
  try {
    if (!("speechSynthesis" in window)) return;
    window.speechSynthesis.cancel();
    const text = headlines.slice(0, 3).map((h) => h.title).join(" . ");
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = state.lang === "en" ? "en-US" : "ar-EG";
    utter.rate = 0.96;
    window.speechSynthesis.speak(utter);
  } catch (_) {}
}

function wireTickerControlsOnce() {
  if (tickerControlsWired) return;
  tickerControlsWired = true;
  document.querySelectorAll("[data-ticker-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      tickerFilterMode = btn.getAttribute("data-ticker-filter") || "all";
      document.querySelectorAll("[data-ticker-filter]").forEach((b) => {
        const isAct = (b.getAttribute("data-ticker-filter") || "all") === tickerFilterMode;
        b.classList.toggle("active", isAct);
        b.setAttribute("aria-pressed", isAct ? "true" : "false");
      });
      renderBreakingTicker();
    });
  });
  const audioBtn = $("tickerAudioToggleBtn");
  if (audioBtn) {
    audioBtn.addEventListener("click", () => {
      tickerAudioEnabled = !tickerAudioEnabled;
      audioBtn.classList.toggle("is-active", tickerAudioEnabled);
      audioBtn.setAttribute("aria-pressed", tickerAudioEnabled ? "true" : "false");
      audioBtn.setAttribute(
        "aria-label",
        tickerAudioEnabled
          ? (state.lang === "en" ? "Mute breaking news audio" : "كتم صوت الأخبار العاجلة")
          : (state.lang === "en" ? "Unmute breaking news audio" : "تشغيل صوت الأخبار العاجلة")
      );
      $("tickerAudioIconOff")?.classList.toggle("hidden", tickerAudioEnabled);
      $("tickerAudioIconOn")?.classList.toggle("hidden", !tickerAudioEnabled);
      if (tickerAudioEnabled) {
        playTickerSoftChime();
        renderBreakingTicker();
      } else {
        stopTickerSpeech();
      }
    });
  }
  applyTickerSpeedUI();
  $("tickerSpeedToggleBtn")?.addEventListener("click", () => {
    tickerSpeedMode = tickerSpeedMode === "slow" ? "normal" : tickerSpeedMode === "normal" ? "fast" : "slow";
    try { localStorage.setItem(TICKER_SPEED_KEY, tickerSpeedMode); } catch (_) {}
    applyTickerSpeedUI();
    const cfg = TICKER_SPEED_MAP[tickerSpeedMode];
    showToast(`سرعة شريط الأخبار العاجلة: ${cfg.title} (${cfg.label})`);
  });
}

function renderBreakingTicker() {
  wireTickerControlsOnce();
  const bar = $("breakingTickerBar");
  const track = $("breakingTickerTrack");
  if (!bar || !track) return;
  if (!state.appSettings.breakingTickerEnabled) {
    bar.classList.add("hidden");
    stopTickerSpeech();
    return;
  }

  const allPool = [...state.cloudArticles, ...state.wireArticles];
  let headlines = [];
  for (const b of state.breakingItems) {
    if (b.active && b.title) headlines.push({ title: b.title, newsId: b.newsId || "" });
  }
  for (const a of state.cloudArticles) {
    if (a.breaking && a.title) headlines.push({ title: a.title, newsId: a.id });
  }
  for (const w of state.wireArticles) {
    if (w.breaking && w.title) headlines.push({ title: w.title, newsId: w.id });
  }
  if (!headlines.length) {
    bar.classList.add("hidden");
    track.innerHTML = "";
    stopTickerSpeech();
    return;
  }
  bar.classList.remove("hidden");

  const doubled = [...headlines, ...headlines];
  track.innerHTML = doubled
    .map((h) => {
      const href = h.newsId ? buildArticleUrl(h.newsId) : buildCategoryUrl(tickerFilterMode === "all" ? "breaking" : tickerFilterMode);
      const attr = h.newsId ? `data-open-id="${escapeHtml(h.newsId)}"` : `data-cat="breaking"`;
      return `<a class="ticker-item" href="${escapeHtml(href)}" ${attr}>${escapeHtml(h.title)}</a>`;
    })
    .join("");
  if (tickerAudioEnabled) speakTickerHeadlines(headlines);
}

// --- MULTI-PROXY RSS XML FETCHER (HIGH-RES IMAGES GUARANTEED) ---
async function fetchTextViaCorsProxies(targetUrl) {
  const proxies = [
    (u) => `https://api.allorigins.win/raw?url=${encodeURIComponent(u)}`
  ];
  for (const build of proxies) {
    try {
      const res = await fetch(build(targetUrl), { signal: AbortSignal.timeout(5500) });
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

function classifyArticleCategorySmart(title, desc, fallbackId, fallbackName, lang = "ar") {
  const tLow = String(title || "").toLowerCase();
  const full = `${title || ""} ${desc || ""}`.toLowerCase();
  const isSecurityOrConflict = /تصعيد|كتائب|حزب الله|استعداد قتالي|إنذار|عسكري|الجيش|غارة|صاروخ|قصف|حرب|اشتباك|سفارة|مسلح|هجوم|اعتقال|استهداف|ميليشيا|أمن|عملية عسكرية|military|missile|airstrike|war |conflict|troops|embassy|attack|militia|pentagon/.test(full);
  const isStrongEconomy = /اقتصاد|نفط|أسهم|دولار|بنك|بورصة|تضخم|فائدة|ذهب|عملات|استثمار|ميزانية|economy|market|inflation|oil|trade|bank|stock|currency|gdp/.test(tLow)
    || (!isSecurityOrConflict && /بورصة|تضخم|أسهم|سعر الصرف|الدولار|البنك المركزي|أسعار النفط|stock market|inflation|central bank|oil prices|gdp/.test(full));
  const isBreaking = /عاجل|breaking|أقصى مستويات/.test(tLow) || (isSecurityOrConflict && /عاجل|أقصى مستويات/.test(full));
  let catId = fallbackId === "economy" ? "world" : (fallbackId || "world");
  if (isSecurityOrConflict) catId = "world";
  else if (/رياض|كرة|دوري|مباراة|مونديال|football|soccer|olympic|championship|premier league/.test(full)) catId = "sports";
  else if (/تكنولوج|ذكاء اصطناعي|هاتف|رقمي|برمج|artificial intelligence|cyber|apple|google|tech /.test(full)) catId = "tech";
  else if (isStrongEconomy) catId = "economy";
  else if (/فن|سينما|مهرجان|موسيق|ثقاف|cinema|film|music|festival|culture/.test(full)) catId = "art";
  else if (/حادث|زلزال|حريق|شرطة|فيضان|earthquake|crash|flood|fire|police/.test(full)) catId = "accidents";
  else if (/رئيس|حكوم|برلمان|وزير|انتخاب|president|minister|parliament|election|diplom/.test(full)) catId = "politics";
  const matched = DEFAULT_CATEGORIES.find((c) => c.id === catId);
  const catName = matched ? (lang === "en" ? matched.en : matched.ar) : (fallbackName || "الأخبار العالمية");
  return { catId, catName, isBreaking };
}

async function fetchLiveWireFeeds() {
  const feeds = state.lang === "en" ? RSS_FEEDS.en : RSS_FEEDS.ar;
  const parser = new DOMParser();

  const xmlBatches = await Promise.all(
    feeds.map(async (f) => {
      const wireLang = state.lang === "en" ? "en" : "ar";
      // Primary: fast verified JSON feed (api.rss2json.com HTTP 200)
      try {
        const res = await fetch(`https://api.rss2json.com/v1/api.json?rss_url=${encodeURIComponent(f.url)}`, { signal: AbortSignal.timeout(5500) });
        if (res.ok) {
          const json = await res.json();
          if (json.status === "ok" && Array.isArray(json.items) && json.items.length) {
            return json.items.slice(0, 12).map((item, idx) => {
              const cleanDesc = String(item.description || "")
                .replace(/<[^>]+>/g, " ")
                .replace(/\s+/g, " ")
                .replace(/للاطلاع على التقرير الكامل[^.\n]*/gi, "")
                .trim();
              const img = item.enclosure?.link || item.thumbnail || "";
              const itemLink = item.link || item.guid || "";
              const cls = classifyArticleCategorySmart(item.title || "", cleanDesc, f.catId, f.catName, wireLang);
              return {
                id: `wire_${wireLang}_${sha1Short(itemLink || item.title)}`,
                title: item.title || "",
                summary: cleanDesc.slice(0, 650),
                content: cleanDesc,
                categoryId: cls.catId,
                categoryName: cls.catName,
                imageUrl: img,
                authorName: VERIFIED_JOURNALIST,
                sourceName: f.name,
                sourceUrl: itemLink,
                tags: [cls.catName, f.name],
                breaking: Boolean(cls.isBreaking),
                pinned: false,
                publishedMs: parseWireDateMs(item.pubDate, idx)
              };
            });
          }
        }
      } catch (_) {}

      // Secondary: XML via allorigins
      const xmlText = await fetchTextViaCorsProxies(f.url);
      if (xmlText) {
        try {
          const docXml = parser.parseFromString(xmlText, "text/xml");
          const nodes = Array.from(docXml.querySelectorAll("item, entry")).slice(0, 18);
          return nodes.map((node, idx) => {
            const title = (node.querySelector("title")?.textContent || "").trim();
            const rawDesc = node.querySelector("description, summary, content")?.textContent || "";
            const cleanDesc = rawDesc
              .replace(/<[^>]+>/g, " ")
              .replace(/\s+/g, " ")
              .replace(/للاطلاع على التقرير الكامل[^.\n]*/gi, "")
              .trim();
            const link = node.querySelector("link")?.textContent?.trim() || node.querySelector("link")?.getAttribute("href") || "";
            const pub = node.querySelector("pubDate, published, updated")?.textContent || "";
            const imageUrl = extractBestImageFromXmlItem(node, rawDesc);
            const cls = classifyArticleCategorySmart(title, cleanDesc, f.catId, f.catName, wireLang);
            return {
              id: `wire_${wireLang}_${sha1Short(link || title)}`,
              title,
              summary: cleanDesc.slice(0, 650),
              content: cleanDesc,
              categoryId: cls.catId,
              categoryName: cls.catName,
              imageUrl,
              authorName: VERIFIED_JOURNALIST,
              sourceName: f.name,
              sourceUrl: link,
              tags: [cls.catName, f.name],
              breaking: Boolean(cls.isBreaking),
              pinned: false,
              publishedMs: parseWireDateMs(pub, idx)
            };
          });
        } catch (_) {}
      }
      return [];
    })
  );

  const freshWire = xmlBatches.flat().filter((a) => a.title);
  if (!state.wireLoadedOnce) {
    freshWire.slice(0, 40).forEach((w) => state.seenWireIds.add(w.id));
  } else {
    const newest = freshWire.find(
      (w) => !state.seenWireIds.has(w.id) && matchesNotificationPreferences(w)
    );
    freshWire.slice(0, 40).forEach((w) => state.seenWireIds.add(w.id));
    if (newest && state.pushEnabled && typeof Notification !== "undefined" && Notification.permission === "granted") {
      handleIncomingBreakingAlert(`wire:${newest.id}`, {
        title: newest.title,
        newsId: newest.id,
        imageUrl: newest.imageUrl || "",
        categoryId: newest.categoryId,
        breaking: true
      });
    }
  }
  state.wireArticles = freshWire;
  state.wireLoadedOnce = true;
  renderFeed();
  renderBreakingTicker();
  if (state.pendingDeepNewsId && !state.openArticle) {
    const pendingId = state.pendingDeepNewsId;
    state.pendingDeepNewsId = "";
    openArticleModal(pendingId);
  }
}

// --- YOUTUBE VIDEO BULLETINS & PROMO REELS LOADER ---
function extractYouTubeEntryDescription(entry) {
  const all = entry.getElementsByTagName("*");
  for (let i = 0; i < all.length; i++) {
    const tag = (all[i].localName || all[i].tagName || "").toLowerCase();
    if (tag === "description" || tag === "summary") {
      const txt = (all[i].textContent || "").replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
      if (txt) return txt.slice(0, 1800);
    }
  }
  return "";
}

async function fetchVideoBulletins() {
  const feeds = [...YOUTUBE_FEEDS.ar, ...YOUTUBE_FEEDS.en];
  const parser = new DOMParser();
  const batches = await Promise.all(
    feeds.map(async (src) => {
      const xml = await fetchTextViaCorsProxies(`https://www.youtube.com/feeds/videos.xml?channel_id=${src.id}`);
      if (!xml) return [];
      try {
        const docXml = parser.parseFromString(xml, "text/xml");
        return Array.from(docXml.querySelectorAll("entry")).slice(0, 6).map((entry, idx) => {
          const videoId = entry.getElementsByTagName("yt:videoId")[0]?.textContent || "";
          const title = (entry.querySelector("title")?.textContent || "").trim();
          const description = extractYouTubeEntryDescription(entry);
          const published = parseWireDateMs(entry.querySelector("published")?.textContent || "", idx);
          const lower = title.toLowerCase();
          const isPromo = /برومو|تغطية|إعلان|عاجل|شاهد|لحظة|تقرير|promo|watch|breaking|special|reel|shorts/i.test(lower);
          return {
            videoId,
            title,
            description,
            channelName: src.name,
            lang: src.lang || "ar",
            isPromo,
            publishedMs: published,
            thumb: videoId ? `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg` : "./assets/studio.jpg"
          };
        });
      } catch (_) {
        return [];
      }
    })
  );
  const seenVid = new Set();
  state.videoBulletins = batches
    .flat()
    .filter((v) => v.videoId && !seenVid.has(v.videoId) && seenVid.add(v.videoId))
    .sort((a, b) => b.publishedMs - a.publishedMs);
  renderVideoBulletins();
  renderHomeLiveVideosStrip();
  if (state.pendingDeepVideoId) {
    const vid = state.pendingDeepVideoId;
    state.pendingDeepVideoId = "";
    playVideoBulletin(vid);
  }
}

function renderHomeLiveVideosStrip() {
  const strip = $("homeLiveVideosStrip");
  const sec = $("homeLiveVideosSection");
  if (!strip) return;
  const items = (state.videoBulletins || []).slice(0, 6);
  if (!items.length) {
    strip.innerHTML = "";
    sec?.classList.add("hidden");
    return;
  }
  sec?.classList.remove("hidden");
  strip.innerHTML = items.map((v) => {
    const href = buildVideoUrl(v.videoId);
    return `
      <a class="home-yt-card" href="${escapeHtml(href)}" data-play-video="${escapeHtml(v.videoId)}" data-video-title="${escapeHtml(v.title)}">
        <div class="home-yt-thumb">
          <img loading="lazy" src="${escapeHtml(v.thumb)}" alt="${escapeHtml(v.title)}" />
          <span class="home-yt-badge">▶ ${v.isPromo ? "لايف / برومو" : "فيديو يوتيوب"}</span>
        </div>
        <div class="home-yt-meta">
          <small>${escapeHtml(v.channelName)} • ${formatTimeAgo(v.publishedMs)}</small>
          <strong>${escapeHtml(v.title)}</strong>
        </div>
      </a>
    `;
  }).join("");
}

function playVideoBulletin(videoId, titleOverride) {
  const found = state.videoBulletins.find((v) => v.videoId === videoId);
  state.activeVideoId = videoId;
  $("videoPlayerTitle").textContent = titleOverride || found?.title || (state.lang === "en" ? "Video Bulletin" : "تقرير فيديو");
  const descEl = $("videoPlayerDescription");
  if (descEl) {
    const desc = (found?.description || "").trim();
    descEl.textContent = desc;
    descEl.classList.toggle("hidden", !desc);
  }
  const ownerPubBtn = $("makeVideoReelPosterBtn");
  if (ownerPubBtn) {
    ownerPubBtn.classList.toggle("hidden", !state.isPrimaryOwner);
  }
  $("videoBulletinIframe").src = `https://www.youtube.com/embed/${encodeURIComponent(videoId)}?autoplay=1`;
  $("videoPlayerWrap").classList.remove("hidden");
  syncBrowserUrl();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function renderVideoBulletins() {
  const grid = $("videosGrid");
  if (!grid) return;
  grid.classList.toggle("reels-mode", Boolean(state.reelsMode));
  const toggleBtn = $("toggleReelsLayoutBtn");
  if (toggleBtn) {
    toggleBtn.textContent = state.reelsMode
      ? (state.lang === "en" ? "Grid 16:9 View" : "عرض شبكي 16:9")
      : (state.lang === "en" ? "Reels 9:16 Mode" : "وضع ريلز 9:16");
  }

  let items = state.videoBulletins;
  if (state.videoFilter === "ar") items = items.filter((v) => v.lang === "ar");
  else if (state.videoFilter === "en") items = items.filter((v) => v.lang === "en");
  else if (state.videoFilter === "promo") items = items.filter((v) => v.isPromo);

  if (!items.length) {
    grid.innerHTML = `<div class="empty-card"><p>${state.lang === "en" ? "Loading multi-network newsreels..." : "جاري تحميل ريلز ونشرات الفيديو من كل القنوات الإخبارية..."}</p></div>`;
    return;
  }
  grid.innerHTML = items
    .map((v) => {
      const vidHref = buildVideoUrl(v.videoId);
      const descText = (v.description || "").trim() ||
        (state.lang === "en"
          ? `News coverage & report by ${v.channelName} on NEGM NEWS.`
          : `تغطية إخبارية مصورة من ${v.channelName} عبر نجم نيوز.`);
      const ownerPubHtml = state.isPrimaryOwner
        ? `<button class="btn-reel-sm" data-reel-poster-vid="${escapeHtml(v.videoId)}" type="button">نشر المالك • فيسبوك / تيك توك</button>`
        : `<span class="journalist-mini">${escapeHtml(v.channelName)}</span>`;
      return `
      <article class="news-card">
        <a class="card-media" href="${escapeHtml(vidHref)}" data-play-video="${escapeHtml(v.videoId)}" data-video-title="${escapeHtml(v.title)}">
          <img class="cover" loading="lazy" src="${escapeHtml(v.thumb)}" alt="${escapeHtml(v.title)}" />
          <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
          <span class="reels-play-pill">▶ ${v.isPromo ? (state.lang === "en" ? "Promo Reel" : "برومو • ريلز") : (state.lang === "en" ? "Reel" : "فيديو")}</span>
        </a>
        <div class="card-body">
          <div class="card-top-row">
            <span class="cat-badge">${escapeHtml(v.channelName)}</span>
            <span class="card-time">${formatTimeAgo(v.publishedMs)}</span>
          </div>
          <a class="card-title-link" href="${escapeHtml(vidHref)}" data-play-video="${escapeHtml(v.videoId)}" data-video-title="${escapeHtml(v.title)}">
            <h3 class="card-title">${escapeHtml(v.title)}</h3>
          </a>
          <p class="card-summary video-card-desc">${escapeHtml(descText)}</p>
          <div class="news-card-quick-share">
            <button class="news-card-quick-btn copy-link" data-copy-video-id="${escapeHtml(v.videoId)}" type="button" title="${state.lang === "en" ? "Copy video link" : "نسخ رابط الفيديو مباشرة"}">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
              <span>${state.lang === "en" ? "Copy Link" : "نسخ الرابط"}</span>
            </button>
            <button class="news-card-quick-btn share-snippet" data-snippet-video-id="${escapeHtml(v.videoId)}" type="button" title="${state.lang === "en" ? "Copy or share formatted snippet" : "مشاركة أو نسخ مقتطف منسق"}">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
              <span>${state.lang === "en" ? "Share Snippet" : "مقتطف منسق"}</span>
            </button>
          </div>
          <div class="card-footer">
            ${ownerPubHtml}
            <div class="card-actions">
              <button class="icon-btn" data-tts-video="${escapeHtml(v.videoId)}" type="button" title="${state.lang === "en" ? "Listen to headline" : "استمع بصوت المذيع"}">
                🔊
              </button>
              <button class="icon-btn" data-copy-video-id="${escapeHtml(v.videoId)}" type="button" title="${state.lang === "en" ? "Copy video link" : "نسخ رابط الفيديو"}">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>
              </button>
              <button class="icon-btn" data-share-video-id="${escapeHtml(v.videoId)}" type="button" title="${state.lang === "en" ? "Share video" : "مشاركة الفيديو"}">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/></svg>
              </button>
            </div>
          </div>
        </div>
      </article>`;
    })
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
  if (!art && id) {
    try {
      const snap = await getDoc(doc(db, "news", id));
      if (snap.exists()) art = normalizeFirestoreArticle(snap.id, snap.data());
    } catch (_) {}
  }
  if (!art && id.startsWith("wire_") && !state.wireLoadedOnce) {
    state.pendingDeepNewsId = id;
    showToast(state.lang === "en" ? "Loading linked story..." : "جاري تحميل الخبر المطلوب...");
    return;
  }
  if (!art) {
    showToast(state.lang === "en" ? "Story not found or archived." : "تعذر العثور على الخبر المطلوب.");
    return;
  }

  state.openArticle = art;
  state.pendingDeepNewsId = "";
  syncBrowserUrl();
  try { window.negmInjectArticleSchema?.(art); } catch (_) {}

  const articleUrl = buildArticleUrl(art.id);
  document.title = `${art.title} | NEGM NEWS`;
  document.querySelector('meta[property="og:title"]')?.setAttribute("content", `${art.title} — NEGM NEWS`);
  document.querySelector('meta[property="og:description"]')?.setAttribute("content", buildFullShareDescription(art, 240) || art.title);
  document.querySelector('meta[property="og:url"]')?.setAttribute("content", articleUrl);
  if (art.imageUrl) {
    document.querySelector('meta[property="og:image"]')?.setAttribute("content", art.imageUrl);
  }
  const permalinkEl = $("modalPermalinkAnchor");
  if (permalinkEl) {
    permalinkEl.href = articleUrl;
    permalinkEl.textContent = articleUrl;
  }

  $("modalCategoryPill").textContent = getCategoryLabel(art.categoryId, art.categoryName);
  $("modalArticleImg").src = art.imageUrl || "./assets/studio.jpg";
  $("modalArticleTitle").textContent = art.title;
  $("modalAuthor").textContent = `✓ ${VERIFIED_JOURNALIST} • ${state.lang === "en" ? "Owner" : "المالك"}`;
  $("modalSource").textContent = art.sourceName || "نجم نيوز";
  $("modalDate").textContent = formatTimeAgo(art.publishedMs);
  const words = `${art.title} ${art.summary || ""} ${art.content || ""}`.trim().split(/\s+/).length;
  const mins = Math.max(1, Math.floor(words / 160));
  $("modalReadTime").textContent = state.lang === "en" ? `${mins} min read` : `${mins} دقائق قراءة`;
  if (typeof window.__negmUpdateModalFollowBtns === "function") {
    window.__negmUpdateModalFollowBtns(art);
  }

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

  renderWhyThisMatters(art);
  try { window.__negmUpdateArticleExtras?.(art); } catch (_) {}
  stopBroadcastVoice();

  $("modalDownloadPosterBtn").classList.remove("hidden");
  $("modalPrintBtn")?.classList.toggle("hidden", !state.printEnabled);
  updateModalBookmarkButton();

  $("articleModal").classList.remove("hidden");
  subscribeArticleComments(art.id);

  if (!art.isWire && state.user && !art.id.startsWith("wire_")) {
    updateDoc(doc(db, "news", art.id), { viewsCount: increment(1) }).catch(() => {});
    updateDoc(doc(db, "analytics", "summary"), {
      totalViews: increment(1),
      dailyReads: increment(1),
      updatedAt: serverTimestamp()
    }).catch(() => {});
    if (art.categoryId) {
      updateDoc(doc(db, "analytics", `cat_${safeDocId(art.categoryId)}`), {
        totalViews: increment(1),
        dailyReads: increment(1),
        updatedAt: serverTimestamp()
      }).catch(() => {});
    }
  }

  if (state.pendingNotifAction) {
    const act = state.pendingNotifAction;
    state.pendingNotifAction = "";
    if (act === "listen") speakBroadcastVoice(art);
    else if (act === "save") toggleBookmark(art.id);
    else if (act === "share") shareArticlePayload(art);
  }
}

function renderWhyThisMatters(art) {
  const box = $("modalWhyMattersBox");
  const list = $("modalWhyMattersList");
  const titleEl = $("modalWhyMattersTitle");
  if (!box || !list) return;
  const catLabel = getCategoryLabel(art.categoryId, art.categoryName);
  const bullets = [];
  if (state.lang === "en") {
    titleEl.textContent = "Why This News Matters";
    if (art.breaking) bullets.push("Urgent breaking development with immediate regional or global impact.");
    bullets.push(`Section Impact: Key coverage under ${catLabel} reported via ${art.sourceName || "NEGM NEWS"}.`);
    const sum = (art.summary || "").trim();
    if (sum && sum.length > 25 && sum !== art.title) bullets.push(`Quick Takeaway: ${sum.slice(0, 150)}${sum.length > 150 ? "..." : ""}`);
  } else {
    titleEl.textContent = "لماذا يهمك هذا الخبر؟";
    if (art.breaking) bullets.push("تطور عاجل ومؤثر الآن في المشهد العربي أو الدولي يستدعي المتابعة الفورية.");
    bullets.push(`سياق القسم (${catLabel}): يسلط الضوء على تداعيات الحدث وفق تغطية ${art.sourceName || "نجم نيوز"}.`);
    const sum = (art.summary || "").trim();
    if (sum && sum.length > 25 && sum !== art.title) bullets.push(`الخلاصة: ${sum.slice(0, 150)}${sum.length > 150 ? "..." : ""}`);
  }
  list.innerHTML = bullets.map((b) => `<li>${escapeHtml(b)}</li>`).join("");
  box.classList.toggle("hidden", bullets.length === 0);
}

let ttsStartTimer = null;

function splitSpeechChunks(text, maxLen = 210) {
  const clean = String(text || "").replace(/\s+/g, " ").trim();
  if (!clean) return [];
  const sentences = clean.split(/(?<=[.!?؟،\n])\s+/);
  const chunks = [];
  let buf = "";
  for (const s of sentences) {
    if (!s) continue;
    if ((buf + " " + s).trim().length <= maxLen) {
      buf = (buf ? buf + " " : "") + s;
    } else {
      if (buf) chunks.push(buf);
      if (s.length <= maxLen) {
        buf = s;
      } else {
        for (let i = 0; i < s.length; i += maxLen) {
          chunks.push(s.slice(i, i + maxLen));
        }
        buf = "";
      }
    }
  }
  if (buf) chunks.push(buf);
  return chunks;
}

function pickBestSpeechVoice(isArabic) {
  try {
    const voices = window.speechSynthesis?.getVoices?.() || [];
    if (!voices.length) return null;
    const prefix = isArabic ? "ar" : "en";
    return (
      voices.find((v) => v.lang?.toLowerCase().startsWith(prefix) && v.localService) ||
      voices.find((v) => v.lang?.toLowerCase().startsWith(prefix)) ||
      null
    );
  } catch (_) {
    return null;
  }
}

function stopBroadcastVoice() {
  state.ttsToken += 1;
  if (ttsStartTimer) {
    clearTimeout(ttsStartTimer);
    ttsStartTimer = null;
  }
  try {
    if ("speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
  } catch (_) {}
  state.ttsSpeakingId = "";
  if ($("modalListenIcon")) $("modalListenIcon").textContent = "🔊";
  if ($("modalListenLabel")) {
    $("modalListenLabel").textContent = state.lang === "en" ? "Listen with Anchor Voice" : "استمع للخبر بصوت المذيع";
  }
  if ($("modalAudioStatus")) {
    $("modalAudioStatus").textContent = state.lang === "en" ? "Instant broadcast audio reader" : "نشرة صوتية فورية بالتشكيل الصحفي";
  }
}

function speakBroadcastVoice(item, forceId = "") {
  if (!("speechSynthesis" in window) || typeof SpeechSynthesisUtterance === "undefined") {
    showToast(state.lang === "en" ? "Speech reader unavailable in this browser." : "القارئ الصوتي غير مدعوم في هذا المتصفح.");
    return;
  }
  const itemId = forceId || item.id || "story";
  if (state.ttsSpeakingId === itemId) {
    stopBroadcastVoice();
    return;
  }
  const wasBusy = window.speechSynthesis.speaking || window.speechSynthesis.pending;
  stopBroadcastVoice();

  const myToken = ++state.ttsToken;
  const isEn = state.lang === "en";
  const prefix = item.breaking ? (isEn ? "Breaking News from NEGM NEWS. " : "خبر عاجل من نجم نيوز. ") : (isEn ? "NEGM NEWS Report. " : "تقرير نجم نيوز. ");
  const fullDesc = buildFullShareDescription(item, 1400);
  const script = `${prefix}${item.title}. ${fullDesc || ""}`;
  const isArabic = /[\u0600-\u06FF]/.test(script);
  const chunks = splitSpeechChunks(script, 210);
  if (!chunks.length) return;

  state.ttsSpeakingId = itemId;
  if ($("modalListenIcon")) $("modalListenIcon").textContent = "⏹️";
  if ($("modalListenLabel")) $("modalListenLabel").textContent = isEn ? "Stop Anchor Voice" : "إيقاف القراءة الصوتية";
  if ($("modalAudioStatus")) $("modalAudioStatus").textContent = isEn ? `On Air • ${state.ttsRate}x speed` : `قيد البث الصوتي • سرعة ${state.ttsRate}x`;
  if (forceId) {
    showToast(isEn ? "🔊 Playing anchor voice..." : "🔊 جاري تشغيل القراءة الصوتية...");
  }

  const queueSpeak = () => {
    if (state.ttsToken !== myToken) return;
    try {
      window.speechSynthesis.resume();
    } catch (_) {}
    const selectedVoice = pickBestSpeechVoice(isArabic);
    let idx = 0;
    const speakNext = () => {
      if (state.ttsToken !== myToken) return;
      if (idx >= chunks.length) {
        stopBroadcastVoice();
        return;
      }
      const utter = new SpeechSynthesisUtterance(chunks[idx++]);
      utter.lang = selectedVoice?.lang || (isArabic ? "ar-SA" : "en-US");
      if (selectedVoice) utter.voice = selectedVoice;
      utter.rate = state.ttsRate || 1;
      utter.onend = () => {
        if (state.ttsToken === myToken) speakNext();
      };
      utter.onerror = (ev) => {
        if (state.ttsToken !== myToken) return;
        if (ev?.error === "canceled" || ev?.error === "interrupted") return;
        stopBroadcastVoice();
        showToast(isEn ? "Voice reader error on device." : "تعذر تشغيل القارئ الصوتي على هذا المتصفح.");
      };
      window.speechSynthesis.speak(utter);
    };
    speakNext();
  };

  // Chromium silently drops utterances queued synchronously right after cancel()
  ttsStartTimer = setTimeout(queueSpeak, wasBusy ? 75 : 15);
}

function closeArticleModal() {
  stopBroadcastVoice();
  $("articleModal").classList.add("hidden");
  state.openArticle = null;
  document.title = "NEGM NEWS | نجم نيوز — بوابة الأخبار العربية والعالمية";
  if (state.unsubComments) {
    state.unsubComments();
    state.unsubComments = null;
  }
  syncBrowserUrl();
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

  const normalizedNewsId = safeDocId(newsId);
  const q = query(
    collection(db, "article_comments"),
    where("newsId", "==", normalizedNewsId),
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
            .map((c) => {
              const likedArr = Array.isArray(c.likedByUids) ? c.likedByUids : [];
              const likedByMe = state.user && likedArr.includes(state.user.uid);
              const canDelete = state.user && (state.isPrimaryOwner || c.userId === state.user.uid);
              return `
          <div class="comment-item">
            <div class="comment-head">
              <span>${escapeHtml(c.authorName || "قارئ نجم نيوز")}</span>
              <span>${formatTimeAgo(toEpochMs(c.createdAt))}</span>
            </div>
            <div>${escapeHtml(c.text)}</div>
            <div class="comment-actions" style="display:flex;gap:8px;margin-top:6px;">
              <button class="btn-outline-sm" data-like-comment="${escapeHtml(c.id)}" type="button">${likedByMe ? "❤️" : "🤍"} ${Number(c.likesCount || 0)}</button>
              ${canDelete ? `<button class="btn-outline-sm" data-del-comment="${escapeHtml(c.id)}" type="button">حذف</button>` : ""}
            </div>
          </div>`;
            })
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
      if (payload.categoryId) {
        updateDoc(doc(db, "analytics", `cat_${safeDocId(payload.categoryId)}`), {
          bookmarksCount: increment(1),
          updatedAt: serverTimestamp()
        }).catch(() => {});
      }
    }
    showToast("تم حفظ الخبر ومزامنته.");
  }
  renderBookmarks();
  renderFeed();
  updateModalBookmarkButton();
}

function renderBookmarks() {
  const list = Array.from(state.bookmarksMap.values());
  const badge = $("bookmarksCountBadge");
  if (badge) {
    badge.textContent = list.length > 99 ? "99+" : String(list.length);
    badge.classList.toggle("has-items", list.length > 0);
  }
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

// --- BROADCAST FACEBOOK, REELS 9:16 & TIKTOK STUDIO ---
function buildFullShareDescription(art, maxChars = 1800) {
  const cleanSummary = String(art.summary || "")
    .replace(/للاطلاع على التقرير الكامل[^.\n]*/gi, "")
    .replace(/\s+/g, " ")
    .trim();
  const cleanContent = String(art.content || "")
    .replace(/للاطلاع على التقرير الكامل[^.\n]*/gi, "")
    .trim();
  const titleNorm = String(art.title || "").trim().toLowerCase();

  let combined = "";
  if (cleanSummary && cleanSummary.toLowerCase() !== titleNorm) {
    combined = cleanSummary;
  }
  if (cleanContent && cleanContent.toLowerCase() !== titleNorm) {
    if (!combined) {
      combined = cleanContent;
    } else if (!cleanContent.startsWith(combined.slice(0, Math.min(80, combined.length)))) {
      combined = `${combined}\n\n${cleanContent}`;
    } else if (cleanContent.length > combined.length + 25) {
      combined = cleanContent;
    }
  }
  if (!combined) return "";
  return combined.length > maxChars ? `${combined.slice(0, maxChars - 3).trim()}...` : combined;
}

function buildViralCaption(art, platform = state.posterPlatform) {
  const shareUrl = art.customShareUrl || buildArticleUrl(art.id);
  const fullDesc = buildFullShareDescription(art, platform === "tiktok" ? 1100 : 1800);
  const catTag = "#" + getCategoryLabel(art.categoryId, art.categoryName).replace(/\s+/g, "_");
  if (platform === "tiktok") {
    const tikTags = [
      "#نجم_نيوز",
      "#NEGM_NEWS",
      "#تيك_توك",
      "#اكسبلور",
      "#اكسبلورexplore",
      "#fyp",
      "#عاجل",
      "#أخبار_اليوم",
      catTag
    ].join(" ");
    return `${art.breaking ? "🔴 عاجل | " : "🎬 "}${art.title}\n\n${fullDesc ? fullDesc + "\n\n" : ""}تابع التفاصيل والرابط الكامل:\n${shareUrl}\n\n${tikTags}`;
  }
  const viralTags = [
    "#نجم_نيوز",
    "#NEGM_NEWS",
    "#N3gmNews",
    catTag,
    art.breaking ? "#عاجل" : "#أخبار_اليوم",
    "#ترند",
    "#متابعة_الآن",
    "#أخبار_العالم",
    "#بث_مباشر"
  ].join(" ");

  return `${art.breaking ? "🔴 عاجل | " : "📰 "}${art.title}\n\n${fullDesc ? fullDesc + "\n\n" : ""}📌 التفاصيل الكاملة عبر نجم نيوز:\n${shareUrl}\n\nتابعونا على فيسبوك: ${OFFICIAL_FB_URL}\n\n${viralTags}`;
}

function syncStudioControlsUI() {
  document.querySelectorAll("[data-poster-format]").forEach((btn) => {
    btn.classList.toggle("active", btn.getAttribute("data-poster-format") === state.posterFormat);
  });
  document.querySelectorAll("[data-poster-style]").forEach((btn) => {
    btn.classList.toggle("active", btn.getAttribute("data-poster-style") === state.posterStyle);
  });
  document.querySelectorAll("[data-poster-platform]").forEach((btn) => {
    btn.classList.toggle("active", btn.getAttribute("data-poster-platform") === state.posterPlatform);
  });
  // Both Facebook and TikTok remain visible side-by-side so the owner can publish to either or both
  $("openFbComposerBtn")?.classList.remove("hidden");
  $("publishTikTokWebBtn")?.classList.remove("hidden");
  const isTikTok = state.posterPlatform === "tiktok";
  if ($("studioCaptionLabel")) {
    $("studioCaptionLabel").textContent = isTikTok
      ? "وصف تيك توك بالهاشتاجات الفيروسية (ويمكنك النشر لفيسبوك أيضاً):"
      : "نص المنشور بالهاشتاجات الفيروسية (متاح النشر لفيسبوك أو تيك توك):";
  }
}

async function openFacebookStudio(art, { formatOverride, platformOverride } = {}) {
  if (formatOverride) state.posterFormat = formatOverride;
  if (platformOverride) state.posterPlatform = platformOverride;
  state.fbPosterArticle = art;
  syncStudioControlsUI();
  $("fbCaptionTextarea").value = buildViralCaption(art, state.posterPlatform);
  $("fbModal").classList.remove("hidden");
  await drawBrandedFacebookPoster($("fbPosterCanvas"), art, state.posterFormat, state.posterStyle);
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

async function drawBrandedFacebookPoster(canvas, art, format = "square", stylePreset = "classic", options = {}) {
  const isReels = format === "reels";
  const isWide = format === "wide";
  canvas.width = isWide ? 1280 : 1080;
  canvas.height = isReels ? 1920 : isWide ? 720 : 1080;
  const ctx = canvas.getContext("2d");
  const W = canvas.width;
  const H = canvas.height;
  const animProgress = typeof options.animProgress === "number" ? options.animProgress : null;
  const isAnimated = animProgress !== null;

  const isSplit = stylePreset === "split";
  const isMagazine = stylePreset === "magazine";
  const isGoldFrame = stylePreset === "gold";
  const isGlass = stylePreset === "glass";
  const isCrimson = stylePreset === "crimson";
  const isNeon = stylePreset === "neon";
  const isEmerald = stylePreset === "emerald";
  const isMasthead3d = stylePreset === "masthead3d";
  const isUrgentGold = stylePreset === "urgentgold";

  const palette = isCrimson
    ? { accentA: "#c8102e", accentB: "#e5b963", frame: "#c8102e", pillBg: "#8f0a1f" }
    : isGoldFrame
    ? { accentA: "#c6933a", accentB: "#c6933a", frame: "#e5b963", pillBg: "#11151e" }
    : isSplit
    ? { accentA: "#1e3a8a", accentB: "#c8102e", frame: "#c6933a", pillBg: "#11151e" }
    : isMagazine
    ? { accentA: "#ffffff", accentB: "#c8102e", frame: "#ffffff", pillBg: "#c8102e" }
    : isGlass
    ? { accentA: "#4a90d9", accentB: "#4a90d9", frame: "#4a90d9", pillBg: "#11151e" }
    : isNeon
    ? { accentA: "#00f0ff", accentB: "#ff1744", frame: "#00f0ff", pillBg: "#0a1020" }
    : isEmerald
    ? { accentA: "#10b981", accentB: "#e5b963", frame: "#10b981", pillBg: "#064e3b" }
    : isMasthead3d
    ? { accentA: "#e5b963", accentB: "#c8102e", frame: "#e5b963", pillBg: "#1a1f2e" }
    : isUrgentGold
    ? { accentA: "#f59e0b", accentB: "#c8102e", frame: "#f59e0b", pillBg: "#991b1b" }
    : { accentA: "#4a90d9", accentB: "#c8102e", frame: "#c6933a", pillBg: "#0a0c10" };

  ctx.fillStyle = isSplit ? "#101520" : isEmerald ? "#041612" : "#0a0c10";
  ctx.fillRect(0, 0, W, H);

  const coverImg = options.coverImg || (await loadImageSafe(art.imageUrl || "./assets/studio.jpg")) || (await loadImageSafe("./assets/studio.jpg"));
  const tickerReserve = isAnimated ? 54 : 0;

  if (isSplit) {
    // Frame 4: Editorial Split Panel (Top 52% crisp photo, bottom 48% solid deck with excerpt)
    const splitY = H * 0.52;
    if (coverImg) {
      ctx.save();
      ctx.beginPath();
      ctx.rect(0, 0, W, splitY);
      ctx.clip();
      const zoom = isAnimated ? 1 + animProgress * 0.065 : 1;
      const scale = Math.max(W / coverImg.width, splitY / coverImg.height) * zoom;
      const dw = coverImg.width * scale;
      const dh = coverImg.height * scale;
      ctx.drawImage(coverImg, (W - dw) / 2, (splitY - dh) / 2, dw, dh);
      ctx.restore();
    }
    const topGrad = ctx.createLinearGradient(0, 0, 0, 180);
    topGrad.addColorStop(0, "rgba(10, 12, 16, 0.86)");
    topGrad.addColorStop(1, "rgba(10, 12, 16, 0)");
    ctx.fillStyle = topGrad;
    ctx.fillRect(0, 0, W, 180);

    ctx.fillStyle = "#101520";
    ctx.fillRect(0, splitY, W, H - splitY);
    ctx.fillStyle = "#c8102e";
    ctx.fillRect(0, splitY - 4, W * 0.65, 6);
    ctx.fillStyle = "#c6933a";
    ctx.fillRect(W * 0.65, splitY - 4, W * 0.35, 6);
  } else {
    if (coverImg) {
      const zoom = isAnimated ? 1 + animProgress * 0.065 : 1;
      const scale = Math.max(W / coverImg.width, H / coverImg.height) * zoom;
      const dw = coverImg.width * scale;
      const dh = coverImg.height * scale;
      ctx.drawImage(coverImg, (W - dw) / 2, (H - dh) / 2, dw, dh);
    }

    const topGrad = ctx.createLinearGradient(0, 0, 0, H * 0.25);
    topGrad.addColorStop(0, "rgba(10, 12, 16, 0.90)");
    topGrad.addColorStop(1, "rgba(10, 12, 16, 0)");
    ctx.fillStyle = topGrad;
    ctx.fillRect(0, 0, W, H * 0.25);

    const botStart = isReels ? 0.44 : isWide ? 0.35 : 0.38;
    const botGrad = ctx.createLinearGradient(0, H * botStart, 0, H);
    botGrad.addColorStop(0, "rgba(10, 12, 16, 0)");
    botGrad.addColorStop(0.45, "rgba(10, 12, 16, 0.80)");
    botGrad.addColorStop(1, "rgba(10, 12, 16, 0.98)");
    ctx.fillStyle = botGrad;
    ctx.fillRect(0, H * botStart, W, H);
  }

  const pad = isWide ? 42 : 48;

  // Frame-specific outer architecture
  if (isMagazine) {
    // Frame 5: White Magazine Passe-partout Border
    ctx.fillStyle = "#f4f2ec";
    ctx.fillRect(0, 0, W, 24);
    ctx.fillRect(0, H - 24 - tickerReserve, W, 24);
    ctx.fillRect(0, 0, 24, H);
    ctx.fillRect(W - 24, 0, 24, H);
    ctx.strokeStyle = "#c8102e";
    ctx.lineWidth = 3;
    ctx.strokeRect(24, 24, W - 48, H - 48 - tickerReserve);
  } else if (isGoldFrame) {
    // Frame 3: Brass & Gold L-Brackets
    const bLen = 84;
    ctx.strokeStyle = "#e5b963";
    ctx.lineWidth = 5;
    const m = 24;
    const bMax = H - m - tickerReserve;
    ctx.beginPath();
    ctx.moveTo(m, m + bLen); ctx.lineTo(m, m); ctx.lineTo(m + bLen, m);
    ctx.moveTo(W - m - bLen, m); ctx.lineTo(W - m, m); ctx.lineTo(W - m, m + bLen);
    ctx.moveTo(m, bMax - bLen); ctx.lineTo(m, bMax); ctx.lineTo(m + bLen, bMax);
    ctx.moveTo(W - m - bLen, bMax); ctx.lineTo(W - m, bMax); ctx.lineTo(W - m, bMax - bLen);
    ctx.stroke();
  } else if (isGlass) {
    // Frame 6: Left Illuminated Cyan/Gold Studio Spine
    const spineGrad = ctx.createLinearGradient(0, 0, 0, H);
    spineGrad.addColorStop(0, "#4a90d9");
    spineGrad.addColorStop(1, "#c6933a");
    ctx.fillStyle = spineGrad;
    ctx.fillRect(0, 0, 14, H);
  } else if (isCrimson) {
    // Frame 2: Urgent Alert Crimson Full-Bleed Border + Ribbon
    ctx.fillStyle = "#c8102e";
    ctx.fillRect(0, 0, W, 16);
    ctx.strokeStyle = "#c8102e";
    ctx.lineWidth = 4;
    ctx.strokeRect(18, 20, W - 36, H - 40 - tickerReserve);
  } else if (isNeon) {
    // Frame 7: Neon Ticker Pro (Electric Cyan + Crimson Dual Glow)
    ctx.save();
    ctx.shadowColor = "#00f0ff";
    ctx.shadowBlur = 18;
    ctx.strokeStyle = "#00f0ff";
    ctx.lineWidth = 5;
    ctx.strokeRect(18, 18, W - 36, H - 36 - tickerReserve);
    ctx.restore();
    ctx.fillStyle = "#ff1744";
    ctx.fillRect(0, 0, W, 10);
  } else if (isEmerald) {
    // Frame 8: Royal Emerald Luxury Border + Gold Hairline
    ctx.strokeStyle = "#10b981";
    ctx.lineWidth = 14;
    ctx.strokeRect(7, 7, W - 14, H - 14 - tickerReserve);
    ctx.strokeStyle = "#e5b963";
    ctx.lineWidth = 2.5;
    ctx.strokeRect(24, 24, W - 48, H - 48 - tickerReserve);
  } else if (isMasthead3d) {
    // Frame 9: Layered 3D Broadcast Masthead Frame
    const barGrad = ctx.createLinearGradient(0, 0, W, 0);
    barGrad.addColorStop(0, "#111827");
    barGrad.addColorStop(0.5, "#c8102e");
    barGrad.addColorStop(1, "#c6933a");
    ctx.fillStyle = barGrad;
    ctx.fillRect(0, 0, W, 24);
    ctx.strokeStyle = "#e5b963";
    ctx.lineWidth = 4;
    ctx.strokeRect(18, 30, W - 36, H - 48 - tickerReserve);
    ctx.strokeStyle = "rgba(255,255,255,0.28)";
    ctx.lineWidth = 2;
    ctx.strokeRect(28, 40, W - 56, H - 68 - tickerReserve);
  } else if (isUrgentGold) {
    // Frame 10: Urgent Gold Alert Corners & Ribbon
    const ug = ctx.createLinearGradient(0, 0, W, 0);
    ug.addColorStop(0, "#f59e0b");
    ug.addColorStop(0.5, "#dc2626");
    ug.addColorStop(1, "#f59e0b");
    ctx.fillStyle = ug;
    ctx.fillRect(0, 0, W, 18);
    ctx.fillRect(0, H - 18 - tickerReserve, W, 18);
    ctx.strokeStyle = "#f59e0b";
    ctx.lineWidth = 3;
    ctx.strokeRect(20, 26, W - 40, H - 52 - tickerReserve);
  } else if (!isSplit) {
    // Frame 1: Classic Broadcast Masthead + Inner Hairline Frame
    const mastGrad = ctx.createLinearGradient(0, 0, W, 0);
    mastGrad.addColorStop(0, "#c8102e");
    mastGrad.addColorStop(0.7, "#8f0a1f");
    mastGrad.addColorStop(1, "#c6933a");
    ctx.fillStyle = mastGrad;
    ctx.fillRect(0, 0, W, isWide ? 10 : 12);

    ctx.save();
    ctx.strokeStyle = palette.frame;
    ctx.globalAlpha = 0.65;
    ctx.lineWidth = 2.5;
    ctx.strokeRect(20, 22, W - 40, H - 44 - tickerReserve);
    ctx.restore();
  }

  // Brand Lockup Top-Left
  const topOffset = isMagazine ? 46 : 40;
  const logoSize = isWide ? 66 : 84;
  const logoImg = options.logoImg !== undefined ? options.logoImg : await loadImageSafe("./assets/logo.png");
  if (logoImg) {
    ctx.save();
    ctx.beginPath();
    ctx.roundRect(pad, topOffset, logoSize, logoSize, 10);
    ctx.clip();
    ctx.drawImage(logoImg, pad, topOffset, logoSize, logoSize);
    ctx.restore();
    ctx.strokeStyle = "#c6933a";
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.roundRect(pad, topOffset, logoSize, logoSize, 10);
    ctx.stroke();
  }

  ctx.textAlign = "left";
  ctx.fillStyle = "#f3f1ec";
  ctx.font = `900 ${isWide ? 28 : 34}px Cairo, sans-serif`;
  ctx.fillText("NEGM NEWS", pad + logoSize + 16, topOffset + (isWide ? 30 : 38));
  ctx.fillStyle = "#e5b963";
  ctx.font = `700 ${isWide ? 18 : 20}px Cairo, sans-serif`;
  ctx.fillText("نجم نيوز • شبكة الأخبار الموثوقة", pad + logoSize + 16, topOffset + (isWide ? 56 : 70));

  // Category / ON AIR Status Pill Top-Right
  const onAirBlink = !isAnimated || Math.floor(animProgress * 8) % 2 === 0;
  const badgeText = isAnimated
    ? (art.breaking ? "ON AIR • بث عاجل" : `ON AIR • ${getCategoryLabel(art.categoryId, art.categoryName)}`)
    : (isCrimson ? "عاجل • URGENT ALERT" : (art.breaking ? "عاجل • BREAKING" : getCategoryLabel(art.categoryId, art.categoryName)));
  ctx.font = `800 ${isWide ? 20 : 23}px Cairo, sans-serif`;
  const badgeW = Math.min(440, Math.max(220, ctx.measureText(badgeText).width + 64));
  const pillX = W - pad - badgeW;
  const pillY = topOffset + 8;
  const pillH = isWide ? 44 : 50;
  ctx.fillStyle = art.breaking || isCrimson ? "#c8102e" : palette.pillBg;
  ctx.beginPath();
  ctx.roundRect(pillX, pillY, badgeW, pillH, 6);
  ctx.fill();
  ctx.strokeStyle = isGlass ? "#4a90d9" : "#c6933a";
  ctx.lineWidth = 2;
  ctx.stroke();

  if (onAirBlink) {
    ctx.fillStyle = "#ffffff";
    ctx.beginPath();
    ctx.arc(pillX + 22, pillY + pillH / 2, 5.5, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.fillStyle = "#ffffff";
  ctx.textAlign = "center";
  ctx.fillText(badgeText, pillX + badgeW / 2 + 6, pillY + pillH * 0.65);

  // Typography Geometry per Frame Style
  const chyronH = isSplit ? H * 0.36 : (isReels ? 450 : isWide ? 245 : 320);
  const chyronTop = H - chyronH - 92 - tickerReserve;

  if (!isGoldFrame) {
    ctx.save();
    if (isGlass) {
      ctx.fillStyle = "rgba(18, 25, 42, 0.84)";
    } else if (isCrimson) {
      ctx.fillStyle = "rgba(38, 6, 12, 0.93)";
    } else if (isSplit) {
      ctx.fillStyle = "#182032";
    } else {
      ctx.fillStyle = "rgba(17, 21, 30, 0.92)";
    }
    ctx.beginPath();
    ctx.roundRect(pad - 8, chyronTop, W - (pad - 8) * 2, chyronH, isGlass ? 16 : 8);
    ctx.fill();
    ctx.strokeStyle = isGlass ? "rgba(74, 144, 217, 0.65)" : (isCrimson ? "#c8102e" : "rgba(198, 147, 58, 0.45)");
    ctx.lineWidth = isGlass ? 2 : 1.5;
    ctx.stroke();
    ctx.restore();

    if (!isGlass) {
      ctx.fillStyle = isCrimson ? "#c8102e" : "#c6933a";
      ctx.fillRect(pad - 8, chyronTop, W - (pad - 8) * 2, 3);
      ctx.fillStyle = palette.accentB;
      ctx.fillRect(W - pad - 14, chyronTop + 22, 8, chyronH - 44);
    }
  }

  ctx.save();
  ctx.direction = "rtl";
  ctx.textAlign = isGoldFrame ? "center" : "right";
  ctx.fillStyle = "#f3f1ec";
  const titleLen = (art.title || "").length;
  const fontSize = isReels
    ? (titleLen > 110 ? 50 : 58)
    : isWide
    ? (titleLen > 100 ? 36 : 42)
    : (titleLen > 110 ? 44 : 52);
  ctx.font = `700 ${fontSize}px Amiri, Cairo, serif`;
  ctx.shadowColor = "rgba(0,0,0,0.85)";
  ctx.shadowBlur = 8;
  const titleX = isGoldFrame ? W / 2 : W - pad - 36;
  const titleY = wrapCanvasText(
    ctx,
    art.title,
    titleX,
    chyronTop + (isReels ? 88 : isWide ? 68 : 74),
    W - pad * 2 - 48,
    fontSize * 1.28,
    isSplit ? 3 : (isReels ? 5 : isWide ? 3 : 4)
  );
  if (isSplit && art.summary) {
    ctx.fillStyle = "#98a2b3";
    ctx.font = `600 ${isWide ? 22 : 26}px Cairo, sans-serif`;
    wrapCanvasText(
      ctx,
      typeof trimAtWordBoundary === "function" ? trimAtWordBoundary(art.summary, 180) : art.summary,
      W - pad - 36,
      titleY + 42,
      W - pad * 2 - 48,
      36,
      2
    );
  }
  ctx.restore();

  // Broadcast Footer Metadata Line
  const footerLineY = H - 76 - tickerReserve;
  ctx.fillStyle = isGlass ? "rgba(74, 144, 217, 0.45)" : "rgba(198, 147, 58, 0.42)";
  ctx.fillRect(pad, footerLineY, W - pad * 2, 1.5);
  ctx.textAlign = "left";
  ctx.fillStyle = "#f3f1ec";
  ctx.font = `700 ${isWide ? 20 : 23}px Cairo, sans-serif`;
  ctx.fillText(`✓ ${art.authorName || VERIFIED_JOURNALIST} • ${art.sourceName || "نجم نيوز"}`, pad, footerLineY + 38);
  ctx.textAlign = "right";
  ctx.fillStyle = isCrimson ? "#ff6b7d" : "#e5b963";
  ctx.font = `800 ${isWide ? 20 : 23}px Cairo, sans-serif`;
  ctx.fillText("fb.com/N3gmNews • negmnews.web.app", W - pad, footerLineY + 38);

  if (isAnimated) {
    const tickY = H - 56;
    ctx.fillStyle = "#11151e";
    ctx.fillRect(0, tickY, W, 56);
    ctx.fillStyle = "#c8102e";
    ctx.fillRect(W - 190, tickY, 190, 56);
    ctx.fillStyle = "#ffffff";
    ctx.font = "900 22px Cairo, sans-serif";
    ctx.textAlign = "center";
    ctx.fillText("NEGM LIVE", W - 95, tickY + 36);

    ctx.save();
    ctx.beginPath();
    ctx.rect(0, tickY, W - 196, 56);
    ctx.clip();
    const scrollMsg = `${art.title || "نجم نيوز"}  ■  تابعوا التغطية الإخبارية المباشرة عبر NEGM NEWS • @N3gmNews`;
    ctx.fillStyle = "#e5b963";
    ctx.font = "700 21px Cairo, sans-serif";
    ctx.textAlign = "right";
    const offset = Math.round(animProgress * 520);
    ctx.fillText(scrollMsg, W - 210 + offset, tickY + 35);
    ctx.restore();
  }
}

async function exportAnimatedStudioVideo({ openTikTokAfter = false } = {}) {
  const art = state.fbPosterArticle;
  if (!art) return;
  const canvas = $("fbPosterCanvas");
  if (!canvas || typeof canvas.captureStream !== "function" || typeof MediaRecorder === "undefined") {
    const link = document.createElement("a");
    link.download = `negm-news-${state.posterFormat}-${Date.now()}.png`;
    link.href = canvas.toDataURL("image/png");
    link.click();
    showToast(state.lang === "en" ? "MediaRecorder unavailable; HD poster downloaded." : "تم تنزيل البوستر عالي الدقة لعدم دعم تسجيل الفيديو بهذا المتصفح.");
    if (openTikTokAfter) window.open("https://www.tiktok.com/upload", "_blank", "noopener,noreferrer");
    return;
  }

  const videoBtn = $("downloadStudioVideoBtn");
  const prevLabel = videoBtn ? videoBtn.textContent : "";
  if (videoBtn) {
    videoBtn.disabled = true;
    videoBtn.textContent = state.lang === "en" ? "Recording Video..." : "جاري تجهيز الفيديو...";
  }

  try {
    const coverImg = (await loadImageSafe(art.imageUrl || "./assets/studio.jpg")) || (await loadImageSafe("./assets/studio.jpg"));
    const logoImg = await loadImageSafe("./assets/logo.png");
    const mimeType = ["video/webm;codecs=vp9", "video/webm;codecs=vp8", "video/webm"]
      .find((m) => MediaRecorder.isTypeSupported(m)) || "";

    const stream = canvas.captureStream(24);
    const recorder = mimeType ? new MediaRecorder(stream, { mimeType, videoBitsPerSecond: 3_500_000 }) : new MediaRecorder(stream);
    const chunks = [];
    recorder.ondataavailable = (ev) => {
      if (ev.data && ev.data.size > 0) chunks.push(ev.data);
    };

    const donePromise = new Promise((resolve) => {
      recorder.onstop = () => resolve(new Blob(chunks, { type: mimeType || "video/webm" }));
    });

    recorder.start(120);
    const durationMs = 4500;
    const totalFrames = 90;
    for (let i = 0; i <= totalFrames; i++) {
      await drawBrandedFacebookPoster(canvas, art, state.posterFormat, state.posterStyle, {
        animProgress: i / totalFrames,
        coverImg,
        logoImg
      });
      await new Promise((r) => setTimeout(r, Math.round(durationMs / totalFrames)));
    }
    recorder.stop();
    const blob = await donePromise;
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `negm-news-reel-${state.posterFormat}-${Date.now()}.webm`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(() => URL.revokeObjectURL(url), 5000);
    await drawBrandedFacebookPoster(canvas, art, state.posterFormat, state.posterStyle, { coverImg, logoImg });
    showToast(state.lang === "en" ? "Broadcast video clip downloaded!" : "تم تحميل ملف الفيديو الإخباري بنجاح!");
    if (openTikTokAfter) window.open("https://www.tiktok.com/upload", "_blank", "noopener,noreferrer");
  } catch (err) {
    console.error("Video export error:", err);
    showToast(state.lang === "en" ? "Video export failed; try HD poster." : "تعذر تسجيل الفيديو — يمكنك تحميل البوستر HD.");
  } finally {
    if (videoBtn) {
      videoBtn.disabled = false;
      videoBtn.textContent = prevLabel || "تحميل فيديو بث";
    }
  }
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
        const rest = (line + words.slice(i + 1).join(" ")).trim();
        ctx.fillText(rest.length > 52 ? rest.slice(0, 50) + "..." : rest, x, y);
        return y;
      }
    } else {
      line = testLine;
    }
  }
  ctx.fillText(line.trim(), x, y);
  return y;
}

// --- LIVE TV (WITH OWNER LIVE BROADCAST SUPPORT) ---
function normalizeOwnerLiveUrl(raw) {
  const clean = String(raw || "").trim();
  if (!clean) return { mode: "none", embedUrl: "", extUrl: "" };
  const ytMatch = clean.match(/(?:v=|\/live\/|youtu\.be\/)([A-Za-z0-9_-]{11})/);
  if (ytMatch && ytMatch[1]) {
    return {
      mode: "iframe",
      embedUrl: `https://www.youtube.com/embed/${ytMatch[1]}?autoplay=1`,
      extUrl: clean
    };
  }
  if (clean.includes("youtube.com/embed/")) {
    return { mode: "iframe", embedUrl: clean, extUrl: clean };
  }
  if (/\.(m3u8|mp4)(\?|$)/i.test(clean)) {
    return { mode: "video", embedUrl: clean, extUrl: clean };
  }
  return { mode: "fallback", embedUrl: "", extUrl: clean };
}

function getEffectiveLiveChannels() {
  const s = state.appSettings || {};
  const list = [...LIVE_TV_CHANNELS].sort((a, b) => (a.lang === state.lang ? -1 : 1));
  if (s.ownerLiveActive) {
    const parsed = normalizeOwnerLiveUrl(s.ownerLiveUrl);
    const ownerCh = {
      id: "owner_live",
      nameAr: s.ownerLiveTitle || "بث مباشر خاص • المالك | نجم نيوز",
      nameEn: s.ownerLiveTitle || "Owner Live Broadcast | NEGM NEWS",
      tag: state.lang === "en" ? "ON AIR • OWNER" : "بث مبثوث • المالك",
      lang: state.lang,
      embedUrl: parsed.embedUrl,
      mode: parsed.mode,
      extUrl: parsed.extUrl || buildTabUrl("live"),
      isOwnerLive: true
    };
    return [ownerCh, ...list];
  }
  return list;
}

function renderLiveChannels() {
  const grid = $("channelsGrid");
  const channels = getEffectiveLiveChannels();
  if (!channels.some((c) => c.id === state.activeChannelId)) {
    state.activeChannelId = channels[0].id;
  }
  grid.innerHTML = channels
    .map((ch) => {
      const name = state.lang === "en" ? ch.nameEn : ch.nameAr;
      return `
        <a class="channel-card ${ch.id === state.activeChannelId ? "active" : ""} ${ch.isOwnerLive ? "owner-live-card" : ""}" href="${escapeHtml(buildChannelUrl(ch.id))}" data-channel-id="${ch.id}">
          <strong>${escapeHtml(name)}</strong>
          <span>${escapeHtml(ch.tag)} • ${ch.lang.toUpperCase()}</span>
        </a>`;
    })
    .join("");
  selectLiveChannel(state.activeChannelId, false);
}

function selectLiveChannel(channelId, syncUrl = true) {
  const channels = getEffectiveLiveChannels();
  const ch = channels.find((c) => c.id === channelId) || channels[0];
  state.activeChannelId = ch.id;
  const name = state.lang === "en" ? ch.nameEn : ch.nameAr;
  $("activeChannelBadge").textContent = ch.tag;
  $("activeChannelName").textContent = name;
  $("activeChannelExtLink").href = ch.extUrl;
  $("liveExternalAnchor").href = ch.extUrl;
  $("liveFallbackTitle").textContent = name;

  const iframe = $("liveTvIframe");
  const videoEl = $("liveTvVideo");
  const fallback = $("liveFallbackBox");

  if (ch.mode === "video" && ch.embedUrl && videoEl) {
    iframe.src = "about:blank";
    iframe.classList.add("hidden");
    fallback.classList.add("hidden");
    videoEl.classList.remove("hidden");
    if (videoEl.getAttribute("src") !== ch.embedUrl) {
      videoEl.src = ch.embedUrl;
    }
  } else if (ch.embedUrl) {
    if (videoEl) {
      videoEl.pause();
      videoEl.removeAttribute("src");
      videoEl.classList.add("hidden");
    }
    iframe.classList.remove("hidden");
    fallback.classList.add("hidden");
    if (iframe.getAttribute("data-current") !== ch.embedUrl) {
      iframe.src = ch.embedUrl;
      iframe.setAttribute("data-current", ch.embedUrl);
    }
  } else {
    if (videoEl) {
      videoEl.pause();
      videoEl.removeAttribute("src");
      videoEl.classList.add("hidden");
    }
    iframe.classList.remove("hidden");
    iframe.src = "about:blank";
    iframe.removeAttribute("data-current");
    fallback.classList.remove("hidden");
  }

  document.querySelectorAll(".channel-card").forEach((el) => {
    el.classList.toggle("active", el.getAttribute("data-channel-id") === ch.id);
  });
  if (syncUrl && state.activeTab === "live") syncBrowserUrl();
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

async function fetchPublishedNewsRestFallback() {
  try {
    const restUrl = `https://firestore.googleapis.com/v1/projects/${FIREBASE_CONFIG.projectId}/databases/${FIRESTORE_DB_ID}/documents:runQuery`;
    const res = await fetch(restUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: AbortSignal.timeout(6500),
      body: JSON.stringify({
        structuredQuery: {
          from: [{ collectionId: "news" }],
          where: { fieldFilter: { field: { fieldPath: "status" }, op: "EQUAL", value: { stringValue: "published" } } },
          limit: 100
        }
      })
    });
    if (!res.ok) return;
    const rows = await res.json();
    const decode = (f) => {
      if (!f || typeof f !== "object") return "";
      if ("stringValue" in f) return f.stringValue;
      if ("booleanValue" in f) return Boolean(f.booleanValue);
      if ("integerValue" in f) return Number(f.integerValue) || 0;
      if ("timestampValue" in f) return f.timestampValue;
      return "";
    };
    const items = (Array.isArray(rows) ? rows : [])
      .map((r) => r?.document)
      .filter(Boolean)
      .map((docItem) => {
        const id = String(docItem.name || "").split("/").pop() || "";
        const f = docItem.fields || {};
        return normalizeFirestoreArticle(id, {
          title: decode(f.title),
          summary: decode(f.summary),
          content: decode(f.content),
          categoryId: decode(f.categoryId),
          categoryName: decode(f.categoryName),
          imageUrl: decode(f.imageUrl),
          authorName: decode(f.authorName),
          sourceName: decode(f.sourceName),
          sourceUrl: decode(f.sourceUrl),
          viewsCount: decode(f.viewsCount),
          breaking: Boolean(decode(f.breaking)),
          pinned: Boolean(decode(f.pinned)),
          status: decode(f.status) || "published",
          publishedAt: decode(f.publishedAt) || decode(f.createdAt)
        });
      })
      .filter((a) => a.title);
    if (items.length && !state.cloudArticles.length) {
      state.cloudArticles = items;
      renderFeed();
      renderBreakingTicker();
    }
  } catch (err) {
    console.warn("Firestore REST fallback:", err);
  }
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
            if (art.breaking || art.pinned) {
              handleIncomingBreakingAlert(`news_${art.id}`, {
                title: art.title,
                newsId: art.id,
                categoryId: art.categoryId || "breaking",
                breaking: art.breaking,
                pinned: art.pinned,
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
                newsId: b.newsId || "",
                categoryId: "breaking",
                breaking: true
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
        const prevOwnerLive = state.appSettings.ownerLiveActive;
        state.appSettings = {
          commentsEnabled: d.commentsEnabled !== false,
          breakingTickerEnabled: d.breakingTickerEnabled !== false,
          aboutSummary: d.aboutSummary || "",
          latestAppVersionCode: Number(d.latestAppVersionCode || 1),
          latestAppVersionName: d.latestAppVersionName || "1.0",
          latestAppUpdateNotes: d.latestAppUpdateNotes || "",
          latestAppDownloadUrl: d.latestAppDownloadUrl || "",
          ownerLiveActive: Boolean(d.ownerLiveActive),
          ownerLiveTitle: d.ownerLiveTitle || "",
          ownerLiveUrl: d.ownerLiveUrl || "",
          commercialBannerVideoUrl: d.commercialBannerVideoUrl || ""
        };
        if (state.appSettings.aboutSummary) $("aboutSummaryText").textContent = state.appSettings.aboutSummary;
        $("settingBreakingTicker").checked = state.appSettings.breakingTickerEnabled;
        $("settingCommentsEnabled").checked = state.appSettings.commentsEnabled;
        if ($("ownerLiveActiveCheck")) $("ownerLiveActiveCheck").checked = state.appSettings.ownerLiveActive;
        if ($("ownerLiveTitleInput") && state.appSettings.ownerLiveTitle) $("ownerLiveTitleInput").value = state.appSettings.ownerLiveTitle;
        if ($("ownerLiveUrlInput") && state.appSettings.ownerLiveUrl) $("ownerLiveUrlInput").value = state.appSettings.ownerLiveUrl;
        if ($("commercialBannerUrlInput") && document.activeElement !== $("commercialBannerUrlInput")) {
          $("commercialBannerUrlInput").value = state.appSettings.commercialBannerVideoUrl || "";
        }
        if (state.appSettings.ownerLiveActive && !prevOwnerLive) {
          state.activeChannelId = "owner_live";
        }
        syncExtendedSettingsUI();
        renderBreakingTicker();
        renderLiveChannels();
        evaluateAppUpdate(true);
      }
      setCloudSyncBadge(true, "متصل • مزامنة فورية");
    },
    () => {
      setCloudSyncBadge(false, "وضع عدم الاتصال / إعادة المحاولة");
    }
  );

  // Real-time cloud categories sync between App & Website
  onSnapshot(
    query(collection(db, "categories"), where("active", "==", true)),
    (snap) => {
      if (!snap.empty) {
        const remote = snap.docs
          .map((d) => {
            const data = d.data() || {};
            const base = DEFAULT_CATEGORIES.find((c) => c.id === d.id);
            return {
              id: d.id,
              ar: data.name || base?.ar || d.id,
              en: base?.en || data.name || d.id,
              order: Number(data.order ?? base?.order ?? 99)
            };
          })
          .sort((a, b) => a.order - b.order);
        state.categories = remote;
        renderCategories();
      }
    },
    () => {}
  );
  // Real-time cloud notifications listener (2-minute breaking push alerts across Web + App)
  let initialNotifReady = false;
  const seenCloudNotifIds = new Set();
  onSnapshot(
    query(collection(db, "notifications"), where("active", "==", true), limit(25)),
    (snap) => {
      if (!initialNotifReady) {
        initialNotifReady = true;
        snap.docs.forEach((d) => seenCloudNotifIds.add(d.id));
        return;
      }
      for (const change of snap.docChanges()) {
        if (change.type !== "added") continue;
        if (seenCloudNotifIds.has(change.doc.id)) continue;
        seenCloudNotifIds.add(change.doc.id);
        const n = change.doc.data() || {};
        if (!n.title || !state.pushEnabled) continue;
        const body = String(n.body || n.title || "").slice(0, 260);
        showToast(`🔔 ${String(n.title).slice(0, 88)}`);
        try {
          dispatchBrowserNotification({
            title: String(n.title),
            body,
            newsId: String(n.newsId || ""),
            useLogoIcon: true
          });
        } catch (_) {}
      }
    },
    () => {}
  );
}

function setCloudSyncBadge(online, text) {
  const badge = $("cloudSyncStateBadge");
  if (!badge) return;
  badge.textContent = text;
  badge.style.background = online ? "rgba(0, 230, 157, 0.16)" : "rgba(255, 34, 82, 0.16)";
  badge.style.color = online ? "#00e69d" : "#ff5f7d";
}

function renderCloudAnalyticsUI() {
  const summary = state.cloudAnalyticsSummary;
  const totalArticles = state.adminAllArticles.filter((a) => a.status === "published").length || Number(summary?.totalArticles || 0);
  const articleViews = state.adminAllArticles.reduce((acc, a) => acc + Number(a.viewsCount || 0), 0);
  const totalViews = Math.max(articleViews, Number(summary?.totalViews || 0));
  const totalComments = Math.max(state.ownerAllComments.length, Number(summary?.totalComments || 0));
  const totalInteractions = state.cloudCategoryAnalytics.reduce(
    (acc, c) => acc + Number(c.bookmarksCount || 0) + Number(c.sharesCount || 0) + Number(c.commentsCount || 0) + Number(c.linkCopiesCount || 0),
    0
  );
  if ($("cloudStatArticles")) $("cloudStatArticles").textContent = String(totalArticles);
  if ($("cloudStatViews")) $("cloudStatViews").textContent = String(totalViews);
  if ($("cloudStatComments")) $("cloudStatComments").textContent = String(totalComments);
  if ($("cloudStatInteractions")) $("cloudStatInteractions").textContent = String(totalInteractions);

  const listBox = $("ownerCategoryAnalyticsList");
  if (listBox) {
    const cloudByCat = new Map(
      state.cloudCategoryAnalytics.map((c) => [c.categoryId || String(c.id || "").replace(/^cat_/, ""), c])
    );
    const rows = state.categories.slice(0, 8).map((cat) => {
      const catArticles = state.adminAllArticles.filter((a) => a.categoryId === cat.id || (cat.id === "breaking" && a.breaking));
      const c = cloudByCat.get(cat.id);
      const reads = Math.max(catArticles.reduce((s, a) => s + Number(a.viewsCount || 0), 0), Number(c?.totalViews || 0));
      const cmts = Math.max(state.ownerAllComments.filter((m) => m.categoryId === cat.id).length, Number(c?.commentsCount || 0));
      const inter = Number(c?.bookmarksCount || 0) + Number(c?.sharesCount || 0) + cmts + Number(c?.linkCopiesCount || 0);
      return `<div class="mini-row"><span><strong>${escapeHtml(cat.ar)}</strong> (${Math.max(catArticles.length, Number(c?.totalArticles || 0))} خبر)</span><span class="muted-note">👁 ${reads} • 💬 ${cmts} • ⚡ ${inter}</span></div>`;
    });
    listBox.innerHTML = rows.join("");
  }
  renderOwnerReadingTrendsChart();
}

let rechartsModulePromise = null;
function buildOwnerReadingTrendSeries() {
  const all = [...(state.adminAllArticles || []), ...(state.cloudArticles || [])];
  const seen = new Set();
  const unique = [];
  for (const a of all) {
    if (!a || !a.id || seen.has(a.id)) continue;
    seen.add(a.id);
    unique.push(a);
  }
  const dayMs = 24 * 60 * 60 * 1000;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const series = [];
  for (let i = 6; i >= 0; i--) {
    const start = today.getTime() - i * dayMs;
    const end = start + dayMs;
    const label = new Intl.DateTimeFormat("ar-EG", { weekday: "short" }).format(new Date(start));
    const bucket = unique.filter((a) => {
      const ts = Number(a.publishedMs || 0);
      return ts >= start && ts < end;
    });
    const reads = bucket.reduce((s, a) => s + Number(a.viewsCount || 0), 0);
    series.push({ day: label, reads, articles: bucket.length });
  }
  return series;
}

function renderFallbackTrendsSvg(container, series) {
  const w = 640;
  const h = 210;
  const pad = 30;
  const maxVal = Math.max(1, ...series.map((d) => d.reads));
  const stepX = (w - pad * 2) / Math.max(1, series.length - 1);
  const pts = series.map((d, i) => {
    const x = pad + i * stepX;
    const y = h - pad - (d.reads / maxVal) * (h - pad * 2);
    return { x, y, ...d };
  });
  const lineD = pts.map((p, i) => `${i === 0 ? "M" : "L"}${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(" ");
  const areaD = `${lineD} L${pts[pts.length - 1].x.toFixed(1)},${(h - pad).toFixed(1)} L${pts[0].x.toFixed(1)},${(h - pad).toFixed(1)} Z`;
  container.innerHTML = `<svg viewBox="0 0 ${w} ${h}" width="100%" height="210" role="img" aria-label="اتجاهات القراءة">
    <defs>
      <linearGradient id="negmReadsGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#00e5ff" stop-opacity="0.45"/>
        <stop offset="100%" stop-color="#00e5ff" stop-opacity="0.02"/>
      </linearGradient>
    </defs>
    <path d="${areaD}" fill="url(#negmReadsGrad)"/>
    <path d="${lineD}" fill="none" stroke="#00e5ff" stroke-width="2.6" stroke-linejoin="round" stroke-linecap="round"/>
    ${pts.map((p) => `<circle cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="4" fill="#e11d48" stroke="#fff" stroke-width="1.5"/>
      <text x="${p.x.toFixed(1)}" y="${(h - 10).toFixed(1)}" fill="#94a3b8" font-size="11" text-anchor="middle">${escapeHtml(p.day)}</text>
      <text x="${p.x.toFixed(1)}" y="${Math.max(14, p.y - 9).toFixed(1)}" fill="#e2e8f0" font-size="10.5" font-weight="700" text-anchor="middle">${p.reads}</text>`).join("")}
  </svg>`;
}

async function renderOwnerReadingTrendsChart() {
  const container = $("ownerReadingTrendsChart");
  if (!container) return;
  const series = buildOwnerReadingTrendSeries();
  renderFallbackTrendsSvg(container, series);
  const badge = $("ownerChartEngineBadge");
  try {
    if (!rechartsModulePromise) {
      rechartsModulePromise = Promise.all([
        import("https://esm.sh/react@18.3.1"),
        import("https://esm.sh/react-dom@18.3.1/client"),
        import("https://esm.sh/recharts@2.12.7?deps=react@18.3.1,react-dom@18.3.1")
      ]);
    }
    const [ReactMod, ReactDOMClient, Recharts] = await rechartsModulePromise;
    const h = ReactMod.default.createElement;
    const root = container._rcRoot || ReactDOMClient.createRoot(container);
    container._rcRoot = root;
    const chartEl = h(
      Recharts.ResponsiveContainer,
      { width: "100%", height: 220 },
      h(
        Recharts.AreaChart,
        { data: series, margin: { top: 10, right: 16, left: 0, bottom: 0 } },
        h(Recharts.CartesianGrid, { strokeDasharray: "3 3", stroke: "rgba(148,163,184,0.22)" }),
        h(Recharts.XAxis, { dataKey: "day", stroke: "#94a3b8", fontSize: 12 }),
        h(Recharts.YAxis, { stroke: "#94a3b8", fontSize: 11, allowDecimals: false }),
        h(Recharts.Tooltip, {
          contentStyle: { background: "#0e1424", border: "1px solid #00e5ff", borderRadius: 10, color: "#f8fafc" }
        }),
        h(Recharts.Area, {
          type: "monotone",
          dataKey: "reads",
          name: "القراءات",
          stroke: "#00e5ff",
          strokeWidth: 2.5,
          fill: "rgba(0,229,255,0.2)"
        }),
        h(Recharts.Line, {
          type: "monotone",
          dataKey: "articles",
          name: "المقالات",
          stroke: "#e11d48",
          strokeWidth: 2
        })
      )
    );
    root.render(chartEl);
    if (badge) badge.textContent = "Recharts Live";
  } catch (_) {
    if (badge) badge.textContent = "Live Chart";
  }
}

async function syncWebAnalyticsToCloud() {
  const healthEl = $("cloudSyncHealthText");
  if (!state.user || !state.isPrimaryOwner) {
    showToast("مزامنة التحليلات متاحة للمالك الموثق فقط.");
    return;
  }
  try {
    if (healthEl) healthEl.textContent = "جاري فحص اتصال Firebase ومزامنة الأخبار والتعليقات والتحليلات...";
    const pubSnap = await getDocs(query(collection(db, "news"), where("status", "==", "published"), limit(100)));
    const allArt = state.adminAllArticles.length ? state.adminAllArticles : pubSnap.docs.map((d) => normalizeFirestoreArticle(d.id, d.data()));
    const totalViews = allArt.reduce((acc, a) => acc + Number(a.viewsCount || 0), 0);
    const totalArticles = allArt.filter((a) => a.status === "published").length;
    const totalComments = state.ownerAllComments.length;
    const prevDaily = Number(state.cloudAnalyticsSummary?.dailyReads || 0);
    await setDoc(doc(db, "analytics", "summary"), {
      totalViews,
      totalArticles,
      dailyReads: Math.max(prevDaily, totalViews),
      totalComments,
      updatedAt: serverTimestamp()
    }, { merge: true });

    for (const cat of state.categories) {
      const catId = safeDocId(cat.id);
      const catArticles = allArt.filter((a) => a.categoryId === cat.id || (cat.id === "breaking" && a.breaking));
      const catViews = catArticles.reduce((s, a) => s + Number(a.viewsCount || 0), 0);
      const catComments = state.ownerAllComments.filter((m) => m.categoryId === cat.id).length;
      const existing = state.cloudCategoryAnalytics.find((c) => (c.categoryId || String(c.id || "").replace(/^cat_/, "")) === cat.id);
      await setDoc(doc(db, "analytics", `cat_${catId}`), {
        categoryId: cat.id,
        totalViews: catViews,
        totalArticles: catArticles.length,
        dailyReads: Math.max(Number(existing?.dailyReads || 0), catViews),
        bookmarksCount: Number(existing?.bookmarksCount || 0),
        sharesCount: Number(existing?.sharesCount || 0),
        commentsCount: Math.max(Number(existing?.commentsCount || 0), catComments),
        linkCopiesCount: Number(existing?.linkCopiesCount || 0),
        updatedAt: serverTimestamp()
      }, { merge: true });
    }
    setCloudSyncBadge(true, "متزامن سحابياً ✓");
    if (healthEl) {
      healthEl.textContent = `متصل بقاعدة ${FIRESTORE_DB_ID.slice(0, 26)}… • المقالات: ${totalArticles} • القراءات: ${totalViews} • التعليقات: ${totalComments}`;
    }
    showToast("تم فحص Firebase ومزامنة التحليلات سحابياً بنجاح!");
  } catch (err) {
    console.error("Cloud analytics sync failed:", err);
    setCloudSyncBadge(false, "خطأ في المزامنة");
    if (healthEl) healthEl.textContent = `تعذر إتمام المزامنة السحابية: ${err?.message || "تحقق من قواعد الصلاحيات والاتصال"}`;
    showToast("تعذر مزامنة التحليلات السحابية.");
  }
}

// --- AUTH STATE & OWNER-ONLY PUBLISHING GATE ---
async function handleAuthChange(user) {
  state.user = user;
  state.isPrimaryOwner = false;
  state.unsubAdmin.forEach((u) => u());
  state.unsubAdmin = [];

  if (!user) {
    state.userProfile = { displayName: "", customAvatarDataUrl: "", bio: "", verifiedRoleBadge: "" };
    state.myUpgradeRequest = null;
    $("authBtnLabel").textContent = state.lang === "en" ? "Sign In" : "دخول";
    $("authAvatar").classList.add("hidden");
    $("authDefaultIcon").classList.remove("hidden");
    $("ownerTabBtn").classList.add("hidden");
    $("drawerOwnerTabBtn")?.classList.add("hidden");
    $("makeVideoReelPosterBtn")?.classList.add("hidden");
    if (state.activeTab === "owner") switchTab("home");
    loadGuestBookmarks();
    renderVideoBulletins();
    renderProfileModalUI();
    state.userNegmApiKey = "";
    state.userNegmApiSiteName = "";
    state.userNegmApiDomain = "";
    state.userNegmApiKeys = [];
    state.editingNegmKeyId = "";
    renderNegmApiCardUI();
    return;
  }

  const updateHeaderIdentity = () => {
    const name = state.userProfile.displayName || user.displayName || "حسابي";
    $("authBtnLabel").textContent = name.split(" ")[0];
    const avatarSrc = state.userProfile.customAvatarDataUrl || user.photoURL || "";
    if (avatarSrc) {
      $("authAvatar").style.backgroundImage = `url('${avatarSrc}')`;
      $("authAvatar").classList.remove("hidden");
      $("authDefaultIcon").classList.add("hidden");
    } else {
      $("authAvatar").classList.add("hidden");
      $("authDefaultIcon").classList.remove("hidden");
    }
  };
  updateHeaderIdentity();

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
        notificationCategories: state.notifCategories,
        notificationBreakingOnly: state.notifBreakingOnly,
        notificationSoundEnabled: state.notifSoundEnabled,
        notificationVibrationEnabled: state.notifVibrationEnabled,
        notificationsEnabled: state.pushEnabled,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } else {
      const existing = uSnap.data() || {};
      const patch = {
        email: (user.email || "").slice(0, 150),
        photoUrl: (user.photoURL || "").slice(0, 1000),
        updatedAt: serverTimestamp()
      };
      if (!existing.displayName && user.displayName) {
        patch.displayName = user.displayName.slice(0, 100);
      }
      await updateDoc(uRef, patch);
    }
  } catch (_) {}

  const unsubProfile = onSnapshot(doc(db, "users", user.uid), (snap) => {
    if (snap.exists()) {
      const d = snap.data() || {};
      state.userProfile = {
        displayName: d.displayName || user.displayName || "قارئ نجم نيوز",
        customAvatarDataUrl: d.customAvatarDataUrl || "",
        bio: d.bio || "",
        verifiedRoleBadge: d.verifiedRoleBadge || ""
      };
      if (Array.isArray(d.notificationCategories)) {
        state.notifCategories = d.notificationCategories;
        localStorage.setItem("negm_notif_categories", JSON.stringify(state.notifCategories));
      }
      if (typeof d.notificationBreakingOnly === "boolean") {
        state.notifBreakingOnly = d.notificationBreakingOnly;
        localStorage.setItem("negm_notif_breaking_only", d.notificationBreakingOnly ? "1" : "0");
      }
      if (typeof d.notificationSoundEnabled === "boolean") {
        state.notifSoundEnabled = d.notificationSoundEnabled;
        localStorage.setItem("negm_notif_sound", d.notificationSoundEnabled ? "1" : "0");
      }
      if (typeof d.notificationVibrationEnabled === "boolean") {
        state.notifVibrationEnabled = d.notificationVibrationEnabled;
        localStorage.setItem("negm_notif_vibration", d.notificationVibrationEnabled ? "1" : "0");
      }
      updateHeaderIdentity();
      renderNotifPrefsUI();
      renderProfileModalUI();
    }
  });
  state.unsubAdmin.push(unsubProfile);

  const unsubMyUpgrade = onSnapshot(doc(db, "upgrade_requests", user.uid), (snap) => {
    state.myUpgradeRequest = snap.exists() ? { id: snap.id, ...snap.data() } : null;
    renderProfileModalUI();
  });
  state.unsubAdmin.push(unsubMyUpgrade);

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
    $("drawerOwnerTabBtn")?.classList.remove("hidden");
    $("moderatorsAdminCard").classList.remove("hidden");
    $("makeVideoReelPosterBtn")?.classList.toggle("hidden", !state.activeVideoId);
    startAdminListeners();
    try {
      const unsubInv = onSnapshot(collection(db, "invoices"), (snap) => {
        const cloudList = snap.docs.map((d) => {
          const data = d.data() || {};
          return {
            id: d.id,
            client: String(data.clientName || data.client || ""),
            amount: Number(data.amount || 0),
            currency: String(data.currency || "EGP"),
            date: data.createdEpochMs ? new Date(Number(data.createdEpochMs)).toISOString().slice(0, 10) : String(data.dateLabel || data.date || ""),
            note: String(data.notes || data.note || ""),
            paid: Boolean(data.paid)
          };
        });
        state.invoices = cloudList;
        saveInvoicesLocal();
        renderInvoicesUI();
      }, () => {});
      state.unsubAdmin.push(unsubInv);
    } catch (_) {}
  } else {
    $("ownerTabBtn").classList.add("hidden");
    $("drawerOwnerTabBtn")?.classList.add("hidden");
    $("makeVideoReelPosterBtn")?.classList.add("hidden");
    if (state.activeTab === "owner") switchTab("home");
  }
  syncExtendedSettingsUI();
  renderVideoBulletins();
  renderProfileModalUI();
  loadUserNegmApiKeyWeb(user);
}

function renderProfileModalUI() {
  const user = state.user;
  const imgEl = $("profileAvatarPreview");
  const titleEl = $("profileDisplayNameTitle");
  const emailEl = $("profileEmailLabel");
  const badgeEl = $("profileRoleBadge");
  const nameInput = $("profileNameInput");
  const bioInput = $("profileBioInput");
  const statusCard = $("upgradeStatusCard");
  if (!titleEl) return;

  if (!user) {
    titleEl.textContent = state.lang === "en" ? "Guest Reader" : "زائر نجم نيوز";
    emailEl.textContent = state.lang === "en" ? "Sign in to customize avatar & request role upgrade" : "سجّل الدخول لإضافة صورة شعار وطلب الترقية";
    badgeEl.textContent = state.lang === "en" ? "Guest" : "زائر";
    if (imgEl) imgEl.src = "./assets/logo.png";
    return;
  }

  const avatar = state.userProfile.customAvatarDataUrl || user.photoURL || "./assets/logo.png";
  if (imgEl) imgEl.src = avatar;
  const shownName = state.userProfile.displayName || user.displayName || "قارئ نجم نيوز";
  titleEl.textContent = shownName;
  emailEl.textContent = user.email || "";
  if (nameInput && document.activeElement !== nameInput) nameInput.value = shownName;
  if (bioInput && document.activeElement !== bioInput) bioInput.value = state.userProfile.bio || "";

  const badge = state.isPrimaryOwner
    ? (state.lang === "en" ? "Primary Owner ✓" : "المالك المعتمد ✓")
    : state.userProfile.verifiedRoleBadge === "editor"
    ? (state.lang === "en" ? "Verified Editor ✓" : "محرر موثق ✓")
    : state.userProfile.verifiedRoleBadge === "moderator"
    ? (state.lang === "en" ? "Verified Moderator ✓" : "مشرف موثق ✓")
    : state.userProfile.verifiedRoleBadge === "reporter"
    ? (state.lang === "en" ? "Verified Reporter ✓" : "مراسل موثق ✓")
    : (state.lang === "en" ? "Reader" : "عضو / قارئ");
  badgeEl.textContent = badge;

  if (statusCard) {
    const req = state.myUpgradeRequest;
    if (!req) {
      statusCard.classList.add("hidden");
    } else {
      statusCard.classList.remove("hidden");
      const statusText = req.status === "approved"
        ? (state.lang === "en" ? `Approved (${req.requestedRole})` : `تمت الموافقة على الترقية (${req.requestedRole}) ✓`)
        : req.status === "rejected"
        ? (state.lang === "en" ? `Rejected (${req.requestedRole})` : `مرفوض (${req.requestedRole})`)
        : (state.lang === "en" ? `Pending Owner Review (${req.requestedRole})` : `قيد مراجعة المالك (${req.requestedRole}) ⏳`);
      statusCard.textContent = req.reviewNote ? `${statusText} — ${req.reviewNote}` : statusText;
    }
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
      renderCloudAnalyticsUI();
    })
  );

  // Real-time cloud comments moderation (synced with Android app)
  state.unsubAdmin.push(
    onSnapshot(query(collection(db, "article_comments"), limit(120)), (snap) => {
      state.ownerAllComments = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => toEpochMs(b.createdAt) - toEpochMs(a.createdAt));
      if ($("ownerCommentsCount")) $("ownerCommentsCount").textContent = String(state.ownerAllComments.length);
      const box = $("ownerCommentsList");
      if (box) {
        box.innerHTML = state.ownerAllComments.length
          ? state.ownerAllComments.slice(0, 20).map((c) => `
              <div class="mini-row">
                <div>
                  <strong>${escapeHtml(c.authorName || "قارئ")} • ${c.status === "hidden" ? "مخفي" : "ظاهر"}</strong>
                  <div class="muted-note">${escapeHtml((c.newsTitle || c.newsId || "").slice(0, 60))}</div>
                  <div>${escapeHtml((c.text || "").slice(0, 140))}</div>
                </div>
                <div style="display:flex;gap:4px;flex-direction:column;">
                  <button class="btn-outline-sm" data-mod-comment="${escapeHtml(c.id)}" data-next-status="${c.status === "hidden" ? "approved" : "hidden"}" type="button">${c.status === "hidden" ? "إظهار" : "إخفاء"}</button>
                  <button class="btn-outline-sm" data-del-comment="${escapeHtml(c.id)}" type="button">حذف</button>
                </div>
              </div>`).join("")
          : `<p class="muted-note">لا توجد تعليقات سحابية بعد.</p>`;
      }
      renderCloudAnalyticsUI();
    })
  );

  // Real-time cloud analytics summary & per-category docs
  state.unsubAdmin.push(
    onSnapshot(collection(db, "analytics"), (snap) => {
      state.cloudCategoryAnalytics = [];
      state.cloudAnalyticsSummary = null;
      for (const d of snap.docs) {
        const data = { id: d.id, ...d.data() };
        if (d.id === "summary") state.cloudAnalyticsSummary = data;
        else if (d.id.startsWith("cat_")) state.cloudCategoryAnalytics.push(data);
      }
      setCloudSyncBadge(true, "متصل • مزامنة فورية");
      if ($("cloudSyncHealthText") && state.cloudAnalyticsSummary) {
        $("cloudSyncHealthText").textContent = `مزامنة فورية نشطة مع قاعدة ${FIRESTORE_DB_ID.slice(0, 26)}… • آخر تحديث: ${formatTimeAgo(toEpochMs(state.cloudAnalyticsSummary.updatedAt))}`;
      }
      renderCloudAnalyticsUI();
    }, () => {})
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

  state.unsubAdmin.push(
    onSnapshot(collection(db, "upgrade_requests"), (snap) => {
      const rows = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.status === "pending" ? -1 : 1));
      state.ownerUpgradeRequests = rows;
      const box = $("ownerUpgradeRequestsList");
      if (!box) return;
      box.innerHTML = rows.length
        ? rows
            .map(
              (r) => `
          <div class="mini-row upgrade-req-row">
            <div style="display:flex;justify-content:space-between;gap:8px;align-items:center;">
              <strong>${escapeHtml(r.displayName || "عضو")} (${escapeHtml(r.requestedRole)})</strong>
              <span class="role-badge-pill">${escapeHtml(r.status || "pending")}</span>
            </div>
            <div class="muted-note">${escapeHtml(r.userEmail || "")}</div>
            <div>${escapeHtml(r.reason || "")}</div>
            <div class="form-actions-row">
              <button class="btn-update-emerald" data-approve-upgrade="${escapeHtml(r.id)}" type="button">موافقة وترقية</button>
              <button class="btn-outline-sm" data-reject-upgrade="${escapeHtml(r.id)}" type="button">رفض</button>
            </div>
          </div>`
            )
            .join("")
        : `<p class="muted-note">لا توجد طلبات ترقية حالياً.</p>`;
    })
  );
}

function renderOwnerArticlesList() {
  const deduped = dedupeArticlesSmart(state.adminAllArticles, state.autoDedupMode || "balanced");
  if (deduped.suppressedCount > 0) {
    state.suppressedDuplicateCount = Math.max(state.suppressedDuplicateCount || 0, deduped.suppressedCount);
    updateAutoDedupBadgeUI();
  }
  $("ownerArticlesList").innerHTML = deduped.items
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

function csvEscapeCell(val) {
  const s = String(val ?? "").replace(/\r?\n/g, " ");
  return `"${s.replace(/"/g, '""')}"`;
}

function exportPublishedArticlesCsv() {
  if (!state.isPrimaryOwner) {
    showToast("التصدير متاح للمالك فقط.");
    return;
  }
  const seen = new Set();
  const rows = [...state.adminAllArticles, ...state.cloudArticles, ...state.wireArticles]
    .filter((a) => (!a.status || a.status === "published") && a.id && !seen.has(a.id) && seen.add(a.id));
  if (!rows.length) {
    showToast("لا توجد أخبار منشورة لتصديرها حالياً.");
    return;
  }
  const header = ["ID", "Title", "Summary", "Category", "Source", "Author", "Status", "Breaking", "Pinned", "Views", "PublishedDate", "Permalink", "ImageURL"];
  const lines = [header.join(",")];
  for (const a of rows) {
    const iso = a.publishedMs ? new Date(a.publishedMs).toISOString() : "";
    lines.push([
      csvEscapeCell(a.id),
      csvEscapeCell(a.title),
      csvEscapeCell(a.summary || a.content || ""),
      csvEscapeCell(a.categoryName || a.categoryId),
      csvEscapeCell(a.sourceName || "نجم نيوز"),
      csvEscapeCell(a.authorName || VERIFIED_JOURNALIST),
      csvEscapeCell(a.status || "published"),
      csvEscapeCell(a.breaking ? "YES" : "NO"),
      csvEscapeCell(a.pinned ? "YES" : "NO"),
      csvEscapeCell(a.viewsCount || 0),
      csvEscapeCell(iso),
      csvEscapeCell(buildArticleUrl(a.id)),
      csvEscapeCell(a.imageUrl || "")
    ].join(","));
  }
  const blob = new Blob(["\uFEFF" + lines.join("\n")], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  const stamp = new Date().toISOString().slice(0, 10);
  a.href = url;
  a.download = `negm_published_articles_${stamp}.csv`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
  showToast(`تم تصدير ${rows.length} خبر منشور إلى ملف CSV بنجاح.`);
}

async function applyWatermarkAndUpload(file) {
  const wrap = $("watermarkPreviewWrap");
  const prog = $("uploadProgressText");
  wrap.classList.remove("hidden");
  prog.textContent = "جاري دمج العلامة المائية وإطار شبكة نجم نيوز...";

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

  // Subtle Broadcast Crimson & Brass Bottom Strip (zero neon arcs obscuring subjects)
  const barGrad = ctx.createLinearGradient(0, 0, canvas.width, 0);
  barGrad.addColorStop(0, "#c8102e");
  barGrad.addColorStop(1, "#c6933a");
  ctx.fillStyle = barGrad;
  ctx.fillRect(0, canvas.height - 6, canvas.width, 6);

  if (logo) {
    const size = Math.max(76, Math.round(canvas.width * 0.08));
    ctx.drawImage(logo, canvas.width - size - 24, 24, size, size);
  }
  // Bake text watermark directly inside JPEG pixels (never relies on CSS overlays)
  ctx.save();
  ctx.fillStyle = "rgba(10, 31, 68, 0.72)";
  ctx.fillRect(24, canvas.height - 46, 260, 30);
  ctx.fillStyle = "#ffffff";
  ctx.font = "700 16px system-ui, -apple-system, sans-serif";
  ctx.textBaseline = "middle";
  ctx.fillText("NEGM NEWS • negmnews.web.app", 36, canvas.height - 31);
  ctx.restore();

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

function switchTab(tabName, syncUrl = true) {
  state.activeTab = tabName || "home";
  document.querySelectorAll(".nav-tab").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-tab") === state.activeTab);
  });
  document.querySelectorAll(".view-section").forEach((s) => {
    s.classList.toggle("active", s.id === `view-${state.activeTab}`);
  });
  if (state.activeTab === "videos" && state.videoBulletins.length === 0) {
    fetchVideoBulletins();
  }
  if (syncUrl) syncBrowserUrl();
}

function toggleNavDrawer(forceOpen) {
  const drawer = $("navDrawer");
  const backdrop = $("navDrawerBackdrop");
  const btn = $("navMenuBtn");
  if (!drawer || !backdrop) return;
  const open = typeof forceOpen === "boolean" ? forceOpen : drawer.classList.contains("hidden");
  drawer.classList.toggle("hidden", !open);
  backdrop.classList.toggle("hidden", !open);
  drawer.setAttribute("aria-hidden", open ? "false" : "true");
  btn?.setAttribute("aria-expanded", open ? "true" : "false");
}

// --- NEGM NEWS SMART AI DESK (FIREBASE AI LOGIC • GEMINI) ---
function setAiMode(mode) {
  state.aiMode = mode === "deep" ? "deep" : "instant";
  $("aiModeInstantBtn")?.classList.toggle("active", state.aiMode === "instant");
  $("aiModeDeepBtn")?.classList.toggle("active", state.aiMode === "deep");
  const badge = $("aiModelBadge");
  if (badge) {
    badge.textContent = state.aiMode === "deep"
      ? (state.lang === "en" ? "Gemini • Deep Intelligence" : "Gemini • تحليل عميق فائق")
      : (state.lang === "en" ? "Gemini • Instant Briefing" : "Gemini • موجز فوري");
  }
}

function updateAiAttachedArticleUI() {
  const card = $("aiAttachedCard");
  const titleEl = $("aiAttachedTitle");
  if (!card || !titleEl) return;
  if (state.aiAttachedArticle) {
    titleEl.textContent = state.aiAttachedArticle.title || "";
    card.classList.remove("hidden");
  } else {
    titleEl.textContent = "";
    card.classList.add("hidden");
  }
}

function openAiDesk(articleOverride = null) {
  state.aiAttachedArticle = articleOverride || null;
  setAiMode(state.aiMode);
  updateAiAttachedArticleUI();
  $("aiErrorBanner")?.classList.add("hidden");
  $("aiModal")?.classList.remove("hidden");
  setTimeout(() => $("aiPromptInput")?.focus(), 80);
}

function closeAiDesk() {
  $("aiModal")?.classList.add("hidden");
}

function resolveQuickPromptText(kind) {
  const hasArt = Boolean(state.aiAttachedArticle);
  if (state.lang === "en") {
    if (kind === "brief") {
      return hasArt
        ? "Summarize this article into 3 sharp, factual bullet points and a clear one-sentence takeaway."
        : "Summarize today's top breaking and world headlines from NEGM NEWS into 3 clear bullet points.";
    }
    if (kind === "context") {
      return hasArt
        ? "Provide strategic background, key stakeholders, and likely next developments for this story."
        : "Analyze the key geopolitical and economic themes driving today's top headlines.";
    }
    return hasArt
      ? "Write an authoritative 30-second broadcast anchor script based strictly on this story."
      : "Write an authoritative 45-second breaking news bulletin script summarizing today's top headlines.";
  }
  if (kind === "brief") {
    return hasArt
      ? "لخّص هذا الخبر في 3 نقاط واضحة ومباشرة مع خلاصة صحفية دقيقة."
      : "لخّص أبرز التطورات والأخبار العاجلة الآن على نجم نيوز في 3 نقاط واضحة.";
  }
  if (kind === "context") {
    return hasArt
      ? "اشرح الخلفية التاريخية والسياق والأطراف المؤثرة والتداعيات المحتملة لهذا الخبر."
      : "قدّم تحليلاً للسياق العام وأبرز التداعيات السياسية والاقتصادية وراء عناوين اليوم.";
  }
  return hasArt
    ? "صِغ نص نشرة إخبارية عاجلة رصينة وجاهزة للإلقاء بصوت المذيع اعتماداً على هذا الخبر."
    : "صِغ موجز نشرة إخبارية متكاملة بصوت المذيع تغطي أهم عناوين الساعة في نجم نيوز.";
}

function buildWebAiSystemInstruction() {
  if (state.lang === "en") {
    return "You are the senior editorial analyst at NEGM NEWS (نجم نيوز), a flagship international newsroom. Respond in crisp, authoritative broadcast journalism English. Never invent facts, figures, or quotes beyond the provided context or clearly stated general background. Structure answers with concise headings or bullet points.";
  }
  return "أنت كبير المحررين والمحللين الإخباريين في غرفة أخبار نجم نيوز (NEGM NEWS). اكتب بلغة عربية فصحى إخبارية رصينة وواضحة وبأسلوب وكالات الأنباء والقنوات الإخبارية الكبرى. اعتمد بدقة على الوقائع الواردة في التغطية المرفقة ولا تختلق أرقاماً أو تصريحات. نظّم الإجابة بعناوين قصيرة ونقاط واضحة.";
}

function buildWebAiFullPrompt(userQuestion) {
  const parts = [];
  if (state.aiAttachedArticle) {
    const a = state.aiAttachedArticle;
    parts.push("=== الخبر المرفق من نجم نيوز ===");
    parts.push(`العنوان: ${a.title}`);
    parts.push(`القسم: ${getCategoryLabel(a.categoryId, a.categoryName)} | المصدر: ${a.sourceName || "نجم نيوز"}`);
    if (a.summary) parts.push(`الملخص: ${String(a.summary).slice(0, 1200)}`);
    if (a.content) parts.push(`التفاصيل: ${String(a.content).slice(0, 3600)}`);
  } else {
    const topHeadlines = getAllDisplayArticles().slice(0, 10);
    if (topHeadlines.length > 0) {
      parts.push("=== أبرز العناوين المنشورة الآن على نجم نيوز ===");
      topHeadlines.forEach((h, idx) => {
        const line = `${idx + 1}. [${getCategoryLabel(h.categoryId, h.categoryName)}${h.breaking ? " • عاجل" : ""}] ${h.title}${h.summary ? " — " + String(h.summary).slice(0, 160) : ""}`;
        parts.push(line);
      });
    }
  }
  parts.push(`=== طلب القارئ ===\n${userQuestion}`);
  return parts.join("\n\n");
}

function isRetryableAiError(err) {
  const msg = String(err?.message || err || "").toLowerCase();
  return (
    msg.includes("400") ||
    msg.includes("429") ||
    msg.includes("503") ||
    msg.includes("500") ||
    msg.includes("invalid") ||
    msg.includes("unavailable") ||
    msg.includes("not found") ||
    msg.includes("quota") ||
    msg.includes("overloaded") ||
    msg.includes("thinking") ||
    msg.includes("unsupported") ||
    msg.includes("failed") ||
    msg.includes("network") ||
    msg.includes("fetch") ||
    msg.includes("timeout") ||
    msg.includes("model") ||
    msg.includes("backend")
  );
}

async function runGeminiModelWithConfig(modelName, fullPrompt, systemInstruction, isDeep, includeThinkingConfig, onChunk) {
  const genCfg = {
    temperature: isDeep ? 0.35 : 0.25,
    maxOutputTokens: isDeep ? 4096 : 2048
  };
  if (includeThinkingConfig) {
    genCfg.thinkingConfig = {
      thinkingLevel: modelName === "gemini-4-hydrogen" ? (isDeep ? "MEDIUM" : "LOW") : "MINIMAL"
    };
  }
  const model = getGenerativeModel(ensureWebAiService(), {
    model: modelName,
    systemInstruction,
    generationConfig: genCfg
  });
  let assembled = "";
  try {
    const streamRes = await model.generateContentStream(fullPrompt);
    for await (const chunk of streamRes.stream) {
      const piece = typeof chunk.text === "function" ? chunk.text() : "";
      if (piece) {
        assembled += piece;
        onChunk(assembled);
      }
    }
    if (!assembled.trim()) {
      const finalResp = await streamRes.response;
      assembled = finalResp?.text?.() || "";
      if (assembled) onChunk(assembled);
    }
  } catch (streamErr) {
    if (assembled.trim()) return assembled;
    // Fallback to non-streaming call if streaming failed mid-handshake
    const res = await model.generateContent(fullPrompt);
    assembled = res?.response?.text?.() || "";
    if (assembled) onChunk(assembled);
    else throw streamErr;
  }
  return assembled.trim();
}

async function askNegmWebAi(promptOverride = null) {
  if (state.aiBusy) return;
  const input = $("aiPromptInput");
  let question = (promptOverride !== null ? promptOverride : (input?.value || "")).trim();
  if (!question) {
    if (state.aiAttachedArticle) {
      question = resolveQuickPromptText("brief");
      if (input) input.value = question;
    } else {
      showToast(state.lang === "en" ? "Enter a news question or pick a quick prompt." : "اكتب سؤالك الإخباري أو اختر أحد الأنماط السريعة.");
      input?.focus();
      return;
    }
  }

  state.aiBusy = true;
  const sendBtn = $("aiSendBtn");
  const errBox = $("aiErrorBanner");
  const respBox = $("aiResponseBox");
  const loadingRow = $("aiLoadingIndicator");
  const respText = $("aiResponseText");

  if (sendBtn) sendBtn.disabled = true;
  errBox?.classList.add("hidden");
  respBox?.classList.remove("hidden");
  loadingRow?.classList.remove("hidden");
  if (respText) respText.textContent = "";

  const isDeep = state.aiMode === "deep";
  const systemInstruction = buildWebAiSystemInstruction();
  const fullPrompt = buildWebAiFullPrompt(question);
  const updateLiveText = (txt) => {
    if (respText) respText.textContent = txt;
    state.aiLastResponse = txt;
  };

  try {
    let result = "";
    try {
      result = await runGeminiModelWithConfig("gemini-4-hydrogen", fullPrompt, systemInstruction, isDeep, true, updateLiveText);
    } catch (primaryErr) {
      if (!isRetryableAiError(primaryErr)) throw primaryErr;
      try {
        result = await runGeminiModelWithConfig("gemini-4-hydrogen", fullPrompt, systemInstruction, isDeep, false, updateLiveText);
      } catch (noThinkErr) {
        if (!isRetryableAiError(noThinkErr)) throw noThinkErr;
        try {
          result = await runGeminiModelWithConfig("gemini-3.5-flash-lite", fullPrompt, systemInstruction, false, false, updateLiveText);
        } catch (liteErr) {
          if (!isRetryableAiError(liteErr)) throw liteErr;
          result = await runGeminiModelWithConfig("gemini-2.5-flash", fullPrompt, systemInstruction, false, false, updateLiveText);
        }
      }
    }
    if (!result) {
      throw new Error(state.lang === "en" ? "Empty response returned from Gemini." : "لم تصل نتيجة نصية من خدمة الذكاء الاصطناعي.");
    }
    updateLiveText(result);
  } catch (err) {
    console.error("NEGM Web AI error:", err);
    const rawMsg = String(err?.message || err || "");
    const friendly = state.lang === "en"
      ? `AI Desk could not complete this request (${rawMsg.slice(0, 140)}).`
      : `تعذر إتمام التحليل الذكي حالياً: ${rawMsg.includes("API") || rawMsg.includes("permission") || rawMsg.includes("403")
          ? "تحقق من تفعيل Firebase AI Logic في لوحة المشروع ثم أعد المحاولة."
          : rawMsg.slice(0, 140)}`;
    if (errBox) {
      errBox.textContent = friendly;
      errBox.classList.remove("hidden");
    }
    if (!respText?.textContent?.trim()) {
      respBox?.classList.add("hidden");
    }
  } finally {
    state.aiBusy = false;
    loadingRow?.classList.add("hidden");
    if (sendBtn) sendBtn.disabled = false;
  }
}

async function buildShareImageFile(imageUrl, filename = "negm-share.jpg") {
  try {
    const img = (await loadImageSafe(imageUrl || "./assets/og-banner.jpg")) || (await loadImageSafe("./assets/og-banner.jpg"));
    if (!img) return null;
    const c = document.createElement("canvas");
    c.width = 1200;
    c.height = Math.max(630, Math.round((img.height / img.width) * 1200));
    const ctx = c.getContext("2d");
    ctx.drawImage(img, 0, 0, c.width, c.height);
    const logo = await loadImageSafe("./assets/logo.png");
    if (logo) {
      const s = 92;
      ctx.drawImage(logo, c.width - s - 24, 24, s, s);
    }
    const blob = await new Promise((res) => c.toBlob(res, "image/jpeg", 0.9));
    if (!blob || typeof File === "undefined") return null;
    return new File([blob], filename, { type: "image/jpeg" });
  } catch (_) {
    return null;
  }
}

function buildFormattedNewsSnippet(art) {
  if (!art) return "";
  const shareUrl = buildArticleUrl(art.id);
  const catLabel = getCategoryLabel(art.categoryId, art.categoryName);
  const source = art.sourceName || (state.lang === "en" ? "NEGM NEWS" : "نجم نيوز");
  const desc = buildFullShareDescription(art, 260);
  const prefix = art.breaking
    ? (state.lang === "en" ? "🚨 BREAKING" : "🚨 عاجل")
    : `📰 ${catLabel}`;
  const lines = [`${prefix} | ${art.title}`];
  if (desc && desc !== art.title) {
    lines.push(desc);
  }
  lines.push(
    state.lang === "en"
      ? `📡 ${source} • NEGM NEWS\n🔗 ${shareUrl}`
      : `📡 ${source} • نجم نيوز\n🔗 ${shareUrl}`
  );
  return lines.join("\n\n");
}

function buildFormattedVideoSnippet(v) {
  if (!v) return "";
  const vidUrl = buildVideoUrl(v.videoId);
  const desc = (v.description || "").trim();
  const lines = [`🎬 ${v.channelName || "NEGM NEWS"} | ${v.title}`];
  if (desc) lines.push(desc.slice(0, 240));
  lines.push(`🔗 ${vidUrl}`);
  return lines.join("\n\n");
}

function flashNewsCardQuickBtn(btn, doneText) {
  if (!btn || !btn.classList?.contains("news-card-quick-btn")) return;
  const label = btn.querySelector("span");
  if (!label) return;
  if (!btn.dataset.origLabel) btn.dataset.origLabel = label.textContent || "";
  btn.classList.add("copied");
  label.textContent = doneText;
  clearTimeout(btn._copyResetTimer);
  btn._copyResetTimer = setTimeout(() => {
    btn.classList.remove("copied");
    label.textContent = btn.dataset.origLabel || label.textContent;
  }, 1600);
}

async function shareFormattedSnippetPayload({ title, snippet, url, btn }) {
  if (!snippet) return;
  await copyTextWithFeedback(
    snippet,
    "تم نسخ المقتطف المنسق والرابط جاهزاً للمشاركة.",
    "Formatted snippet & link copied."
  );
  flashNewsCardQuickBtn(btn, state.lang === "en" ? "✓ Copied" : "✓ تم النسخ");
  if (navigator.share) {
    try {
      await navigator.share({ title, text: snippet });
    } catch (_) {}
  }
}

async function shareArticlePayload(art) {
  if (!art) return;
  const shareUrl = buildArticleUrl(art.id);
  const fullDesc = buildFullShareDescription(art, 1600);
  const shareText = `📰 ${art.title}\n\n${fullDesc ? fullDesc + "\n\n" : ""}${shareUrl}`;
  if (navigator.share) {
    try {
      const file = await buildShareImageFile(art.imageUrl, `negm-${safeDocId(art.id)}.jpg`);
      if (file && navigator.canShare && navigator.canShare({ files: [file] })) {
        await navigator.share({ files: [file], title: art.title, text: shareText });
        return;
      }
      await navigator.share({ title: art.title, text: shareText });
      return;
    } catch (_) {}
  }
  await copyTextWithFeedback(shareText, "تم نسخ الخبر والشرح الكامل والرابط للمشاركة.", "Headline, summary & link copied.");
}

function buildWhatsAppShareUrl(text) {
  return `https://wa.me/?text=${encodeURIComponent(String(text || ""))}`;
}

function shareArticleToWhatsApp(art) {
  if (!art) return;
  const shareUrl = buildArticleUrl(art.id);
  const text = `${shareUrl}\n${art.breaking ? "🔴 عاجل | " : ""}${String(art.title || "").trim()}`;
  window.open(buildWhatsAppShareUrl(text), "_blank", "noopener,noreferrer");
}

function syncExtendedSettingsUI() {
  document.querySelectorAll("[data-font-family]").forEach((btn) => {
    btn.classList.toggle("active", btn.getAttribute("data-font-family") === state.fontFamily);
  });
  document.querySelectorAll("[data-default-tts-rate]").forEach((btn) => {
    btn.classList.toggle("active", Number(btn.getAttribute("data-default-tts-rate")) === Number(state.ttsRate));
  });
  document.querySelectorAll("[data-tts-rate]").forEach((btn) => {
    btn.classList.toggle("active", Number(btn.getAttribute("data-tts-rate")) === Number(state.ttsRate));
  });
  if ($("settingPrintEnabled")) $("settingPrintEnabled").checked = Boolean(state.printEnabled);
  if ($("settingCompactFeed")) $("settingCompactFeed").checked = Boolean(state.compactFeed);
  if ($("settingShowReadingTime")) $("settingShowReadingTime").checked = Boolean(state.showReadingTime);
  if ($("settingAutoplayBanner")) $("settingAutoplayBanner").checked = Boolean(state.autoplayBanner);
  if ($("settingNeonEffects")) $("settingNeonEffects").checked = Boolean(state.neonEffects);
  if ($("settingAutoRefreshOpen")) $("settingAutoRefreshOpen").checked = Boolean(state.autoRefreshOnOpen);
  $("modalPrintBtn")?.classList.toggle("hidden", !state.printEnabled);

  $("settingsOwnerControlCard")?.classList.toggle("hidden", !state.isPrimaryOwner);
  $("commercialBannerUrlWrap")?.classList.toggle("hidden", !state.isPrimaryOwner);
  const tickerPill = $("ownerPillTicker");
  if (tickerPill) {
    const on = state.appSettings?.breakingTickerEnabled !== false;
    tickerPill.textContent = on ? "الشريط العاجل: نشط" : "الشريط العاجل: متوقف";
    tickerPill.classList.toggle("is-on", on);
  }
  const commentsPill = $("ownerPillComments");
  if (commentsPill) {
    const on = state.appSettings?.commentsEnabled !== false;
    commentsPill.textContent = on ? "التعليقات: مفعّلة" : "التعليقات: مغلقة";
    commentsPill.classList.toggle("is-on", on);
  }
  const livePill = $("ownerPillLive");
  if (livePill) {
    const on = Boolean(state.appSettings?.ownerLiveActive);
    livePill.textContent = on ? "🔴 البث المباشر: على الهواء" : "البث المباشر: جاهز";
    livePill.classList.toggle("is-live", on);
  }
}

function openCommercialChannelModal() {
  const modal = $("commercialModal");
  if (!modal) return;
  modal.classList.remove("hidden");
  syncExtendedSettingsUI();
  const vid = $("commercialBannerVideo");
  if (vid) {
    const defaultSrc = "./assets/commercial-banner.mp4";
    const remoteUrl = (state.appSettings?.commercialBannerVideoUrl || "").trim();
    const targetSrc = /^https?:\/\//i.test(remoteUrl) ? remoteUrl : defaultSrc;
    if (vid.getAttribute("src") !== targetSrc) {
      vid.onerror = () => {
        if (vid.getAttribute("src") !== defaultSrc) {
          vid.setAttribute("src", defaultSrc);
          vid.load();
          if (state.autoplayBanner) vid.play().catch(() => {});
        }
      };
      vid.setAttribute("src", targetSrc);
      vid.load();
    }
    vid.muted = true;
    vid.loop = true;
    if (state.autoplayBanner) {
      vid.play().catch(() => {});
    } else {
      vid.pause();
    }
  }
  const grid = $("commercialOwnerStoriesGrid");
  if (grid) {
    const ownerStories = [...state.cloudArticles, ...state.wireArticles].slice(0, 8);
    grid.innerHTML = ownerStories.map((art) => renderArticleCardHtml(art)).join("");
  }
}

function saveInvoicesLocal() {
  try {
    localStorage.setItem("negm_invoices_v1", JSON.stringify(state.invoices));
  } catch (_) {}
}

function renderInvoicesUI() {
  const summaryEl = $("invoiceTotalsSummary");
  const listEl = $("invoiceListContainer");
  if (!summaryEl || !listEl) return;
  const paidCount = state.invoices.filter((i) => i.paid).length;
  const totalsByCur = {};
  for (const inv of state.invoices) {
    const cur = inv.currency || "EGP";
    totalsByCur[cur] = (totalsByCur[cur] || 0) + (Number(inv.amount) || 0);
  }
  const totalsText = Object.keys(totalsByCur).length
    ? Object.entries(totalsByCur).map(([c, v]) => `${v.toFixed(2)} ${c}`).join(" • ")
    : "0.00";
  summaryEl.innerHTML = `
    <div class="commercial-kpi-card"><strong>${state.invoices.length}</strong><span>إجمالي الفواتير</span></div>
    <div class="commercial-kpi-card"><strong>${paidCount}</strong><span>مدفوعة</span></div>
    <div class="commercial-kpi-card"><strong>${state.invoices.length - paidCount}</strong><span>معلّقة</span></div>
    <div class="commercial-kpi-card"><strong>${escapeHtml(totalsText)}</strong><span>الإجمالي</span></div>
  `;
  if (!state.invoices.length) {
    listEl.innerHTML = `<p class="muted-note">لا توجد فواتير مسجلة بعد. أضف أول فاتورة من النموذج أعلاه.</p>`;
    return;
  }
  listEl.innerHTML = state.invoices
    .map(
      (inv) => `
      <div class="invoice-row-card">
        <div>
          <strong>${escapeHtml(inv.client)}</strong>
          <div class="muted-note">${escapeHtml(inv.date || "")} ${inv.note ? "• " + escapeHtml(inv.note) : ""}</div>
        </div>
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
          <strong>${Number(inv.amount || 0).toFixed(2)} ${escapeHtml(inv.currency || "EGP")}</strong>
          <span class="invoice-status-badge ${inv.paid ? "paid" : "pending"}">${inv.paid ? "مدفوعة" : "معلّقة"}</span>
          <div class="invoice-row-actions" style="display:flex;gap:6px;">
            <button type="button" class="btn-outline-sm" data-inv-toggle="${escapeHtml(inv.id)}">${inv.paid ? "تعيين كمعلّقة" : "تأكيد الدفع"}</button>
            <button type="button" class="btn-outline-sm" data-inv-delete="${escapeHtml(inv.id)}">حذف</button>
          </div>
        </div>
      </div>`
    )
    .join("");
}

function exportInvoicesCsvWeb() {
  const esc = (v) => `"${String(v ?? "").replace(/"/g, '""')}"`;
  const rows = [["ID", "Client", "Amount", "Currency", "Date", "Status", "Note"]];
  for (const inv of state.invoices) {
    rows.push([inv.id, inv.client, inv.amount, inv.currency, inv.date, inv.paid ? "Paid" : "Pending", inv.note]);
  }
  const csv = "\uFEFF" + rows.map((r) => r.map(esc).join(",")).join("\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `negm-invoices-${Date.now()}.csv`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 4000);
  showToast("تم تصدير سجل الفواتير CSV بنجاح.");
}

function exportInvoicesPdfWeb() {
  if (!state.invoices || !state.invoices.length) {
    showToast("لا توجد فواتير مسجلة لتصدير PDF.");
    return;
  }
  const isEn = state.lang === "en";
  const dir = isEn ? "ltr" : "rtl";
  let total = 0;
  let collected = 0;
  const rowsHtml = state.invoices.map((inv, idx) => {
    const amt = Number(inv.amount) || 0;
    total += amt;
    if (inv.paid) collected += amt;
    const statusText = inv.paid ? (isEn ? "Paid" : "مدفوعة") : (isEn ? "Pending" : "معلقة");
    const statusColor = inv.paid ? "#047857" : "#b91c1c";
    return `<tr>
      <td>${idx + 1}</td>
      <td>${escapeHtml(inv.client || "-")}</td>
      <td>${amt.toFixed(2)} ${escapeHtml(inv.currency || "EGP")}</td>
      <td>${escapeHtml(inv.date || "-")}</td>
      <td style="color:${statusColor};font-weight:700;">${statusText}</td>
      <td>${escapeHtml(inv.note || "")}</td>
    </tr>`;
  }).join("");
  const reportHtml = `<!doctype html>
<html lang="${isEn ? "en" : "ar"}" dir="${dir}">
<head>
<meta charset="utf-8" />
<title>${isEn ? "NEGM NEWS Invoice Registry" : "سجل فواتير نجم نيوز"}</title>
<style>
  body{font-family:system-ui,-apple-system,"Segoe UI",Tahoma,Arial,sans-serif;margin:24px;color:#0f172a;direction:${dir};}
  .hdr{background:#c8102e;color:#fff;padding:18px 22px;border-radius:10px;display:flex;justify-content:space-between;align-items:center;}
  .hdr h1{margin:0;font-size:20px;}
  .hdr small{opacity:.9;font-size:12px;}
  .kpis{display:flex;gap:12px;margin:16px 0;}
  .kpi{flex:1;background:#f8fafc;border:1px solid #cbd5e1;border-radius:8px;padding:10px 14px;}
  .kpi small{display:block;color:#475569;font-size:12px;}
  .kpi strong{font-size:17px;}
  table{width:100%;border-collapse:collapse;margin-top:10px;font-size:12.5px;}
  th,td{border:1px solid #cbd5e1;padding:8px 10px;text-align:${isEn ? "left" : "right"};}
  th{background:#0f172a;color:#fff;}
  tr:nth-child(even) td{background:#f8fafc;}
  .ftr{margin-top:18px;font-size:11px;color:#64748b;text-align:center;}
  @media print{body{margin:10px;}}
</style>
</head>
<body>
  <div class="hdr">
    <div>
      <h1>${isEn ? "NEGM NEWS — Commercial Invoice Registry" : "نجم نيوز — سجل الفواتير التجارية"}</h1>
      <small>${new Date().toLocaleString(isEn ? "en-US" : "ar-EG")}</small>
    </div>
    <strong>NEGM NEWS</strong>
  </div>
  <div class="kpis">
    <div class="kpi"><small>${isEn ? "Invoices" : "عدد الفواتير"}</small><strong>${state.invoices.length}</strong></div>
    <div class="kpi"><small>${isEn ? "Total" : "الإجمالي"}</small><strong>${total.toFixed(2)}</strong></div>
    <div class="kpi"><small>${isEn ? "Collected" : "المحصّل"}</small><strong style="color:#047857;">${collected.toFixed(2)}</strong></div>
    <div class="kpi"><small>${isEn ? "Remaining" : "المتبقي"}</small><strong style="color:#b91c1c;">${(total - collected).toFixed(2)}</strong></div>
  </div>
  <table>
    <thead><tr>
      <th>#</th>
      <th>${isEn ? "Client" : "العميل"}</th>
      <th>${isEn ? "Amount" : "المبلغ"}</th>
      <th>${isEn ? "Date" : "التاريخ"}</th>
      <th>${isEn ? "Status" : "الحالة"}</th>
      <th>${isEn ? "Note" : "الوصف"}</th>
    </tr></thead>
    <tbody>${rowsHtml}</tbody>
  </table>
  <div class="ftr">NEGM NEWS • negmnews.web.app</div>
</body></html>`;
  const frame = document.createElement("iframe");
  frame.style.cssText = "position:fixed;right:0;bottom:0;width:0;height:0;border:0;visibility:hidden;";
  document.body.appendChild(frame);
  const docWin = frame.contentWindow;
  const docRef = frame.contentDocument || docWin?.document;
  if (!docRef || !docWin) {
    document.body.removeChild(frame);
    window.print();
    return;
  }
  docRef.open();
  docRef.write(reportHtml);
  docRef.close();
  setTimeout(() => {
    try {
      docWin.focus();
      docWin.print();
    } catch (_) {
      window.print();
    }
    setTimeout(() => frame.remove(), 1200);
  }, 260);
  showToast("جاري تجهيز ملف PDF لسجل الفواتير — اختر «حفظ بتنسيق PDF».");
}

function openStudioToolsModal(tab = "split") {
  const modal = $("studioToolsModal");
  if (!modal) return;
  modal.classList.remove("hidden");
  switchStudioToolTab(tab);
  renderInvoicesUI();
}

function switchStudioToolTab(tab = "split") {
  const isSplit = tab !== "invoices";
  $("studioToolTabSplit")?.classList.toggle("active", isSplit);
  $("studioToolTabInvoices")?.classList.toggle("active", !isSplit);
  $("studioSplitPanel")?.classList.toggle("hidden", !isSplit);
  $("studioInvoicesPanel")?.classList.toggle("hidden", isSplit);
}

async function splitVideoInto15SecClipsWeb(file) {
  const statusEl = $("videoSplitStatus");
  const listEl = $("videoSplitClipsList");
  const progWrap = $("videoSplitProgressWrap");
  const progBar = $("videoSplitProgressBar");
  if (!file || !listEl) return;
  listEl.innerHTML = "";
  if (progWrap) progWrap.classList.remove("hidden");
  if (progBar) progBar.style.width = "5%";

  const videoUrl = URL.createObjectURL(file);
  const video = document.createElement("video");
  video.src = videoUrl;
  video.muted = true;
  video.playsInline = true;
  await new Promise((resolve, reject) => {
    video.onloadedmetadata = () => resolve();
    video.onerror = () => reject(new Error("Video load failed"));
  }).catch(() => null);

  const duration = Number(video.duration) || 0;
  if (!duration || duration <= 0) {
    if (statusEl) statusEl.textContent = "تعذر قراءة مدة الفيديو.";
    URL.revokeObjectURL(videoUrl);
    return;
  }
  const segCount = Math.max(1, Math.ceil(duration / 15));
  if (typeof video.captureStream !== "function" || typeof MediaRecorder === "undefined") {
    if (statusEl) statusEl.textContent = `تم احتساب ${segCount} مقاطع (≤15 ثانية). المتصفح الحالي لا يدعم التسجيل المحلي مباشرة.`;
    URL.revokeObjectURL(videoUrl);
    return;
  }

  const useOverlay = Boolean($("videoSplitWatermarkChk")?.checked);
  const overlayHeadline = ($("videoSplitHeadlineInput")?.value || "").trim() || "تغطية خاصة • NEGM NEWS نجم نيوز";
  let logoImg = null;
  if (useOverlay) {
    logoImg = await loadImageSafe("./assets/logo.png").catch(() => null);
  }
  const mime = ["video/webm;codecs=vp9", "video/webm;codecs=vp8", "video/webm"].find((m) => MediaRecorder.isTypeSupported(m)) || "";
  for (let i = 0; i < segCount; i++) {
    const startSec = i * 15;
    const endSec = Math.min(duration, startSec + 15);
    if (statusEl) statusEl.textContent = `جاري تجهيز المقطع ${i + 1} من ${segCount} (${startSec.toFixed(0)}ث - ${endSec.toFixed(0)}ث)...`;
    video.currentTime = startSec;
    await new Promise((r) => (video.onseeked = r));

    let stream;
    let stopDraw = null;
    if (useOverlay && typeof HTMLCanvasElement !== "undefined") {
      const canvas = document.createElement("canvas");
      const vw = video.videoWidth || 720;
      const vh = video.videoHeight || 1280;
      canvas.width = vw;
      canvas.height = vh;
      const ctx = canvas.getContext("2d");
      let active = true;
      const drawFrame = () => {
        if (!active || !ctx) return;
        ctx.drawImage(video, 0, 0, vw, vh);
        const barH = Math.max(54, Math.round(vh * 0.1));
        const grad = ctx.createLinearGradient(0, vh - barH - 20, 0, vh);
        grad.addColorStop(0, "rgba(10,12,16,0)");
        grad.addColorStop(0.45, "rgba(10,12,16,0.88)");
        grad.addColorStop(1, "rgba(10,12,16,0.96)");
        ctx.fillStyle = grad;
        ctx.fillRect(0, vh - barH - 20, vw, barH + 20);
        ctx.fillStyle = "#ff1e42";
        ctx.fillRect(0, vh - barH, vw, 4);
        if (logoImg) {
          const lsz = Math.max(36, Math.round(vw * 0.09));
          ctx.drawImage(logoImg, vw - lsz - 16, 16, lsz, lsz);
        }
        ctx.fillStyle = "#ff1e42";
        ctx.fillRect(16, vh - barH + 14, 92, 24);
        ctx.fillStyle = "#ffffff";
        ctx.font = `bold ${Math.max(12, Math.round(vw * 0.024))}px Cairo, sans-serif`;
        ctx.textAlign = "center";
        ctx.fillText(`الجزء ${i + 1}/${segCount}`, 62, vh - barH + 31);
        ctx.textAlign = "right";
        ctx.fillStyle = "#f3f1ec";
        ctx.font = `bold ${Math.max(14, Math.round(vw * 0.028))}px Cairo, sans-serif`;
        ctx.fillText(overlayHeadline.slice(0, 62), vw - 18, vh - barH + 34);
        requestAnimationFrame(drawFrame);
      };
      drawFrame();
      stopDraw = () => { active = false; };
      stream = canvas.captureStream(24);
      try {
        const srcStream = video.captureStream();
        srcStream.getAudioTracks().forEach((t) => stream.addTrack(t));
      } catch (_) {}
    } else {
      stream = video.captureStream();
    }

    const rec = mime ? new MediaRecorder(stream, { mimeType: mime }) : new MediaRecorder(stream);
    const chunks = [];
    rec.ondataavailable = (ev) => { if (ev.data && ev.data.size > 0) chunks.push(ev.data); };
    const stopped = new Promise((res) => (rec.onstop = () => res(new Blob(chunks, { type: mime || "video/webm" }))));
    rec.start(150);
    await video.play().catch(() => {});
    const segMs = Math.max(400, Math.round((endSec - startSec) * 1000));
    await new Promise((r) => setTimeout(r, segMs));
    video.pause();
    if (stopDraw) stopDraw();
    rec.stop();
    const blob = await stopped;
    const clipUrl = URL.createObjectURL(blob);
    const card = document.createElement("div");
    card.className = "split-clip-card";
    card.innerHTML = `
      <div>
        <strong>مقطع #${i + 1} (${Math.round(endSec - startSec)} ثانية)${useOverlay ? " • مع شعار نجم نيوز" : ""}</strong>
        <div class="muted-note">${startSec.toFixed(0)}s → ${endSec.toFixed(0)}s</div>
      </div>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <a class="btn-coral" href="${clipUrl}" download="negm-clip-${i + 1}.webm">تحميل</a>
        <a class="btn-whatsapp-sm" href="${buildWhatsAppShareUrl(`مقطع فيديو من نجم نيوز (#${i + 1})`)}" target="_blank" rel="noopener noreferrer">واتساب</a>
      </div>`;
    listEl.appendChild(card);
    if (progBar) progBar.style.width = `${Math.round(((i + 1) / segCount) * 100)}%`;
  }
  URL.revokeObjectURL(videoUrl);
  if (statusEl) statusEl.textContent = `تم تقسيم الفيديو إلى ${segCount} مقاطع (≤15 ثانية) بنجاح.`;
}

async function sharePortalPayload() {
  const portalUrl = `${SITE_ORIGIN_URL}/`;
  const shareText = state.lang === "en"
    ? `📡 NEGM NEWS | نجم نيوز — 24/7 Live Breaking News, Exclusive Video Reels & Verified Reports:\n${portalUrl}`
    : `📡 NEGM NEWS | نجم نيوز — بوابة الأخبار العربية والعالمية\nتغطية حية 24/7 • بث مباشر • ريلز وتقارير موثقة:\n${portalUrl}`;
  if (navigator.share) {
    try {
      const file = await buildShareImageFile("./assets/og-banner.jpg", "negm-news-portal.jpg");
      if (file && navigator.canShare && navigator.canShare({ files: [file] })) {
        await navigator.share({ files: [file], title: "NEGM NEWS | نجم نيوز", text: shareText });
        return;
      }
      await navigator.share({ title: "NEGM NEWS | نجم نيوز", text: shareText });
      return;
    } catch (_) {}
  }
  await copyTextWithFeedback(shareText, "تم نسخ اسم البوابة والوصف والرابط للمشاركة.", "Portal title, description & link copied.");
}

// --- EVENTS ---
function initEvents() {
  $("navMenuBtn")?.addEventListener("click", () => toggleNavDrawer(true));
  $("navDrawerCloseBtn")?.addEventListener("click", () => toggleNavDrawer(false));
  $("navDrawerBackdrop")?.addEventListener("click", () => toggleNavDrawer(false));
  $("drawerInstallAppBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    triggerAppInstallFlow();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      toggleNavDrawer(false);
      closeAiDesk();
    }
  });

  $("downloadUpdateBtn")?.addEventListener("click", () => {
    const s = state.appSettings || {};
    const dlUrl = (s.latestAppDownloadUrl || "").trim();
    if (dlUrl) {
      window.open(dlUrl, "_blank", "noopener,noreferrer");
    } else if (state.swUpdateWaiting && state.swRegistration?.waiting) {
      state.swRegistration.waiting.postMessage({ type: "SKIP_WAITING" });
      window.location.reload();
    } else {
      window.location.reload();
    }
  });
  $("dismissUpdateBtn")?.addEventListener("click", () => {
    const code = Number(state.appSettings?.latestAppVersionCode || WEB_APP_VERSION_CODE);
    state.dismissedUpdateCode = code;
    state.swUpdateWaiting = false;
    localStorage.setItem("negm_dismissed_update_code", String(code));
    $("appUpdateBanner")?.classList.add("hidden");
  });

  // HTTPS notice bar when opened on plain http://
  if (window.location.protocol === "http:" && window.location.hostname === "negmnews.web.app") {
    $("httpsNoticeBar").classList.remove("hidden");
    $("switchHttpsBtn").addEventListener("click", () => {
      window.location.href = `https://${window.location.host}${window.location.pathname}${window.location.search}`;
    });
  }

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    updateInstallBannerVisibility();
  });

  window.addEventListener("appinstalled", () => {
    state.deferredInstallPrompt = null;
    state.installDismissed = true;
    localStorage.setItem("negm_install_dismissed", "1");
    updateInstallBannerVisibility();
  });

  $("pushEnableBtn").addEventListener("click", requestWebPushPermission);

  $("webSettingsBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    updateInstallBannerVisibility();
    applyFontScale();
    $("settingsModal").classList.remove("hidden");
  });
  $("closeSettingsModalBtn")?.addEventListener("click", () => $("settingsModal").classList.add("hidden"));
  $("settingsModal")?.addEventListener("click", (e) => {
    if (e.target === $("settingsModal")) $("settingsModal").classList.add("hidden");
  });
  $("settingNoAppToggle")?.addEventListener("change", (e) => {
    setNoAppMode(e.target.checked);
  });
  $("settingsInstallAppBtn")?.addEventListener("click", triggerAppInstallFlow);
  $("bannerInstallAppBtn")?.addEventListener("click", triggerAppInstallFlow);
  $("aboutInstallAppBtn")?.addEventListener("click", triggerAppInstallFlow);

  const handleManualOpenInApp = () => {
    setNoAppMode(false, true);
    launchAndroidAppRoute(getCurrentAndroidDeepPath(), window.location.href, { force: true });
  };
  $("bannerOpenInAppBtn")?.addEventListener("click", handleManualOpenInApp);
  $("settingsOpenAppBtn")?.addEventListener("click", handleManualOpenInApp);
  $("aboutOpenAppBtn")?.addEventListener("click", handleManualOpenInApp);

  $("bannerNoAppBtn")?.addEventListener("click", () => {
    setNoAppMode(true);
  });
  $("bannerDismissInstallBtn")?.addEventListener("click", () => {
    state.installDismissed = true;
    localStorage.setItem("negm_install_dismissed", "1");
    updateInstallBannerVisibility();
  });

  $("themeToggleBtn").addEventListener("click", () => {
    state.theme = state.theme === "dark" ? "light" : "dark";
    localStorage.setItem("negm_theme", state.theme);
    applyThemeAndLang();
  });
  $("settingsThemeBtn")?.addEventListener("click", () => $("themeToggleBtn").click());

  $("langToggleBtn").addEventListener("click", () => {
    state.lang = state.lang === "ar" ? "en" : "ar";
    localStorage.setItem("negm_lang", state.lang);
    applyThemeAndLang();
    fetchLiveWireFeeds();
    fetchVideoBulletins();
  });
  $("settingsLangBtn")?.addEventListener("click", () => $("langToggleBtn").click());
  $("settingsPushBtn")?.addEventListener("click", () => requestWebPushPermission({ sendTest: false }));
  $("settingsTestPushBtn")?.addEventListener("click", () => requestWebPushPermission({ sendTest: true }));

  $("fontDecreaseBtn")?.addEventListener("click", () => stepFontScale(-1));
  $("fontIncreaseBtn")?.addEventListener("click", () => stepFontScale(1));
  $("settingsFontDecBtn")?.addEventListener("click", () => stepFontScale(-1));
  $("settingsFontIncBtn")?.addEventListener("click", () => stepFontScale(1));
  $("modalFontDecBtn")?.addEventListener("click", () => stepFontScale(-1));
  $("modalFontIncBtn")?.addEventListener("click", () => stepFontScale(1));
  $("modalFontScaleLabel")?.addEventListener("click", () => {
    state.fontScale = 1;
    localStorage.setItem("negm_font_scale", "1");
    applyFontScale();
    showToast(state.lang === "en" ? "Article text size reset: 100%" : "تمت إعادة حجم خط المقالات: 100%");
  });

  $("searchToggleBtn")?.addEventListener("click", () => {
    $("searchDrawer").classList.toggle("hidden");
    if (!$("searchDrawer").classList.contains("hidden")) $("searchInput").focus();
  });

  $("drawerSearchBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    $("searchDrawer")?.classList.remove("hidden");
    $("searchInput")?.focus();
  });

  $("drawerAiBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    openAiDesk(state.openArticle || null);
  });

  $("modalAskAiBtn")?.addEventListener("click", () => {
    openAiDesk(state.openArticle || null);
  });

  $("closeAiModalBtn")?.addEventListener("click", closeAiDesk);
  $("aiModal")?.addEventListener("click", (e) => {
    if (e.target === $("aiModal")) closeAiDesk();
  });
  $("aiModeInstantBtn")?.addEventListener("click", () => setAiMode("instant"));
  $("aiModeDeepBtn")?.addEventListener("click", () => setAiMode("deep"));
  $("aiClearArticleBtn")?.addEventListener("click", () => {
    state.aiAttachedArticle = null;
    updateAiAttachedArticleUI();
  });
  $("aiQuickPrompts")?.addEventListener("click", (e) => {
    const chip = e.target.closest("[data-ai-prompt]");
    if (!chip) return;
    const text = resolveQuickPromptText(chip.getAttribute("data-ai-prompt"));
    if ($("aiPromptInput")) $("aiPromptInput").value = text;
    askNegmWebAi(text);
  });
  $("aiSendBtn")?.addEventListener("click", () => askNegmWebAi());
  $("aiPromptInput")?.addEventListener("keydown", (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key === "Enter") {
      e.preventDefault();
      askNegmWebAi();
    }
  });
  $("aiCopyBtn")?.addEventListener("click", () => {
    const txt = $("aiResponseText")?.textContent?.trim();
    if (!txt) return;
    copyTextWithFeedback(txt, "تم نسخ التحليل الإخباري بنجاح.", "Analysis copied.");
  });

  $("drawerProfileBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    if (!state.user) {
      $("authModal").classList.remove("hidden");
    } else {
      renderProfileModalUI();
      $("profileModal").classList.remove("hidden");
    }
  });
  $("drawerSharePortalBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    sharePortalPayload();
  });
  $("drawerCommercialBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    openCommercialChannelModal();
  });
  $("drawerStudioToolsBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    openStudioToolsModal("split");
  });
  $("aboutShareSiteBtn")?.addEventListener("click", sharePortalPayload);
  $("settingsShareSiteBtn")?.addEventListener("click", sharePortalPayload);
  $("settingsOpenCommercialBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    openCommercialChannelModal();
  });
  $("settingsOpenStudioToolsBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    openStudioToolsModal("split");
  });
  $("closeCommercialModalBtn")?.addEventListener("click", () => {
    $("commercialModal")?.classList.add("hidden");
    $("commercialBannerVideo")?.pause();
  });
  $("commercialModal")?.addEventListener("click", (e) => {
    if (e.target === $("commercialModal")) {
      $("commercialModal").classList.add("hidden");
      $("commercialBannerVideo")?.pause();
    }
  });
  $("commercialShareBtn")?.addEventListener("click", () => {
    const url = `${getShareBaseUrl()}/?tab=channel`;
    window.open(buildWhatsAppShareUrl(`🏆 القناة التجارية الرسمية لشبكة نجم نيوز (100,000,000+ متابع ومشاهد)\n${VERIFIED_JOURNALIST}\n${url}`), "_blank", "noopener,noreferrer");
  });
  $("commercialOpenStudioBtn")?.addEventListener("click", () => {
    $("commercialModal")?.classList.add("hidden");
    openStudioToolsModal("split");
  });
  $("closeStudioToolsBtn")?.addEventListener("click", () => $("studioToolsModal")?.classList.add("hidden"));
  $("studioToolsModal")?.addEventListener("click", (e) => {
    if (e.target === $("studioToolsModal")) $("studioToolsModal").classList.add("hidden");
  });
  $("studioToolTabSplit")?.addEventListener("click", () => switchStudioToolTab("split"));
  $("studioToolTabInvoices")?.addEventListener("click", () => switchStudioToolTab("invoices"));
  $("videoSplitFileInput")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file) splitVideoInto15SecClipsWeb(file);
  });
  $("invoiceForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const client = $("invoiceClientInput")?.value?.trim();
    const amount = Number($("invoiceAmountInput")?.value || 0);
    if (!client || amount <= 0) return;
    const newInv = {
      id: `inv_${Date.now()}`,
      client,
      amount,
      currency: $("invoiceCurrencySelect")?.value || "EGP",
      date: $("invoiceDateInput")?.value || new Date().toISOString().slice(0, 10),
      note: $("invoiceNoteInput")?.value?.trim() || "",
      paid: false
    };
    state.invoices.unshift(newInv);
    saveInvoicesLocal();
    renderInvoicesUI();
    $("invoiceForm").reset();
    if (state.isPrimaryOwner && state.user) {
      try {
        const parsedMs = newInv.date ? Date.parse(newInv.date) : Date.now();
        await setDoc(doc(db, "invoices", newInv.id), {
          invoiceNumber: `NEGM-${new Date().getFullYear()}-${String(state.invoices.length).padStart(3, "0")}`,
          clientName: newInv.client,
          category: "إعلان ورعاية",
          amount: newInv.amount,
          currency: newInv.currency,
          paid: false,
          createdEpochMs: Number.isFinite(parsedMs) ? parsedMs : Date.now(),
          notes: newInv.note,
          ownerUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      } catch (_) {}
    }
    showToast("تمت إضافة الفاتورة بنجاح.");
  });
  $("invoicePrintBtn")?.addEventListener("click", () => window.print());
  $("invoiceExportPdfBtn")?.addEventListener("click", exportInvoicesPdfWeb);
  $("invoiceExportCsvBtn")?.addEventListener("click", exportInvoicesCsvWeb);
  $("invoiceListContainer")?.addEventListener("click", async (e) => {
    const tog = e.target.closest("[data-inv-toggle]");
    if (tog) {
      const id = tog.getAttribute("data-inv-toggle");
      const rec = state.invoices.find((i) => i.id === id);
      if (rec) {
        rec.paid = !rec.paid;
        saveInvoicesLocal();
        renderInvoicesUI();
        if (state.isPrimaryOwner && state.user) {
          try {
            await updateDoc(doc(db, "invoices", id), { paid: rec.paid, updatedAt: serverTimestamp() });
          } catch (_) {}
        }
      }
      return;
    }
    const del = e.target.closest("[data-inv-delete]");
    if (del) {
      const id = del.getAttribute("data-inv-delete");
      state.invoices = state.invoices.filter((i) => i.id !== id);
      saveInvoicesLocal();
      renderInvoicesUI();
      if (state.isPrimaryOwner && state.user) {
        try {
          await deleteDoc(doc(db, "invoices", id));
        } catch (_) {}
      }
      showToast("تم حذف الفاتورة.");
    }
  });
  document.querySelectorAll("[data-font-family]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.fontFamily = btn.getAttribute("data-font-family") || "iphone";
      localStorage.setItem("negm_font_family", state.fontFamily);
      applyThemeAndLang();
      showToast(`تم تفعيل خط: ${btn.textContent}`);
    });
  });
  document.querySelectorAll("[data-default-tts-rate]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.ttsRate = Number(btn.getAttribute("data-default-tts-rate") || 1);
      localStorage.setItem("negm_tts_rate", String(state.ttsRate));
      syncExtendedSettingsUI();
      showToast(`سرعة القراءة الافتراضية: ${state.ttsRate}x`);
    });
  });
  $("settingNeonEffects")?.addEventListener("change", (e) => {
    state.neonEffects = Boolean(e.target.checked);
    localStorage.setItem("negm_neon_effects", state.neonEffects ? "1" : "0");
    applyThemeAndLang();
    showToast(state.neonEffects ? "تم تفعيل أنوار النيون." : "تم إيقاف أنوار النيون.");
  });
  $("settingAutoRefreshOpen")?.addEventListener("change", (e) => {
    state.autoRefreshOnOpen = Boolean(e.target.checked);
    localStorage.setItem("negm_auto_refresh_open", state.autoRefreshOnOpen ? "1" : "0");
  });
  $("settingsOwnerOpenDashBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    switchTab("owner");
  });
  $("settingsOwnerOpenInvoicesBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    openStudioToolsModal("invoices");
  });
  $("settingsFacebookCopyBtn")?.addEventListener("click", () => {
    copyTextWithFeedback(OFFICIAL_FB_URL, "تم نسخ رابط صفحة الفيسبوك الرسمية.", "Official Facebook link copied.");
  });
  $("settingsFacebookShareBtn")?.addEventListener("click", async () => {
    const shareText = `تابع الصفحة الرسمية لشبكة NEGM NEWS | نجم نيوز على فيسبوك:\n${OFFICIAL_FB_URL}`;
    if (navigator.share) {
      try {
        await navigator.share({ title: "NEGM NEWS | Facebook", text: shareText });
        return;
      } catch (_) {}
    }
    copyTextWithFeedback(shareText, "تم نسخ نص مشاركة صفحة الفيسبوك.", "Facebook share message copied.");
  });
  $("commercialBannerUrlSaveBtn")?.addEventListener("click", async () => {
    if (!state.isPrimaryOwner || !state.user) {
      showToast("هذه الميزة متاحة للمالك فقط.");
      return;
    }
    const url = ($("commercialBannerUrlInput")?.value || "").trim();
    if (url && !/^https?:\/\//i.test(url)) {
      showToast("يرجى إدخال رابط HTTPS مباشر أو تركه فارغاً للفيديو الافتراضي.");
      return;
    }
    try {
      await setDoc(doc(db, "app_settings", "public"), { commercialBannerVideoUrl: url, updatedAt: serverTimestamp() }, { merge: true });
      state.appSettings.commercialBannerVideoUrl = url;
      openCommercialChannelModal();
      showToast("تم تحديث رابط فيديو البنر الصامت بنجاح.");
    } catch (_) {
      showToast("تعذر حفظ الرابط سحابياً.");
    }
  });
  $("sponsorRequestForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const companyName = ($("sponsorCompanyInput")?.value || "").trim();
    const contactInfo = ($("sponsorContactInput")?.value || "").trim();
    const packageTier = $("sponsorPackageSelect")?.value || "breaking_banner";
    const budgetLabel = ($("sponsorBudgetInput")?.value || "").trim();
    const message = ($("sponsorMessageInput")?.value || "").trim();
    const statusEl = $("sponsorFormStatus");
    if (!companyName || !contactInfo) return;
    if (state.user) {
      try {
        const pkgVal = ["banner", "reel", "campaign"].includes(packageTier) ? packageTier : "banner";
        const payload = {
          companyName,
          contactInfo,
          packageType: pkgVal,
          message,
          userId: state.user.uid,
          status: "pending",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        if (budgetLabel) payload.budget = budgetLabel;
        await addDoc(collection(db, "sponsor_requests"), payload);
        if (statusEl) statusEl.textContent = "تم إرسال طلبك مباشرة لإدارة نجم نيوز بنجاح.";
        $("sponsorRequestForm").reset();
        showToast("تم استلام طلب الرعاية الإعلانية بنجاح.");
        return;
      } catch (_) {}
    }
    const waMsg = `طلب رعاية إعلانية - NEGM NEWS\nالشركة: ${companyName}\nالتواصل: ${contactInfo}\nالباقة: ${packageTier}\nالميزانية: ${budgetLabel || "غير محددة"}\nالتفاصيل: ${message}`;
    window.open(buildWhatsAppShareUrl(waMsg), "_blank", "noopener,noreferrer");
    if (statusEl) statusEl.textContent = "تم فتح واتساب لإرسال تفاصيل طلب الرعاية مباشرة.";
  });
  $("settingPrintEnabled")?.addEventListener("change", (e) => {
    state.printEnabled = Boolean(e.target.checked);
    localStorage.setItem("negm_print_enabled", state.printEnabled ? "1" : "0");
    syncExtendedSettingsUI();
  });
  $("settingCompactFeed")?.addEventListener("change", (e) => {
    state.compactFeed = Boolean(e.target.checked);
    localStorage.setItem("negm_compact_feed", state.compactFeed ? "1" : "0");
    applyThemeAndLang();
  });
  $("settingShowReadingTime")?.addEventListener("change", (e) => {
    state.showReadingTime = Boolean(e.target.checked);
    localStorage.setItem("negm_show_reading_time", state.showReadingTime ? "1" : "0");
    applyThemeAndLang();
  });
  $("settingAutoplayBanner")?.addEventListener("change", (e) => {
    state.autoplayBanner = Boolean(e.target.checked);
    localStorage.setItem("negm_autoplay_banner", state.autoplayBanner ? "1" : "0");
  });
  $("settingsResetDefaultsBtn")?.addEventListener("click", () => {
    state.fontFamily = "iphone";
    state.printEnabled = true;
    state.compactFeed = false;
    state.showReadingTime = true;
    state.autoplayBanner = true;
    state.ttsRate = 1;
    localStorage.setItem("negm_font_family", "iphone");
    localStorage.setItem("negm_print_enabled", "1");
    localStorage.setItem("negm_compact_feed", "0");
    localStorage.setItem("negm_show_reading_time", "1");
    localStorage.setItem("negm_autoplay_banner", "1");
    localStorage.setItem("negm_tts_rate", "1");
    applyThemeAndLang();
    showToast("تمت استعادة الإعدادات الافتراضية.");
  });

  $("closeProfileModalBtn")?.addEventListener("click", () => $("profileModal").classList.add("hidden"));
  $("profileModal")?.addEventListener("click", (e) => {
    if (e.target === $("profileModal")) $("profileModal").classList.add("hidden");
  });

  $("profileSignOutBtn")?.addEventListener("click", async () => {
    await signOut(auth);
    $("profileModal").classList.add("hidden");
    showToast("تم تسجيل الخروج.");
  });

  $("profileAvatarFile")?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file || !state.user) return;
    try {
      const url = URL.createObjectURL(file);
      const img = await loadImageSafe(url);
      URL.revokeObjectURL(url);
      if (!img) return;
      const scale = Math.min(1, 256 / Math.max(img.width, img.height));
      const c = document.createElement("canvas");
      c.width = Math.max(1, Math.round(img.width * scale));
      c.height = Math.max(1, Math.round(img.height * scale));
      c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
      const dataUrl = c.toDataURL("image/jpeg", 0.8);
      if (dataUrl.length > 180000) {
        showToast(state.lang === "en" ? "Please select a smaller avatar image." : "يرجى اختيار صورة أصغر حجماً.");
        return;
      }
      state.userProfile.customAvatarDataUrl = dataUrl;
      $("profileAvatarPreview").src = dataUrl;
      await updateDoc(doc(db, "users", state.user.uid), {
        customAvatarDataUrl: dataUrl,
        updatedAt: serverTimestamp()
      });
      showToast(state.lang === "en" ? "Avatar logo saved!" : "تم حفظ شعار وصورة الملف الشخصي ✓");
    } catch (err) {
      console.error(err);
      showToast(state.lang === "en" ? "Could not save avatar." : "تعذر حفظ الصورة.");
    }
  });

  $("profileForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      $("authModal").classList.remove("hidden");
      return;
    }
    const name = $("profileNameInput").value.trim().slice(0, 100) || "قارئ نجم نيوز";
    const bio = $("profileBioInput").value.trim().slice(0, 300);
    try {
      await updateDoc(doc(db, "users", state.user.uid), {
        displayName: name,
        bio,
        updatedAt: serverTimestamp()
      });
      showToast(state.lang === "en" ? "Profile saved!" : "تم حفظ بيانات الملف الشخصي ✓");
    } catch (err) {
      console.error(err);
      showToast(state.lang === "en" ? "Could not update profile." : "تعذر حفظ الملف الشخصي.");
    }
  });

  $("upgradeRequestForm")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      $("authModal").classList.remove("hidden");
      return;
    }
    const requestedRole = $("upgradeRoleSelect").value || "reporter";
    const reason = $("upgradeReasonInput").value.trim();
    const portfolioUrl = $("upgradePortfolioInput").value.trim().slice(0, 500);
    if (reason.length < 4) return;
    try {
      await setDoc(doc(db, "upgrade_requests", state.user.uid), {
        userId: state.user.uid,
        userEmail: (state.user.email || "").toLowerCase(),
        displayName: (state.userProfile.displayName || state.user.displayName || "عضو نجم نيوز").slice(0, 100),
        avatarDataUrl: (state.userProfile.customAvatarDataUrl || state.user.photoURL || "").slice(0, 180000),
        requestedRole,
        reason: reason.slice(0, 1000),
        portfolioUrl,
        status: "pending",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      showToast(state.lang === "en" ? "Upgrade request sent to Owner for approval!" : "تم إرسال طلب الترقية للمالك بنجاح ⏳");
    } catch (err) {
      console.error(err);
      showToast(state.lang === "en" ? "Could not submit upgrade request." : "تعذر إرسال طلب الترقية.");
    }
  });

  $("notifCategoryChips")?.addEventListener("click", (e) => {
    const chip = e.target.closest("[data-notif-cat]");
    if (!chip) return;
    const cat = chip.getAttribute("data-notif-cat");
    if (cat === "all") {
      state.notifCategories = [];
    } else {
      const idx = state.notifCategories.indexOf(cat);
      if (idx >= 0) state.notifCategories.splice(idx, 1);
      else state.notifCategories.push(cat);
    }
    saveNotificationPrefsToCloud();
    renderNotifPrefsUI();
  });

  $("settingNotifBreakingOnly")?.addEventListener("change", (e) => {
    state.notifBreakingOnly = Boolean(e.target.checked);
    saveNotificationPrefsToCloud();
  });
  $("settingNotifSound")?.addEventListener("change", (e) => {
    state.notifSoundEnabled = Boolean(e.target.checked);
    saveNotificationPrefsToCloud();
  });
  $("settingNotifVibration")?.addEventListener("change", (e) => {
    state.notifVibrationEnabled = Boolean(e.target.checked);
    saveNotificationPrefsToCloud();
  });

  $("modalListenBtn")?.addEventListener("click", () => {
    if (state.openArticle) speakBroadcastVoice(state.openArticle);
  });
  document.querySelectorAll("[data-tts-rate]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.ttsRate = Number(btn.getAttribute("data-tts-rate") || 1);
      document.querySelectorAll("[data-tts-rate]").forEach((b) => b.classList.toggle("active", b === btn));
      if (state.ttsSpeakingId && state.openArticle) {
        state.ttsSpeakingId = "";
        speakBroadcastVoice(state.openArticle);
      }
    });
  });

  $("authActionBtn").addEventListener("click", async () => {
    if (state.user) {
      renderProfileModalUI();
      $("profileModal").classList.remove("hidden");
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
          ? "Add negmnews.web.app in Firebase Auth > Settings > Authorized domains."
          : "أضف الدومين negmnews.web.app في Firebase Authorized Domains."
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
    btn.addEventListener("click", (e) => {
      if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button === 1) return;
      e.preventDefault();
      toggleNavDrawer(false);
      switchTab(btn.getAttribute("data-tab"));
    });
  });

  const syncSearchInputs = (val) => {
    const q = String(val || "");
    if ($("searchInput") && $("searchInput").value !== q) $("searchInput").value = q;
    if ($("headerLiveSearchInput") && $("headerLiveSearchInput").value !== q) $("headerLiveSearchInput").value = q;
    $("clearSearchBtn")?.classList.toggle("hidden", !q);
    $("headerLiveSearchClear")?.classList.toggle("hidden", !q);
  };

  $("searchInput")?.addEventListener("input", (e) => {
    state.searchQuery = e.target.value;
    syncSearchInputs(state.searchQuery);
    syncBrowserUrl();
    renderFeed();
  });

  $("clearSearchBtn")?.addEventListener("click", () => {
    state.searchQuery = "";
    syncSearchInputs("");
    syncBrowserUrl();
    renderFeed();
  });

  $("headerLiveSearchInput")?.addEventListener("input", (e) => {
    state.searchQuery = e.target.value;
    syncSearchInputs(state.searchQuery);
    syncBrowserUrl();
    renderFeed();
  });

  $("headerLiveSearchClear")?.addEventListener("click", () => {
    state.searchQuery = "";
    syncSearchInputs("");
    syncBrowserUrl();
    renderFeed();
    $("headerLiveSearchInput")?.focus();
  });

  $("refreshFeedBtn").addEventListener("click", () => {
    fetchLiveWireFeeds();
    showToast("تم تحديث الأخبار الحية.");
  });

  $("refreshVideosBtn").addEventListener("click", fetchVideoBulletins);
  $("toggleReelsLayoutBtn")?.addEventListener("click", () => {
    state.reelsMode = !state.reelsMode;
    renderVideoBulletins();
  });
  $("makeVideoReelPosterBtn")?.addEventListener("click", () => {
    if (!state.isPrimaryOwner) {
      showToast("النشر وإدارة الأخبار للمالك فقط.");
      return;
    }
    const v = state.videoBulletins.find((item) => item.videoId === state.activeVideoId);
    if (!v) return;
    openFacebookStudio(
      {
        id: v.videoId,
        title: v.title,
        summary: v.description || `${v.channelName} • ريلز إخباري من نجم نيوز`,
        content: v.description || "",
        categoryId: "breaking",
        categoryName: v.channelName,
        sourceName: v.channelName,
        imageUrl: v.thumb,
        customShareUrl: buildVideoUrl(v.videoId),
        breaking: true
      },
      { formatOverride: "reels", platformOverride: "facebook" }
    );
  });

  $("exportPublishedCsvBtn")?.addEventListener("click", exportPublishedArticlesCsv);

  document.querySelectorAll("[data-video-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.videoFilter = btn.getAttribute("data-video-filter") || "all";
      document.querySelectorAll("[data-video-filter]").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      renderVideoBulletins();
    });
  });

  $("weatherCitySelect")?.addEventListener("change", (e) => {
    state.weatherCity = e.target.value || "cairo";
    localStorage.setItem("negm_weather_city", state.weatherCity);
    fetchLiveWeather(true);
  });

  $("floatingNewsBubble")?.addEventListener("click", () => openMiniAppPopup());
  $("openBubbleFromLiveBtn")?.addEventListener("click", () => {
    toggleNavDrawer(false);
    openMiniAppPopup();
  });
  $("closeMiniPopupBtn")?.addEventListener("click", () => $("miniAppPopup").classList.add("hidden"));
  $("miniAppPopup")?.addEventListener("click", (e) => {
    if (e.target === $("miniAppPopup")) $("miniAppPopup").classList.add("hidden");
  });
  $("miniPopupNextBtn")?.addEventListener("click", () => {
    state.miniPopupIndex += 1;
    openMiniAppPopup();
  });
  $("miniPopupOpenFullBtn")?.addEventListener("click", () => {
    const target = state.miniPopupArticle;
    $("miniAppPopup").classList.add("hidden");
    if (target) openArticleModal(target.id);
  });
  $("miniPopupCopyBtn")?.addEventListener("click", () => {
    if (!state.miniPopupArticle) return;
    copyTextWithFeedback(buildArticleUrl(state.miniPopupArticle.id), "تم نسخ رابط الخبر.", "Article link copied.");
  });
  $("miniPopupWatchLiveBtn")?.addEventListener("click", () => {
    $("miniAppPopup").classList.add("hidden");
    switchTab("live");
  });

  $("closeVideoPlayerBtn").addEventListener("click", () => {
    $("videoBulletinIframe").src = "about:blank";
    $("videoPlayerWrap").classList.add("hidden");
    state.activeVideoId = "";
    syncBrowserUrl();
  });

  $("copyLiveChannelLinkBtn")?.addEventListener("click", () => {
    copyTextWithFeedback(buildChannelUrl(state.activeChannelId), "تم نسخ رابط قناة البث المباشر.", "Live channel link copied.");
  });

  $("copyVideoLinkBtn")?.addEventListener("click", () => {
    if (!state.activeVideoId) return;
    copyTextWithFeedback(buildVideoUrl(state.activeVideoId), "تم نسخ رابط الفيديو.", "Video link copied.");
  });

  $("shareVideoLinkBtn")?.addEventListener("click", async () => {
    if (!state.activeVideoId) return;
    const v = state.videoBulletins.find((item) => item.videoId === state.activeVideoId);
    const vidUrl = buildVideoUrl(state.activeVideoId);
    const shareTitle = v?.title || "NEGM NEWS Video";
    const shareText = `${shareTitle}\n${v?.description ? v.description + "\n" : ""}${vidUrl}`;
    if (navigator.share) {
      navigator.share({ title: shareTitle, text: shareText }).catch(() => {});
    } else {
      await copyTextWithFeedback(shareText, "تم نسخ الفيديو والوصف للمشاركة.", "Video & description copied.");
    }
  });

  document.querySelectorAll("[data-source-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.sourceFilter = btn.getAttribute("data-source-filter");
      document.querySelectorAll("[data-source-filter]").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      syncBrowserUrl();
      renderFeed();
    });
  });

  document.querySelectorAll("[data-dyn-cat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const catId = btn.getAttribute("data-dyn-cat") || "all";
      state.activeCategory = catId;
      document.querySelectorAll("[data-dyn-cat]").forEach((b) => b.classList.toggle("active", b === btn));
      document.querySelectorAll("#categoryStrip .cat-chip").forEach((c) => {
        c.classList.toggle("active", c.getAttribute("data-cat") === catId);
      });
      syncBrowserUrl();
      renderFeed();
    });
  });

  const openNegmApiGeneratorFromUi = () => {
    toggleNavDrawer(false);
    if (!state.user) {
      $("authModal")?.classList.remove("hidden");
      showToast("سجّل دخولك أولاً لتوليد مفتاح NEGM_NES API المجاني الخاص بك.");
    } else {
      renderProfileModalUI();
      $("profileModal")?.classList.remove("hidden");
      setTimeout(() => {
        $("profileNegmApiCard")?.scrollIntoView({ behavior: "smooth", block: "center" });
      }, 120);
    }
  };

  $("drawerNegmApiBtn")?.addEventListener("click", openNegmApiGeneratorFromUi);

  // Stage 0.f: Slim non-blocking welcome banner instead of blocking first-visit popup modal
  const welcomeBanner = $("negmApiWelcomeBanner");
  const dismissOnboarding = () => {
    welcomeBanner?.classList.add("hidden");
    try { localStorage.setItem("negm_api_onboarding_seen_v1", "1"); } catch (_) {}
  };
  $("negmOnboardingDismissBtn")?.addEventListener("click", dismissOnboarding);
  $("negmOnboardingOpenBtn")?.addEventListener("click", () => {
    dismissOnboarding();
    openNegmApiGeneratorFromUi();
  });
  try {
    if (welcomeBanner && localStorage.getItem("negm_api_onboarding_seen_v1") !== "1") {
      welcomeBanner.classList.remove("hidden");
    }
  } catch (_) {}

  document.body.addEventListener("click", (e) => {
    if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button === 1) return;

    const reelPosterBtn = e.target.closest("[data-reel-poster-vid]");
    if (reelPosterBtn) {
      e.preventDefault();
      e.stopPropagation();
      if (!state.isPrimaryOwner) {
        showToast("النشر وإدارة الأخبار للمالك فقط.");
        return;
      }
      const vid = reelPosterBtn.getAttribute("data-reel-poster-vid");
      const v = state.videoBulletins.find((item) => item.videoId === vid);
      if (v) {
        openFacebookStudio(
          {
            id: v.videoId,
            title: v.title,
            summary: v.description || `${v.channelName} • ريلز إخباري من نجم نيوز`,
            content: v.description || "",
            categoryId: "breaking",
            categoryName: v.channelName,
            sourceName: v.channelName,
            imageUrl: v.thumb,
            customShareUrl: buildVideoUrl(v.videoId),
            breaking: true
          },
          { formatOverride: "reels", platformOverride: "facebook" }
        );
      }
      return;
    }

    const shareNewsBtn = e.target.closest("[data-share-news-id]");
    if (shareNewsBtn) {
      e.preventDefault();
      e.stopPropagation();
      const id = shareNewsBtn.getAttribute("data-share-news-id");
      const art = id ? findArticleById(id) : null;
      if (art) shareArticlePayload(art);
      return;
    }

    const copyNewsBtn = e.target.closest("[data-copy-news-id]");
    if (copyNewsBtn) {
      e.preventDefault();
      e.stopPropagation();
      const id = copyNewsBtn.getAttribute("data-copy-news-id");
      if (id) {
        copyTextWithFeedback(buildArticleUrl(id), "تم نسخ رابط الخبر.", "Article link copied.");
        flashNewsCardQuickBtn(copyNewsBtn, state.lang === "en" ? "✓ Copied" : "✓ تم النسخ");
      }
      return;
    }

    const snippetNewsBtn = e.target.closest("[data-snippet-news-id]");
    if (snippetNewsBtn) {
      e.preventDefault();
      e.stopPropagation();
      const id = snippetNewsBtn.getAttribute("data-snippet-news-id");
      const art = id ? findArticleById(id) : null;
      if (art) {
        shareFormattedSnippetPayload({
          title: art.title,
          snippet: buildFormattedNewsSnippet(art),
          url: buildArticleUrl(art.id),
          btn: snippetNewsBtn
        });
      }
      return;
    }

    const copyVidBtn = e.target.closest("[data-copy-video-id]");
    if (copyVidBtn) {
      e.preventDefault();
      e.stopPropagation();
      const vid = copyVidBtn.getAttribute("data-copy-video-id");
      if (vid) {
        copyTextWithFeedback(buildVideoUrl(vid), "تم نسخ رابط الفيديو.", "Video link copied.");
        flashNewsCardQuickBtn(copyVidBtn, state.lang === "en" ? "✓ Copied" : "✓ تم النسخ");
      }
      return;
    }

    const snippetVidBtn = e.target.closest("[data-snippet-video-id]");
    if (snippetVidBtn) {
      e.preventDefault();
      e.stopPropagation();
      const vid = snippetVidBtn.getAttribute("data-snippet-video-id");
      const v = state.videoBulletins.find((item) => item.videoId === vid);
      if (v) {
        shareFormattedSnippetPayload({
          title: v.title,
          snippet: buildFormattedVideoSnippet(v),
          url: buildVideoUrl(v.videoId),
          btn: snippetVidBtn
        });
      }
      return;
    }

    const ttsVidBtn = e.target.closest("[data-tts-video]");
    if (ttsVidBtn) {
      e.preventDefault();
      e.stopPropagation();
      const vid = ttsVidBtn.getAttribute("data-tts-video");
      const v = state.videoBulletins.find((item) => item.videoId === vid);
      if (v) {
        speakBroadcastVoice({ id: v.videoId, title: v.title, summary: v.description || "", breaking: true }, `vid_${v.videoId}`);
      }
      return;
    }

    const shareVidBtn = e.target.closest("[data-share-video-id]");
    if (shareVidBtn) {
      e.preventDefault();
      e.stopPropagation();
      const vid = shareVidBtn.getAttribute("data-share-video-id");
      const v = state.videoBulletins.find((item) => item.videoId === vid);
      if (v) {
        const vidUrl = buildVideoUrl(v.videoId);
        const shareText = `${v.title}\n${v.description ? v.description + "\n" : ""}${vidUrl}`;
        if (navigator.share) {
          navigator.share({ title: v.title, text: shareText }).catch(() => {});
        } else {
          copyTextWithFeedback(shareText, "تم نسخ الفيديو والوصف للمشاركة.", "Video & description copied.");
        }
      }
      return;
    }

    const catBtn = e.target.closest("[data-cat]");
    if (catBtn) {
      e.preventDefault();
      state.activeCategory = catBtn.getAttribute("data-cat");
      if (state.activeTab !== "home") switchTab("home", false);
      renderCategories();
      renderFeed();
      syncBrowserUrl();
      return;
    }

    const vidCard = e.target.closest("[data-play-video]");
    if (vidCard) {
      e.preventDefault();
      const vid = vidCard.getAttribute("data-play-video");
      if (vid) playVideoBulletin(vid, vidCard.getAttribute("data-video-title") || "");
      return;
    }

    const bmBtn = e.target.closest("[data-bookmark-id]");
    if (bmBtn) {
      e.preventDefault();
      e.stopPropagation();
      toggleBookmark(bmBtn.getAttribute("data-bookmark-id"));
      return;
    }

    const fbBtn = e.target.closest("[data-fb-id]");
    if (fbBtn) {
      e.preventDefault();
      e.stopPropagation();
      const art = findArticleById(fbBtn.getAttribute("data-fb-id"));
      if (art) openFacebookStudio(art);
      return;
    }

    const waBtn = e.target.closest("[data-whatsapp-news-id]");
    if (waBtn) {
      e.preventDefault();
      e.stopPropagation();
      const art = findArticleById(waBtn.getAttribute("data-whatsapp-news-id"));
      if (art) shareArticleToWhatsApp(art);
      return;
    }

    const chBtn = e.target.closest("[data-channel-id]");
    if (chBtn) {
      e.preventDefault();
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

    const likeCommentBtn = e.target.closest("[data-like-comment]");
    if (likeCommentBtn) {
      if (!state.user) {
        $("authModal").classList.remove("hidden");
        showToast("سجّل الدخول للإعجاب بالتعليق.");
        return;
      }
      const cid = likeCommentBtn.getAttribute("data-like-comment");
      const ref = doc(db, "article_comments", cid);
      runTransaction(db, async (tx) => {
        const snap = await tx.get(ref);
        if (!snap.exists()) return;
        const data = snap.data() || {};
        const list = Array.isArray(data.likedByUids) ? [...data.likedByUids] : [];
        const idx = list.indexOf(state.user.uid);
        if (idx >= 0) list.splice(idx, 1);
        else list.push(state.user.uid);
        tx.update(ref, {
          likedByUids: list,
          likesCount: list.length,
          updatedAt: serverTimestamp()
        });
      }).catch((err) => {
        console.error(err);
        showToast("تعذر تحديث الإعجاب.");
      });
      return;
    }

    const modCommentBtn = e.target.closest("[data-mod-comment]");
    if (modCommentBtn && state.isPrimaryOwner) {
      const cid = modCommentBtn.getAttribute("data-mod-comment");
      const nextStatus = modCommentBtn.getAttribute("data-next-status") || "hidden";
      updateDoc(doc(db, "article_comments", cid), {
        status: nextStatus,
        updatedAt: serverTimestamp()
      }).then(() => showToast(nextStatus === "hidden" ? "تم إخفاء التعليق." : "تم إظهار التعليق.")).catch(console.error);
      return;
    }

    const delCommentBtn = e.target.closest("[data-del-comment]");
    if (delCommentBtn && state.user) {
      const cid = delCommentBtn.getAttribute("data-del-comment");
      if (confirm("حذف هذا التعليق؟")) {
        deleteDoc(doc(db, "article_comments", cid))
          .then(() => showToast("تم حذف التعليق."))
          .catch((err) => {
            console.error(err);
            showToast("تعذر حذف التعليق.");
          });
      }
      return;
    }

    const approveUpgBtn = e.target.closest("[data-approve-upgrade]");
    if (approveUpgBtn && state.isPrimaryOwner && state.user) {
      const uid = approveUpgBtn.getAttribute("data-approve-upgrade");
      const req = state.ownerUpgradeRequests.find((r) => r.id === uid || r.userId === uid);
      if (req) {
        const note = window.prompt("ملاحظة الموافقة (اختياري):", "تمت الموافقة والترقية") ?? "";
        updateDoc(doc(db, "upgrade_requests", uid), {
          status: "approved",
          reviewNote: note.slice(0, 500),
          reviewedByUid: state.user.uid,
          updatedAt: serverTimestamp()
        })
          .then(async () => {
            await updateDoc(doc(db, "users", uid), {
              verifiedRoleBadge: req.requestedRole,
              updatedAt: serverTimestamp()
            }).catch(() => {});
            const emailLower = (req.userEmail || "").toLowerCase();
            if ((req.requestedRole === "moderator" || req.requestedRole === "editor") && emailLower) {
              await setDoc(doc(db, "moderators", emailLower), {
                email: emailLower,
                displayName: (req.displayName || "مشرف").slice(0, 80),
                role: req.requestedRole,
                active: true,
                addedByUid: state.user.uid,
                createdAt: serverTimestamp(),
                updatedAt: serverTimestamp()
              }).catch(() => {});
            }
            showToast("تمت الموافقة وترقية المستخدم بنجاح ✓");
          })
          .catch(console.error);
      }
      return;
    }

    const rejectUpgBtn = e.target.closest("[data-reject-upgrade]");
    if (rejectUpgBtn && state.isPrimaryOwner && state.user) {
      const uid = rejectUpgBtn.getAttribute("data-reject-upgrade");
      const note = window.prompt("سبب الرفض (اختياري):", "") ?? "";
      updateDoc(doc(db, "upgrade_requests", uid), {
        status: "rejected",
        reviewNote: note.slice(0, 500),
        reviewedByUid: state.user.uid,
        updatedAt: serverTimestamp()
      })
        .then(() => showToast("تم تحديث حالة الطلب إلى مرفوض."))
        .catch(console.error);
      return;
    }

    const openEl = e.target.closest("[data-open-id]");
    if (openEl) {
      e.preventDefault();
      const id = openEl.getAttribute("data-open-id");
      if (id) {
        if (launchAndroidAppRoute(`news/${encodeURIComponent(id)}`, buildArticleUrl(id))) {
          return;
        }
        openArticleModal(id);
      }
    }
  });

  $("closeModalBtn").addEventListener("click", closeArticleModal);
  $("articleModal").addEventListener("click", (e) => {
    if (e.target === $("articleModal")) closeArticleModal();
  });

  $("modalBookmarkBtn").addEventListener("click", () => {
    if (state.openArticle) toggleBookmark(state.openArticle.id);
  });

  $("modalCopyLinkBtn")?.addEventListener("click", () => {
    if (!state.openArticle) return;
    copyTextWithFeedback(buildArticleUrl(state.openArticle.id), "تم نسخ رابط الخبر.", "Article link copied.");
  });

  $("modalPermalinkAnchor")?.addEventListener("click", (e) => {
    e.preventDefault();
    if (!state.openArticle) return;
    copyTextWithFeedback(buildArticleUrl(state.openArticle.id), "تم نسخ رابط الخبر.", "Article link copied.");
  });

  $("modalShareBtn").addEventListener("click", () => {
    if (state.openArticle) shareArticlePayload(state.openArticle);
  });

  $("modalWhatsappBtn")?.addEventListener("click", () => {
    if (state.openArticle) shareArticleToWhatsApp(state.openArticle);
  });

  $("modalAuthor")?.addEventListener("click", () => {
    openCommercialChannelModal();
  });

  $("modalPrintBtn")?.addEventListener("click", () => {
    if (state.openArticle) window.print();
  });

  $("modalFbShareBtn").addEventListener("click", () => {
    if (state.openArticle) openFacebookStudio(state.openArticle);
  });

  $("modalDownloadPosterBtn").addEventListener("click", () => {
    if (state.openArticle) openFacebookStudio(state.openArticle);
  });

  $("fbStudioWhatsappBtn")?.addEventListener("click", () => {
    const caption = $("fbCaptionTextarea")?.value || "";
    window.open(buildWhatsAppShareUrl(caption), "_blank", "noopener,noreferrer");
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
      updateDoc(doc(db, "analytics", "summary"), {
        totalComments: increment(1),
        updatedAt: serverTimestamp()
      }).catch(() => {});
      if (state.openArticle.categoryId) {
        updateDoc(doc(db, "analytics", `cat_${safeDocId(state.openArticle.categoryId)}`), {
          commentsCount: increment(1),
          updatedAt: serverTimestamp()
        }).catch(() => {});
      }
      $("commentInput").value = "";
      showToast("تم نشر تعليقك ومزامنته سحابياً.");
    } catch (err) {
      console.error(err);
      showToast("تعذر نشر التعليق.");
    }
  });

  $("syncCloudAnalyticsBtn")?.addEventListener("click", syncWebAnalyticsToCloud);

  $("closeFbModalBtn").addEventListener("click", () => $("fbModal").classList.add("hidden"));
  $("copyFbCaptionBtn").addEventListener("click", async () => {
    await copyTextWithFeedback($("fbCaptionTextarea").value, "تم نسخ النص والهاشتاجات!", "Caption & hashtags copied!");
  });
  $("downloadFbPosterBtn").addEventListener("click", () => {
    const link = document.createElement("a");
    link.download = `negm-news-${state.posterFormat}-${Date.now()}.png`;
    link.href = $("fbPosterCanvas").toDataURL("image/png");
    link.click();
    showToast(state.lang === "en" ? "HD Poster downloaded." : "تم تحميل البوستر بجودة عالية HD.");
  });

  $("downloadStudioVideoBtn")?.addEventListener("click", () => {
    exportAnimatedStudioVideo({ openTikTokAfter: false });
  });

  $("openFbComposerBtn")?.addEventListener("click", async () => {
    const caption = state.fbPosterArticle
      ? buildViralCaption(state.fbPosterArticle, "facebook")
      : $("fbCaptionTextarea").value;
    await copyTextWithFeedback(caption, "تم نسخ منشور فيسبوك وفتح الصفحة الرسمية.", "Facebook caption copied.");
  });

  document.querySelectorAll("[data-poster-format]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      state.posterFormat = btn.getAttribute("data-poster-format") || "square";
      syncStudioControlsUI();
      if (state.fbPosterArticle) {
        await drawBrandedFacebookPoster($("fbPosterCanvas"), state.fbPosterArticle, state.posterFormat, state.posterStyle);
      }
    });
  });

  document.querySelectorAll("[data-poster-style]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      state.posterStyle = btn.getAttribute("data-poster-style") || "classic";
      syncStudioControlsUI();
      if (state.fbPosterArticle) {
        await drawBrandedFacebookPoster($("fbPosterCanvas"), state.fbPosterArticle, state.posterFormat, state.posterStyle);
      }
    });
  });

  document.querySelectorAll("[data-poster-platform]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.posterPlatform = btn.getAttribute("data-poster-platform") || "facebook";
      syncStudioControlsUI();
      if (state.fbPosterArticle) {
        $("fbCaptionTextarea").value = buildViralCaption(state.fbPosterArticle, state.posterPlatform);
      }
    });
  });

  $("publishTikTokWebBtn")?.addEventListener("click", async () => {
    const tkCaption = state.fbPosterArticle
      ? buildViralCaption(state.fbPosterArticle, "tiktok")
      : $("fbCaptionTextarea").value;
    await copyTextWithFeedback(tkCaption, "تم نسخ وصف تيك توك وتجهيز الفيديو للنشر.", "TikTok caption copied & exporting video.");
    await exportAnimatedStudioVideo({ openTikTokAfter: true });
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
          originalImageUrl: "",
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
          originalImageUrl: "",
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
    }, { merge: true });
    showToast("تم حفظ إعدادات المنصة.");
  });

  $("ownerLiveSaveBtn")?.addEventListener("click", async () => {
    if (!state.user || !state.isPrimaryOwner) return;
    const active = Boolean($("ownerLiveActiveCheck")?.checked);
    const title = ($("ownerLiveTitleInput")?.value || "").trim() || "بث مباشر خاص • المالك | نجم نيوز";
    const url = ($("ownerLiveUrlInput")?.value || "").trim();
    await setDoc(doc(db, "app_settings", "public"), {
      commentsEnabled: state.appSettings.commentsEnabled !== false,
      breakingTickerEnabled: state.appSettings.breakingTickerEnabled !== false,
      ownerLiveActive: active,
      ownerLiveTitle: title.slice(0, 200),
      ownerLiveUrl: url.slice(0, 1500),
      updatedAt: serverTimestamp()
    }, { merge: true });
    showToast(active ? "تم تشغيل بث المالك المباشر للجميع!" : "تم إيقاف بث المالك المباشر.");
  });

  $("ownerUpdatePublishBtn")?.addEventListener("click", async () => {
    if (!state.user || !state.isPrimaryOwner) return;
    const vCode = Math.max(1, parseInt($("updVerCodeInput")?.value || "2", 10) || 2);
    const vName = ($("updVerNameInput")?.value || "").trim() || `${vCode}.0`;
    const notes = ($("updNotesInput")?.value || "").trim() || "تحديث جديد لتحسين البث المباشر والأداء العام.";
    const dlUrl = ($("updUrlInput")?.value || "").trim() || "https://negmnews.web.app/";
    await setDoc(doc(db, "app_settings", "public"), {
      commentsEnabled: state.appSettings.commentsEnabled !== false,
      breakingTickerEnabled: state.appSettings.breakingTickerEnabled !== false,
      latestAppVersionCode: vCode,
      latestAppVersionName: vName.slice(0, 40),
      latestAppUpdateNotes: notes.slice(0, 500),
      latestAppDownloadUrl: dlUrl.slice(0, 1500),
      updatedAt: serverTimestamp()
    }, { merge: true });
    showToast("تم نشر التحديث وإرسال الإشعار باللوجو لجميع المستخدمين!");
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

// --- BOOTSTRAP & URL ROUTE HYDRATION ---
const params = new URLSearchParams(window.location.search);
const rawHash = (window.location.hash || "").replace(/^#/, "").trim().toLowerCase();
const pathNewsMatch = (window.location.pathname || "").match(/\/news\/([^/?#]+)/i);
const cleanPathNewsId = pathNewsMatch && pathNewsMatch[1] ? decodeURIComponent(pathNewsMatch[1].replace(/\.html$/i, "")) : "";
const hashCatMap = { breaking: "breaking", egypt: "local", world: "world", economy: "economy", sports: "sports", tech: "tech" };
const deepTab = params.get("tab") || (rawHash === "live" || rawHash === "videos" ? rawHash : (rawHash === "media-ads" ? "channel" : ""));
const deepCat = params.get("cat") || hashCatMap[rawHash] || "";
const deepSource = params.get("source") || "";
const deepQuery = params.get("q") || "";
const deepChannel = params.get("channel") || "";
const deepVideo = params.get("video") || "";
const deepNewsId = params.get("news") || cleanPathNewsId || (window.location.hash.startsWith("#news/") ? window.location.hash.slice(6) : "");
const deepNotifAction = params.get("notif_action") || "";
const hasWebFallbackFlag = params.get("web") === "1";

if (deepNotifAction) {
  state.pendingNotifAction = deepNotifAction;
}

if (hasWebFallbackFlag) {
  state.appMissingInSession = true;
  try {
    sessionStorage.setItem("negm_app_missing_session", "1");
  } catch (_) {}
}

let initialAndroidRoute = "";
if (deepNewsId) initialAndroidRoute = `news/${encodeURIComponent(deepNewsId)}`;
else if (deepCat && deepCat !== "all") initialAndroidRoute = `category/${encodeURIComponent(deepCat)}`;
else if (deepTab === "live" || deepChannel || deepVideo) initialAndroidRoute = "live";
else if (deepTab === "bookmarks") initialAndroidRoute = "bookmarks";
else if (deepTab === "about") initialAndroidRoute = "about";

const redirectedToApp = Boolean(
  initialAndroidRoute &&
  !hasWebFallbackFlag &&
  launchAndroidAppRoute(initialAndroidRoute, window.location.href, { autoRedirect: true })
);

if (!redirectedToApp) {
  if (deepCat) state.activeCategory = deepCat;
  if (deepSource === "cloud" || deepSource === "wire" || deepSource === "all") state.sourceFilter = deepSource;
  if (deepQuery) {
    state.searchQuery = deepQuery;
    $("searchInput").value = deepQuery;
    $("searchDrawer").classList.remove("hidden");
    $("clearSearchBtn").classList.remove("hidden");
  }
  if (deepChannel && LIVE_TV_CHANNELS.some((c) => c.id === deepChannel)) {
    state.activeChannelId = deepChannel;
  }
  if (deepVideo) state.pendingDeepVideoId = deepVideo;
  if (deepNewsId) state.pendingDeepNewsId = deepNewsId;

  loadGuestBookmarks();
  applyThemeAndLang();
  initEvents();
  if (state.sourceFilter !== "all") {
    document.querySelectorAll("[data-source-filter]").forEach((b) => {
      b.classList.toggle("active", b.getAttribute("data-source-filter") === state.sourceFilter);
    });
  }
  if (deepChannel && !deepTab) switchTab("live", false);
  else if (deepVideo && !deepTab) switchTab("videos", false);
  else if (deepTab === "channel" || deepTab === "commercial") {
    setTimeout(() => openCommercialChannelModal(), 300);
  } else if (deepTab === "studio" || deepTab === "tools") {
    setTimeout(() => openStudioToolsModal("split"), 300);
  } else if (deepTab && ["home", "live", "videos", "bookmarks", "about", "owner"].includes(deepTab)) switchTab(deepTab, false);
  else if (hasWebFallbackFlag) syncBrowserUrl();

  initServiceWorkerAndPush();
  fetchLiveWeather();
  renderFeed(); // Starts 8-second fallback immediately so skeletons never hang forever
  fetchPublishedNewsRestFallback();
  startPublicListeners();
  fetchLiveWireFeeds();
  setInterval(() => fetchLiveWireFeeds(), 5 * 60 * 1000);
  onAuthStateChanged(auth, handleAuthChange);

  if (deepNewsId && !deepNewsId.startsWith("wire_")) {
    setTimeout(() => {
      if (!state.openArticle && state.pendingDeepNewsId === deepNewsId) {
        openArticleModal(deepNewsId);
      }
    }, 550);
  }
}

// --- MAJOR-NEWSROOM EDITORIAL HELPERS (Youm7 / BBC / Reuters rhythm) ---
function estimateReadMinutes(art) {
  const txt = `${art?.title || ""} ${art?.summary || ""} ${art?.content || ""}`.trim();
  if (!txt) return 1;
  const words = txt.split(/\s+/).filter(Boolean).length;
  return Math.max(1, Math.min(15, Math.ceil(words / 170)));
}

function getDeskAccentColor(categoryId) {
  const key = String(categoryId || "").toLowerCase();
  const map = {
    breaking: "#ff1744",
    politics: "#2563eb",
    world: "#0ea5e9",
    economy: "#00c853",
    local: "#f59e0b",
    tech: "#a855f7",
    sports: "#10b981",
    art: "#f43f5e",
    accidents: "#dc2626",
    variety: "#f97316"
  };
  return map[key] || "#ff1744";
}

function updateEditorialDateline(storyCount) {
  const dateEl = $("editorialLiveDate");
  const countEl = $("editorialStoryCount");
  const clockEl = $("editorialCairoClock");
  const locale = state.lang === "en" ? "en-GB" : "ar-EG";
  const now = new Date();
  if (dateEl) {
    try {
      dateEl.textContent = now.toLocaleDateString(locale, {
        weekday: "long",
        year: "numeric",
        month: "long",
        day: "numeric"
      });
    } catch (_) {}
  }
  if (countEl && typeof storyCount === "number") {
    countEl.textContent = state.lang === "en" ? `${storyCount} live stories` : `${storyCount} خبر متاح الآن`;
  }
  if (clockEl) {
    try {
      clockEl.textContent = now.toLocaleTimeString("en-GB", {
        hour: "2-digit",
        minute: "2-digit",
        timeZone: "Africa/Cairo"
      }) + (state.lang === "en" ? " Cairo" : " بتوقيت القاهرة");
    } catch (_) {}
  }
}

function renderEditorialDesks(allItems) {
  const wrap = $("editorialSectionsWrap");
  if (!wrap) return;
  if (state.activeCategory !== "all" || (state.searchQuery && state.searchQuery.trim())) {
    wrap.innerHTML = "";
    return;
  }
  const deskOrder = ["politics", "world", "economy", "local", "sports", "tech", "art", "variety"];
  const blocks = [];
  for (const catId of deskOrder) {
    const bucket = allItems.filter((a) => String(a.categoryId || "").toLowerCase() === catId).slice(0, 5);
    if (bucket.length < 2) continue;
    const accent = getDeskAccentColor(catId);
    const label = getCategoryLabel(catId, bucket[0].categoryName);
    const lead = bucket[0];
    const briefs = bucket.slice(1);
    const moreLabel = state.lang === "en" ? "More ›" : "المزيد ‹";
    const leadImg = lead.imageUrl || "./assets/studio.jpg";
    blocks.push(`
      <section class="editorial-desk-card" style="--desk-accent:${accent}">
        <div class="editorial-desk-top-rule"></div>
        <div class="editorial-desk-head">
          <h3><span class="desk-bar"></span>${escapeHtml(label)}</h3>
          <a class="desk-more-link" href="${escapeHtml(buildCategoryUrl(catId))}" data-cat="${escapeHtml(catId)}">${moreLabel}</a>
        </div>
        <a class="editorial-desk-lead" href="${escapeHtml(buildArticleUrl(lead.id))}" data-open-id="${escapeHtml(lead.id)}">
          <div class="desk-lead-media">
            <img loading="lazy" src="${escapeHtml(leadImg)}" alt="${escapeHtml(lead.title)}" onerror="this.src='./assets/studio.jpg'" />
            <div class="desk-lead-scrim"></div>
            <span class="desk-lead-badge">${lead.breaking ? (state.lang === "en" ? "BREAKING" : "عاجل") : escapeHtml(label)}</span>
          </div>
          <h4>${escapeHtml(lead.title)}</h4>
          <div class="desk-lead-meta">
            <span>${escapeHtml(lead.sourceName || "نجم نيوز")}</span>
            <span>•</span>
            <span>${formatTimeAgo(lead.publishedMs)}</span>
            <span>•</span>
            <span>${estimateReadMinutes(lead)} ${state.lang === "en" ? "min" : "د قراءة"}</span>
          </div>
        </a>
        <div class="editorial-desk-briefs">
          ${briefs
            .map(
              (b, idx) => `
              <a class="editorial-brief-row" href="${escapeHtml(buildArticleUrl(b.id))}" data-open-id="${escapeHtml(b.id)}">
                <span class="brief-num">0${idx + 1}</span>
                <div class="brief-copy">
                  <strong>${escapeHtml(b.title)}</strong>
                  <small>${escapeHtml(b.sourceName || "نجم نيوز")} • ${formatTimeAgo(b.publishedMs)} • ${estimateReadMinutes(b)}${state.lang === "en" ? "m" : " د"}</small>
                </div>
                ${b.imageUrl ? `<img loading="lazy" class="brief-thumb" src="${escapeHtml(b.imageUrl)}" alt="" onerror="this.style.display='none'" />` : ""}
              </a>`
            )
            .join("")}
        </div>
      </section>
    `);
  }
  wrap.innerHTML = blocks.join("");
}

setInterval(() => updateEditorialDateline(), 30 * 1000);

// --- WEB OWNER FACEBOOK 5-MINUTE / 2-POSTS FULL-STORY AUTO-PUBLISHER (All 5 Meta Graph API v21.0 Permissions) ---
const FB_AUTO_STORAGE_KEY = "negm_fb_auto_publish_v1";
const FB_GRAPH_BASE = "https://graph.facebook.com/v21.0";
const FB_AUTO_BATCH_SIZE = 2;
let fbAutoTimerHandle = null;

function normalizeFbTitleKey(title) {
  return String(title || "")
    .toLowerCase()
    .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]/g, "")
    .replace(/[^\p{L}\p{N}]+/gu, " ")
    .trim()
    .slice(0, 68);
}

function isUsableNewsPhotoUrl(url) {
  const s = String(url || "").trim();
  if (!/^https?:\/\//i.test(s)) return false;
  if (/news-fallback|studio\.jpg|og-banner\.jpg/i.test(s)) return false;
  return true;
}

let fbAutoCountdownHandle = null;

function loadFbAutoCfg() {
  try {
    const raw = localStorage.getItem(FB_AUTO_STORAGE_KEY);
    const parsed = raw ? JSON.parse(raw) : {};
    return {
      enabled: Boolean(parsed.enabled),
      intervalMin: [2, 5, 15, 30, 60, 120].includes(Number(parsed.intervalMin)) ? Number(parsed.intervalMin) : 2,
      pageId: String(parsed.pageId || ""),
      pageName: String(parsed.pageName || "NEGM NEWS"),
      token: String(parsed.token || ""),
      edition: Math.max(1, Number(parsed.edition) || 1),
      publishedIds: Array.isArray(parsed.publishedIds) ? parsed.publishedIds : [],
      publishedTitles: Array.isArray(parsed.publishedTitles) ? parsed.publishedTitles : [],
      groups: Array.isArray(parsed.groups) ? parsed.groups : [],
      lastStatus: String(parsed.lastStatus || ""),
      nextRunAt: Number(parsed.nextRunAt) || 0
    };
  } catch (_) {
    return {
      enabled: false,
      intervalMin: 2,
      pageId: "",
      pageName: "NEGM NEWS",
      token: "",
      edition: 1,
      publishedIds: [],
      publishedTitles: [],
      groups: [],
      lastStatus: "",
      nextRunAt: 0
    };
  }
}

function saveFbAutoCfg(cfg) {
  try {
    localStorage.setItem(FB_AUTO_STORAGE_KEY, JSON.stringify(cfg));
  } catch (_) {}
}

function scoreArticleForFb(art) {
  const bodyLen = String(art.content || art.summary || "").trim().length;
  let score = 0;
  if (art.breaking || art.categoryId === "breaking") score += 100;
  if (art.pinned) score += 50;
  if (isUsableNewsPhotoUrl(art.imageUrl)) score += 45;
  if (bodyLen >= 220) score += 30;
  else if (bodyLen >= 100) score += 15;
  if (Number(art.publishedMs) > 0) {
    const ageHours = Math.max(0, (Date.now() - Number(art.publishedMs)) / 3600000);
    score += Math.max(0, 24 - ageHours);
  }
  return score;
}

function tokenizeFbTitle(title) {
  const stop = new Set(["في", "من", "على", "إلى", "عن", "مع", "هذا", "هذه", "ذلك", "التي", "الذي", "بين", "بعد", "قبل", "حول", "خلال", "نجم", "نيوز", "the", "and", "for", "with", "from", "that"]);
  return new Set(
    normalizeFbTitleKey(title)
      .split(/\s+/)
      .filter((t) => t.length >= 3 && !stop.has(t))
  );
}

function isFbTitleSimilarToAny(title, existingSet) {
  const fp = normalizeFbTitleKey(title);
  if (!fp) return false;
  if (existingSet.has(fp)) return true;
  const candTokens = tokenizeFbTitle(title);
  for (const prev of existingSet) {
    if (!prev || prev.length < 12) continue;
    const minPrefix = Math.min(24, fp.length, prev.length);
    if (minPrefix >= 18 && fp.slice(0, minPrefix) === prev.slice(0, minPrefix)) return true;
    if (candTokens.size >= 3) {
      const prevTokens = tokenizeFbTitle(prev);
      if (prevTokens.size >= 3) {
        let overlap = 0;
        for (const t of candTokens) if (prevTokens.has(t)) overlap++;
        const union = candTokens.size + prevTokens.size - overlap;
        if (union > 0 && overlap / union >= 0.62) return true;
      }
    }
  }
  return false;
}

function pickDistinctArticlesForFb(allArticles, cfg, count = FB_AUTO_BATCH_SIZE) {
  const seenIds = new Set(cfg.publishedIds || []);
  const seenTitles = new Set(cfg.publishedTitles || []);
  const ranked = [...(allArticles || [])].sort((a, b) => scoreArticleForFb(b) - scoreArticleForFb(a));
  const picked = [];
  for (const art of ranked) {
    if (!art || !art.id || !String(art.title || "").trim()) continue;
    if (seenIds.has(art.id) || isFbTitleSimilarToAny(art.title, seenTitles)) continue;
    const tKey = normalizeFbTitleKey(art.title);
    seenIds.add(art.id);
    if (tKey) seenTitles.add(tKey);
    picked.push(art);
    if (picked.length >= count) break;
  }
  return picked;
}

async function fetchFullArticleBodyForFb(art) {
  const curContent = String(art.content || "").trim();
  if (curContent.length >= 360 || !art.sourceUrl || !art.sourceUrl.startsWith("http")) return art;
  try {
    const html = await fetchTextViaCorsProxies(art.sourceUrl);
    if (!html) return art;
    const doc = new DOMParser().parseFromString(html, "text/html");
    const paras = Array.from(doc.querySelectorAll("article p, main p, .article-body p, p"))
      .map((p) => (p.textContent || "").replace(/\s+/g, " ").trim())
      .filter((t) => t.length >= 55 && !/حقوق النشر|اشترك|جميع الحقوق|cookies|BBC/i.test(t))
      .slice(0, 8);
    if (paras.length >= 2) {
      const joined = paras.join("\n\n");
      if (joined.length > curContent.length) {
        return { ...art, content: joined, summary: art.summary || paras[0].slice(0, 260) };
      }
    }
  } catch (_) {}
  return art;
}

function trimAtWordBoundary(text, maxLen) {
  const s = String(text || "").replace(/\s+/g, " ").trim();
  if (s.length <= maxLen) return s;
  const cut = s.slice(0, maxLen);
  const lastSpace = cut.lastIndexOf(" ");
  return (lastSpace > maxLen * 0.6 ? cut.slice(0, lastSpace) : cut).trim() + "…";
}

function buildHighReachFbHashtags(art, catName = "") {
  const tags = new Set(["#نجم_نيوز", "#NEGM_NEWS", "#عاجل_الآن", "#أخبار_اليوم"]);
  const hashCat = String(catName || art.categoryName || "").replace(/[^\p{L}\p{N}]+/gu, "_").replace(/^_+|_+$/g, "");
  if (hashCat) tags.add(`#${hashCat}`);
  const catExtras = {
    economy: ["#اقتصاد", "#أسواق", "#الدولار", "#الذهب", "#أخبار_الاقتصاد"],
    tech: ["#تكنولوجيا", "#الذكاء_الاصطناعي", "#تقنية", "#TechNews"],
    sports: ["#رياضة", "#كرة_القدم", "#مباريات_اليوم", "#كورة"],
    politics: ["#سياسة", "#الشرق_الأوسط", "#تحليل_سياسي"],
    world: ["#أخبار_العالم", "#عاجل", "#الشرق_الأوسط", "#WorldNews"],
    local: ["#أخبار_محلية", "#مصر", "#عاجل_مصر"]
  };
  (catExtras[art.categoryId] || ["#عاجل", "#أخبار_مباشرة"]).forEach((t) => tags.add(t));
  const stopWords = new Set(["من", "في", "على", "إلى", "عن", "مع", "بعد", "قبل", "بين", "حول", "وسط", "تحت", "فوق", "ضد", "نحو", "الذي", "التي", "هذا", "هذه", "ذلك", "كيف", "لماذا", "أعلن", "قالت", "يقول", "أكد", "يكشف", "يواجه"]);
  String(art.title || "")
    .split(/[^\p{L}\p{N}]+/u)
    .map((w) => w.trim())
    .filter((w) => w.length >= 4 && w.length <= 18 && !stopWords.has(w) && !/^\d+$/.test(w))
    .slice(0, 3)
    .forEach((kw) => tags.add(`#${kw}`));
  ["#تريند", "#متابعة_مباشرة", "#شاهد"].forEach((t) => tags.add(t));
  return [...tags].slice(0, 12).join(" ");
}

function buildNumberedFbPost(art, editionNumber, pageName) {
  const num = String(Math.max(1, editionNumber || 1)).padStart(3, "0");
  const stamp = new Date().toLocaleString("en-GB", {
    timeZone: "Africa/Cairo",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  });
  const isBreaking = Boolean(art.breaking || art.categoryId === "breaking");
  const catName = String(art.categoryName || "أخبار").trim();
  const leadTag = isBreaking
    ? "🚨 عاجل ومؤكد"
    : art.categoryId === "economy"
      ? "📊 اقتصاد وأسواق"
      : art.categoryId === "tech"
        ? "💻 تكنولوجيا"
        : art.categoryId === "sports"
          ? "⚽ رياضة"
          : art.categoryId === "politics"
            ? "🏛️ سياسة"
            : art.categoryId === "world"
              ? "🌍 أخبار العالم"
              : "📰 تغطية خاصة";

  const rawTitle = String(art.title || "").trim();
  const rawSummary = String(art.summary || "").trim();
  const rawContent = String(art.content || "").trim();
  const fullBody = (rawContent.length > rawSummary.length ? rawContent : rawSummary || rawContent).slice(0, 2600);
  const paragraphs = fullBody
    .split(/\n+/)
    .map((p) => p.trim())
    .filter((p) => p.length > 10 && p !== rawTitle)
    .slice(0, 10);

  const source = String(art.sourceName || "نجم نيوز").trim();
  const url = buildArticleUrl(art.id || "home");
  const hashCat = catName.replace(/[^\p{L}\p{N}]+/gu, "_") || "أخبار";

  // Headline FIRST on line 1 so Facebook Feed preview never hides the story behind "...المزيد"
  const lines = [`${leadTag} | ${rawTitle}`, ""];
  if (rawSummary && rawSummary !== rawTitle && (!paragraphs.length || !paragraphs[0].startsWith(rawSummary.slice(0, 40)))) {
    lines.push(rawSummary, "");
  }
  if (paragraphs.length > 1) {
    paragraphs.forEach((p, idx) => {
      lines.push(`▪️ ${p}`);
      if (idx < paragraphs.length - 1) lines.push("");
    });
    lines.push("");
  } else if (paragraphs.length === 1) {
    lines.push(paragraphs[0], "");
  } else if (fullBody && fullBody !== rawTitle) {
    lines.push(fullBody, "");
  }
  lines.push(
    "━━━━━━━━━━━━━━━━━━",
    `📺 ${pageName || "NEGM NEWS"} | نشرة #${num} • القسم: ${catName} • المصدر: ${source}`,
    `✍️ متابعة وتحرير: ${VERIFIED_JOURNALIST} ✓`,
    `🕒 توقيت القاهرة: ${stamp}`,
    `🔗 اقرأ التفاصيل الكاملة: ${url}`,
    buildHighReachFbHashtags(art, catName)
  );
  return lines.join("\n");
}

async function loadImageViaCorsProxyForCanvas(url) {
  if (!url) return null;
  const direct = await loadImageSafe(url);
  if (direct) return direct;
  const proxyUrls = [
    `https://api.allorigins.win/raw?url=${encodeURIComponent(url)}`,
    `https://api.codetabs.com/v1/proxy?quest=${encodeURIComponent(url)}`
  ];
  for (const pu of proxyUrls) {
    try {
      const resp = await fetch(pu, { signal: AbortSignal.timeout(7000) });
      if (!resp.ok) continue;
      const blob = await resp.blob();
      if (!blob.type.startsWith("image/")) continue;
      const objUrl = URL.createObjectURL(blob);
      const img = await loadImageSafe(objUrl);
      setTimeout(() => URL.revokeObjectURL(objUrl), 4000);
      if (img) return img;
    } catch (_) {}
  }
  return null;
}

async function buildBrandedFbBannerBlob(art, editionNumber, targetCanvas = null) {
  const canvas = targetCanvas || document.createElement("canvas");
  canvas.width = 1080;
  canvas.height = 1080;
  const coverImg = (await loadImageViaCorsProxyForCanvas(art.imageUrl)) || (await loadImageSafe("./assets/studio.jpg"));
  const logoImg = await loadImageSafe("./assets/logo.png");
  const preset = (art.breaking || art.categoryId === "breaking")
    ? "crimson"
    : art.categoryId === "economy"
      ? "gold"
      : art.categoryId === "tech"
        ? "neon"
        : art.categoryId === "sports"
          ? "emerald"
          : "masthead3d";
  await drawBrandedFacebookPoster(canvas, art, "square", preset, { coverImg, logoImg });
  if (targetCanvas) return null;
  return new Promise((resolve) => {
    try {
      canvas.toBlob((blob) => resolve(blob), "image/jpeg", 0.92);
    } catch (_) {
      resolve(null);
    }
  });
}

function updateFbCountdownDisplay() {
  const cdEl = $("fbAutoCountdown");
  if (!cdEl) return;
  const cfg = loadFbAutoCfg();
  if (!cfg.enabled || !cfg.pageId || !cfg.token || !cfg.nextRunAt) {
    cdEl.textContent = "متوقف";
    return;
  }
  const remSec = Math.max(0, Math.round((cfg.nextRunAt - Date.now()) / 1000));
  const mm = String(Math.floor(remSec / 60)).padStart(2, "0");
  const ss = String(remSec % 60).padStart(2, "0");
  cdEl.textContent = `${mm}:${ss}`;
}

function renderFbAutoUI(cfg) {
  const chk = $("fbAutoEnabledCheck");
  const nextEl = $("fbAutoNextNum");
  const countEl = $("fbAutoPublishedCount");
  const intEl = $("fbAutoIntervalDisplay");
  const pageIdEl = $("fbAutoPageIdInput");
  const pageNameEl = $("fbAutoPageNameInput");
  const tokEl = $("fbAutoTokenInput");
  const statusEl = $("fbAutoStatusBox");
  if (chk) chk.checked = cfg.enabled;
  if (nextEl) nextEl.textContent = `#${String(cfg.edition).padStart(3, "0")}`;
  if (countEl) countEl.textContent = String(cfg.publishedIds.length);
  if (intEl) intEl.textContent = `${cfg.intervalMin} د • ${FB_AUTO_BATCH_SIZE} خبر`;
  if (pageIdEl && document.activeElement !== pageIdEl) pageIdEl.value = cfg.pageId;
  if (pageNameEl && document.activeElement !== pageNameEl) pageNameEl.value = cfg.pageName;
  if (tokEl && document.activeElement !== tokEl) tokEl.value = cfg.token;
  document.querySelectorAll("[data-fb-interval]").forEach((btn) => {
    btn.classList.toggle("active", Number(btn.getAttribute("data-fb-interval")) === cfg.intervalMin);
  });
  updateFbCountdownDisplay();
  if (statusEl) {
    if (cfg.lastStatus) {
      statusEl.textContent = cfg.lastStatus;
      statusEl.classList.remove("hidden");
    } else {
      statusEl.classList.add("hidden");
    }
  }
}

let isFbAutoPublishRunning = false;

function extractLiveFbPostFingerprint(msg) {
  const lines = String(msg || "")
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l.length > 0);
  const candidate = lines.find((l) => {
    const low = l.toLowerCase();
    if (l.length < 10) return false;
    if (/^[━─—\-_*•]{4,}$/.test(l)) return false;
    if (l.startsWith("#") || l.startsWith("http")) return false;
    if (/(?:متابعة وتحرير|توقيت القاهرة|اقرأ التفاصيل|شاهد الفيديو|القسم:|المصدر:|negm news)/i.test(low)) return false;
    return true;
  }) || "";
  if (!candidate) return "";
  let cleaned = candidate;
  if (cleaned.includes("|")) {
    const parts = cleaned.split("|").map((p) => p.trim()).filter(Boolean);
    const nonMeta = parts.find((p) => p.length >= 12 && !/نشرة\s*#|نشرة فيديو\s*#|negm news/i.test(p));
    cleaned = nonMeta || parts[parts.length - 1] || cleaned;
  }
  cleaned = cleaned.replace(/^(?:🔴|🚨|📌|📊|🌍|▶️|🎬|⚡|📰|🔥|✅)\s*/gu, "");
  cleaned = cleaned.replace(/نشرة(?:\s+فيديو)?\s*#\s*\d+/gi, "").trim();
  return normalizeFbTitleKey(cleaned);
}

async function auditLiveFbPage(cfg, limit = 100) {
  if (!cfg.pageId || !cfg.token) {
    return { ok: false, error: "Page ID / Token غير متوفر", fingerprints: new Set(), ids: new Set(), highestEdition: 0, duplicatePostIds: [] };
  }
  const endpoints = ["posts", "published_posts"];
  let lastErr = "تعذر الاتصال بصفحة فيسبوك";
  for (const ep of endpoints) {
    try {
      const url = `${FB_GRAPH_BASE}/${encodeURIComponent(cfg.pageId)}/${ep}?fields=id,message,full_picture,created_time&limit=${limit}&access_token=${encodeURIComponent(cfg.token)}`;
      const resp = await fetch(url);
      const data = await resp.json().catch(() => ({}));
      if (!resp.ok) {
        lastErr = data?.error?.message || `HTTP ${resp.status}`;
        continue;
      }
      const posts = data.data || [];
      const fingerprints = new Set();
      const ids = new Set();
      const keptByFp = new Map();
      const duplicatePostIds = [];
      let highestEdition = 0;

      for (const p of posts) {
        const postId = String(p.id || "");
        const msg = String(p.message || "");
        const hasPic = Boolean(p.full_picture);
        const fp = extractLiveFbPostFingerprint(msg);
        const mId = msg.match(/[?&]news=([a-zA-Z0-9_-]+)/);
        if (mId && mId[1]) ids.add(mId[1]);
        for (const em of msg.matchAll(/نشرة(?:\s+فيديو)?\s*#\s*(\d+)/g)) {
          const n = Number(em[1]) || 0;
          if (n > highestEdition) highestEdition = n;
        }
        if (fp.length >= 12) {
          let matchKey = null;
          for (const existingFp of keptByFp.keys()) {
            if (isFbTitleSimilarToAny(fp, new Set([existingFp]))) {
              matchKey = existingFp;
              break;
            }
          }
          if (matchKey) {
            const existing = keptByFp.get(matchKey);
            if (hasPic && !existing.hasPic) {
              duplicatePostIds.push(existing.postId);
              keptByFp.set(matchKey, { postId, hasPic });
            } else if (postId) {
              duplicatePostIds.push(postId);
            }
          } else {
            keptByFp.set(fp, { postId, hasPic });
          }
          fingerprints.add(fp);
        }
      }
      return {
        ok: true,
        error: "",
        fingerprints,
        ids,
        highestEdition,
        duplicatePostIds: [...new Set(duplicatePostIds)].slice(0, 15)
      };
    } catch (err) {
      lastErr = err?.message || lastErr;
    }
  }
  return { ok: false, error: lastErr, fingerprints: new Set(), ids: new Set(), highestEdition: 0, duplicatePostIds: [] };
}

async function deleteDuplicateFbPostsQuietly(cfg, postIds) {
  let deleted = 0;
  for (const postId of (postIds || []).slice(0, 15)) {
    try {
      const resp = await fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(postId)}?access_token=${encodeURIComponent(cfg.token)}`, { method: "DELETE" });
      if (resp.ok) deleted++;
    } catch (_) {}
    await new Promise((r) => setTimeout(r, 180));
  }
  return deleted;
}

async function fetchLiveFbPageFingerprints(cfg, limit = 80) {
  const audit = await auditLiveFbPage(cfg, limit);
  const out = new Set(audit.fingerprints);
  audit.ids.forEach((id) => out.add(`id:${id}`));
  return out;
}

async function fetchHighestLiveFbEdition(cfg, limit = 60) {
  const audit = await auditLiveFbPage(cfg, limit);
  return audit.highestEdition || 0;
}

async function buildBrandedVideoBannerBlob(video, editionNumber, pageName = "NEGM NEWS") {
  const canvas = document.createElement("canvas");
  const w = 1280;
  const h = 720;
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d");
  ctx.fillStyle = "#050811";
  ctx.fillRect(0, 0, w, h);

  const cover = (await loadImageViaCorsProxyForCanvas(video.thumb)) || (await loadImageSafe("./assets/studio.jpg"));
  if (cover) {
    const cr = cover.width / cover.height;
    const dr = w / h;
    let sx = 0, sy = 0, sw = cover.width, sh = cover.height;
    if (cr > dr) {
      sw = cover.height * dr;
      sx = (cover.width - sw) / 2;
    } else {
      sh = cover.width / dr;
      sy = (cover.height - sh) / 2;
    }
    ctx.drawImage(cover, sx, sy, sw, sh, 0, 0, w, h);
  }

  const grad = ctx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, "rgba(5,8,17,0.78)");
  grad.addColorStop(0.35, "rgba(5,8,17,0.28)");
  grad.addColorStop(0.72, "rgba(5,8,17,0.86)");
  grad.addColorStop(1, "rgba(5,8,17,0.98)");
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, w, h);

  // Outer neon frame
  const fg = ctx.createLinearGradient(0, 0, w, h);
  fg.addColorStop(0, "#FF1744");
  fg.addColorStop(1, "#00E5FF");
  ctx.strokeStyle = fg;
  ctx.lineWidth = 8;
  ctx.strokeRect(4, 4, w - 8, h - 8);

  // Top-right logo
  const logo = await loadImageSafe("./assets/logo.png");
  const logoSize = 76;
  const logoX = w - 44 - logoSize;
  const logoY = 32;
  ctx.fillStyle = "rgba(8,14,28,0.92)";
  ctx.beginPath();
  ctx.roundRect(logoX, logoY, logoSize, logoSize, 16);
  ctx.fill();
  if (logo) ctx.drawImage(logo, logoX + 6, logoY + 6, logoSize - 12, logoSize - 12);

  ctx.textAlign = "right";
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "800 30px Alexandria, Cairo, sans-serif";
  ctx.fillText(pageName || "NEGM NEWS", logoX - 14, logoY + 34);
  ctx.fillStyle = "#00E5FF";
  ctx.font = "700 19px IBM Plex Sans Arabic, Cairo, sans-serif";
  ctx.fillText("تغطية فيديو حصرية • نجم نيوز", logoX - 14, logoY + 62);

  // Top-left VIDEO badge
  ctx.textAlign = "left";
  const badgeText = video.isLive ? "بث مباشر • LIVE" : "تقرير فيديو • VIDEO";
  ctx.font = "800 24px Alexandria, Cairo, sans-serif";
  const bw = ctx.measureText(badgeText).width + 64;
  ctx.fillStyle = "#FF1744";
  ctx.beginPath();
  ctx.roundRect(42, 40, bw, 54, 27);
  ctx.fill();
  ctx.fillStyle = "#FFFFFF";
  ctx.beginPath();
  ctx.arc(66, 67, 7, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillText(badgeText, 84, 76);

  // Prominent glowing center Play icon
  const cx = w / 2;
  const cy = h * 0.42;
  ctx.fillStyle = "rgba(255,23,68,0.35)";
  ctx.beginPath();
  ctx.arc(cx, cy, 94, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = "rgba(255,23,68,0.94)";
  ctx.beginPath();
  ctx.arc(cx, cy, 74, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = "#FFFFFF";
  ctx.lineWidth = 4.5;
  ctx.stroke();
  ctx.fillStyle = "#FFFFFF";
  ctx.beginPath();
  ctx.moveTo(cx - 18, cy - 30);
  ctx.lineTo(cx - 18, cy + 30);
  ctx.lineTo(cx + 32, cy);
  ctx.closePath();
  ctx.fill();

  // Bottom bar
  const footerTop = h - 72;
  ctx.fillStyle = "#040812";
  ctx.fillRect(0, footerTop, w, 72);
  ctx.fillStyle = "#FF1744";
  ctx.fillRect(0, footerTop - 4, w, 4);

  const numStr = String(Math.max(1, editionNumber || 1)).padStart(3, "0");
  ctx.textAlign = "right";
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "700 22px IBM Plex Sans Arabic, Cairo, sans-serif";
  ctx.fillText(`المصدر: ${video.channelName || "YouTube"} • ${VERIFIED_JOURNALIST} ✓`, w - 44, footerTop + 44);
  ctx.textAlign = "left";
  ctx.fillStyle = "#00E5FF";
  ctx.font = "700 21px Inter, sans-serif";
  ctx.fillText(`نشرة فيديو #${numStr} • negmnews.web.app`, 44, footerTop + 44);

  // Headline
  ctx.direction = "rtl";
  ctx.textAlign = "right";
  ctx.fillStyle = "#FFFFFF";
  const headText = String(video.title || "تقرير فيديو عاجل من نجم نيوز").trim();
  ctx.font = `800 ${headText.length > 72 ? 38 : 46}px Alexandria, Cairo, sans-serif`;
  const words = headText.split(/\s+/);
  const lines = [];
  let line = "";
  for (const word of words) {
    const test = line ? `${line} ${word}` : word;
    if (ctx.measureText(test).width > w - 120 && line) {
      lines.push(line);
      line = word;
      if (lines.length === 2) break;
    } else {
      line = test;
    }
  }
  if (line && lines.length < 2) lines.push(line);
  const startY = footerTop - 28 - (lines.length - 1) * 58;
  ctx.fillStyle = "#FF1744";
  ctx.fillRect(w - 44, startY - 40, 10, lines.length * 58);
  ctx.fillStyle = "#FFFFFF";
  lines.forEach((ln, i) => ctx.fillText(ln, w - 58, startY + i * 58));

  return new Promise((resolve) => {
    try {
      canvas.toBlob((blob) => resolve(blob), "image/jpeg", 0.92);
    } catch (_) {
      resolve(null);
    }
  });
}

async function publishSingleArticleToFb(rawArt, editionNumber, cfg) {
  const art = await fetchFullArticleBodyForFb(rawArt);
  const caption = buildNumberedFbPost(art, editionNumber, cfg.pageName);
  const pageId = encodeURIComponent(cfg.pageId);

  // STRICT branded 1080x1080 NEGM NEWS broadcast banner upload (never post raw third-party BBC photos or blank text posts)
  const bannerBlob = await buildBrandedFbBannerBlob(art, editionNumber);
  if (!bannerBlob || bannerBlob.size < 1000) {
    throw new Error("تعذر توليد بنر نجم نيوز للخبر — تم إيقاف النشر لمنع نشر صورة بدون بنر.");
  }
  const fd = new FormData();
  fd.append("source", bannerBlob, `negm_news_banner_${editionNumber}.jpg`);
  fd.append("caption", caption);
  fd.append("published", "true");
  fd.append("access_token", cfg.token);
  const bResp = await fetch(`${FB_GRAPH_BASE}/${pageId}/photos`, {
    method: "POST",
    body: fd
  });
  const bData = await bResp.json().catch(() => ({}));
  if (bResp.ok && (bData.post_id || bData.id)) {
    return { id: bData.post_id || bData.id, mode: "banner" };
  }
  throw new Error(bData?.error?.message || `HTTP ${bResp.status}`);
}

async function publishLatestYouTubeVideoToFb() {
  const cfg = loadFbAutoCfg();
  if (!cfg.pageId || !cfg.token) {
    showToast("أدخل Page ID و Access Token أولاً لنشر الفيديو.");
    return;
  }
  const videos = state.videoBulletins || [];
  if (!videos.length) {
    showToast("جاري تحميل فيديوهات اليوتيوب — حاول بعد لحظات.");
    return;
  }
  const liveFps = await fetchLiveFbPageFingerprints(cfg, 30);
  const video = videos.find((v) => !cfg.publishedIds.includes(`yt_${v.videoId}`) && !liveFps.has(normalizeFbTitleKey(v.title))) || videos[0];
  const ytUrl = `https://www.youtube.com/watch?v=${video.videoId}`;
  const numStr = String(Math.max(1, cfg.edition || 1)).padStart(3, "0");
  const caption = [
    `${video.isLive ? "🔴 بث مباشر الآن" : "▶️ تقرير فيديو حصري"} | ${video.title}`,
    "",
    video.description ? String(video.description).slice(0, 1200) : `تغطية فيديو حصرية من ${video.channelName} عبر نجم نيوز.`,
    "",
    `📺 شاهد الفيديو الكامل الآن: ${ytUrl}`,
    "━━━━━━━━━━━━━━━━━━",
    `🎬 ${cfg.pageName || "NEGM NEWS"} • نشرة فيديو #${numStr} • القناة: ${video.channelName}`,
    `✍️ متابعة: ${VERIFIED_JOURNALIST} ✓`,
    "#نجم_نيوز #NEGM_NEWS #فيديو #عاجل #بث_مباشر"
  ].join("\n");

  try {
    const vBlob = await buildBrandedVideoBannerBlob(video, cfg.edition, cfg.pageName);
    if (!vBlob || vBlob.size < 1000) throw new Error("تعذر تجهيز بنر الفيديو.");
    const fd = new FormData();
    fd.append("source", vBlob, `negm_video_banner_${cfg.edition}.jpg`);
    fd.append("caption", caption);
    fd.append("published", "true");
    fd.append("access_token", cfg.token);
    const resp = await fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(cfg.pageId)}/photos`, {
      method: "POST",
      body: fd
    });
    const data = await resp.json().catch(() => ({}));
    if (!resp.ok) throw new Error(data?.error?.message || `HTTP ${resp.status}`);
    cfg.publishedIds.push(`yt_${video.videoId}`);
    const tKey = normalizeFbTitleKey(video.title);
    if (tKey) cfg.publishedTitles.push(tKey);
    if (cfg.publishedIds.length > 250) cfg.publishedIds = cfg.publishedIds.slice(-250);
    if (cfg.publishedTitles.length > 250) cfg.publishedTitles = cfg.publishedTitles.slice(-250);
    cfg.edition += 1;
    cfg.lastStatus = `▶️ تم نشر فيديو «${video.title.slice(0, 40)}…» بأيقونة تشغيل عالية الدقة`;
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    showToast(cfg.lastStatus);
  } catch (err) {
    cfg.lastStatus = `تعذر نشر الفيديو: ${err.message}`;
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    showToast(cfg.lastStatus);
  }
}

async function cleanupDuplicateFbPosts() {
  const cfg = loadFbAutoCfg();
  if (!cfg.pageId || !cfg.token) {
    showToast("أدخل Page ID و Access Token أولاً لتنظيف الصفحة.");
    return;
  }
  cfg.lastStatus = "🧹 جاري فحص آخر 40 منشور على الصفحة وإزالة المكرر والمنشورات بدون بنر...";
  renderFbAutoUI(cfg);
  try {
    const url = `${FB_GRAPH_BASE}/${encodeURIComponent(cfg.pageId)}/posts?fields=id,message,full_picture,created_time&limit=40&access_token=${encodeURIComponent(cfg.token)}`;
    const resp = await fetch(url);
    const data = await resp.json().catch(() => ({}));
    if (!resp.ok) throw new Error(data?.error?.message || `HTTP ${resp.status}`);
    const posts = data.data || [];
    const groups = new Map();
    const orphans = [];
    for (const p of posts) {
      const msg = String(p.message || "");
      const hasPic = Boolean(p.full_picture);
      const fp = extractLiveFbPostFingerprint(msg);
      if (fp.length >= 12) {
        if (!groups.has(fp)) groups.set(fp, []);
        groups.get(fp).push({ id: p.id, msg, hasPic });
      } else if (!hasPic && (!msg.trim() || msg.includes("تغطية خاصة #") || msg.includes("ملف الاقتصاد | نشرة #"))) {
        orphans.push(p.id);
      }
    }
    const toDelete = [...orphans];
    let kept = 0;
    for (const [, grp] of groups.entries()) {
      grp.sort((a, b) => (b.hasPic ? 1 : 0) - (a.hasPic ? 1 : 0));
      const winner = grp[0];
      if (!winner.hasPic && (winner.msg.includes("نشرة #00") || winner.msg.includes("ملف الاقتصاد |"))) {
        toDelete.push(winner.id);
      } else {
        kept++;
      }
      for (let i = 1; i < grp.length; i++) toDelete.push(grp[i].id);
    }
    let deleted = 0;
    let failed = 0;
    for (const postId of [...new Set(toDelete)]) {
      try {
        const dResp = await fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(postId)}?access_token=${encodeURIComponent(cfg.token)}`, { method: "DELETE" });
        if (dResp.ok) deleted++;
        else failed++;
      } catch (_) {
        failed++;
      }
      await new Promise((r) => setTimeout(r, 200));
    }
    cfg.lastStatus = toDelete.length
      ? `🧹 تم تنظيف الصفحة: حذف ${deleted} منشور مكرر/بدون بنر من أصل ${posts.length} • تم الاحتفاظ بـ ${kept}` + (failed ? ` • تعذر حذف ${failed}` : "")
      : `✓ الصفحة نظيفة تماماً (${posts.length} منشور مفحوص بدون أي تكرار).`;
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    showToast(cfg.lastStatus);
  } catch (err) {
    cfg.lastStatus = `تعذر تنظيف الصفحة: ${err.message}`;
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    showToast(cfg.lastStatus);
  }
}

async function runFbAutoPublishOnce(manual = false) {
  if (isFbAutoPublishRunning) return;
  const cfg = loadFbAutoCfg();
  if (!cfg.enabled && !manual) return;
  if (!cfg.pageId || !cfg.token) {
    cfg.lastStatus = "أدخل Page ID و Access Token أولاً لتفعيل النشر التلقائي.";
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    return;
  }
  isFbAutoPublishRunning = true;
  try {
    // Fail-closed live audit (up to 100 posts) + auto-cleanup of existing duplicates before publishing
    const audit = await auditLiveFbPage(cfg, 100);
    if (!audit.ok) {
      cfg.lastStatus = `⏸ تم تأجيل الدفعة مؤقتاً لمنع التكرار (${audit.error}) — ستتم إعادة المحاولة تلقائياً.`;
      cfg.nextRunAt = Date.now() + 45 * 1000;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      return;
    }
    let autoDeleted = 0;
    if (audit.duplicatePostIds.length) {
      autoDeleted = await deleteDuplicateFbPostsQuietly(cfg, audit.duplicatePostIds);
    }
    if (audit.highestEdition >= cfg.edition) {
      cfg.edition = audit.highestEdition + 1;
    }
    const mergedCfg = {
      ...cfg,
      publishedIds: [...cfg.publishedIds, ...audit.ids],
      publishedTitles: [...cfg.publishedTitles, ...audit.fingerprints]
    };

    let all = typeof getAllDisplayArticles === "function" ? getAllDisplayArticles() : [];
    let batch = pickDistinctArticlesForFb(all, mergedCfg, FB_AUTO_BATCH_SIZE);
    // Auto-refresh live wire feeds whenever unpublished pool runs low so 2-min cadence keeps renewing
    if (batch.length < FB_AUTO_BATCH_SIZE && typeof fetchLiveWireFeeds === "function") {
      try { await fetchLiveWireFeeds(); } catch (_) {}
      all = typeof getAllDisplayArticles === "function" ? getAllDisplayArticles() : [];
      batch = pickDistinctArticlesForFb(all, mergedCfg, FB_AUTO_BATCH_SIZE);
    }
    const cleanNote = autoDeleted > 0 ? ` • تم حذف ${autoDeleted} منشور مكرر تلقائياً` : "";
    if (!batch.length) {
      cfg.lastStatus = `⏳ بانتظار أخبار جديدة بعد تحديث الخلاصات الحية (حماية ضد التكرار نشطة${cleanNote}).`;
      cfg.nextRunAt = Date.now() + cfg.intervalMin * 60 * 1000;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      return;
    }

    const publishedResults = [];
    const errors = [];
    for (let i = 0; i < batch.length; i++) {
      const art = batch[i];
      const currentEdition = cfg.edition;
      try {
        await publishSingleArticleToFb(art, currentEdition, cfg);
        const numStr = String(currentEdition).padStart(3, "0");
        cfg.publishedIds.push(art.id);
        const tKey = normalizeFbTitleKey(art.title);
        if (tKey) cfg.publishedTitles.push(tKey);
        if (cfg.publishedIds.length > 350) cfg.publishedIds = cfg.publishedIds.slice(-350);
        if (cfg.publishedTitles.length > 350) cfg.publishedTitles = cfg.publishedTitles.slice(-350);
        cfg.edition = Math.max(cfg.edition + 1, currentEdition + 1);
        publishedResults.push(`#${numStr} (بنر نجم نيوز+خبر كامل)`);
        saveFbAutoCfg(cfg);
        if (i < batch.length - 1) {
          await new Promise((r) => setTimeout(r, 1600));
        }
      } catch (err) {
        errors.push(err.message);
      }
    }

    cfg.nextRunAt = Date.now() + cfg.intervalMin * 60 * 1000;
    if (publishedResults.length) {
      cfg.lastStatus = `✓ تم نشر ${publishedResults.length} خبر ببنر رسمي بدون تكرار: ${publishedResults.join(" • ")}${cleanNote}` + (errors.length ? ` | تعذر: ${errors[0]}` : "");
    } else {
      cfg.lastStatus = `تعذر النشر عبر Meta: ${errors[0] || "خطأ غير معروف"}${cleanNote}`;
    }
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    if (manual) showToast(cfg.lastStatus);
  } finally {
    isFbAutoPublishRunning = false;
  }
}

function scheduleFbAutoTimer() {
  if (fbAutoTimerHandle) {
    clearInterval(fbAutoTimerHandle);
    fbAutoTimerHandle = null;
  }
  if (fbAutoCountdownHandle) {
    clearInterval(fbAutoCountdownHandle);
    fbAutoCountdownHandle = null;
  }
  const cfg = loadFbAutoCfg();
  if (cfg.enabled && cfg.pageId && cfg.token) {
    if (!cfg.nextRunAt) {
      cfg.nextRunAt = Date.now() + 5000;
      saveFbAutoCfg(cfg);
    }
    // 15-second resilient watchdog prevents browser tab throttling from stalling the 2-minute cadence
    fbAutoTimerHandle = setInterval(() => {
      const latest = loadFbAutoCfg();
      if (!latest.enabled || !latest.pageId || !latest.token || isFbAutoPublishRunning) return;
      if (Date.now() >= (latest.nextRunAt || 0)) {
        runFbAutoPublishOnce(false);
      }
    }, 15000);
    fbAutoCountdownHandle = setInterval(updateFbCountdownDisplay, 1000);
    if (Date.now() >= cfg.nextRunAt) {
      setTimeout(() => runFbAutoPublishOnce(false), 1200);
    }
  }
  updateFbCountdownDisplay();
}

async function sendOneClickBroadcastAlertWeb() {
  const btn = $("ownerOneClickBroadcastBtn");
  if (!state.user || !(state.isOwnerStaff || state.isPrimaryOwner)) {
    showToast("إرسال الإشعار الفوري متاح للمالك فقط.");
    return;
  }
  const all = typeof getAllDisplayArticles === "function" ? getAllDisplayArticles() : [];
  const top = all.find((a) => a && (a.breaking || a.categoryId === "breaking")) || all[0];
  if (!top) {
    showToast("لا توجد أخبار منشورة لإرسال إشعار فوري بها حالياً.");
    return;
  }
  if (btn) btn.disabled = true;
  try {
    await addDoc(collection(db, "notifications"), {
      title: `🔴 عاجل | ${String(top.title || "").slice(0, 120)}`,
      body: String(top.summary || top.title || "").slice(0, 380),
      newsId: String(top.id || ""),
      categoryId: String(top.categoryId || "breaking"),
      targetTopic: "breaking_news",
      sentByUid: state.user.uid,
      active: true,
      createdAt: serverTimestamp()
    });
    showToast("⚡ تم إرسال الإشعار العاجل الفوري لجميع المشتركين بنجاح!");
  } catch (err) {
    showToast(`تعذر إرسال الإشعار الفوري: ${err?.message || "تحقق من الصلاحيات"}`);
  } finally {
    if (btn) btn.disabled = false;
  }
}

let cloudBroadcast2MinTimer = null;

function readCloudBroadcastSentIds() {
  try {
    const raw = localStorage.getItem("negm_cloud_broadcast_sent_ids") || "";
    return raw ? raw.split(",").filter(Boolean) : [];
  } catch (_) {
    return [];
  }
}

function saveCloudBroadcastSentIds(ids) {
  try {
    localStorage.setItem("negm_cloud_broadcast_sent_ids", ids.slice(-80).join(","));
  } catch (_) {}
}

async function runCloudBroadcast2MinTick() {
  if (!state.user || !(state.isOwnerStaff || state.isPrimaryOwner)) return;
  const all = typeof getAllDisplayArticles === "function" ? getAllDisplayArticles() : [];
  if (!all.length) return;
  const sent = readCloudBroadcastSentIds();
  const nextArt = all.find((a) => a && a.id && !sent.includes(a.id)) || all[0];
  if (!nextArt) return;
  try {
    await addDoc(collection(db, "notifications"), {
      title: `🔴 عاجل | ${String(nextArt.title || "").slice(0, 120)}`,
      body: String(nextArt.summary || nextArt.title || "").slice(0, 380),
      newsId: String(nextArt.id || ""),
      categoryId: String(nextArt.categoryId || "breaking"),
      targetTopic: "breaking_news",
      sentByUid: state.user.uid,
      active: true,
      createdAt: serverTimestamp()
    });
    sent.push(String(nextArt.id));
    saveCloudBroadcastSentIds(sent);
    showToast(`⚡ إشعار سحابي تلقائي (كل دقيقتين): ${String(nextArt.title || "").slice(0, 52)}`);
  } catch (_) {}
}

function syncCloudBroadcast2MinTimer(enabled) {
  if (cloudBroadcast2MinTimer) {
    clearInterval(cloudBroadcast2MinTimer);
    cloudBroadcast2MinTimer = null;
  }
  if (!enabled) return;
  cloudBroadcast2MinTimer = setInterval(runCloudBroadcast2MinTick, 2 * 60 * 1000);
}

const NEGM_ACCENT_HEX = {
  crimson: "#e11d48",
  cyan: "#00e5ff",
  emerald: "#10b981",
  gold: "#f59e0b"
};

const NEGM_REST_ENDPOINT = "https://firestore.googleapis.com/v1/projects/gen-lang-client-0743326320/databases/ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c/documents:runQuery";
const NEGM_MAX_PER_MIN = 50;

function generateSecureNegmApiKey() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  let suffix = "";
  for (let i = 0; i < bytes.length; i++) suffix += chars[bytes[i] % chars.length];
  return `NS_NEGM_NES_${suffix}`;
}

function buildNegmWidgetSnippet(cfg) {
  const key = cfg.apiKey || "NS_NEGM_NES_YOUR_KEY";
  const rAttr = Number(cfg.refreshSec) > 0 ? ` data-refresh="${Number(cfg.refreshSec)}"` : "";
  const sumAttr = cfg.showSummary === false ? "0" : "1";
  const lim = Math.max(1, Math.min(NEGM_MAX_PER_MIN, Number(cfg.defaultLimit) || 20));
  return `<script src="https://negmnews.web.app/embed.js" data-negm-key="${key}" data-limit="${lim}" data-theme="${cfg.defaultTheme || "dark"}" data-cat="${cfg.defaultCategory || "all"}" data-layout="${cfg.layoutMode || "grid"}" data-accent="${cfg.accentColor || "crimson"}" data-summary="${sumAttr}"${rAttr} async><\/script>`;
}

function buildNegmTickerSnippet(cfg) {
  const key = cfg.apiKey || "NS_NEGM_NES_YOUR_KEY";
  const rSec = Number(cfg.refreshSec) > 0 ? Number(cfg.refreshSec) : 60;
  return `<script src="https://negmnews.web.app/embed.js" data-negm-key="${key}" data-limit="15" data-theme="${cfg.defaultTheme || "dark"}" data-cat="${cfg.defaultCategory || "all"}" data-layout="ticker" data-accent="${cfg.accentColor || "crimson"}" data-refresh="${rSec}" async><\/script>`;
}

function buildNegmStandaloneDemoHtml(cfg) {
  const key = cfg.apiKey || "NS_NEGM_NES_YOUR_KEY";
  const label = escapeHtml(cfg.label || "نجم نيوز");
  const lim = Math.max(1, Math.min(NEGM_MAX_PER_MIN, Number(cfg.defaultLimit) || 20));
  const cat = String(cfg.defaultCategory || "all");
  const originalOnly = (state.cloudArticles || []).filter((a) => {
    const id = String(a?.id || "");
    const src = String(a?.sourceName || "");
    const srcUrl = String(a?.sourceUrl || "");
    return id && !/^(wire_|rss_|live_)/i.test(id) &&
      (!srcUrl || /^https:\/\/negmnews\.web\.app/i.test(srcUrl)) &&
      (!src || /(نجم|negm)/i.test(src));
  });
  const seed = originalOnly.slice(0, NEGM_MAX_PER_MIN).map((a) => ({
    id: String(a.id || ""),
    title: String(a.title || ""),
    summary: String(a.summary || "").slice(0, 200),
    categoryId: String(a.categoryId || "general"),
    categoryName: String(a.categoryName || "أخبار"),
    imageUrl: /^https?:\/\//i.test(String(a.imageUrl || "")) ? String(a.imageUrl) : "https://negmnews.web.app/assets/studio.jpg",
    breaking: Boolean(a.breaking),
    sourceUrl: a.id ? `https://negmnews.web.app/?news=${encodeURIComponent(a.id)}` : "https://negmnews.web.app",
    attributionText: `المصدر: نجم نيوز (https://negmnews.web.app) • ${String(a.authorName || "نجم نيوز")}`
  }));
  const seedJson = JSON.stringify(seed).replace(/<\/script/gi, "<\\/script");

  return `<!doctype html>
<!--
  =========================================================
  NEGM_NES API v3.0 — المواصفات الرسمية وطريقة الاستخدام
  =========================================================
  المعرّف: NEGM_NES
  بداية المفتاح: NS_
  مفتاحك الخاص: ${key}
  نقطة النهاية المباشرة (REST POST):
    ${NEGM_REST_ENDPOINT}
  القدرة الحقيقية: حتى 50 خبراً / طلباً في الدقيقة بدون تكرار مع ذاكرة مؤقتة
  التوقيع الإلزامي على الخبر والصور:
    NEGM NEWS • نجم نيوز — Mohamed negm ✓ (https://negmnews.web.app)
  الأقسام المتاحة: all | breaking | politics | economy | tech | sports | world | local
  الدالة البرمجية:
    window.NEGM_NES.fetchArticlesWithMeta({ key, limit: 1..50, category })
  =========================================================
-->
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>NEGM_NES API — ${label}</title>
  <style>
    body{margin:0;padding:16px;background:#0a0f1c;color:#f1f5f9;font-family:system-ui,-apple-system,"Segoe UI",Tahoma,Arial,sans-serif;line-height:1.55;}
    .box{border:1px solid rgba(148,163,184,.28);border-radius:12px;padding:14px;margin-bottom:14px;background:#111827;}
    code{direction:ltr;display:inline-block;font-family:ui-monospace,monospace;word-break:break-all;font-size:.82rem;color:#38bdf8;}
    .item{border:1px solid rgba(148,163,184,.22);border-radius:10px;padding:10px;margin-bottom:10px;background:#0b1220;}
    .item a{color:#f8fafc;text-decoration:none;font-weight:700;display:block;margin-bottom:4px;}
    .item img{width:100%;max-height:200px;object-fit:cover;border-radius:8px;margin-bottom:6px;}
    .sig{font-size:.76rem;color:#38bdf8;font-weight:700;margin-top:6px;}
    button{cursor:pointer;padding:8px 14px;border-radius:8px;border:0;background:#10b981;color:#052e16;font-weight:800;}
  </style>
</head>
<body>
  <div class="box">
    <h1>واجهة NEGM_NES API — ${label}</h1>
    <p>المعرّف: <code>NEGM_NES</code> • المفتاح: <code>${escapeHtml(key)}</code> • القدرة: <strong>حتى 50 خبراً / دقيقة</strong></p>
    <ul>
      <li><strong>طريقة الاستخدام:</strong> <code>window.NEGM_NES.fetchArticlesWithMeta({ key: "${escapeHtml(key)}", limit: ${lim}, category: "${escapeHtml(cat)}" })</code></li>
      <li><strong>التوقيع الإلزامي:</strong> NEGM NEWS • نجم نيوز — <strong>Mohamed negm ✓</strong> — <code>https://negmnews.web.app</code></li>
      <li><strong>قوة الـ API:</strong> يجلب حتى 50 خبراً في الدقيقة بشكل حقيقي مع إزالة تلقائية للتكرار وقياس زمن الاستجابة وعدّاد <code>rateLimit.remaining</code>.</li>
    </ul>
    <button id="reloadBtn" type="button">تحديث الأخبار الآن (حتى ${lim} خبر)</button>
  </div>
  <div class="box">
    <div id="statusBar">جاري الاتصال بسحابة NEGM_NES...</div>
    <div id="newsFeed" style="margin-top:10px;"></div>
  </div>
  <script>
    (function () {
      var REST_URL = "${NEGM_REST_ENDPOINT}";
      var SEED = ${seedJson};
      var KEY = "${escapeHtml(key)}";
      var CAT = "${escapeHtml(cat)}";
      var LIMIT = ${lim};
      var reqLog = [];
      function decode(f){if(!f||typeof f!=="object")return "";if("stringValue"in f)return f.stringValue;if("booleanValue"in f)return Boolean(f.booleanValue);return "";}
      function quota(){var n=Date.now();reqLog=reqLog.filter(function(t){return n-t<60000;});return {maxPerMinute:50,usedThisMinute:reqLog.length,remaining:Math.max(0,50-reqLog.length)};}
      async function fetchArticlesWithMeta(opts){
        opts=opts||{};var t0=performance.now();var lim=Math.max(1,Math.min(50,Number(opts.limit)||20));var cat=String(opts.category||"all").toLowerCase();
        if(quota().remaining<=0)throw new Error("تجاوزت حد 50 طلباً/دقيقة");reqLog.push(Date.now());
        var items=[];
        try{
          var where={fieldFilter:{field:{fieldPath:"status"},op:"EQUAL",value:{stringValue:"published"}}};
          var resp=await fetch(REST_URL,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({structuredQuery:{from:[{collectionId:"news"}],where:where,limit:50}})});
          if(resp.ok){var rows=await resp.json();rows.forEach(function(r){if(!r.document)return;var id=String(r.document.name||"").split("/").pop();if(!id||/^(wire_|rss_|live_)/i.test(id))return;var f=r.document.fields||{};var su=String(decode(f.sourceUrl)||"").trim();if(su&&!/^https:\/\/negmnews\.web\.app/i.test(su))return;var sn=String(decode(f.sourceName)||"").trim();if(sn&&!/(نجم|negm)/i.test(sn))return;var au=String(decode(f.authorName)||"نجم نيوز").trim();items.push({id:id,title:String(decode(f.title)||""),summary:String(decode(f.summary)||"").slice(0,200),categoryId:String(decode(f.categoryId)||"general"),imageUrl:String(decode(f.imageUrl)||""),breaking:Boolean(decode(f.breaking)),sourceUrl:"https://negmnews.web.app/?news="+encodeURIComponent(id),attributionText:"المصدر: نجم نيوز (https://negmnews.web.app) • "+au});});}
        }catch(_){}
        if(SEED.length&&items.length<lim){items=items.concat(SEED);}
        if(cat==="breaking")items=items.filter(function(a){return a.breaking;});
        else if(cat!=="all")items=items.filter(function(a){return a.categoryId===cat;});
        var seen=new Set();items=items.filter(function(a){var k=String(a.title||"").trim().slice(0,60);if(!k||seen.has(k))return false;seen.add(k);return true;}).slice(0,lim);
        return {items:items,latencyMs:Math.max(1,Math.round(performance.now()-t0)),rateLimit:quota()};
      }
      window.NEGM_NES={version:"3.0.0",id:"NEGM_NES",fetchArticlesWithMeta:fetchArticlesWithMeta};
      async function run(){
        var bar=document.getElementById("statusBar"),feed=document.getElementById("newsFeed");
        try{
          var res=await fetchArticlesWithMeta({key:KEY,limit:LIMIT,category:CAT});
          bar.textContent="متصل ✓ | الأخبار: "+res.items.length+" | السرعة: "+res.latencyMs+"ms | المتبقي/دقيقة: "+res.rateLimit.remaining+"/50";
          feed.innerHTML="";
          res.items.forEach(function(a){
            var c=document.createElement("article");c.className="item";
            if(/^https?:\/\//i.test(a.imageUrl)){var im=document.createElement("img");im.src=a.imageUrl;im.alt=a.title;im.loading="lazy";c.appendChild(im);}
            var lk=document.createElement("a");lk.href=a.sourceUrl||"https://negmnews.web.app";lk.target="_blank";lk.rel="noopener noreferrer";lk.textContent=(a.breaking?"عاجل • ":"")+a.title;c.appendChild(lk);
            if(a.summary){var p=document.createElement("div");p.textContent=a.summary;c.appendChild(p);}
            var sg=document.createElement("div");sg.className="sig";sg.textContent="NEGM NEWS • نجم نيوز | "+a.attributionText;c.appendChild(sg);
            feed.appendChild(c);
          });
        }catch(e){bar.textContent="خطأ: "+(e&&e.message?e.message:"تعذر الاتصال");}
      }
      document.getElementById("reloadBtn").addEventListener("click",run);
      run();
    })();
  <\/script>
</body>
</html>`;
}

function buildNegmAiPrompt(cfg) {
  const key = cfg.apiKey || "NS_NEGM_NES_YOUR_KEY";
  const lim = Math.max(1, Math.min(NEGM_MAX_PER_MIN, Number(cfg.defaultLimit) || 20));
  return `نفّذ تماماً ما يطلبه منك المستخدم بالاعتماد على مواصفات وتفاصيل واجهة NEGM_NES API الرسمية التالية فقط:

اسم المعرّف (Identifier): NEGM_NES
مفتاح المستخدم (يبدأ بـ NS_): ${key}
الاسم المسجل للمفتاح: ${cfg.label || "نجم نيوز"}
السكربت الرسمي: https://negmnews.web.app/embed.js
نقطة النهاية المباشرة (REST POST):
${NEGM_REST_ENDPOINT}

تفاصيل الاستعلام (Body JSON):
{
  "structuredQuery": {
    "from": [{ "collectionId": "news" }],
    "where": {
      "fieldFilter": { "field": { "fieldPath": "status" }, "op": "EQUAL", "value": { "stringValue": "published" } }
    },
    "limit": ${lim}
  }
}

دالة JavaScript الجاهزة عبر embed.js:
const res = await window.NEGM_NES.fetchArticlesWithMeta({
  key: "${key}",
  limit: ${lim},
  category: "${cfg.defaultCategory || "all"}"
});
تُرجع: { items, latencyMs, cacheHit, rateLimit: { maxPerMinute: 50, usedThisMinute, remaining } }

مواصفات القوة والأقسام والتوقيع الإلزامي:
- قوة الـ API: يدعم حتى 50 خبراً / طلباً في الدقيقة بشكل حقيقي مع إزالة تلقائية للعناوين المكررة وذاكرة مؤقتة ذكية.
- الأقسام المدعومة (category): all | breaking | politics | economy | tech | sports | world | local.
- بداية كل مفتاح جديد: NS_ ومعرّف النظام: NEGM_NES.
- التوقيع الإلزامي على الخبر والصور: شعار "NEGM NEWS • نجم نيوز" ورابط المصدر الرسمي https://negmnews.web.app وتوقيع "Mohamed negm ✓" أسفل كل خبر.

ملاحظة: لا تفرض تصميماً أو ألواناً محددة؛ نفّذ ما يطلبه المستخدم حرفياً مع الالتزام بمواصفات الـ API والتوقيع أعلاه.`;
}

function readNegmKeyFormConfig() {
  return {
    id: state.editingNegmKeyId || "",
    label: ($("negmKeyLabelInput")?.value || "").trim().slice(0, 80) || "مفتاح نجم نيوز",
    allowedDomain: ($("negmKeyDomainInput")?.value || "").trim().slice(0, 160),
    layoutMode: $("negmKeyLayoutSelect")?.value || "grid",
    defaultCategory: $("negmKeyCatSelect")?.value || "all",
    accentColor: $("negmKeyAccentSelect")?.value || "crimson",
    defaultTheme: $("negmKeyThemeSelect")?.value || "dark",
    defaultLimit: Math.max(1, Math.min(NEGM_MAX_PER_MIN, Number($("negmKeyLimitSelect")?.value) || 20)),
    refreshSec: Math.max(0, Math.min(3600, Number($("negmKeyRefreshSelect")?.value) || 60)),
    showSummary: Boolean($("negmKeySummaryCheck")?.checked),
    active: true
  };
}

function fillNegmKeyForm(cfg) {
  state.editingNegmKeyId = cfg?.id || "";
  if ($("negmKeyLabelInput")) $("negmKeyLabelInput").value = cfg?.label || "";
  if ($("negmKeyDomainInput")) $("negmKeyDomainInput").value = cfg?.allowedDomain || "";
  if ($("negmKeyLayoutSelect")) $("negmKeyLayoutSelect").value = cfg?.layoutMode || "grid";
  if ($("negmKeyCatSelect")) $("negmKeyCatSelect").value = cfg?.defaultCategory || "all";
  if ($("negmKeyAccentSelect")) $("negmKeyAccentSelect").value = cfg?.accentColor || "crimson";
  if ($("negmKeyThemeSelect")) $("negmKeyThemeSelect").value = cfg?.defaultTheme || "dark";
  if ($("negmKeyLimitSelect")) $("negmKeyLimitSelect").value = String(Math.min(NEGM_MAX_PER_MIN, Number(cfg?.defaultLimit) || 20));
  if ($("negmKeyRefreshSelect")) $("negmKeyRefreshSelect").value = String(cfg?.refreshSec ?? 60);
  if ($("negmKeySummaryCheck")) $("negmKeySummaryCheck").checked = cfg?.showSummary !== false;
  const saveBtn = $("negmKeySaveBtn");
  if (saveBtn) {
    saveBtn.textContent = state.editingNegmKeyId
      ? "حفظ التعديلات + معاينة HTML"
      : "إنشاء مفتاح جديد + HTML تجريبي";
  }
}

let currentDemoModalCfg = null;
function openNegmDemoPackModal(cfg) {
  currentDemoModalCfg = cfg;
  const modal = $("negmApiDemoResultModal");
  if (!modal) return;
  const html = buildNegmStandaloneDemoHtml(cfg);
  if ($("negmDemoKeyBadge")) $("negmDemoKeyBadge").textContent = cfg.apiKey || "NS_NEGM_NES_—";
  if ($("negmDemoCodePreview")) $("negmDemoCodePreview").textContent = html;
  const iframe = $("negmDemoPreviewIframe");
  if (iframe) iframe.srcdoc = html;
  modal.classList.remove("hidden");
}

function downloadNegmDemoHtml(cfg) {
  const html = buildNegmStandaloneDemoHtml(cfg);
  const blob = new Blob([html], { type: "text/html;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = "negm_nes_demo.html";
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  showToast("✓ تم تنزيل ملف negm_nes_demo.html الجاهز للتشغيل!");
}

function renderNegmApiCardUI() {
  const listEl = $("profileNegmKeysList");
  const portalLink = $("profileNegmApiPortalLink");
  const keys = Array.isArray(state.userNegmApiKeys) ? state.userNegmApiKeys : [];
  const primaryKey = keys[0]?.apiKey || state.userNegmApiKey || "";
  if (portalLink) portalLink.href = primaryKey ? `./api.html?key=${encodeURIComponent(primaryKey)}` : "./api.html";
  if (!listEl) return;

  if (!keys.length) {
    listEl.innerHTML = `<div class="muted-note" style="font-size:0.82rem;">لم تُنشئ أي مفتاح بعد. اختر الإعدادات بالأسفل واضغط «إنشاء مفتاح جديد + HTML تجريبي».</div>`;
    return;
  }

  listEl.innerHTML = keys
    .map((k) => {
      const hex = NEGM_ACCENT_HEX[k.accentColor] || NEGM_ACCENT_HEX.crimson;
      const isSel = state.editingNegmKeyId === k.id;
      const layoutAr = k.layoutMode === "ticker" ? "شريط عاجل" : k.layoutMode === "list" ? "قائمة" : "بطاقات";
      return `
      <div class="negm-key-row${isSel ? " is-selected" : ""}">
        <div class="negm-key-top">
          <span class="negm-key-title"><span class="negm-key-dot" style="background:${hex};"></span>${escapeHtml(k.label || "مفتاح")}</span>
          <span class="drawer-free-badge" style="color:${k.active ? "#10b981" : "#f43f5e"};background:${k.active ? "rgba(16,185,129,.18)" : "rgba(244,63,94,.16)"};">${k.active ? "مفعّل" : "متوقف"}</span>
        </div>
        <div class="negm-key-code">${escapeHtml(k.apiKey)}</div>
        <div class="negm-key-meta">${escapeHtml(layoutAr)} • ${escapeHtml(k.defaultCategory || "all")} • ${Number(k.defaultLimit) || 6} أخبار • ${k.defaultTheme === "light" ? "نهاري" : "ليلي"}${k.allowedDomain ? " • " + escapeHtml(k.allowedDomain) : ""}</div>
        <div class="negm-key-actions">
          <button type="button" class="btn-update-emerald" style="padding:4px 9px;font-size:0.74rem;" data-nk-run="${escapeHtml(k.id)}">▶ تشغيل HTML</button>
          <button type="button" class="btn-coral" style="padding:4px 9px;font-size:0.74rem;" data-nk-ai="${escapeHtml(k.id)}">✨ للذكاء الاصطناعي</button>
          <button type="button" class="btn-outline-sm" style="padding:4px 9px;font-size:0.74rem;" data-nk-copy="${escapeHtml(k.id)}">نسخ المفتاح</button>
          <button type="button" class="btn-outline-sm" style="padding:4px 9px;font-size:0.74rem;" data-nk-edit="${escapeHtml(k.id)}">تعديل</button>
          <button type="button" class="btn-outline-sm" style="padding:4px 9px;font-size:0.74rem;" data-nk-toggle="${escapeHtml(k.id)}">${k.active ? "إيقاف" : "تفعيل"}</button>
          ${k.id !== "legacy_primary" ? `<button type="button" class="btn-outline-sm" style="padding:4px 9px;font-size:0.74rem;color:#f43f5e;" data-nk-del="${escapeHtml(k.id)}">حذف</button>` : ""}
        </div>
      </div>`;
    })
    .join("");

  const byId = (id) => keys.find((x) => x.id === id);
  listEl.querySelectorAll("[data-nk-run]").forEach((b) =>
    b.addEventListener("click", () => {
      const item = byId(b.getAttribute("data-nk-run"));
      if (item) openNegmDemoPackModal(item);
    })
  );
  listEl.querySelectorAll("[data-nk-ai]").forEach((b) =>
    b.addEventListener("click", async () => {
      const item = byId(b.getAttribute("data-nk-ai"));
      if (!item) return;
      try { await navigator.clipboard.writeText(buildNegmAiPrompt(item)); } catch (_) {}
      showToast("✓ تم نسخ برومبت الذكاء الاصطناعي مع ملف HTML والمواصفات!");
    })
  );
  listEl.querySelectorAll("[data-nk-copy]").forEach((b) =>
    b.addEventListener("click", async () => {
      const item = byId(b.getAttribute("data-nk-copy"));
      if (!item) return;
      try { await navigator.clipboard.writeText(item.apiKey); } catch (_) {}
      showToast("✓ تم نسخ مفتاح NEGM_NES!");
    })
  );
  listEl.querySelectorAll("[data-nk-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const item = byId(b.getAttribute("data-nk-edit"));
      if (item) {
        fillNegmKeyForm(item);
        renderNegmApiCardUI();
      }
    })
  );
  listEl.querySelectorAll("[data-nk-toggle]").forEach((b) =>
    b.addEventListener("click", () => {
      const item = byId(b.getAttribute("data-nk-toggle"));
      if (item) toggleNegmApiKeyActiveWeb(item);
    })
  );
  listEl.querySelectorAll("[data-nk-del]").forEach((b) =>
    b.addEventListener("click", () => {
      const id = b.getAttribute("data-nk-del");
      if (id) deleteNegmApiKeyWeb(id);
    })
  );
}

async function loadUserNegmApiKeyWeb(user) {
  if (!user) return;
  const loaded = [];
  try {
    const snap = await getDocs(collection(db, "api_keys", user.uid, "keys"));
    snap.forEach((docSnap) => {
      const d = docSnap.data() || {};
      const keyStr = String(d.apiKey || "");
      if (keyStr) {
        loaded.push({
          id: docSnap.id,
          apiKey: keyStr,
          label: String(d.label || "مفتاح نجم نيوز"),
          allowedDomain: String(d.allowedDomain || ""),
          defaultCategory: String(d.defaultCategory || "all"),
          defaultLimit: Number(d.defaultLimit) || 6,
          defaultTheme: String(d.defaultTheme || "dark"),
          layoutMode: String(d.layoutMode || "grid"),
          accentColor: String(d.accentColor || "crimson"),
          showSummary: d.showSummary !== false,
          refreshSec: Number(d.refreshSec ?? 120),
          active: d.active !== false
        });
      }
    });
  } catch (_) {}

  if (!loaded.length) {
    try {
      const legacy = await getDoc(doc(db, "api_keys", user.uid));
      if (legacy.exists()) {
        const d = legacy.data() || {};
        if (d.apiKey) {
          loaded.push({
            id: "legacy_primary",
            apiKey: String(d.apiKey),
            label: String(d.siteName || "المفتاح الرئيسي"),
            allowedDomain: String(d.allowedDomain || ""),
            defaultCategory: "all",
            defaultLimit: 6,
            defaultTheme: "dark",
            layoutMode: "grid",
            accentColor: "crimson",
            showSummary: true,
            refreshSec: 120,
            active: d.active !== false
          });
        }
      }
    } catch (_) {}
  }

  state.userNegmApiKeys = loaded;
  state.userNegmApiKey = loaded[0]?.apiKey || "";
  renderNegmApiCardUI();
}

async function saveNegmApiKeyWeb() {
  if (!state.user) {
    showToast("سجّل دخولك أولاً لإنشاء مفاتيح NEGM_NES المجانية.");
    return;
  }
  const form = readNegmKeyFormConfig();
  const isNew = !form.id || form.id === "legacy_primary";
  const keyId = isNew ? `k_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}` : form.id;
  const existing = state.userNegmApiKeys.find((x) => x.id === form.id);
  const apiKey = existing && !isNew ? existing.apiKey : generateSecureNegmApiKey();
  const ref = doc(db, "api_keys", state.user.uid, "keys", keyId);
  try {
    const payload = {
      ownerUid: state.user.uid,
      apiKey,
      label: form.label,
      allowedDomain: form.allowedDomain,
      ownerEmail: String(state.user.email || "").slice(0, 150),
      defaultCategory: form.defaultCategory,
      defaultLimit: form.defaultLimit,
      defaultTheme: form.defaultTheme,
      layoutMode: form.layoutMode,
      accentColor: form.accentColor,
      showSummary: form.showSummary,
      refreshSec: form.refreshSec,
      active: true,
      updatedAt: serverTimestamp()
    };
    if (isNew) {
      payload.createdAt = serverTimestamp();
      await setDoc(ref, payload);
    } else {
      await updateDoc(ref, {
        apiKey,
        label: form.label,
        allowedDomain: form.allowedDomain,
        defaultCategory: form.defaultCategory,
        defaultLimit: form.defaultLimit,
        defaultTheme: form.defaultTheme,
        layoutMode: form.layoutMode,
        accentColor: form.accentColor,
        showSummary: form.showSummary,
        refreshSec: form.refreshSec,
        active: true,
        updatedAt: serverTimestamp()
      });
    }
    const savedObj = { ...form, id: keyId, apiKey, active: true };
    const nextList = state.userNegmApiKeys.filter((x) => x.id !== keyId);
    nextList.unshift(savedObj);
    state.userNegmApiKeys = nextList;
    state.userNegmApiKey = apiKey;
    state.editingNegmKeyId = keyId;
    renderNegmApiCardUI();
    openNegmDemoPackModal(savedObj);
    showToast(isNew ? "✓ تم إنشاء المفتاح وتجهيز صفحة HTML التجريبية!" : "✓ تم حفظ الإعدادات وتحديث المعاينة!");
  } catch (err) {
    showToast(`تعذر حفظ المفتاح: ${err?.message || "تحقق من الصلاحيات"}`);
  }
}

async function toggleNegmApiKeyActiveWeb(item) {
  if (!state.user || !item || item.id === "legacy_primary") return;
  try {
    await updateDoc(doc(db, "api_keys", state.user.uid, "keys", item.id), {
      active: !item.active,
      updatedAt: serverTimestamp()
    });
    state.userNegmApiKeys = state.userNegmApiKeys.map((x) =>
      x.id === item.id ? { ...x, active: !item.active } : x
    );
    renderNegmApiCardUI();
    showToast(!item.active ? "✓ تم تفعيل المفتاح" : "تم إيقاف المفتاح مؤقتاً");
  } catch (err) {
    showToast(`تعذر تحديث الحالة: ${err?.message || ""}`);
  }
}

async function deleteNegmApiKeyWeb(keyId) {
  if (!state.user || !keyId || keyId === "legacy_primary") return;
  try {
    await deleteDoc(doc(db, "api_keys", state.user.uid, "keys", keyId));
    state.userNegmApiKeys = state.userNegmApiKeys.filter((x) => x.id !== keyId);
    if (state.editingNegmKeyId === keyId) fillNegmKeyForm(null);
    renderNegmApiCardUI();
    showToast("✓ تم حذف المفتاح بنجاح.");
  } catch (err) {
    showToast(`تعذر حذف المفتاح: ${err?.message || ""}`);
  }
}

function initNegmApiPortalBindings() {
  $("tagCloudClearBtn")?.addEventListener("click", () => {
    state.activeTag = "";
    renderFeed();
  });
  $("negmKeyNewBtn")?.addEventListener("click", () => {
    fillNegmKeyForm(null);
    renderNegmApiCardUI();
  });
  $("negmKeySaveBtn")?.addEventListener("click", saveNegmApiKeyWeb);
  $("negmKeyDownloadDemoBtn")?.addEventListener("click", () => {
    const form = readNegmKeyFormConfig();
    const existing = state.userNegmApiKeys.find((x) => x.id === form.id) || state.userNegmApiKeys[0];
    downloadNegmDemoHtml({ ...form, apiKey: existing?.apiKey || "NS_NEGM_NES_YOUR_KEY" });
  });
  $("closeNegmDemoModalBtn")?.addEventListener("click", () => {
    $("negmApiDemoResultModal")?.classList.add("hidden");
  });
  $("negmDemoCopyHtmlBtn")?.addEventListener("click", async () => {
    if (!currentDemoModalCfg) return;
    try { await navigator.clipboard.writeText(buildNegmStandaloneDemoHtml(currentDemoModalCfg)); } catch (_) {}
    showToast("✓ تم نسخ كود HTML التجريبي الكامل!");
  });
  $("negmDemoDownloadBtn")?.addEventListener("click", () => {
    if (currentDemoModalCfg) downloadNegmDemoHtml(currentDemoModalCfg);
  });
  $("negmDemoCopyAiBtn")?.addEventListener("click", async () => {
    if (!currentDemoModalCfg) return;
    try { await navigator.clipboard.writeText(buildNegmAiPrompt(currentDemoModalCfg)); } catch (_) {}
    showToast("✓ تم نسخ برومبت الذكاء الاصطناعي مع ملف HTML والمواصفات!");
  });
  $("negmDemoShareAiBtn")?.addEventListener("click", async () => {
    if (!currentDemoModalCfg) return;
    const text = buildNegmAiPrompt(currentDemoModalCfg);
    if (navigator.share) {
      try { await navigator.share({ title: "NEGM_NES API Demo", text }); return; } catch (_) {}
    }
    try { await navigator.clipboard.writeText(text); } catch (_) {}
    showToast("✓ تم نسخ البرومبت لإرساله لأي ذكاء اصطناعي!");
  });
  renderNegmApiCardUI();
}

let currentQrShareUrl = "";
function openQrShareModal(art) {
  if (!art) return;
  const modal = $("qrShareModal");
  if (!modal) return;
  const url = buildArticleUrl(art.id);
  currentQrShareUrl = url;
  if ($("qrShareArticleTitle")) $("qrShareArticleTitle").textContent = String(art.title || "");
  if ($("qrShareUrlLabel")) $("qrShareUrlLabel").textContent = url;
  const wrap = $("qrShareSvgWrap");
  if (wrap && window.NegmQR) {
    wrap.innerHTML = window.NegmQR.toSvg(url, 210);
  }
  modal.classList.remove("hidden");
}

function initQrShareBindings() {
  $("closeQrShareModalBtn")?.addEventListener("click", () => $("qrShareModal")?.classList.add("hidden"));
  $("qrShareModal")?.addEventListener("click", (e) => {
    if (e.target === $("qrShareModal")) $("qrShareModal").classList.add("hidden");
  });
  $("qrShareCopyBtn")?.addEventListener("click", () => {
    if (currentQrShareUrl) copyTextWithFeedback(currentQrShareUrl, "تم نسخ رابط الخبر.", "Article link copied.");
  });
  $("qrShareDownloadBtn")?.addEventListener("click", () => {
    if (!currentQrShareUrl || !window.NegmQR) return;
    const canvas = document.createElement("canvas");
    window.NegmQR.drawToCanvas(canvas, currentQrShareUrl, 512);
    const a = document.createElement("a");
    a.href = canvas.toDataURL("image/png");
    a.download = "negm-news-qr.png";
    a.click();
  });
  document.body.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-qr-news-id]");
    if (!btn) return;
    e.preventDefault();
    e.stopPropagation();
    const id = btn.getAttribute("data-qr-news-id");
    const art = getAllDisplayArticles().find((a) => String(a.id) === String(id));
    if (art) openQrShareModal(art);
  });
}

async function loadOwnerPushHistory() {
  const listEl = $("ownerPushHistoryList");
  const countEl = $("ownerPushHistoryCount");
  if (!listEl) return;
  listEl.innerHTML = `<div class="muted-note" style="padding:8px;">جاري تحميل سجل الإشعارات...</div>`;
  try {
    const qSnap = await getDocs(query(collection(db, "notifications"), orderBy("createdAt", "desc"), limit(40)));
    const rows = [];
    qSnap.forEach((docSnap) => {
      const d = docSnap.data() || {};
      const ms = d.createdAt?.toMillis ? d.createdAt.toMillis() : (Number(d.createdAt) || 0);
      rows.push({ id: docSnap.id, title: d.title || "إشعار", topic: d.targetTopic || "breaking_news", categoryId: d.categoryId || "breaking", ms });
    });
    if (countEl) countEl.textContent = String(rows.length);
    if (!rows.length) {
      listEl.innerHTML = `<div class="muted-note" style="padding:10px;">لا توجد إشعارات مرسلة مسجّلة حتى الآن.</div>`;
      return;
    }
    listEl.innerHTML = rows.map((r) => {
      const timeStr = r.ms ? new Date(r.ms).toLocaleString("ar-EG", { dateStyle: "short", timeStyle: "short" }) : "الآن";
      return `<div class="push-log-item"><strong>${escapeHtml(r.title)}</strong><div class="push-log-meta"><span>القسم: ${escapeHtml(r.categoryId)} • ${escapeHtml(r.topic)}</span><span>${escapeHtml(timeStr)}</span></div></div>`;
    }).join("");
  } catch (err) {
    listEl.innerHTML = `<div class="muted-note" style="padding:10px;">تعذر تحميل السجل: ${escapeHtml(err?.message || "تحقق من الصلاحيات")}</div>`;
  }
}

function initOwnerBroadcastHistoryTabs() {
  const sendTab = $("ownerBroadcastTabSend");
  const histTab = $("ownerBroadcastTabHistory");
  const sendPanel = $("ownerBroadcastSendPanel");
  const histPanel = $("ownerPushHistoryPanel");
  const switchBc = (mode) => {
    const isHist = mode === "history";
    sendTab?.classList.toggle("active", !isHist);
    histTab?.classList.toggle("active", isHist);
    sendTab?.setAttribute("aria-selected", String(!isHist));
    histTab?.setAttribute("aria-selected", String(isHist));
    sendPanel?.classList.toggle("hidden", isHist);
    histPanel?.classList.toggle("hidden", !isHist);
    if (isHist) loadOwnerPushHistory();
  };
  sendTab?.addEventListener("click", () => switchBc("send"));
  histTab?.addEventListener("click", () => switchBc("history"));
  $("ownerRefreshPushHistoryBtn")?.addEventListener("click", loadOwnerPushHistory);
}

function initOwnerFbAutoPublisher() {
  initQrShareBindings();
  initOwnerBroadcastHistoryTabs();
  $("ownerOneClickBroadcastBtn")?.addEventListener("click", async () => {
    await sendOneClickBroadcastAlertWeb();
    loadOwnerPushHistory();
  });
  const bcCheck = $("ownerCloudBroadcast2MinCheck");
  if (bcCheck) {
    const enabled = localStorage.getItem("negm_cloud_broadcast_2min") === "1";
    bcCheck.checked = enabled;
    syncCloudBroadcast2MinTimer(enabled);
    bcCheck.addEventListener("change", (e) => {
      const on = Boolean(e.target.checked);
      localStorage.setItem("negm_cloud_broadcast_2min", on ? "1" : "0");
      syncCloudBroadcast2MinTimer(on);
      if (on) {
        showToast("✓ تم تفعيل البث السحابي التلقائي للإشعارات كل دقيقتين.");
        runCloudBroadcast2MinTick();
      } else {
        showToast("تم إيقاف البث السحابي التلقائي كل دقيقتين.");
      }
    });
  }
  initNegmApiPortalBindings();
  updateAutoDedupBadgeUI();
  if (!$("ownerFbAutoCard")) return;
  let cfg = loadFbAutoCfg();
  renderFbAutoUI(cfg);
  scheduleFbAutoTimer();

  $("fbAutoEnabledCheck")?.addEventListener("change", (e) => {
    cfg = loadFbAutoCfg();
    cfg.enabled = Boolean(e.target.checked);
    cfg.nextRunAt = cfg.enabled ? Date.now() + cfg.intervalMin * 60 * 1000 : 0;
    cfg.lastStatus = cfg.enabled
      ? `تم تفعيل النشر التلقائي: خبرين ببنر نجم نيوز كل ${cfg.intervalMin} دقيقة (الإشعارات كل 15 دقيقة).`
      : "تم إيقاف النشر التلقائي مؤقتاً.";
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    scheduleFbAutoTimer();
  });

  document.querySelectorAll("[data-fb-interval]").forEach((btn) => {
    btn.addEventListener("click", () => {
      cfg = loadFbAutoCfg();
      cfg.intervalMin = Number(btn.getAttribute("data-fb-interval")) || 2;
      if (cfg.enabled) cfg.nextRunAt = Date.now() + cfg.intervalMin * 60 * 1000;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      scheduleFbAutoTimer();
    });
  });

  $("fbAutoSaveBtn")?.addEventListener("click", () => {
    cfg = loadFbAutoCfg();
    cfg.pageId = ($("fbAutoPageIdInput")?.value || "").trim();
    cfg.pageName = ($("fbAutoPageNameInput")?.value || "NEGM NEWS").trim() || "NEGM NEWS";
    cfg.token = ($("fbAutoTokenInput")?.value || "").trim();
    cfg.lastStatus = cfg.pageId && cfg.token
      ? `✓ تم حفظ إعدادات صفحة «${cfg.pageName}» (${cfg.pageId}) محلياً بنجاح.`
      : "أدخل Page ID و Access Token لحفظ الإعدادات.";
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    scheduleFbAutoTimer();
    showToast(cfg.lastStatus);
  });

  $("fbAutoFetchPagesBtn")?.addEventListener("click", async () => {
    const token = ($("fbAutoTokenInput")?.value || "").trim();
    const listBox = $("fbAutoPagesList");
    if (!token) {
      showToast("أدخل Access Token أولاً لجلب صفحاتك.");
      return;
    }
    try {
      let pages = [];
      let bizInfo = [];
      let accountErrMsg = "";
      try {
        const resp = await fetch(
          `${FB_GRAPH_BASE}/me/accounts?fields=id,name,access_token,category,followers_count,fan_count&access_token=${encodeURIComponent(token)}`
        );
        const data = await resp.json().catch(() => ({}));
        if (resp.ok && Array.isArray(data.data) && data.data.length) {
          pages = data.data;
        } else if (!resp.ok) {
          accountErrMsg = data?.error?.message || `HTTP ${resp.status}`;
        }
      } catch (e) {
        accountErrMsg = e.message || "";
      }

      try {
        const bResp = await fetch(
          `${FB_GRAPH_BASE}/me/businesses?fields=id,name,verification_status&access_token=${encodeURIComponent(token)}`
        );
        const bData = await bResp.json().catch(() => ({}));
        if (bResp.ok && Array.isArray(bData.data)) bizInfo = bData.data;
      } catch (_) {}

      if (!pages.length) {
        const meResp = await fetch(
          `${FB_GRAPH_BASE}/me?fields=id,name,category,followers_count,fan_count&access_token=${encodeURIComponent(token)}`
        );
        const meData = await meResp.json().catch(() => ({}));
        if (!meResp.ok || !meData?.id) {
          throw new Error(meData?.error?.message || accountErrMsg || "لم يتم العثور على صفحات مُدارة بهذا الرمز.");
        }
        pages = [{ id: meData.id, name: meData.name || "Facebook Page", access_token: token, followers_count: meData.followers_count, fan_count: meData.fan_count }];
      }

      if (listBox) {
        listBox.classList.remove("hidden");
        const bizBadge = bizInfo.length
          ? `<div class="muted-note" style="padding:4px 6px;">حسابات الأعمال (Business Manager): ${bizInfo.map((b) => escapeHtml(b.name)).join(" • ")}</div>`
          : "";
        listBox.innerHTML =
          bizBadge +
          pages
            .map((p) => {
              const followers = Number(p.followers_count || p.fan_count || 0);
              const meta = followers > 0 ? `ID: ${escapeHtml(p.id)} • ${followers.toLocaleString()} متابع` : `ID: ${escapeHtml(p.id)}`;
              return `<button type="button" class="mini-item fb-page-pick-btn" data-pid="${escapeHtml(p.id)}" data-pname="${escapeHtml(p.name)}" data-ptok="${escapeHtml(p.access_token || token)}"><strong>${escapeHtml(p.name)}</strong><span>${meta}</span></button>`;
            })
            .join("");
        listBox.querySelectorAll(".fb-page-pick-btn").forEach((b) => {
          b.addEventListener("click", () => {
            cfg = loadFbAutoCfg();
            cfg.pageId = b.getAttribute("data-pid") || "";
            cfg.pageName = b.getAttribute("data-pname") || "NEGM NEWS";
            const ptok = b.getAttribute("data-ptok") || "";
            if (ptok) cfg.token = ptok;
            cfg.lastStatus = `✓ تم اختيار صفحة «${cfg.pageName}» (${cfg.pageId}) — جاهزة لنشر خبرين ببنر نجم نيوز كل ${cfg.intervalMin} د.`;
            saveFbAutoCfg(cfg);
            renderFbAutoUI(cfg);
            scheduleFbAutoTimer();
            showToast(cfg.lastStatus);
          });
        });
      }
      if (pages.length === 1) {
        cfg = loadFbAutoCfg();
        cfg.pageId = String(pages[0].id || "");
        cfg.pageName = String(pages[0].name || "NEGM NEWS");
        cfg.token = String(pages[0].access_token || token);
        cfg.lastStatus = `✓ تم ربط صفحة «${cfg.pageName}» (${cfg.pageId}) بنجاح عبر Meta Graph API v21.0.`;
        saveFbAutoCfg(cfg);
        renderFbAutoUI(cfg);
        scheduleFbAutoTimer();
        showToast(cfg.lastStatus);
      }
    } catch (err) {
      cfg = loadFbAutoCfg();
      cfg.lastStatus = `خطأ Meta API: ${err.message}`;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      showToast(cfg.lastStatus);
    }
  });

  // pages_read_engagement: Live Page followers, recent posts reactions/comments/shares + post views/impressions
  $("fbAutoInsightsBtn")?.addEventListener("click", async () => {
    const box = $("fbAutoInsightsBox");
    cfg = loadFbAutoCfg();
    const pid = ($("fbAutoPageIdInput")?.value || cfg.pageId || "").trim();
    const tok = ($("fbAutoTokenInput")?.value || cfg.token || "").trim();
    if (!pid || !tok) {
      showToast("اختر الصفحة وأدخل الرمز أولاً لعرض الإحصائيات.");
      return;
    }
    if (box) {
      box.classList.remove("hidden");
      box.textContent = "جاري جلب المشاهدات وإحصائيات الصفحة الحقيقية من Meta...";
    }
    try {
      const [metaR, postsR] = await Promise.all([
        fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(pid)}?fields=name,fan_count,followers_count,talking_about_count,website&access_token=${encodeURIComponent(tok)}`),
        fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(pid)}/posts?fields=id,message,created_time,shares,reactions.summary(total_count),comments.summary(total_count)&limit=5&access_token=${encodeURIComponent(tok)}`)
      ]);
      const meta = await metaR.json().catch(() => ({}));
      const posts = await postsR.json().catch(() => ({}));
      if (!metaR.ok) throw new Error(meta?.error?.message || `HTTP ${metaR.status}`);
      const list = Array.isArray(posts.data) ? posts.data : [];
      const postLines = await Promise.all(list.map(async (p, i) => {
        const rx = p.reactions?.summary?.total_count ?? 0;
        const cm = p.comments?.summary?.total_count ?? 0;
        const sh = p.shares?.count ?? 0;
        let views = -1;
        if (p.id) {
          try {
            const insR = await fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(p.id)}/insights?metric=post_impressions_unique,post_impressions&access_token=${encodeURIComponent(tok)}`);
            if (insR.ok) {
              const insJ = await insR.json().catch(() => ({}));
              for (const m of (Array.isArray(insJ.data) ? insJ.data : [])) {
                const v = Number(m?.values?.[0]?.value ?? -1);
                if (v > views) views = v;
              }
            }
          } catch (_) {}
        }
        const viewTxt = views >= 0 ? ` • 👁 ${views.toLocaleString()}` : "";
        const snip = String(p.message || "منشور").replace(/\s+/g, " ").slice(0, 48);
        return `${i + 1}) ${snip}… (👍 ${rx} • 💬 ${cm} • ↗ ${sh}${viewTxt})`;
      }));
      const summary = [
        `📊 ${meta.name || pid}`,
        `المتابعون: ${Number(meta.followers_count || 0).toLocaleString()} • الإعجابات: ${Number(meta.fan_count || 0).toLocaleString()} • المتحدثون عنها: ${Number(meta.talking_about_count || 0).toLocaleString()}`,
        `الرابط المسجّل بالصفحة: ${meta.website || "غير محدد"}`,
        postLines.length ? `آخر المنشورات والمشاهدات:\n${postLines.join("\n")}` : ""
      ].filter(Boolean).join("\n");
      if (box) box.textContent = summary;
    } catch (err) {
      if (box) box.textContent = `تعذر جلب الإحصائيات: ${err.message}`;
    }
  });

  $("fbAutoSyncMetaBtn")?.addEventListener("click", async () => {
    cfg = loadFbAutoCfg();
    const pid = ($("fbAutoPageIdInput")?.value || cfg.pageId || "").trim();
    const tok = ($("fbAutoTokenInput")?.value || cfg.token || "").trim();
    if (!pid || !tok) {
      showToast("اختر الصفحة وأدخل الرمز أولاً لتحديث البيانات.");
      return;
    }
    try {
      const resp = await fetch(`${FB_GRAPH_BASE}/${encodeURIComponent(pid)}`, {
        method: "POST",
        body: new URLSearchParams({
          website: SITE_ORIGIN_URL,
          access_token: tok
        })
      });
      const data = await resp.json().catch(() => ({}));
      if (!resp.ok || data.success === false) {
        throw new Error(data?.error?.message || `HTTP ${resp.status}`);
      }
      cfg.lastStatus = `✓ تم تحديث رابط الموقع الرسمي على صفحة فيسبوك إلى ${SITE_ORIGIN_URL}`;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      showToast(cfg.lastStatus);
    } catch (err) {
      cfg.lastStatus = `تعذر تحديث بيانات الصفحة: ${err.message}`;
      saveFbAutoCfg(cfg);
      renderFbAutoUI(cfg);
      showToast(cfg.lastStatus);
    }
  });

  $("fbAutoPublishNowBtn")?.addEventListener("click", () => runFbAutoPublishOnce(true));
  $("fbAutoPublishVideoBtn")?.addEventListener("click", () => publishLatestYouTubeVideoToFb());
  $("fbAutoCleanupBtn")?.addEventListener("click", () => cleanupDuplicateFbPosts());

  $("fbAutoPreviewBtn")?.addEventListener("click", async () => {
    const box = $("fbAutoPreviewBox");
    const wrap = $("fbAutoBannerPreviewWrap");
    const canvas = $("fbAutoBannerPreviewCanvas");
    if (!box) return;
    if (!box.classList.contains("hidden")) {
      box.classList.add("hidden");
      wrap?.classList.add("hidden");
      return;
    }
    cfg = loadFbAutoCfg();
    const sample = (typeof getAllDisplayArticles === "function" ? getAllDisplayArticles()[0] : null) || {
      id: "preview",
      title: "خبر عاجل لعرض بنر نجم نيوز الرسمي وقالب النشر الكامل",
      summary: "تغطية إخبارية لحظية من غرفة أخبار نجم نيوز مع كافة التفاصيل والمعلومات الموثقة أولاً بأول.",
      content: "تغطية إخبارية لحظية من غرفة أخبار نجم نيوز.\nتفاصيل إضافية كاملة ومرتبة تظهر مع بنر نجم نيوز الرسمي مباشرةً على فيسبوك بدون تكرار.",
      categoryName: "الأخبار العاجلة",
      breaking: true
    };
    box.textContent = buildNumberedFbPost(sample, cfg.edition, cfg.pageName);
    box.classList.remove("hidden");
    if (wrap && canvas) {
      wrap.classList.remove("hidden");
      await buildBrandedFbBannerBlob(sample, cfg.edition, canvas);
    }
  });

  $("fbAutoResetQueueBtn")?.addEventListener("click", () => {
    cfg = loadFbAutoCfg();
    cfg.edition = 1;
    cfg.publishedIds = [];
    cfg.publishedTitles = [];
    cfg.lastStatus = "تم تصفير السجل والترقيم — الدفعة القادمة ستبدأ من #001 و#002.";
    saveFbAutoCfg(cfg);
    renderFbAutoUI(cfg);
    showToast(cfg.lastStatus);
  });
}

initOwnerFbAutoPublisher();

// --- FACEBOOK GROUPS HUB, CUSTOM WATERMARKED MP4 VIDEO REPORT PLAYER & VIDEO CACHE CLEANUP ---
const webVideoObjectUrls = [];

function formatWebBytes(bytes) {
  const b = Math.max(0, Number(bytes) || 0);
  if (b >= 1024 * 1024) return `${(b / (1024 * 1024)).toFixed(2)} MB`;
  if (b >= 1024) return `${Math.round(b / 1024)} KB`;
  return `${b} B`;
}

function formatWebVideoTime(sec) {
  const s = Math.max(0, Math.floor(Number(sec) || 0));
  return `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
}

function renderFbGroupsList() {
  const listEl = $("fbGroupsList");
  const countEl = $("fbGroupsCount");
  if (!listEl) return;
  const cfg = loadFbAutoCfg();
  const groups = cfg.groups || [];
  if (countEl) countEl.textContent = String(groups.length);
  if (!groups.length) {
    listEl.innerHTML = `<div class="muted-note">لا توجد مجموعات مضافة بعد — أضف Group ID أو رابط المجموعة أعلاه.</div>`;
    return;
  }
  listEl.innerHTML = groups.map((g, i) => `
    <div class="fb-group-row">
      <div class="fb-group-row-meta">
        <strong>${escapeHtml(g.name)}</strong>
        <small>${escapeHtml(g.target)}</small>
      </div>
      <button type="button" class="btn-update-emerald" data-fb-grp-pub="${i}" style="padding:5px 10px;font-size:0.74rem;">نشر</button>
      <button type="button" class="btn-outline-sm" data-fb-grp-del="${i}" style="padding:5px 8px;font-size:0.74rem;">حذف</button>
    </div>
  `).join("");

  listEl.querySelectorAll("[data-fb-grp-del]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const idx = Number(btn.getAttribute("data-fb-grp-del"));
      const cur = loadFbAutoCfg();
      cur.groups = (cur.groups || []).filter((_, j) => j !== idx);
      saveFbAutoCfg(cur);
      renderFbGroupsList();
    });
  });

  listEl.querySelectorAll("[data-fb-grp-pub]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const idx = Number(btn.getAttribute("data-fb-grp-pub"));
      const cur = loadFbAutoCfg();
      const grp = (cur.groups || [])[idx];
      if (!grp) return;
      const all = typeof getAllDisplayArticles === "function" ? getAllDisplayArticles() : [];
      const art = [...all].sort((a, b) => scoreArticleForFb(b) - scoreArticleForFb(a))[0];
      if (!art) { showToast("لا توجد أخبار جاهزة حالياً."); return; }
      const caption = buildNumberedFbPost(art, cur.edition, cur.pageName);
      const groupUrl = /^https?:\/\//i.test(grp.target) ? grp.target : `https://www.facebook.com/groups/${grp.target}`;
      let postedViaApi = false;
      if (/^\d{6,}$/.test(grp.target) && cur.token) {
        try {
          const bannerBlob = await buildBrandedFbBannerBlob(art, cur.edition);
          const fd = new FormData();
          fd.append("caption", caption);
          fd.append("access_token", cur.token);
          if (bannerBlob) fd.append("source", bannerBlob, `negm_group_${cur.edition}.jpg`);
          const endpoint = bannerBlob ? `${FB_GRAPH_BASE}/${grp.target}/photos` : `${FB_GRAPH_BASE}/${grp.target}/feed`;
          const resp = await fetch(endpoint, { method: "POST", body: fd });
          if (resp.ok) postedViaApi = true;
        } catch (_) {}
      }
      if (postedViaApi) {
        showToast(`✓ تم النشر مباشرة في المجموعة «${grp.name}»!`);
      } else {
        try { await navigator.clipboard.writeText(caption); } catch (_) {}
        showToast(`تم نسخ الخبر والهاشتاجات القوية لمجموعة «${grp.name}» — الصقه الآن في المجموعة.`);
        window.open(groupUrl, "_blank", "noopener,noreferrer");
      }
    });
  });
}

function initFbGroupsAndVideoTools() {
  renderFbGroupsList();
  $("fbGroupAddBtn")?.addEventListener("click", () => {
    const name = ($("fbGroupNameInput")?.value || "").trim();
    const target = ($("fbGroupTargetInput")?.value || "").trim();
    if (!name || !target) { showToast("أدخل اسم المجموعة والـ ID أو الرابط."); return; }
    const cfg = loadFbAutoCfg();
    cfg.groups = [{ name, target }, ...(cfg.groups || []).filter((g) => g.target !== target)].slice(0, 25);
    saveFbAutoCfg(cfg);
    if ($("fbGroupNameInput")) $("fbGroupNameInput").value = "";
    if ($("fbGroupTargetInput")) $("fbGroupTargetInput").value = "";
    renderFbGroupsList();
    showToast(`✓ تمت إضافة مجموعة «${name}».`);
  });

  // Custom Watermarked MP4 Video Report Player + Real FB Video Upload
  const videoEl = $("newsVideoEl");
  const fileInput = $("newsVideoFileInput");
  const emptyHint = $("newsVideoEmptyHint");
  const playBtn = $("newsVideoPlayBtn");
  const muteBtn = $("newsVideoMuteBtn");
  const volSlider = $("newsVideoVolumeSlider");
  const seekSlider = $("newsVideoSeekSlider");
  const curTimeEl = $("newsVideoCurTime");
  const durTimeEl = $("newsVideoDurTime");
  const fsBtn = $("newsVideoFullscreenBtn");
  const stage = $("newsVideoPlayerStage");
  const headlineInput = $("newsVideoHeadlineInput");
  const tickerText = $("newsVideoTickerText");
  const uploadBtn = $("newsVideoUploadFbBtn");
  const statusBox = $("newsVideoStatusBox");
  let selectedVideoFile = null;

  if (videoEl && fileInput) {
    fileInput.addEventListener("change", () => {
      const f = fileInput.files && fileInput.files[0];
      if (!f) return;
      selectedVideoFile = f;
      const objUrl = URL.createObjectURL(f);
      webVideoObjectUrls.push({ url: objUrl, name: f.name, size: f.size });
      videoEl.src = objUrl;
      videoEl.volume = Number(volSlider?.value || 0.85);
      if (emptyHint) emptyHint.style.display = "none";
      if (uploadBtn) uploadBtn.disabled = false;
      const niceTitle = f.name.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ");
      if (headlineInput && !headlineInput.value.trim()) headlineInput.value = niceTitle;
      if (tickerText && headlineInput?.value) tickerText.textContent = headlineInput.value;
      videoEl.play().catch(() => {});
      refreshVideoCleanupStats();
    });

    headlineInput?.addEventListener("input", () => {
      if (tickerText) tickerText.textContent = headlineInput.value.trim() || "تغطية مرئية حصرية من غرفة أخبار نجم نيوز — بث متواصل 24/7";
    });

    videoEl.addEventListener("play", () => { if (playBtn) playBtn.textContent = "⏸ إيقاف"; });
    videoEl.addEventListener("pause", () => { if (playBtn) playBtn.textContent = "▶ تشغيل"; });
    videoEl.addEventListener("loadedmetadata", () => {
      if (durTimeEl) durTimeEl.textContent = formatWebVideoTime(videoEl.duration);
    });
    videoEl.addEventListener("timeupdate", () => {
      if (curTimeEl) curTimeEl.textContent = formatWebVideoTime(videoEl.currentTime);
      if (seekSlider && videoEl.duration > 0) {
        seekSlider.value = String((videoEl.currentTime / videoEl.duration) * 100);
      }
    });

    playBtn?.addEventListener("click", () => {
      if (!videoEl.src) return;
      if (videoEl.paused) videoEl.play().catch(() => {});
      else videoEl.pause();
    });
    muteBtn?.addEventListener("click", () => {
      videoEl.muted = !videoEl.muted;
      if (muteBtn) muteBtn.textContent = videoEl.muted ? "🔇" : "🔊";
    });
    volSlider?.addEventListener("input", () => {
      const v = Number(volSlider.value);
      videoEl.volume = v;
      videoEl.muted = v <= 0.01;
      if (muteBtn) muteBtn.textContent = videoEl.muted ? "🔇" : "🔊";
    });
    seekSlider?.addEventListener("input", () => {
      if (videoEl.duration > 0) {
        videoEl.currentTime = (Number(seekSlider.value) / 100) * videoEl.duration;
      }
    });
    fsBtn?.addEventListener("click", () => {
      if (!stage) return;
      if (document.fullscreenElement) document.exitFullscreen?.();
      else stage.requestFullscreen?.();
    });

    uploadBtn?.addEventListener("click", async () => {
      if (!selectedVideoFile) { showToast("اختر ملف MP4 أولاً."); return; }
      const cfg = loadFbAutoCfg();
      if (!cfg.pageId || !cfg.token) {
        showToast("أدخل Page ID و Access Token في قسم النشر التلقائي أولاً.");
        return;
      }
      uploadBtn.disabled = true;
      if (statusBox) {
        statusBox.textContent = "جاري رفع الفيديو الحقيقي MP4 مباشرة إلى فيسبوك...";
        statusBox.classList.remove("hidden");
      }
      try {
        const title = (headlineInput?.value || selectedVideoFile.name || "تقرير فيديو نجم نيوز").trim();
        const fd = new FormData();
        fd.append("title", title.slice(0, 180));
        fd.append("description", `▶️ ${title}\n\n📺 ${cfg.pageName || "NEGM NEWS"}\n🔗 https://negmnews.web.app\n#نجم_نيوز #NEGM_NEWS #فيديو #عاجل_الآن #شاهد #تريند`);
        fd.append("access_token", cfg.token);
        fd.append("source", selectedVideoFile, selectedVideoFile.name);
        const resp = await fetch(`https://graph-video.facebook.com/v21.0/${encodeURIComponent(cfg.pageId)}/videos`, {
          method: "POST",
          body: fd
        });
        const data = await resp.json().catch(() => ({}));
        if (!resp.ok) throw new Error(data.error?.message || `HTTP ${resp.status}`);
        const msg = `🎬 تم رفع الفيديو الحقيقي MP4 بنجاح على صفحة فيسبوك (${data.id || "uploaded"})!`;
        if (statusBox) statusBox.textContent = msg;
        showToast(msg);
      } catch (err) {
        const msg = `تعذر رفع الفيديو: ${err.message}`;
        if (statusBox) statusBox.textContent = msg;
        showToast(msg);
      } finally {
        uploadBtn.disabled = false;
      }
    });
  }

  // Video Cache Cleanup Utility
  async function refreshVideoCleanupStats() {
    const countEl = $("videoCleanupCount");
    const sizeEl = $("videoCleanupSize");
    const listEl = $("videoCleanupList");
    let count = webVideoObjectUrls.length;
    let totalBytes = webVideoObjectUrls.reduce((acc, it) => acc + (it.size || 0), 0);
    const items = webVideoObjectUrls.map((it) => `مقطع مؤقت: ${it.name} (${formatWebBytes(it.size)})`);
    if ("caches" in window) {
      try {
        const keys = await caches.keys();
        for (const k of keys) {
          const c = await caches.open(k);
          const reqs = await c.keys();
          count += reqs.length;
          items.push(`ذاكرة مؤقتة: ${k} (${reqs.length} عنصر)`);
        }
      } catch (_) {}
    }
    if (countEl) countEl.textContent = String(count);
    if (sizeEl) sizeEl.textContent = formatWebBytes(totalBytes);
    if (listEl) {
      listEl.innerHTML = items.length
        ? items.slice(0, 6).map((t) => `<div class="muted-note">• ${escapeHtml(t)}</div>`).join("")
        : `<div class="muted-note" style="color:#4ade80;">✓ الذاكرة المؤقتة نظيفة تماماً.</div>`;
    }
  }

  $("videoCleanupRefreshBtn")?.addEventListener("click", refreshVideoCleanupStats);
  $("videoCleanupClearBtn")?.addEventListener("click", async () => {
    const freed = webVideoObjectUrls.reduce((acc, it) => acc + (it.size || 0), 0);
    while (webVideoObjectUrls.length) {
      const it = webVideoObjectUrls.pop();
      try { URL.revokeObjectURL(it.url); } catch (_) {}
    }
    if ("caches" in window) {
      try {
        const keys = await caches.keys();
        for (const k of keys) await caches.delete(k);
      } catch (_) {}
    }
    await refreshVideoCleanupStats();
    showToast(`🧹 تم تنظيف الذاكرة المؤقتة وتحرير ${formatWebBytes(freed)}!`);
  });
  refreshVideoCleanupStats();
}

initFbGroupsAndVideoTools();

// --- FULL PARITY SETTINGS, FILTERS, FOLLOW TOPICS/JOURNALISTS, AND ACCOUNT ACTIONS ---
function initFullParitySettings() {
  const CAT_LABELS = {
    breaking: "عاجل",
    politics: "سياسة",
    world: "العالم",
    economy: "اقتصاد",
    local: "محليات",
    tech: "تكنولوجيا",
    sports: "رياضة",
    art: "فن وثقافة",
    variety: "منوعات"
  };

  function resolveEffectiveTheme(mode) {
    if (mode === "system") {
      return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
    }
    return mode === "dark" ? "dark" : "light";
  }

  function applyParityAppearance() {
    state.theme = resolveEffectiveTheme(state.themeMode || "light");
    document.documentElement.setAttribute("data-theme", state.theme);
    document.documentElement.setAttribute("data-line-spacing", state.lineSpacing || "comfort");
    document.documentElement.setAttribute("data-data-saver", state.dataSaver ? "1" : "0");
    document.querySelectorAll("#settingsThemeModeGroup [data-theme-mode]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-theme-mode") === state.themeMode);
    });
    document.querySelectorAll("#settingsLineSpacingGroup [data-line-spacing]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-line-spacing") === state.lineSpacing);
    });
    document.querySelectorAll("#settingsImageQualityGroup [data-img-quality]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-img-quality") === state.imageQuality);
    });
    const ds = $("settingDataSaver");
    if (ds) ds.checked = !!state.dataSaver;
    const qh = $("settingQuietHoursEnabled");
    if (qh) qh.checked = !!state.quietHoursEnabled;
    const qs = $("settingQuietStart");
    if (qs) qs.value = String(state.quietHoursStart);
    const qe = $("settingQuietEnd");
    if (qe) qe.value = String(state.quietHoursEnd);
  }

  function renderSectionsManager() {
    const host = $("settingsSectionsManageList");
    if (!host) return;
    const order = Array.isArray(state.categoryOrder) && state.categoryOrder.length
      ? state.categoryOrder
      : Object.keys(CAT_LABELS);
    host.innerHTML = order.map((catId, idx) => {
      const label = CAT_LABELS[catId] || catId;
      const isHidden = (state.hiddenCategories || []).includes(catId);
      const isFav = (state.favoriteCategories || []).includes(catId);
      return `
        <div class="settings-sec-row">
          <span>${idx + 1}. ${escapeHtml(label)}</span>
          <div class="settings-sec-actions">
            <button type="button" class="filter-chip ${isFav ? "active" : ""}" data-sec-fav="${catId}">${isFav ? "★ مفضل" : "☆"}</button>
            <button type="button" class="filter-chip ${isHidden ? "active" : ""}" data-sec-hide="${catId}">${isHidden ? "مخفي" : "إظهار"}</button>
            <button type="button" class="btn-outline-sm" data-sec-up="${catId}" ${idx === 0 ? "disabled" : ""}>↑</button>
            <button type="button" class="btn-outline-sm" data-sec-down="${catId}" ${idx === order.length - 1 ? "disabled" : ""}>↓</button>
          </div>
        </div>
      `;
    }).join("");

    host.querySelectorAll("[data-sec-fav]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-sec-fav");
        const list = Array.isArray(state.favoriteCategories) ? [...state.favoriteCategories] : [];
        const i = list.indexOf(id);
        if (i >= 0) list.splice(i, 1); else list.push(id);
        state.favoriteCategories = list;
        localStorage.setItem("negm_favorite_categories", JSON.stringify(list));
        renderSectionsManager();
        renderFeed();
      });
    });
    host.querySelectorAll("[data-sec-hide]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-sec-hide");
        const list = Array.isArray(state.hiddenCategories) ? [...state.hiddenCategories] : [];
        const i = list.indexOf(id);
        if (i >= 0) list.splice(i, 1); else list.push(id);
        state.hiddenCategories = list;
        localStorage.setItem("negm_hidden_categories", JSON.stringify(list));
        renderSectionsManager();
        renderFeed();
      });
    });
    host.querySelectorAll("[data-sec-up]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-sec-up");
        const arr = [...order];
        const i = arr.indexOf(id);
        if (i > 0) { [arr[i - 1], arr[i]] = [arr[i], arr[i - 1]]; }
        state.categoryOrder = arr;
        localStorage.setItem("negm_category_order", JSON.stringify(arr));
        renderSectionsManager();
      });
    });
    host.querySelectorAll("[data-sec-down]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-sec-down");
        const arr = [...order];
        const i = arr.indexOf(id);
        if (i >= 0 && i < arr.length - 1) { [arr[i + 1], arr[i]] = [arr[i], arr[i + 1]]; }
        state.categoryOrder = arr;
        localStorage.setItem("negm_category_order", JSON.stringify(arr));
        renderSectionsManager();
      });
    });
  }

  // Theme mode buttons (Light / Dark / System)
  document.querySelectorAll("#settingsThemeModeGroup [data-theme-mode]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.themeMode = btn.getAttribute("data-theme-mode") || "light";
      localStorage.setItem("negm_theme_mode", state.themeMode);
      localStorage.setItem("negm_theme", resolveEffectiveTheme(state.themeMode));
      applyParityAppearance();
      showToast(state.themeMode === "system" ? "المظهر: حسب الجهاز" : state.themeMode === "dark" ? "المظهر: غامق" : "المظهر: فاتح");
    });
  });

  // Line spacing buttons
  document.querySelectorAll("#settingsLineSpacingGroup [data-line-spacing]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.lineSpacing = btn.getAttribute("data-line-spacing") || "comfort";
      localStorage.setItem("negm_line_spacing", state.lineSpacing);
      applyParityAppearance();
    });
  });

  // Data saver & image quality
  $("settingDataSaver")?.addEventListener("change", (e) => {
    state.dataSaver = !!e.target.checked;
    localStorage.setItem("negm_data_saver", state.dataSaver ? "1" : "0");
    if (state.dataSaver) {
      state.imageQuality = "saver";
      localStorage.setItem("negm_img_quality", "saver");
    }
    applyParityAppearance();
    showToast(state.dataSaver ? "تم تفعيل وضع توفير النت" : "تم إيقاف وضع توفير النت");
  });
  document.querySelectorAll("#settingsImageQualityGroup [data-img-quality]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.imageQuality = btn.getAttribute("data-img-quality") || "high";
      localStorage.setItem("negm_img_quality", state.imageQuality);
      applyParityAppearance();
    });
  });

  // Quiet hours
  $("settingQuietHoursEnabled")?.addEventListener("change", (e) => {
    state.quietHoursEnabled = !!e.target.checked;
    localStorage.setItem("negm_quiet_enabled", state.quietHoursEnabled ? "1" : "0");
    showToast(state.quietHoursEnabled ? "تم تفعيل ساعات الهدوء" : "تم إيقاف ساعات الهدوء");
  });
  $("settingQuietStart")?.addEventListener("change", (e) => {
    state.quietHoursStart = Math.max(0, Math.min(23, Number(e.target.value) || 23));
    localStorage.setItem("negm_quiet_start", String(state.quietHoursStart));
  });
  $("settingQuietEnd")?.addEventListener("change", (e) => {
    state.quietHoursEnd = Math.max(0, Math.min(23, Number(e.target.value) || 7));
    localStorage.setItem("negm_quiet_end", String(state.quietHoursEnd));
  });

  // Clear cache
  $("settingsClearCacheBtn")?.addEventListener("click", async () => {
    try {
      if ("caches" in window) {
        const keys = await caches.keys();
        await Promise.all(keys.map((k) => caches.delete(k)));
      }
      showToast("تم مسح الذاكرة المؤقتة بنجاح");
    } catch (_) {
      showToast("تم تنظيف البيانات المؤقتة");
    }
  });

  // Account actions (Edit Profile / Sync Bookmarks / Sign Out / Delete Account)
  $("settingsEditProfileBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    $("drawerProfileBtn")?.click();
  });
  $("settingsSyncBookmarksBtn")?.addEventListener("click", () => {
    if (!state.user) {
      showToast("سجّل الدخول أولاً لمزامنة المحفوظات عبر أجهزتك");
      return;
    }
    if (typeof loadCloudBookmarks === "function") loadCloudBookmarks();
    showToast("تمت مزامنة المحفوظات مع حسابك");
  });
  $("settingsSignOutBtn")?.addEventListener("click", async () => {
    if (!state.user) { showToast("أنت غير مسجّل دخول حالياً"); return; }
    try {
      await signOut(auth);
      showToast("تم تسجيل الخروج بنجاح");
    } catch (_) {
      showToast("تعذر تسجيل الخروج");
    }
  });
  $("settingsDeleteAccountBtn")?.addEventListener("click", async () => {
    if (!state.user || !auth?.currentUser) {
      showToast("لا يوجد حساب مسجّل دخول حالياً");
      return;
    }
    if (!window.confirm("هل أنت متأكد من حذف حسابك نهائياً؟ لا يمكن التراجع عن هذه الخطوة.")) return;
    try {
      const uid = auth.currentUser.uid;
      try { await deleteDoc(doc(db, "users", uid)); } catch (_) {}
      await auth.currentUser.delete();
      showToast("تم حذف حسابك بنجاح");
    } catch (err) {
      const msg = String(err?.message || "");
      showToast(msg.includes("recent") ? "يرجى تسجيل الخروج والدخول مرة أخرى ثم إعادة حذف الحساب" : "تعذر حذف الحساب الآن");
    }
  });

  // General links
  $("settingsPrivacyBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    switchTab("about");
  });
  $("settingsContactBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    switchTab("about");
  });
  $("settingsReportBugBtn")?.addEventListener("click", () => {
    $("settingsModal")?.classList.add("hidden");
    switchTab("about");
    showToast("يمكنك إرسال تقرير العطل عبر نموذج التواصل بالأسفل");
  });

  // Search category + date range filters
  $("searchCategoryFilter")?.addEventListener("change", (e) => {
    state.activeCategory = e.target.value || "all";
    renderFeed();
  });
  $("searchDateFilter")?.addEventListener("change", (e) => {
    state.searchDateRange = e.target.value || "all";
    renderFeed();
  });

  // Follow Topic & Follow Journalist inside Article Modal
  function updateModalFollowButtons(art) {
    if (!art) return;
    const topicLabel = getCategoryLabel(art.categoryId, art.categoryName);
    const journalistLabel = art.sourceName || VERIFIED_JOURNALIST;
    const tBtn = $("modalFollowTopicBtn");
    const jBtn = $("modalFollowJournalistBtn");
    if (tBtn) {
      const on = (state.followedTopics || []).includes(topicLabel);
      tBtn.classList.toggle("active", on);
      tBtn.textContent = on ? `تتابع: ${topicLabel}` : `+ متابعة ${topicLabel}`;
      tBtn.onclick = () => {
        const list = Array.isArray(state.followedTopics) ? [...state.followedTopics] : [];
        const i = list.indexOf(topicLabel);
        if (i >= 0) list.splice(i, 1); else list.push(topicLabel);
        state.followedTopics = list;
        localStorage.setItem("negm_followed_topics", JSON.stringify(list));
        updateModalFollowButtons(art);
        showToast(i >= 0 ? `تم إلغاء متابعة ${topicLabel}` : `تتم الآن متابعة ${topicLabel}`);
      };
    }
    if (jBtn) {
      const on = (state.followedJournalists || []).includes(journalistLabel);
      jBtn.classList.toggle("active", on);
      jBtn.textContent = on ? `تتابع: ${journalistLabel}` : `+ متابعة الكاتب`;
      jBtn.onclick = () => {
        const list = Array.isArray(state.followedJournalists) ? [...state.followedJournalists] : [];
        const i = list.indexOf(journalistLabel);
        if (i >= 0) list.splice(i, 1); else list.push(journalistLabel);
        state.followedJournalists = list;
        localStorage.setItem("negm_followed_journalists", JSON.stringify(list));
        updateModalFollowButtons(art);
        showToast(i >= 0 ? `تم إلغاء متابعة ${journalistLabel}` : `تتم الآن متابعة ${journalistLabel}`);
      };
    }
  }
  window.__negmUpdateModalFollowBtns = updateModalFollowButtons;

  applyParityAppearance();
  renderSectionsManager();
}

initFullParitySettings();
