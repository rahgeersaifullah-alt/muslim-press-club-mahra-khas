package pk.maahra.muslimpressclub

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

@Composable
fun ClubEntry(context: Context) {
    var signedIn by remember { mutableStateOf(FirebaseAuthRepository().let { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null }) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    if (signedIn) {
        ClubApp(context)
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val repository = remember { FirebaseAuthRepository() }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF3F5F2)) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF245D40), Color(0xFF0D2E22)))
            ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("مسلم پریس کلب", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Text("ماہڑہ خاص", color = Color(0xFFD8B45A), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                Text(
                    "ایپ میں داخل ہونے کے لیے اپنا اصل Google / Gmail اکاؤنٹ استعمال کریں۔",
                    color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (busy) return@Button
                        scope.launch {
                            busy = true
                            message = ""
                            try {
                                val resourceId = context.resources.getIdentifier(
                                    "default_web_client_id", "string", context.packageName
                                )
                                if (resourceId == 0) {
                                    message = "Google Sign-In ابھی Firebase Console میں فعال نہیں۔ منتظم کو Google provider فعال کرکے تازہ google-services.json اپ لوڈ کرنا ہوگا۔"
                                    busy = false
                                    return@launch
                                }
                                val webClientId = context.getString(resourceId)
                                val manager = credentialManager

                                suspend fun requestGoogleId(filterAuthorized: Boolean): String {
                                    val option = GetGoogleIdOption.Builder()
                                        .setServerClientId(webClientId)
                                        .setFilterByAuthorizedAccounts(filterAuthorized)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(option)
                                        .build()
                                    val result = manager.getCredential(context, request)
                                    val credential = result.credential
                                    if (credential is CustomCredential &&
                                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                    ) {
                                        return GoogleIdTokenCredential.createFrom(credential.data).idToken
                                    }
                                    throw IllegalStateException("Google account credential was not returned.")
                                }

                                val idToken = try {
                                    requestGoogleId(true)
                                } catch (noAuthorizedAccount: NoCredentialException) {
                                    requestGoogleId(false)
                                }
                                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                                repository.signInWithGoogleCredential(firebaseCredential) { result ->
                                    busy = false
                                    result.onSuccess {
                                        signedIn = true
                                        message = ""
                                    }.onFailure { error ->
                                        message = "لاگ اِن مکمل نہیں ہوا: ${error.localizedMessage ?: "براہِ کرم دوبارہ کوشش کریں۔"}"
                                    }
                                }
                            } catch (error: GoogleIdTokenParsingException) {
                                busy = false
                                message = "Google اکاؤنٹ کی تصدیق نہیں ہوسکی۔ دوبارہ کوشش کریں۔"
                            } catch (error: Exception) {
                                busy = false
                                message = error.localizedMessage ?: "Google لاگ اِن منسوخ یا ناکام ہوگیا۔"
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF174B35))
                ) {
                    if (busy) CircularProgressIndicator(color = Color(0xFF174B35), modifier = Modifier.height(20.dp))
                    else Text("Google سے لاگ اِن کریں", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(message, color = Color(0xFFFFE2A8), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(18.dp))
                Text("صرف Google کے اصل اکاؤنٹ سے لاگ اِن • موبائل OTP شامل نہیں", color = Color(0xFFD6E5DA), fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
