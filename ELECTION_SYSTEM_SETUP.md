# مسلم پریس کلب ماہڑہ خاص — انتخابی نظام کی تعیناتی اور آپریشن

## ووٹنگ کے دونوں طریقے
- ذاتی موبائل: ممبر اپنے verified Firebase Authentication اکاؤنٹ سے لاگ اِن ہو۔ انتخابی منتظم پہلے اس UID کو اصل ممبرشپ نمبر کے ساتھ تصدیق کرکے `enrollElectionVoter` callable کے ذریعے منسلک کرے۔
- پولنگ بوتھ: مجاز انتخابی منتظم ووٹر کا اصل ممبر کارڈ/شناخت بالمشافہ چیک کرے، پھر ممبرشپ نمبر درج/QR سے پڑھے۔ سرور صرف پہلے سے تصدیق شدہ `electionVoterIdentities` اندراج قبول کرتا ہے۔
- دونوں طریقوں میں voter ledger کی ایک ہی کلید استعمال ہوتی ہے، اس لیے ایک ممبر ایک ہی انتخابی عہدے پر صرف ایک ووٹ دے سکتا ہے۔

## Callable Functions
- `enrollElectionVoter`: تصدیق شدہ ممبر اکاؤنٹ اور ممبرشپ نمبر منسلک کرنا؛ صرف election manager۔
- `saveElectionCandidate`: امیدوار کا مرکزی اندراج؛ صرف election manager۔
- `setElectionStatus`: سال اور عہدے کے مطابق ووٹنگ کھولنا/بند کرنا؛ صرف election manager۔
- `castElectionBallot`: ذاتی یا بوتھ ووٹ کو Firestore transaction میں محفوظ کرنا۔
- `getElectionCandidates`: انتخابی امیدواروں کی عوامی تفصیل؛ ممبرشپ نمبر واپس نہیں کرتا۔
- `getElectionResults`: صرف انتخاب بند ہونے کے بعد نتائج؛ صرف election manager۔

## تعیناتی
یہ GitHub commit خود بخود Firebase میں deploy نہیں ہوتا۔ Firebase Console/CLI میں درست project منتخب کریں، پھر:
```bash
npm --prefix functions install
firebase deploy --only functions,firestore:rules,firestore:indexes
```

## لازمی انتظامی تیاری
1. ممبران کی اصل، تازہ اور منظور شدہ ووٹر لسٹ تیار کریں۔
2. ہر ممبر کی شناخت/ممبرشپ کارڈ کی تصدیق کرکے اس کا Firebase UID معلوم کریں، پھر اسے `enrollElectionVoter` کے ذریعے درج کریں۔ ایک UID اور ایک ممبرشپ نمبر کی پابندی سرور نافذ کرتا ہے۔
3. بوتھ ووٹنگ میں آپریٹر لازماً اصل کارڈ/شناخت دیکھے؛ صرف QR تصویر کو شناخت نہ سمجھیں۔
4. امیدوار، سال اور عہدہ مرکزی callable سے درج کریں۔ پرانے SharedPreferences ریکارڈ خودکار طور پر مرکزی امیدوار نہیں بنتے؛ انہیں تصدیق کے بعد منتقل کریں۔
5. ہر عہدے کی ووٹنگ بند کرنے کے بعد ہی سرکاری نتائج حاصل کریں۔

## موجودہ حد / واضح احتیاط
Android ElectionScreen کا موجودہ ووٹنگ UI ابھی پرانے مقامی SharedPreferences پر مبنی ہے۔ اسے callable functions کے ساتھ جوڑنے، مقامی امیدوار/ووٹ ڈیٹا کی تصدیق شدہ منتقلی، نتائج/PDF/JPG رپورٹس، Firebase project deployment اور حقیقی متعدد موبائل ٹیسٹنگ کے بغیر یہ نظام production-ready نہیں ہے۔ GitHub Actions کا سبز Android build صرف APK compilation اور JavaScript syntax check ثابت کرتا ہے؛ یہ Firebase deployment یا انتخابی عمل کی صحت ثابت نہیں کرتا۔

## رازداری اور آڈٹ
سرور پر voter identity ledger اور candidate tally الگ collections میں ہیں؛ tally document میں voter ID نہیں رکھا جاتا۔ کسی حقیقی انتخاب سے پہلے independent test accounts کے ساتھ دوہرا ووٹ، booth/personal cross-mode duplicate، بند انتخاب، غلط candidate، غیر enrolled voter اور concurrent requests کے ٹیسٹ کریں۔
