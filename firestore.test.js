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

test("Interactive article_comments: live wire comments, replies, atomic like/unlike, author edit, and admin moderation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);
  const wireArticleId = "wire_bbc_123456";

  // Unauthenticated cannot post comment
  await assertFails(
    unauthDb.collection("article_comments").doc("c1").set({
      newsId: wireArticleId,
      userId: ALICE_UID,
      authorName: "ضيف",
      text: "تعليق غير مصرح",
      likesCount: 0,
      likedByUids: [],
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can comment on a live RSS wire article
  await assertSucceeds(
    aliceDb.collection("article_comments").doc("c1").set({
      newsId: wireArticleId,
      newsTitle: "خبر عاجل مباشر",
      categoryId: "world",
      userId: ALICE_UID,
      authorName: "أحمد نجم",
      text: "تغطية ممتازة وسريعة!",
      likesCount: 0,
      likedByUids: [],
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public reader can query approved comments by newsId, but cannot run unfiltered list
  await assertSucceeds(
    unauthDb.collection("article_comments")
      .where("newsId", "==", wireArticleId)
      .where("status", "==", "approved")
      .get()
  );
  await assertFails(unauthDb.collection("article_comments").get());

  // Bob can like Alice's comment cleanly, and cannot forge likesCount
  const t2 = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.collection("article_comments").doc("c1").update({
      likedByUids: [BOB_UID],
      likesCount: 1,
      updatedAt: t2,
    })
  );
  await assertFails(
    bobDb.collection("article_comments").doc("c1").update({
      likedByUids: [BOB_UID],
      likesCount: 99,
      updatedAt: t2,
    })
  );
  // Bob cannot edit Alice's comment text
  await assertFails(
    bobDb.collection("article_comments").doc("c1").update({
      text: "تم التعديل من طرف غير مخول",
      updatedAt: t2,
    })
  );

  // Alice can edit her own comment
  await assertSucceeds(
    aliceDb.collection("article_comments").doc("c1").update({
      text: "تغطية ممتازة وموثوقة!",
      updatedAt: t2,
    })
  );

  // Owner can list all comments, hide comment, and delete comment
  await assertSucceeds(ownerDb.collection("article_comments").get());
  await assertSucceeds(
    ownerDb.collection("article_comments").doc("c1").update({
      status: "hidden",
      updatedAt: t2,
    })
  );
  await assertSucceeds(ownerDb.collection("article_comments").doc("c1").delete());
});

test("Moderators directory: only primary owner manages moderators; active verified moderator gains newsroom access", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const modEmail = "editor.negm@gmail.com";
  const modDb = testEnv.authenticatedContext("mod_uid_1", {
    email: "Editor.Negm@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);

  // Regular user cannot add self as moderator
  await assertFails(
    aliceDb.collection("moderators").doc("alice@example.com").set({
      email: "alice@example.com",
      displayName: "Alice",
      role: "moderator",
      active: true,
      addedByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Primary owner adds active moderator
  await assertSucceeds(
    ownerDb.collection("moderators").doc(modEmail).set({
      email: modEmail,
      displayName: "مشرف التحرير",
      role: "moderator",
      active: true,
      addedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Moderator can verify own doc, can publish news, CANNOT list/modify moderators
  await assertSucceeds(modDb.collection("moderators").doc(modEmail).get());
  await assertFails(modDb.collection("moderators").get());
  await assertFails(modDb.collection("moderators").doc("alice@example.com").set({
    email: "alice@example.com",
    displayName: "Alice",
    role: "editor",
    active: true,
    addedByUid: "mod_uid_1",
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertSucceeds(
    modDb.collection("news").doc("mod_news_1").set({
      title: "خبر منشور بواسطة المشرف المخول",
      content: "تفاصيل الخبر الكامل",
      categoryId: "breaking",
      categoryName: "الأخبار العاجلة",
      authorName: "مشرف التحرير",
      authorUid: "mod_uid_1",
      sourceName: "نجم نيوز",
      viewsCount: 0,
      breaking: true,
      pinned: false,
      status: "published",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner pauses moderator -> news write is immediately denied
  await assertSucceeds(
    ownerDb.collection("moderators").doc(modEmail).update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(modDb.collection("news").doc("mod_news_1").delete());
  await assertSucceeds(ownerDb.collection("moderators").doc(modEmail).delete());
});

test("App settings: public can read settings; only verified owner/admin can publish update release & owner live broadcast", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);
  const initialSettings = {
    commentsEnabled: true,
    breakingTickerEnabled: true,
    aboutSummary: "نجم نيوز",
    contactEmail: ADMIN_EMAIL,
    latestAppVersionCode: 2,
    latestAppVersionName: "2.0",
    latestAppUpdateNotes: "تحديث جديد مع إشعار اللوجو وبث المالك المباشر",
    latestAppDownloadUrl: "https://negmnews.duckdns.org/docs/#download",
    ownerLiveActive: true,
    ownerLiveTitle: "بث مبثوث خاص",
    ownerLiveUrl: "https://www.youtube.com/watch?v=live123",
    updatedAt: ts,
  };

  await assertFails(unauthDb.collection("app_settings").doc("public").set(initialSettings));
  await assertFails(aliceDb.collection("app_settings").doc("public").set(initialSettings));
  await assertSucceeds(ownerDb.collection("app_settings").doc("public").set(initialSettings));

  // Unauthenticated readers can read app_settings/public for live & update banners
  await assertSucceeds(unauthDb.collection("app_settings").doc("public").get());

  // Verified owner can partially update ownerLiveActive / latestAppVersionCode
  await assertSucceeds(
    ownerDb.collection("app_settings").doc("public").update({
      ownerLiveActive: false,
      latestAppVersionCode: 3,
      latestAppVersionName: "2.1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Disallowed extra fields must fail
  await assertFails(
    ownerDb.collection("app_settings").doc("public").update({
      unauthorizedExtraFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Profile logo, notification category prefs, and owner-only upgrade request approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "سارة نجم",
      email: "alice@example.com",
      customAvatarDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      bio: "مراسلة الشأن التقني والاقتصادي",
      notificationCategories: ["tech", "economy", "breaking"],
      notificationBreakingOnly: false,
      notificationSoundEnabled: true,
      notificationVibrationEnabled: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user cannot self-assign verifiedRoleBadge
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verifiedRoleBadge: "editor",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Alice submits upgrade request with pending status
  await assertSucceeds(
    aliceDb.collection("upgrade_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      displayName: "سارة نجم",
      avatarDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      requestedRole: "reporter",
      reason: "تغطية أخبار التكنولوجيا والذكاء الاصطناعي بشكل يومي",
      portfolioUrl: "https://negmnews.duckdns.org/docs/",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot list or approve Alice's upgrade request, nor can Alice self-approve
  await assertFails(bobDb.collection("upgrade_requests").get());
  await assertFails(
    aliceDb.collection("upgrade_requests").doc(ALICE_UID).update({
      status: "approved",
      reviewedByUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Primary owner lists and approves Alice's upgrade request + sets verifiedRoleBadge
  await assertSucceeds(ownerDb.collection("upgrade_requests").get());
  await assertSucceeds(
    ownerDb.collection("upgrade_requests").doc(ALICE_UID).update({
      status: "approved",
      reviewNote: "مرحباً بك في فريق التحرير",
      reviewedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).update({
      verifiedRoleBadge: "reporter",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("App settings commercialBannerVideoUrl, owner-only invoices, and sponsor_requests rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 3000);

  // 1. commercialBannerVideoUrl allowed for verified primary owner
  await assertSucceeds(
    ownerDb.collection("app_settings").doc("public").set({
      commentsEnabled: true,
      breakingTickerEnabled: true,
      commercialBannerVideoUrl: "https://cdn.example.com/negm-promo.mp4",
      updatedAt: ts,
    })
  );

  // 2. Owner-only invoices CRUD
  const invoicePayload = {
    invoiceNumber: "NEGM-2026-001",
    clientName: "شركة النور للإعلام",
    category: "إعلان ورعاية",
    amount: 2500,
    currency: "USD",
    paid: false,
    createdEpochMs: Date.now(),
    notes: "باقة رعاية شهرية",
    ownerUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(unauthDb.collection("invoices").doc("inv_1").set(invoicePayload));
  await assertFails(aliceDb.collection("invoices").doc("inv_1").set(invoicePayload));
  await assertSucceeds(ownerDb.collection("invoices").doc("inv_1").set(invoicePayload));
  await assertFails(aliceDb.collection("invoices").doc("inv_1").get());
  await assertSucceeds(
    ownerDb.collection("invoices").doc("inv_1").update({
      paid: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(ownerDb.collection("invoices").doc("inv_1").delete());

  // 3. Sponsor requests: signed-in user creates pending request; owner reads & updates
  const sponsorPayload = {
    companyName: "مجموعة الأفق",
    contactInfo: "+201000000000",
    packageType: "campaign",
    budget: "3000 USD",
    message: "حملة إطلاق منتج جديد لمدة شهر كامل",
    userId: ALICE_UID,
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(unauthDb.collection("sponsor_requests").doc("sr_1").set(sponsorPayload));
  await assertFails(
    aliceDb.collection("sponsor_requests").doc("sr_bad").set({
      ...sponsorPayload,
      status: "approved",
    })
  );
  await assertSucceeds(aliceDb.collection("sponsor_requests").doc("sr_1").set(sponsorPayload));
  await assertFails(bobDb.collection("sponsor_requests").doc("sr_1").get());
  await assertSucceeds(ownerDb.collection("sponsor_requests").get());
  await assertSucceeds(
    ownerDb.collection("sponsor_requests").doc("sr_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cloud analytics summary and per-category +1 real-time sync rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 4000);
  const summaryDoc = {
    totalViews: 100,
    totalArticles: 12,
    dailyReads: 20,
    totalComments: 5,
    updatedAt: ts,
  };
  const catDoc = {
    categoryId: "breaking",
    totalViews: 40,
    totalArticles: 4,
    dailyReads: 10,
    bookmarksCount: 2,
    sharesCount: 3,
    commentsCount: 1,
    linkCopiesCount: 4,
    updatedAt: ts,
  };

  // Unauthenticated and non-admin cannot create or read analytics
  await assertFails(unauthDb.collection("analytics").doc("summary").set(summaryDoc));
  await assertFails(aliceDb.collection("analytics").doc("summary").set(summaryDoc));
  await assertFails(unauthDb.collection("analytics").doc("summary").get());
  await assertFails(aliceDb.collection("analytics").doc("summary").get());

  // Primary owner creates and reads summary + cat_breaking
  await assertSucceeds(ownerDb.collection("analytics").doc("summary").set(summaryDoc));
  await assertSucceeds(ownerDb.collection("analytics").doc("cat_breaking").set(catDoc));
  await assertSucceeds(ownerDb.collection("analytics").doc("summary").get());
  await assertSucceeds(ownerDb.collection("analytics").get());

  // Reject extra untrusted fields on create
  await assertFails(
    ownerDb.collection("analytics").doc("cat_bad").set({
      ...catDoc,
      injectedField: true,
    })
  );

  // Signed-in reader can safely increment +1 on views/reads and comments
  await assertSucceeds(
    aliceDb.collection("analytics").doc("summary").update({
      totalViews: 101,
      dailyReads: 21,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("analytics").doc("summary").update({
      totalComments: 6,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("analytics").doc("cat_breaking").update({
      sharesCount: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("analytics").doc("cat_breaking").update({
      bookmarksCount: 3,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Signed-in reader CANNOT jump counters by +50 or modify totalArticles
  await assertFails(
    aliceDb.collection("analytics").doc("summary").update({
      totalViews: 151,
      dailyReads: 22,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("analytics").doc("cat_breaking").update({
      totalArticles: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(unauthDb.collection("analytics").doc("cat_breaking").update({
    sharesCount: 5,
    updatedAt: new Date(Date.now() - 500),
  }));
});





