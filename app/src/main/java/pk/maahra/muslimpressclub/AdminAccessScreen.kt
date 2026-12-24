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

private val accessAreas = listOf(
    "ممبران کا ریکارڈ دیکھنا", "ممبر شامل / ترمیم کرنا", "ممبرشپ منظوری",
    "حاضری اور QR اسکین", "مالیات اور واجبات دیکھنا", "رسید بنانا",
    "مالی ریکارڈ میں ترمیم", "انتخابات اور نتائج", "اجلاس اور نوٹس",
    "خبریں اور پریس ریلیز", "کارکردگی رپورٹس", "تمام انتظامی ترتیبات"
)

private data class LocalAdminGrant(
    val id: String,
    val name: String,
    val memberNo: String,
    val permissions: Set<String>,
    val validUntil: String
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
                o.optString("id"), o.optString("name"), o.optString("memberNo"),
                (0 until p.length()).map { p.optString(it) }.toSet(),
                o.optString("validUntil")
            )
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveLocalGrants(context: Context, grants: List<LocalAdminGrant>) {
    val array = JSONArray()
    grants.forEach { grant ->
        val permissions = JSONArray()
        grant.permissions.forEach { permissions.put(it) }
        array.put(JSONObject()
            .put("id", grant.id)
            .put("name", grant.name)
            .put("memberNo", grant.memberNo)
            .put("permissions", permissions)
            .put("validUntil", grant.validUntil))
    }
    context.getSharedPreferences("club_admin_grants_v1", Context.MODE_PRIVATE)
        .edit().putString("grants", array.toString()).apply()
}

@Composable
fun AdminAccessScreen(context: Context, onBack: () -> Unit) {
    val grants = remember {
        mutableStateListOf<LocalAdminGrant>().also { it.addAll(loadLocalGrants(context)) }
    }
    var name by remember { mutableStateOf("") }
    var memberNo by remember { mutableStateOf("") }
    var validUntil by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var message by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("واپس", color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("ایڈمن اجازت نامے", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("شعبہ وار اختیارات کا رجسٹر", color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.End
        ) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4D8))
            ) {
                Text(
                    "اہم: یہ ابتدائی اجازت نامہ رجسٹر اس موبائل پر محفوظ ہوتا ہے۔ جب تک آن لائن لاگ اِن اور مرکزی ڈیٹابیس منسلک نہیں ہوتے، یہ حقیقی سکیورٹی یا دوسرے موبائلوں پر اختیار نافذ نہیں کرتا۔",
                    Modifier.padding(12.dp).fillMaxWidth(),
                    color = Color(0xFF654B16), fontSize = 12.sp, textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("ایڈمن کا پورا نام") }, singleLine = true)
            OutlinedTextField(memberNo, { memberNo = it }, Modifier.fillMaxWidth(), label = { Text("ممبرشپ نمبر") }, singleLine = true)
            OutlinedTextField(validUntil, { validUntil = it }, Modifier.fillMaxWidth(), label = { Text("اجازت کی آخری تاریخ (مثلاً 31-12-2027)") }, singleLine = true)
            Text("اجازت دیے جانے والے شعبے", Modifier.fillMaxWidth().padding(top = 12.dp), color = Color(0xFF1B3027), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            accessAreas.forEach { area ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = area in selected, onCheckedChange = { checked ->
                        if (checked) selected.add(area) else selected.remove(area)
                    })
                    Spacer(Modifier.weight(1f))
                    Text(area, color = Color(0xFF1B3027), fontSize = 13.sp)
                }
            }
            Button(
                onClick = {
                    if (name.isBlank() || memberNo.isBlank() || selected.isEmpty()) {
                        message = "نام، ممبرشپ نمبر اور کم از کم ایک اجازت منتخب کریں۔"
                    } else {
                        val grant = LocalAdminGrant(
                            System.currentTimeMillis().toString(), name.trim(), memberNo.trim(),
                            selected.toSet(), validUntil.trim()
                        )
                        grants.add(0, grant)
                        saveLocalGrants(context, grants.toList())
                        name = ""; memberNo = ""; validUntil = ""; selected.clear()
                        message = "اجازت نامہ رجسٹر میں محفوظ ہوگیا۔"
                    }
                },
                Modifier.fillMaxWidth()
            ) { Text("اجازت نامہ محفوظ کریں") }
            if (message.isNotBlank()) Text(message, Modifier.fillMaxWidth().padding(6.dp), color = Color(0xFF123D2B), textAlign = TextAlign.End)
            Divider(Modifier.padding(vertical = 12.dp))
            Text("جاری کردہ اجازت نامے: ${grants.size}", Modifier.fillMaxWidth(), color = Color(0xFF1B3027), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(grants, key = { it.id }) { grant ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                            Text(grant.name, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("ممبرشپ نمبر: ${grant.memberNo}", color = Color.DarkGray, fontSize = 12.sp)
                            Text("مؤثر تا: ${grant.validUntil.ifBlank { "غیر مقرر" }}", color = Color.DarkGray, fontSize = 12.sp)
                            Text("اجازتیں: ${grant.permissions.size}", color = Color(0xFF8A6A22), fontSize = 12.sp)
                            grant.permissions.forEach { Text("• $it", color = Color.DarkGray, fontSize = 12.sp) }
                            TextButton(onClick = {
                                grants.remove(grant)
                                saveLocalGrants(context, grants.toList())
                            }) { Text("اجازت نامہ منسوخ کریں", color = Color(0xFFB3261E)) }
                        }
                    }
                }
            }
        }
    }
}
