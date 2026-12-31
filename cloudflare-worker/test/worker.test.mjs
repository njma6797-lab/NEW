import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import {
  createWorkerHandler,
  clearMemoryCachesForTest,
  sha256Hex
} from "../src/index.js";

// Minimal in-memory D1 double supporting the exact prepared queries used by the Worker
function createMockD1() {
  const apiKeys = new Map(); // user_uid -> row
  const rateLimits = new Map(); // `${key_hash}:${window_minute}` -> count

  return {
    _apiKeys: apiKeys,
    _rateLimits: rateLimits,
    prepare(sql) {
      let args = [];
      const stmt = {
        bind(...params) {
          args = params;
          return stmt;
        },
        async first() {
          if (sql.includes("FROM api_keys WHERE user_uid = ?")) {
            return apiKeys.get(args[0]) || null;
          }
          if (sql.includes("FROM api_keys WHERE key_hash = ?")) {
            for (const row of apiKeys.values()) {
              if (row.key_hash === args[0]) return row;
            }
            return null;
          }
          if (sql.includes("FROM rate_limits WHERE key_hash = ? AND window_minute = ?")) {
            const count = rateLimits.get(`${args[0]}:${args[1]}`);
            return count !== undefined ? { count } : null;
          }
          return null;
        },
        async run() {
          if (sql.startsWith("INSERT INTO api_keys")) {
            const [user_uid, key_hash, key_prefix, created_at] = args;
            apiKeys.set(user_uid, {
              user_uid,
              key_hash,
              key_prefix,
              status: "active",
              created_at,
              revoked_at: null
            });
            return { success: true };
          }
          if (sql.startsWith("UPDATE api_keys SET status = 'revoked'")) {
            const [revoked_at, user_uid] = args;
            const row = apiKeys.get(user_uid);
            if (row) {
              row.status = "revoked";
              row.revoked_at = revoked_at;
            }
            return { success: true };
          }
          if (sql.startsWith("INSERT INTO rate_limits")) {
            const [key_hash, window_minute] = args;
            const k = `${key_hash}:${window_minute}`;
            rateLimits.set(k, (rateLimits.get(k) || 0) + 1);
            return { success: true };
          }
          return { success: true };
        }
      };
      return stmt;
    }
  };
}

function generateTestKeyPair() {
  const { publicKey, privateKey } = crypto.generateKeyPairSync("rsa", {
    modulusLength: 2048
  });
  const pubJwk = publicKey.export({ format: "jwk" });
  pubJwk.kid = "test-kid-1";
  pubJwk.alg = "RS256";
  pubJwk.use = "sig";
  return { pubJwk, privateKey };
}

function signIdToken(privateKey, payload) {
  const b64u = (obj) =>
    Buffer.from(JSON.stringify(obj)).toString("base64url");
  const header = { alg: "RS256", kid: "test-kid-1", typ: "JWT" };
  const input = `${b64u(header)}.${b64u(payload)}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(input);
  const sig = signer.sign(privateKey).toString("base64url");
  return `${input}.${sig}`;
}

test("Cloudflare Worker API full lifecycle: Auth, hashed NS_ key, 401, cache, and 429 limit", async () => {
  clearMemoryCachesForTest();
  const { pubJwk, privateKey } = generateTestKeyPair();
  const fixedNowMs = 1798761600000;
  const fixedNowSec = Math.floor(fixedNowMs / 1000);
  let firestoreCalls = 0;

  const mockFetch = async (url) => {
    if (String(url).includes("securetoken")) {
      return new Response(JSON.stringify({ keys: [pubJwk] }), {
        status: 200,
        headers: { "Content-Type": "application/json", "Cache-Control": "max-age=3600" }
      });
    }
    if (String(url).includes("documents:runQuery")) {
      firestoreCalls += 1;
      return new Response(
        JSON.stringify([
          {
            document: {
              name: "projects/p/databases/d/documents/news/orig_1",
              fields: {
                title: { stringValue: "خبر أصلي من نجم نيوز" },
                summary: { stringValue: "ملخص أصلي موثوق" },
                categoryId: { stringValue: "economy" },
                categoryName: { stringValue: "اقتصاد" },
                sourceName: { stringValue: "نجم نيوز" },
                sourceUrl: { stringValue: "https://negmnews.web.app/?news=orig_1" },
                breaking: { booleanValue: false },
                publishedAt: { timestampValue: "2026-12-31T10:00:00Z" }
              }
            }
          },
          {
            document: {
              name: "projects/p/databases/d/documents/news/wire_999",
              fields: {
                title: { stringValue: "خبر وكالة خارجية" },
                sourceName: { stringValue: "BBC" },
                sourceUrl: { stringValue: "https://bbc.com/test" }
              }
            }
          }
        ]),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("not found", { status: 404 });
  };

  const worker = createWorkerHandler({
    fetchImpl: mockFetch,
    now: () => fixedNowMs
  });
  const env = {
    DB: createMockD1(),
    FIREBASE_PROJECT_ID: "gen-lang-client-0743326320",
    FIRESTORE_DATABASE_ID: "test-db",
    ALLOWED_ORIGINS: "https://negmnews.web.app",
    CACHE_TTL_SECONDS: "60",
    RATE_LIMIT_PER_MIN: "50"
  };

  const validToken = signIdToken(privateKey, {
    aud: "gen-lang-client-0743326320",
    iss: "https://securetoken.google.com/gen-lang-client-0743326320",
    sub: "user_abc_123",
    email: "reader@example.com",
    email_verified: true,
    iat: fixedNowSec - 10,
    exp: fixedNowSec + 3600
  });

  // 1) Unauthenticated key creation -> 401
  const unauthRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys", { method: "POST" }),
    env
  );
  assert.equal(unauthRes.status, 401);

  // 2) Authenticated key creation -> 201, NS_ key returned ONCE, stored hashed only
  const createRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${validToken}`,
        Origin: "https://negmnews.web.app"
      }
    }),
    env
  );
  assert.equal(createRes.status, 201);
  assert.equal(createRes.headers.get("Access-Control-Allow-Origin"), "https://negmnews.web.app");
  const created = await createRes.json();
  assert.match(created.apiKey, /^NS_[A-Za-z0-9_-]{40,}$/);

  const stored = env.DB._apiKeys.get("user_abc_123");
  assert.equal(stored.key_hash, await sha256Hex(created.apiKey));
  assert.notEqual(stored.key_hash, created.apiKey);

  // 3) GET /api/v1/keys/me never exposes plaintext key
  const meRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys/me", {
      headers: { Authorization: `Bearer ${validToken}` }
    }),
    env
  );
  const me = await meRes.json();
  assert.equal(me.hasKey, true);
  assert.equal("apiKey" in me, false);

  // 4) Duplicate create -> 409
  const dupRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys", {
      method: "POST",
      headers: { Authorization: `Bearer ${validToken}` }
    }),
    env
  );
  assert.equal(dupRes.status, 409);

  // 5) Missing/invalid key on /api/v1/news -> 401
  assert.equal(
    (await worker.fetch(new Request("https://api.example/api/v1/news"), env)).status,
    401
  );
  assert.equal(
    (
      await worker.fetch(
        new Request("https://api.example/api/v1/news", {
          headers: { "x-api-key": "NS_WRONG_KEY_0000000000000000000000" }
        }),
        env
      )
    ).status,
    401
  );

  // 6) Valid key -> 200, original-only articles, wire_ excluded, upstream cached
  const n1 = await worker.fetch(
    new Request("https://api.example/api/v1/news", {
      headers: { "x-api-key": created.apiKey }
    }),
    env
  );
  assert.equal(n1.status, 200);
  const body1 = await n1.json();
  assert.equal(body1.count, 1);
  assert.equal(body1.items[0].id, "orig_1");
  assert.equal(body1.cacheHit, false);

  const n2 = await worker.fetch(
    new Request("https://api.example/api/v1/news", {
      headers: { "x-api-key": created.apiKey }
    }),
    env
  );
  const body2 = await n2.json();
  assert.equal(n2.status, 200);
  assert.equal(body2.cacheHit, true);
  assert.equal(firestoreCalls, 1); // Spark free quota protected!

  // 7) Requests 3..50 pass; request 51 -> 429
  for (let i = 3; i <= 50; i++) {
    const r = await worker.fetch(
      new Request("https://api.example/api/v1/news", {
        headers: { "x-api-key": created.apiKey }
      }),
      env
    );
    assert.equal(r.status, 200);
  }
  const overRes = await worker.fetch(
    new Request("https://api.example/api/v1/news", {
      headers: { "x-api-key": created.apiKey }
    }),
    env
  );
  assert.equal(overRes.status, 429);

  // 8) Regenerate replaces old key immediately
  const regenRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys/regenerate", {
      method: "POST",
      headers: { Authorization: `Bearer ${validToken}` }
    }),
    env
  );
  const regen = await regenRes.json();
  assert.notEqual(regen.apiKey, created.apiKey);
  assert.equal(
    (
      await worker.fetch(
        new Request("https://api.example/api/v1/news", {
          headers: { "x-api-key": created.apiKey }
        }),
        env
      )
    ).status,
    401
  );
  assert.equal(
    (
      await worker.fetch(
        new Request("https://api.example/api/v1/news", {
          headers: { "x-api-key": regen.apiKey }
        }),
        env
      )
    ).status,
    200
  );

  // 9) Revoke disables the key -> 401
  const delRes = await worker.fetch(
    new Request("https://api.example/api/v1/keys", {
      method: "DELETE",
      headers: { Authorization: `Bearer ${validToken}` }
    }),
    env
  );
  assert.equal(delRes.status, 200);
  assert.equal(
    (
      await worker.fetch(
        new Request("https://api.example/api/v1/news", {
          headers: { "x-api-key": regen.apiKey }
        }),
        env
      )
    ).status,
    401
  );
});
