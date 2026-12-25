package pk.maahra.muslimpressclub

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UsageAuditScreen(context: Context, onBack: () -> Unit) {
    var enabled by remember { mutableStateOf(UsageAudit.consentGiven(context)) }
    var refresh by remember { mutableIntStateOf(0) }
    val log = remember(refresh, enabled) { UsageAudit.read(context) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"), color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            Text(appText(LocalAppLanguage.current, "ایپ استعمال اور وزٹ ریکارڈ", "App Usage and Visit Records"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4D8))) {
                Text("شفافیت: یہ لاگ صرف اسی موبائل میں محفوظ ہے۔ رضامندی کے بغیر کوئی وزٹ/سیشن ریکارڈ نہیں ہوتا اور کوئی ڈیٹا سرور پر نہیں بھیجا جاتا۔ اس لیے دوسرے موبائلوں کی مجموعی انسٹال تعداد یا آف لائن ناکام کوششیں یہاں معلوم نہیں ہوسکتیں۔", Modifier.padding(12.dp), color = Color(0xFF654B16), fontSize = 12.sp, textAlign = TextAlign.End)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    UsageAudit.setConsent(context, it)
                    refresh++
                })
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(appText(LocalAppLanguage.current, "استعمال کے اعدادوشمار کی رضامندی", "Consent to Usage Analytics"), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold)
                    Text(if (enabled) "فعال — صرف مقامی ریکارڈ" else "بند — کوئی نیا ریکارڈ نہیں", color = Color.Gray, fontSize = 11.sp)
                }
            }
            Text("محفوظ اندراجات: ${log.length()}", Modifier.fillMaxWidth().padding(top = 8.dp), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            Text("اس ڈیوائس پر ایپ کھولنے کے واقعات: ${UsageAudit.eventCount(context, "app_foreground")}", Modifier.fillMaxWidth(), color = Color.DarkGray, fontSize = 12.sp, textAlign = TextAlign.End)
            Text("اس ڈیوائس پر وزٹ: ${UsageAudit.eventCount(context, "section_visit")}", Modifier.fillMaxWidth(), color = Color.DarkGray, fontSize = 12.sp, textAlign = TextAlign.End)
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(log.length()) { index ->
                val item = log.optJSONObject(log.length() - 1 - index) ?: JSONObject()
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                        Text(item.optString("detail"), color = Color(0xFF123D2B), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        Text(item.optString("dateTime"), color = Color.DarkGray, fontSize = 11.sp)
                        Text("ڈیوائس: ${item.optString("deviceModel")} • Android ${item.optString("androidVersion")} • App ${item.optString("appVersion")}", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}
