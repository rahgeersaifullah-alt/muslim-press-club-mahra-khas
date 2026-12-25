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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
data class MemberProfile(val id: String, val fields: List<String>)

private val sections = listOf(
    ClubSection("members","ممبران","ارکان اور ممبرشپ","👥", listOf("ممبر کا نام","ممبرشپ نمبر / رابطہ","عہدہ، حیثیت یا نوٹ")),
    ClubSection("elections","الیکشن و ووٹنگ","امیدوار، انتخابی نشان اور نتائج","🗳️", listOf("انتخابی سال","عہدہ / شعبہ","امیدوار اور نشان")),
    ClubSection("history_finance","عہدوں کی تاریخ و فیس","مدت وار عہدے، ماہانہ چندہ اور بقایاجات","📚", listOf("ممبرشپ نمبر","عہدہ یا ماہانہ فیس","مدت / مہینہ اور رقم")),
    ClubSection("performance","اجلاس و کارکردگی","ذمہ داریاں، تجاویز اور منظور شدہ پوائنٹس","🏆", listOf("ممبرشپ نمبر","کام یا خبر کی نوعیت","تاریخ اور کارکردگی")),
    ClubSection("social_publishing","میری خبریں اور سوشل میڈیا","اپنے اکاؤنٹس، خبر کے مسودے اور ڈیجیٹل کارکردگی","📲", listOf("ممبرشپ نمبر","خبر کا عنوان اور متن","اپنے سوشل اکاؤنٹس")),
    ClubSection("attendance","اجلاس حاضری","حاضری، غیر حاضری اور تاخیر کے منٹس","🕒", listOf("اجلاس کا عنوان","ممبرشپ نمبر","مقررہ اور آمد کا وقت")),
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
    ClubSection("settings","ترتیبات","ایپ اور انتظامی نوٹس","⚙️", listOf("عنوان","تفصیل","حوالہ")),
    ClubSection("admin_access","ایڈمن اجازت نامے","سپر ایڈمن کے جاری کردہ اختیارات","🔐", listOf("ایڈمن کا نام","ممبرشپ نمبر","اجازت اور مدت")),
    ClubSection("backup_restore","بیک اَپ اور بحالی","ریکارڈ محفوظ کریں یا واپس لائیں","💾", listOf("مکمل بیک اَپ","محفوظ بحالی","ڈیٹا تحفظ")),
    ClubSection("public_opinion","عوامی رائے اور ریفرنڈم","عوامی ووٹنگ، تحفظات اور تجاویز","🗳️", listOf("عوامی سوال","ووٹ اور نتائج","تحفظات اور تجاویز")),
    ClubSection("governance","دستور، حلف نامہ اور انتظامی رہنما","قواعد، الیکشن، عہدوں کے اختیارات اور حلف","📜", listOf("موضوع","تفصیل","منظوری / ترمیم")),
    ClubSection("usage_audit","ایپ وزٹ اور استعمال کا ریکارڈ","رضامندی کے ساتھ مقامی وزٹ اور سیشن لاگ","📈", listOf("وزٹ","وقت اور دورانیہ","ڈیوائس اور ایپ ورژن"))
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
    val gregorian = SimpleDateFormat("dd MMM yyyy", Locale("ur", "PK")).format(Date(now.timeInMillis))
    val hijri = remember {
        val islamic = IslamicCalendar(ULocale("ar@calendar=islamic-umalqura"))
        islamic.setTimeInMillis(now.timeInMillis)
        val names = listOf("محرم", "صفر", "ربیع الاول", "ربیع الثانی", "جمادی الاول", "جمادی الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذوالقعدہ", "ذوالحجہ")
        "${islamic.get(Calendar.DAY_OF_MONTH)} ${names[islamic.get(Calendar.MONTH)]} ${islamic.get(Calendar.YEAR)}ھ"
    }
    val desi = bikramiDate(now)
    val bikrami = "${desi.day} ${desi.month} ${desi.year}"
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF174B35))
    ) {
        Row(
            Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF236044), Color(0xFF0D2E22)))).padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("بکرمی: $bikrami", color = Color.White, fontSize = 9.sp, maxLines = 1)
            Text("ہجری: $hijri", color = Color.White, fontSize = 9.sp, maxLines = 1)
            Text("عیسوی: $gregorian", color = Color.White, fontSize = 9.sp, maxLines = 1)
            Text(dayName, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppEntryGate(this@MainActivity) }
    }
    override fun onResume() { super.onResume(); UsageAudit.startSession(this) }
    override fun onPause() { UsageAudit.endSession(this); super.onPause() }
}

@Composable
private fun AppEntryGate(context: Context) {
    var mode by remember { mutableStateOf("entry") }
    var language by remember { mutableStateOf(loadAppLanguage(context)) }
    val setLanguage: (AppLanguage) -> Unit = { next ->
        language = next
        saveAppLanguage(context, next)
    }
    MaterialTheme(typography = appTypography(language)) {
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalSetAppLanguage provides setLanguage
    ) {
    when (mode) {
        "public" -> PublicOpinionScreen(context, onBack = { mode = "entry" }, canManage = false)
        "admin" -> LocalAuthGate(context) { ClubApp(context) }
        else -> {
            val lang = LocalAppLanguage.current
            Column(
                Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF8FAF7), Color(0xFFE6ECE7)))).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AppLanguageSwitch() }
                Image(painterResource(R.drawable.club_logo), contentDescription = "Muslim Press Club", modifier = Modifier.size(112.dp))
                Spacer(Modifier.height(12.dp))
                Text(appText(lang, "مسلم پریس کلب", "Muslim Press Club"), color = Navy, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(appText(lang, "ماہڑہ خاص", "Maahra Khas"), color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(26.dp))
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(lang, "عوامی رسائی", "Public Access"), color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(appText(lang, "ریفرنڈم، عوامی رائے، تجاویز اور تحفظات کے لیے", "Referendum, public opinion, suggestions and concerns"), color = Color.Gray, fontSize = 12.sp)
                        Button(onClick = { mode = "public" }, Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Text(appText(lang, "عوامی رائے اور ریفرنڈم کھولیں", "Open Public Opinion & Referendum"))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(lang, "انتظامی رسائی", "Administration"), color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(appText(lang, "سپر ایڈمن PIN کے ذریعے انتظامی ڈیش بورڈ", "Administration dashboard with Super Admin PIN"), color = Color.Gray, fontSize = 12.sp)
                        OutlinedButton(onClick = { mode = "admin" }, Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Text(appText(lang, "انتظامی نظام میں لاگ اِن", "Enter Administration"))
                        }
                    }
                }
                Text(
                    "عوامی ریفرنڈم کے ووٹ اس وقت صرف اسی موبائل میں محفوظ ہوتے ہیں؛ مختلف موبائلوں کے مشترکہ نتائج کے لیے مرکزی آن لائن سرور ابھی درکار ہے۔",
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    color = Color(0xFF76571B), fontSize = 11.sp, textAlign = TextAlign.Center
                )
            }
        }
    }
    }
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

private fun saveRecords(context: Context, key: String, records: List<ClubRecord>): Boolean = try {
    val prefs = context.applicationContext.getSharedPreferences("club_records", Context.MODE_PRIVATE)
    // Validate the existing value before replacing it, so malformed legacy data is never silently erased.
    JSONArray(prefs.getString(key, "[]") ?: "[]")
    val array = JSONArray()
    records.forEach { r -> array.put(JSONObject().put("id",r.id).put("title",r.title).put("detail",r.detail).put("amount",r.amount)) }
    prefs.edit().putString(key,array.toString()).commit()
} catch (_: Exception) { false }

@Composable
fun ClubApp(context: Context) {
    var selected by remember { mutableStateOf<ClubSection?>(null) }
    DisposableEffect(selected?.id) {
        val opened = selected
        val startedAt = System.currentTimeMillis()
        onDispose {
            if (opened != null) UsageAudit.logSectionExit(context, opened.id, opened.title, (System.currentTimeMillis() - startedAt).coerceAtLeast(0L) / 1000L)
        }
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Gold, background = Canvas), typography = appTypography(LocalAppLanguage.current)) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            if (selected == null) Dashboard(context, onOpen = { selected = it })
            else if (selected!!.id == "members") MemberDirectoryScreen(context, onBack = { selected = null })
            else if (selected!!.id == "elections") ElectionScreen(context, onBack = { selected = null })
            else if (selected!!.id == "history_finance") ClubHistoryFinanceScreen(context, onBack = { selected = null })
            else if (selected!!.id == "performance") ClubPerformanceScreen(context, onBack = { selected = null })
            else if (selected!!.id == "social_publishing") SocialPublishingScreen(context, onBack = { selected = null })
            else if (selected!!.id == "attendance") ClubAttendanceScreen(context, onBack = { selected = null })
            else if (selected!!.id == "finance") FinanceLedgerScreen(context, onBack = { selected = null })
            else if (selected!!.id == "receipts") ReceiptBookScreen(context, onBack = { selected = null })
            else if (selected!!.id == "ads") AdvertisingScreen(context, onBack = { selected = null })
            else if (selected!!.id == "reports") ClubReportsScreen(context, onBack = { selected = null })
            else if (selected!!.id == "admin_access") AdminAccessScreen(context, onBack = { selected = null })
            else if (selected!!.id == "backup_restore") BackupRestoreScreen(context, onBack = { selected = null })
            else if (selected!!.id == "public_opinion") PublicOpinionScreen(context, onBack = { selected = null }, canManage = true)
            else if (selected!!.id == "governance") GovernanceScreen(context, onBack = { selected = null })
            else if (selected!!.id == "usage_audit") UsageAuditScreen(context, onBack = { selected = null })
            else RecordScreen(context, selected!!, onBack = { selected = null })
        }
    }
}

@Composable
fun Dashboard(context: Context, onOpen: (ClubSection) -> Unit) {
    val lang = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }
    var showConsent by remember { mutableStateOf(!context.getSharedPreferences("mpc_usage_audit_v1", Context.MODE_PRIVATE).contains("analytics_consent")) }
    val visibleSections = sections.filter { section ->
        section.title.contains(query, true) || section.subtitle.contains(query, true) ||
            localizedSectionTitle(AppLanguage.ENGLISH, section.id, section.title).contains(query, true)
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFF8FAF7), Color(0xFFE6ECE7))))) {
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF245D40), Color(0xFF0D2E22)))).padding(horizontal=12.dp, vertical=9.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            AppLanguageSwitch()
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.End) {
                Text(appText(lang, "مسلم پریس کلب", "Muslim Press Club"), color=Color.White, fontSize=20.sp, fontWeight=FontWeight.ExtraBold)
                Text(appText(lang, "ماہڑہ خاص", "Maahra Khas"), color=Gold, fontSize=13.sp, fontWeight=FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            Image(painterResource(R.drawable.club_logo), contentDescription="Club logo", modifier=Modifier.size(42.dp))
        }
        DatePanel()
        OutlinedTextField(
            value=query,
            onValueChange={ query=it },
            modifier=Modifier.fillMaxWidth().padding(horizontal=12.dp, vertical=4.dp),
            singleLine=true,
            placeholder={ Text(appText(lang, "شعبہ، ریکارڈ یا سہولت تلاش کریں", "Search modules, records or tools")) },
            leadingIcon={ Text("⌕", fontSize=22.sp) }
        )
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp, vertical=3.dp), verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={query=""}, contentPadding=PaddingValues(horizontal=8.dp, vertical=2.dp)) {
                Text(appText(lang, "سب دیکھیں", "All modules"), fontSize=12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(appText(lang, "مرکزی ڈیش بورڈ", "Home dashboard"), color=Ink, fontSize=18.sp, fontWeight=FontWeight.Bold)
        }
        LazyColumn(Modifier.weight(1f), contentPadding=PaddingValues(horizontal=10.dp, vertical=6.dp), verticalArrangement=Arrangement.spacedBy(7.dp)) {
            item { InAppUpdateCard() }
            item {
                OutlinedButton(
                    onClick = { UsageAudit.append(context, "share_started", "ایپ شیئر کرنے کی کوشش"); val intent = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "مسلم پریس کلب ماہڑہ خاص ایپ"); context.startActivity(android.content.Intent.createChooser(intent, "ایپ شیئر کریں")) },
                    modifier=Modifier.fillMaxWidth().height(38.dp),
                    contentPadding=PaddingValues(horizontal=10.dp, vertical=2.dp)
                ) { Text(appText(lang, "ایپ شیئر کریں", "Share app"), fontSize=12.sp) }
            }
            items(visibleSections.chunked(2)) { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    pair.forEach { section ->
                        SectionCard(
                            section,
                            title=localizedSectionTitle(lang, section.id, section.title),
                            subtitle=localizedSectionSubtitle(lang, section.id, section.subtitle),
                            modifier=Modifier.weight(1f)
                        ) { UsageAudit.logSectionVisit(context, section.id, section.title); onOpen(section) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (visibleSections.isEmpty()) item {
                Text(appText(lang, "کوئی متعلقہ شعبہ نہیں ملا۔", "No matching module found."), modifier=Modifier.fillMaxWidth().padding(24.dp), textAlign=TextAlign.Center, color=Color.Gray)
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal=4.dp, vertical=3.dp), horizontalArrangement=Arrangement.SpaceEvenly, verticalAlignment=Alignment.CenterVertically) {
            listOf("members", "elections", "finance", "settings").forEach { id ->
                val section = sections.first { it.id == id }
                TextButton(onClick={ UsageAudit.logSectionVisit(context, section.id, section.title); onOpen(section) }, contentPadding=PaddingValues(horizontal=5.dp, vertical=2.dp)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Text(section.icon, fontSize=16.sp)
                        Text(localizedSectionTitle(lang, section.id, section.title), fontSize=9.sp, maxLines=1)
                    }
                }
            }
        }
    }
    if (showConsent) AlertDialog(onDismissRequest = { showConsent = false }, title = { Text("استعمال کے ریکارڈ کی اجازت؟", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) }, text = { Text("اگر آپ اجازت دیں تو ایپ اس موبائل میں ایپ کھلنے، منتخب شعبے کے وزٹ اور دورانیے کا مقامی ریکارڈ رکھے گی۔ یہ معلومات کسی سرور پر نہیں بھیجی جائیں گی۔ آپ بعد میں استعمال ریکارڈ والے بٹن سے اجازت بند کر سکتے ہیں۔", textAlign = TextAlign.End) }, confirmButton = { TextButton(onClick = { UsageAudit.setConsent(context, true); UsageAudit.startSession(context); showConsent = false }) { Text("اجازت دیں") } }, dismissButton = { TextButton(onClick = { UsageAudit.setConsent(context, false); showConsent = false }) { Text("ابھی نہیں") } })
}

@Composable
fun SectionCard(section: ClubSection, title: String = section.title, subtitle: String = section.subtitle, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.fillMaxWidth().height(88.dp).clickable { onClick() }, shape=RoundedCornerShape(13.dp),
        colors=CardDefaults.cardColors(containerColor=Color.White), elevation=CardDefaults.cardElevation(defaultElevation=9.dp, pressedElevation=3.dp), border=androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E8E2))) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement=Arrangement.SpaceBetween, horizontalAlignment=Alignment.End) {
            Text(section.icon, fontSize=25.sp)
            Column(horizontalAlignment=Alignment.End) {
                Text(title, color=Ink, fontWeight=FontWeight.Bold, fontSize=15.sp)
                Text(subtitle, color=Color.Gray, fontSize=10.sp)
            }
        }
    }
}


private val memberFieldLabels = listOf(
    "پورا نام", "ممبرشپ نمبر", "عہدہ / شعبہ", "رابطہ نمبر",
    "رپورٹ کا مہینہ اور سال", "اس ماہ واجب الادا چندہ / فیس (روپے)", "اس ماہ جمع شدہ چندہ / فیس (روپے)", "فیس کی رسید نمبر / تاریخ",
    "اجلاسوں کی تعداد، حاضری اور غیر حاضری", "ہر اجلاس کا مقررہ وقت، آمد کا وقت اور تاخیر کے منٹ",
    "دی گئی ذمہ داریاں، مکمل اور زیرِ التوا کام",
    "اس ماہ لکھی گئی خبروں کے عنوانات، تاریخ اور لنکس",
    "خبر کا ذریعہ، تصدیق (مستند / غیر مستند / زیرِ تصدیق)، اپنی یا نقل شدہ",
    "خبر کی اشاعت، حذف ہونے یا پیج پر موجود رہنے کی کیفیت",
    "خبر کی فالو اَپ: ابتدائی واقعہ، بعد کی پیش رفت، کارروائی / مقدمہ اور آخری نتیجہ",
    "کارکردگی نوٹس، شکایات، وضاحت اور انتظامی فیصلہ"
)

private fun loadMemberProfiles(context: Context): List<MemberProfile> {
    val raw = context.getSharedPreferences("club_members_v2", Context.MODE_PRIVATE).getString("profiles", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val fields = item.getJSONArray("fields")
            MemberProfile(item.optString("id"), (0 until fields.length()).map { fields.optString(it) })
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveMemberProfiles(context: Context, profiles: List<MemberProfile>): Boolean {
    return try {
        val array = JSONArray()
        profiles.forEach { profile ->
            val fields = JSONArray()
            profile.fields.forEach { fields.put(it) }
            array.put(JSONObject().put("id", profile.id).put("fields", fields))
        }
        // commit() writes synchronously and reports disk-write failures. Do not
        // show a success message or clear the form until this returns true.
        context.applicationContext
            .getSharedPreferences("club_members_v2", Context.MODE_PRIVATE)
            .edit()
            .putString("profiles", array.toString())
            .commit()
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun MemberDirectoryScreen(context: Context, onBack: () -> Unit) {
    val profiles = remember { mutableStateListOf<MemberProfile>().also { it.addAll(loadMemberProfiles(context)) } }
    val values = remember { mutableStateListOf<String>().also { list -> repeat(memberFieldLabels.size) { list.add("") } } }
    var search by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var qrProfile by remember { mutableStateOf<MemberProfile?>(null) }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().background(Navy).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("واپس", color=Color.White, modifier=Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.End) {
                Text("ممبران اور صحافی پروفائل", color=Color.White, fontSize=19.sp, fontWeight=FontWeight.Bold)
                Text("مکمل ماہانہ کارکردگی ریکارڈ", color=Gold, fontSize=11.sp)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment=Alignment.End) {
            Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(18.dp), elevation=CardDefaults.cardElevation(6.dp), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment=Alignment.End) {
                    Text("نیا / ماہانہ ممبر پروفائل", color=Ink, fontSize=18.sp, fontWeight=FontWeight.ExtraBold)
                    Text("ہر ماہ کی رپورٹ الگ محفوظ کریں؛ سابقہ مہینوں کا ریکارڈ برقرار رہے گا۔", color=Color.Gray, fontSize=11.sp, textAlign=TextAlign.End)
                    Spacer(Modifier.height(8.dp))
                    memberFieldLabels.forEachIndexed { index, label ->
                        OutlinedTextField(value=values[index], onValueChange={ values[index]=it }, label={Text(label)}, modifier=Modifier.fillMaxWidth().padding(vertical=3.dp), minLines=if(index in 8..15) 2 else 1, singleLine=index !in 8..15)
                    }
                    Button(onClick={
                        if(values[0].isBlank() || values[1].isBlank() || values[4].isBlank()) status="نام، ممبرشپ نمبر اور رپورٹ کا مہینہ درج کریں۔"
                        else {
                            val newProfile = MemberProfile(System.currentTimeMillis().toString(), values.toList())
                            val updatedProfiles = listOf(newProfile) + profiles.toList()
                            if (saveMemberProfiles(context, updatedProfiles)) {
                                profiles.add(0, newProfile)
                                repeat(values.size) { values[it]="" }
                                qrProfile = newProfile
                                status="ممبر کی ماہانہ پروفائل محفوظ ہوگئی؛ ذاتی QR کوڈ تیار ہے۔"
                            } else {
                                status="ریکارڈ فون میں محفوظ نہیں ہوسکا۔ جگہ خالی کرکے دوبارہ کوشش کریں؛ درج شدہ معلومات فارم میں برقرار ہیں۔"
                            }
                        }
                    }, modifier=Modifier.fillMaxWidth()) { Text("ممبر کی ماہانہ رپورٹ محفوظ کریں") }
                    if(status.isNotBlank()) Text(status, color=Navy, fontSize=12.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("محفوظ ممبران کی رپورٹس: " + profiles.size, color=Ink, fontWeight=FontWeight.Bold, fontSize=17.sp)
            OutlinedTextField(search, {search=it}, modifier=Modifier.fillMaxWidth(), label={Text("نام، نمبر یا مہینہ تلاش کریں")}, singleLine=true)
            profiles.filter { p -> p.fields.take(5).any { it.contains(search, true) } }.forEach { profile ->
                val name=profile.fields.getOrNull(0).orEmpty()
                val number=profile.fields.getOrNull(1).orEmpty()
                val month=profile.fields.getOrNull(4).orEmpty()
                Card(Modifier.fillMaxWidth().padding(top=8.dp).clickable { expandedId=if(expandedId==profile.id) "" else profile.id }, shape=RoundedCornerShape(14.dp), colors=CardDefaults.cardColors(containerColor=Color.White), elevation=CardDefaults.cardElevation(3.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment=Alignment.End) {
                        Text(name, color=Ink, fontWeight=FontWeight.Bold, fontSize=16.sp)
                        Text("ممبرشپ: " + number + " • رپورٹ: " + month, color=Color.Gray, fontSize=11.sp)
                        Text(if(expandedId==profile.id) "تفصیلات بند کریں" else "مکمل پروفائل دیکھیں", color=Navy, fontSize=12.sp, fontWeight=FontWeight.Bold)
                        if(expandedId==profile.id) {
                            Divider()
                            profile.fields.forEachIndexed { i, value ->
                                if(value.isNotBlank()) {
                                    Text(memberFieldLabels[i], color=Color(0xFF8A6A22), fontWeight=FontWeight.Bold, fontSize=11.sp, modifier=Modifier.fillMaxWidth().padding(top=7.dp), textAlign=TextAlign.End)
                                    Text(value, color=Ink, fontSize=13.sp, modifier=Modifier.fillMaxWidth(), textAlign=TextAlign.End)
                                }
                            }
                            Button(onClick={qrProfile=profile},modifier=Modifier.fillMaxWidth()){Text("اس ممبر کا QR کوڈ دکھائیں")}
                            TextButton(onClick={
                                val updatedProfiles = profiles.filterNot { it.id == profile.id }
                                if (saveMemberProfiles(context, updatedProfiles)) {
                                    profiles.remove(profile)
                                    expandedId=""
                                    status="پروفائل حذف ہوگئی۔"
                                } else {
                                    status="حذف کرنے کی تبدیلی محفوظ نہیں ہوسکی؛ ریکارڈ برقرار ہے۔"
                                }
                            }) { Text("یہ ماہانہ رپورٹ حذف کریں", color=Color(0xFFB3261E)) }
                        }
                    }
                }
            }
        }
    }
    qrProfile?.let { profile -> MemberQrDialog(context, profile.fields.getOrNull(0).orEmpty(),profile.fields.getOrNull(1).orEmpty(),profile.id){qrProfile=null} }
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
                            val updated = listOf(item) + records.toList()
                            if (saveRecords(context,section.id,updated)) {
                                records.add(0,item)
                                first=""; second=""; third=""; message="ریکارڈ محفوظ ہو گیا۔"
                            } else {
                                message="ریکارڈ محفوظ نہیں ہوسکا؛ پرانا ڈیٹا برقرار ہے، دوبارہ کوشش کریں۔"
                            }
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
                            TextButton(onClick={
                                val updated = records.filterNot { it.id == record.id }
                                if (saveRecords(context,section.id,updated)) {
                                    records.remove(record); message="ریکارڈ حذف ہوگیا۔"
                                } else {
                                    message="حذف محفوظ نہیں ہوسکا؛ پرانا ریکارڈ برقرار ہے۔"
                                }
                            }) { Text("ریکارڈ حذف کریں",color=Color(0xFFB3261E)) }
                        }
                    }
                }
            }
        }
    }
}
