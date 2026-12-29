package pk.maahra.muslimpressclub

import android.content.Context
import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import java.util.Calendar
import java.util.UUID

private data class CentralCandidate(
    val id: String,
    val year: String,
    val office: String,
    val name: String,
    val symbol: String,
    val photo: String = "",
    val symbolPhoto: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CentralElectionScreen(context: Context, onBack: () -> Unit) {
    val functions = remember { FirebaseFunctions.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }
    val yearNow = Calendar.getInstance().get(Calendar.YEAR).toString()
    var year by remember { mutableStateOf(yearNow) }
    var office by remember { mutableStateOf("") }
    var candidateName by remember { mutableStateOf("") }
    var candidateMemberNo by remember { mutableStateOf("") }
    var candidateSymbol by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<CentralCandidate>>(emptyList()) }
    var selectedId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("NOT_CONFIGURED") }
    var voterMemberNo by remember { mutableStateOf("") }
    var voterUid by remember { mutableStateOf("") }
    var personalEnrolled by remember { mutableStateOf(false) }
    var personalMemberNo by remember { mutableStateOf("") }
    var currentUid by remember { mutableStateOf("") }
    var manager by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var resultsText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("personal") }

    fun fail(prefix: String, error: Exception) {
        loading = false
        message = "$prefix: ${error.localizedMessage ?: "نامعلوم خرابی"}"
    }
    fun loadContest() {
        if (office.isBlank() || year.length != 4) return
        loading = true
        functions.getHttpsCallable("getElectionStatus")
            .call(hashMapOf("year" to year, "office" to office))
            .addOnSuccessListener { result ->
                val data = result.getData() as? Map<*, *>
                status = data?.get("status") as? String ?: "NOT_CONFIGURED"
                functions.getHttpsCallable("getElectionCandidates")
                    .call(hashMapOf("year" to year, "office" to office))
                    .addOnSuccessListener { response ->
                        val payload = response.getData() as? Map<*, *>
                        val list = payload?.get("candidates") as? List<*> ?: emptyList<Any>()
                        candidates = list.mapNotNull { row ->
                            val m = row as? Map<*, *> ?: return@mapNotNull null
                            CentralCandidate(
                                id = m["id"] as? String ?: return@mapNotNull null,
                                year = m["year"] as? String ?: year,
                                office = m["office"] as? String ?: office,
                                name = m["name"] as? String ?: "",
                                symbol = m["symbol"] as? String ?: "",
                                photo = m["candidatePhotoUri"] as? String ?: "",
                                symbolPhoto = m["symbolPhotoUri"] as? String ?: ""
                            )
                        }
                        loading = false
                        message = "مرکزی سرور سے امیدواروں کی فہرست تازہ ہوگئی۔"
                    }.addOnFailureListener { fail("امیدوار لوڈ نہیں ہوئے", it) }
            }.addOnFailureListener { fail("انتخابی حالت حاصل نہیں ہوئی", it) }
    }

    LaunchedEffect(Unit) {
        val user = auth.currentUser
        if (user == null) {
            message = "انتخابات کے لیے پہلے Google اکاؤنٹ سے لاگ اِن کریں۔"
        } else {
            currentUid = user.uid
            user.getIdToken(true).addOnSuccessListener { token ->
                val claims = token.claims
                val role = claims["role"] as? String
                val permissions = claims["permissions"] as? List<*>
                manager = role == "SUPER_ADMIN" ||
                    (role == "ADMIN" && permissions?.contains("انتخابات اور نتائج") == true)
                functions.getHttpsCallable("getMyElectionVoterStatus").call()
                    .addOnSuccessListener { result ->
                        val data = result.getData() as? Map<*, *>
                        personalEnrolled = data?.get("enrolled") == true
                        personalMemberNo = data?.get("memberNo") as? String ?: ""
                    }.addOnFailureListener { message = "ووٹر اکاؤنٹ کی تصدیق نہیں ہوسکی: ${it.localizedMessage}" }
            }.addOnFailureListener { message = "اکاؤنٹ کی اجازتیں حاصل نہیں ہوئیں: ${it.localizedMessage}" }
        }
    }

    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFFE7EEE9), Color(0xFFF8F9F7), Color(0xFFE7EEE9)))
        )
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF0B3525)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("واپس", color = Color.White) }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("مرکزی انتخابی نظام", color = Color.White, fontSize = 20.sp)
                Text("مسلم پریس کلب ماہڑہ خاص", color = Color(0xFFD8B45A), fontSize = 12.sp)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("انتخاب منتخب کریں", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, label = { Text("انتخابی سال") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(office, { office = it }, label = { Text("عہدہ / نشست") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(onClick = { loadContest() }, enabled = !loading && year.length == 4 && office.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text(if (loading) "سرور سے رابطہ جاری ہے…" else "مرکزی انتخاب لوڈ کریں")
                        }
                        Text(
                            when (status) {
                                "OPEN" -> "ووٹنگ جاری ہے"
                                "CLOSED" -> "ووٹنگ بند ہے"
                                else -> "اس عہدے کا انتخاب ابھی سرور پر ترتیب نہیں دیا گیا"
                            },
                            color = if (status == "OPEN") Color(0xFF237447) else Color(0xFFB3261E)
                        )
                        if (manager) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        loading = true
                                        val next = if (status == "OPEN") "CLOSED" else "OPEN"
                                        functions.getHttpsCallable("setElectionStatus")
                                            .call(hashMapOf("year" to year, "office" to office, "status" to next))
                                            .addOnSuccessListener {
                                                status = next; loading = false
                                                message = if (next == "OPEN") "مرکزی ووٹنگ کھول دی گئی۔" else "مرکزی ووٹنگ بند کردی گئی۔"
                                            }.addOnFailureListener { fail("حالت تبدیل نہیں ہوئی", it) }
                                    },
                                    enabled = !loading && office.isNotBlank() && year.length == 4,
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (status == "OPEN") "ووٹنگ بند کریں" else "ووٹنگ کھولیں") }
                                OutlinedButton(onClick = { loadContest() }, enabled = !loading, modifier = Modifier.weight(1f)) { Text("تازہ کریں") }
                            }
                        }
                    }
                }
            }
            if (manager) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                            Text("ممبر کی انتخابی تصدیق", style = MaterialTheme.typography.titleMedium)
                            Text("ممبر کا اصل کارڈ / شناخت دیکھ کر ہی اس کا Firebase UID اور ممبرشپ نمبر درج کریں۔", color = Color(0xFF8A6A22), fontSize = 11.sp)
                            OutlinedTextField(voterUid, { voterUid = it }, label = { Text("ممبر کا Firebase UID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(voterMemberNo, { voterMemberNo = it }, label = { Text("ممبرشپ نمبر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(
                                onClick = {
                                    loading = true
                                    functions.getHttpsCallable("enrollElectionVoter")
                                        .call(hashMapOf("uid" to voterUid.trim(), "memberNo" to voterMemberNo.trim()))
                                        .addOnSuccessListener {
                                            loading = false; voterUid = ""; voterMemberNo = ""
                                            message = "ممبر کی انتخابی شناخت مرکزی سرور پر تصدیق کے ساتھ منسلک ہوگئی۔"
                                        }.addOnFailureListener { fail("ممبر کی تصدیق ناکام", it) }
                                },
                                enabled = !loading && voterUid.isNotBlank() && voterMemberNo.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("ووٹر کی تصدیق اور اندراج") }
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                            Text("امیدوار کا مرکزی اندراج", style = MaterialTheme.typography.titleMedium)
                            var candidateYear by remember(year) { mutableStateOf(year) }
                            var candidateOffice by remember(office) { mutableStateOf(office) }
                            OutlinedTextField(candidateYear, { candidateYear = it.filter(Char::isDigit).take(4) }, label = { Text("انتخابی سال") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(candidateOffice, { candidateOffice = it }, label = { Text("عہدہ") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(candidateName, { candidateName = it }, label = { Text("امیدوار کا نام") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(candidateMemberNo, { candidateMemberNo = it }, label = { Text("امیدوار کا ممبرشپ نمبر") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(candidateSymbol, { candidateSymbol = it }, label = { Text("انتخابی نشان") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    loading = true
                                    val id = UUID.randomUUID().toString()
                                    functions.getHttpsCallable("saveElectionCandidate").call(
                                        hashMapOf(
                                            "id" to id, "year" to candidateYear, "office" to candidateOffice,
                                            "name" to candidateName, "memberNo" to candidateMemberNo,
                                            "symbol" to candidateSymbol, "candidatePhotoUri" to "",
                                            "symbolPhotoUri" to ""
                                        )
                                    ).addOnSuccessListener {
                                        candidateName = ""; candidateMemberNo = ""; candidateSymbol = ""
                                        loading = false; message = "امیدوار مرکزی سرور پر محفوظ ہوگیا۔"
                                        year = candidateYear; office = candidateOffice; loadContest()
                                    }.addOnFailureListener { fail("امیدوار محفوظ نہیں ہوا", it) }
                                },
                                enabled = !loading && candidateYear.length == 4 && candidateOffice.isNotBlank() &&
                                    candidateName.isNotBlank() && candidateMemberNo.isNotBlank() && candidateSymbol.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("امیدوار محفوظ کریں") }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                        Text("ووٹ ڈالنے کا طریقہ", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = mode == "personal", onClick = { mode = "personal" }, label = { Text("ذاتی موبائل") })
                            if (manager) FilterChip(selected = mode == "booth", onClick = { mode = "booth" }, label = { Text("پولنگ بوتھ") })
                        }
                        if (mode == "personal") {
                            Text(if (personalEnrolled) "تصدیق شدہ ممبرشپ: $personalMemberNo" else "آپ کا اکاؤنٹ ابھی انتخابی ووٹر لسٹ میں شامل نہیں۔ انتظامیہ سے تصدیق کروائیں۔", color = if (personalEnrolled) Color(0xFF237447) else Color(0xFF8A6A22))
                            Text("آپ کا اکاؤنٹ UID: $currentUid", fontSize = 10.sp, color = Color.Gray)
                            OutlinedButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Firebase UID", currentUid))
                                message = "آپ کا UID کاپی ہوگیا؛ اسے انتخابی منتظم کو بھیجیں۔"
                            }, enabled = currentUid.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("اپنا UID کاپی کریں") }
                            TextButton(onClick = {
                                loading = true
                                functions.getHttpsCallable("getMyElectionVoterStatus").call()
                                    .addOnSuccessListener { result ->
                                        val data = result.getData() as? Map<*, *>
                                        personalEnrolled = data?.get("enrolled") == true
                                        personalMemberNo = data?.get("memberNo") as? String ?: ""
                                        loading = false
                                        message = if (personalEnrolled) "آپ کی ووٹر شناخت تصدیق شدہ ہے۔" else "آپ کی ووٹر شناخت ابھی تصدیق شدہ نہیں۔"
                                    }.addOnFailureListener { fail("ووٹر حیثیت حاصل نہیں ہوئی", it) }
                            }, enabled = !loading) { Text("ووٹر حیثیت دوبارہ چیک کریں") }
                        } else {
                            Text("پولنگ بوتھ پر اصل ممبر کارڈ / شناخت کی بالمشافہ تصدیق کے بعد QR اسکین کریں۔", color = Color(0xFF8A6A22), fontSize = 11.sp)
                            QrAttendanceScanner(context) { payload ->
                                val prefix = "MPCMK:1:"
                                val number = if (payload.startsWith(prefix)) payload.removePrefix(prefix).trim() else ""
                                if (number.isBlank()) message = "یہ کلب ممبر کا درست QR نہیں۔"
                                else { voterMemberNo = number; message = "QR پڑھ لیا گیا؛ اصل ممبر کارڈ کی تصدیق لازمی ہے۔" }
                            }
                            if (voterMemberNo.isNotBlank()) Text("بوتھ ووٹر: $voterMemberNo", color = Color(0xFF237447))
                        }
                    }
                }
            }
            item {
                Text("امیدوار اور خفیہ بیلٹ", style = MaterialTheme.typography.titleMedium)
            }
            if (candidates.isEmpty()) {
                item { Text("مرکزی سرور سے امیدوار لوڈ کرنے کے لیے سال اور عہدہ درج کرکے انتخاب لوڈ کریں۔", color = Color.Gray) }
            } else {
                items(candidates, key = { it.id }) { candidate ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedId == candidate.id, onClick = { selectedId = candidate.id }, enabled = status == "OPEN")
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(candidate.name, style = MaterialTheme.typography.titleMedium)
                                Text("نشان: ${candidate.symbol}", color = Color(0xFF8A6A22))
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        loading = true
                        val args = hashMapOf<String, Any>(
                            "year" to year, "office" to office, "candidateId" to selectedId,
                            "mode" to mode
                        )
                        if (mode == "booth") args["memberNo"] = voterMemberNo
                        functions.getHttpsCallable("castElectionBallot").call(args)
                            .addOnSuccessListener {
                                loading = false; selectedId = ""
                                message = "ووٹ مرکزی سرور پر محفوظ ہوگیا۔ اس ممبر کا اس عہدے پر دوبارہ ووٹ قبول نہیں ہوگا۔"
                                if (mode == "booth") voterMemberNo = ""
                            }.addOnFailureListener { fail("ووٹ محفوظ نہیں ہوا", it) }
                    },
                    enabled = !loading && status == "OPEN" && selectedId.isNotBlank() && office.isNotBlank() &&
                        (if (mode == "personal") personalEnrolled else manager && voterMemberNo.isNotBlank()),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (loading) "عمل جاری ہے…" else "ووٹ کی تصدیق اور جمع کریں") }
            }
            if (manager) {
                item {
                    OutlinedButton(
                        onClick = {
                            loading = true
                            functions.getHttpsCallable("getElectionResults").call(hashMapOf("year" to year, "office" to office))
                                .addOnSuccessListener { result ->
                                    val data = result.getData() as? Map<*, *>
                                    val rows = data?.get("results") as? List<*> ?: emptyList<Any>()
                                    resultsText = rows.joinToString("\n") { row ->
                                        val m = row as? Map<*, *> ?: emptyMap<Any, Any>()
                                        "${m["name"] ?: ""} — ${m["symbol"] ?: ""} — ${m["votes"] ?: 0} ووٹ"
                                    }
                                    loading = false
                                    message = if (resultsText.isBlank()) "نتائج میں ابھی کوئی امیدوار نہیں۔" else "مرکزی نتائج حاصل ہوگئے۔"
                                }.addOnFailureListener { fail("نتائج دستیاب نہیں", it) }
                        },
                        enabled = !loading && status == "CLOSED" && office.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("بند انتخاب کے مرکزی نتائج دیکھیں") }
                }
                if (resultsText.isNotBlank()) item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                            Text("سرکاری نتائج", style = MaterialTheme.typography.titleMedium)
                            Text(resultsText, modifier = Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    shareElectionReport(context, year, office, resultsText.lines(), pdf = true)
                                }, modifier = Modifier.weight(1f)) { Text("PDF رپورٹ") }
                                OutlinedButton(onClick = {
                                    shareElectionReport(context, year, office, resultsText.lines(), pdf = false)
                                }, modifier = Modifier.weight(1f)) { Text("JPG رپورٹ") }
                            }
                        }
                    }
                }
            }
            if (message.isNotBlank()) item { Text(message, color = Color(0xFF174D34), fontSize = 12.sp) }
        }
    }
}
