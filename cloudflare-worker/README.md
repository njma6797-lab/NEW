# بوابة NEGM NEWS API — Cloudflare Worker (مجاني) + D1

تتيح هذه البوابة إصدار مفتاح واحد عشوائي (`NS_...`) لكل مستخدم مسجّل عبر Firebase Auth، مع حفظ **بصمة SHA-256 فقط** في قاعدة بيانات Cloudflare D1 (لا يُخزَّن المفتاح كنص صريح أبداً)، وحد استخدام **50 طلب/دقيقة** مع ذاكرة مؤقتة لحماية حصة Firebase Spark المجانية.

## خطوات النشر (يدوية — مرة واحدة)

1. ثبّت Wrangler وسجّل دخولك إلى حساب Cloudflare المجاني:
```bash
npm i -g wrangler
wrangler login
```

2. أنشئ قاعدة بيانات D1 المجانية:
```bash
cd cloudflare-worker
wrangler d1 create negm-news-api-db
```
انسخ `database_id` الذي سيظهر وضعه مكان `REPLACE_WITH_YOUR_D1_DATABASE_ID` في ملف `wrangler.toml`.

3. طبّق الجداول (`api_keys` و `rate_limits`):
```bash
wrangler d1 execute negm-news-api-db --remote --file=./schema.sql
```

4. انشر الـ Worker:
```bash
wrangler deploy
```
سيعطيك رابطاً مثل:
`https://negm-news-api.<your-subdomain>.workers.dev`

5. افتح صفحة `docs/my-key.html` وضع رابط الـ Worker داخل حقل `DEFAULT_WORKER_URL` (أو أدخله من داخل الصفحة مباشرة).

## اختبار البوابة محلياً
```bash
node --test cloudflare-worker/test/worker.test.mjs
```

## نقاط النهاية (Endpoints)
- `GET /api/v1/health` — حالة الخدمة.
- `GET /api/v1/keys/me` (`Authorization: Bearer <Firebase ID Token>`) — بيانات المفتاح والاستهلاك الحالي (بدون المفتاح الصريح).
- `POST /api/v1/keys` (`Authorization: Bearer <Firebase ID Token>`) — إصدار مفتاح `NS_` واحد (يُعرض مرة واحدة فقط).
- `POST /api/v1/keys/regenerate` (`Authorization: Bearer <Firebase ID Token>`) — إلغاء القديم وإصدار مفتاح جديد.
- `DELETE /api/v1/keys` (`Authorization: Bearer <Firebase ID Token>`) — إيقاف المفتاح فوراً.
- `GET /api/v1/news?category=all&limit=20` (`x-api-key: NS_...`) — الأخبار الأصلية المنشورة فقط (`401` لغير الصالح أو الموقوف، `429` عند تجاوز 50 طلب/دقيقة).
