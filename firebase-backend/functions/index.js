const { onDocumentWritten, onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();

const OWNER_EMAIL = "njma6797@gmail.com";
const DATABASE_ID = "ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c";

/**
 * Grants verified owner custom claim `admin: true` and writes `admin_roles/{uid}`
 * on the server side when invoked by the verified owner account.
 */
exports.syncAdminClaim = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const { uid, token } = request.auth;
  const email = token.email;
  const emailVerified = token.email_verified === true;

  if (email !== OWNER_EMAIL || !emailVerified) {
    throw new HttpsError("permission-denied", "Only verified owner account can claim admin.");
  }

  await admin.auth().setCustomUserClaims(uid, { admin: true, role: "owner" });

  const db = admin.firestore();
  db.settings({ databaseId: DATABASE_ID });
  await db.collection("admin_roles").doc(uid).set(
    {
      email,
      role: "owner",
      grantedBy: uid,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  return { ok: true, role: "owner" };
});

/**
 * Broadcasts FCM push notification when a breaking news article is published
 * or when a broadcast notification document is created by the admin.
 */
exports.onNotificationCreated = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.active !== true) return;

    const topic = data.targetTopic || "breaking_news";
    const message = {
      topic,
      notification: {
        title: data.title || "عاجل - نجم نيوز",
        body: data.body || "",
        ...(data.imageUrl ? { imageUrl: data.imageUrl } : {}),
      },
      data: {
        newsId: data.newsId || "",
        categoryId: data.categoryId || "",
        deepLink: data.newsId
          ? `https://negmnews.app/news/${data.newsId}`
          : "https://negmnews.app/breaking",
      },
      android: {
        priority: "high",
        notification: {
          channelId: "negm_breaking_channel",
          color: "#D91E2A",
        },
      },
    };

    await admin.messaging().send(message);
  }
);

/**
 * Automatically sends breaking news push notifications when an article is
 * published with `breaking === true`.
 */
exports.onNewsPublished = onDocumentWritten(
  {
    document: "news/{newsId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const after = event.data?.after?.data();
    const before = event.data?.before?.data();
    if (!after) return;

    const becameBreakingPublished =
      after.status === "published" &&
      after.breaking === true &&
      (!before || before.status !== "published" || before.breaking !== true);

    if (!becameBreakingPublished) return;

    const newsId = event.params.newsId;
    await admin.messaging().send({
      topic: "breaking_news",
      notification: {
        title: `عاجل | ${after.title}`,
        body: after.summary || "اضغط لقراءة التفاصيل كاملة على نجم نيوز",
        ...(after.imageUrl ? { imageUrl: after.imageUrl } : {}),
      },
      data: {
        newsId,
        categoryId: after.categoryId || "",
        deepLink: `https://negmnews.app/news/${newsId}`,
      },
      android: {
        priority: "high",
        notification: {
          channelId: "negm_breaking_channel",
          color: "#D91E2A",
        },
      },
    });
  }
);
