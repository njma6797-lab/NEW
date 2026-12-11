const CACHE_NAME = "negm-news-v2";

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
    image: "./assets/logo.png"
  };
  try {
    if (event.data) {
      const parsed = event.data.json();
      payload = {
        title: parsed.title || parsed.notification?.title || payload.title,
        body: parsed.body || parsed.notification?.body || payload.body,
        newsId: parsed.newsId || parsed.data?.newsId || "",
        image: parsed.image || parsed.notification?.image || payload.image
      };
    }
  } catch (_) {
    if (event.data) {
      payload.body = event.data.text();
    }
  }

  event.waitUntil(
    self.registration.showNotification(payload.title, {
      body: payload.body,
      icon: "./assets/n-icon.png",
      badge: "./assets/n-icon.png",
      image: payload.image || undefined,
      dir: "rtl",
      lang: "ar",
      tag: payload.newsId ? `negm-breaking-${payload.newsId}` : "negm-breaking-live",
      renotify: true,
      data: { newsId: payload.newsId }
    })
  );
});

// Open matching news article when user taps the Web Push notification
self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const newsId = event.notification.data?.newsId || "";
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
