const CACHE_NAME = "negm-news-v3";

self.addEventListener("install", (event) => {
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(self.clients.claim());
});

// Handle standard Web Push payloads when delivered by push server
self.addEventListener("push", (event) => {
  let payload = {
    title: "عاجل • NEGM NEWS | نجم نيوز",
    body: "تم نشر خبر عاجل جديد — اضغط لقراءة التفاصيل.",
    newsId: "",
    downloadUrl: "",
    image: "./assets/logo.png"
  };
  try {
    if (event.data) {
      const parsed = event.data.json();
      payload = {
        title: parsed.title || parsed.notification?.title || payload.title,
        body: parsed.body || parsed.notification?.body || payload.body,
        newsId: parsed.newsId || parsed.data?.newsId || "",
        downloadUrl: parsed.downloadUrl || parsed.data?.downloadUrl || "",
        image: parsed.image || parsed.notification?.image || payload.image
      };
    }
  } catch (_) {
    if (event.data) {
      payload.body = event.data.text();
    }
  }

  const actions = payload.downloadUrl
    ? [{ action: "download", title: "تنزيل التحديث" }]
    : [];

  event.waitUntil(
    self.registration.showNotification(payload.title, {
      body: payload.body,
      icon: "./assets/logo.png",
      badge: "./assets/n-icon.png",
      image: payload.image || undefined,
      dir: "rtl",
      lang: "ar",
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

// Open matching news article or update download URL when user taps notification
self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const downloadUrl = event.notification.data?.downloadUrl || "";
  const newsId = event.notification.data?.newsId || "";

  if (downloadUrl) {
    event.waitUntil(
      self.clients.openWindow ? self.clients.openWindow(downloadUrl) : Promise.resolve()
    );
    return;
  }

  const targetUrl = newsId
    ? new URL(`./?news=${encodeURIComponent(newsId)}`, self.registration.scope).href
    : self.registration.scope;

  event.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ("focus" in client) {
          client.postMessage({ type: "OPEN_NEWS", newsId });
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
