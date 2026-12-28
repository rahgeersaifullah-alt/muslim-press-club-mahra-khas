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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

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

private data class ElectionSymbol(val glyph: String, val title: String)

private val electionSymbols = listOf(
    ElectionSymbol("🌹","گلاب کا پھول"), ElectionSymbol("🌻","سورج مکھی"), ElectionSymbol("🌷","ٹیولپ"),
    ElectionSymbol("🌳","درخت"), ElectionSymbol("🌴","کھجور کا درخت"), ElectionSymbol("🍀","شبدر"),
    ElectionSymbol("🌾","گندم"), ElectionSymbol("🌽","مکئی"), ElectionSymbol("🍎","سیب"),
    ElectionSymbol("🍇","انگور"), ElectionSymbol("🍉","تربوز"), ElectionSymbol("🥭","آم"),
    ElectionSymbol("⭐","ستارہ"), ElectionSymbol("🌙","چاند"), ElectionSymbol("☀️","سورج"),
    ElectionSymbol("🌈","قوسِ قزح"), ElectionSymbol("🕊️","کبوتر"), ElectionSymbol("🦅","عقاب"),
    ElectionSymbol("🦁","شیر"), ElectionSymbol("🐅","چیتا"), ElectionSymbol("🐎","گھوڑا"),
    ElectionSymbol("🐘","ہاتھی"), ElectionSymbol("🐪","اونٹ"), ElectionSymbol("🐟","مچھلی"),
    ElectionSymbol("🦋","تتلی"), ElectionSymbol("🐝","شہد کی مکھی"), ElectionSymbol("🕊","امن کا نشان"),
    ElectionSymbol("📚","کتاب"), ElectionSymbol("✒️","قلم"), ElectionSymbol("🖊️","بال پوائنٹ"),
    ElectionSymbol("🖋️","فاؤنٹین پین"), ElectionSymbol("🔔","گھنٹی"), ElectionSymbol("🕰️","گھڑی"),
    ElectionSymbol("🔑","چابی"), ElectionSymbol("🪔","چراغ"), ElectionSymbol("💡","بلب"),
    ElectionSymbol("⚖️","ترازو"), ElectionSymbol("🏆","کپ"), ElectionSymbol("🥇","تمغہ"),
    ElectionSymbol("🚲","سائیکل"), ElectionSymbol("🚜","ٹریکٹر"), ElectionSymbol("🚗","گاڑی"),
    ElectionSymbol("🏠","مکان"), ElectionSymbol("🏡","گھر"), ElectionSymbol("🌉","پل"),
    ElectionSymbol("⚽","فٹ بال"), ElectionSymbol("🏏","کرکٹ بیٹ"), ElectionSymbol("🎾","ٹینس بال"),
    ElectionSymbol("🪁","پتنگ"), ElectionSymbol("☂️","چھتری"), ElectionSymbol("🧭","قطب نما"),
    ElectionSymbol("🛡️","ڈھال"), ElectionSymbol("🤝","اتحاد"), ElectionSymbol("❤️","دل"),
    ElectionSymbol("💧","پانی کا قطرہ"), ElectionSymbol("🔥","شعلہ"), ElectionSymbol("🪜","سیڑھی"),
    ElectionSymbol("🪑","کرسی"), ElectionSymbol("🧱","اینٹ"), ElectionSymbol("🔨","ہتھوڑا")
)

private val electionOffices = listOf(
    "سرپرست", "صدر", "سینئر نائب صدر", "نائب صدر", "جنرل سیکرٹری", "جوائنٹ سیکرٹری",
    "فنانس سیکرٹری", "سیکرٹری اطلاعات", "سیکرٹری نشر و اشاعت", "سیکرٹری رابطہ",
    "سیکرٹری تنظیم", "سیکرٹری تربیت", "سیکرٹری فلاح و بہبود", "سیکرٹری سوشل میڈیا",
    "قانونی مشیر", "آفس سیکرٹری", "مجلس عاملہ رکن", "ایگزیکٹو ممبر"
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

/* Preserve the old candidate schema and refuse to overwrite damaged JSON. */
private fun writeCandidates(context: Context, list: List<ElectionCandidate>): Boolean {
    return try {
        val store = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        JSONArray(store.getString("candidates", "[]") ?: "[]")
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

private fun memberNumberFromQrPayload(payload: String): String? {
    // MemberQrTools.kt creates member QR payloads in the MPCMK:1:<membership-number> format.
    val prefix = "MPCMK:1:"
    if (!payload.startsWith(prefix)) return null
    val memberNo = payload.removePrefix(prefix).trim()
    return memberNo.takeIf { it.isNotBlank() && it.length <= 64 && it.none { ch -> ch.isWhitespace() } }
}

private fun hashedBallotKey(year: String, office: String, memberNo: String): String {
    val raw = "${year.trim()}|${office.trim().lowercase()}|${memberNo.trim().lowercase()}"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

private fun commitBallot(context: Context, ballotKey: String, candidateId: String, expectedYear: String, expectedOffice: String, receiptId: String): Boolean {
    return try {
        val store = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        val candidates = JSONArray(store.getString("candidates", "[]") ?: "[]")
        if ((0 until candidates.length()).none { i -> val c = candidates.getJSONObject(i); c.optString("id") == candidateId && c.optString("year") == expectedYear && c.optString("office").equals(expectedOffice, true) }) return false
        val existingArray = JSONArray(store.getString("ballots", "[]") ?: "[]")
        val existing = (0 until existingArray.length()).map { existingArray.getString(it) }.toMutableSet()
        if (existing.contains(ballotKey)) return false
        val counts = JSONObject(store.getString("vote_counts", "{}") ?: "{}")
        val nextCount = counts.optInt(candidateId, 0) + 1
        if (nextCount <= 0) return false
        counts.put(candidateId, nextCount)
        existing.add(ballotKey)
        val ballotArray = JSONArray().also { a -> existing.forEach { a.put(it) } }
        val receipts = JSONArray(store.getString("vote_receipts", "[]") ?: "[]")
        // Do not link the voter-office ledger key to the selected candidate in the receipt.
        // The hashed voter/office key remains separate and is used only to prevent repeat voting.
        receipts.put(JSONObject().put("receiptId", receiptId)
            .put("candidateId", candidateId).put("savedAt", System.currentTimeMillis()))
        store.edit().putString("ballots", ballotArray.toString())
            .putString("vote_counts", counts.toString())
            .putString("vote_receipts", receipts.toString()).commit()
    } catch (_: Exception) { false }
}

private fun electionQrBitmap(payload: String, size: Int = 360): Bitmap {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
        for (x in 0 until size) for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
}

@Composable
private fun ElectionQr(candidateId: String) {
    val bitmap = remember(candidateId) { electionQrBitmap("MPC-CANDIDATE:1:$candidateId") }
    Image(bitmap.asImageBitmap(), contentDescription = "امیدوار کا QR کوڈ", modifier = Modifier.size(84.dp))
}

@Composable
private fun ElectionPhoto(context: Context, uriText: String, description: String, size: androidx.compose.ui.unit.Dp = 76.dp) {
    val bitmap: Bitmap? = remember(uriText) {
        if (uriText.isBlank()) null else runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = description, modifier = Modifier.size(size), contentScale = ContentScale.Crop)
    } else {
        Surface(modifier = Modifier.size(size), shape = RoundedCornerShape(10.dp), color = Color(0xFFE8EEE9)) {
            Box(contentAlignment = Alignment.Center) {
                Text(if (description.contains("نشان")) "نشان" else "تصویر", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
private fun ElectionImagePicker(title: String, currentUri: String, onSelected: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onSelected(uri.toString())
        }
    }
    OutlinedButton(onClick = { launcher.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
        Text(if (currentUri.isBlank()) title else "$title • تصویر منتخب ہے")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElectionScreen(context: Context, onBack: () -> Unit) {
    val candidates = remember { mutableStateListOf<ElectionCandidate>().also { it.addAll(readCandidates(context)) } }
    val ballots = remember { mutableStateListOf<String>().also { it.addAll(readBallots(context)) } }
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    val yearChoices = (thisYear - 1..thisYear + 8).map { it.toString() }
    var year by remember { mutableStateOf(thisYear.toString()) }
    var office by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var memberNo by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var candidatePhotoUri by remember { mutableStateOf("") }
    var symbolPhotoUri by remember { mutableStateOf("") }
    var voter by remember { mutableStateOf("") }
    var selectedCandidate by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var filterYear by remember { mutableStateOf(thisYear.toString()) }
    var filterOffice by remember { mutableStateOf("") }
    var showVoteConfirmation by remember { mutableStateOf(false) }
    var pendingReceipt by remember { mutableStateOf("") }
    var showSymbolCatalog by remember { mutableStateOf(false) }
    var officeMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var voteOfficeMenu by remember { mutableStateOf(false) }
    var voteYearMenu by remember { mutableStateOf(false) }
    var canManageElection by remember { mutableStateOf(false) }
    var electionStatus by remember(filterYear) { mutableStateOf(context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE).getString("status_$filterYear", "OPEN") ?: "OPEN") }

    LaunchedEffect(Unit) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user?.email.equals("rahgeersaifullah@gmail.com", true) && user?.isEmailVerified == true) canManageElection = true
        user?.getIdToken(true)?.addOnSuccessListener { token ->
            val role = token.claims["role"] as? String
            val permissions = token.claims["permissions"] as? List<*>
            if (role == "SUPER_ADMIN" || (role == "ADMIN" && permissions?.contains("انتخابات اور نتائج") == true)) canManageElection = true
        }
    }

    val options = candidates.filter { it.year == filterYear.trim() && it.office.equals(filterOffice.trim(), true) }
    val chosenCandidate = options.firstOrNull { it.id == selectedCandidate }
    val availableOffices = candidates.filter { it.year == filterYear.trim() }.map { it.office }.distinct().sorted()
    val voterBallotKey = if (voter.isBlank() || filterOffice.isBlank()) "" else hashedBallotKey(filterYear, filterOffice, voter)
    val hasVotedForOffice = voterBallotKey.isNotBlank() && (
        ballots.contains(voterBallotKey) ||
        ballots.contains("${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}")
    )

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE7EEE9), Color(0xFFF7F8F6), Color(0xFFE6ECE8))))) {
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF09291E), Color(0xFF176044), Color(0xFF09291E)))).shadow(12.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("واپس", color = Color.White,
                modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("انتخابی نظام",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("امیدوار • انتخابی نشان • علیحدہ بیلٹ • نتائج", color = Color(0xFFD8B45A), fontSize = 11.sp)
            }
        }

        Column(Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Card(Modifier.fillMaxWidth().shadow(9.dp, RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8E4DC)), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                            Text("امیدوار کا اندراج / Candidate Registration", fontSize = 18.sp,
                                fontWeight = FontWeight.Bold, color = Color(0xFF123D2B))
                            ExposedDropdownMenuBox(expanded = yearMenu, onExpandedChange = { yearMenu = it }, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("انتخابی سال (منتخب کریں یا لکھیں)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearMenu) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
                                ExposedDropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                                    yearChoices.forEach { y -> DropdownMenuItem(text = { Text(y) }, onClick = { year = y; yearMenu = false }) }
                                }
                            }
                            ExposedDropdownMenuBox(expanded = officeMenu, onExpandedChange = { officeMenu = it }, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = office, onValueChange = { office = it }, label = { Text("عہدہ / شعبہ منتخب کریں یا نیا لکھیں") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = officeMenu) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
                                ExposedDropdownMenu(expanded = officeMenu, onDismissRequest = { officeMenu = false }) {
                                    electionOffices.forEach { post -> DropdownMenuItem(text = { Text(post) }, onClick = { office = post; officeMenu = false }) }
                                }
                            }
                            OutlinedTextField(name, { name = it }, label = { Text("امیدوار کا پورا نام") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(memberNo, { memberNo = it }, label = { Text("امیدوار کا ممبرشپ نمبر") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(symbol, { symbol = it }, label = { Text("منتخب انتخابی نشان") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedButton(onClick = { showSymbolCatalog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("انتخابی نشان کی فہرست کھولیں • کم از کم 60 نشان")
                            }
                            if (symbol.isNotBlank()) {
                                Text("منتخب نشان: $symbol", modifier = Modifier.fillMaxWidth(), color = Color(0xFF8A6A22), fontSize = 15.sp)
                            }
                            ElectionImagePicker("امیدوار کی تصویر منتخب کریں", candidatePhotoUri) { candidatePhotoUri = it }
                            ElectionImagePicker("انتخابی نشان کی اپنی تصویر منتخب کریں", symbolPhotoUri) { symbolPhotoUri = it }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ElectionPhoto(context, candidatePhotoUri, "امیدوار کی تصویر")
                                    Text("امیدوار", fontSize = 10.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ElectionPhoto(context, symbolPhotoUri, "انتخابی نشان کی تصویر")
                                    Text("نشان", fontSize = 10.sp)
                                }
                            }
                            Button(onClick = {
                                when {
                                    year.isBlank() || office.isBlank() || name.isBlank() || memberNo.isBlank() || symbol.isBlank() ->
                                        message = "سال، عہدہ، نام، ممبرشپ نمبر اور انتخابی نشان لازمی ہیں۔"
                                    !isRegisteredMember(context, memberNo) ->
                                        message = "امیدوار کا ممبرشپ نمبر محفوظ ممبر ریکارڈ میں موجود نہیں۔"
                                    candidates.any { it.year == year.trim() && it.office.equals(office.trim(), true) && it.memberNo.equals(memberNo.trim(), true) } ->
                                        message = "یہ امیدوار اس سال اور عہدے کے لیے پہلے سے درج ہے۔"
                                    else -> {
                                        val c = ElectionCandidate(System.currentTimeMillis().toString(), year.trim(), office.trim(),
                                            name.trim(), memberNo.trim(), symbol.trim(), candidatePhotoUri, symbolPhotoUri)
                                        if (writeCandidates(context, listOf(c) + candidates.toList())) {
                                            candidates.add(0, c)
                                            name = ""; memberNo = ""; symbol = ""; candidatePhotoUri = ""; symbolPhotoUri = ""
                                            message = "امیدوار محفوظ ہوگیا؛ اس کا QR کوڈ امیدوار کے کارڈ پر بن گیا ہے۔"
                                        } else message = "محفوظ نہیں ہوا؛ موجودہ ریکارڈ برقرار ہے۔"
                                    }
                                }
                            }, modifier = Modifier.fillMaxWidth(), enabled = canManageElection) { Text("امیدوار محفوظ کریں") }
                            if (!canManageElection) Text("امیدواروں کا اندراج صرف مجاز انتخابی منتظم کر سکتا ہے۔", color = Color(0xFF9A4D18), fontSize = 11.sp)
                        }
                    }
                }

                item {
                    Card(Modifier.fillMaxWidth().shadow(9.dp, RoundedCornerShape(20.dp)), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8E4DC)), elevation = CardDefaults.cardElevation(defaultElevation = 8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                            Text("خفیہ بیلٹ پیپر • ہر عہدے کا الگ ووٹ", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B))
                            Text("SECRET BALLOT • آپ کا انتخاب خفیہ رکھا جائے گا", fontSize = 10.sp, color = Color(0xFF8A6A22))
                            Divider(color = Color(0xFFD8B45A), thickness = 1.dp)
                            Surface(color = if (electionStatus == "OPEN") Color(0xFFE8F4EB) else Color(0xFFFFE9E6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.End) {
                                    Text(if (electionStatus == "OPEN") "ووٹنگ کی حالت: جاری ہے" else "ووٹنگ بند ہے • نتائج ظاہر کیے جا سکتے ہیں", color = if (electionStatus == "OPEN") Color(0xFF237447) else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                                    if (canManageElection) TextButton(onClick = {
                                        val next = if (electionStatus == "OPEN") "CLOSED" else "OPEN"
                                        val saved = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE).edit().putString("status_$filterYear", next).commit()
                                        if (saved) { electionStatus = next; message = if (next == "CLOSED") "اس موبائل پر اس سال کی ووٹنگ بند کر دی گئی۔" else "اس موبائل پر ووٹنگ دوبارہ کھول دی گئی۔" }
                                        else message = "ووٹنگ کی حالت محفوظ نہیں ہو سکی۔"
                                    }) { Text(if (electionStatus == "OPEN") "ووٹنگ بند کریں" else "ووٹنگ دوبارہ کھولیں") }
                                    Text("یہ حالت فی الحال اسی موبائل میں محفوظ ہے؛ تمام موبائلوں کے لیے مرکزی انتخابی سرور ابھی درکار ہے۔", color = Color.Gray, fontSize = 10.sp)
                                }
                            }
                            ExposedDropdownMenuBox(expanded = voteYearMenu, onExpandedChange = { voteYearMenu = it }, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = filterYear, onValueChange = { filterYear = it; filterOffice = ""; selectedCandidate = "" },
                                    label = { Text("ووٹنگ کا انتخابی سال") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voteYearMenu) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
                                ExposedDropdownMenu(expanded = voteYearMenu, onDismissRequest = { voteYearMenu = false }) {
                                    (candidates.map { it.year }.distinct().sortedDescending()).forEach { y ->
                                        DropdownMenuItem(text = { Text(y) }, onClick = { filterYear = y; filterOffice = ""; selectedCandidate = ""; voteYearMenu = false })
                                    }
                                }
                            }
                            if (voter.isBlank()) {
                                QrAttendanceScanner(context) { payload ->
                                    val scanned = memberNumberFromQrPayload(payload).orEmpty()
                                    if (scanned.isBlank() || !isRegisteredMember(context, scanned)) {
                                        voter = ""; message = "QR درست یا رجسٹرڈ ممبر کا نہیں؛ ووٹنگ فعال نہیں ہوئی۔"
                                    } else {
                                        voter = scanned; selectedCandidate = ""
                                        message = "ووٹر کی شناخت تصدیق ہوگئی۔ اب ہر عہدے کا ووٹ الگ منتخب کریں۔"
                                    }
                                }
                                Text("QR صرف ممبرشپ نمبر کی شناخت ہے؛ ووٹ سے پہلے اصل ممبر کارڈ / شناخت کی بالمشافہ تصدیق کریں۔ ایک نشست میں ہر عہدے کے لیے الگ ووٹ دیں۔",
                                    modifier = Modifier.fillMaxWidth(), color = Color(0xFF8A6A22), fontSize = 11.sp)
                            } else {
                                Text("تصدیق شدہ ووٹر: $voter", modifier = Modifier.fillMaxWidth(), color = Color(0xFF237447), fontWeight = FontWeight.Bold)
                                TextButton(onClick = { voter = ""; selectedCandidate = ""; message = "ووٹر نشست بند ہوگئی۔ اگلے ووٹر کا QR اسکین کریں۔" }) {
                                    Text("اگلے ووٹر کے لیے نشست بند کریں")
                                }
                            }
                            ExposedDropdownMenuBox(expanded = voteOfficeMenu, onExpandedChange = { voteOfficeMenu = it }, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(value = filterOffice, onValueChange = { filterOffice = it; selectedCandidate = "" },
                                    label = { Text("جس عہدے کے لیے ووٹ دینا ہے") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voteOfficeMenu) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
                                ExposedDropdownMenu(expanded = voteOfficeMenu, onDismissRequest = { voteOfficeMenu = false }) {
                                    availableOffices.forEach { post ->
                                        DropdownMenuItem(text = { Text(post) }, onClick = { filterOffice = post; selectedCandidate = ""; voteOfficeMenu = false })
                                    }
                                }
                            }
                            if (filterOffice.isNotBlank()) {
                                Card(Modifier.fillMaxWidth().shadow(7.dp, RoundedCornerShape(16.dp)), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
                                    shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 6.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5D6A9))) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                                        Text("مسلم پریس کلب ماہڑہ خاص", color = Color(0xFF123D2B), fontWeight = FontWeight.Bold)
                                        Text("سرکاری خفیہ بیلٹ پیپر", color = Color(0xFF8A6A22), fontWeight = FontWeight.Bold)
                                        Divider(color = Color(0xFFD8B45A))
                                        Text("عہدہ: $filterOffice", color = Color(0xFF123D2B))
                                        Text("انتخابی سال: $filterYear", color = Color(0xFF123D2B))
                                        Text("امیدوار کے نام اور انتخابی نشان میں سے صرف ایک منتخب کریں۔", fontSize = 11.sp)
                                    }
                                }
                            }
                            if (electionStatus != "OPEN") {
                                Text("اس سال کی ووٹنگ بند ہے؛ نیا ووٹ محفوظ نہیں کیا جا سکتا۔", modifier = Modifier.fillMaxWidth(), color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                            } else if (hasVotedForOffice) {
                                Text("اس ووٹر کا اس عہدے پر ووٹ پہلے محفوظ ہوچکا ہے؛ دوبارہ ووٹ نہیں ڈالا جا سکتا۔",
                                    modifier = Modifier.fillMaxWidth(), color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                            } else if (options.isEmpty()) {
                                Text("اس سال اور عہدے کے امیدوار ابھی درج نہیں ہوئے۔", modifier = Modifier.fillMaxWidth(), color = Color.Gray)
                            } else {
                                options.forEach { c ->
                                    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).shadow(if (selectedCandidate == c.id) 12.dp else 5.dp, RoundedCornerShape(16.dp)).clickable { selectedCandidate = c.id },
                                        shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(if (selectedCandidate == c.id) 2.dp else 1.dp, if (selectedCandidate == c.id) Color(0xFFB68B36) else Color(0xFFDDE6DF)), elevation = CardDefaults.cardElevation(defaultElevation = if (selectedCandidate == c.id) 9.dp else 4.dp), colors = CardDefaults.cardColors(containerColor = if (selectedCandidate == c.id) Color(0xFFE4F0E7) else Color(0xFFF8FAF8))) {
                                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(selected = selectedCandidate == c.id, onClick = { selectedCandidate = c.id })
                                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                                    Text(c.name, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B))
                                                    Text("امیدوار • ${c.office} • سال ${c.year}", fontSize = 11.sp)
                                                    Text("انتخابی نشان: ${c.symbol}", color = Color(0xFF8A6A22), fontSize = 12.sp)
                                                }
                                                ElectionPhoto(context, c.candidatePhotoUri, "امیدوار کی تصویر")
                                                Spacer(Modifier.width(6.dp))
                                                ElectionPhoto(context, c.symbolPhotoUri, "انتخابی نشان کی تصویر", 62.dp)
                                                ElectionQr(c.id)
                                            }
                                        }
                                    }
                                }
                            }
                            Button(onClick = {
                                val legacy = "${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}"
                                val key = hashedBallotKey(filterYear, filterOffice, voter)
                                when {
                                    voter.isBlank() -> message = "پہلے ووٹر کا QR اسکین کریں۔"
                                    !isRegisteredMember(context, voter) -> message = "ووٹر کی تصدیق ناکام ہوئی۔"
                                    filterOffice.isBlank() || options.isEmpty() -> message = "اس عہدے کے امیدوار دستیاب نہیں۔"
                                    hasVotedForOffice || ballots.contains(key) || ballots.contains(legacy) -> message = "اس عہدے کا ووٹ پہلے ہی محفوظ ہے۔"
                                    chosenCandidate == null -> message = "امیدوار منتخب کریں۔"
                                    else -> showVoteConfirmation = true
                                }
                            }, modifier = Modifier.fillMaxWidth(), enabled = electionStatus == "OPEN" && voter.isNotBlank() && options.isNotEmpty() && !hasVotedForOffice) {
                                Text("اس عہدے کا ووٹ جمع کریں")
                            }
                            Text("ہر عہدے کا ووٹ الگ محفوظ ہوگا۔ ایک عہدے کا ووٹ دوسرے عہدے کے ووٹ کو متاثر نہیں کرے گا۔",
                                modifier = Modifier.fillMaxWidth(), color = Color(0xFF8A5A12), fontSize = 11.sp)
                        }
                    }
                }

                item {
                    Text("امیدواروں کے پوسٹر، QR اور نتائج", modifier = Modifier.fillMaxWidth(),
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B))
                }
                items(candidates.sortedWith(compareByDescending<ElectionCandidate> { it.year }.thenBy { it.office }.thenBy { it.name })) { c ->
                    val votes = runCatching {
                        JSONObject(context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
                            .getString("vote_counts", "{}") ?: "{}").optInt(c.id, 0)
                    }.getOrDefault(0)
                    Card(Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(18.dp)), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(defaultElevation = 7.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8E4DC)), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text("${c.office} برائے ${c.year}", modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF8A6A22), fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123D2B))
                                    Text("ممبرشپ نمبر: ${c.memberNo}", fontSize = 10.sp, color = Color.Gray)
                                    Text("انتخابی نشان: ${c.symbol}", fontSize = 12.sp)
                                    if ((context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE).getString("status_${c.year}", "OPEN") ?: "OPEN") == "CLOSED") Text("ووٹ: $votes", fontSize = 12.sp, color = Color(0xFF237447), fontWeight = FontWeight.Bold) else Text("ووٹنگ مکمل ہونے پر نتیجہ ظاہر ہوگا", fontSize = 10.sp, color = Color.Gray)
                                }
                                ElectionPhoto(context, c.candidatePhotoUri, "امیدوار کی تصویر")
                                Spacer(Modifier.width(6.dp))
                                ElectionPhoto(context, c.symbolPhotoUri, "انتخابی نشان کی تصویر", 64.dp)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ElectionQr(c.id)
                                    Text("امیدوار QR", fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }
            if (message.isNotBlank()) Text(message, color = Color(0xFF123D2B), fontSize = 12.sp)
        }
    }

    if (showSymbolCatalog) {
        AlertDialog(onDismissRequest = { showSymbolCatalog = false },
            title = { Text("انتخابی نشان منتخب کریں • 60 سے زائد نشان") },
            text = {
                LazyColumn(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(electionSymbols) { item ->
                        Card(Modifier.fillMaxWidth().clickable {
                            symbol = "${item.glyph}  ${item.title}"
                            symbolPhotoUri = ""
                            showSymbolCatalog = false
                        }, colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F8F5))) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.glyph, fontSize = 30.sp)
                                Spacer(Modifier.width(14.dp))
                                Text(item.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSymbolCatalog = false }) { Text("بند کریں") } })
    }

    if (showVoteConfirmation && chosenCandidate != null) {
        AlertDialog(onDismissRequest = { showVoteConfirmation = false },
            title = { Text("ووٹ کی آخری تصدیق") },
            text = {
                Column(horizontalAlignment = Alignment.End) {
                    Text("آپ ${chosenCandidate.office} برائے ${chosenCandidate.year} کے لیے اس امیدوار کو ووٹ دے رہے ہیں؟")
                    Spacer(Modifier.height(8.dp))
                    Text(chosenCandidate.name, fontWeight = FontWeight.Bold)
                    Text("انتخابی نشان: ${chosenCandidate.symbol}")
                    Text("ووٹ محفوظ ہونے کے بعد اسی عہدے پر دوبارہ ووٹ نہیں دیا جا سکے گا۔")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showVoteConfirmation = false
                    val key = hashedBallotKey(filterYear, filterOffice, voter)
                    val legacy = "${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}"
                    if (ballots.contains(key) || ballots.contains(legacy)) {
                        message = "اس عہدے کا ووٹ پہلے ہی درج ہوچکا ہے۔"
                    } else {
                        val receipt = "MPC-${java.util.UUID.randomUUID().toString().take(12).uppercase()}"
                        if (commitBallot(context, key, chosenCandidate.id, filterYear.trim(), filterOffice.trim(), receipt)) {
                            ballots.add(key)
                            pendingReceipt = receipt
                            selectedCandidate = ""
                            message = "${filterOffice} کا ووٹ محفوظ ہوگیا۔ اب اگلے عہدے کا بیلٹ منتخب کریں۔"
                            val next = availableOffices.firstOrNull { post ->
                                val nextKey = hashedBallotKey(filterYear, post, voter)
                                val oldKey = "${filterYear.trim()}|${post.trim().lowercase()}|${voter.trim()}"
                                !ballots.contains(nextKey) && !ballots.contains(oldKey)
                            }
                            if (next != null && !next.equals(filterOffice, true)) filterOffice = next
                        } else {
                            message = "ووٹ محفوظ نہیں ہوسکا؛ ریکارڈ تبدیل نہیں کیا گیا۔"
                        }
                    }
                }) { Text("تصدیق کریں اور ووٹ محفوظ کریں") }
            },
            dismissButton = { TextButton(onClick = { showVoteConfirmation = false }) { Text("واپس جائیں") } })
    }

    if (pendingReceipt.isNotBlank()) {
        AlertDialog(onDismissRequest = { pendingReceipt = "" }, title = { Text("ووٹ محفوظ ہوگیا") },
            text = { Text("آپ کی ووٹنگ رسید نمبر: $pendingReceipt") },
            confirmButton = { TextButton(onClick = { pendingReceipt = "" }) { Text("اگلا عہدہ") } })
    }
}
