package pk.maahra.muslimpressclub

import android.content.Context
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LedgerEntry(
    val id: String, val kind: String, val category: String, val party: String,
    val amount: Long, val date: String, val method: String, val reference: String,
    val note: String, val status: String
)

private object FinanceLedgerStorage {
    private const val PREFS = "mpc_module_finance_v1"
    private const val KEY = "ledger_entries"

    fun load(context: Context): List<LedgerEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                LedgerEntry(o.optString("id"), o.optString("kind"), o.optString("category"),
                    o.optString("party"), o.optLong("amount"), o.optString("date"),
                    o.optString("method"), o.optString("reference"), o.optString("note"),
                    o.optString("status", "ACTIVE"))
            }
        } catch (_: Exception) { emptyList() }
    }

    fun save(context: Context, entries: List<LedgerEntry>): Boolean {
        val array = JSONArray()
        entries.forEach { e ->
            array.put(JSONObject().put("id", e.id).put("kind", e.kind).put("category", e.category)
                .put("party", e.party).put("amount", e.amount).put("date", e.date)
                .put("method", e.method).put("reference", e.reference).put("note", e.note)
                .put("status", e.status))
        }
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).commit()
    }

    fun legacy(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences("club_records", Context.MODE_PRIVATE).getString("finance", "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getJSONObject(it) }
        } catch (_: Exception) { emptyList() }
    }
}

@Composable
fun FinanceLedgerScreen(context: Context, onBack: () -> Unit) {
    val entries = remember { mutableStateListOf<LedgerEntry>().also { it.addAll(FinanceLedgerStorage.load(context)) } }
    val legacy = remember { FinanceLedgerStorage.legacy(context) }
    var kind by remember { mutableStateOf("آمدن") }
    var category by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var method by remember { mutableStateOf("نقد") }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var showLegacy by remember { mutableStateOf(false) }
    var cancelTarget by remember { mutableStateOf<LedgerEntry?>(null) }
    var cancelReason by remember { mutableStateOf("") }

    val active = entries.filter { it.status == "ACTIVE" }
    val income = active.filter { it.kind == "آمدن" }.sumOf { it.amount }
    val expense = active.filter { it.kind == "خرچ" }.sumOf { it.amount }
    fun money(v: Long) = "Rs. " + String.format(Locale.US, "%,d", v)

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF173F2C)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("واپس", color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("مکمل مالیاتی کھاتہ", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("آمدن، اخراجات اور بیلنس", color = Color(0xFFD8B45A), fontSize = 12.sp)
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("مالی خلاصہ", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173F2C))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LedgerSummary("آمدن", money(income), Color(0xFF26734D))
                            LedgerSummary("اخراجات", money(expense), Color(0xFFB3261E))
                            LedgerSummary("بقایا", money(income - expense), Color(0xFF173F2C))
                        }
                        Text("صرف فعال اندراجات حساب میں شامل ہیں۔ منسوخ اندراجات محفوظ رہیں گے۔", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("نیا مالی اندراج", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF173F2C))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("آمدن", "خرچ").forEach { choice ->
                                FilterChip(selected = kind == choice, onClick = { kind = choice }, label = { Text(choice) }, modifier = Modifier.weight(1f))
                            }
                        }
                        OutlinedTextField(category, { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مد / زمرہ، مثلاً ممبر فیس، اشتہار، عطیہ") }, singleLine = true)
                        OutlinedTextField(party, { party = it }, modifier = Modifier.fillMaxWidth(), label = { Text("رقم دینے یا وصول کرنے والے کا نام") }, singleLine = true)
                        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), label = { Text("رقم (روپے)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        OutlinedTextField(date, { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("تاریخ (YYYY-MM-DD)") }, singleLine = true)
                        OutlinedTextField(method, { method = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ادائیگی کا طریقہ: نقد / بینک / آن لائن") }, singleLine = true)
                        OutlinedTextField(reference, { reference = it }, modifier = Modifier.fillMaxWidth(), label = { Text("رسید / بینک ٹرانزیکشن / حوالہ نمبر") }, singleLine = true)
                        OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("تفصیل، سابقہ بقایا یا اضافی نوٹ") }, minLines = 2)
                        Button(onClick = {
                            val parsed = amount.toLongOrNull()
                            if (category.isBlank() || party.isBlank() || parsed == null || parsed <= 0L || date.isBlank()) {
                                message = "مد، نام، درست رقم اور تاریخ درج کریں۔"
                            } else {
                                val entry = LedgerEntry(System.currentTimeMillis().toString(), kind, category.trim(), party.trim(), parsed, date.trim(), method.trim(), reference.trim(), note.trim(), "ACTIVE")
                                entries.add(0, entry)
                                if (FinanceLedgerStorage.save(context, entries.toList())) {
                                    message = "مالی اندراج محفوظ ہوگیا۔"
                                    category = ""; party = ""; amount = ""; reference = ""; note = ""
                                } else {
                                    entries.remove(entry)
                                    message = "محفوظ کرنے میں مسئلہ آیا؛ دوبارہ کوشش کریں۔"
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("مالی اندراج محفوظ کریں") }
                        if (message.isNotBlank()) Text(message, color = Color(0xFF173F2C), fontSize = 12.sp)
                    }
                }
            }
            item { Text("نئے مالی اندراجات (" + entries.size + ")", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = Color(0xFF173F2C), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            items(entries, key = { it.id }) { e ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(money(e.amount), color = if (e.kind == "آمدن") Color(0xFF26734D) else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                            Text(if (e.status == "ACTIVE") e.kind else "منسوخ", color = Color.DarkGray, fontWeight = FontWeight.Bold)
                        }
                        Text(e.category + " • " + e.party, color = Color(0xFF173F2C), fontWeight = FontWeight.Bold)
                        Text("تاریخ: " + e.date + " | طریقہ: " + e.method, fontSize = 12.sp, color = Color.DarkGray)
                        if (e.reference.isNotBlank()) Text("حوالہ: " + e.reference, fontSize = 12.sp)
                        if (e.note.isNotBlank()) Text(e.note, fontSize = 12.sp, textAlign = TextAlign.End)
                        if (e.status == "ACTIVE") TextButton(onClick = { cancelTarget = e; cancelReason = "" }) { Text("اندراج منسوخ کریں", color = Color(0xFFB3261E)) }
                        else Text("منسوخی کی وجہ: " + e.note, fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
            if (legacy.isNotEmpty()) {
                item {
                    OutlinedButton(onClick = { showLegacy = !showLegacy }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showLegacy) "پرانے ریکارڈ چھپائیں" else "پرانے مالی ریکارڈ دیکھیں (" + legacy.size + ")")
                    }
                }
                if (showLegacy) items(legacy) { old ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F8F4))) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                            Text(old.optString("title"), fontWeight = FontWeight.Bold)
                            Text(old.optString("detail"), fontSize = 12.sp)
                            Text(old.optString("amount"), fontSize = 12.sp)
                            Text("پرانا محفوظ ریکارڈ — صرف مطالعہ؛ اصل ڈیٹا تبدیل نہیں کیا گیا", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("مالی اندراج منسوخ کریں") },
            text = {
                Column {
                    Text("یہ اندراج حذف نہیں ہوگا؛ منسوخ حیثیت کے ساتھ محفوظ رہے گا۔")
                    OutlinedTextField(cancelReason, { cancelReason = it }, label = { Text("منسوخی کی وجہ (ضروری)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (cancelReason.isNotBlank()) {
                        val index = entries.indexOfFirst { it.id == target.id }
                        if (index >= 0) {
                            val old = entries[index]
                            entries[index] = old.copy(status = "CANCELLED", note = listOf(old.note, "منسوخی: " + cancelReason.trim()).filter { it.isNotBlank() }.joinToString(" | "))
                            if (!FinanceLedgerStorage.save(context, entries.toList())) {
                                entries[index] = old
                                message = "منسوخی محفوظ نہیں ہوسکی۔"
                            } else message = "اندراج منسوخ حیثیت کے ساتھ محفوظ ہوگیا۔"
                        }
                        cancelTarget = null
                    }
                }) { Text("تصدیق") }
            },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("واپس") } }
        )
    }
}

@Composable
private fun LedgerSummary(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
