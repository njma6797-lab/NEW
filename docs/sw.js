const CACHE_NAME = "negm-news-v7";
const APP_SHELL = [
  "./",
  "./index.html",
  "./styles.css",
  "./newsroom.css",
  "./negm-suite.css",
  "./qr-gen.js",
  "./newsroom.js",
  "./my-key.html",
  "./services.html",
  "./owner.html",
  "./manifest.webmanifest",
  "./assets/logo.png",
  "./assets/n-icon.png"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) =>
      Promise.allSettled(APP_SHELL.map((url) => cache.add(url)))
    ).then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("message", (event) => {
  if (event.data && event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
});

// PWA Offline Reading: stale-while-revalidate for static assets, network-first with cache fallback for HTML & API GETs
self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  let url;
  try {
    url = new URL(req.url);
  } catch (_) {
    return;
  }
  if (url.protocol !== "http:" && url.protocol !== "https:") return;

  // Never intercept cross-origin writes or Firebase Auth/Firestore streams
  const isSameOrigin = url.origin === self.location.origin;
  if (!isSameOrigin) return;

  const isHtml = req.mode === "navigate" || (req.headers.get("accept") || "").includes("text/html");
  if (isHtml) {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((c) => c.put(req, copy)).catch(() => {});
          }
          return res;
        })
        .catch(() => caches.match(req).then((hit) => hit || caches.match("./index.html")))
    );
    return;
  }

  event.respondWith(
    caches.match(req).then((cached) => {
      const network = fetch(req)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((c) => c.put(req, copy)).catch(() => {});
          }
          return res;
        })
        .catch(() => cached);
      return cached || network;
    })
  );
});

// Handle standard Web Push payloads when delivered by push servers
self.addEventListener("push", (event) => {
  let payload = {
    title: "عاجل • NEGM NEWS | نجم نيوز",
    body: "تم نشر خبر عاجل جديد — اضغط لقراءة التفاصيل.",
    newsId: "",
    downloadUrl: "",
    image: "./assets/og-banner.jpg",
    silent: false
  };

  try {
    if (event.data) {
      const parsed = event.data.json();
      payload = {
        title: parsed.title || parsed.notification?.title || payload.title,
        body: parsed.body || parsed.notification?.body || payload.body,
        newsId: parsed.newsId || parsed.data?.newsId || "",
        downloadUrl: parsed.downloadUrl || parsed.data?.downloadUrl || "",
        image: parsed.image || parsed.notification?.image || payload.image,
        silent: Boolean(parsed.silent)
      };
    }
  } catch (_) {
    if (event.data) {
      payload.body = event.data.text();
    }
  }

  const actions = payload.downloadUrl
    ? [{ action: "download", title: "تنزيل التحديث" }]
    : payload.newsId
    ? [
        { action: "listen", title: "🔊 استمع" },
        { action: "save", title: "🔖 حفظ" },
        { action: "share", title: "↗ مشاركة" }
      ]
    : [];

  event.waitUntil(
    self.registration.showNotification(payload.title, {
      body: payload.body,
      icon: "./assets/logo.png",
      badge: "./assets/n-icon.png",
      image: payload.image || undefined,
      dir: "rtl",
      lang: "ar",
      silent: payload.silent,
      tag: payload.downloadUrl
        ? "negm-app-update"
        : payload.newsId
        ? `negm-breaking-${payload.newsId}`
        : "negm-breaking-live",
      renotify: true,
      actions,
      data: { newsId: payload.newsId, downloadUrl: payload.downloadUrl }
    })
  );
});

// Open matching news article or trigger Listen/Save/Share action when user taps notification
self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const action = event.action || "";
  const downloadUrl = event.notification.data?.downloadUrl || "";
  const newsId = event.notification.data?.newsId || "";

  if (downloadUrl) {
    event.waitUntil(
      self.clients.openWindow ? self.clients.openWindow(downloadUrl) : Promise.resolve()
    );
    return;
  }

  let queryStr = newsId ? `?news=${encodeURIComponent(newsId)}` : "";
  if (newsId && (action === "listen" || action === "save" || action === "share")) {
    queryStr += `&notif_action=${encodeURIComponent(action)}`;
  }

  const targetUrl = queryStr
    ? new URL(`./${queryStr}`, self.registration.scope).href
    : self.registration.scope;

  event.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ("focus" in client) {
          client.postMessage({ type: "OPEN_NEWS", newsId, action });
          return client.focus();
        }
      }
      if (self.clients.openWindow) {
        return self.clients.openWindow(targetUrl);
      }
      return undefined;
    })
  );
});
