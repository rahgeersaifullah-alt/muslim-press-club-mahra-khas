package pk.maahra.muslimpressclub

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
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

private fun versionParts(value: String): List<Int> =
    value.trim().removePrefix("v").split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }

private fun isNewerVersion(latest: String, current: String): Boolean {
    val a = versionParts(latest)
    val b = versionParts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }
        if (left != right) return left > right
    }
    return false
}

private suspend fun fetchLatestRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
    try {
        val connection = URL("https://api.github.com/repos/rahgeersaifullah-alt/muslim-press-club-mahra-khas/releases/latest")
            .openConnection() as HttpURLConnection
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
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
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
    var message by remember { mutableStateOf("موجودہ ورژن: $currentVersion") }
    var showNotes by remember { mutableStateOf(false) }
    var downloadId by remember { mutableStateOf<Long?>(null) }

    fun startApkInstall() {
        val id = downloadId ?: return
        try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val query = DownloadManager.Query().setFilterById(id)
            manager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) {
                    message = "ڈاؤن لوڈ ریکارڈ نہیں ملا؛ دوبارہ ڈاؤن لوڈ کریں۔"
                    return
                }
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                if (status != DownloadManager.STATUS_SUCCESSFUL) {
                    message = when (status) {
                        DownloadManager.STATUS_FAILED -> "ڈاؤن لوڈ ناکام ہوا؛ دوبارہ کوشش کریں۔"
                        else -> "APK ابھی ڈاؤن لوڈ ہو رہی ہے۔ مکمل ہونے کے بعد انسٹال کریں۔"
                    }
                    return
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                message = "اسکرین پر اس ایپ کے لیے 'Allow from this source' فعال کریں، پھر انسٹال دبائیں۔"
                return
            }
            val apkUri = manager.getUriForDownloadedFile(id)
            if (apkUri == null) {
                message = "APK فائل دستیاب نہیں؛ دوبارہ ڈاؤن لوڈ کریں۔"
                return
            }
            val install = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(install)
            message = "Android انسٹالر کھل گیا ہے؛ اپ ڈیٹ کی تصدیق کریں۔"
        } catch (_: Exception) {
            message = "انسٹالر نہیں کھل سکا۔ ڈاؤن لوڈ مکمل ہونے اور اجازت کی تصدیق کریں۔"
        }
    }

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ایپ اپ ڈیٹ", style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodySmall)
            release?.let { latest ->
                Text("دستیاب ورژن: ${latest.version}", style = MaterialTheme.typography.titleSmall)
                if (showNotes && latest.notes.isNotBlank()) Text(latest.notes, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showNotes = !showNotes }) { Text("تبدیلیاں") }
                    Button(onClick = {
                        try {
                            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            val request = DownloadManager.Request(Uri.parse(latest.apkUrl))
                                .setTitle("Muslim Press Club اپ ڈیٹ")
                                .setDescription("نیا APK ڈاؤن لوڈ ہو رہا ہے")
                                .setMimeType("application/vnd.android.package-archive")
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "muslim-press-club-update.apk")
                            downloadId = manager.enqueue(request)
                            message = "ڈاؤن لوڈ شروع ہوگیا۔ مکمل ہونے پر نیچے انسٹال دبائیں۔"
                        } catch (_: Exception) {
                            message = "ڈاؤن لوڈ شروع نہیں ہو سکا؛ انٹرنیٹ چیک کریں۔"
                        }
                    }) { Text("اپ ڈیٹ ڈاؤن لوڈ کریں") }
                }
                if (downloadId != null) {
                    Button(onClick = { startApkInstall() }, modifier = Modifier.fillMaxWidth()) {
                        Text("ڈاؤن لوڈ شدہ اپ ڈیٹ انسٹال کریں")
                    }
                }
            }
            OutlinedButton(enabled = !checking, onClick = {
                checking = true
                message = "نیا ورژن چیک ہو رہا ہے…"
            }) { Text(if (checking) "چیک ہو رہا ہے" else "اپ ڈیٹ چیک کریں") }
            LaunchedEffect(checking) {
                if (checking) {
                    val found = fetchLatestRelease()
                    release = found
                    message = when {
                        found == null -> "ابھی کوئی شائع شدہ APK ریلیز دستیاب نہیں۔"
                        !isNewerVersion(found.version, currentVersion) -> "آپ کی ایپ تازہ ترین ورژن پر ہے۔"
                        else -> "نیا ورژن دستیاب ہے۔ پہلے ڈاؤن لوڈ کریں، پھر انسٹال کریں۔"
                    }
                    checking = false
                }
            }
        }
    }
}
