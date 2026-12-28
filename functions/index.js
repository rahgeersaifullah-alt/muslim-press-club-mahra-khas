const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

const BOOTSTRAP_SUPER_ADMIN_EMAIL = "rahgeersaifullah@gmail.com";

/**
 * One-time/idempotent bootstrap endpoint. It can only promote the exact,
 * verified Google account configured above. All role writes use Admin SDK.
 */
exports.bootstrapSuperAdmin = functions.https.onCall(async (_data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Google sign-in is required.");
  }

  const email = String(context.auth.token.email || "").trim().toLowerCase();
  const verified = context.auth.token.email_verified === true;
  if (!verified || email !== BOOTSTRAP_SUPER_ADMIN_EMAIL) {
    throw new functions.https.HttpsError("permission-denied", "This account is not the configured bootstrap administrator.");
  }

  const user = await admin.auth().getUser(context.auth.uid);
  const claims = { ...(user.customClaims || {}), role: "SUPER_ADMIN" };
  delete claims.permissions;
  await admin.auth().setCustomUserClaims(user.uid, claims);

  const profileRef = admin.firestore().collection("clubAccounts").doc(user.uid);
  await profileRef.set({
    uid: user.uid,
    email: BOOTSTRAP_SUPER_ADMIN_EMAIL,
    displayName: user.displayName || "",
    photoUrl: user.photoURL || "",
    role: "SUPER_ADMIN",
    permissions: ["*"],
    updatedAt: admin.firestore.FieldValue.serverTimestamp()
  }, { merge: true });

  return { success: true, role: "SUPER_ADMIN" };
});
