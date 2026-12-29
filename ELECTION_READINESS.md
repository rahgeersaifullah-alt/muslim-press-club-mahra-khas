# انتخابی نظام — تکمیل اور عملی تیاری کی فہرست

## سرور پر موجود callable خدمات
- `enrollElectionVoter`: مجاز انتخابی منتظم ممبر کے تصدیق شدہ Firebase UID کو ممبرشپ نمبر سے منسلک کرتا ہے۔
- `saveElectionCandidate`: مجاز منتظم امیدوار محفوظ کرتا ہے اور ایک انتخابی عہدے میں ایک ممبرشپ نمبر کی تکرار روکتا ہے۔
- `setElectionStatus` اور `getElectionStatus`: ہر انتخابی سال اور عہدے کی مرکزی حالت۔
- `castElectionBallot`: ذاتی موبائل اور مجاز پولنگ بوتھ دونوں کے لیے Firestore transaction؛ ایک ممبر فی عہدہ صرف ایک بار ووٹ دے سکتا ہے۔
- `getElectionCandidates`: امیدواروں کی فہرست۔
- `getElectionResults`: صرف انتخاب بند ہونے کے بعد مجاز منتظم کو نتائج۔

## لازمی تعیناتی
یہ کوڈ GitHub میں ہونا Firebase پر deploy ہونے کے برابر نہیں۔ درست Firebase project منتخب کرکے:
```bash
npm --prefix functions install
firebase deploy --only functions,firestore:rules
```

## ابھی مکمل ہونے کا دعویٰ کیوں نہیں کیا جا سکتا
- Android `ElectionScreen.kt` ابھی بھی مقامی SharedPreferences سے امیدوار، ووٹ اور انتخابی حالت پڑھتا/لکھتا ہے۔ اسے callable functions کے ساتھ مکمل طور پر تبدیل اور ہم آہنگ کرنا باقی ہے۔
- ذاتی موبائل کے لیے voter account enrollment کا callable موجود ہے، لیکن اس کی انتظامی اسکرین اور حقیقی ممبر directory سے UID/member number کی تصدیق کا مربوط workflow باقی ہے۔
- پولنگ بوتھ پر QR صرف ممبرشپ نمبر دیتا ہے؛ QR بذاتِ خود شناخت کا ثبوت نہیں۔ اصل کارڈ/شناخت کی بالمشافہ تصدیق اور مجاز منتظم کی enrollment ضروری ہے۔
- امیدواروں کی تصاویر فی الحال مقامی content URI ہو سکتی ہیں؛ دوسرے موبائلوں پر دکھانے کے لیے Firebase Storage upload/download نظام درکار ہے۔
- موجودہ Firestore catch-all rule کلائنٹ کی براہِ راست رسائی بند رکھتا ہے؛ callable Admin SDK اس سے الگ کام کرتا ہے۔ اسے کھولنے کی ضرورت نہیں۔
- ووٹوں کی خفیہ کاری، دو طریقوں سے ایک ووٹ کی روک، ووٹنگ کے دوران concurrency، بندش کے بعد نتائج، بحالی اور export کی حقیقی Firebase project پر acceptance testing باقی ہے۔
- سرکاری PDF/JPG بیلٹ، ووٹر لسٹ اور نتیجہ رپورٹ ابھی اس مرحلے میں شامل نہیں۔

## قبولیت ٹیسٹ
1. ایک ممبر کو صرف ایک verified Firebase UID سے enroll کیا جائے۔
2. وہی ممبر پہلے ذاتی موبائل سے ووٹ دے؛ پھر بوتھ سے دوبارہ ووٹ کی کوشش مسترد ہو۔
3. یا بوتھ سے ووٹ کے بعد ذاتی موبائل کی کوشش مسترد ہو۔
4. دوسرے ممبر کا ووٹ کامیاب ہو۔
5. بند انتخاب میں کوئی ووٹ قبول نہ ہو۔
6. نتائج صرف CLOSED حالت اور مجاز منتظم کو دکھیں۔
7. دو مختلف موبائلوں پر امیدوار، حالت اور نتائج یکساں ہوں۔
8. کسی کلائنٹ کو voter ledger یا خام tally براہِ راست پڑھنے/لکھنے کی اجازت نہ ہو۔

**حالت:** سرور کی بنیادی callable خدمات GitHub میں ہیں؛ Android integration، Firebase deployment، ممبر شناخت workflow، exports اور حقیقی acceptance tests باقی ہیں۔ اس دستاویز کو تکمیل کا ثبوت نہیں بلکہ باقی کام کی فہرست سمجھا جائے۔
