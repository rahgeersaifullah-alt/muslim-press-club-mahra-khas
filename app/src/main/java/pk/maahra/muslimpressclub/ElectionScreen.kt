package pk.maahra.muslimpressclub

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private data class ElectionCandidate(
    val id: String,
    val year: String,
    val office: String,
    val name: String,
    val memberNo: String,
    val symbol: String,
    val candidatePhotoUri: String = "",
    val symbolPhotoUri: String = ""
)

private fun readCandidates(context: Context): List<ElectionCandidate> {
    val raw = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        .getString("candidates", "[]") ?: "[]"
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            ElectionCandidate(
                o.optString("id"), o.optString("year"), o.optString("office"),
                o.optString("name"), o.optString("memberNo"), o.optString("symbol"),
                o.optString("candidatePhotoUri"), o.optString("symbolPhotoUri")
            )
        }
    } catch (_: Exception) { emptyList() }
}

/* Validate the existing store before any replacement. Old candidate rows without
   photo fields remain compatible and are upgraded only when saved normally. */
private fun writeCandidates(context: Context, list: List<ElectionCandidate>): Boolean {
    return try {
        val store = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        val oldRaw = store.getString("candidates", "[]") ?: "[]"
        JSONArray(oldRaw) // Never replace damaged existing JSON with an empty list.
        val a = JSONArray()
        list.forEach { c ->
            a.put(JSONObject()
                .put("id", c.id).put("year", c.year).put("office", c.office)
                .put("name", c.name).put("memberNo", c.memberNo).put("symbol", c.symbol)
                .put("candidatePhotoUri", c.candidatePhotoUri)
                .put("symbolPhotoUri", c.symbolPhotoUri))
        }
        store.edit().putString("candidates", a.toString()).commit()
    } catch (_: Exception) { false }
}

private fun readBallots(context: Context): Set<String> {
    val raw = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        .getString("ballots", "[]") ?: "[]"
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).map { a.optString(it) }.toSet()
    } catch (_: Exception) { emptySet() }
}

private fun isRegisteredMember(context: Context, memberNo: String): Boolean {
    val raw = context.getSharedPreferences("club_members_v2", Context.MODE_PRIVATE)
        .getString("profiles", "[]") ?: "[]"
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).any { i ->
            val fields = a.getJSONObject(i).optJSONArray("fields")
            fields != null && fields.length() > 1 &&
                fields.optString(1).trim().equals(memberNo.trim(), true)
        }
    } catch (_: Exception) { false }
}

private fun hashedBallotKey(year: String, office: String, memberNo: String): String {
    val raw = "${year.trim()}|${office.trim().lowercase()}|${memberNo.trim().lowercase()}"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

/* One synchronous transaction: one-vote marker, tally and local receipt are saved
   together. Existing keys and old vote counts are retained. */
private fun commitBallot(
    context: Context,
    ballotKey: String,
    candidateId: String,
    receiptId: String
): Boolean {
    return try {
        val store = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        val candidates = JSONArray(store.getString("candidates", "[]") ?: "[]")
        if ((0 until candidates.length()).none { candidates.getJSONObject(it).optString("id") == candidateId }) {
            return false
        }
        val existingArray = JSONArray(store.getString("ballots", "[]") ?: "[]")
        val existing = (0 until existingArray.length())
            .map { existingArray.getString(it) }.toMutableSet()
        if (existing.contains(ballotKey)) return false

        val counts = JSONObject(store.getString("vote_counts", "{}") ?: "{}")
        val nextCount = counts.optInt(candidateId, 0) + 1
        if (nextCount <= 0) return false
        counts.put(candidateId, nextCount)
        existing.add(ballotKey)
        val ballotsArray = JSONArray()
        existing.forEach { ballotsArray.put(it) }

        val receipts = JSONArray(store.getString("vote_receipts", "[]") ?: "[]")
        receipts.put(JSONObject()
            .put("receiptId", receiptId)
            .put("ballotKey", ballotKey)
            .put("candidateId", candidateId)
            .put("savedAt", System.currentTimeMillis()))

        store.edit()
            .putString("ballots", ballotsArray.toString())
            .putString("vote_counts", counts.toString())
            .putString("vote_receipts", receipts.toString())
            .commit()
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun ElectionPhoto(context: Context, uriText: String, description: String) {
    val bitmap: Bitmap? = remember(uriText) {
        if (uriText.isBlank()) null else runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = description,
            modifier = Modifier.size(76.dp),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFE8EEE9)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(if (description.contains("نشان")) "نشان" else "تصویر", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
private fun ElectionImagePicker(
    title: String,
    currentUri: String,
    onSelected: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSelected(uri.toString())
        }
    }
    OutlinedButton(
        onClick = { launcher.launch(arrayOf("image/*")) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (currentUri.isBlank()) title else "$title • تصویر منتخب ہے")
    }
}

@Composable
fun ElectionScreen(context: Context, onBack: () -> Unit) {
    val candidates = remember { mutableStateListOf<ElectionCandidate>().also { it.addAll(readCandidates(context)) } }
    val ballots = remember { mutableStateListOf<String>().also { it.addAll(readBallots(context)) } }
    var year by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()) }
    var office by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var memberNo by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var candidatePhotoUri by remember { mutableStateOf("") }
    var symbolPhotoUri by remember { mutableStateOf("") }
    var voter by remember { mutableStateOf("") }
    var selectedCandidate by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var filterYear by remember { mutableStateOf(year) }
    var filterOffice by remember { mutableStateOf("") }
    var showVoteConfirmation by remember { mutableStateOf(false) }
    var pendingReceipt by remember { mutableStateOf("") }

    val options = candidates.filter {
        it.year == filterYear.trim() && it.office.equals(filterOffice.trim(), true)
    }
    val chosenCandidate = options.firstOrNull { it.id == selectedCandidate }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                appText(LocalAppLanguage.current, "واپس", "Back"),
                color = Color.White,
                modifier = Modifier.clickable { onBack() }.padding(8.dp)
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    appText(LocalAppLanguage.current, "انتخابی نظام", "Election Management"),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    appText(LocalAppLanguage.current, "امیدوار، انتخابی نشان، ووٹنگ اور نتائج", "Candidates, symbols, voting and results"),
                    color = Color(0xFFD8B45A), fontSize = 11.sp
                )
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp)) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                appText(LocalAppLanguage.current, "امیدوار کا اندراج", "Register Candidate"),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B)
                            )
                            OutlinedTextField(year, { year = it }, label = { Text(appText(LocalAppLanguage.current, "انتخابی سال", "Election Year")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(office, { office = it }, label = { Text(appText(LocalAppLanguage.current, "عہدہ / شعبہ، مثلاً صدر یا جنرل سیکرٹری", "Office / Department, e.g. President or General Secretary")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(name, { name = it }, label = { Text(appText(LocalAppLanguage.current, "امیدوار کا نام", "Candidate Name")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(memberNo, { memberNo = it }, label = { Text(appText(LocalAppLanguage.current, "امیدوار کا ممبرشپ نمبر", "Candidate Membership Number")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(symbol, { symbol = it }, label = { Text(appText(LocalAppLanguage.current, "انتخابی نشان", "Election Symbol")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                            ElectionImagePicker("امیدوار کی تصویر منتخب کریں", candidatePhotoUri) { candidatePhotoUri = it }
                            ElectionImagePicker("انتخابی نشان کی تصویر منتخب کریں", symbolPhotoUri) { symbolPhotoUri = it }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ElectionPhoto(context, candidatePhotoUri, "امیدوار کی تصویر")
                                    Text("امیدوار", fontSize = 10.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ElectionPhoto(context, symbolPhotoUri, "انتخابی نشان کی تصویر")
                                    Text("انتخابی نشان", fontSize = 10.sp)
                                }
                            }

                            Button(
                                onClick = {
                                    when {
                                        year.isBlank() || office.isBlank() || name.isBlank() || memberNo.isBlank() || symbol.isBlank() ->
                                            message = "تمام امیدوارانہ تفصیلات درج کریں۔"
                                        !isRegisteredMember(context, memberNo) ->
                                            message = "امیدوار کا ممبرشپ نمبر ممبران کے محفوظ ریکارڈ میں موجود نہیں۔ پہلے ممبر پروفائل درج کریں۔"
                                        candidates.any { it.year == year.trim() && it.office.equals(office.trim(), true) && it.memberNo == memberNo.trim() } ->
                                            message = "یہ امیدوار اسی سال اور عہدے کے لیے پہلے سے درج ہے۔"
                                        else -> {
                                            val candidate = ElectionCandidate(
                                                System.currentTimeMillis().toString(), year.trim(), office.trim(),
                                                name.trim(), memberNo.trim(), symbol.trim(),
                                                candidatePhotoUri, symbolPhotoUri
                                            )
                                            val updated = listOf(candidate) + candidates.toList()
                                            if (writeCandidates(context, updated)) {
                                                candidates.add(0, candidate)
                                                name = ""; memberNo = ""; symbol = ""
                                                candidatePhotoUri = ""; symbolPhotoUri = ""
                                                message = "امیدوار، تصویر اور انتخابی نشان کامیابی سے محفوظ ہوگئے۔"
                                            } else {
                                                message = "امیدوار محفوظ نہیں ہوا؛ موجودہ ریکارڈ برقرار ہے۔ دوبارہ کوشش کریں۔"
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(appText(LocalAppLanguage.current, "امیدوار محفوظ کریں", "Save Candidate")) }
                        }
                    }
                }

                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                appText(LocalAppLanguage.current, "براہِ راست ووٹنگ", "Voting"),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B)
                            )
                            OutlinedTextField(filterYear, { filterYear = it }, label = { Text(appText(LocalAppLanguage.current, "انتخابی سال", "Election Year")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(filterOffice, { filterOffice = it }, label = { Text(appText(LocalAppLanguage.current, "جس عہدے پر ووٹ دینا ہے", "Office to Vote For")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(voter, { }, readOnly = true, label = { Text(appText(LocalAppLanguage.current, "QR سے تصدیق شدہ ووٹر نمبر", "QR-verified Voter Number")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                            QrAttendanceScanner(context) { payload ->
                                val scannedNumber = memberNumberFromQrPayload(context, payload).orEmpty()
                                if (scannedNumber.isBlank() || !isRegisteredMember(context, scannedNumber)) {
                                    voter = ""
                                    message = "یہ QR کوڈ کسی رجسٹرڈ ممبر کا نہیں؛ ووٹنگ فعال نہیں کی گئی۔"
                                } else {
                                    voter = scannedNumber
                                    selectedCandidate = ""
                                    message = "شناخت کی تصدیق ہوگئی۔ اب عہدہ منتخب کریں، امیدوار دیکھیں اور اپنی پسند کی تصدیق کریں۔"
                                }
                            }
                            Text(
                                "مرحلہ 1: ممبر کا QR اسکین کریں۔ مرحلہ 2: عہدہ اور امیدوار منتخب کریں۔ مرحلہ 3: ووٹ کی تصدیق کریں۔ مرحلہ 4: رسید حاصل کریں۔",
                                modifier = Modifier.fillMaxWidth(), color = Color(0xFF8A6A22), fontSize = 11.sp
                            )

                            Text(
                                appText(LocalAppLanguage.current, "امیدوار اور انتخابی نشان", "Candidates and Symbols"),
                                modifier = Modifier.fillMaxWidth(), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold
                            )
                            options.forEach { c ->
                                Card(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        .clickable { selectedCandidate = c.id },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedCandidate == c.id) Color(0xFFE4F0E7) else Color(0xFFF8FAF8)
                                    )
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = selectedCandidate == c.id, onClick = { selectedCandidate = c.id })
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                            Text(c.name, fontWeight = FontWeight.Bold)
                                            Text("عہدہ: ${c.office} • ممبرشپ: ${c.memberNo}", fontSize = 10.sp, color = Color.Gray)
                                            Text("انتخابی نشان: ${c.symbol}", fontSize = 11.sp, color = Color(0xFF8A6A22))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            ElectionPhoto(context, c.candidatePhotoUri, "امیدوار کی تصویر")
                                            Text("امیدوار", fontSize = 9.sp)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            ElectionPhoto(context, c.symbolPhotoUri, "انتخابی نشان کی تصویر")
                                            Text("نشان", fontSize = 9.sp)
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val legacyKey = "${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}"
                                    val ballotKey = hashedBallotKey(filterYear, filterOffice, voter)
                                    when {
                                        voter.isBlank() -> message = "پہلے ووٹر کا QR اسکین کرکے شناخت کی تصدیق کریں۔"
                                        !isRegisteredMember(context, voter) -> message = "یہ ممبرشپ نمبر ممبران کے ریکارڈ میں نہیں ملا؛ ووٹ محفوظ نہیں کیا گیا۔"
                                        options.isEmpty() -> message = "اس سال اور عہدے کے امیدوار پہلے درج کریں۔"
                                        chosenCandidate == null -> message = "براہِ کرم امیدوار منتخب کریں۔"
                                        ballots.contains(ballotKey) || ballots.contains(legacyKey) ->
                                            message = "اس ووٹر کا اس عہدے کے لیے ووٹ پہلے درج ہو چکا ہے۔"
                                        else -> showVoteConfirmation = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(appText(LocalAppLanguage.current, "ووٹ کی تصدیق اور جمع کریں", "Review and Submit Vote")) }

                            Text(
                                "ووٹ صرف آپ کی آخری تصدیق کے بعد محفوظ ہوگا۔ QR اسکین خود ووٹ نہیں ڈالتا۔",
                                color = Color(0xFF8A5A12), fontSize = 11.sp
                            )
                        }
                    }
                }

                item {
                    Text(
                        appText(LocalAppLanguage.current, "انتخابی نتائج اور امیدواروں کی تاریخ", "Election Results and Candidate History"),
                        modifier = Modifier.fillMaxWidth(), fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, color = Color(0xFF123D2B)
                    )
                }
                items(candidates.sortedWith(compareByDescending<ElectionCandidate> { it.year }.thenBy { it.office })) { c ->
                    val votes = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
                        .getString("vote_counts", "{}")?.let {
                            try { JSONObject(it).optInt(c.id, 0) } catch (_: Exception) { 0 }
                        } ?: 0
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("${c.year} • ${c.office}", color = Color(0xFF8A6A22), fontSize = 12.sp)
                                Text(c.name, color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("ممبرشپ: ${c.memberNo} • نشان: ${c.symbol} • ووٹ: $votes", fontSize = 11.sp)
                            }
                            ElectionPhoto(context, c.candidatePhotoUri, "امیدوار کی تصویر")
                            Spacer(Modifier.width(6.dp))
                            ElectionPhoto(context, c.symbolPhotoUri, "انتخابی نشان کی تصویر")
                        }
                    }
                }
            }
            if (message.isNotBlank()) {
                Text(message, color = Color(0xFF123D2B), fontSize = 12.sp)
            }
        }
    }

    if (showVoteConfirmation && chosenCandidate != null) {
        AlertDialog(
            onDismissRequest = { showVoteConfirmation = false },
            title = { Text("ووٹ کی آخری تصدیق") },
            text = {
                Column(horizontalAlignment = Alignment.End) {
                    Text("آپ اس امیدوار کو ووٹ دینا چاہتے ہیں؟")
                    Spacer(Modifier.height(8.dp))
                    Text(chosenCandidate.name, fontWeight = FontWeight.Bold)
                    Text("عہدہ: ${chosenCandidate.office}")
                    Text("انتخابی نشان: ${chosenCandidate.symbol}")
                    Text("ایک بار محفوظ ہونے کے بعد اسی عہدے کے لیے ووٹ تبدیل نہیں ہوگا۔")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showVoteConfirmation = false
                    val ballotKey = hashedBallotKey(filterYear, filterOffice, voter)
                    val legacyKey = "${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}"
                    if (ballots.contains(ballotKey) || ballots.contains(legacyKey)) {
                        message = "اس ووٹر کا ووٹ پہلے ہی درج ہوچکا ہے۔"
                    } else {
                        val receiptId = "MPC-${System.currentTimeMillis()}"
                        if (commitBallot(context, ballotKey, chosenCandidate.id, receiptId)) {
                            ballots.add(ballotKey)
                            pendingReceipt = receiptId
                            message = "ووٹ کامیابی سے محفوظ ہوگیا۔ آپ کی رسید: $receiptId"
                            selectedCandidate = ""
                            voter = ""
                        } else {
                            message = "ووٹ محفوظ نہیں ہوسکا؛ ریکارڈ تبدیل نہیں کیا گیا۔ دوبارہ کوشش کریں یا منتظم سے رابطہ کریں۔"
                        }
                    }
                }) { Text("تصدیق کریں اور ووٹ محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { showVoteConfirmation = false }) { Text("واپس جائیں") }
            }
        )
    }

    if (pendingReceipt.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { pendingReceipt = "" },
            title = { Text("ووٹ محفوظ ہوگیا") },
            text = { Text("آپ کی ووٹنگ رسید نمبر: $pendingReceipt") },
            confirmButton = {
                TextButton(onClick = { pendingReceipt = "" }) { Text("ٹھیک ہے") }
            }
        )
    }
}
