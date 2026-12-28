# ابتدائی سپر ایڈمن اور Firebase سکیورٹی

ابتدائی سپر ایڈمن اکاؤنٹ: `rahgeersaifullah@gmail.com`

## اس تبدیلی میں کیا شامل ہے
- `bootstrapSuperAdmin` callable Cloud Function صرف اسی عین، verified ای میل کو SUPER_ADMIN بنا سکتی ہے۔
- کردار اور permissions صرف Firebase Admin SDK سے لکھے جاتے ہیں۔
- Firestore rules عام صارف کو اپنا اکاؤنٹ صرف MEMBER اور خالی permissions کے ساتھ بنانے دیتی ہیں؛ کلائنٹ کردار یا اختیارات تبدیل نہیں کر سکتا۔
- نئے اکاؤنٹس بطور ڈیفالٹ MEMBER رہتے ہیں۔
- دوسرے حساس مجموعوں کے لیے فی ماڈیول rules تیار ہونے تک blanket client access بند ہے۔

## فعال کرنے کے لازمی مراحل
یہ فائلیں GitHub میں شامل ہونا خودکار deployment نہیں ہے۔ Firebase Console/CLI میں اسی Firebase project سے منسلک درست credentials کے ساتھ:

1. Firebase project منتخب کریں اور Cloud Functions کے لیے billing/plan کی مطلوبہ اہلیت پوری کریں۔
2. `npm --prefix functions install`
3. `firebase deploy --only functions,firestore:rules`
4. Android ایپ میں کامیاب Google sign-in کے بعد authenticated user کے طور پر callable `bootstrapSuperAdmin` چلائیں۔ کامیابی کے بعد تازہ ID token حاصل کریں تاکہ `role=SUPER_ADMIN` claim لوڈ ہو۔
5. Firebase Console میں Authentication user کا ای میل verified ہونا لازمی ہے۔

## اہم موجودہ حد
Android کلائنٹ میں callable invocation ابھی منسلک نہیں کی گئی؛ اس لیے صرف ان backend فائلوں کے commit ہونے سے اکاؤنٹ فوراً SUPER_ADMIN نہیں بنتا۔ deployment اور sign-in کے بعد callable چلانا باقی ہے۔ موجودہ مقامی AdminAccessScreen حقیقی authorization نہیں ہے۔ حساس انتخابی/مالیاتی collections کو کھولنے سے پہلے ان کے الگ rules اور server-side checks لکھے اور ٹیسٹ کیے جائیں۔
