package pk.maahra.muslimpressclub

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val accessAreas = listOf(
    "ممبران کا ریکارڈ دیکھنا", "ممبر شامل / ترمیم کرنا", "ممبرشپ منظوری",
    "حاضری اور QR اسکین", "مالیات اور واجبات دیکھنا", "رسید بنانا",
    "مالی ریکارڈ میں ترمیم", "انتخابات اور نتائج", "اجلاس اور نوٹس",
    "خبریں اور پریس ریلیز", "کارکردگی رپورٹس", "سوشل میڈیا اور رکن کی خبریں", "تمام انتظامی ترتیبات"
)

private data class LocalAdminGrant(
    val id: String,
    val name: String,
    val memberNo: String,
    val permissions: Set<String>,
    val validUntil: String,
    val authorizationNo: String = "",
    val issuedOn: String = "",
    val reason: String = "",
    val revoked: Boolean = false,
    val revokedOn: String = ""
)

private fun loadLocalGrants(context: Context): List<LocalAdminGrant> {
    val raw = context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
        .getString("grants", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val p = o.optJSONArray("permissions") ?: JSONArray()
            LocalAdminGrant(
                id = o.optString("id"), name = o.optString("name"), memberNo = o.optString("memberNo"),
                permissions = (0 until p.length()).map { p.optString(it) }.toSet(),
                validUntil = o.optString("validUntil"),
                authorizationNo = o.optString("authorizationNo"),
                issuedOn = o.optString("issuedOn"),
                reason = o.optString("reason"),
                revoked = o.optBoolean("revoked", false),
                revokedOn = o.optString("revokedOn")
            )
        }
    } catch (_: Exception) { emptyList() }
}

private fun localGrantStorageWarning(context: Context): String? {
    val prefs = context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
    return try {
        val grants = JSONArray(prefs.getString("grants", "[]") ?: "[]")
        val audit = JSONArray(prefs.getString("audit_log", "[]") ?: "[]")
        for (index in 0 until grants.length()) grants.getJSONObject(index)
        for (index in 0 until audit.length()) audit.getJSONObject(index)
        null
    } catch (_: Exception) {
        "محفوظ شدہ اجازت ناموں یا آڈٹ لاگ میں ڈیٹا کی خرابی ہے۔ حفاظت کے لیے نیا ریکارڈ یا ترمیم روک دی گئی ہے؛ پرانا ڈیٹا خودکار طور پر حذف نہیں کیا گیا۔ پہلے بیک اَپ یا بحالی کے ذریعے جانچ کریں۔"
    }
}

private fun saveLocalGrants(context: Context, grants: List<LocalAdminGrant>) {
    val array = JSONArray()
    grants.forEach { grant ->
        val permissions = JSONArray()
        grant.permissions.forEach { permissions.put(it) }
        array.put(JSONObject()
            .put("id", grant.id).put("name", grant.name).put("memberNo", grant.memberNo)
            .put("permissions", permissions).put("validUntil", grant.validUntil)
            .put("authorizationNo", grant.authorizationNo).put("issuedOn", grant.issuedOn)
            .put("reason", grant.reason).put("revoked", grant.revoked).put("revokedOn", grant.revokedOn))
    }
    context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
        .edit().putString("grants", array.toString()).commit()
}

private fun saveGrantAudit(context: Context, event: String, grant: LocalAdminGrant) {
    val prefs = context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
    val log = try { JSONArray(prefs.getString("audit_log", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
    log.put(JSONObject().put("event", event).put("grantId", grant.id).put("name", grant.name)
        .put("authorizationNo", grant.authorizationNo)
        .put("at", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())))
    prefs.edit().putString("audit_log", log.toString()).commit()
}

@Composable
fun AdminAccessScreen(context: Context, onBack: () -> Unit) {
    val grants = remember {
        mutableStateListOf<LocalAdminGrant>().also { it.addAll(loadLocalGrants(context)) }
    }
    var name by remember { mutableStateOf("") }
    var memberNo by remember { mutableStateOf("") }
    var authorizationNo by remember { mutableStateOf("") }
    var issuedOn by remember { mutableStateOf(SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())) }
    var validUntil by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var message by remember { mutableStateOf("") }
    var showAudit by remember { mutableStateOf(false) }
    var storageWarning by remember { mutableStateOf(localGrantStorageWarning(context)) }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(appText(LocalAppLanguage.current, "ایڈمن اجازت نامے", "Administrator Permissions"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(appText(LocalAppLanguage.current, "تحریری منظوری، مدت اور منسوخی کا رجسٹر", "Register of written approvals, validity and revocations"), color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
            if (storageWarning != null) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8E6))) {
                    Text(storageWarning!!, Modifier.padding(12.dp).fillMaxWidth(), color = Color(0xFF9B1C1C), fontSize = 12.sp, textAlign = TextAlign.End)
                }
                Spacer(Modifier.height(8.dp))
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4D8))) {
                Text(
                    "یہ سپر ایڈمن کے زیرِ انتظام مقامی اجازت نامہ رجسٹر ہے۔ اس مرحلے میں اجازتوں کا ریکارڈ، منظوری کی تفصیل اور منسوخی محفوظ ہوتی ہے؛ الگ ایڈمن لاگ اِن اور ہر ماڈیول پر اجازت نافذ کرنے کا مرحلہ ابھی باقی ہے۔",
                    Modifier.padding(12.dp).fillMaxWidth(), color = Color(0xFF654B16), fontSize = 12.sp, textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "ایڈمن کا پورا نام", "Administrator Full Name")) }, singleLine = true)
            OutlinedTextField(memberNo, { memberNo = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "ممبرشپ نمبر", "Membership Number")) }, singleLine = true)
            OutlinedTextField(authorizationNo, { authorizationNo = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اجازت نامہ / قرارداد نمبر", "Authorization / Resolution Number")) }, singleLine = true)
            OutlinedTextField(issuedOn, { issuedOn = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اجراء کی تاریخ (DD-MM-YYYY)", "Issue Date (DD-MM-YYYY)")) }, singleLine = true)
            OutlinedTextField(validUntil, { validUntil = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "آخری مؤثر تاریخ (DD-MM-YYYY)", "Valid Until (DD-MM-YYYY)")) }, singleLine = true)
            OutlinedTextField(reason, { reason = it }, Modifier.fillMaxWidth(), label = { Text(appText(LocalAppLanguage.current, "اختیار دینے کی وجہ / منظوری کی تفصیل", "Reason / Approval Details")) }, minLines = 2)
            Text(appText(LocalAppLanguage.current, "اجازت دیے جانے والے شعبے", "Modules to Grant Access To"), Modifier.fillMaxWidth().padding(top = 10.dp), color = Color(0xFF1B3027), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            accessAreas.forEach { area ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = area in selected, onCheckedChange = { checked ->
                        if (checked) selected.add(area) else selected.remove(area)
                    })
                    Spacer(Modifier.weight(1f))
                    Text(area, color = Color(0xFF1B3027), fontSize = 13.sp)
                }
            }
            Button(onClick = {
                if (storageWarning != null) {
                    message = "ڈیٹا کی خرابی دور ہونے تک نیا اجازت نامہ جاری نہیں کیا جاسکتا؛ موجودہ ریکارڈ محفوظ رکھا گیا ہے۔"
                } else if (name.isBlank() || memberNo.isBlank() || authorizationNo.isBlank() || issuedOn.isBlank() || validUntil.isBlank() || reason.isBlank() || selected.isEmpty()) {
                    message = "تمام بنیادی تفصیلات، اجازت نامہ نمبر، وجہ، مدت اور کم از کم ایک شعبہ درج کریں۔"
                } else if (!isValidGrantPeriod(issuedOn.trim(), validUntil.trim())) {
                    message = "اجراء اور اختتام کی تاریخ DD-MM-YYYY میں درست درج کریں؛ اختتام کی تاریخ اجراء سے پہلے نہیں ہوسکتی۔"
                } else {
                    val grant = LocalAdminGrant(
                        id = System.currentTimeMillis().toString(), name = name.trim(), memberNo = memberNo.trim(),
                        permissions = selected.toSet(), validUntil = validUntil.trim(),
                        authorizationNo = authorizationNo.trim(), issuedOn = issuedOn.trim(), reason = reason.trim()
                    )
                    val updated = listOf(grant) + grants.toList()
                    if (saveGrantAndAudit(context, updated, "ISSUED", grant)) {
                        grants.clear()
                        grants.addAll(updated)
                        storageWarning = null
                        name = ""; memberNo = ""; authorizationNo = ""; validUntil = ""; reason = ""; selected.clear()
                        message = "اجازت نامہ محفوظ ہوگیا اور آڈٹ ریکارڈ درج ہوگیا۔"
                    } else message = "اجازت نامہ محفوظ نہیں ہو سکا؛ موجودہ فہرست تبدیل نہیں کی گئی۔"
                }
            }, Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "تحریری اجازت نامہ جاری کریں", "Issue Written Authorization")) }
            if (message.isNotBlank()) Text(message, Modifier.fillMaxWidth().padding(6.dp), color = Color(0xFF123D2B), textAlign = TextAlign.End)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showAudit = !showAudit }) { Text(if (showAudit) "آڈٹ لاگ بند کریں" else "آڈٹ لاگ دیکھیں") }
                Spacer(Modifier.weight(1f))
                Text("اجازت نامے: ${grants.size}", color = Color(0xFF1B3027), fontWeight = FontWeight.Bold)
            }
            if (showAudit) {
                val audit = remember(showAudit, grants.size) {
                    val a = context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
                    try { JSONArray(a.getString("audit_log", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
                }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                        Text("محفوظ شدہ کارروائیاں: ${audit.length()}", fontWeight = FontWeight.Bold)
                        (0 until audit.length()).toList().asReversed().take(30).forEach { i ->
                            val item = audit.optJSONObject(i) ?: JSONObject()
                            Text("${item.optString("event")} — ${item.optString("name")} — ${item.optString("authorizationNo")} — ${item.optString("at")}", fontSize = 11.sp, textAlign = TextAlign.End)
                        }
                    }
                }
            }
            Divider(Modifier.padding(vertical = 8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(grants, key = { it.id }) { grant ->
                    val active = !grant.revoked && !isGrantExpired(grant.validUntil)
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                            Text(grant.name, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("ممبرشپ نمبر: ${grant.memberNo} | اجازت نامہ: ${grant.authorizationNo}", color = Color.DarkGray, fontSize = 12.sp)
                            Text("اجراء: ${grant.issuedOn} | مؤثر تا: ${grant.validUntil}", color = Color.DarkGray, fontSize = 12.sp)
                            Text("حیثیت: " + when { grant.revoked -> "منسوخ"; !active -> "مدت ختم"; else -> "فعال" }, color = if (active) Color(0xFF187044) else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                            Text("وجہ / منظوری: ${grant.reason}", color = Color.DarkGray, fontSize = 12.sp)
                            Text("اجازتیں: ${grant.permissions.size}", color = Color(0xFF8A6A22), fontSize = 12.sp)
                            grant.permissions.forEach { Text("• $it", color = Color.DarkGray, fontSize = 12.sp) }
                            if (!grant.revoked) TextButton(onClick = {
                                val revoked = grant.copy(revoked = true, revokedOn = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date()))
                                val updated = grants.map { if (it.id == grant.id) revoked else it }
                                if (saveGrantAndAudit(context, updated, "REVOKED", revoked)) {
                                    grants.clear()
                                    grants.addAll(updated)
                                    message = "اجازت نامہ منسوخ کر دیا گیا۔"
                                } else message = "منسوخی محفوظ نہیں ہو سکی؛ اجازت نامہ فعال فہرست میں برقرار ہے."
                            }) { Text(appText(LocalAppLanguage.current, "اجازت نامہ منسوخ کریں", "Revoke Authorization"), color = Color(0xFFB3261E)) }
                            else Text("منسوخی کی تاریخ: ${grant.revokedOn}", color = Color(0xFFB3261E), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun saveGrantAndAudit(context: Context, grants: List<LocalAdminGrant>, event: String, grant: LocalAdminGrant): Boolean {
    val prefs = context.applicationContext.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
    // Fail closed: never replace either stored register if legacy JSON is unreadable.
    // In particular, do not silently turn a damaged audit log into an empty one.
    val existingGrants = try {
        JSONArray(prefs.getString("grants", "[]") ?: "[]")
    } catch (_: Exception) {
        return false
    }
    val log = try {
        JSONArray(prefs.getString("audit_log", "[]") ?: "[]")
    } catch (_: Exception) {
        return false
    }
    // Validate every row too; a syntactically valid array with invalid row types
    // must not be treated as an empty register and then overwritten.
    try {
        for (index in 0 until existingGrants.length()) existingGrants.getJSONObject(index)
        for (index in 0 until log.length()) log.getJSONObject(index)
    } catch (_: Exception) {
        return false
    }
    // Reject duplicate IDs rather than writing an ambiguous grant history.
    val ids = grants.map { it.id }
    if (ids.size != ids.toSet().size) return false

    val array = JSONArray()
    grants.forEach { item ->
        val permissions = JSONArray()
        item.permissions.forEach { permissions.put(it) }
        array.put(JSONObject().put("id", item.id).put("name", item.name).put("memberNo", item.memberNo)
            .put("permissions", permissions).put("validUntil", item.validUntil).put("authorizationNo", item.authorizationNo)
            .put("issuedOn", item.issuedOn).put("reason", item.reason).put("revoked", item.revoked).put("revokedOn", item.revokedOn))
    }
    log.put(JSONObject().put("event", event).put("grantId", grant.id).put("name", grant.name)
        .put("authorizationNo", grant.authorizationNo).put("at", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())))
    return prefs.edit().putString("grants", array.toString()).putString("audit_log", log.toString()).commit()
}

private fun isGrantExpired(date: String): Boolean {
    if (date.isBlank()) return true
    return try {
        val expiry = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }.parse(date) ?: return true
        val end = java.util.Calendar.getInstance().apply { time = expiry; set(java.util.Calendar.HOUR_OF_DAY, 23); set(java.util.Calendar.MINUTE, 59); set(java.util.Calendar.SECOND, 59) }.time
        Date().after(end)
    } catch (_: Exception) { true }
}

private fun isValidGrantPeriod(issuedOn: String, validUntil: String): Boolean {
    return try {
        val format = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }
        val issued = format.parse(issuedOn) ?: return false
        val expiry = format.parse(validUntil) ?: return false
        val start = java.util.Calendar.getInstance().apply { time = issued; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.time
        val end = java.util.Calendar.getInstance().apply { time = expiry; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.time
        !end.before(start)
    } catch (_: Exception) { false }
}
