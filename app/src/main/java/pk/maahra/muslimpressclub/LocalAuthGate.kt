package pk.maahra.muslimpressclub

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val AUTH_PREFS = "club_auth_v1"
private const val AUTH_ITERATIONS = 120_000
private const val AUTH_KEY_BITS = 256

// noBackupFilesDir is cleared on uninstall and is not restored from Android backup.
private fun isUnlockedForVersion(context: Context, version: Int): Boolean = try {
    java.io.File(context.noBackupFilesDir, "admin_unlocked_version").readText() == version.toString()
} catch (_: Exception) { false }

private fun markUnlockedForVersion(context: Context, version: Int) {
    runCatching { java.io.File(context.noBackupFilesDir, "admin_unlocked_version").writeText(version.toString()) }
}

private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(pin.toCharArray(), salt, AUTH_ITERATIONS, AUTH_KEY_BITS)
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } finally {
        spec.clearPassword()
    }
}

private fun createOwnerPin(context: Context, pin: String): Boolean {
    return try {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putString("owner_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("owner_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .putInt("auth_version", 1)
            .commit()
    } catch (_: Exception) {
        false
    }
}

private fun verifyOwnerPin(context: Context, pin: String): Boolean {
    return try {
        val prefs = context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)
        val saltText = prefs.getString("owner_salt", null) ?: return false
        val hashText = prefs.getString("owner_hash", null) ?: return false
        val salt = Base64.decode(saltText, Base64.NO_WRAP)
        val expected = Base64.decode(hashText, Base64.NO_WRAP)
        val actual = derivePinHash(pin, salt)
        java.security.MessageDigest.isEqual(expected, actual)
    } catch (_: Exception) {
        false
    }
}

@Composable
fun LocalAuthGate(context: Context, content: @Composable () -> Unit) {
    val prefs = remember { context.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE) }
    val installedVersion = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
        } catch (_: Exception) { 1 }
    }
    var configured by remember { mutableStateOf(prefs.contains("owner_hash") && prefs.contains("owner_salt")) }
    var unlocked by remember { mutableStateOf(isUnlockedForVersion(context, installedVersion)) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    if (unlocked) {
        content()
        return
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF123D2B), secondary = Color(0xFFD8B45A)), typography = Typography(defaultFontFamily = if (LocalAppLanguage.current == AppLanguage.URDU) FontFamily(Font(R.font.noto_nastaliq_urdu)) else FontFamily.Default)) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF3F5F2)) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { AppLanguageSwitch() }
                Text(appText(LocalAppLanguage.current, "مسلم پریس کلب", "Muslim Press Club"), color = Color(0xFF123D2B), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text(appText(LocalAppLanguage.current, "ماہڑہ خاص — محفوظ انتظامی رسائی", "Maahra Khas — Secure Administration"), color = Color(0xFF8A6A22), fontSize = 14.sp)
                Spacer(Modifier.height(22.dp))
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                        Text(
                            if (configured) appText(LocalAppLanguage.current, "سپر ایڈمن لاگ اِن", "Super Admin Login") else appText(LocalAppLanguage.current, "پہلی مرتبہ سپر ایڈمن PIN بنائیں", "Create Super Admin PIN"),
                            Modifier.fillMaxWidth(), color = Color(0xFF123D2B), fontSize = 19.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.End
                        )
                        Text(
                            if (configured) appText(LocalAppLanguage.current, "اپنا 6 ہندسوں یا اس سے زیادہ کا PIN درج کریں۔", "Enter your PIN (6 digits or more).")
                            else appText(LocalAppLanguage.current, "یہ PIN اسی موبائل پر مرکزی مالک کے ابتدائی لاگ اِن کے لیے ہوگا۔", "This PIN secures the first administrator setup on this device."),
                            Modifier.fillMaxWidth().padding(top = 6.dp), color = Color.DarkGray,
                            fontSize = 12.sp, textAlign = TextAlign.End
                        )
                        OutlinedTextField(
                            value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(12); message = "" },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            label = { Text(if (configured) appText(LocalAppLanguage.current, "سپر ایڈمن PIN", "Super Admin PIN") else appText(LocalAppLanguage.current, "نیا PIN", "New PIN")) },
                            singleLine = true, visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                        if (!configured) {
                            OutlinedTextField(
                                value = confirmPin, onValueChange = { confirmPin = it.filter(Char::isDigit).take(12); message = "" },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                label = { Text(appText(LocalAppLanguage.current, "PIN دوبارہ درج کریں", "Confirm PIN")) },
                                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                        }
                        Button(
                            onClick = {
                                if (pin.length < 6) {
                                    message = "PIN کم از کم 6 ہندسوں کا ہونا چاہیے۔"
                                } else if (!configured && pin != confirmPin) {
                                    message = "دونوں PIN ایک جیسے نہیں ہیں۔"
                                } else if (configured) {
                                    if (verifyOwnerPin(context, pin)) {
                                        markUnlockedForVersion(context, installedVersion)
                                        unlocked = true
                                        message = ""
                                    } else message = "PIN درست نہیں۔ دوبارہ کوشش کریں۔"
                                } else {
                                    if (createOwnerPin(context, pin)) {
                                        markUnlockedForVersion(context, installedVersion)
                                        configured = true
                                        unlocked = true
                                        pin = ""
                                        confirmPin = ""
                                        message = ""
                                    } else message = "PIN محفوظ نہیں ہو سکا۔ دوبارہ کوشش کریں۔"
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                        ) { Text(if (configured) appText(LocalAppLanguage.current, "محفوظ لاگ اِن", "Unlock Admin") else appText(LocalAppLanguage.current, "سپر ایڈمن PIN محفوظ کریں", "Save Super Admin PIN")) }
                        if (message.isNotBlank()) {
                            Text(message, Modifier.fillMaxWidth().padding(top = 8.dp), color = Color(0xFFB3261E), textAlign = TextAlign.End, fontSize = 12.sp)
                        }
                    }
                }
                Text(
                    "سکیورٹی نوٹ: PIN کا خام متن محفوظ نہیں ہوتا؛ salted PBKDF2 hash استعمال ہوتا ہے۔ یہ ابتدائی مقامی ڈیوائس لاک ہے، آن لائن اکاؤنٹ یا متعدد موبائلوں کی شناخت نہیں۔",
                    Modifier.fillMaxWidth().padding(top = 14.dp), color = Color(0xFF65766B),
                    fontSize = 11.sp, textAlign = TextAlign.End
                )
            }
        }
    }
}
