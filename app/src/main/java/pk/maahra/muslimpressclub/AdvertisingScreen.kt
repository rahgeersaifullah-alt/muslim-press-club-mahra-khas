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

private data class AdPayment(val id: String, val amount: Long, val date: String, val method: String, val reference: String)
private data class AdContract(
    val id: String, val advertiser: String, val organization: String, val phone: String,
    val campaign: String, val placement: String, val contractNo: String, val contractDate: String,
    val startDate: String, val endDate: String, val agreed: Long, val openingArrears: Long,
    val note: String, val status: String, val payments: List<AdPayment>
) {
    val paid: Long get() = payments.sumOf { it.amount }
    val balance: Long get() = (agreed + openingArrears - paid).coerceAtLeast(0L)
}

private object AdvertisingStorage {
    private const val PREFS = "mpc_module_ads_v1"
    private const val KEY = "ad_contracts"
    fun load(context: Context): List<AdContract> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i); val p = o.optJSONArray("payments") ?: JSONArray()
                val payments = (0 until p.length()).map { j ->
                    val x = p.getJSONObject(j)
                    AdPayment(x.optString("id"), x.optLong("amount"), x.optString("date"), x.optString("method"), x.optString("reference"))
                }
                AdContract(o.optString("id"), o.optString("advertiser"), o.optString("organization"), o.optString("phone"),
                    o.optString("campaign"), o.optString("placement"), o.optString("contractNo"), o.optString("contractDate"),
                    o.optString("startDate"), o.optString("endDate"), o.optLong("agreed"), o.optLong("openingArrears"),
                    o.optString("note"), o.optString("status", "ACTIVE"), payments)
            }
        } catch (_: Exception) { emptyList() }
    }
    fun save(context: Context, contracts: List<AdContract>): Boolean {
        val a = JSONArray()
        contracts.forEach { c ->
            val p = JSONArray()
            c.payments.forEach { x -> p.put(JSONObject().put("id", x.id).put("amount", x.amount).put("date", x.date).put("method", x.method).put("reference", x.reference)) }
            a.put(JSONObject().put("id", c.id).put("advertiser", c.advertiser).put("organization", c.organization)
                .put("phone", c.phone).put("campaign", c.campaign).put("placement", c.placement).put("contractNo", c.contractNo)
                .put("contractDate", c.contractDate).put("startDate", c.startDate).put("endDate", c.endDate)
                .put("agreed", c.agreed).put("openingArrears", c.openingArrears).put("note", c.note)
                .put("status", c.status).put("payments", p))
        }
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).commit()
    }
    fun legacy(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences("club_records", Context.MODE_PRIVATE).getString("ads", "[]") ?: "[]"
        return try { val a = JSONArray(raw); (0 until a.length()).map { a.getJSONObject(it) } } catch (_: Exception) { emptyList() }
    }
}

@Composable
fun AdvertisingScreen(context: Context, onBack: () -> Unit) {
    val contracts = remember { mutableStateListOf<AdContract>().also { it.addAll(AdvertisingStorage.load(context)) } }
    val legacy = remember { AdvertisingStorage.legacy(context) }
    var advertiser by remember { mutableStateOf("") }; var organization by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }; var campaign by remember { mutableStateOf("") }
    var placement by remember { mutableStateOf("سوشل میڈیا / ویب") }; var contractNo by remember { mutableStateOf("") }
    var contractDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var startDate by remember { mutableStateOf("") }; var endDate by remember { mutableStateOf("") }
    var agreed by remember { mutableStateOf("") }; var arrears by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }; var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }; var showLegacy by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<AdContract?>(null) }; var paymentAmount by remember { mutableStateOf("") }
    var paymentDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var paymentMethod by remember { mutableStateOf("نقد") }; var paymentReference by remember { mutableStateOf("") }
    var closeTarget by remember { mutableStateOf<AdContract?>(null) }
    val active = contracts.filter { it.status == "ACTIVE" }
    val totalDue = active.sumOf { it.balance }; val totalPaid = contracts.sumOf { it.paid }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF173F2C)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(appText(LocalAppLanguage.current, "اشتہارات اور معاہدوں کا رجسٹر", "Advertisements & Contracts Register"), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(appText(LocalAppLanguage.current, "معاہدہ، وصولی، سابقہ بقایا اور واجب الادا", "Contracts, collections, previous balances and receivables"), color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdSummary("کل وصولی", totalPaid); AdSummary("باقی واجب الادا", totalDue); AdSummary("فعال معاہدے", active.size.toLong())
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text(appText(LocalAppLanguage.current, "نیا اشتہاری معاہدہ درج کریں", "Create Advertising Contract"), color = Color(0xFF173F2C), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(advertiser, { advertiser = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اشتہار دہندہ / رابطہ شخص", "Advertiser / Contact Person")) }, singleLine = true)
                        OutlinedTextField(organization, { organization = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "ادارہ / کمپنی / کاروبار", "Organization / Company / Business")) }, singleLine = true)
                        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "رابطہ نمبر", "Contact Number")) }, singleLine = true)
                        OutlinedTextField(campaign, { campaign = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اشتہار / مہم کا عنوان", "Advertisement / Campaign Title")) }, singleLine = true)
                        OutlinedTextField(placement, { placement = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "تشہیر کی جگہ / نوعیت", "Placement / Type of Promotion")) }, singleLine = true)
                        OutlinedTextField(contractNo, { contractNo = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "معاہدہ / آرڈر نمبر", "Contract / Order Number")) }, singleLine = true)
                        OutlinedTextField(contractDate, { contractDate = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "معاہدے کی تاریخ", "Contract Date")) }, singleLine = true)
                        OutlinedTextField(startDate, { startDate = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اشتہار شروع ہونے کی تاریخ", "Advertisement Start Date")) }, singleLine = true)
                        OutlinedTextField(endDate, { endDate = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اشتہار ختم ہونے کی تاریخ", "Advertisement End Date")) }, singleLine = true)
                        OutlinedTextField(agreed, { agreed = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "معاہدے کی کل رقم (روپے)", "Total Contract Amount (PKR)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        OutlinedTextField(arrears, { arrears = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "سابقہ سالوں کا بقایا (روپے)", "Previous Years' Outstanding Balance (PKR)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "شرائط، حوالہ اور اضافی تفصیل", "Terms, Reference and Additional Details")) }, minLines = 2)
                        Button(onClick = {
                            val a = agreed.toLongOrNull(); val old = arrears.toLongOrNull()
                            if (advertiser.isBlank() || campaign.isBlank() || a == null || a <= 0L || old == null || old < 0L || contractDate.isBlank()) message = "اشتہار دہندہ، مہم، درست رقم اور تاریخ درج کریں۔"
                            else {
                                val c = AdContract(System.currentTimeMillis().toString(), advertiser.trim(), organization.trim(), phone.trim(), campaign.trim(), placement.trim(), contractNo.trim(), contractDate.trim(), startDate.trim(), endDate.trim(), a, old, note.trim(), "ACTIVE", emptyList())
                                contracts.add(0, c)
                                if (AdvertisingStorage.save(context, contracts.toList())) {
                                    message = "اشتہاری معاہدہ محفوظ ہوگیا۔ ہر ادائیگی الگ درج کریں۔"
                                    advertiser = ""; organization = ""; phone = ""; campaign = ""; contractNo = ""; startDate = ""; endDate = ""; agreed = ""; arrears = "0"; note = ""
                                } else { contracts.remove(c); message = "ریکارڈ محفوظ نہیں ہوا؛ دوبارہ کوشش کریں۔" }
                            }
                        }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "معاہدہ محفوظ کریں", "Save Contract")) }
                        if (message.isNotBlank()) Text(message, color = Color(0xFF173F2C), fontSize = 12.sp)
                    }
                }
            }
            item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اشتہار دہندہ، ادارہ، مہم یا معاہدہ تلاش کریں", "Search Advertiser, Organization, Campaign or Contract")) }, singleLine = true) }
            item { Text(appText(LocalAppLanguage.current, "اشتہاری معاہدے اور ادائیگیاں", "Advertising Contracts and Payments"), Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = Color(0xFF173F2C), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            items(contracts.filter { listOf(it.advertiser, it.organization, it.campaign, it.contractNo).any { v -> v.contains(query, true) } }, key = { it.id }) { c ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("باقی: " + adMoney(c.balance), color = if (c.balance > 0) Color(0xFFB3261E) else Color(0xFF26734D), fontWeight = FontWeight.Bold)
                            Text(c.advertiser, color = Color(0xFF173F2C), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Text(c.organization + if (c.phone.isNotBlank()) " • " + c.phone else "", fontSize = 12.sp)
                        Text("مہم: " + c.campaign + " | نوعیت: " + c.placement, fontSize = 12.sp)
                        Text("معاہدہ: " + c.contractNo.ifBlank { "بغیر نمبر" } + " | تاریخ: " + c.contractDate, fontSize = 12.sp)
                        Text("مدت: " + c.startDate.ifBlank { "غیر درج" } + " تا " + c.endDate.ifBlank { "غیر درج" }, fontSize = 12.sp)
                        Text("معاہدہ: " + adMoney(c.agreed) + " | سابقہ بقایا: " + adMoney(c.openingArrears) + " | وصول شدہ: " + adMoney(c.paid), fontSize = 12.sp)
                        if (c.note.isNotBlank()) Text(c.note, fontSize = 12.sp, textAlign = TextAlign.End)
                        Text("ادائیگیوں کا ریکارڈ (" + c.payments.size + ")", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF173F2C))
                        c.payments.forEach { p -> Text(p.date + " • " + adMoney(p.amount) + " • " + p.method + " • " + p.reference, fontSize = 11.sp, textAlign = TextAlign.End) }
                        if (c.status == "ACTIVE" && c.balance > 0) Button(onClick = { paymentTarget = c; paymentAmount = ""; paymentReference = "" }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "وصولی درج کریں", "Record Collection")) }
                        if (c.status == "ACTIVE") TextButton(onClick = { closeTarget = c }) { Text(appText(LocalAppLanguage.current, "معاہدہ بند / مکمل کریں", "Close / Complete Contract"), color = Color(0xFFB3261E)) }
                        else Text(appText(LocalAppLanguage.current, "معاہدہ بند / غیر فعال", "Close / Deactivate Contract"), color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
            if (legacy.isNotEmpty()) {
                item { OutlinedButton(onClick = { showLegacy = !showLegacy }, Modifier.fillMaxWidth()) { Text(if (showLegacy) "پرانے اشتہاری ریکارڈ چھپائیں" else "پرانے اشتہاری ریکارڈ دیکھیں (" + legacy.size + ")") } }
                if (showLegacy) items(legacy) { old ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F8F4))) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                            Text(old.optString("title"), fontWeight = FontWeight.Bold); Text(old.optString("detail"), fontSize = 12.sp)
                            Text(old.optString("amount"), fontSize = 12.sp); Text("پرانا ریکارڈ — صرف مطالعہ؛ اصل ڈیٹا تبدیل نہیں کیا گیا", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }

    paymentTarget?.let { target ->
        AlertDialog(onDismissRequest = { paymentTarget = null }, title = { Text(appText(LocalAppLanguage.current, "اشتہار کی وصولی درج کریں", "Record Advertisement Collection")) },
            text = {
                Column {
                    Text(target.advertiser + " • باقی " + adMoney(target.balance))
                    OutlinedTextField(paymentAmount, { paymentAmount = it.filter(Char::isDigit) }, label = { Text(appText(LocalAppLanguage.current, "وصول شدہ رقم", "Amount Received")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(paymentDate, { paymentDate = it }, label = { Text(appText(LocalAppLanguage.current, "تاریخ", "Date")) }, singleLine = true)
                    OutlinedTextField(paymentMethod, { paymentMethod = it }, label = { Text(appText(LocalAppLanguage.current, "ادائیگی کا طریقہ", "Payment Method")) }, singleLine = true)
                    OutlinedTextField(paymentReference, { paymentReference = it }, label = { Text(appText(LocalAppLanguage.current, "رسید / حوالہ نمبر", "Receipt / Reference Number")) }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = {
                val amount = paymentAmount.toLongOrNull()
                if (amount == null || amount <= 0 || amount > target.balance || paymentDate.isBlank()) message = "درست رقم درج کریں؛ وصولی باقی رقم سے زیادہ نہیں ہوسکتی۔"
                else {
                    val updated = target.copy(payments = target.payments + AdPayment(System.currentTimeMillis().toString(), amount, paymentDate.trim(), paymentMethod.trim(), paymentReference.trim()))
                    val index = contracts.indexOfFirst { it.id == target.id }
                    if (index >= 0) {
                        contracts[index] = updated
                        if (AdvertisingStorage.save(context, contracts.toList())) message = "وصولی محفوظ ہوگئی۔"
                        else { contracts[index] = target; message = "وصولی محفوظ نہیں ہوسکی۔" }
                    }
                    paymentTarget = null
                }
            }) { Text(appText(LocalAppLanguage.current, "وصولی محفوظ کریں", "Save Collection")) } },
            dismissButton = { TextButton(onClick = { paymentTarget = null }) { Text(appText(LocalAppLanguage.current, "منسوخ", "Cancel")) } })
    }
    closeTarget?.let { target ->
        AlertDialog(onDismissRequest = { closeTarget = null }, title = { Text(appText(LocalAppLanguage.current, "معاہدہ بند کریں؟", "Close Contract?")) },
            text = { Text(appText(LocalAppLanguage.current, "معاہدہ حذف نہیں ہوگا؛ بقایا رقم اور تمام ادائیگیاں محفوظ رہیں گی۔", "The contract will not be deleted; outstanding balance and all payments will be retained.")) },
            confirmButton = { TextButton(onClick = {
                val index = contracts.indexOfFirst { it.id == target.id }
                if (index >= 0) {
                    contracts[index] = target.copy(status = "CLOSED")
                    if (!AdvertisingStorage.save(context, contracts.toList())) contracts[index] = target
                }
                closeTarget = null
            }) { Text(appText(LocalAppLanguage.current, "بند کریں", "Close")) } },
            dismissButton = { TextButton(onClick = { closeTarget = null }) { Text(appText(LocalAppLanguage.current, "واپس", "Back")) } })
    }
}

@Composable
private fun AdSummary(label: String, value: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = Color.Gray, textAlign = TextAlign.Center)
        Text(if (label == "فعال معاہدے") value.toString() else adMoney(value), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173F2C), textAlign = TextAlign.Center)
    }
}
private fun adMoney(value: Long): String = "Rs. " + String.format(Locale.US, "%,d", value)
