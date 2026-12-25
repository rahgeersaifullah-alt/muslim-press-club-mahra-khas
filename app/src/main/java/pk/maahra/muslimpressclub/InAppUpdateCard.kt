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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private data class ReleaseInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val checksumUrl: String
)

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
            var checksum = ""
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", true)) apk = url
                if (name.endsWith(".apk.sha256", true)) checksum = url
            }
            if (apk.isBlank() || checksum.isBlank()) return@withContext null
            ReleaseInfo(json.optString("tag_name").removePrefix("v"), json.optString("body"), apk, checksum)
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
    val scope = rememberCoroutineScope()
    val currentVersion = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0" }
        catch (_: Exception) { "1.0.0" }
    }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var checking by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("موجودہ ورژن: $currentVersion") }
    var showNotes by remember { mutableStateOf(false) }
    var downloadId by remember { mutableStateOf<Long?>(null) }

    fun startApkInstall(checksumUrl: String) {
        val id = downloadId ?: return
        if (installing) return
        installing = true
        message = "APK کی سالمیت چیک ہو رہی ہے…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val query = DownloadManager.Query().setFilterById(id)
                    val apkUri = manager.query(query).use { cursor ->
                        if (!cursor.moveToFirst()) return@withContext Pair<Uri?, String?>(null, "ڈاؤن لوڈ ریکارڈ نہیں ملا؛ دوبارہ ڈاؤن لوڈ کریں۔")
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        if (status != DownloadManager.STATUS_SUCCESSFUL) {
                            val text = if (status == DownloadManager.STATUS_FAILED) "ڈاؤن لوڈ ناکام ہوا؛ دوبارہ کوشش کریں۔"
                                else "APK ابھی ڈاؤن لوڈ ہو رہی ہے۔ مکمل ہونے کے بعد انسٹال کریں۔"
                            return@withContext Pair<Uri?, String?>(null, text)
                        }
                        manager.getUriForDownloadedFile(id)
                    } ?: return@withContext Pair<Uri?, String?>(null, "APK فائل دستیاب نہیں؛ دوبارہ ڈاؤن لوڈ کریں۔")

                    val checksumConnection = URL(checksumUrl).openConnection()
                    checksumConnection.connectTimeout = 10000
                    checksumConnection.readTimeout = 10000
                    val expected = checksumConnection.getInputStream().bufferedReader().use { it.readText() }
                        .trim().split(Regex("\\s+")).firstOrNull().orEmpty().lowercase()
                    if (!expected.matches(Regex("[a-f0-9]{64}"))) {
                        return@withContext Pair<Uri?, String?>(null, "سرور کا SHA-256 چیکسم درست نہیں؛ انسٹالیشن روک دی گئی۔")
                    }
                    val digest = MessageDigest.getInstance("SHA-256")
                    context.contentResolver.openInputStream(apkUri)?.use { input ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            digest.update(buffer, 0, count)
                        }
                    } ?: return@withContext Pair<Uri?, String?>(null, "ڈاؤن لوڈ شدہ APK پڑھا نہیں جا سکا۔")
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actual.equals(expected, ignoreCase = true)) {
                        Pair<Uri?, String?>(null, "APK کی SHA-256 تصدیق ناکام ہوئی؛ فائل انسٹال نہیں کی گئی۔")
                    } else Pair(apkUri, null)
                } catch (_: Exception) {
                    Pair<Uri?, String?>(null, "APK کی تصدیق نہیں ہو سکی؛ انٹرنیٹ اور ڈاؤن لوڈ چیک کریں۔")
                }
            }
            val verifiedUri = result.first
            if (verifiedUri == null) {
                message = result.second ?: "APK کی تصدیق ناکام ہوئی۔"
                installing = false
                return@launch
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val settings = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settings)
                message = "SHA-256 درست ہے۔ اس ایپ کے لیے 'Allow from this source' فعال کریں، پھر انسٹال دبائیں۔"
                installing = false
                return@launch
            }
            try {
                val install = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(verifiedUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(install)
                message = "SHA-256 تصدیق کامیاب؛ Android انسٹالر کھل گیا ہے۔ اپ ڈیٹ کی تصدیق کریں۔"
            } catch (_: Exception) {
                message = "تصدیق کامیاب مگر انسٹالر نہیں کھل سکا۔ دوبارہ کوشش کریں۔"
            }
            installing = false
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
                    Button(enabled = !installing, onClick = { startApkInstall(latest.checksumUrl) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (installing) "تصدیق ہو رہی ہے…" else "تصدیق کرکے اپ ڈیٹ انسٹال کریں")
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
                        found == null -> "ابھی APK اور SHA-256 فائل والی شائع شدہ ریلیز دستیاب نہیں۔"
                        !isNewerVersion(found.version, currentVersion) -> "آپ کی ایپ تازہ ترین ورژن پر ہے۔"
                        else -> "نیا ورژن دستیاب ہے۔ پہلے ڈاؤن لوڈ کریں، پھر تصدیق کرکے انسٹال کریں۔"
                    }
                    checking = false
                }
            }
        }
    }
}
