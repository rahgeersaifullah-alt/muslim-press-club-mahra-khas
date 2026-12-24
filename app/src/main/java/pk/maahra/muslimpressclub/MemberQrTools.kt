package pk.maahra.muslimpressclub

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.journeyapps.barcodescanner.IntentIntegrator

private fun createMemberQrBitmap(payload:String, size:Int=720):Bitmap {
    val matrix=QRCodeWriter().encode(payload,BarcodeFormat.QR_CODE,size,size)
    return Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888).also { bitmap ->
        for(x in 0 until size) for(y in 0 until size) bitmap.setPixel(x,y,if(matrix[x,y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
}

@Composable
fun MemberQrDialog(memberName:String, memberNumber:String, profileId:String, onDismiss:()->Unit) {
    val bitmap=remember(memberNumber){createMemberQrBitmap("MPCMK:1:$memberNumber")}
    AlertDialog(onDismissRequest=onDismiss,title={Text("ممبر کا ذاتی QR کوڈ")},
        text={Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth()){
            Text(memberName);Text("ممبرشپ نمبر: $memberNumber")
            Image(bitmap.asImageBitmap(),contentDescription="ممبر QR کوڈ",modifier=Modifier.size(250.dp))
            Text("یہ کوڈ اسی ممبر کی پروفائل سے منسلک ہے۔ اسے صرف کلب کے مجاز حاضری اسکینر سے اسکین کریں۔")
        }},
        confirmButton={TextButton(onClick=onDismiss){Text("بند کریں")}})
}

@Composable
fun QrAttendanceScanner(context:Context,onScanned:(String)->Unit) {
    val activity=context as? Activity
    var error by remember { mutableStateOf("") }
    val launcher= rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val scan=IntentIntegrator.parseActivityResult(result.resultCode,result.data)
        if(scan?.contents!=null) onScanned(scan.contents) else if(result.resultCode==Activity.RESULT_CANCELED) error="اسکین منسوخ ہوگیا۔"
    }
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.End) {
        Button(onClick={
            if(activity==null) error="اسکینر صرف ایپ کی اسکرین سے کھولا جا سکتا ہے۔"
            else {
                val intent=IntentIntegrator(activity).setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                    .setPrompt("ممبر کا QR کوڈ اسکین کریں").setBeepEnabled(true)
                    .setOrientationLocked(false).createScanIntent()
                launcher.launch(intent)
            }
        },modifier=Modifier.fillMaxWidth()){Text("ممبر کا QR کوڈ اسکین کریں")}
        if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
    }
}
