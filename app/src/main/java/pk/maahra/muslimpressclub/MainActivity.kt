package pk.maahra.muslimpressclub

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Navy = Color(0xFF123D2B)
private val Gold = Color(0xFFD8B45A)
private val Canvas = Color(0xFFF3F5F2)
private val Ink = Color(0xFF1B3027)

data class ClubSection(val id: String, val title: String, val subtitle: String, val icon: String, val fields: List<String>)
data class ClubRecord(val id: String, val title: String, val detail: String, val amount: String)

private val sections = listOf(
    ClubSection("members","ممبران","ارکان اور ممبرشپ","👥", listOf("ممبر کا نام","ممبرشپ نمبر / رابطہ","عہدہ، حیثیت یا نوٹ")),
    ClubSection("finance","مالیات","آمدن، اخراجات، بقایاجات","💳", listOf("مد / تفصیل","قسم: آمدن یا خرچ","رقم (روپے)")),
    ClubSection("receipts","رسید بک","وصولی اور ادائیگی رسیدیں","🧾", listOf("رسید / ادا کنندہ کا نام","مد اور ادائیگی کی تفصیل","رقم (روپے)")),
    ClubSection("ads","اشتہارات","اشتہار اور ادائیگیوں کا حساب","📢", listOf("ادارہ / اشتہار دہندہ","اشتہار اور ادائیگی کی تفصیل","رقم (روپے)")),
    ClubSection("news","خبریں و پریس ریلیز","ادارے کی اشاعتیں","📰", listOf("سرخی","خبر / پریس ریلیز کی تفصیل","حوالہ یا تاریخ")),
    ClubSection("notices","نوٹیفکیشنز","اعلانات اور سرکلرز","🔔", listOf("عنوان","اعلان کی تفصیل","تاریخ / نمبر")),
    ClubSection("constitution","آئین و ضوابط","قوانین اور پالیسی","📘", listOf("شق / عنوان","قانون یا ضابطے کی تفصیل","منظوری / حوالہ")),
    ClubSection("meetings","اجلاس و کارروائی","میٹنگ منٹس اور فیصلے","🗓️", listOf("اجلاس کا عنوان","ایجنڈا، حاضری یا فیصلہ","تاریخ")),
    ClubSection("office","عہدیداران","انتظامی باڈی","🏛️", listOf("عہدیدار کا نام","عہدہ","مدت / رابطہ")),
    ClubSection("activities","سرگرمیاں","پروگرام اور ایونٹس","🎤", listOf("سرگرمی / پروگرام","تفصیل اور شرکاء","تاریخ")),
    ClubSection("reports","کارکردگی ریکارڈ","کارکردگی اور جائزے","📊", listOf("رپورٹ کا عنوان","کارکردگی / نتائج","مدت")),
    ClubSection("settings","ترتیبات","ایپ اور انتظامی نوٹس","⚙️", listOf("عنوان","تفصیل","حوالہ"))
)


private data class BikramiDate(val day: Int, val month: String, val year: Int, val estimated: Boolean)

private fun bikramiDate(now: Calendar): BikramiDate {
    val y = now.get(Calendar.YEAR)
    val monthNames = listOf("ماگھ", "پھگن", "چیت", "ویساکھ", "جیٹھ", "ہاڑ", "ساون", "بھادوں", "اسو", "کاتک", "مگھر", "پوہ")
    val exactStarts = when (y) {
        2026 -> listOf(14,12,14,14,15,15,16,17,17,17,16,16)
        2027 -> listOf(14,13,15,14,15,15,17,17,17,17,16,16)
        else -> listOf(14,12,14,14,15,15,16,17,17,17,16,16)
    }
    val starts = exactStarts.mapIndexed { index, day ->
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"), Locale("en", "PK"))
        cal.clear()
        cal.set(y, index, day, 0, 0, 0)
        cal
    }
    val today = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"), Locale("en", "PK")).apply {
        timeInMillis = now.timeInMillis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    var chosen = -1
    for (i in starts.indices) if (!today.before(starts[i])) chosen = i
    if (chosen >= 0) {
        val diff = ((today.timeInMillis - starts[chosen].timeInMillis) / 86400000L).toInt() + 1
        val bikramiYear = y + if (chosen >= 3) 57 else 56
        return BikramiDate(diff, monthNames[chosen], bikramiYear, y !in 2026..2027)
    }
    val previous = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"), Locale("en", "PK"))
    previous.clear(); previous.set(y - 1, 11, 16, 0, 0, 0)
    val diff = ((today.timeInMillis - previous.timeInMillis) / 86400000L).toInt() + 1
    return BikramiDate(diff, "پوہ", y + 55, true)
}

@Composable
private fun DatePanel() {
    val now = remember { Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"), Locale("en", "PK")) }
    val dayName = SimpleDateFormat("EEEE", Locale("ur", "PK")).format(Date(now.timeInMillis))
    val gregorian = SimpleDateFormat("dd MMMM yyyy", Locale("ur", "PK")).format(Date(now.timeInMillis))
    val hijri = remember {
        val islamic = IslamicCalendar(TimeZone.getTimeZone("Asia/Karachi"), ULocale("ar@calendar=islamic-umalqura"))
        islamic.timeInMillis = now.timeInMillis
        val names = listOf("محرم", "صفر", "ربیع الاول", "ربیع الثانی", "جمادی الاول", "جمادی الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذوالقعدہ", "ذوالحجہ")
        "${islamic.get(Calendar.DAY_OF_MONTH)} ${names[islamic.get(Calendar.MONTH)]} ${islamic.get(Calendar.YEAR)}ھ"
    }
    val desi = bikramiDate(now)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF174B35))
    ) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF236044), Color(0xFF0D2E22)))).padding(16.dp), horizontalAlignment = Alignment.End) {
            Text("آج کا دن", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(dayName, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            DateLine("عیسوی تاریخ", gregorian)
            DateLine("ہجری تاریخ", hijri)
            DateLine("بکرمی تاریخ", "${desi.day} ${desi.month} ${desi.year} بکرمی" + if (desi.estimated) " (تخمینی)" else "")
            Text("ہجری تاریخ تقویمی حساب کے مطابق ہے؛ سرکاری رؤیتِ ہلال سے ایک دن فرق ممکن ہے۔", color = Color(0xFFD6E5DA), fontSize = 10.sp, textAlign = TextAlign.End)
            if (desi.estimated) Text("بکرمی تاریخ کے لیے 2026–2027 کے بعد مقامی سنگراند جدول کی توثیق درکار ہے۔", color = Color(0xFFFFD98A), fontSize = 10.sp, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun DateLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
        Text(label, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ClubApp(applicationContext) }
    }
}

private fun loadRecords(context: Context, key: String): List<ClubRecord> {
    val raw = context.getSharedPreferences("club_records", Context.MODE_PRIVATE).getString(key, "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            ClubRecord(o.optString("id"), o.optString("title"), o.optString("detail"), o.optString("amount"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveRecords(context: Context, key: String, records: List<ClubRecord>) {
    val array = JSONArray()
    records.forEach { r -> array.put(JSONObject().put("id",r.id).put("title",r.title).put("detail",r.detail).put("amount",r.amount)) }
    context.getSharedPreferences("club_records", Context.MODE_PRIVATE).edit().putString(key,array.toString()).apply()
}

@Composable
fun ClubApp(context: Context) {
    var selected by remember { mutableStateOf<ClubSection?>(null) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Gold, background = Canvas)) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            if (selected == null) Dashboard(onOpen = { selected = it })
            else RecordScreen(context, selected!!, onBack = { selected = null })
        }
    }
}

@Composable
fun Dashboard(onOpen: (ClubSection) -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF8FAF7), Color(0xFFE6ECE7))))) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF245D40), Color(0xFF0D2E22)))).padding(horizontal=18.dp, vertical=18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.club_logo), contentDescription = "مسلم پریس کلب کا لوگو", modifier = Modifier.size(104.dp))
            Spacer(Modifier.height(7.dp))
            Text("مسلم پریس کلب", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("ماہڑہ خاص", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("الیکٹرانک و ڈیجیٹل میڈیا • انتظامی نظام", color = Color.White.copy(alpha=.9f), fontSize = 12.sp)
        }
        DatePanel()
        Text("مرکزی ڈیش بورڈ", modifier = Modifier.fillMaxWidth().padding(horizontal=18.dp), color=Ink, fontSize=22.sp, fontWeight=FontWeight.ExtraBold, textAlign=TextAlign.End)
        Text("ادارے کے تمام شعبوں اور ریکارڈ تک رسائی", modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp, vertical=3.dp), color=Color(0xFF65766B), textAlign=TextAlign.End, fontSize=12.sp)
        LazyColumn(contentPadding=PaddingValues(14.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
            items(sections.chunked(2)) { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    pair.forEach { section -> SectionCard(section, Modifier.weight(1f)) { onOpen(section) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun SectionCard(section: ClubSection, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.fillMaxWidth().height(116.dp).clickable { onClick() }, shape=RoundedCornerShape(16.dp),
        colors=CardDefaults.cardColors(containerColor=Color.White), elevation=CardDefaults.cardElevation(defaultElevation=9.dp, pressedElevation=3.dp), border=androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E8E2))) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement=Arrangement.SpaceBetween, horizontalAlignment=Alignment.End) {
            Text(section.icon, fontSize=25.sp)
            Column(horizontalAlignment=Alignment.End) {
                Text(section.title, color=Ink, fontWeight=FontWeight.Bold, fontSize=15.sp)
                Text(section.subtitle, color=Color.Gray, fontSize=10.sp)
            }
        }
    }
}

@Composable
fun RecordScreen(context: Context, section: ClubSection, onBack: () -> Unit) {
    val records = remember(section.id) { mutableStateListOf<ClubRecord>().also { it.addAll(loadRecords(context, section.id)) } }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var third by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().background(Navy).padding(14.dp), verticalAlignment=Alignment.CenterVertically) {
            Text("واپس", color=Color.White, modifier=Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.End) {
                Text(section.title, color=Color.White, fontSize=20.sp, fontWeight=FontWeight.Bold)
                Text(section.subtitle, color=Gold, fontSize=11.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal=16.dp)) {
            Card(Modifier.fillMaxWidth().padding(top=12.dp), colors=CardDefaults.cardColors(containerColor=Color.White), shape=RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment=Alignment.End) {
                    Text("نیا ریکارڈ درج کریں", color=Ink, fontWeight=FontWeight.Bold, fontSize=17.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(first,{first=it},label={Text(section.fields[0])},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    OutlinedTextField(second,{second=it},label={Text(section.fields[1])},modifier=Modifier.fillMaxWidth(),minLines=2)
                    OutlinedTextField(third,{third=it},label={Text(section.fields[2])},modifier=Modifier.fillMaxWidth(),singleLine=true,
                        keyboardOptions=KeyboardOptions(keyboardType=if(section.id in listOf("finance","receipts","ads")) KeyboardType.Decimal else KeyboardType.Text))
                    Spacer(Modifier.height(10.dp))
                    Button(onClick={
                        if(first.isBlank()) message="براہِ کرم پہلی ضروری تفصیل درج کریں۔"
                        else {
                            val item=ClubRecord(System.currentTimeMillis().toString(),first.trim(),second.trim(),third.trim())
                            records.add(0,item); saveRecords(context,section.id,records.toList())
                            first=""; second=""; third=""; message="ریکارڈ محفوظ ہو گیا۔"
                        }
                    },modifier=Modifier.fillMaxWidth()) { Text("ریکارڈ محفوظ کریں") }
                    if(message.isNotBlank()) Text(message,color=Navy,fontSize=12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("ریکارڈ تلاش کریں")})
            Text("محفوظ ریکارڈ: ${records.size}",modifier=Modifier.fillMaxWidth().padding(vertical=8.dp),textAlign=TextAlign.End,color=Ink,fontWeight=FontWeight.Bold)
            LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                items(records.filter { it.title.contains(query,true) || it.detail.contains(query,true) }) { record ->
                    Card(colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End) {
                            Text(record.title,color=Ink,fontWeight=FontWeight.Bold,fontSize=16.sp)
                            if(record.detail.isNotBlank()) Text(record.detail,color=Color.DarkGray,fontSize=13.sp,textAlign=TextAlign.End)
                            if(record.amount.isNotBlank()) Text(record.amount,color=Navy,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                            TextButton(onClick={records.remove(record);saveRecords(context,section.id,records.toList())}) { Text("ریکارڈ حذف کریں",color=Color(0xFFB3261E)) }
                        }
                    }
                }
            }
        }
    }
}
