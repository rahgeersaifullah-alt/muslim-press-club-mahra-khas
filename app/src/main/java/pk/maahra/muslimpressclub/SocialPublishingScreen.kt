package pk.maahra.muslimpressclub

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class MemberSocialAccount(
    val memberNo: String,
    val memberName: String,
    val platform: String,
    val accountLabel: String,
    val profileUrl: String
)

private data class MemberSocialDraft(
    val id: String,
    val memberNo: String,
    val memberName: String,
    val headline: String,
    val body: String,
    val platforms: String,
    val createdAt: Long
)

private fun readSocialAccounts(context: Context): List<MemberSocialAccount> = try {
    val array = JSONArray(context.getSharedPreferences("mpc_member_social_v1", Context.MODE_PRIVATE).getString("accounts", "[]") ?: "[]")
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        MemberSocialAccount(o.optString("memberNo"), o.optString("memberName"), o.optString("platform"), o.optString("accountLabel"), o.optString("profileUrl"))
    }
} catch (_: Exception) { emptyList() }

private fun saveSocialAccounts(context: Context, values: List<MemberSocialAccount>): Boolean = try {
    val prefs = context.applicationContext.getSharedPreferences("mpc_member_social_v1", Context.MODE_PRIVATE)
    JSONArray(prefs.getString("accounts", "[]") ?: "[]")
    val array = JSONArray()
    values.forEach { value ->
        array.put(JSONObject().put("memberNo", value.memberNo).put("memberName", value.memberName)
            .put("platform", value.platform).put("accountLabel", value.accountLabel).put("profileUrl", value.profileUrl))
    }
    prefs.edit().putString("accounts", array.toString()).commit()
} catch (_: Exception) { false }

private fun readSocialDrafts(context: Context): List<MemberSocialDraft> = try {
    val array = JSONArray(context.getSharedPreferences("mpc_member_social_v1", Context.MODE_PRIVATE).getString("drafts", "[]") ?: "[]")
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        MemberSocialDraft(o.optString("id"), o.optString("memberNo"), o.optString("memberName"),
            o.optString("headline"), o.optString("body"), o.optString("platforms"), o.optLong("createdAt"))
    }
} catch (_: Exception) { emptyList() }

private fun saveSocialDrafts(context: Context, values: List<MemberSocialDraft>): Boolean = try {
    val prefs = context.applicationContext.getSharedPreferences("mpc_member_social_v1", Context.MODE_PRIVATE)
    JSONArray(prefs.getString("drafts", "[]") ?: "[]")
    val array = JSONArray()
    values.forEach { value ->
        array.put(JSONObject().put("id", value.id).put("memberNo", value.memberNo).put("memberName", value.memberName)
            .put("headline", value.headline).put("body", value.body).put("platforms", value.platforms).put("createdAt", value.createdAt))
    }
    prefs.edit().putString("drafts", array.toString()).commit()
} catch (_: Exception) { false }

/**
 * Adds a linked, pending item to the existing performance register.
 * No points are awarded until club management verifies the contribution.
 * The source marker prevents duplicate entries if the same draft is saved again.
 */
private fun registerDraftForPerformance(context: Context, draft: MemberSocialDraft): Boolean = try {
    val prefs = context.applicationContext.getSharedPreferences("club_performance_v1", Context.MODE_PRIVATE)
    // Keep the existing register untouched if its stored JSON is unreadable.
    val items = JSONArray(prefs.getString("items", "[]") ?: "[]")
    val sourceMarker = "SOCIAL_DRAFT_ID:" + draft.id
    val alreadyRegistered = (0 until items.length()).any { i ->
        items.optJSONObject(i)?.optString("detail")?.contains(sourceMarker) == true
    }
    if (alreadyRegistered) {
        true
    } else {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(draft.createdAt))
        val entry = JSONObject()
            .put("id", "social-" + draft.id)
            .put("no", draft.memberNo)
            .put("name", draft.memberName)
            .put("kind", "سوشل میڈیا خبر (زیرِ تصدیق)")
            .put("title", draft.headline)
            .put("date", date)
            .put("detail", sourceMarker + " | " + draft.body)
            .put("points", 0)
            .put("approved", false)
        items.put(0, entry)
        prefs.edit().putString("items", items.toString()).commit()
    }
} catch (_: Exception) { false }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialPublishingScreen(context: Context, onBack: () -> Unit) {
    val lang = LocalAppLanguage.current
    val accounts = remember { mutableStateListOf<MemberSocialAccount>().also { it.addAll(readSocialAccounts(context)) } }
    val drafts = remember { mutableStateListOf<MemberSocialDraft>().also { it.addAll(readSocialDrafts(context)) } }
    var memberNo by remember { mutableStateOf("") }
    var memberName by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("Facebook") }
    var accountLabel by remember { mutableStateOf("") }
    var profileUrl by remember { mutableStateOf("") }
    var postMemberNo by remember { mutableStateOf("") }
    var postMemberName by remember { mutableStateOf("") }
    var headline by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val platforms = listOf("Facebook", "Instagram", "YouTube", "TikTok", "X")
    val selectedPlatforms = remember { mutableStateListOf<String>() }
    var message by remember { mutableStateOf("") }
    var pendingDraftForRetry by remember { mutableStateOf<MemberSocialDraft?>(null) }
    val urdu = lang == AppLanguage.URDU
    val clipboardManager = LocalClipboardManager.current
    val ownAccounts = accounts.filter { it.memberNo.equals(memberNo.trim(), true) && memberNo.isNotBlank() }
    val myDrafts = drafts.filter { it.memberNo.equals(postMemberNo.trim(), true) && postMemberNo.isNotBlank() }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text(if (urdu) "واپس" else "Back", color = Color.White) }
            Spacer(Modifier.weight(1f))
            Text(if (urdu) "میری خبریں اور سوشل میڈیا" else "My News & Social Media",
                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), horizontalAlignment = Alignment.End) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                    Text(if (urdu) "اپنے سوشل اکاؤنٹس کا لنک محفوظ کریں" else "Save links to your own social accounts",
                        color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(if (urdu) "یہ صرف پروفائل لنک کا مقامی ریکارڈ ہے، اس سے اکاؤنٹ منسلک یا تصدیق شدہ نہیں ہوتا۔" else "This only stores a profile link locally; it does not connect or verify the account.",
                        color = Color(0xFF8A5A12), fontSize = 11.sp, textAlign = TextAlign.End)
                    OutlinedTextField(memberName, { memberName = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "رکن کا نام" else "Member name") }, singleLine = true)
                    OutlinedTextField(memberNo, { memberNo = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "ممبرشپ نمبر" else "Membership number") }, singleLine = true)
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                        value = platform,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        label = { Text(if (urdu) "پلیٹ فارم منتخب کریں" else "Choose platform") },
                        supportingText = { Text(if (urdu) "یہاں صرف Facebook، Instagram وغیرہ منتخب کریں؛ لنک نیچے والے خانے میں پیسٹ کریں۔" else "Choose Facebook, Instagram, etc. here; paste the URL in the field below.") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
                    )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            platforms.forEach { p -> DropdownMenuItem(text = { Text(p) }, onClick = { platform = p; expanded = false }) }
                        }
                    }
                    OutlinedTextField(
                        value = accountLabel,
                        onValueChange = { accountLabel = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (urdu) "اکاؤنٹ / پیج کا نام لکھیں" else "Enter account / Page name") },
                        placeholder = { Text(if (urdu) "مثلاً مسلم پریس کلب ماہڑہ" else "e.g. Muslim Press Club Maahra") },
                        singleLine = true
                    )
                    Text(
                        if (urdu) "اکاؤنٹ کا اصل لنک درج کریں" else "Enter the actual account URL",
                        modifier = Modifier.fillMaxWidth(),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF123D2B)
                    )
                    OutlinedTextField(
                        value = profileUrl,
                        onValueChange = { profileUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (urdu) "لنک یہاں لکھیں یا پیسٹ کریں" else "Type or paste the link here") },
                        placeholder = { Text("https://www.facebook.com/yourpage") },
                        supportingText = { Text(if (urdu) "صرف https:// والا مکمل لنک قبول ہوگا۔" else "A complete https:// URL is required.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        textStyle = TextStyle(textDirection = TextDirection.Ltr)
                    )
                    OutlinedButton(
                        onClick = {
                            val copiedText = clipboardManager.getText()?.text?.trim().orEmpty()
                            if (copiedText.isBlank()) {
                                message = if (urdu) "کلپ بورڈ خالی ہے؛ پہلے لنک کاپی کریں۔" else "Clipboard is empty; copy a link first."
                            } else {
                                profileUrl = copiedText
                                message = if (urdu) "کلپ بورڈ سے لنک فارم میں آگیا؛ محفوظ کرنے سے پہلے تصدیق کرلیں۔" else "Link pasted from clipboard; review it before saving."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (urdu) "کلپ بورڈ سے لنک پیسٹ کریں" else "Paste link from clipboard")
                    }
                    Button(onClick = {
                        val parsedUrl = try { android.net.Uri.parse(profileUrl.trim()) } catch (_: Exception) { null }
                        if (memberNo.isBlank() || memberName.isBlank() || accountLabel.isBlank() ||
                            parsedUrl?.scheme != "https" || parsedUrl.host.isNullOrBlank()) {
                            message = if (urdu) "نام، ممبرشپ نمبر، اکاؤنٹ نام اور درست HTTPS لنک درج کریں۔" else "Enter member name, membership number, account name and a valid HTTPS link."
                        } else {
                            val newAccount = MemberSocialAccount(memberNo.trim(), memberName.trim(), platform, accountLabel.trim(), profileUrl.trim())
                            val duplicate = accounts.any {
                                it.memberNo.equals(newAccount.memberNo, true) &&
                                    it.platform == newAccount.platform &&
                                    it.profileUrl.equals(newAccount.profileUrl, true)
                            }
                            if (duplicate) {
                                message = if (urdu) "یہی لنک پہلے سے محفوظ ہے؛ پرانا ریکارڈ برقرار رکھا گیا ہے۔" else "This exact link is already saved; the existing record was kept."
                            } else {
                                // Keep previous links, including multiple pages on the same platform.
                                val updated = listOf(newAccount) + accounts.toList()
                                if (saveSocialAccounts(context, updated)) {
                                    accounts.clear(); accounts.addAll(updated)
                                    accountLabel = ""; profileUrl = ""
                                    message = if (urdu) "نیا اکاؤنٹ لنک محفوظ ہوگیا؛ پہلے سے محفوظ لنکس بھی برقرار ہیں۔ OAuth کنکشن ابھی فعال نہیں۔" else "New account link saved; all previously saved links were preserved. OAuth connection is not active."
                                } else {
                                    message = if (urdu) "اکاؤنٹ لنک محفوظ نہیں ہوسکا؛ آپ کی درج کردہ معلومات برقرار ہیں۔ دوبارہ کوشش کریں۔" else "The account link could not be saved. Your entries are still here; please retry."
                                }
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (urdu) "اکاؤنٹ لنک محفوظ کریں" else "Save account link") }
                    if (ownAccounts.isNotEmpty()) {
                        Divider(Modifier.padding(vertical = 8.dp))
                        Text(if (urdu) "اس ممبرشپ نمبر کے محفوظ لنکس" else "Saved links for this membership number", fontWeight = FontWeight.Bold)
                        ownAccounts.forEach { item ->
                            Text("• ${item.platform}: ${item.accountLabel}", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.SemiBold)
                            Text(item.profileUrl, modifier = Modifier.fillMaxWidth(), color = Color(0xFF386B9A), fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                    Text(if (urdu) "خبر لکھیں یا پیسٹ کریں" else "Write or paste your news",
                        color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(if (urdu) "اپنا ممبرشپ نمبر درج کریں تاکہ مسودہ اسی نمبر کے ساتھ محفوظ ہو۔" else "Enter your membership number so the draft is stored against that member number.",
                        color = Color.Gray, fontSize = 11.sp)
                    OutlinedTextField(postMemberName, { postMemberName = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "رکن کا نام" else "Member name") }, singleLine = true)
                    OutlinedTextField(postMemberNo, { postMemberNo = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "ممبرشپ نمبر" else "Membership number") }, singleLine = true)
                    OutlinedTextField(headline, { headline = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "خبر کی سرخی" else "News headline") }, singleLine = true)
                    OutlinedTextField(body, { body = it }, modifier = Modifier.fillMaxWidth(), minLines = 5, label = { Text(if (urdu) "خبر کا مکمل متن" else "Full news text") })
                    Text(if (urdu) "اشاعت کے لیے پلیٹ فارم منتخب کریں" else "Select platforms for intended publishing", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
                    platforms.forEach { p ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                            Checkbox(checked = selectedPlatforms.contains(p), onCheckedChange = { checked ->
                                if (checked) { if (!selectedPlatforms.contains(p)) selectedPlatforms.add(p) } else selectedPlatforms.remove(p)
                            })
                            Text(p)
                        }
                    }
                    Button(onClick = {
                        if (postMemberNo.isBlank() || postMemberName.isBlank() || headline.isBlank() || body.isBlank()) {
                            message = if (urdu) "ممبرشپ نمبر، نام، سرخی اور خبر کا متن لازمی ہے۔" else "Membership number, name, headline and news text are required."
                        } else {
                            val record = pendingDraftForRetry ?: MemberSocialDraft(
                                System.currentTimeMillis().toString(), postMemberNo.trim(), postMemberName.trim(),
                                headline.trim(), body.trim(), selectedPlatforms.joinToString(", "), System.currentTimeMillis()
                            ).also { pendingDraftForRetry = it }

                            val alreadySaved = drafts.any { it.id == record.id }
                            val draftSaved = alreadySaved || saveSocialDrafts(context, listOf(record) + drafts.toList())
                            if (!draftSaved) {
                                message = if (urdu) "خبر فون میں محفوظ نہیں ہوسکی؛ معلومات فارم میں برقرار ہیں، دوبارہ کوشش کریں۔" else "The draft could not be saved. Your entries remain in the form; please retry."
                            } else {
                                if (!alreadySaved) drafts.add(0, record)
                                if (registerDraftForPerformance(context, record)) {
                                    pendingDraftForRetry = null
                                    message = if (urdu) "خبر محفوظ ہوگئی اور کارکردگی رجسٹر میں زیرِ تصدیق درج ہوگئی؛ ابھی کوئی پوائنٹ نہیں ملا اور سوشل میڈیا پر پوسٹ نہیں ہوئی۔" else "Draft saved and added to the performance register as pending review; no points awarded and nothing posted to social media."
                                    headline = ""; body = ""; selectedPlatforms.clear()
                                } else {
                                    message = if (urdu) "خبر کا مسودہ محفوظ ہے، لیکن کارکردگی رجسٹر میں اندراج مکمل نہیں ہوا۔ اسی بٹن کو دوبارہ دبائیں؛ خبر دوبارہ نقل نہیں ہوگی۔" else "The draft is saved, but its performance entry is still pending. Press this button again; the draft will not be duplicated."
                                }
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (urdu) "مسودہ محفوظ کریں" else "Save draft") }
                }
            }

            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                    Text(if (urdu) "میری محفوظ خبریں" else "My saved news drafts", fontWeight = FontWeight.Bold, color = Color(0xFF123D2B), fontSize = 17.sp)
                    OutlinedTextField(postMemberNo, { postMemberNo = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "اپنا ممبرشپ نمبر درج کریں" else "Enter your membership number") }, singleLine = true)
                    if (myDrafts.isEmpty()) Text(if (urdu) "اس ممبرشپ نمبر کے لیے کوئی مسودہ نہیں ملا۔" else "No drafts found for this membership number.", color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(8.dp))
                    myDrafts.forEach { item ->
                        Divider(Modifier.padding(vertical = 5.dp))
                        Text(item.headline, modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
                        Text(item.body, modifier = Modifier.fillMaxWidth(), fontSize = 12.sp)
                        Text((if (urdu) "منتخب پلیٹ فارم: " else "Selected platforms: ") + (item.platforms.ifBlank { if (urdu) "منتخب نہیں" else "None" }),
                            modifier = Modifier.fillMaxWidth(), color = Color.Gray, fontSize = 10.sp)
                        Text(if (urdu) "حالت: صرف مقامی مسودہ؛ اشاعت نہیں ہوئی" else "Status: local draft only; not published",
                            modifier = Modifier.fillMaxWidth(), color = Color(0xFF8A5A12), fontSize = 11.sp)
                    }
                }
            }
            if (message.isNotBlank()) Text(message, modifier = Modifier.fillMaxWidth().padding(8.dp), color = Color(0xFF123D2B), textAlign = TextAlign.End)
            Text(
                if (urdu) "اہم: اکاؤنٹ کا پاس ورڈ یہاں نہ لکھیں۔ خودکار پوسٹنگ اور لائکس، کمنٹس، شیئرز، ویوز یا ریچ کی اصل گنتی کے لیے ہر پلیٹ فارم کی منظور شدہ OAuth اجازت، محفوظ سرور اور متعلقہ API درکار ہیں۔ صرف پروفائل لنک دینے سے یہ سہولت فعال نہیں ہوتی۔" else "Important: never enter your account password here. Real publishing and live likes, comments, shares, views or reach require approved OAuth permissions, a secure backend and each platform's API. A profile link alone cannot enable these features.",
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), color = Color(0xFF8A5A12), fontSize = 11.sp, textAlign = TextAlign.End
            )
        }
    }
}
