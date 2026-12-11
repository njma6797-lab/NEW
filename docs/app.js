import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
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

// --- FIREBASE CONFIG (MATCHES ANDROID APP EXACTLY) ---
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

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DB_ID);
const storage = getStorage(app);

// --- CANONICAL CATEGORIES (MATCHES NewsModels.kt) ---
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

// --- LIVE TV CHANNELS (MATCHES LiveStreamsScreen.kt) ---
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

// --- LIVE RSS WIRE FEEDS (MIRRORS RssWireClient.kt) ---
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

// --- APPLICATION STATE ---
const state = {
  lang: localStorage.getItem("negm_lang") || "ar",
  theme: localStorage.getItem("negm_theme") || "dark",
  activeTab: "home",
  activeCategory: "all",
  sourceFilter: "all",
  searchQuery: "",
  user: null,
  isAdmin: false,
  isPrimaryOwner: false,
  cloudArticles: [],
  adminAllArticles: [],
  wireArticles: [],
  breakingItems: [],
  categories: [...DEFAULT_CATEGORIES],
  bookmarksMap: new Map(),
  appSettings: { commentsEnabled: true, breakingTickerEnabled: true, aboutSummary: "" },
  activeChannelId: LIVE_TV_CHANNELS[0].id,
  openArticle: null,
  fbPosterArticle: null,
  unsubComments: null,
  unsubAdmin: []
};

// --- DOM SHORTCUTS ---
const $ = (id) => document.getElementById(id);

function showToast(msg) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => t.classList.add("hidden"), 3200);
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

// --- THEME & LANGUAGE ---
function applyThemeAndLang() {
  document.documentElement.setAttribute("data-theme", state.theme);
  document.documentElement.setAttribute("lang", state.lang);
  document.documentElement.setAttribute("dir", state.lang === "en" ? "ltr" : "rtl");
  $("themeToggleBtn").textContent = state.theme === "dark" ? "☀️" : "🌙";
  $("langToggleBtn").textContent = state.lang === "ar" ? "EN" : "AR";

  const dict = state.lang === "en"
    ? {
        breaking_label: "BREAKING",
        brand_tagline: "Live Broadcast Newsroom • NEGM NEWS",
        sign_in: "Google Sign-In",
        tab_home: "Home",
        tab_live: "Live TV 24/7",
        tab_bookmarks: "Saved",
        tab_about: "About & App",
        tab_owner: "Owner Panel",
        refresh: "Refresh Wire"
      }
    : {
        breaking_label: "عاجل",
        brand_tagline: "غرفة الأخبار المباشرة • نجم نيوز",
        sign_in: "دخول Google",
        tab_home: "الرئيسية",
        tab_live: "البث المباشر 24/7",
        tab_bookmarks: "المحفوظات",
        tab_about: "عن نجم نيوز والتطبيق",
        tab_owner: "لوحة المالك",
        refresh: "تحديث الأخبار"
      };

  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const k = el.getAttribute("data-i18n");
    if (dict[k]) el.textContent = dict[k];
  });

  $("searchInput").placeholder = state.lang === "en"
    ? "Search headlines, categories, or keywords..."
    : "ابحث في العناوين، الأقسام، أو الكلمات المفتاحية...";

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
  const allLabel = state.lang === "en" ? "All News" : "الكل";
  let html = `<button class="cat-chip ${state.activeCategory === "all" ? "active" : ""}" data-cat="all" type="button">${allLabel}</button>`;
  for (const c of state.categories) {
    const label = state.lang === "en" ? (c.en || c.name) : (c.ar || c.name);
    html += `<button class="cat-chip ${state.activeCategory === c.id ? "active" : ""}" data-cat="${escapeHtml(c.id)}" type="button">${escapeHtml(label)}</button>`;
  }
  strip.innerHTML = html;

  // Populate editor category dropdown
  const select = $("artCategory");
  if (select) {
    const prev = select.value;
    select.innerHTML = state.categories
      .map((c) => `<option value="${escapeHtml(c.id)}">${escapeHtml(c.ar || c.name)}</option>`)
      .join("");
    if (prev) select.value = prev;
  }
}

// --- ARTICLE NORMALIZATION & MERGING ---
function getAllDisplayArticles() {
  const cloud = state.cloudArticles.map((a) => ({ ...a, isWire: false }));
  const wire = state.wireArticles.map((a) => ({ ...a, isWire: true }));

  let merged = [];
  if (state.sourceFilter === "cloud") merged = cloud;
  else if (state.sourceFilter === "wire") merged = wire;
  else merged = [...cloud, ...wire];

  // Deduplicate by normalized title
  const seen = new Set();
  merged = merged.filter((item) => {
    const key = (item.title || "").trim().toLowerCase();
    if (!key || seen.has(key)) return false;
    seen.add(key);
    return true;
  });

  // Sort: pinned first, then breaking, then newest timestamp
  merged.sort((a, b) => {
    if (Boolean(a.pinned) !== Boolean(b.pinned)) return a.pinned ? -1 : 1;
    if (Boolean(a.breaking) !== Boolean(b.breaking)) return a.breaking ? -1 : 1;
    return (b.publishedMs || 0) - (a.publishedMs || 0);
  });

  // Filter by category
  if (state.activeCategory !== "all") {
    merged = merged.filter((a) =>
      state.activeCategory === "breaking" ? (a.breaking || a.categoryId === "breaking") : a.categoryId === state.activeCategory
    );
  }

  // Filter by search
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

// --- RENDER FEED ---
function renderFeed() {
  const items = getAllDisplayArticles();
  const heroBox = $("heroContainer");
  const grid = $("newsGrid");
  const empty = $("feedEmptyState");

  if (!items.length) {
    heroBox.innerHTML = "";
    grid.innerHTML = "";
    empty.classList.remove("hidden");
    return;
  }
  empty.classList.add("hidden");

  const [hero, ...rest] = items;
  const heroImg = hero.imageUrl || "./assets/news-fallback.jpg";
  heroBox.innerHTML = `
    <article class="hero-card" data-open-id="${escapeHtml(hero.id)}">
      <div class="hero-media">
        <img class="cover" src="${escapeHtml(heroImg)}" alt="${escapeHtml(hero.title)}" onerror="this.src='./assets/news-fallback.jpg'" />
        <img class="img-watermark-badge" src="./assets/logo.png" alt="NEGM NEWS" />
      </div>
      <div class="hero-body">
        <div class="hero-badges">
          <span class="cat-badge">${escapeHtml(getCategoryLabel(hero.categoryId, hero.categoryName))}</span>
          ${hero.breaking ? `<span class="breaking-pill">⚡ ${state.lang === "en" ? "BREAKING" : "عاجل"}</span>` : ""}
          ${hero.pinned ? `<span class="cat-badge">📌 ${state.lang === "en" ? "Pinned" : "مثبّت"}</span>` : ""}
        </div>
        <h1 class="hero-title">${escapeHtml(hero.title)}</h1>
        <p class="hero-summary">${escapeHtml(hero.summary || (hero.content || "").slice(0, 180))}</p>
        <div class="modal-meta">
          <span>✓ ${escapeHtml(hero.authorName || VERIFIED_JOURNALIST)}</span>
          <span>•</span>
          <span>${escapeHtml(hero.sourceName || "نجم نيوز")}</span>
          <span>•</span>
          <span>${formatTimeAgo(hero.publishedMs)}</span>
        </div>
      </div>
    </article>
  `;

  grid.innerHTML = rest.map((art) => renderArticleCardHtml(art)).join("");
}

function renderArticleCardHtml(art) {
  const isSaved = state.bookmarksMap.has(safeDocId(art.id));
  const img = art.imageUrl || "./assets/news-fallback.jpg";
  return `
    <article class="news-card">
      <div class="card-media" data-open-id="${escapeHtml(art.id)}">
        <img class="cover" loading="lazy" src="${escapeHtml(img)}" alt="${escapeHtml(art.title)}" onerror="this.src='./assets/news-fallback.jpg'" />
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
          <span class="journalist-mini">✓ ${escapeHtml(art.authorName || VERIFIED_JOURNALIST)}</span>
          <div class="card-actions">
            <button class="icon-btn ${isSaved ? "bookmarked" : ""}" data-bookmark-id="${escapeHtml(art.id)}" type="button" title="حفظ">🔖</button>
            <button class="btn-fb-sm" data-fb-id="${escapeHtml(art.id)}" type="button" title="نشر على فيسبوك">f</button>
          </div>
        </div>
      </div>
    </article>
  `;
}

// --- TICKER ---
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
    for (const w of state.wireArticles.slice(0, 6)) {
      headlines.push({ title: w.title, newsId: w.id });
    }
  }
  if (!headlines.length) return;

  const doubled = [...headlines, ...headlines];
  track.innerHTML = doubled
    .map((h) => `<span class="ticker-item" data-open-id="${escapeHtml(h.newsId)}">${escapeHtml(h.title)}</span>`)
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
  $("modalArticleImg").src = art.imageUrl || "./assets/news-fallback.jpg";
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
  $("modalExtraGallery").innerHTML = extra
    .map((u) => `<img src="${escapeHtml(u)}" alt="" loading="lazy" />`)
    .join("");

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

  // Increment view if signed in & cloud article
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

// --- BOOKMARKS (LOCAL + FIRESTORE SYNC) ---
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
  const arr = Array.from(state.bookmarksMap.values());
  localStorage.setItem("negm_bookmarks", JSON.stringify(arr));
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
      }).catch((err) => console.warn("Bookmark cloud sync:", err));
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

// --- FACEBOOK VIRAL POST STUDIO (CANVAS WITH LOGO + BROADCAST CURVED ARCS) ---
function buildViralCaption(art) {
  const shareUrl = `${window.location.origin}${window.location.pathname}?news=${encodeURIComponent(art.id)}`;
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
  ctx.fillStyle = "#070c17";
  ctx.fillRect(0, 0, W, H);

  const coverImg = await loadImageSafe(art.imageUrl || "./assets/news-fallback.jpg") || await loadImageSafe("./assets/news-fallback.jpg");
  if (coverImg) {
    const scale = Math.max(W / coverImg.width, H / coverImg.height);
    const dw = coverImg.width * scale;
    const dh = coverImg.height * scale;
    ctx.drawImage(coverImg, (W - dw) / 2, (H - dh) / 2, dw, dh);
  }

  // Dark editorial scrim
  const grad = ctx.createLinearGradient(0, 0, 0, H);
  grad.addColorStop(0, "rgba(7,12,23,0.35)");
  grad.addColorStop(0.5, "rgba(7,12,23,0.55)");
  grad.addColorStop(1, "rgba(7,12,23,0.95)");
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, W, H);

  // Dual Curved Broadcast Swoosh Arcs (matching ImageWatermarkProcessor.kt)
  ctx.save();
  ctx.strokeStyle = "#06b6d4";
  ctx.lineWidth = 7;
  ctx.beginPath();
  ctx.moveTo(0, H * 0.72);
  ctx.bezierCurveTo(W * 0.3, H * 0.54, W * 0.68, H * 0.88, W, H * 0.68);
  ctx.stroke();

  ctx.strokeStyle = "#ff4d2e";
  ctx.lineWidth = 5;
  ctx.beginPath();
  ctx.moveTo(0, H * 0.76);
  ctx.bezierCurveTo(W * 0.34, H * 0.58, W * 0.72, H * 0.92, W, H * 0.73);
  ctx.stroke();
  ctx.restore();

  // Official Logo Badge Top-Right
  const logoImg = await loadImageSafe("./assets/logo.png");
  if (logoImg) {
    ctx.save();
    ctx.beginPath();
    ctx.roundRect(W - 124, 28, 92, 92, 18);
    ctx.clip();
    ctx.drawImage(logoImg, W - 124, 28, 92, 92);
    ctx.restore();
  }

  // Category / Breaking Pill Top-Left
  const badgeText = art.breaking ? "عاجل • NEGM NEWS" : getCategoryLabel(art.categoryId, art.categoryName);
  ctx.fillStyle = art.breaking ? "#ff4d2e" : "#06b6d4";
  ctx.beginPath();
  ctx.roundRect(36, 36, 260, 44, 22);
  ctx.fill();
  ctx.fillStyle = "#ffffff";
  ctx.font = "800 20px Cairo, sans-serif";
  ctx.textAlign = "center";
  ctx.fillText(badgeText, 166, 65);

  // Headline & Footer
  ctx.textAlign = "right";
  ctx.fillStyle = "#ffffff";
  ctx.font = "900 34px Cairo, sans-serif";
  wrapCanvasText(ctx, art.title, W - 44, H - 155, W - 88, 46, 2);

  ctx.fillStyle = "#fbbf24";
  ctx.font = "700 20px Cairo, sans-serif";
  ctx.fillText("fb.com/N3gmNews  •  NEGM NEWS | نجم نيوز", W - 44, H - 36);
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

// --- LIVE TV RENDERER ---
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

// --- FIRESTORE DATA SUBSCRIPTIONS ---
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
  // Published News
  onSnapshot(
    query(collection(db, "news"), where("status", "==", "published"), limit(100)),
    (snap) => {
      state.cloudArticles = snap.docs.map((d) => normalizeFirestoreArticle(d.id, d.data()));
      $("syncStatusPill").textContent = `متزامن لحظياً (${state.cloudArticles.length} خبر من غرفة الأخبار)`;
      renderFeed();
      renderBreakingTicker();
    },
    (err) => {
      console.warn("Firestore news listener:", err);
      $("syncStatusPill").textContent = "بث الوكالات المباشر (تحقق من صلاحيات الشبكة)";
    }
  );

  // Breaking News Ticker
  onSnapshot(
    query(collection(db, "breaking_news"), where("active", "==", true), limit(30)),
    (snap) => {
      state.breakingItems = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.priority || 1) - (b.priority || 1));
      renderBreakingTicker();
    },
    () => {}
  );

  // Public Settings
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

// --- RSS WIRE FETCHER FOR WEB ---
async function fetchLiveWireFeeds() {
  const feeds = state.lang === "en" ? RSS_FEEDS.en : RSS_FEEDS.ar;
  try {
    const results = await Promise.all(
      feeds.map(async (f) => {
        const apiUrl = `https://api.rss2json.com/v1/api.json?rss_url=${encodeURIComponent(f.url)}`;
        const res = await fetch(apiUrl);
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
            publishedMs: Date.parse(item.pubDate) || Date.now()
          };
        });
      })
    );
    state.wireArticles = results.flat().filter((a) => a.title);
    renderFeed();
    renderBreakingTicker();
  } catch (e) {
    console.warn("RSS wire fetch skipped:", e);
  }
}

// --- GOOGLE AUTH & ADMIN DETECTION ---
async function handleAuthChange(user) {
  state.user = user;
  state.isAdmin = false;
  state.isPrimaryOwner = false;
  state.unsubAdmin.forEach((u) => u());
  state.unsubAdmin = [];

  if (!user) {
    $("authBtnLabel").textContent = state.lang === "en" ? "Google Sign-In" : "دخول Google";
    $("authAvatar").classList.add("hidden");
    $("ownerTabBtn").classList.add("hidden");
    if (state.activeTab === "owner") switchTab("home");
    loadGuestBookmarks();
    return;
  }

  $("authBtnLabel").textContent = user.displayName ? user.displayName.split(" ")[0] : "حسابي";
  if (user.photoURL) {
    $("authAvatar").style.backgroundImage = `url('${user.photoURL}')`;
    $("authAvatar").classList.remove("hidden");
  }

  // Sync user profile doc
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
        notificationsEnabled: true,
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

  // Subscribe cloud bookmarks
  const unsubBm = onSnapshot(collection(db, "users", user.uid, "bookmarks"), (snap) => {
    for (const d of snap.docs) {
      const bm = d.data();
      state.bookmarksMap.set(d.id, { ...bm, id: bm.newsId || d.id });
    }
    renderBookmarks();
    renderFeed();
  });
  state.unsubAdmin.push(unsubBm);

  // Check Owner / Moderator Privileges
  const emailLower = (user.email || "").toLowerCase();
  if (emailLower === OWNER_EMAIL && user.emailVerified) {
    state.isPrimaryOwner = true;
    state.isAdmin = true;
  } else if (emailLower && user.emailVerified) {
    try {
      const modSnap = await getDoc(doc(db, "moderators", emailLower));
      if (modSnap.exists() && modSnap.data().active === true) {
        state.isAdmin = true;
      }
    } catch (_) {}
  }

  if (!state.isAdmin) {
    try {
      const roleSnap = await getDoc(doc(db, "admin_roles", user.uid));
      if (roleSnap.exists()) state.isAdmin = true;
    } catch (_) {}
  }

  if (state.isAdmin) {
    $("ownerTabBtn").classList.remove("hidden");
    $("moderatorsAdminCard").classList.toggle("hidden", !state.isPrimaryOwner);
    startAdminListeners();
  } else {
    $("ownerTabBtn").classList.add("hidden");
  }
}

// --- OWNER DASHBOARD ACTIONS ---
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

  if (state.isPrimaryOwner) {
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

  // Subtle curved broadcast accent at bottom
  ctx.strokeStyle = "#06b6d4";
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
  prog.textContent = "تم الرفع بنجاح وربط الصورة بالخبر ✓";
}

// --- TAB NAVIGATION ---
function switchTab(tabName) {
  state.activeTab = tabName;
  document.querySelectorAll(".nav-tab").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-tab") === tabName);
  });
  document.querySelectorAll(".view-section").forEach((s) => {
    s.classList.toggle("active", s.id === `view-${tabName}`);
  });
}

// --- EVENT WIRING ---
function initEvents() {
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
  });

  $("authActionBtn").addEventListener("click", async () => {
    if (state.user) {
      if (confirm("هل تريد تسجيل الخروج؟")) {
        await signOut(auth);
        showToast("تم تسجيل الخروج.");
      }
      return;
    }
    try {
      await signInWithPopup(auth, new GoogleAuthProvider());
      showToast("مرحباً بك في NEGM NEWS.");
    } catch (e) {
      showToast("تعذر تسجيل الدخول — تأكد من إضافة دومين الموقع في Firebase Authorized Domains.");
      console.error(e);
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

  document.querySelectorAll("[data-source-filter]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.sourceFilter = btn.getAttribute("data-source-filter");
      document.querySelectorAll("[data-source-filter]").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      renderFeed();
    });
  });

  // Delegated clicks across dynamic grids & ticker
  document.body.addEventListener("click", (e) => {
    const catBtn = e.target.closest("[data-cat]");
    if (catBtn) {
      state.activeCategory = catBtn.getAttribute("data-cat");
      renderCategories();
      renderFeed();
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
    if (editArtBtn) {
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
        $("editorFormTitle").textContent = "✏️ تعديل خبر منشور";
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
      return;
    }

    const delArtBtn = e.target.closest("[data-del-art]");
    if (delArtBtn) {
      const id = delArtBtn.getAttribute("data-del-art");
      if (confirm("حذف هذا الخبر نهائياً؟")) {
        deleteDoc(doc(db, "news", id)).then(() => showToast("تم حذف الخبر.")).catch(console.error);
      }
      return;
    }

    const delBrkBtn = e.target.closest("[data-del-breaking]");
    if (delBrkBtn) {
      deleteDoc(doc(db, "breaking_news", delBrkBtn.getAttribute("data-del-breaking"))).catch(console.error);
      return;
    }

    const delMsgBtn = e.target.closest("[data-del-msg]");
    if (delMsgBtn) {
      deleteDoc(doc(db, "contact_messages", delMsgBtn.getAttribute("data-del-msg"))).catch(console.error);
      return;
    }

    const delModBtn = e.target.closest("[data-del-mod]");
    if (delModBtn) {
      deleteDoc(doc(db, "moderators", delModBtn.getAttribute("data-del-mod"))).catch(console.error);
      return;
    }

    const openEl = e.target.closest("[data-open-id]");
    if (openEl) {
      const id = openEl.getAttribute("data-open-id");
      if (id) openArticleModal(id);
    }
  });

  // Modal Controls
  $("closeModalBtn").addEventListener("click", closeArticleModal);
  $("articleModal").addEventListener("click", (e) => {
    if (e.target === $("articleModal")) closeArticleModal();
  });

  $("modalBookmarkBtn").addEventListener("click", () => {
    if (state.openArticle) toggleBookmark(state.openArticle.id);
  });

  $("modalShareBtn").addEventListener("click", async () => {
    if (!state.openArticle) return;
    const shareUrl = `${window.location.origin}${window.location.pathname}?news=${encodeURIComponent(state.openArticle.id)}`;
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

  // Comment submit
  $("commentForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      showToast("سجل الدخول بحساب Google أولاً لإضافة تعليق.");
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

  // Facebook Studio Modal
  $("closeFbModalBtn").addEventListener("click", () => $("fbModal").classList.add("hidden"));
  $("copyFbCaptionBtn").addEventListener("click", async () => {
    await navigator.clipboard.writeText($("fbCaptionTextarea").value);
    showToast("تم نسخ النص والهاشتاجات الفيروسية!");
  });
  $("downloadFbPosterBtn").addEventListener("click", () => {
    const link = document.createElement("a");
    link.download = `negm-news-poster-${Date.now()}.png`;
    link.href = $("fbPosterCanvas").toDataURL("image/png");
    link.click();
  });

  // Contact Form (strictly matches firestore.rules)
  $("contactForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user) {
      try {
        await signInWithPopup(auth, new GoogleAuthProvider());
      } catch (_) {
        showToast("يتطلب إرسال الرسائل تسجيل الدخول بحساب Google.");
        return;
      }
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
      showToast("تم إرسال رسالتك إلى لوحة تحكم المالك بنجاح!");
    } catch (err) {
      console.error(err);
      showToast("تعذر إرسال الرسالة.");
    }
  });

  // Owner Article Editor Submit
  $("artImageFile").addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file) applyWatermarkAndUpload(file).catch(console.error);
  });

  $("resetEditorBtn").addEventListener("click", () => {
    $("articleEditorForm").reset();
    $("editArticleId").value = "";
    $("artSourceName").value = "نجم نيوز";
    $("artAuthorName").value = VERIFIED_JOURNALIST;
    $("editorFormTitle").textContent = "📝 نشر أو تعديل خبر";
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
      imageUrl: $("artImageUrl").value.trim() || "./assets/news-fallback.jpg",
      breaking: $("artBreaking").checked
    });
  });

  $("articleEditorForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user || !state.isAdmin) return;
    const editId = $("editArticleId").value.trim();
    const catId = $("artCategory").value;
    const catObj = state.categories.find((c) => c.id === catId);
    const catName = catObj ? catObj.ar : "الأخبار العالمية";
    const status = $("artStatus").value;
    const breaking = $("artBreaking").checked;
    const title = $("artTitle").value.trim();
    const tags = $("artTags").value
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean)
      .slice(0, 20);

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
      showToast("تعذر حفظ الخبر: تحقق من الصلاحيات والحقول.");
    }
  });

  // Breaking News Form
  $("breakingForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.user || !state.isAdmin) return;
    const text = $("breakingTextInput").value.trim();
    if (text.length < 3) return;
    try {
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
    } catch (err) {
      console.error(err);
    }
  });

  // Save Public Settings
  $("saveSettingsBtn").addEventListener("click", async () => {
    if (!state.user || !state.isAdmin) return;
    try {
      await setDoc(doc(db, "app_settings", "public"), {
        commentsEnabled: $("settingCommentsEnabled").checked,
        breakingTickerEnabled: $("settingBreakingTicker").checked,
        aboutSummary: $("aboutSummaryText").textContent.trim().slice(0, 2000),
        contactEmail: OWNER_EMAIL,
        updatedAt: serverTimestamp()
      });
      showToast("تم حفظ إعدادات المنصة.");
    } catch (err) {
      console.error(err);
    }
  });

  // Add Moderator (Owner Only)
  $("moderatorForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!state.isPrimaryOwner || !state.user) return;
    const email = $("modEmailInput").value.trim().toLowerCase();
    const displayName = $("modNameInput").value.trim().slice(0, 80);
    const role = $("modRoleSelect").value;
    try {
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
    } catch (err) {
      console.error(err);
      showToast("تعذر إضافة المشرف — تحقق من البريد والصلاحية.");
    }
  });
}

// --- BOOTSTRAP ---
loadGuestBookmarks();
applyThemeAndLang();
initEvents();
startPublicListeners();
fetchLiveWireFeeds();
onAuthStateChanged(auth, handleAuthChange);

// Deep-link handling (?news=<id> or #news/<id>)
const params = new URLSearchParams(window.location.search);
const deepNewsId = params.get("news") || (window.location.hash.startsWith("#news/") ? window.location.hash.slice(6) : "");
if (deepNewsId) {
  setTimeout(() => openArticleModal(deepNewsId), 700);
}
