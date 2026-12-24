package pk.maahra.muslimpressclub

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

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
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Column(Modifier.fillMaxWidth().background(Navy).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.club_logo), contentDescription = "مسلم پریس کلب کا لوگو", modifier = Modifier.size(112.dp))
            Spacer(Modifier.height(8.dp))
            Text("مسلم پریس کلب", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("ماہڑہ خاص", color = Gold, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text("ڈیجیٹل انتظامی و صحافتی نظام", color = Color.White.copy(alpha=.85f), fontSize = 13.sp)
        }
        Text("مرکزی ڈیش بورڈ", modifier = Modifier.fillMaxWidth().padding(start=18.dp,end=18.dp,top=18.dp), color=Ink, fontSize=22.sp, fontWeight=FontWeight.Bold, textAlign=TextAlign.End)
        Text("شعبہ منتخب کریں اور ریکارڈ منظم کریں", modifier=Modifier.fillMaxWidth().padding(horizontal=18.dp), color=Color.Gray, textAlign=TextAlign.End, fontSize=12.sp)
        LazyColumn(contentPadding=PaddingValues(14.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            items(sections.chunked(2)) { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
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
        colors=CardDefaults.cardColors(containerColor=Color.White), elevation=CardDefaults.cardElevation(2.dp)) {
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
