package pk.maahra.muslimpressclub

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class PublicPoll(
    val id: String,
    val question: String,
    val options: List<String>,
    val counts: List<Int>,
    val open: Boolean,
    val scope: String,
    val createdAt: Long
)

private data class PublicFeedback(val id: String, val category: String, val message: String, val createdAt: Long)

private object PublicOpinionStore {
    private const val PREFS = "mpc_public_opinion_v1"
    fun loadPolls(context: Context): List<PublicPoll> = try {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("polls", "[]") ?: "[]"
        val a = JSONArray(raw)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val opts = o.getJSONArray("options")
            val counts = o.getJSONArray("counts")
            PublicPoll(o.getString("id"), o.getString("question"),
                (0 until opts.length()).map { opts.getString(it) },
                (0 until counts.length()).map { counts.getInt(it) },
                o.optBoolean("open", true), o.optString("scope", "ماہڑہ خاص"), o.optLong("createdAt"))
        }
    } catch (_: Exception) { emptyList() }

    fun savePolls(context: Context, polls: List<PublicPoll>) {
        val a = JSONArray()
        polls.forEach { p ->
            val opts = JSONArray(); p.options.forEach { opts.put(it) }
            val counts = JSONArray(); p.counts.forEach { counts.put(it) }
            a.put(JSONObject().put("id", p.id).put("question", p.question).put("options", opts)
                .put("counts", counts).put("open", p.open).put("scope", p.scope).put("createdAt", p.createdAt))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("polls", a.toString()).apply()
    }

    fun voted(context: Context, id: String) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet("voted", emptySet()).orEmpty().contains(id)
    fun markVoted(context: Context, id: String) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = p.getStringSet("voted", emptySet()).orEmpty().toMutableSet()
        next.add(id); p.edit().putStringSet("voted", next).apply()
    }
    fun saveFeedback(context: Context, item: PublicFeedback) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val a = try { JSONArray(p.getString("feedback", "[]")) } catch (_: Exception) { JSONArray() }
        a.put(JSONObject().put("id", item.id).put("category", item.category).put("message", item.message).put("createdAt", item.createdAt))
        p.edit().putString("feedback", a.toString()).apply()
    }

    fun loadFeedback(context: Context): List<PublicFeedback> = try {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("feedback", "[]") ?: "[]"
        val a = JSONArray(raw)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            PublicFeedback(o.optString("id"), o.optString("category"), o.optString("message"), o.optLong("createdAt"))
        }.sortedByDescending { it.createdAt }
    } catch (_: Exception) { emptyList() }
}

@Composable
fun PublicOpinionScreen(context: Context, onBack: () -> Unit, canManage: Boolean = false) {
    var polls by remember { mutableStateOf(PublicOpinionStore.loadPolls(context)) }
    val feedbackItems = remember(canManage) { if (canManage) PublicOpinionStore.loadFeedback(context) else emptyList() }
    var question by remember { mutableStateOf("") }
    var optionsText by remember { mutableStateOf("مکمل مطمئن ہوں\nکسی حد تک مطمئن ہوں\nغیر مطمئن ہوں\nمجھے تحفظات ہیں\nمیری رائے مختلف ہے") }
    var scope by remember { mutableStateOf("ماہڑہ خاص") }
    var selectedVotes by remember { mutableStateOf(emptyMap<String, Int>()) }
    var feedbackCategory by remember { mutableStateOf("تجویز") }
    var feedback by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val green = Color(0xFF123D2B)
    val gold = Color(0xFFD8B45A)

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(green).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(6.dp), fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(appText(LocalAppLanguage.current, "عوامی رائے اور ریفرنڈم", "Public Opinion & Referendum"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(appText(LocalAppLanguage.current, "عوامی ووٹنگ • تحفظات • تجاویز", "Public voting • Concerns • Suggestions"), color = gold, fontSize = 10.sp)
            }
            Spacer(Modifier.width(5.dp))
            AppLanguageSwitch()
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (canManage) item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("نیا عوامی سوال / ریفرنڈم", color = green, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("سوال", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 12.sp)
                        OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), placeholder = { Text("مثلاً: کیا آپ موجودہ انتظامی کارکردگی سے مطمئن ہیں؟") }, singleLine = false)
                        Spacer(Modifier.height(6.dp))
                        Text("ووٹ کے اختیارات — ہر سطر ایک انتخاب", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 12.sp)
                        OutlinedTextField(optionsText, { optionsText = it }, Modifier.fillMaxWidth(), minLines = 4)
                        Text("دائرۂ کار", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf("ماہڑہ خاص", "ضلع مظفرگڑھ", "پاکستان").forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = scope == item, onClick = { scope = item })
                                    Text(item, fontSize = 11.sp)
                                }
                            }
                        }
                        Button(onClick = {
                            val opts = optionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                            if (question.isBlank() || opts.size < 2) message = "سوال اور کم از کم دو الگ انتخاب درج کریں۔"
                            else {
                                val p = PublicPoll(UUID.randomUUID().toString(), question.trim(), opts, opts.map { 0 }, true, scope, System.currentTimeMillis())
                                polls = listOf(p) + polls
                                PublicOpinionStore.savePolls(context, polls)
                                question = ""; message = "ریفرنڈم مقامی ڈیوائس پر محفوظ ہوگیا۔"
                            }
                        }, Modifier.fillMaxWidth()) { Text("ریفرنڈم بنائیں") }
                        Text("نوٹ: سوال/انتخاب شروع ہونے کے بعد تبدیل نہیں کیے جا سکتے؛ بند کرنے پر ووٹنگ رک جائے گی۔", color = Color(0xFF76571B), fontSize = 11.sp, textAlign = TextAlign.End)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(LocalAppLanguage.current, "عوامی تحفظات اور تجاویز", "Public concerns and suggestions"), color = green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf("تجویز", "تحفظ", "شکایت").forEach { c ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = feedbackCategory == c, onClick = { feedbackCategory = c })
                                    Text(c, fontSize = 12.sp)
                                }
                            }
                        }
                        OutlinedTextField(feedback, { feedback = it }, Modifier.fillMaxWidth(), placeholder = { Text("اپنی رائے یا مسئلہ تحریر کریں") }, minLines = 3)
                        OutlinedButton(onClick = {
                            if (feedback.isBlank()) message = "براہِ کرم اپنی رائے تحریر کریں۔"
                            else {
                                PublicOpinionStore.saveFeedback(context, PublicFeedback(UUID.randomUUID().toString(), feedbackCategory, feedback.trim(), System.currentTimeMillis()))
                                feedback = ""; message = "آپ کی رائے اس ڈیوائس میں محفوظ ہوگئی۔"
                            }
                        }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "رائے محفوظ کریں", "Submit feedback")) }
                        Text("یہ موجودہ نسخہ مقامی ریکارڈ رکھتا ہے؛ عوام تک آن لائن ترسیل کے لیے محفوظ سرور اور شناخت/رازداری کا نظام درکار ہوگا۔", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.End)
                    }
                }
            }
            if (canManage) item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("موصولہ عوامی تجاویز، تحفظات اور شکایات (${feedbackItems.size})", color = green, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (feedbackItems.isEmpty()) {
                            Text("ابھی کوئی رائے موصول نہیں ہوئی۔", color = Color.Gray, fontSize = 12.sp)
                        } else {
                            feedbackItems.forEach { item ->
                                Divider(Modifier.padding(vertical = 6.dp))
                                Text(item.category, color = gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(item.message, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 13.sp)
                                Text(
                                    SimpleDateFormat("dd MMM yyyy، hh:mm a", Locale("ur", "PK")).format(Date(item.createdAt)),
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Text("یہ فہرست اسی موبائل پر محفوظ موصولہ پیغامات دکھاتی ہے؛ دوسرے موبائلوں کے پیغامات کے لیے مرکزی سرور درکار ہے۔", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.End)
                    }
                }
            }
            item { Text(appText(LocalAppLanguage.current, "دستیاب ریفرنڈمز", "Available referendums"), modifier = Modifier.fillMaxWidth(), color = green, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End) }
            items(polls, key = { it.id }) { poll ->
                val voted = PublicOpinionStore.voted(context, poll.id)
                var localChoice by remember(poll.id) { mutableIntStateOf(-1) }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(poll.question, color = green, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.End)
                        Text("دائرۂ کار: ${poll.scope} • ${if (poll.open) "ووٹنگ جاری" else "ووٹنگ بند"}", color = Color.Gray, fontSize = 11.sp)
                        poll.options.forEachIndexed { index, option ->
                            Row(Modifier.fillMaxWidth().clickable { if (poll.open && !voted) localChoice = index }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = localChoice == index, onClick = { if (poll.open && !voted) localChoice = index }, enabled = poll.open && !voted)
                                Spacer(Modifier.weight(1f))
                                Text(option, textAlign = TextAlign.End, fontSize = 13.sp)
                            }
                        }
                        if (poll.open && !voted) Button(onClick = {
                            if (localChoice < 0) message = "ووٹ دینے کے لیے ایک انتخاب منتخب کریں۔"
                            else {
                                val updated = polls.map { p -> if (p.id == poll.id) p.copy(counts = p.counts.mapIndexed { i, n -> if (i == localChoice) n + 1 else n }) else p }
                                polls = updated; PublicOpinionStore.savePolls(context, polls); PublicOpinionStore.markVoted(context, poll.id); message = "ووٹ درج ہوگیا۔"
                            }
                        }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "ووٹ جمع کریں", "Submit vote")) }
                        else Text(if (voted) "اس ڈیوائس سے ووٹ پہلے درج ہوچکا ہے۔" else "ووٹنگ بند ہے۔", color = Color.Gray, fontSize = 11.sp)
                        Text(appText(LocalAppLanguage.current, "نتائج — اس ڈیوائس کے محفوظ ووٹ", "Results — votes saved on this device"), color = gold, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                        poll.options.forEachIndexed { i, option ->
                            val total = poll.counts.sum().coerceAtLeast(1)
                            val pct = poll.counts[i] * 100 / total
                            Text("$option: ${poll.counts[i]} ($pct%)", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 12.sp)
                            LinearProgressIndicator(progress = { poll.counts[i].toFloat() / total }, modifier = Modifier.fillMaxWidth())
                        }
                        if (poll.open && canManage) TextButton(onClick = {
                            polls = polls.map { if (it.id == poll.id) it.copy(open = false) else it }
                            PublicOpinionStore.savePolls(context, polls); message = "ووٹنگ بند کردی گئی۔"
                        }) { Text(appText(LocalAppLanguage.current, "ووٹنگ بند کریں", "Close voting")) }
                    }
                }
            }
            if (polls.isEmpty()) item { Text("ابھی کوئی ریفرنڈم موجود نہیں۔", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = Color.Gray) }
            if (message.isNotBlank()) item { Text(message, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = green, fontSize = 12.sp) }
        }
    }
}
