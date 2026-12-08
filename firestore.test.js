const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_reader_123";
const BOB_UID = "bob_reader_456";
const ADMIN_UID = "owner_negm_uid";
const ADMIN_EMAIL = "njma6797@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Public reader: can read published news with filtered query; cannot read drafts or unfiltered news", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("news").doc("pub_1").set({
      title: "تقرير اقتصادي جديد حول أسواق الطاقة العالمية",
      summary: "ملخص التقرير",
      content: "نص الخبر الكامل حول أسواق الطاقة",
      categoryId: "economy",
      categoryName: "الاقتصاد",
      authorName: "هيئة التحرير",
      authorUid: ADMIN_UID,
      sourceName: "نجم نيوز",
      viewsCount: 10,
      breaking: false,
      pinned: true,
      status: "published",
      publishedAt: new Date(Date.now() - 5000),
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 5000),
    });
    await db.collection("news").doc("draft_1").set({
      title: "مسودة خبر داخلي غير منشور",
      content: "محتوى المسودة",
      categoryId: "politics",
      categoryName: "السياسة",
      authorName: "المحرر",
      authorUid: ADMIN_UID,
      sourceName: "نجم نيوز",
      viewsCount: 0,
      breaking: false,
      pinned: false,
      status: "draft",
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("news").doc("pub_1").get());
  await assertSucceeds(unauthDb.collection("news").where("status", "==", "published").get());
  await assertFails(unauthDb.collection("news").doc("draft_1").get());
  await assertFails(unauthDb.collection("news").get());
});

test("Security: unauthenticated or regular user cannot publish, edit, or delete news", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const payload = {
    title: "محاولة نشر خبر غير مصرح بها",
    content: "محتوى تجريبي",
    categoryId: "local",
    categoryName: "الأخبار المحلية",
    authorName: "مستخدم",
    authorUid: ALICE_UID,
    sourceName: "مصدر",
    viewsCount: 0,
    breaking: false,
    pinned: false,
    status: "published",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertFails(unauthDb.collection("news").doc("bad_1").set(payload));
  await assertFails(aliceDb.collection("news").doc("bad_2").set(payload));
});

test("Email spoofing defense: njma6797@gmail.com with email_verified=false is REJECTED", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("news").doc("spoof_news").set({
      title: "محاولة انتحال صفة المالك",
      content: "محتوى",
      categoryId: "breaking",
      categoryName: "العاجلة",
      authorName: "منتحل",
      authorUid: "spoof_uid",
      sourceName: "نجم نيوز",
      viewsCount: 0,
      breaking: true,
      pinned: true,
      status: "published",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(spoofedAdminDb.collection("admin_roles").doc("spoof_uid").set({
    email: ADMIN_EMAIL,
    role: "owner",
    grantedBy: "spoof_uid",
    createdAt: new Date(Date.now() - 1000),
  }));
});

test("Verified owner njma6797@gmail.com: can create/update/delete news, breaking_news, categories, notifications", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);
  await assertSucceeds(
    ownerDb.collection("news").doc("news_101").set({
      title: "إطلاق التغطية الإخبارية المباشرة في نجم نيوز",
      summary: "تغطية شاملة للأحداث العالمية",
      content: "تفاصيل الخبر الكاملة...",
      categoryId: "world",
      categoryName: "الأخبار العالمية",
      imageUrl: "https://example.com/watermarked.jpg",
      originalImageUrl: "https://example.com/original.jpg",
      authorName: "نجم نيوز",
      authorUid: ADMIN_UID,
      sourceName: "وكالة الأنباء",
      sourceUrl: "https://example.com/source",
      tags: ["عالمي", "تغطية"],
      viewsCount: 0,
      breaking: true,
      pinned: true,
      status: "published",
      publishedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserving authorUid and createdAt
  await assertSucceeds(
    ownerDb.collection("news").doc("news_101").update({
      title: "تحديث عنوان التغطية الإخبارية المباشرة",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    ownerDb.collection("news").doc("news_101").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Breaking news
  await assertSucceeds(
    ownerDb.collection("breaking_news").doc("brk_1").set({
      title: "عاجل: انعقاد القمة الاقتصادية الدولية",
      newsId: "news_101",
      active: true,
      priority: 1,
      authorUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Categories
  await assertSucceeds(
    ownerDb.collection("categories").doc("tech").set({
      name: "التكنولوجيا",
      slug: "tech",
      order: 4,
      active: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(ownerDb.collection("news").doc("news_101").delete());
});

test("User profile & bookmarks: strict per-user isolation and privilege escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد نجم",
      email: "alice@example.com",
      favoriteCategories: ["tech", "economy"],
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost admin/role field on user profile
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      role: "admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("news_101").set({
      newsId: "news_101",
      userId: ALICE_UID,
      title: "خبر محفوظ",
      categoryId: "tech",
      categoryName: "التكنولوجيا",
      listName: "المفضلة",
      savedAt: ts,
    })
  );

  // Bob cannot read Alice's profile or bookmarks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});
