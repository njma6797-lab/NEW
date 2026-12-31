/**
 * NEGM NEWS — Free-tier Cloudflare Worker + D1 API Gateway
 * - Verifies Firebase ID tokens (RS256 via Google public JWKS, zero dependencies)
 * - Issues ONE random NS_ key per user, returned ONCE, stored SHA-256 hashed in D1
 * - Supports create / regenerate / revoke / status metadata
 * - GET /api/v1/news with x-api-key: invalid/revoked = 401, >50/min = 429
 * - Edge caches Firestore REST published original articles to protect Spark free quota
 */

const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const DEFAULT_SITE_ORIGIN = "https://negmnews.web.app";
const DEFAULT_PROJECT_ID = "gen-lang-client-0743326320";
const DEFAULT_DB_ID =
  "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c";
const DEFAULT_RATE_LIMIT = 50;
const DEFAULT_CACHE_TTL_SEC = 60;

const memoryNewsCache = new Map();
let cachedJwks = { keys: [], expiresAt: 0 };

function base64UrlToUint8Array(b64u) {
  const b64 = String(b64u || "").replace(/-/g, "+").replace(/_/g, "/");
  const pad = b64.length % 4 ? "=".repeat(4 - (b64.length % 4)) : "";
  const bin = atob(b64 + pad);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

function uint8ArrayToBase64Url(bytes) {
  let bin = "";
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function bytesToHex(bytes) {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function decodeJsonSegment(seg) {
  const text = new TextDecoder().decode(base64UrlToUint8Array(seg));
  return JSON.parse(text);
}

export async function sha256Hex(value) {
  const data = new TextEncoder().encode(String(value || ""));
  const digest = await crypto.subtle.digest("SHA-256", data);
  return bytesToHex(new Uint8Array(digest));
}

export function generateApiKey() {
  const rand = new Uint8Array(32);
  crypto.getRandomValues(rand);
  return `NS_${uint8ArrayToBase64Url(rand)}`;
}

function parseAllowedOrigins(env) {
  return String(env?.ALLOWED_ORIGINS || DEFAULT_SITE_ORIGIN)
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
}

function buildAuthCorsHeaders(request, env) {
  const origin = request.headers.get("Origin") || "";
  const allowed = parseAllowedOrigins(env);
  const headers = {
    Vary: "Origin",
    "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Authorization, Content-Type, x-api-key",
    "Access-Control-Max-Age": "86400",
    "X-Content-Type-Options": "nosniff"
  };
  if (origin && allowed.includes(origin)) {
    headers["Access-Control-Allow-Origin"] = origin;
  }
  return headers;
}

function buildPublicNewsCorsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, OPTIONS",
    "Access-Control-Allow-Headers": "x-api-key, Content-Type",
    "X-Content-Type-Options": "nosniff"
  };
}

function jsonResponse(body, status, headers = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      ...headers
    }
  });
}

function parseMaxAgeSeconds(cacheControl) {
  const m = String(cacheControl || "").match(/max-age=(\d+)/i);
  return m ? Math.max(60, Math.min(86400, Number(m[1]))) : 3600;
}

async function getGoogleJwks(fetchImpl, jwksUrl, nowMs) {
  if (cachedJwks.keys.length > 0 && nowMs < cachedJwks.expiresAt) {
    return cachedJwks.keys;
  }
  const resp = await fetchImpl(jwksUrl);
  if (!resp.ok) throw new Error("Unable to fetch Firebase public keys");
  const json = await resp.json();
  const keys = Array.isArray(json?.keys) ? json.keys : [];
  const ttlSec = parseMaxAgeSeconds(resp.headers.get("Cache-Control"));
  cachedJwks = { keys, expiresAt: nowMs + ttlSec * 1000 };
  return keys;
}

export async function verifyFirebaseIdToken(token, projectId, opts = {}) {
  const fetchImpl = opts.fetchImpl || fetch;
  const jwksUrl = opts.jwksUrl || GOOGLE_JWKS_URL;
  const nowSec = Math.floor((opts.now ? opts.now() : Date.now()) / 1000);

  if (!token || typeof token !== "string") return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;

  let header, payload;
  try {
    header = decodeJsonSegment(parts[0]);
    payload = decodeJsonSegment(parts[1]);
  } catch (_) {
    return null;
  }

  if (header?.alg !== "RS256" || typeof header?.kid !== "string" || !header.kid) {
    return null;
  }

  const expectedIss = `https://securetoken.google.com/${projectId}`;
  if (payload?.aud !== projectId || payload?.iss !== expectedIss) return null;
  if (typeof payload?.sub !== "string" || !payload.sub.trim() || payload.sub.length > 128) {
    return null;
  }
  if (typeof payload?.exp !== "number" || payload.exp <= nowSec) return null;
  if (typeof payload?.iat !== "number" || payload.iat > nowSec + 60) return null;

  let jwk;
  try {
    const keys = await getGoogleJwks(fetchImpl, jwksUrl, nowSec * 1000);
    jwk = keys.find((k) => k.kid === header.kid);
  } catch (_) {
    return null;
  }
  if (!jwk) return null;

  try {
    const key = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
    const sig = base64UrlToUint8Array(parts[2]);
    const signedData = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, sig, signedData);
    if (!valid) return null;
  } catch (_) {
    return null;
  }

  return {
    uid: payload.sub,
    email: typeof payload.email === "string" ? payload.email : "",
    emailVerified: Boolean(payload.email_verified)
  };
}

function extractBearerToken(request) {
  const auth = request.headers.get("Authorization") || "";
  const m = auth.match(/^Bearer\s+(.+)$/i);
  return m ? m[1].trim() : "";
}

function decodeFirestoreField(f) {
  if (!f || typeof f !== "object") return "";
  if ("stringValue" in f) return f.stringValue;
  if ("booleanValue" in f) return Boolean(f.booleanValue);
  if ("integerValue" in f) return Number(f.integerValue) || 0;
  if ("doubleValue" in f) return Number(f.doubleValue) || 0;
  if ("timestampValue" in f) return f.timestampValue;
  return "";
}

function safeHttpsUrl(url) {
  const s = String(url || "").trim();
  if (!s) return "";
  try {
    const u = new URL(s, DEFAULT_SITE_ORIGIN);
    if (u.protocol === "https:" || u.protocol === "http:") return u.href;
  } catch (_) {}
  return "";
}

function isOriginalNegmDoc(doc) {
  if (!doc || !doc.name) return false;
  const id = String(doc.name).split("/").pop() || "";
  if (!id || /^(wire_|rss_|live_)/i.test(id)) return false;
  const f = doc.fields || {};
  const srcUrl = String(decodeFirestoreField(f.sourceUrl) || "").trim();
  if (srcUrl && !/^https:\/\/negmnews\.web\.app/i.test(srcUrl)) return false;
  const srcName = String(decodeFirestoreField(f.sourceName) || "").trim();
  if (srcName && !/(نجم|negm)/i.test(srcName)) return false;
  return true;
}

function normalizeDocToArticle(doc) {
  const id = String(doc.name).split("/").pop() || "";
  const f = doc.fields || {};
  const title = String(decodeFirestoreField(f.title) || "").trim();
  const rawSum = String(decodeFirestoreField(f.summary) || decodeFirestoreField(f.content) || "")
    .replace(/<[^>]*>/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  const summary = rawSum.length > 220 ? `${rawSum.slice(0, 217)}...` : rawSum;
  return {
    id,
    title,
    summary,
    categoryId: String(decodeFirestoreField(f.categoryId) || "general"),
    categoryName: String(decodeFirestoreField(f.categoryName) || "أخبار"),
    imageUrl: safeHttpsUrl(decodeFirestoreField(f.imageUrl)) || `${DEFAULT_SITE_ORIGIN}/assets/studio.jpg`,
    publishedAt: String(decodeFirestoreField(f.publishedAt) || decodeFirestoreField(f.createdAt) || ""),
    breaking: Boolean(decodeFirestoreField(f.breaking)),
    authorName: String(decodeFirestoreField(f.authorName) || "نجم نيوز"),
    sourceName: "نجم نيوز | NEGM NEWS",
    sourceUrl: `${DEFAULT_SITE_ORIGIN}/?news=${encodeURIComponent(id)}`
  };
}

async function fetchOriginalNewsCached(env, category, limit, fetchImpl, nowMs) {
  const projectId = env.FIREBASE_PROJECT_ID || DEFAULT_PROJECT_ID;
  const dbId = env.FIRESTORE_DATABASE_ID || DEFAULT_DB_ID;
  const ttlSec = Math.max(10, Number(env.CACHE_TTL_SECONDS) || DEFAULT_CACHE_TTL_SEC);
  const safeCat = /^[a-z0-9_-]{1,32}$/i.test(category) ? category.toLowerCase() : "all";
  const cacheKey = `${projectId}:${dbId}:${safeCat}`;

  // 1) In-isolate memory cache check
  const memHit = memoryNewsCache.get(cacheKey);
  if (memHit && nowMs < memHit.expiresAt) {
    return { items: memHit.items.slice(0, limit), cacheHit: true, fetchedAt: memHit.fetchedAt };
  }

  // 2) Cloudflare Edge Cache check (when running inside Workers runtime)
  const edgeCache = typeof caches !== "undefined" && caches.default ? caches.default : null;
  const cacheReq = edgeCache ? new Request(`https://cache.negmnews.local/news/${encodeURIComponent(cacheKey)}`) : null;
  if (edgeCache && cacheReq) {
    try {
      const hit = await edgeCache.match(cacheReq);
      if (hit) {
        const parsed = await hit.json();
        if (Array.isArray(parsed?.items)) {
          memoryNewsCache.set(cacheKey, {
            items: parsed.items,
            fetchedAt: parsed.fetchedAt,
            expiresAt: nowMs + ttlSec * 1000
          });
          return { items: parsed.items.slice(0, limit), cacheHit: true, fetchedAt: parsed.fetchedAt };
        }
      }
    } catch (_) {}
  }

  // 3) Upstream Firestore REST query (Spark free quota protected by cache above)
  const whereFilter =
    safeCat !== "all" && safeCat !== "breaking"
      ? {
          compositeFilter: {
            op: "AND",
            filters: [
              { fieldFilter: { field: { fieldPath: "status" }, op: "EQUAL", value: { stringValue: "published" } } },
              { fieldFilter: { field: { fieldPath: "categoryId" }, op: "EQUAL", value: { stringValue: safeCat } } }
            ]
          }
        }
      : { fieldFilter: { field: { fieldPath: "status" }, op: "EQUAL", value: { stringValue: "published" } } };

  const restUrl = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/${dbId}/documents:runQuery`;
  const resp = await fetchImpl(restUrl, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      structuredQuery: {
        from: [{ collectionId: "news" }],
        where: whereFilter,
        limit: 50
      }
    })
  });
  if (!resp.ok) throw new Error(`Upstream Firestore HTTP ${resp.status}`);

  const rows = await resp.json();
  let items = (Array.isArray(rows) ? rows : [])
    .map((r) => r?.document)
    .filter((doc) => doc && isOriginalNegmDoc(doc))
    .map(normalizeDocToArticle)
    .filter((a) => a.title);

  if (safeCat === "breaking") {
    items = items.filter((a) => a.breaking);
  }
  items.sort((a, b) => Date.parse(b.publishedAt || 0) - Date.parse(a.publishedAt || 0));

  const fetchedAt = new Date(nowMs).toISOString();
  const payload = { items, fetchedAt };
  memoryNewsCache.set(cacheKey, { items, fetchedAt, expiresAt: nowMs + ttlSec * 1000 });

  if (edgeCache && cacheReq) {
    try {
      await edgeCache.put(
        cacheReq,
        new Response(JSON.stringify(payload), {
          headers: { "Content-Type": "application/json", "Cache-Control": `public, max-age=${ttlSec}` }
        })
      );
    } catch (_) {}
  }

  return { items: items.slice(0, limit), cacheHit: false, fetchedAt };
}

export function createWorkerHandler(options = {}) {
  const fetchImpl = options.fetchImpl || fetch;
  const jwksUrl = options.jwksUrl || GOOGLE_JWKS_URL;
  const nowFn = options.now || (() => Date.now());

  return {
    async fetch(request, env) {
      const url = new URL(request.url);
      const path = url.pathname.replace(/\/+$/, "") || "/";
      const method = request.method.toUpperCase();
      const projectId = env.FIREBASE_PROJECT_ID || DEFAULT_PROJECT_ID;
      const maxPerMin = Math.max(1, Number(env.RATE_LIMIT_PER_MIN) || DEFAULT_RATE_LIMIT);
      const nowMs = nowFn();
      const nowSec = Math.floor(nowMs / 1000);
      const currentMinute = Math.floor(nowMs / 60000);

      // OPTIONS preflight
      if (method === "OPTIONS") {
        const hdrs =
          path === "/api/v1/news"
            ? buildPublicNewsCorsHeaders()
            : buildAuthCorsHeaders(request, env);
        return new Response(null, { status: 204, headers: hdrs });
      }

      if (path === "/api/v1/health" && method === "GET") {
        return jsonResponse({ ok: true, service: "negm-news-api", limitPerMinute: maxPerMin }, 200, buildPublicNewsCorsHeaders());
      }

      // Authenticated key management endpoints (Firebase ID token required)
      if (path.startsWith("/api/v1/keys")) {
        const corsHeaders = buildAuthCorsHeaders(request, env);
        const token = extractBearerToken(request);
        const user = await verifyFirebaseIdToken(token, projectId, { fetchImpl, jwksUrl, now: nowFn });
        if (!user) {
          return jsonResponse({ error: "Unauthorized: valid Firebase ID token required" }, 401, corsHeaders);
        }

        if (path === "/api/v1/keys/me" && method === "GET") {
          const row = await env.DB.prepare(
            "SELECT user_uid, key_hash, key_prefix, status, created_at, revoked_at FROM api_keys WHERE user_uid = ?"
          )
            .bind(user.uid)
            .first();

          if (!row) {
            return jsonResponse({ hasKey: false, limitPerMinute: maxPerMin, usedThisMinute: 0 }, 200, corsHeaders);
          }
          const rl = await env.DB.prepare(
            "SELECT count FROM rate_limits WHERE key_hash = ? AND window_minute = ?"
          )
            .bind(row.key_hash, currentMinute)
            .first();

          return jsonResponse(
            {
              hasKey: true,
              keyPrefix: row.key_prefix,
              status: row.status,
              createdAt: row.created_at,
              revokedAt: row.revoked_at || null,
              usedThisMinute: Number(rl?.count) || 0,
              limitPerMinute: maxPerMin
            },
            200,
            corsHeaders
          );
        }

        if (path === "/api/v1/keys" && method === "POST") {
          const existing = await env.DB.prepare(
            "SELECT status FROM api_keys WHERE user_uid = ?"
          )
            .bind(user.uid)
            .first();
          if (existing && existing.status === "active") {
            return jsonResponse(
              { error: "An active API key already exists. Use POST /api/v1/keys/regenerate to replace it." },
              409,
              corsHeaders
            );
          }
          const rawKey = generateApiKey();
          const keyHash = await sha256Hex(rawKey);
          const keyPrefix = `${rawKey.slice(0, 9)}...${rawKey.slice(-4)}`;
          await env.DB.prepare(
            "INSERT INTO api_keys (user_uid, key_hash, key_prefix, status, created_at, revoked_at) VALUES (?, ?, ?, 'active', ?, NULL) ON CONFLICT(user_uid) DO UPDATE SET key_hash = excluded.key_hash, key_prefix = excluded.key_prefix, status = 'active', created_at = excluded.created_at, revoked_at = NULL"
          )
            .bind(user.uid, keyHash, keyPrefix, nowSec)
            .run();

          return jsonResponse(
            {
              apiKey: rawKey,
              keyPrefix,
              status: "active",
              createdAt: nowSec,
              limitPerMinute: maxPerMin,
              notice: "احفظ هذا المفتاح الآن — يُعرض مرة واحدة فقط ولن يمكن استرجاعه لاحقاً."
            },
            201,
            corsHeaders
          );
        }

        if (path === "/api/v1/keys/regenerate" && method === "POST") {
          const rawKey = generateApiKey();
          const keyHash = await sha256Hex(rawKey);
          const keyPrefix = `${rawKey.slice(0, 9)}...${rawKey.slice(-4)}`;
          await env.DB.prepare(
            "INSERT INTO api_keys (user_uid, key_hash, key_prefix, status, created_at, revoked_at) VALUES (?, ?, ?, 'active', ?, NULL) ON CONFLICT(user_uid) DO UPDATE SET key_hash = excluded.key_hash, key_prefix = excluded.key_prefix, status = 'active', created_at = excluded.created_at, revoked_at = NULL"
          )
            .bind(user.uid, keyHash, keyPrefix, nowSec)
            .run();

          return jsonResponse(
            {
              apiKey: rawKey,
              keyPrefix,
              status: "active",
              createdAt: nowSec,
              limitPerMinute: maxPerMin,
              notice: "تم إبطال المفتاح السابق وإصدار مفتاح جديد يُعرض مرة واحدة فقط."
            },
            200,
            corsHeaders
          );
        }

        if (path === "/api/v1/keys" && method === "DELETE") {
          await env.DB.prepare(
            "UPDATE api_keys SET status = 'revoked', revoked_at = ? WHERE user_uid = ?"
          )
            .bind(nowSec, user.uid)
            .run();
          return jsonResponse({ revoked: true, status: "revoked" }, 200, corsHeaders);
        }

        return jsonResponse({ error: "Method not allowed" }, 405, corsHeaders);
      }

      // Public News API (x-api-key header required, D1 hash lookup + 50/min limit + cache)
      if (path === "/api/v1/news" && method === "GET") {
        const corsHeaders = buildPublicNewsCorsHeaders();
        const rawKey = String(request.headers.get("x-api-key") || "").trim();
        if (!rawKey || !/^NS_[A-Za-z0-9_-]{20,80}$/.test(rawKey)) {
          return jsonResponse({ error: "Unauthorized: invalid or missing x-api-key" }, 401, corsHeaders);
        }

        const keyHash = await sha256Hex(rawKey);
        const keyRow = await env.DB.prepare(
          "SELECT user_uid, status FROM api_keys WHERE key_hash = ?"
        )
          .bind(keyHash)
          .first();

        if (!keyRow || keyRow.status !== "active") {
          return jsonResponse({ error: "Unauthorized: API key not found or revoked" }, 401, corsHeaders);
        }

        // Atomic per-minute rate limit increment in D1
        await env.DB.prepare(
          "INSERT INTO rate_limits (key_hash, window_minute, count) VALUES (?, ?, 1) ON CONFLICT(key_hash, window_minute) DO UPDATE SET count = count + 1"
        )
          .bind(keyHash, currentMinute)
          .run();

        const rlRow = await env.DB.prepare(
          "SELECT count FROM rate_limits WHERE key_hash = ? AND window_minute = ?"
        )
          .bind(keyHash, currentMinute)
          .first();
        const used = Number(rlRow?.count) || 1;
        const remaining = Math.max(0, maxPerMin - used);
        const resetSec = (currentMinute + 1) * 60 - nowSec;

        const rateHeaders = {
          ...corsHeaders,
          "X-RateLimit-Limit": String(maxPerMin),
          "X-RateLimit-Remaining": String(remaining),
          "X-RateLimit-Reset": String((currentMinute + 1) * 60)
        };

        if (used > maxPerMin) {
          return jsonResponse(
            {
              error: `Rate limit exceeded: max ${maxPerMin} requests per minute.`,
              limitPerMinute: maxPerMin,
              retryAfterSeconds: Math.max(1, resetSec)
            },
            429,
            { ...rateHeaders, "Retry-After": String(Math.max(1, resetSec)) }
          );
        }

        const category = String(url.searchParams.get("category") || "all").trim();
        const limit = Math.max(1, Math.min(50, Number(url.searchParams.get("limit")) || 20));
        try {
          const result = await fetchOriginalNewsCached(env, category, limit, fetchImpl, nowMs);
          return jsonResponse(
            {
              publisher: "NEGM NEWS | نجم نيوز",
              source: "https://negmnews.web.app",
              cacheHit: result.cacheHit,
              fetchedAt: result.fetchedAt,
              count: result.items.length,
              rateLimit: { limitPerMinute: maxPerMin, usedThisMinute: used, remaining },
              items: result.items
            },
            200,
            rateHeaders
          );
        } catch (err) {
          return jsonResponse({ error: "Upstream news fetch failed" }, 502, rateHeaders);
        }
      }

      return jsonResponse({ error: "Not found" }, 404, buildPublicNewsCorsHeaders());
    }
  };
}

export function clearMemoryCachesForTest() {
  memoryNewsCache.clear();
  cachedJwks = { keys: [], expiresAt: 0 };
}

export default createWorkerHandler();
