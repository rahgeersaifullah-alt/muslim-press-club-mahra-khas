package pk.maahra.muslimpressclub

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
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

private object ClubBackupStore {
    private const val FORMAT = "muslim_press_club_backup"
    private const val VERSION = 1
    private val stores = listOf(
        "club_records", "club_admin_grants_v1", "mpc_module_finance_v1",
        "mpc_module_receipts_v1", "mpc_module_ads_v1", "club_attendance_v1",
        "club_members_v2", "club_history_v1", "club_fee_policy_v1",
        "club_performance_v1", "club_elections_v1",
        "mpc_public_opinion_v1", "mpc_usage_audit_v1"
    )

    fun export(context: Context): String {
        val root = JSONObject().put("format", FORMAT).put("version", VERSION)
            .put("createdAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
        val data = JSONObject()
        stores.forEach { name ->
            val values = JSONObject()
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                val item = JSONObject()
                when (value) {
                    is String -> item.put("type", "String").put("value", value)
                    is Boolean -> item.put("type", "Boolean").put("value", value)
                    is Int -> item.put("type", "Int").put("value", value)
                    is Long -> item.put("type", "Long").put("value", value)
                    is Float -> item.put("type", "Float").put("value", value.toDouble())
                    is Set<*> -> item.put("type", "StringSet").put("value", JSONArray(value.filterIsInstance<String>()))
                    else -> return@forEach
                }
                values.put(key, item)
            }
            data.put(name, values)
        }
        root.put("data", data)
        return root.toString(2)
    }

    private fun mergeJsonValue(current: String, incoming: String): String? {
        return try {
            val oldArray = JSONArray(current)
            val newArray = JSONArray(incoming)
            val merged = JSONArray()
            val seen = mutableSetOf<String>()
            fun add(item: Any) {
                val identity = if (item is JSONObject && item.has("id")) "id:" + item.optString("id") else item.toString()
                if (seen.add(identity)) merged.put(item)
            }
            for (i in 0 until oldArray.length()) add(oldArray.get(i))
            for (i in 0 until newArray.length()) add(newArray.get(i))
            merged.toString()
        } catch (_: Exception) {
            try {
                val oldObject = JSONObject(current)
                val newObject = JSONObject(incoming)
                val keys = newObject.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (!oldObject.has(key)) oldObject.put(key, newObject.get(key))
                }
                oldObject.toString()
            } catch (_: Exception) { null }
        }
    }

    private fun validateIncoming(data: JSONObject) {
        stores.forEach { storeName ->
            val incoming = data.optJSONObject(storeName) ?: return@forEach
            val keys = incoming.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = incoming.optJSONObject(key)
                    ?: error("بیک اَپ میں ایک ریکارڈ کی ساخت درست نہیں: $storeName/$key")
                val type = item.optString("type")
                require(item.has("value")) { "بیک اَپ میں ریکارڈ کی قدر موجود نہیں: $storeName/$key" }
                val value = item.get("value")
                when (type) {
                    "String" -> require(value is String) { "متنی ریکارڈ کی قسم درست نہیں: $storeName/$key" }
                    "Boolean" -> require(value is Boolean) { "ہاں/نہیں ریکارڈ کی قسم درست نہیں: $storeName/$key" }
                    "Int", "Long", "Float" -> require(value is Number) { "عددی ریکارڈ کی قسم درست نہیں: $storeName/$key" }
                    "StringSet" -> {
                        require(value is JSONArray) { "فہرست کی ساخت درست نہیں: $storeName/$key" }
                        for (i in 0 until value.length()) {
                            require(value.get(i) is String) { "فہرست میں غیر متنی قدر موجود ہے: $storeName/$key" }
                        }
                    }
                    else -> error("بیک اَپ میں نامعلوم ڈیٹا قسم موجود ہے: $storeName/$key")
                }
            }
        }
    }

    private fun restoreSnapshot(context: Context, snapshots: Map<String, Map<String, Any?>>): Boolean {
        var restored = true
        snapshots.forEach { (storeName, values) ->
            val editor = context.getSharedPreferences(storeName, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    null -> Unit
                    else -> restored = false
                }
            }
            if (!editor.commit()) restored = false
        }
        return restored
    }

    fun restoreMerge(context: Context, json: String): String {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "یہ مسلم پریس کلب کی درست بیک اَپ فائل نہیں ہے۔" }
        require(root.optInt("version") in 1..VERSION) { "بیک اَپ ورژن اس ایپ کے ساتھ مطابقت نہیں رکھتا۔" }
        val data = root.optJSONObject("data") ?: error("بیک اَپ میں ڈیٹا موجود نہیں۔")

        // Validate every incoming value before touching any live preference file.
        validateIncoming(data)

        // Keep a complete in-memory snapshot of each participating store. If any
        // commit fails, restore every store to its pre-restore state.
        val snapshots = stores.associateWith { storeName ->
            context.getSharedPreferences(storeName, Context.MODE_PRIVATE).all.mapValues { (_, value) ->
                if (value is Set<*>) value.filterIsInstance<String>().toSet() else value
            }
        }

        var added = 0
        var kept = 0
        var ignored = 0
        try {
            stores.forEach { storeName ->
                val incoming = data.optJSONObject(storeName) ?: return@forEach
                val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
                val current = prefs.all
                val editor = prefs.edit()
                val keys = incoming.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val item = incoming.getJSONObject(key)
                    val type = item.getString("type")
                    val existing = current[key]
                    if (existing != null) {
                        if (type == "String" && existing is String) {
                            val merged = mergeJsonValue(existing, item.getString("value"))
                            if (merged != null && merged != existing) {
                                editor.putString(key, merged)
                                added++
                            } else kept++
                        } else if (type == "StringSet" && existing is Set<*>) {
                            val incomingSet = item.getJSONArray("value")
                            val combined = existing.filterIsInstance<String>().toMutableSet()
                            val before = combined.size
                            for (i in 0 until incomingSet.length()) combined.add(incomingSet.getString(i))
                            if (combined.size > before) { editor.putStringSet(key, combined); added++ } else kept++
                        } else kept++
                        continue
                    }
                    when (type) {
                        "String" -> editor.putString(key, item.getString("value"))
                        "Boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                        "Int" -> editor.putInt(key, item.getInt("value"))
                        "Long" -> editor.putLong(key, item.getLong("value"))
                        "Float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                        "StringSet" -> {
                            val incomingSet = item.getJSONArray("value")
                            editor.putStringSet(key, (0 until incomingSet.length()).map { incomingSet.getString(it) }.toSet())
                        }
                        else -> { ignored++; continue }
                    }
                    added++
                }
                check(editor.commit()) { "ڈیٹا محفوظ کرنے میں مسئلہ پیش آیا: $storeName" }
            }
        } catch (failure: Exception) {
            val rolledBack = restoreSnapshot(context, snapshots)
            if (!rolledBack) {
                throw IllegalStateException(
                    "بحالی ناکام ہوئی اور خودکار واپسی بھی مکمل نہ ہوسکی؛ فوراً موجودہ ڈیٹا کا الگ بیک اَپ بنائیں۔",
                    failure
                )
            }
            throw IllegalStateException("بحالی ناکام ہوئی؛ تمام متعلقہ ریکارڈ پہلے والی حالت میں واپس کر دیے گئے۔", failure)
        }
        return "بحالی مکمل۔ نئے محفوظ شدہ اندراجات: $added، پہلے سے موجود اور محفوظ رکھے گئے: $kept، نظرانداز: $ignored۔"
    }
}

@Composable
fun BackupRestoreScreen(context: Context, onBack: () -> Unit) {
    var message by remember { mutableStateOf("") }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) message = "بیک اَپ محفوظ کرنے کا عمل منسوخ ہوگیا۔"
        else message = try {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(ClubBackupStore.export(context)) }
                ?: error("فائل نہیں کھل سکی۔")
            "بیک اَپ فائل کامیابی سے محفوظ ہوگئی۔"
        } catch (e: Exception) { "بیک اَپ محفوظ نہیں ہوسکی: ${e.message ?: "نامعلوم مسئلہ"}" }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) message = "فائل منتخب نہیں کی گئی۔"
        else message = try {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("فائل نہیں پڑھی جاسکی۔")
            require(json.length <= 25 * 1024 * 1024) { "بیک اَپ فائل 25 MB سے بڑی ہے؛ اسے بحال نہیں کیا جاسکتا۔" }
            val root = JSONObject(json)
            require(root.optString("format") == "muslim_press_club_backup") { "یہ مسلم پریس کلب کی درست بیک اَپ فائل نہیں ہے۔" }
            require(root.optJSONObject("data") != null) { "بیک اَپ میں ڈیٹا موجود نہیں۔" }
            pendingRestoreJson = json
            "فائل درست معلوم ہوتی ہے۔ ڈیٹا شامل کرنے سے پہلے تصدیق کریں۔"
        } catch (e: Exception) { "فائل کی جانچ ناکام: ${e.message ?: "فائل درست نہیں"}" }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Text(appText(LocalAppLanguage.current, "بیک اَپ اور ڈیٹا بحالی", "Backup & Data Restore"), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(appText(LocalAppLanguage.current, "اپنے کلب کا ریکارڈ محفوظ رکھیں", "Keep your club records safe"), color = Color(0xFF123D2B), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(appText(LocalAppLanguage.current, "یہ سہولت ممبران، مالیات، رسیدوں، اشتہارات، انتخابات، حاضری، اجلاس، کارکردگی، عوامی رائے اور استعمال کے ریکارڈ کا مقامی JSON بیک اَپ بناتی ہے۔", "Create a local JSON backup of members, finance, receipts, ads, elections, attendance, meetings, performance, public opinion and usage records."), modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.End, color = Color.DarkGray, fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            Button(onClick = { exportLauncher.launch("MuslimPressClub_Backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.json") }, modifier = Modifier.fillMaxWidth()) {
                Text(appText(LocalAppLanguage.current, "مکمل بیک اَپ فائل بنائیں", "Create Full Backup"))
            }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) {
                Text(appText(LocalAppLanguage.current, "بیک اَپ سے ڈیٹا بحال کریں", "Restore from Backup"))
            }
            Card(Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4D8))) {
                Text(appText(LocalAppLanguage.current, "حفاظتی اصول: بحالی کے دوران موجودہ ریکارڈ حذف یا تبدیل نہیں ہوگا۔ صرف وہ اندراجات شامل ہوں گے جو اس موبائل میں پہلے موجود نہیں۔ ایک ہی کلید کا موجودہ ڈیٹا محفوظ رہے گا۔", "Safety: Restore does not delete existing records. Only missing entries are added; existing values for the same key are preserved."), Modifier.padding(12.dp), color = Color(0xFF654B16), textAlign = TextAlign.End, fontSize = 12.sp)
            }
            if (message.isNotBlank()) Text(message, Modifier.fillMaxWidth().padding(top = 16.dp), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
        }
    }
    pendingRestoreJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("بیک اَپ بحال کرنے کی تصدیق", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) },
            text = { Text("منتخب فائل کا ڈیٹا موجودہ ریکارڈ کے ساتھ ملایا جائے گا۔ پہلے سے موجود ریکارڈ حذف نہیں ہوں گے؛ صرف نئے اندراجات شامل ہوں گے۔ کیا آپ بحالی جاری رکھنا چاہتے ہیں؟", textAlign = TextAlign.End) },
            confirmButton = {
                TextButton(onClick = {
                    message = try { ClubBackupStore.restoreMerge(context, json) }
                    catch (e: Exception) { "بحالی ناکام: ${e.message ?: "فائل درست نہیں"}" }
                    pendingRestoreJson = null
                }) { Text("بحالی کریں") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null; message = "بحالی منسوخ کردی گئی؛ موجودہ ڈیٹا تبدیل نہیں ہوا۔" }) { Text("منسوخ") }
            }
        )
    }
}
