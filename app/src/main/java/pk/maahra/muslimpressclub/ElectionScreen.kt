package pk.maahra.muslimpressclub

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private data class ElectionCandidate(
    val id: String, val year: String, val office: String, val name: String,
    val memberNo: String, val symbol: String
)

private fun readCandidates(context: Context): List<ElectionCandidate> {
    val raw = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        .getString("candidates", "[]") ?: "[]"
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            ElectionCandidate(o.optString("id"), o.optString("year"), o.optString("office"),
                o.optString("name"), o.optString("memberNo"), o.optString("symbol"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun writeCandidates(context: Context, list: List<ElectionCandidate>) {
    val a = JSONArray()
    list.forEach { c -> a.put(JSONObject().put("id", c.id).put("year", c.year)
        .put("office", c.office).put("name", c.name).put("memberNo", c.memberNo).put("symbol", c.symbol)) }
    context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE).edit()
        .putString("candidates", a.toString()).apply()
}

private fun readBallots(context: Context): Set<String> {
    val raw = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        .getString("ballots", "[]") ?: "[]"
    return try { val a=JSONArray(raw); (0 until a.length()).map { a.optString(it) }.toSet() }
    catch (_: Exception) { emptySet() }
}

private fun isRegisteredMember(context: Context, memberNo: String): Boolean {
    val raw = context.getSharedPreferences("club_members_v2", Context.MODE_PRIVATE)
        .getString("profiles", "[]") ?: "[]"
    return try {
        val a = JSONArray(raw)
        (0 until a.length()).any { i ->
            val fields = a.getJSONObject(i).optJSONArray("fields")
            fields != null && fields.length() > 1 && fields.optString(1).trim().equals(memberNo.trim(), true)
        }
    } catch (_: Exception) { false }
}

private fun hashedBallotKey(year: String, office: String, memberNo: String): String {
    val raw = "${year.trim()}|${office.trim().lowercase()}|${memberNo.trim().lowercase()}"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

private fun commitBallot(context: Context, ballotKey: String, candidateId: String): Boolean {
    return try {
        val store = context.getSharedPreferences("club_elections_v1", Context.MODE_PRIVATE)
        val existingRaw = store.getString("ballots", "[]") ?: "[]"
        val existingArray = JSONArray(existingRaw)
        val existing = (0 until existingArray.length()).map { existingArray.getString(it) }.toMutableSet()
        if (existing.contains(ballotKey)) return false

        val countsRaw = store.getString("vote_counts", "{}") ?: "{}"
        val counts = JSONObject(countsRaw)
        val nextCount = counts.optInt(candidateId, 0) + 1
        if (nextCount <= 0) return false
        counts.put(candidateId, nextCount)
        existing.add(ballotKey)
        val ballotsArray = JSONArray()
        existing.forEach { ballotsArray.put(it) }

        // Both the one-vote marker and the tally are committed together.
        store.edit()
            .putString("ballots", ballotsArray.toString())
            .putString("vote_counts", counts.toString())
            .commit()
    } catch (_: Exception) {
        // Malformed existing election data is never replaced with empty data.
        false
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
    var voter by remember { mutableStateOf("") }
    var selectedCandidate by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var filterYear by remember { mutableStateOf(year) }
    var filterOffice by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color=Color.White, modifier=Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.End) {
                Text(appText(LocalAppLanguage.current, "انتخابی نظام", "Election Management"), color=Color.White, fontSize=20.sp, fontWeight=FontWeight.Bold)
                Text(appText(LocalAppLanguage.current, "امیدوار، انتخابی نشان، ووٹنگ اور نتائج", "Candidates, symbols, voting and results"), color=Color(0xFFD8B45A), fontSize=11.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp)) {
            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp), contentPadding=PaddingValues(bottom=24.dp)) {
                item {
                    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment=Alignment.End) {
                            Text(appText(LocalAppLanguage.current, "امیدوار کا اندراج", "Register Candidate"), fontSize=18.sp, fontWeight=FontWeight.Bold, color=Color(0xFF123D2B))
                            OutlinedTextField(year,{year=it},label={Text(appText(LocalAppLanguage.current, "انتخابی سال", "Election Year"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(office,{office=it},label={Text(appText(LocalAppLanguage.current, "عہدہ / شعبہ، مثلاً صدر یا جنرل سیکرٹری", "Office / Department, e.g. President or General Secretary"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(name,{name=it},label={Text(appText(LocalAppLanguage.current, "امیدوار کا نام", "Candidate Name"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(memberNo,{memberNo=it},label={Text(appText(LocalAppLanguage.current, "امیدوار کا ممبرشپ نمبر", "Candidate Membership Number"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(symbol,{symbol=it},label={Text(appText(LocalAppLanguage.current, "انتخابی نشان", "Election Symbol"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            Button(onClick={
                                if(year.isBlank() || office.isBlank() || name.isBlank() || memberNo.isBlank() || symbol.isBlank())
                                    message="تمام امیدوارانہ تفصیلات درج کریں۔"
                                else if(!isRegisteredMember(context, memberNo)) message="امیدوار کا ممبرشپ نمبر ممبران کے محفوظ ریکارڈ میں موجود نہیں۔ پہلے ممبر پروفائل درج کریں۔"
                                else if(candidates.any { it.year==year.trim() && it.office.equals(office.trim(),true) && it.memberNo==memberNo.trim() })
                                    message="یہ امیدوار اسی سال اور عہدے کے لیے پہلے سے درج ہے۔"
                                else {
                                    candidates.add(ElectionCandidate(System.currentTimeMillis().toString(),year.trim(),office.trim(),name.trim(),memberNo.trim(),symbol.trim()))
                                    writeCandidates(context,candidates.toList()); name=""; memberNo=""; symbol=""
                                    message="امیدوار محفوظ ہوگیا۔"
                                }
                            },modifier=Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "امیدوار محفوظ کریں", "Save Candidate")) }
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment=Alignment.End) {
                            Text(appText(LocalAppLanguage.current, "براہِ راست ووٹنگ", "Voting"), fontSize=18.sp, fontWeight=FontWeight.Bold, color=Color(0xFF123D2B))
                            OutlinedTextField(filterYear,{filterYear=it},label={Text(appText(LocalAppLanguage.current, "انتخابی سال", "Election Year"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(filterOffice,{filterOffice=it},label={Text(appText(LocalAppLanguage.current, "جس عہدے پر ووٹ دینا ہے", "Office to Vote For"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            OutlinedTextField(voter,{voter=it},label={Text(appText(LocalAppLanguage.current, "ووٹر کا ممبرشپ نمبر", "Voter Membership Number"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
                            QrAttendanceScanner(context) { payload ->
                                val scannedNumber = if (payload.startsWith("MPCMK:1:")) payload.removePrefix("MPCMK:1:").trim() else ""
                                if (scannedNumber.isBlank() || !isRegisteredMember(context, scannedNumber)) {
                                    message = "یہ QR کوڈ کسی رجسٹرڈ ممبر کا نہیں؛ ووٹنگ فعال نہیں کی گئی۔"
                                } else {
                                    voter = scannedNumber
                                    message = "QR تصدیق ہوگئی؛ ووٹر نمبر خود درج ہوگیا۔ اب متعلقہ امیدوار منتخب کرکے ووٹ جمع کریں۔"
                                }
                            }
                            Text("QR اسکین کرنے سے رجسٹرڈ ممبر کا ووٹر نمبر خود درج ہوگا۔ ہر عہدے کے لیے ایک ہی ووٹ قبول ہوگا۔", modifier=Modifier.fillMaxWidth(), color=Color(0xFF8A6A22), fontSize=11.sp)
                            val options=candidates.filter { it.year==filterYear.trim() && it.office.equals(filterOffice.trim(),true) }
                            Text(appText(LocalAppLanguage.current, "امیدوار اور انتخابی نشان", "Candidates and Symbols"), modifier=Modifier.fillMaxWidth(), color=Color(0xFF123D2B), fontWeight=FontWeight.Bold)
                            options.forEach { c ->
                                Row(Modifier.fillMaxWidth().clickable { selectedCandidate=c.id }.padding(vertical=5.dp),
                                    verticalAlignment=Alignment.CenterVertically) {
                                    RadioButton(selected=selectedCandidate==c.id,onClick={selectedCandidate=c.id})
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f), horizontalAlignment=Alignment.End) {
                                        Text(c.name, fontWeight=FontWeight.Bold)
                                        Text("نشان: ${c.symbol} • ممبرشپ: ${c.memberNo}", fontSize=11.sp, color=Color.Gray)
                                    }
                                }
                            }
                            Button(onClick={
                                val chosen=options.firstOrNull { it.id==selectedCandidate }
                                val legacyBallotKey="${filterYear.trim()}|${filterOffice.trim().lowercase()}|${voter.trim()}"
                                val ballotKey=hashedBallotKey(filterYear,filterOffice,voter)
                                when {
                                    voter.isBlank() -> message="ووٹر کا ممبرشپ نمبر درج کریں۔"
                                    !isRegisteredMember(context, voter) -> message="یہ ممبرشپ نمبر ممبران کے ریکارڈ میں نہیں ملا؛ ووٹ محفوظ نہیں کیا گیا۔"
                                    options.isEmpty() -> message="اس سال اور عہدے کے امیدوار پہلے درج کریں۔"
                                    chosen==null -> message="براہِ کرم امیدوار منتخب کریں۔"
                                    (ballots.contains(ballotKey) || ballots.contains(legacyBallotKey)) -> message="اس ووٹر کا اس عہدے کے لیے ووٹ پہلے درج ہو چکا ہے۔"
                                    else -> {
                                        if (commitBallot(context, ballotKey, chosen.id)) {
                                            ballots.add(ballotKey)
                                            message="ووٹ اور ووٹنگ ریکارڈ کامیابی سے محفوظ ہوگیا۔"
                                            selectedCandidate=""
                                            voter=""
                                        } else {
                                            message="ووٹ محفوظ نہیں ہوسکا۔ ممکن ہے ووٹ پہلے درج ہو یا انتخابی ریکارڈ میں خرابی ہو؛ موجودہ ریکارڈ محفوظ رکھا گیا ہے۔"
                                        }
                                    }
                                }
                            },modifier=Modifier.fillMaxWidth()) { Text(appText(LocalAppLanguage.current, "ووٹ جمع کریں", "Submit Vote")) }
                            Text("ووٹنگ نوٹ: یہ ابتدائی مقامی ووٹنگ ہے؛ ووٹر کی اہلیت اور شناخت انتظامیہ ممبرشپ ریکارڈ سے لازماً جانچے۔", color=Color(0xFF8A5A12), fontSize=11.sp)
                        }
                    }
                }
                item {
                    Text(appText(LocalAppLanguage.current, "انتخابی نتائج اور امیدواروں کی تاریخ", "Election Results and Candidate History"), modifier=Modifier.fillMaxWidth(), fontSize=18.sp,
                        fontWeight=FontWeight.Bold, color=Color(0xFF123D2B))
                }
                items(candidates.sortedWith(compareByDescending<ElectionCandidate>{it.year}.thenBy{it.office})) { c ->
                    val votes=context.getSharedPreferences("club_elections_v1",Context.MODE_PRIVATE)
                        .getString("vote_counts","{}")?.let { try { JSONObject(it).optInt(c.id,0) } catch (_:Exception) { 0 } } ?: 0
                    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment=Alignment.End) {
                            Text("${c.year} • ${c.office}", color=Color(0xFF8A6A22), fontSize=12.sp)
                            Text(c.name, color=Color(0xFF123D2B), fontWeight=FontWeight.Bold, fontSize=16.sp)
                            Text("ممبرشپ: ${c.memberNo} • نشان: ${c.symbol} • ووٹ: $votes", fontSize=12.sp)
                        }
                    }
                }
            }
            if(message.isNotBlank()) Text(message, color=Color(0xFF123D2B), fontSize=12.sp)
        }
    }
}
