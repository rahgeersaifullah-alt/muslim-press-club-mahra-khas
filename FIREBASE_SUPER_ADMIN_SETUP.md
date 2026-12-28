# مسلم پریس کلب ماہڑہ خاص — محفوظ ایڈمن اور سپر ایڈمن نظام

ابتدائی سپر ایڈمن: `rahgeersaifullah@gmail.com`

## مرکزی ڈیزائن
- Google/Firebase Authentication شناخت کی تصدیق کرتا ہے۔
- بنیادی سپر ایڈمن صرف verified email سے Cloud Function کے ذریعے bootstrapped ہوتا ہے۔
- Admin مقرر کرنا، اختیارات بدلنا، فہرست دیکھنا اور منسوخ کرنا صرف callable Cloud Functions کے ذریعے ممکن ہے۔
- عام صارف MEMBER اور خالی permissions سے شروع ہوتا ہے۔
- ایڈمن کو صرف منتخب شعبوں کی اجازت اور لازمی آخری تاریخ دی جاتی ہے۔
- grant/revoke/bootstrap کارروائیاں server-only `clubSecurityAudit` میں درج ہوتی ہیں۔
- Android کی Admin Access screen اب SharedPreferences کے بجائے مرکزی callable functions استعمال کرتی ہے۔
- کلائنٹ role، permissions یا audit log براہ راست تبدیل نہیں کر سکتا۔

## فعال کرنے کے لازمی مراحل
یہ GitHub commits خود بخود Firebase پر deploy نہیں ہوتے۔ درست Firebase project منتخب کرکے:
1. Cloud Functions کے لیے Firebase منصوبے کی مطلوبہ billing/plan اہلیت پوری کریں۔
2. `npm --prefix functions install`
3. `firebase deploy --only functions,firestore:rules`
4. Android ایپ میں `rahgeersaifullah@gmail.com` سے Google sign-in کریں۔
5. کامیاب bootstrap کے بعد ایپ تازہ Firebase ID token حاصل کرتی ہے۔ Firebase Console میں custom claim `role=SUPER_ADMIN` اور Function logs کی تصدیق کریں۔

## حفاظتی حدود اور اگلا کام
- Firestore کے club data modules کے لیے عمومی client access بند ہے۔ ممبران، رسیدیں، مالیات، حاضری، انتخابات اور خبریں کھولنے سے پہلے ہر collection کے لیے الگ permission-based rules اور متعلقہ callable/server checks درکار ہیں۔
- `adminValidUntil` custom claim میں آخری تاریخ milliseconds میں ہے؛ Firestore rules ہر درخواست کے وقت اس کی میعاد جانچتے ہیں۔ ٹوکن میں موجود دعویٰ ختم ہونے کی تاریخ گزرنے پر اجازت نہیں دیتا۔
- بنیادی سپر ایڈمن کی شناخت ایک مستقل allowlisted email ہے؛ اس اکاؤنٹ کی حفاظت کے لیے Google account پر مضبوط پاس ورڈ اور 2-Step Verification لازمی رکھیں۔
- یہ تبدیلیاں ابھی GitHub میں ہیں۔ Firebase deploy اور اصل Firebase project پر آزمائش مکمل ہونے تک live authorization فعال ہونے کا دعویٰ نہیں کیا جا سکتا۔
