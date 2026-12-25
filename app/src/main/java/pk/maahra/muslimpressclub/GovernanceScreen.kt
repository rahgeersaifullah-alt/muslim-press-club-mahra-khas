package pk.maahra.muslimpressclub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class GovernanceTopic(val id: String, val title: String, val body: String, val updatedAt: String = "")

private val governanceDefaults = listOf(
    GovernanceTopic("constitution","1۔ بنیادی اصول و ضوابط","مسلم پریس کلب ماہڑہ خاص ایک صحافتی، فلاحی اور غیر سیاسی پیشہ ورانہ پلیٹ فارم ہوگا۔ تمام ارکان قانون، صحافتی اخلاقیات، سچائی، غیر جانب داری، باہمی احترام اور ادارے کے منظور شدہ فیصلوں کی پابندی کریں گے۔\n\n1) کلب کا نام، دائرۂ کار اور مرکزی دفتر جنرل باڈی کی منظوری سے طے ہوگا۔\n2) کسی رکن کو ذاتی مفاد کے لیے کلب کا نام، مہر، لوگو، فنڈ یا پلیٹ فارم استعمال کرنے کی اجازت نہیں ہوگی۔\n3) جھوٹی خبر، نفرت انگیز مواد، کردار کشی، غیر مصدقہ الزام، ذاتی معلومات کی غیر مجاز اشاعت اور مفادات کے ٹکراؤ سے اجتناب لازم ہوگا۔\n4) تمام مالی لین دین رسید، اندراج اور قابلِ جانچ ثبوت کے ساتھ ہوگا۔\n5) عہدے خدمت اور ذمہ داری ہیں، ذاتی ملکیت یا مستقل حق نہیں۔\n6) اختلافِ رائے مہذب انداز میں اور مقررہ فورم پر پیش کیا جائے گا۔\n7) آئین میں ترمیم صرف درج شدہ قرارداد، اجلاس کی کارروائی اور مطلوبہ اکثریت کے بعد نافذ ہوگی۔\n8) جہاں قانون یا سرکاری ضابطہ اس مسودے سے مختلف ہو وہاں نافذ قانون مقدم ہوگا۔"),
    GovernanceTopic("oath","2۔ حلف نامہ","میں، __________________، مسلم پریس کلب ماہڑہ خاص کا رکن/عہدیدار مقرر ہونے پر اقرار کرتا/کرتی ہوں کہ:\n\n1) میں آئین، قواعد، منظور شدہ قراردادوں اور نافذ قانون کی پابندی کروں گا/گی۔\n2) صحافتی دیانت، درستگی، غیر جانب داری، ذرائع کے تحفظ اور تصحیح کے اصولوں کا خیال رکھوں گا/گی۔\n3) کلب کے فنڈ، ریکارڈ، لوگو، مہر، دستاویزات اور ڈیجیٹل رسائی کو امانت سمجھوں گا/گی۔\n4) ذاتی مفاد، رشوت، دباؤ، اقربا پروری یا اختیارات کے ناجائز استعمال سے اجتناب کروں گا/گی۔\n5) رازداری، ممبران کے ذاتی ڈیٹا اور شکایات کے ریکارڈ کی حفاظت کروں گا/گی۔\n6) ذمہ داری پوری دیانت سے ادا کروں گا/گی اور عہدہ چھوڑتے وقت ریکارڈ و اثاثے باقاعدہ حوالے کروں گا/گی۔\n\nنام: __________  ممبرشپ نمبر: __________  عہدہ: __________\nدستخط/انگوٹھا: __________  تاریخ: __________  گواہان: __________\n\nنوٹ: حلف نامہ دستخط اور مجاز اجلاس کی توثیق کے بعد ہی حتمی ریکارڈ تصور ہوگا۔"),
    GovernanceTopic("election","3۔ الیکشن کا طریقۂ کار","1) انتخابی شیڈول، ووٹر فہرست، نشستیں، کاغذاتِ نامزدگی، جانچ پڑتال، دستبرداری اور پولنگ کی تاریخ تحریری نوٹس سے جاری ہوگی۔\n2) ووٹر بننے کی اہلیت، واجبات کی حیثیت اور کم از کم رکنیت مدت الیکشن سے پہلے منظور شدہ انتخابی ضابطے میں واضح ہوگی۔\n3) ہر امیدوار کے لیے عہدہ، نام، مختصر منشور اور منفرد انتخابی نشان درج ہوگا۔\n4) غیر جانب دار الیکشن کمیٹی بنائی جائے گی؛ اس کے ارکان امیدوار نہیں ہوں گے۔\n5) امیدواروں کو یکساں مہم، وقت اور معلومات فراہم ہوں گی۔ دباؤ، خرید و فروخت، دھمکی یا سرکاری/ادارتی وسائل کا ناجائز استعمال ممنوع ہوگا۔\n6) ووٹنگ خفیہ بیلٹ یا جنرل باڈی کے منظور شدہ قابلِ تصدیق طریقے سے ہوگی۔ ایک ووٹر ایک نشست پر ایک ووٹ دے گا۔\n7) گنتی امیدواروں/مجاز نمائندوں کی موجودگی میں ہوگی؛ مسترد ووٹ کی وجہ درج ہوگی۔\n8) نتیجہ تحریری فارم، دستخط، تاریخ اور اعتراضات کی مدت کے ساتھ جاری ہوگا۔\n9) ٹائی کی صورت میں پہلے سے اعلان کردہ ضابطہ لاگو ہوگا؛ ضابطہ خاموش ہو تو دوبارہ پولنگ ہوگی۔\n10) شکایت مقررہ مدت میں الیکشن کمیٹی کو دی جائے گی؛ اپیل کے لیے غیر جانب دار فورم مقرر ہوگا۔\n11) حتمی نتیجہ جنرل باڈی کے ریکارڈ میں محفوظ ہوگا۔"),
    GovernanceTopic("offices","4۔ عہدیداران کے اختیارات اور ذمہ داریاں","تنظیمی اصول: ہر عہدیدار اپنے منصب کی حدود میں کام کرے گا۔ اختیارات آئین، منظور شدہ قواعد، جنرل باڈی/مجاز کابینہ کی قراردادوں اور ملکی قانون کے تابع ہوں گے۔ کوئی عہدیدار اپنے عہدے کو ذاتی مفاد، غیر مجاز مالی فائدے یا ناجائز دباؤ کے لیے استعمال نہیں کرے گا۔ جہاں کسی اختیار کے لیے اجتماعی منظوری لازم ہو وہاں انفرادی حکم کافی نہیں ہوگا۔\n\n1۔ سرپرستِ اعلیٰ\n• پریس کلب کی مجموعی سرپرستی اور رہنمائی کرنا۔\n• صدر اور کابینہ کو اہم تنظیمی معاملات میں مشورہ دینا۔\n• تنظیم کے اتحاد، وقار اور ساکھ کے تحفظ میں کردار ادا کرنا۔\n• اختلافات کی صورت میں مصالحت اور افہام و تفہیم کی کوشش کرنا۔\n• آئین اور تنظیم کے بنیادی مقاصد کے تحفظ میں رہنمائی فراہم کرنا۔\n\n2۔ صدر\n• پریس کلب کا اعلیٰ انتظامی سربراہ ہونا۔\n• تمام انتظامی، تنظیمی اور دفتری معاملات کی نگرانی کرنا۔\n• کابینہ اور عمومی اجلاسوں کی صدارت کرنا۔\n• ضرورت کے مطابق اجلاس طلب کرنا اور اراکین کو شرکت کی ہدایت دینا۔\n• تنظیمی امور کے لیے کمیٹیاں تشکیل دینا اور ذمہ داریاں تفویض کرنا۔\n• عہدیداران سے کارکردگی اور امور کی رپورٹ طلب کرنا۔\n• سرکاری، نیم سرکاری اور دیگر اداروں میں پریس کلب کی نمائندگی کرنا۔\n• آئین کے مطابق تنظیمی فیصلوں پر عمل درآمد یقینی بنانا۔\n\n3۔ سینئر نائب صدر\n• صدر کی معاونت کرنا۔\n• صدر کی غیر موجودگی میں قائم مقام صدر کی ذمہ داریاں ادا کرنا۔\n• کابینہ کے معاملات میں معاونت اور نگرانی کرنا۔\n• تنظیمی نظم و ضبط اور باہمی رابطے کو بہتر بنانا۔\n• صدر کی جانب سے تفویض کردہ انتظامی امور انجام دینا۔\n\n4۔ نائب صدر\n• صدر اور سینئر نائب صدر کی معاونت کرنا۔\n• تفویض کردہ تنظیمی و انتظامی امور انجام دینا۔\n• اجلاسوں اور تنظیمی سرگرمیوں میں فعال کردار ادا کرنا۔\n• ضرورت کے وقت صدر یا سینئر نائب صدر کی ہدایات کے مطابق ذمہ داریاں سنبھالنا۔\n\n5۔ جنرل سیکرٹری\n• پریس کلب کے تمام دفتری اور انتظامی امور کا نگران ہونا۔\n• اجلاسوں کا ایجنڈا تیار کرنا اور اراکین کو اطلاع دینا۔\n• اجلاسوں کی کارروائی، فیصلوں اور قراردادوں کا تحریری ریکارڈ مرتب کرنا۔\n• صدر اور کابینہ کے فیصلوں پر عمل درآمد کروانا۔\n• تنظیمی خط و کتابت اور سرکاری دستاویزات کی نگرانی کرنا۔\n• عہدیداران سے رابطہ رکھنا اور کارکردگی کی رپورٹ مرتب کرنا۔\n\n6۔ جوائنٹ سیکرٹری\n• جنرل سیکرٹری کی معاونت کرنا۔\n• جنرل سیکرٹری کی غیر موجودگی میں ان کی ذمہ داریاں انجام دینا۔\n• اجلاسوں کی تیاری اور اطلاع رسانی میں تعاون کرنا۔\n• تنظیمی ریکارڈ اور دفتری امور کی ترتیب میں مدد کرنا۔\n\n7۔ ڈپٹی جنرل سیکرٹری\n• جنرل سیکرٹری اور جوائنٹ سیکرٹری کی معاونت کرنا۔\n• دفتری امور جنرل سیکرٹری کی ہدایات کے مطابق انجام دینا۔\n• تنظیمی فیصلوں اور اعلانات کو متعلقہ اراکین تک پہنچانا۔\n• دفتری معاملات کی بروقت تکمیل میں معاونت کرنا۔\n\n8۔ فنانس سیکرٹری (خزانچی)\n• پریس کلب کے تمام مالی معاملات کی نگرانی کرنا۔\n• ممبران کی ماہانہ فیس، عطیات اور دیگر آمدن کا حساب رکھنا۔\n• تمام وصولیوں اور ادائیگیوں کی رسیدیں محفوظ رکھنا۔\n• آمدن و اخراجات کا مکمل رجسٹر مرتب کرنا۔\n• کابینہ کے سامنے مالی رپورٹ پیش کرنا۔\n• تنظیمی فنڈ صرف منظور شدہ مقاصد کے لیے استعمال کرنا۔\n• مالی معاملات میں شفافیت اور جواب دہی یقینی بنانا۔\n\n9۔ اسسٹنٹ فنانس سیکرٹری\n• فنانس سیکرٹری کی معاونت کرنا۔\n• ممبران کی فیس اور واجبات کا ریکارڈ مرتب کرنے میں مدد کرنا۔\n• رسیدوں، رجسٹروں اور مالی دستاویزات کو محفوظ رکھنا۔\n• فنانس سیکرٹری کی غیر موجودگی میں ان کی ہدایات کے مطابق ضروری امور انجام دینا۔\n\n10۔ سیکرٹری اطلاعات و نشریات\n• پریس کلب کے سرکاری اعلانات اور اطلاعات جاری کرنا۔\n• تنظیم کی سرگرمیوں اور اہم فیصلوں سے اراکین کو آگاہ رکھنا۔\n• پریس کلب کے سوشل میڈیا پلیٹ فارمز اور اطلاعاتی ذرائع کی نگرانی کرنا۔\n• خبروں اور اعلامیوں کی ترتیب میں تعاون کرنا۔\n• غیر مصدقہ یا غیر مجاز اطلاعات کی اشاعت سے گریز یقینی بنانا۔\n\n11۔ سیکرٹری پریس و پبلیکیشنز\n• پریس کلب کی پریس ریلیز، بیانات اور تحریری مواد کی تیاری میں معاونت کرنا۔\n• پریس کلب کی سرگرمیوں اور پروگراموں کی صحافتی دستاویزات مرتب کرنا۔\n• اخبارات، نیوز اداروں اور اشاعتی ذرائع سے پیشہ ورانہ رابطہ رکھنا۔\n• مطبوعہ اور ڈیجیٹل اشاعتوں کا ریکارڈ محفوظ رکھنا۔\n• شائع ہونے والے مواد میں درستگی اور صحافتی اصولوں کا خیال رکھنا۔\n\n12۔ سیکرٹری تنظیم و ممبرشپ\n• پریس کلب کی ممبرشپ کے تمام معاملات کی نگرانی کرنا۔\n• نئے ممبران کی درخواستیں اور کوائف وصول کرنا۔\n• ممبران کا مکمل رجسٹر اور رابطہ فہرست محفوظ رکھنا۔\n• ممبرشپ کی تجدید اور تصدیق کے معاملات دیکھنا۔\n• اجلاسوں میں ممبران کی شرکت اور حاضری کا ریکارڈ مرتب کرنا۔\n• ممبران کو ان کے حقوق اور ذمہ داریوں سے آگاہ رکھنا۔\n\n13۔ لیگل ایڈوائزر (قانونی مشیر)\n• پریس کلب کو قانونی معاملات میں مشاورت فراہم کرنا۔\n• تنظیم کے آئین، قواعد و ضوابط اور دستاویزات کا قانونی جائزہ لینا۔\n• متعلقہ قوانین اور قانونی تقاضوں سے آگاہ رکھنا۔\n• ضرورت پڑنے پر قانونی معاملات میں رہنمائی کرنا۔\n• عہدیداران کو قانونی حدود اور ذمہ داریوں کے بارے میں مشورہ دینا۔\n\n14۔ سیکرٹری ریکارڈ و دستاویزات\n• پریس کلب کا تمام دفتری اور تنظیمی ریکارڈ محفوظ رکھنا۔\n• ممبران کی فہرست، اجلاسوں کی کارروائی اور قراردادوں کا ریکارڈ مرتب کرنا۔\n• عہدیداران کی تقرری، تبدیلی اور تنظیمی نوٹیفکیشنز محفوظ رکھنا۔\n• ضروری دستاویزات کو منظم اور قابلِ رسائی انداز میں رکھنا۔\n• جنرل سیکرٹری کی ہدایات کے مطابق متعلقہ ریکارڈ فراہم کرنا۔\n\nصدر کے خصوصی انتظامی اختیارات\n• کسی بھی وقت اجلاس طلب کرنے کا اختیار۔\n• تمام عہدیداران اور ممبران کو اجلاس میں شرکت کے لیے بلانے کا اختیار۔\n• تنظیمی امور کے لیے خصوصی کمیٹیاں تشکیل دینے کا اختیار۔\n• عہدیداران کو ذمہ داریاں تفویض کرنے کا اختیار۔\n• تنظیمی معاملات پر رپورٹ طلب کرنے کا اختیار۔\n• پریس کلب کی سرکاری و تنظیمی نمائندگی کا اختیار۔\n• آئین اور منظور شدہ قواعد کے مطابق انتظامی فیصلے کرنے کا اختیار۔\nوضاحت: صدر کے اختیارات آئین، منظور شدہ قواعد اور ملکی قانون کے تابع ہوں گے۔\n\nاختیارات کی حدود اور جواب دہی\n• سرپرستِ اعلیٰ کا کردار مشاورتی، رہنمائی اور مصالحتی ہوگا؛ وہ آئینی طریقہ کار کے بغیر صدر یا جنرل باڈی کے اختیارات اپنے ہاتھ میں نہیں لے گا۔\n• قائم مقام عہدہ دار صرف متعلقہ عہدے کی غیر موجودگی یا تحریری تفویض کی مدت تک ذمہ داری ادا کرے گا۔\n• مالی منظوری، رکنیت کی معطلی/خاتمے، انتخابی نتائج اور آئینی ترمیم جیسے معاملات متعلقہ منظور شدہ فورم اور طریقۂ کار کے مطابق طے ہوں گے۔\n• ہر عہدیدار اپنے اقدامات، ریکارڈ اور تفویض کردہ ذمہ داریوں کے لیے جواب دہ ہوگا۔\n• اختیارات کی تفویض تحریری، واضح، محدود مدت اور قابلِ واپسی ہوگی۔"),
    GovernanceTopic("membership","5۔ ممبرشپ، اہلیت اور رکن کے حقوق","ممبرشپ درخواست، شناخت/صحافتی وابستگی کی مناسب تصدیق، منظوری کی تاریخ، ممبرشپ نمبر اور رابطہ ریکارڈ کے ساتھ ہوگی۔\n\nحقوق: منظور شدہ اجلاس میں شرکت، قواعد کے مطابق ووٹ، تجاویز و شکایات، اپنے ریکارڈ کی درستگی کی درخواست، اور منظور شدہ معلومات تک رسائی۔\n\nذمہ داریاں: واجبات کی ادائیگی، ضابطۂ اخلاق، اجلاس کے نظم، ادارے کی ساکھ اور ڈیٹا رازداری کا تحفظ۔\n\nممبرشپ معطلی یا خاتمے سے پہلے تحریری وجہ، جواب کا مناسب موقع، غیر جانب دار سماعت اور اپیل کا حق دیا جائے گا۔ کسی رکن کا ذاتی ڈیٹا عوامی نہیں کیا جائے گا، سوائے قانونی ضرورت یا واضح رضامندی کے۔"),
    GovernanceTopic("discipline","6۔ شکایات، نظم و ضبط اور اپیل","شکایت تحریری طور پر تاریخ، واقعہ، متعلقہ شواہد اور مطلوبہ ازالے کے ساتھ جمع ہوگی۔ شکایت وصولی نمبر دیا جائے گا۔\n\nمتعلقہ فریق کو الزام اور جواب کا مناسب موقع ملے گا۔ فیصلہ کرنے والا شخص ذاتی مفاد یا قریبی تعلق کی صورت میں کارروائی سے الگ ہوگا۔\n\nممکنہ اقدامات: تنبیہ، تربیت، عارضی اختیارات کی پابندی، معطلی یا رکنیت کے خاتمے کی سفارش؛ ہر اقدام متناسب اور تحریری ہوگا۔\n\nاپیل کا فورم اور مدت پہلے سے مقرر ہوگی۔ شکایت کنندہ یا گواہ کے خلاف انتقامی کارروائی ممنوع ہوگی۔ سنگین معاملہ قانون نافذ کرنے والے مجاز ادارے کو بھیجا جا سکتا ہے۔"),
    GovernanceTopic("finance","7۔ مالیات، فیس، جرمانے، رسیدیں اور آڈٹ","مالیاتی اصول: ہر فیس، بقایا، عطیہ، اشتہاری آمدن، ادائیگی اور جرمانہ الگ مد میں درج ہوگا۔ کوئی رقم زبانی حکم یا غیر تحریری مطالبے پر وصول نہیں کی جائے گی۔ تمام شرحیں اور تاریخیں جنرل باڈی/مجاز باڈی کی تحریری منظوری سے مقرر ہوں گی اور ایپ میں سپر ایڈمن منظوری شدہ شیڈول درج/ترمیم کرے گا۔\n\nالف۔ فیس اور واجبات کی اقسام\n1) داخلہ/رجسٹریشن فیس: نئے رکن کی منظوری کے وقت، صرف منظور شدہ شرح کے مطابق۔\n2) ممبرشپ/سالانہ تجدید فیس: منظور شدہ مدت کے آغاز یا تجدید پر۔\n3) ماہانہ ممبرشپ فیس: ہر رکن اور عہدیدار کے لیے یکساں یا جنرل باڈی کی منظور شدہ درجہ بندی کے مطابق؛ واجب الادا تاریخ ایپ میں واضح ہوگی۔\n4) سابقہ سالوں کے بقایاجات: ہر مالی سال، ماہ، مد اور اصل رقم کے ساتھ الگ الگ دکھائے جائیں؛ غیر مصدقہ بقایا رکن کے کھاتے میں شامل نہ ہو۔\n5) اشتہارات/تشہیر کی آمدن: اشتہار دینے والے، مہم/اشاعت، تاریخ، طے شدہ رقم، وصول شدہ رقم اور باقی رقم الگ درج ہو۔\n6) عطیات، تعاون، اسپانسرشپ، پروگرام/تقریب کی آمدن، اشاعتی/سروس فیس اور دیگر جائز آمدن ہر ایک اپنی واضح مد میں درج ہو۔\n7) جرمانے، ہرجانے یا تاخیر کی فیس کو عام ممبرشپ فیس یا عطیہ میں ضم نہ کیا جائے؛ ہر مد الگ رسید اور کھاتے میں ہو۔\n\nب۔ فیس جمع کرانے اور بقایا جات کا طریقہ\n1) ہر رکن کا الگ ممبرشپ کھاتہ، مقررہ فیس، واجب الادا تاریخ، جمع شدہ رقم اور بقایا دکھایا جائے۔\n2) ادائیگی نقد، بینک یا منظور شدہ ڈیجیٹل ذریعے سے ہو؛ ہر ادائیگی پر نمبر وار رسید/ڈیجیٹل رسید جاری کی جائے۔\n3) جزوی ادائیگی کی صورت میں وصول شدہ رقم، باقی رقم اور ادائیگی کی تاریخ واضح درج ہو۔\n4) مقررہ تاریخ گزرنے پر پہلے یاددہانی/بقایا نوٹس دیا جائے؛ صرف تاخیر کی وجہ سے خودکار جرمانہ نہ لگے، جب تک منظور شدہ تحریری فیس شیڈول میں واضح تاخیر فیس موجود نہ ہو۔\n5) رکن کو اپنے کھاتے کی نقل، رسید اور حساب کی درستگی پر اعتراض دینے کا حق ہوگا۔ غلط اندراج کی اصلاح آڈٹ ٹریل کے ساتھ ہوگی؛ پرانا ریکارڈ خاموشی سے حذف نہیں ہوگا۔\n6) مالی مشکلات کی درخواست پر مجاز کمیٹی قسط، مہلت یا جزوی/مکمل رعایت منظور کر سکتی ہے؛ منظوری، وجہ اور مدت تحریری درج ہوگی۔\n\nج۔ جرمانے کن خلاف ورزیوں پر زیرِ غور آسکتے ہیں\n1) مسلسل یا بار بار اجلاس سے بلاعذر غیر حاضری، اگر حاضری کی شرط اور جرمانہ پہلے سے منظور شدہ ہو۔\n2) اجلاس یا کلب کے نظم میں دانستہ خلل، بدتمیزی، دھمکی یا ہراسانی، ثبوت اور سماعت کے بعد۔\n3) کلب کا نام، لوگو، مہر، عہدہ یا پلیٹ فارم غیر مجاز ذاتی/تجارتی مقصد کے لیے استعمال کرنا۔\n4) کلب کی رقم، رسید، اثاثے یا دستاویزات میں ثابت شدہ بے ضابطگی، غلط بیانی یا غیر مجاز استعمال۔\n5) کلب کے ریکارڈ، ڈیٹا یا خفیہ معلومات کو غیر مجاز طور پر افشا یا تبدیل کرنا۔\n6) منظور شدہ ذمہ داری یا امانت جان بوجھ کر واپس نہ کرنا، بشرطیکہ نقصان/کوتاہی کا ثبوت موجود ہو۔\n7) صحافتی ضابطۂ اخلاق کی سنگین خلاف ورزی؛ اس پر مالی جرمانے کے بجائے تنبیہ، تصحیح، تربیت یا تادیبی کارروائی بھی موزوں ہوسکتی ہے۔\nنوٹ: ہر خلاف ورزی پر لازماً مالی جرمانہ نہیں ہوگا۔ محض اختلافِ رائے، تنقید، شکایت درج کرانے یا قانونی حق استعمال کرنے پر جرمانہ نہیں لگایا جا سکتا۔\n\nد۔ جرمانہ عائد کرنے کا لازمی طریقۂ کار\n1) واقعہ، تاریخ، متعلقہ شق، دستیاب ثبوت اور شکایت کنندہ/رپورٹ درج کرکے کیس نمبر بنایا جائے۔\n2) متعلقہ رکن کو تحریری شوکاز نوٹس دیا جائے جس میں الزام، ثبوت کا خلاصہ، ممکنہ کارروائی اور جواب کی آخری تاریخ درج ہو۔\n3) رکن کو مناسب وقت، دستاویزات دیکھنے اور زبانی/تحریری وضاحت دینے کا موقع دیا جائے۔\n4) شکایت کنندہ، گواہ یا ذاتی مفاد رکھنے والا عہدیدار فیصلہ سازی میں شامل نہ ہو۔\n5) مجاز غیر جانب دار کمیٹی شواہد، جواب، سابقہ ریکارڈ اور تناسب دیکھ کر تحریری سفارش کرے۔\n6) جرمانے کی رقم صرف اسی وقت مقرر ہو جب متعلقہ خلاف ورزی اور اس کی رقم/حد پہلے سے جنرل باڈی یا مجاز باڈی کی منظور شدہ جرمانہ فہرست میں موجود ہو۔ نئی رقم سابقہ واقعے پر لاگو نہ ہوگی۔\n7) فیصلہ، وجہ، متعلقہ آئینی شق، رقم، ادائیگی کی آخری تاریخ اور اپیل کا طریقہ تحریری حکم میں درج ہو۔\n8) رکن کو فیصلے کے خلاف مقررہ مدت میں غیر جانب دار اپیل فورم سے رجوع کا حق ہوگا۔ اپیل کا فیصلہ آنے تک، سوائے فوری حفاظتی/قانونی ضرورت کے، متنازع جرمانے کی جبری وصولی مؤخر رہے گی۔\n9) جرمانہ صرف سرکاری رسید کے ذریعے وصول ہو؛ وصولی فنانس سیکرٹری درج کرے اور مجاز آڈیٹر/کمیٹی جانچ سکے۔\n10) جرمانہ عائد کرنے والا عہدیدار خود رقم وصول کرکے اپنے پاس نہیں رکھ سکتا۔ جرمانے کی آمدن کلب کے سرکاری فنڈ میں جمع ہوگی۔\n\nہ۔ جرمانوں کی نوعیت اور تناسب\n• پہلی معمولی خلاف ورزی: تحریری تنبیہ یا اصلاحی ہدایت؛ مالی جرمانہ صرف منظور شدہ جدول کے مطابق۔\n• بار بار ثابت شدہ خلاف ورزی: سابقہ تنبیہات کو مدنظر رکھ کر متناسب کارروائی؛ ہر بار الگ نوٹس اور سماعت لازم۔\n• سنگین مالی/انتظامی بے ضابطگی: رقم کی واپسی یا ثابت شدہ نقصان کی تلافی کا مطالبہ، الگ تادیبی کارروائی اور ضرورت پر قانونی مشورہ۔ تلافی اور جرمانہ دو الگ اندراج ہوں گے۔\n• کسی جرمانے پر سود، مرکب جرمانہ یا روزانہ بڑھتی رقم خودکار طور پر لاگو نہیں ہوگی، جب تک قانون اور باقاعدہ منظور شدہ پالیسی اس کی اجازت نہ دے۔\n• جرمانے کی حد، رعایت، معافی، قسط اور اپیل کی مدت صرف منظور شدہ شیڈول میں درج ہوگی۔\n\nو۔ شفافیت، رسید اور آڈٹ\n1) ہر وصولی پر مسلسل نمبر وار رسید؛ منسوخ رسید بھی ریکارڈ میں محفوظ ہو۔\n2) آمدن و اخراجات کا رجسٹر، ممبر وار لیجر، بقایاجات، اشتہاری آمدن، عطیات، جرمانے اور رعایتوں کی الگ رپورٹس بنیں۔\n3) ہر مالی اندراج میں تاریخ، مد، رقم، ادائیگی کا ذریعہ، رسید نمبر، اندراج کرنے والا اور منظوری دینے والا محفوظ ہو۔\n4) ماہانہ مالی رپورٹ کابینہ اور سالانہ حساب جنرل باڈی/مجاز آڈٹ کے سامنے پیش ہو۔\n5) سپر ایڈمن منظور شدہ شرح/متن ایپ میں درج یا ترمیم کر سکتا ہے، مگر اصل منظوری کی قرارداد، مؤثر تاریخ، ترمیم کی وجہ اور سابقہ ورژن محفوظ رہیں گے۔ سپر ایڈمن اکیلا نئی فیس یا جرمانہ نافذ نہیں کرے گا جب تک اسے آئینی فورم سے منظوری نہ ملی ہو۔\n\nز۔ شرحوں کی منظوری اور نفاذ\nداخلہ فیس: [منظور شدہ رقم درج کی جائے]؛ ماہانہ فیس: [منظور شدہ رقم درج کی جائے]؛ سالانہ/تجدید فیس: [منظور شدہ رقم درج کی جائے]؛ تاخیر فیس: [اگر منظور ہو تو رقم/مدت درج کی جائے]؛ ہر خلاف ورزی کا جرمانہ: [منظور شدہ جدول کے مطابق درج کیا جائے]۔\nان تمام رقموں کے ساتھ منظوری کی قرارداد نمبر، تاریخ، مؤثر ہونے کی تاریخ اور منظوری دینے والا فورم لازماً درج ہوگا۔ جب تک یہ خانے منظور شدہ فیصلے سے پُر نہ ہوں، ایپ کوئی مقررہ جرمانہ یا اضافی فیس خودکار طور پر عائد نہیں کرے گی۔"),
    GovernanceTopic("meetings","8۔ اجلاس، کورم اور قراردادیں","اجلاس کا نوٹس، تاریخ، وقت، مقام، ایجنڈا اور مطلوبہ دستاویزات مناسب پیشگی مدت سے جاری ہوں گی۔\n\nحاضری، کورم، صدارت، زیرِ بحث نکات، قرارداد کا مکمل متن، ووٹ/اختلاف، ذمہ دار فرد اور تکمیل کی تاریخ منٹس میں درج ہوگی۔\n\nہنگامی اجلاس کی وجہ اور فیصلے کی توثیق اگلے باقاعدہ اجلاس میں ہوگی۔ قراردادیں صرف مجاز فورم اور منظور شدہ اکثریت سے نافذ ہوں گی۔\n\nمنٹس کی تصدیق صدر اور جنرل سیکرٹری/مجاز دستخط کنندگان کریں گے۔"),
    GovernanceTopic("digital_privacy","9۔ ڈیجیٹل ریکارڈ، رازداری اور نگرانی","ایپ میں صرف ادارہ جاتی ضرورت کا کم سے کم ڈیٹا رکھا جائے گا۔ استعمال کے اعدادوشمار صرف واضح رضامندی، مقصد کی وضاحت اور محفوظ رسائی کے ساتھ جمع ہوں گے۔\n\nوزٹ لاگ میں رضامندی دینے والے صارف کے لیے صفحہ/ماڈیول، وقت، دورانیہ اور ایپ سیشن درج ہوسکتا ہے۔ پاس ورڈ، پیغامات، رابطہ فہرست، مقام یا ذاتی فائلیں جمع نہیں کی جائیں گی۔\n\nمقامی موبائل کا لاگ خودبخود دوسرے موبائلوں کے ساتھ مشترک نہیں ہوتا۔ مجموعی انسٹال/فعال ڈیوائسز کی گنتی کے لیے محفوظ سرور، واضح رجسٹریشن اور رازداری کی پالیسی درکار ہوگی۔ آف لائن موبائل کی ناکام رسائی کو درست طور پر معلوم نہیں کیا جا سکتا جب تک وہ بعد میں رضامندی کے ساتھ رپورٹ نہ کرے۔\n\nہر رکن کو معلوم ہوگا کہ کون سا ڈیٹا، کیوں، کتنی مدت کے لیے اور کس کے اختیار میں محفوظ ہے۔ ریکارڈ دیکھنے/برآمد کرنے کے اختیارات محدود ہوں گے۔")
)

private fun loadGovernance(context: Context): List<GovernanceTopic> {
    val raw = context.getSharedPreferences("club_governance_v1", Context.MODE_PRIVATE).getString("topics", null) ?: return governanceDefaults
    return try {
        val array = JSONArray(raw)
        val saved = (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            GovernanceTopic(o.optString("id"), o.optString("title"), o.optString("body"), o.optString("updatedAt"))
        }.associateBy { it.id }
        governanceDefaults.map { saved[it.id] ?: it }
    } catch (_: Exception) { governanceDefaults }
}

private fun saveGovernance(context: Context, topics: List<GovernanceTopic>): Boolean {
    val array = JSONArray()
    topics.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("updatedAt", it.updatedAt)) }
    return context.getSharedPreferences("club_governance_v1", Context.MODE_PRIVATE).edit().putString("topics", array.toString()).commit()
}

private fun wrapUrdu(text: String, paint: Paint, maxWidth: Float): List<String> {
    val out = mutableListOf<String>()
    text.split("\n").forEach { paragraph ->
        if (paragraph.isBlank()) { out.add(""); return@forEach }
        var line = ""
        paragraph.split(Regex("\\s+")).forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                out.add(line); line = word
            } else line = candidate
        }
        if (line.isNotEmpty()) out.add(line)
    }
    return out
}

private fun drawRtlText(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
    if (text.isNotEmpty()) canvas.drawTextRun(text, 0, text.length, 0, text.length, x, y, true, paint)
}

private fun createTopicPdf(topic: GovernanceTopic): ByteArray {
    val document = PdfDocument()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(24, 61, 43); textSize = 18f; typeface = Typeface.create("sans-serif", Typeface.NORMAL); textAlign = Paint.Align.RIGHT }
    val titlePaint = Paint(paint).apply { textSize = 26f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
    val pageWidth = 595
    val pageHeight = 842
    val margin = 42f
    val lines = wrapUrdu(topic.body, paint, pageWidth - margin * 2)
    var lineIndex = 0
    var pageNo = 1
    while (lineIndex < lines.size || pageNo == 1) {
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        val canvas = page.canvas
        val right = pageWidth - margin
        canvas.drawColor(android.graphics.Color.WHITE)
        titlePaint.color = android.graphics.Color.rgb(18, 61, 43)
        drawRtlText(canvas, "مسلم پریس کلب ماہڑہ خاص", right, 58f, titlePaint)
        paint.textSize = 16f
        drawRtlText(canvas, topic.title, right, 94f, paint)
        paint.textSize = 11f
        drawRtlText(canvas, "دستاویز کی حیثیت: قابلِ ترمیم مسودہ — منظوری کے بعد نافذ ہوگا", right, 120f, paint)
        paint.textSize = 14f
        var y = 158f
        while (lineIndex < lines.size && y < pageHeight - 55f) {
            drawRtlText(canvas, lines[lineIndex], right, y, paint)
            y += 25f
            lineIndex++
        }
        paint.textSize = 10f
        drawRtlText(canvas, "تاریخِ اجرا/ترمیم: ${topic.updatedAt.ifBlank { "ابتدائی مسودہ" }}     صفحہ $pageNo", right, pageHeight - 25f, paint)
        document.finishPage(page)
        pageNo++
        if (lineIndex >= lines.size) break
    }
    val output = ByteArrayOutputStream()
    document.writeTo(output)
    document.close()
    return output.toByteArray()
}

private fun createTopicPoster(topic: GovernanceTopic): ByteArray {
    val bitmap = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.rgb(243, 245, 242))
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 46f; typeface = Typeface.create("sans-serif", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(27, 48, 39); textSize = 30f; typeface = Typeface.create("sans-serif", Typeface.NORMAL); textAlign = Paint.Align.RIGHT }
    val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(216, 180, 90); textSize = 28f; typeface = Typeface.create("sans-serif", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(18, 61, 43) }
    canvas.drawRoundRect(36f, 36f, 1044f, 250f, 32f, 32f, bg)
    drawRtlText(canvas, "مسلم پریس کلب ماہڑہ خاص", 990f, 112f, titlePaint)
    drawRtlText(canvas, topic.title, 990f, 190f, goldPaint)
    bodyPaint.textSize = 30f
    val lines = wrapUrdu(topic.body, bodyPaint, 930f)
    var y = 330f
    lines.take(25).forEach { line ->
        if (y < 1240f) { drawRtlText(canvas, line, 990f, y, bodyPaint); y += 43f }
    }
    val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(18, 61, 43); textSize = 24f; textAlign = Paint.Align.RIGHT }
    drawRtlText(canvas, "سرکاری حیثیت: مجاز اجلاس کی منظوری کے بعد", 990f, 1360f, footer)
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    bitmap.recycle()
    return out.toByteArray()
}

@Composable
fun GovernanceScreen(context: Context, onBack: () -> Unit) {
    val topics = remember { mutableStateListOf<GovernanceTopic>().also { it.addAll(loadGovernance(context)) } }
    var selectedId by remember { mutableStateOf(topics.firstOrNull()?.id.orEmpty()) }
    val selected = topics.firstOrNull { it.id == selectedId } ?: topics.first()
    var title by remember(selected.id) { mutableStateOf(selected.title) }
    var body by remember(selected.id) { mutableStateOf(selected.body) }
    var message by remember { mutableStateOf("") }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) try { context.contentResolver.openOutputStream(uri)?.use { it.write(createTopicPdf(selected)) } ?: error("فائل نہیں کھل سکی"); message = "PDF فائل محفوظ ہوگئی۔" } catch (e: Exception) { message = "PDF محفوظ نہیں ہوئی: ${e.message}" }
    }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) try { context.contentResolver.openOutputStream(uri)?.use { it.write(createTopicPoster(selected)) } ?: error("فائل نہیں کھل سکی"); message = "پوسٹر PNG تصویر محفوظ ہوگئی۔" } catch (e: Exception) { message = "پوسٹر محفوظ نہیں ہوا: ${e.message}" }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(appText(LocalAppLanguage.current, "دستور، حلف نامہ اور انتظامی رہنما", "Constitution, Oath and Governance Guide"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(appText(LocalAppLanguage.current, "ہر موضوع الگ • سپر ایڈمن کے لیے ترمیم", "Separate topics • Super Admin can edit"), color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }
        Text("اہم: یہ ابتدائی قابلِ ترمیم مسودے ہیں۔ حتمی نفاذ کے لیے جنرل باڈی/مجاز فورم کی قرارداد، تاریخ اور دستخط درج کریں۔", Modifier.fillMaxWidth().padding(12.dp), color = Color(0xFF76571B), fontSize = 12.sp, textAlign = TextAlign.End)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(topics, key = { it.id }) { topic ->
                Card(Modifier.fillMaxWidth().clickable { selectedId = topic.id }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = if (topic.id == selectedId) Color(0xFFE2EFE6) else Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (topic.id == selectedId) "منتخب" else "کھولیں", color = Color(0xFF123D2B), fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text(topic.title, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(LocalAppLanguage.current, "منتخب موضوع میں ترمیم", "Edit Selected Topic"), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "موضوع کا عنوان", "Topic Title")) }, singleLine = true)
                        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp), label = { Text(appText(LocalAppLanguage.current, "مکمل تفصیل / شقیں", "Full Details / Clauses")) }, minLines = 10)
                        Button(onClick = {
                            val updated = selected.copy(title = title.trim(), body = body.trim(), updatedAt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale("ur","PK")).format(Date()))
                            val all = topics.map { if (it.id == selected.id) updated else it }
                            if (title.isNotBlank() && body.isNotBlank() && saveGovernance(context, all)) {
                                topics.clear(); topics.addAll(all); message = "موضوع محفوظ ہوگیا۔ سابقہ موضوعات اور دوسرے شعبوں کا ڈیٹا برقرار ہے۔"
                            } else message = "عنوان/تفصیل خالی نہ ہو؛ محفوظ کرنے میں مسئلہ ہوا۔"
                        }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "تبدیلی محفوظ کریں", "Save Changes")) }
                        OutlinedButton(onClick = { pdfLauncher.launch("MPC_${selected.id}.pdf") }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "اس موضوع کی PDF بنائیں", "Create PDF for This Topic")) }
                        OutlinedButton(onClick = { imageLauncher.launch("MPC_${selected.id}_poster.png") }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "اس موضوع کا پوسٹر / تصویر بنائیں", "Create Poster / Image for This Topic")) }
                        if (message.isNotBlank()) Text(message, color = Color(0xFF123D2B), fontSize = 12.sp, textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}
