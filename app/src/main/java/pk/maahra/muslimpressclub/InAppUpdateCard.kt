package pk.maahra.muslimpressclub

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class ReleaseInfo(val version: String, val notes: String, val apkUrl: String)

private suspend fun fetchLatestRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
    try {
        val connection = (URL("https://api.github.com/repos/rahgeersaifullah-alt/muslim-press-club-mahra-khas/releases/latest").openConnection() as HttpURLConnection)
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "MuslimPressClub-Android")
        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets") ?: return@withContext null
            var apk = ""
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name").endsWith(".apk", true)) {
                    apk = asset.optString("browser_download_url")
                    break
                }
            }
            if (apk.isBlank()) return@withContext null
            ReleaseInfo(json.optString("tag_name").removePrefix("v"), json.optString("body"), apk)
        } finally { connection.disconnect() }
    } catch (_: Exception) { null }
}

@Composable
fun InAppUpdateCard() {
    val context = LocalContext.current
    val currentVersion = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0" }
        catch (_: Exception) { "1.0.0" }
    }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var checking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("اپ کا موجودہ ورژن: $currentVersion") }
    var showNotes by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text("ایپ اپ ڈیٹ", style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodySmall)
            if (release != null) {
                Text("نیا ورژن: ${release!!.version}", style = MaterialTheme.typography.titleSmall)
                if (showNotes && release!!.notes.isNotBlank()) Text(release!!.notes, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showNotes = !showNotes }) { Text("تبدیلیاں") }
                    Button(onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(release!!.apkUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (_: Exception) { message = "اپ ڈیٹ لنک نہیں کھل سکا۔ انٹرنیٹ چیک کریں۔" }
                    }) { Text("اپ ڈیٹ ڈاؤن لوڈ کریں") }
                }
            }
            OutlinedButton(
                enabled = !checking,
                onClick = {
                    checking = true
                    message = "نیا ورژن چیک ہو رہا ہے…"
                }
            ) { Text(if (checking) "چیک ہو رہا ہے" else "اپ ڈیٹ چیک کریں") }
            LaunchedEffect(checking) {
                if (checking) {
                    val found = fetchLatestRelease()
                    release = found
                    message = when {
                        found == null -> "ابھی کوئی شائع شدہ APK اپ ڈیٹ دستیاب نہیں۔"
                        found.version == currentVersion -> "آپ کی ایپ تازہ ترین ورژن پر ہے۔"
                        else -> "نیا ورژن دستیاب ہے۔ اپ ڈیٹ سے پہلے ڈیٹا کا بیک اَپ رکھیں۔"
                    }
                    checking = false
                }
            }
        }
    }
}
