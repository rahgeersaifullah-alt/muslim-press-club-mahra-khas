package pk.maahra.muslimpressclub

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.UUID

private fun createMemberQrBitmap(payload:String, size:Int=720):Bitmap {
    val matrix=QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,size,size)
    return Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888).also { bitmap ->
        for(x in 0 until size) for(y in 0 until size) bitmap.setPixel(x,y,if(matrix[x,y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
}

private fun stableMemberQrPayload(context: android.content.Context, memberNumber: String): String {
    val prefs = context.getSharedPreferences("club_member_qr_v1", android.content.Context.MODE_PRIVATE)
    val key = "token:${memberNumber.trim()}"
    val existing = prefs.getString(key, null)
    if (!existing.isNullOrBlank()) return "MPCMK:2:${memberNumber.trim()}:$existing"
    val token = UUID.randomUUID().toString()
    return if (prefs.edit().putString(key, token).commit()) {
        "MPCMK:2:${memberNumber.trim()}:$token"
    } else {
        "MPCMK:1:${memberNumber.trim()}"
    }
}

/** Validates v2 QR tokens against the local registry; v1 remains readable for old printed codes. */
fun memberNumberFromQrPayload(context: android.content.Context, payload: String): String? {
    val parts = payload.trim().split(":")
    return when {
        parts.size == 3 && parts[0] == "MPCMK" && parts[1] == "1" ->
            parts[2].trim().takeIf { it.isNotEmpty() }
        parts.size == 4 && parts[0] == "MPCMK" && parts[1] == "2" -> {
            val memberNumber = parts[2].trim()
            val savedToken = context.getSharedPreferences("club_member_qr_v1", android.content.Context.MODE_PRIVATE)
                .getString("token:$memberNumber", null)
            memberNumber.takeIf { it.isNotEmpty() && savedToken != null && savedToken == parts[3] }
        }
        else -> null
    }
}

@Composable
fun MemberQrDialog(context: android.content.Context, memberName:String, memberNumber:String, profileId:String, onDismiss:()->Unit) {
    val payload = remember(memberNumber) { stableMemberQrPayload(context, memberNumber) }
    val bitmap=remember(payload){createMemberQrBitmap(payload)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("ممبر کا ذاتی QR کوڈ")},
        text={Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth()){
            Text(memberName);Text("ممبرشپ نمبر: $memberNumber")
            Image(bitmap.asImageBitmap(),contentDescription="ممبر QR کوڈ",modifier=Modifier.size(250.dp))
            Text("یہ کوڈ اسی ممبر کی پروفائل سے منسلک ہے۔ اسے صرف کلب کے مجاز حاضری اسکینر سے اسکین کریں۔")
        }},
        confirmButton={TextButton(onClick=onDismiss){Text("بند کریں")}})
}

@Composable
fun QrAttendanceScanner(context:android.content.Context,onScanned:(String)->Unit) {
    var error by remember { mutableStateOf("") }
    val launcher= rememberLauncherForActivityResult(ScanContract()) { result ->
        if(result.contents!=null) onScanned(result.contents)
        else error="اسکین منسوخ ہوگیا۔"
    }
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.End) {
        Button(onClick={
            val options=ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("ممبر کا QR کوڈ اسکین کریں")
                setBeepEnabled(true)
                setOrientationLocked(false)
            }
            launcher.launch(options)
        },modifier=Modifier.fillMaxWidth()){Text("ممبر کا QR کوڈ اسکین کریں")}
        if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
    }
}
