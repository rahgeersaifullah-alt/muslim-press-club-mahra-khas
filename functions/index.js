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