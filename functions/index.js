const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();
const BOOTSTRAP_SUPER_ADMIN_EMAIL = "rahgeersaifullah@gmail.com";
const ALLOWED_PERMISSIONS = ["ممبران کا ریکارڈ دیکھنا","ممبر شامل / ترمیم کرنا","ممبرشپ منظوری","حاضری اور QR اسکین","مالیات اور واجبات دیکھنا","رسید بنانا","مالی ریکارڈ میں ترمیم","انتخابات اور نتائج","اجلاس اور نوٹس","خبریں اور پریس ریلیز","کارکردگی رپورٹس","تمام انتظامی ترتیبات"];
function requireSuperAdmin(c) { if (!c.auth || c.auth.token.role !== "SUPER_ADMIN") throw new functions.https.HttpsError("permission-denied","صرف سپر ایڈمن یہ کارروائی کر سکتا ہے۔"); }
function emailOf(v) { return String(v || "").trim().toLowerCase(); }
async function audit(actor, action, targetUid, details = {}) { await admin.firestore().collection("clubSecurityAudit").add({actorUid:actor.uid,actorEmail:actor.token.email||"",action,targetUid,details,createdAt:admin.firestore.FieldValue.serverTimestamp()}); }
exports.bootstrapSuperAdmin = functions.https.onCall(async (_data, context) => {
 if (!context.auth) throw new functions.https.HttpsError("unauthenticated","Google sign-in is required.");
 if (context.auth.token.email_verified !== true || emailOf(context.auth.token.email) !== BOOTSTRAP_SUPER_ADMIN_EMAIL) throw new functions.https.HttpsError("permission-denied","یہ اکاؤنٹ بنیادی سپر ایڈمن کے لیے مجاز نہیں۔");
 const user = await admin.auth().getUser(context.auth.uid);
 const claims = {...(user.customClaims||{}),role:"SUPER_ADMIN"}; delete claims.permissions; delete claims.adminValidUntil;
 await admin.auth().setCustomUserClaims(user.uid,claims);
 await admin.firestore().collection("clubAccounts").doc(user.uid).set({uid:user.uid,email:BOOTSTRAP_SUPER_ADMIN_EMAIL,displayName:user.displayName||"",photoUrl:user.photoURL||"",role:"SUPER_ADMIN",permissions:["*"],updatedAt:admin.firestore.FieldValue.serverTimestamp()},{merge:true});
 await audit(context.auth,"BOOTSTRAP_SUPER_ADMIN",user.uid); return {success:true,role:"SUPER_ADMIN"};
});
exports.grantAdminAccess = functions.https.onCall(async (data, context) => {
 requireSuperAdmin(context); const email=emailOf(data&&data.email); const permissions=Array.isArray(data&&data.permissions)?[...new Set(data.permissions)]:[]; const validUntil=String(data&&data.validUntil||"").trim();
 if (!/^\S+@\S+\.\S+$/.test(email)) throw new functions.https.HttpsError("invalid-argument","درست ای میل درج کریں۔");
 if (!permissions.length || permissions.some(p=>!ALLOWED_PERMISSIONS.includes(p))) throw new functions.https.HttpsError("invalid-argument","صرف دستیاب شعبہ وار اجازتیں منتخب کریں۔");
 if (!/^\d{4}-\d{2}-\d{2}$/.test(validUntil)) throw new functions.https.HttpsError("invalid-argument","آخری تاریخ YYYY-MM-DD فارمیٹ میں دیں۔");
 const expiry=new Date(validUntil+"T23:59:59.999Z"); if (!Number.isFinite(expiry.getTime()) || expiry.toISOString().slice(0,10)!==validUntil || expiry.getTime()<=Date.now()) throw new functions.https.HttpsError("invalid-argument","آخری تاریخ مستقبل کی ہونی چاہیے۔");
 let user; try { user=await admin.auth().getUserByEmail(email); } catch (_) { throw new functions.https.HttpsError("not-found","اس ای میل کا اکاؤنٹ پہلے ایپ میں لاگ اِن کر کے بنائیں۔"); }
 if (!user.emailVerified) throw new functions.https.HttpsError("failed-precondition","ای میل تصدیق شدہ نہیں۔");
 if (user.uid===context.auth.uid || email===BOOTSTRAP_SUPER_ADMIN_EMAIL) throw new functions.https.HttpsError("failed-precondition","بنیادی سپر ایڈمن کا کردار تبدیل نہیں کیا جا سکتا۔");
 const claims={...(user.customClaims||{}),role:"ADMIN",permissions,adminValidUntil:expiry.getTime()}; await admin.auth().setCustomUserClaims(user.uid,claims);
 await admin.firestore().collection("clubAccounts").doc(user.uid).set({uid:user.uid,email,displayName:user.displayName||"",photoUrl:user.photoURL||"",role:"ADMIN",permissions,validUntil,updatedAt:admin.firestore.FieldValue.serverTimestamp()},{merge:true});
 await audit(context.auth,"GRANT_ADMIN_ACCESS",user.uid,{permissions,validUntil}); return {success:true,uid:user.uid,email,permissions,validUntil};
});
exports.revokeAdminAccess = functions.https.onCall(async (data, context) => {
 requireSuperAdmin(context); const uid=String(data&&data.uid||"").trim(); if (!uid || uid===context.auth.uid) throw new functions.https.HttpsError("invalid-argument","درست ایڈمن اکاؤنٹ منتخب کریں۔");
 const user=await admin.auth().getUser(uid); if (emailOf(user.email)===BOOTSTRAP_SUPER_ADMIN_EMAIL) throw new functions.https.HttpsError("permission-denied","بنیادی سپر ایڈمن کو منسوخ نہیں کیا جا سکتا۔");
 const claims={...(user.customClaims||{}),role:"MEMBER"}; delete claims.permissions; delete claims.adminValidUntil; await admin.auth().setCustomUserClaims(uid,claims);
 await admin.firestore().collection("clubAccounts").doc(uid).set({role:"MEMBER",permissions:[],validUntil:"",updatedAt:admin.firestore.FieldValue.serverTimestamp()},{merge:true});
 await audit(context.auth,"REVOKE_ADMIN_ACCESS",uid); return {success:true,uid};
});
exports.listAdminGrants = functions.https.onCall(async (_data, context) => {
 requireSuperAdmin(context); const snap=await admin.firestore().collection("clubAccounts").where("role","==","ADMIN").get();
 return {admins:snap.docs.map(doc=>{const d=doc.data();return {uid:doc.id,email:d.email||"",displayName:d.displayName||"",permissions:Array.isArray(d.permissions)?d.permissions:[],validUntil:d.validUntil||""};})};
});

// Central election services. Admin SDK transactions enforce one ballot per member,
// regardless of whether the member votes at a supervised booth or from a personal phone.
const crypto = require("crypto");
const ELECTION_PERMISSION = "انتخابات اور نتائج";
function requireElectionManager(context) {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "لاگ اِن ضروری ہے۔");
  const t = context.auth.token || {};
  const superAdmin = t.role === "SUPER_ADMIN";
  const activeAdmin = t.role === "ADMIN" && Number.isFinite(t.adminValidUntil)
    && t.adminValidUntil > Date.now() && Array.isArray(t.permissions)
    && t.permissions.includes(ELECTION_PERMISSION);
  if (!superAdmin && !activeAdmin) throw new functions.https.HttpsError("permission-denied", "انتخابات کی انتظامی اجازت درکار ہے۔");
}
function electionText(v, label, max = 120) {
  const s = String(v || "").trim();
  if (!s || s.length > max) throw new functions.https.HttpsError("invalid-argument", label + " درست درج کریں۔");
  return s;
}
function normalizeMemberNo(v) {
  return electionText(v, "ممبرشپ نمبر", 64).toLocaleLowerCase("en-US");
}
function electionKey(year, office) {
  const y = electionText(year, "انتخابی سال", 4);
  if (!/^20\d{2}$/.test(y)) throw new functions.https.HttpsError("invalid-argument", "انتخابی سال درست نہیں۔");
  const o = electionText(office, "عہدہ", 120).toLocaleLowerCase("ur");
  return crypto.createHash("sha256").update(y + "|" + o).digest("hex");
}
function memberHash(memberNo) {
  return crypto.createHash("sha256").update(normalizeMemberNo(memberNo)).digest("hex");
}
function requireVerifiedUser(context) {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "لاگ اِن ضروری ہے۔");
  if (context.auth.token.email_verified !== true) throw new functions.https.HttpsError("failed-precondition", "ووٹ دینے سے پہلے ای میل کی تصدیق کریں۔");
}
exports.enrollElectionVoter = functions.https.onCall(async (data, context) => {
  requireElectionManager(context);
  const uid = electionText(data && data.uid, "ممبر کا اکاؤنٹ", 128);
  const memberNo = normalizeMemberNo(data && data.memberNo);
  const user = await admin.auth().getUser(uid);
  if (!user.emailVerified) throw new functions.https.HttpsError("failed-precondition", "ممبر کا ای میل اکاؤنٹ تصدیق شدہ ہونا چاہیے۔");
  const db = admin.firestore();
  const accountRef = db.collection("electionVoterAccounts").doc(uid);
  const memberRef = db.collection("electionVoterIdentities").doc(memberHash(memberNo));
  await db.runTransaction(async tx => {
    const [accountSnap, memberSnap] = await Promise.all([tx.get(accountRef), tx.get(memberRef)]);
    if (accountSnap.exists && accountSnap.data().memberHash !== memberHash(memberNo)) {
      throw new functions.https.HttpsError("already-exists", "اس اکاؤنٹ کے ساتھ دوسرا ممبرشپ نمبر منسلک ہے۔");
    }
    if (memberSnap.exists && memberSnap.data().uid !== uid) {
      throw new functions.https.HttpsError("already-exists", "یہ ممبرشپ نمبر پہلے ہی دوسرے اکاؤنٹ سے منسلک ہے۔");
    }
    const record = { uid, memberHash: memberHash(memberNo), memberNo, enrolledBy: context.auth.uid,
      enrolledAt: admin.firestore.FieldValue.serverTimestamp() };
    tx.set(accountRef, record, { merge: true });
    tx.set(memberRef, record, { merge: true });
  });
  await audit(context.auth, "ENROLL_ELECTION_VOTER", uid, { memberHash: memberHash(memberNo) });
  return { success: true, uid };
});
exports.saveElectionCandidate = functions.https.onCall(async (data, context) => {
  requireElectionManager(context);
  const id = electionText(data && data.id, "امیدوار شناخت", 128);
  const year = electionText(data && data.year, "انتخابی سال", 4);
  if (!/^20\d{2}$/.test(year)) throw new functions.https.HttpsError("invalid-argument", "انتخابی سال درست نہیں۔");
  const office = electionText(data && data.office, "عہدہ", 120);
  const name = electionText(data && data.name, "امیدوار کا نام", 120);
  const memberNo = normalizeMemberNo(data && data.memberNo);
  const symbol = electionText(data && data.symbol, "انتخابی نشان", 120);
  const db = admin.firestore();
  const candidateRef = db.collection("electionCandidates").doc(id);
  const duplicateQuery = db.collection("electionCandidates").where("year", "==", year).where("officeKey", "==", electionKey(year, office));
  const duplicates = await duplicateQuery.get();
  if (duplicates.docs.some(d => d.id !== id && String(d.data().memberNo || "").toLowerCase() === memberNo)) {
    throw new functions.https.HttpsError("already-exists", "اس عہدے اور سال کے لیے یہ امیدوار پہلے سے درج ہے۔");
  }
  await candidateRef.set({ id, year, office, officeKey: electionKey(year, office), name, memberNo, symbol,
    candidatePhotoUri: String(data.candidatePhotoUri || ""), symbolPhotoUri: String(data.symbolPhotoUri || ""),
    updatedBy: context.auth.uid, updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
  await audit(context.auth, "SAVE_ELECTION_CANDIDATE", id, { year, office });
  return { success: true, id };
});
exports.setElectionStatus = functions.https.onCall(async (data, context) => {
  requireElectionManager(context);
  const year = electionText(data && data.year, "انتخابی سال", 4);
  const office = electionText(data && data.office, "عہدہ", 120);
  const status = String(data && data.status || "");
  if (!["OPEN", "CLOSED"].includes(status)) throw new functions.https.HttpsError("invalid-argument", "انتخابی حالت درست نہیں۔");
  const key = electionKey(year, office);
  await admin.firestore().collection("electionContests").doc(key).set({
    year, office, status, changedBy: context.auth.uid, changedAt: admin.firestore.FieldValue.serverTimestamp()
  }, { merge: true });
  await audit(context.auth, "SET_ELECTION_STATUS", key, { year, office, status });
  return { success: true, status };
});
exports.castElectionBallot = functions.https.onCall(async (data, context) => {
  requireVerifiedUser(context);
  const year = electionText(data && data.year, "انتخابی سال", 4);
  const office = electionText(data && data.office, "عہدہ", 120);
  const candidateId = electionText(data && data.candidateId, "امیدوار", 128);
  const mode = String(data && data.mode || "personal");
  if (!["personal", "booth"].includes(mode)) throw new functions.https.HttpsError("invalid-argument", "ووٹنگ کا طریقہ درست نہیں۔");
  let memberNo;
  if (mode === "booth") {
    requireElectionManager(context);
    memberNo = normalizeMemberNo(data && data.memberNo);
    // A booth operator cannot cast for an arbitrary typed number: the member
    // must first have been verified/enrolled by an election manager.
    const enrolled = await admin.firestore().collection("electionVoterIdentities").doc(memberHash(memberNo)).get();
    if (!enrolled.exists || enrolled.data().active === false) {
      throw new functions.https.HttpsError("permission-denied", "یہ ممبر انتخابی ووٹر لسٹ میں تصدیق شدہ نہیں۔");
    }
  } else {
    const account = await admin.firestore().collection("electionVoterAccounts").doc(context.auth.uid).get();
    if (!account.exists) throw new functions.https.HttpsError("failed-precondition", "آپ کا ممبرشپ اکاؤنٹ انتظامیہ سے تصدیق شدہ اور منسلک نہیں۔");
    memberNo = normalizeMemberNo(account.data().memberNo);
  }
  const contestId = electionKey(year, office);
  const voterId = memberHash(memberNo);
  const db = admin.firestore();
  const contestRef = db.collection("electionContests").doc(contestId);
  const candidateRef = db.collection("electionCandidates").doc(candidateId);
  const ledgerRef = db.collection("electionVoterLedger").doc(contestId + "_" + voterId);
  const tallyRef = db.collection("electionTallies").doc(contestId + "_" + candidateId);
  await db.runTransaction(async tx => {
    const [contestSnap, candidateSnap, ledgerSnap] = await Promise.all([
      tx.get(contestRef), tx.get(candidateRef), tx.get(ledgerRef)
    ]);
    if (!contestSnap.exists || contestSnap.data().status !== "OPEN") {
      throw new functions.https.HttpsError("failed-precondition", "یہ انتخاب یا عہدہ اس وقت ووٹنگ کے لیے کھلا نہیں۔");
    }
    if (!candidateSnap.exists || candidateSnap.data().year !== year
      || candidateSnap.data().officeKey !== contestId) {
      throw new functions.https.HttpsError("invalid-argument", "منتخب امیدوار اس انتخابی عہدے سے تعلق نہیں رکھتا۔");
    }
    if (ledgerSnap.exists) throw new functions.https.HttpsError("already-exists", "اس ممبر کا ووٹ پہلے ہی درج ہو چکا ہے۔");
    tx.create(ledgerRef, { voterHash: voterId, mode, castAt: admin.firestore.FieldValue.serverTimestamp() });
    tx.set(tallyRef, { year, office, candidateId, votes: admin.firestore.FieldValue.increment(1),
      updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
  });
  await audit(context.auth, "CAST_ELECTION_BALLOT", contestId, { mode, voterHash: voterId });
  return { success: true, message: "آپ کا ووٹ محفوظ ہو گیا ہے۔" };
});
exports.getElectionCandidates = functions.https.onCall(async (data, context) => {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "لاگ اِن ضروری ہے۔");
  const year = electionText(data && data.year, "انتخابی سال", 4);
  const office = electionText(data && data.office, "عہدہ", 120);
  const snap = await admin.firestore().collection("electionCandidates")
    .where("year", "==", year).where("officeKey", "==", electionKey(year, office)).get();
  return { candidates: snap.docs.map(d => { const x=d.data(); return { id:d.id, year:x.year, office:x.office,
    name:x.name, symbol:x.symbol, candidatePhotoUri:x.candidatePhotoUri||"",
    symbolPhotoUri:x.symbolPhotoUri||"" }; }) };
});
exports.getElectionResults = functions.https.onCall(async (data, context) => {
  requireElectionManager(context);
  const year = electionText(data && data.year, "انتخابی سال", 4);
  const office = electionText(data && data.office, "عہدہ", 120);
  const key = electionKey(year, office);
  const contest = await admin.firestore().collection("electionContests").doc(key).get();
  if (!contest.exists || contest.data().status !== "CLOSED") {
    throw new functions.https.HttpsError("failed-precondition", "نتائج صرف ووٹنگ بند ہونے کے بعد دیکھے جا سکتے ہیں۔");
  }
  const [candidates, tallies] = await Promise.all([
    admin.firestore().collection("electionCandidates").where("year", "==", year).where("officeKey", "==", key).get(),
    admin.firestore().collection("electionTallies").where("year", "==", year).where("office", "==", office).get()
  ]);
  const counts = new Map(tallies.docs.map(d => [d.data().candidateId, d.data().votes || 0]));
  return { year, office, status: "CLOSED", results: candidates.docs.map(d => ({ id:d.id, name:d.data().name,
    symbol:d.data().symbol, votes:counts.get(d.id)||0 })) };
});

// Read authoritative server-side status for one office. Client-side cached status
// must never be treated as proof that voting is open.
exports.getElectionStatus = functions.https.onCall(async (data, context) => {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "لاگ اِن ضروری ہے۔");
  const year = electionText(data && data.year, "انتخابی سال", 4);
  const office = electionText(data && data.office, "عہدہ", 120);
  const key = electionKey(year, office);
  const snap = await admin.firestore().collection("electionContests").doc(key).get();
  return {
    year,
    office,
    status: snap.exists && ["OPEN", "CLOSED"].includes(snap.data().status) ? snap.data().status : "NOT_CONFIGURED",
    configured: snap.exists
  };
});

// A personal-phone voter can check whether an administrator has linked their
// verified Firebase account to a club membership. This endpoint reveals no ballot.
exports.getMyElectionVoterStatus = functions.https.onCall(async (_data, context) => {
  requireVerifiedUser(context);
  const snap = await admin.firestore().collection("electionVoterAccounts").doc(context.auth.uid).get();
  if (!snap.exists) return { enrolled: false };
  const record = snap.data();
  return { enrolled: record.active !== false, memberNo: record.memberNo || "" };
});
