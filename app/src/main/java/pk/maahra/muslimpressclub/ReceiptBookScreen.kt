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

private data class ClubReceipt(
    val id: String, val number: Int, val payer: String, val category: String,
    val period: String, val amount: Long, val date: String, val method: String,
    val receivedBy: String, val note: String, val status: String
)

private object ReceiptBookStorage {
    private const val PREFS = "mpc_module_receipts_v1"
    private const val KEY = "receipt_entries"
    private const val COUNTER = "next_receipt_number"

    fun load(context: Context): List<ClubReceipt> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                ClubReceipt(o.optString("id"), o.optInt("number"), o.optString("payer"),
                    o.optString("category"), o.optString("period"), o.optLong("amount"),
                    o.optString("date"), o.optString("method"), o.optString("receivedBy"),
                    o.optString("note"), o.optString("status", "ISSUED"))
            }
        } catch (_: Exception) { emptyList() }
    }

    fun issue(context: Context, values: ClubReceipt): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getInt(COUNTER, 1)
        if (values.number != current) return false
        val list = load(context).toMutableList()
        list.add(0, values)
        val array = JSONArray()
        list.forEach { r ->
            array.put(JSONObject().put("id", r.id).put("number", r.number).put("payer", r.payer)
                .put("category", r.category).put("period", r.period).put("amount", r.amount)
                .put("date", r.date).put("method", r.method).put("receivedBy", r.receivedBy)
                .put("note", r.note).put("status", r.status))
        }
        return prefs.edit().putString(KEY, array.toString()).putInt(COUNTER, current + 1).commit()
    }

    fun update(context: Context, receipts: List<ClubReceipt>): Boolean {
        val array = JSONArray()
        receipts.forEach { r ->
            array.put(JSONObject().put("id", r.id).put("number", r.number).put("payer", r.payer)
                .put("category", r.category).put("period", r.period).put("amount", r.amount)
                .put("date", r.date).put("method", r.method).put("receivedBy", r.receivedBy)
                .put("note", r.note).put("status", r.status))
        }
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).commit()
    }

    fun nextNumber(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(COUNTER, (load(context).maxOfOrNull { it.number } ?: 0) + 1)

    fun legacy(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences("club_records", Context.MODE_PRIVATE).getString("receipts", "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getJSONObject(it) }
        } catch (_: Exception) { emptyList() }
    }
}

@Composable
fun ReceiptBookScreen(context: Context, onBack: () -> Unit) {
    val receipts = remember { mutableStateListOf<ClubReceipt>().also { it.addAll(ReceiptBookStorage.load(context)) } }
    val legacy = remember { ReceiptBookStorage.legacy(context) }
    val nextNumber = ReceiptBookStorage.nextNumber(context)
    var payer by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ممبرشپ فیس") }
    var period by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var method by remember { mutableStateOf("نقد") }
    var receivedBy by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var showLegacy by remember { mutableStateOf(false) }
    var voidTarget by remember { mutableStateOf<ClubReceipt?>(null) }
    var voidReason by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF173F2C)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(appText(LocalAppLanguage.current, "مسلم پریس کلب رسید بک", "Muslim Press Club Receipt Book"), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(appText(LocalAppLanguage.current, "نمبر وار وصولی اور محفوظ ریکارڈ", "Numbered receipts and secure records"), color = Color(0xFFD8B45A), fontSize = 12.sp)
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(LocalAppLanguage.current, "اگلی رسید نمبر: MPC-", "Next Receipt Number: MPC-") + nextNumber.toString().padStart(5, '0'), fontSize = 18.sp, color = Color(0xFF173F2C), fontWeight = FontWeight.Bold)
                        Text(appText(LocalAppLanguage.current, "جاری شدہ رسیدیں: ", "Issued Receipts: ") + receipts.size + " | کل فعال وصولی: Rs. " + String.format(Locale.US, "%,d", receipts.filter { it.status == "ISSUED" }.sumOf { it.amount }), fontSize = 12.sp)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(LocalAppLanguage.current, "نئی رسید جاری کریں", "Issue New Receipt"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173F2C))
                        OutlinedTextField(payer, { payer = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "وصول کنندہ / ادا کنندہ کا نام", "Payer Name")) }, singleLine = true)
                        OutlinedTextField(category, { category = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "وصولی کی مد: فیس، بقایاجات، اشتہار، تشہیر، عطیہ، دیگر", "Receipt Category: Fee, Dues, Advertisement, Promotion, Donation, Other")) }, singleLine = true)
                        OutlinedTextField(period, { period = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "مدت / سال / مہینہ یا سابقہ بقایا", "Period / Year / Month or Previous Dues")) }, singleLine = true)
                        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "وصول شدہ رقم (روپے)", "Amount Received (PKR)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        OutlinedTextField(date, { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "تاریخ (YYYY-MM-DD)", "Date (YYYY-MM-DD)")) }, singleLine = true)
                        OutlinedTextField(method, { method = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "ادائیگی کا طریقہ", "Payment Method")) }, singleLine = true)
                        OutlinedTextField(receivedBy, { receivedBy = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "رقم وصول کرنے والے کا نام / عہدہ", "Received By / Designation")) }, singleLine = true)
                        OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اضافی تفصیل / نوٹ", "Additional Details / Notes")) }, minLines = 2)
                        Button(onClick = {
                            val parsed = amount.toLongOrNull()
                            if (payer.isBlank() || category.isBlank() || parsed == null || parsed <= 0 || date.isBlank() || receivedBy.isBlank()) {
                                message = "نام، مد، درست رقم، تاریخ اور وصول کنندہ درج کریں۔"
                            } else {
                                val receipt = ClubReceipt(System.currentTimeMillis().toString(), nextNumber, payer.trim(), category.trim(), period.trim(), parsed, date.trim(), method.trim(), receivedBy.trim(), note.trim(), "ISSUED")
                                if (ReceiptBookStorage.issue(context, receipt)) {
                                    receipts.add(0, receipt)
                                    message = "رسید MPC-" + nextNumber.toString().padStart(5, '0') + " محفوظ ہوگئی۔"
                                    payer = ""; period = ""; amount = ""; receivedBy = ""; note = ""
                                } else message = "رسید محفوظ نہ ہوسکی؛ دوبارہ کوشش کریں۔"
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "رسید جاری اور محفوظ کریں", "Issue and Save Receipt")) }
                        if (message.isNotBlank()) Text(message, color = Color(0xFF173F2C), fontSize = 12.sp)
                    }
                }
            }
            item { OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "رسید نمبر یا نام تلاش کریں", "Search Receipt Number or Name")) }, singleLine = true) }
            item { Text(appText(LocalAppLanguage.current, "رسیدوں کا رجسٹر", "Receipt Register"), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173F2C)) }
            items(receipts.filter { ("MPC-" + it.number.toString().padStart(5, '0')).contains(query, true) || it.payer.contains(query, true) || it.category.contains(query, true) }, key = { it.id }) { r ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rs. " + String.format(Locale.US, "%,d", r.amount), fontWeight = FontWeight.Bold, color = Color(0xFF26734D))
                            Text("MPC-" + r.number.toString().padStart(5, '0'), color = Color(0xFF173F2C), fontWeight = FontWeight.Bold)
                        }
                        Text(r.payer + " • " + r.category, fontWeight = FontWeight.Bold)
                        Text("تاریخ: " + r.date + " | مدت: " + r.period, fontSize = 12.sp)
                        Text("طریقہ: " + r.method + " | وصول کنندہ: " + r.receivedBy, fontSize = 12.sp)
                        if (r.note.isNotBlank()) Text(r.note, fontSize = 12.sp)
                        if (r.status == "ISSUED") TextButton(onClick = { voidTarget = r; voidReason = "" }) { Text("رسید منسوخ کریں", color = Color(0xFFB3261E)) }
                        else Text("منسوخ رسید — وجہ: " + r.note, color = Color(0xFFB3261E), fontSize = 11.sp)
                    }
                }
            }
            if (legacy.isNotEmpty()) {
                item {
                    OutlinedButton(onClick = { showLegacy = !showLegacy }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showLegacy) "پرانے ریکارڈ چھپائیں" else "پرانے رسیدی ریکارڈ دیکھیں (" + legacy.size + ")")
                    }
                }
                if (showLegacy) items(legacy) { old ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F8F4))) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                            Text(old.optString("title"), fontWeight = FontWeight.Bold)
                            Text(old.optString("detail"), fontSize = 12.sp)
                            Text(old.optString("amount"), fontSize = 12.sp)
                            Text("پرانا ریکارڈ — صرف مطالعہ؛ تبدیل یا حذف نہیں کیا گیا", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }

    voidTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { voidTarget = null },
            title = { Text("رسید منسوخ کریں") },
            text = {
                Column {
                    Text("رسید حذف نہیں ہوگی؛ اس کا نمبر برقرار رہے گا اور منسوخی درج ہوگی۔")
                    OutlinedTextField(voidReason, { voidReason = it }, modifier = Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "منسوخی کی وجہ (ضروری)", "Cancellation Reason (Required)")) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (voidReason.isNotBlank()) {
                        val index = receipts.indexOfFirst { it.id == target.id }
                        if (index >= 0) {
                            val old = receipts[index]
                            receipts[index] = old.copy(status = "VOID", note = listOf(old.note, "منسوخی: " + voidReason.trim()).filter { it.isNotBlank() }.joinToString(" | "))
                            if (!ReceiptBookStorage.update(context, receipts.toList())) {
                                receipts[index] = old
                                message = "منسوخی محفوظ نہیں ہوسکی۔"
                            } else message = "رسید منسوخ حیثیت کے ساتھ محفوظ ہوگئی۔"
                        }
                        voidTarget = null
                    }
                }) { Text(appText(LocalAppLanguage.current, "تصدیق", "Confirm")) }
            },
            dismissButton = { TextButton(onClick = { voidTarget = null }) { Text(appText(LocalAppLanguage.current, "واپس", "Back")) } }
        )
    }
}
