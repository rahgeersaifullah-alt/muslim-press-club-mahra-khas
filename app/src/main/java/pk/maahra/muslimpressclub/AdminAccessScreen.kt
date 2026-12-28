package pk.maahra.muslimpressclub

import android.content.Context
import androidx.compose.foundation.background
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
import com.google.firebase.functions.FirebaseFunctions

private val accessAreas = listOf(
    "ممبران کا ریکارڈ دیکھنا", "ممبر شامل / ترمیم کرنا", "ممبرشپ منظوری",
    "حاضری اور QR اسکین", "مالیات اور واجبات دیکھنا", "رسید بنانا",
    "مالی ریکارڈ میں ترمیم", "انتخابات اور نتائج", "اجلاس اور نوٹس",
    "خبریں اور پریس ریلیز", "کارکردگی رپورٹس", "تمام انتظامی ترتیبات"
)

private data class RemoteAdminGrant(
    val uid: String, val email: String, val name: String,
    val permissions: List<String>, val validUntil: String
)

@Composable
fun AdminAccessScreen(context: Context, onBack: () -> Unit) {
    val functions = remember { FirebaseFunctions.getInstance() }
    var email by remember { mutableStateOf("") }
    var validUntil by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var admins by remember { mutableStateOf<List<RemoteAdminGrant>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var isSuperAdmin by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("مرکزی اجازت ناموں کا ریکارڈ لوڈ کیا جا رہا ہے…") }

    fun reloadAdmins() {
        busy = true
        functions.getHttpsCallable("listAdminGrants").call()
            .addOnSuccessListener { result ->
                val root = result.getData() as? Map<*, *>
                val rows = root?.get("admins") as? List<*> ?: emptyList<Any>()
                admins = rows.mapNotNull { item ->
                    val map = item as? Map<*, *> ?: return@mapNotNull null
                    RemoteAdminGrant(
                        uid = map["uid"] as? String ?: return@mapNotNull null,
                        email = map["email"] as? String ?: "",
                        name = map["displayName"] as? String ?: "",
                        permissions = (map["permissions"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        validUntil = map["validUntil"] as? String ?: ""
                    )
                }
                isSuperAdmin = true
                message = "مرکزی ریکارڈ تازہ ہوگیا۔"
                busy = false
            }
            .addOnFailureListener { error ->
                admins = emptyList()
                isSuperAdmin = false
                message = error.localizedMessage ?: "صرف سپر ایڈمن یہ ریکارڈ دیکھ سکتا ہے۔"
                busy = false
            }
    }

    LaunchedEffect(Unit) { reloadAdmins() }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("واپس", color = Color.White) }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("ایڈمن اجازت نامے", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("مرکزی سرور • محدود اختیارات", color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F0E9))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("محفوظ مرکزی نظام", color = Color(0xFF123D2B), fontWeight = FontWeight.Bold)
                        Text("صرف بنیادی سپر ایڈمن ایڈمن مقرر یا منسوخ کر سکتا ہے۔ اجازتیں Firebase سرور پر محفوظ ہوتی ہیں، موبائل کے مقامی ریکارڈ پر انحصار نہیں کیا جاتا۔", Modifier.fillMaxWidth().padding(top = 5.dp), color = Color(0xFF30483A), fontSize = 12.sp, textAlign = TextAlign.End)
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("نیا ایڈمن مقرر کریں", color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        OutlinedTextField(value = email, onValueChange = { email = it.trim() }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("تصدیق شدہ Google/Gmail") })
                        OutlinedTextField(value = validUntil, onValueChange = { validUntil = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("آخری تاریخ (YYYY-MM-DD)") }, supportingText = { Text("اجازت اس تاریخ کے اختتام پر ختم ہوگی۔") })
                        Text("صرف مطلوبہ شعبوں کی اجازت دیں", Modifier.fillMaxWidth().padding(top = 10.dp), color = Color(0xFF1B3027), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        accessAreas.forEach { area ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = area in selected, onCheckedChange = { checked -> if (checked) selected.add(area) else selected.remove(area) })
                                Spacer(Modifier.weight(1f))
                                Text(area, color = Color(0xFF1B3027), fontSize = 13.sp)
                            }
                        }
                        Button(enabled = isSuperAdmin && !busy, onClick = {
                            if (email.isBlank() || validUntil.isBlank() || selected.isEmpty()) {
                                message = "ای میل، آخری تاریخ اور کم از کم ایک شعبہ منتخب کریں۔"
                            } else {
                                busy = true
                                val payload = mapOf("email" to email, "permissions" to selected.toList(), "validUntil" to validUntil)
                                functions.getHttpsCallable("grantAdminAccess").call(payload)
                                    .addOnSuccessListener {
                                        email = ""; validUntil = ""; selected.clear()
                                        message = "ایڈمن کی اجازتیں مرکزی سرور پر محفوظ ہوگئیں۔"
                                        reloadAdmins()
                                    }
                                    .addOnFailureListener { error -> busy = false; message = error.localizedMessage ?: "ایڈمن مقرر نہیں ہو سکا۔" }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("ایڈمن کی اجازتیں محفوظ کریں") }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { reloadAdmins() }, enabled = !busy) { Text("تازہ کریں") }
                    Spacer(Modifier.weight(1f))
                    Text("موجودہ ایڈمن: " + admins.size, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold)
                }
            }
            items(admins, key = { it.uid }) { grant ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text(grant.name.ifBlank { grant.email }, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(grant.email, color = Color.DarkGray, fontSize = 12.sp)
                        Text("مؤثر تا: " + grant.validUntil, color = Color.DarkGray, fontSize = 12.sp)
                        Text("اجازتیں: " + grant.permissions.size, color = Color(0xFF8A6A22), fontSize = 12.sp)
                        grant.permissions.forEach { Text("• " + it, color = Color.DarkGray, fontSize = 12.sp) }
                        TextButton(enabled = isSuperAdmin && !busy, onClick = {
                            busy = true
                            functions.getHttpsCallable("revokeAdminAccess").call(mapOf("uid" to grant.uid))
                                .addOnSuccessListener { message = "ایڈمن کا اختیار منسوخ ہوگیا۔"; reloadAdmins() }
                                .addOnFailureListener { error -> busy = false; message = error.localizedMessage ?: "اختیار منسوخ نہیں ہو سکا۔" }
                        }) { Text("ایڈمن اختیار منسوخ کریں", color = Color(0xFFB3261E)) }
                    }
                }
            }
            item {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(message, Modifier.fillMaxWidth().padding(vertical = 6.dp), color = Color(0xFF123D2B), textAlign = TextAlign.End, fontSize = 12.sp)
            }
        }
    }
}