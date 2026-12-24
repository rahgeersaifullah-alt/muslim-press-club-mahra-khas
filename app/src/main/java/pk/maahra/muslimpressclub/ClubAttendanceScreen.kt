package pk.maahra.muslimpressclub

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class AttendanceEntry(val id:String,val meeting:String,val date:String,val memberNo:String,val memberName:String,val status:String,val scheduled:String,val arrival:String,val lateMinutes:Int,val notes:String,val durationMinutes:Int=60,val fineAmount:Double=0.0)

private fun readAttendance(context:Context):List<AttendanceEntry> = try {
 val a=JSONArray(context.getSharedPreferences("club_attendance_v1",Context.MODE_PRIVATE).getString("entries","[]") ?: "[]")
 (0 until a.length()).map { i -> val o=a.getJSONObject(i); AttendanceEntry(o.optString("id"),o.optString("meeting"),o.optString("date"),o.optString("memberNo"),o.optString("memberName"),o.optString("status"),o.optString("scheduled"),o.optString("arrival"),o.optInt("lateMinutes"),o.optString("notes"),o.optInt("durationMinutes",60),o.optDouble("fineAmount",0.0)) }
} catch(_:Exception){ emptyList() }

private fun saveAttendance(context:Context,entries:List<AttendanceEntry>){
 val a=JSONArray()
 entries.forEach { e -> a.put(JSONObject().put("id",e.id).put("meeting",e.meeting).put("date",e.date).put("memberNo",e.memberNo).put("memberName",e.memberName).put("status",e.status).put("scheduled",e.scheduled).put("arrival",e.arrival).put("lateMinutes",e.lateMinutes).put("notes",e.notes).put("durationMinutes",e.durationMinutes).put("fineAmount",e.fineAmount)) }
 context.getSharedPreferences("club_attendance_v1",Context.MODE_PRIVATE).edit().putString("entries",a.toString()).apply()
}

private fun attendanceMemberName(context:Context,number:String):String? = try {
 val a=JSONArray(context.getSharedPreferences("club_members_v2",Context.MODE_PRIVATE).getString("profiles","[]") ?: "[]")
 (0 until a.length()).firstNotNullOfOrNull { i ->
  val fields=a.getJSONObject(i).optJSONArray("fields")
  if(fields!=null && fields.length()>1 && fields.optString(1).trim().equals(number.trim(),true)) fields.optString(0).trim().takeIf{it.isNotEmpty()} else null
 }
} catch(_:Exception){null}

private fun attendanceMemberFromQr(context:Context,payload:String):Pair<String,String>? = try {
 val scannedNumber = memberNumberFromQrPayload(context, payload) ?: return null
 try {
  val memberNumber=scannedNumber
  val a=JSONArray(context.getSharedPreferences("club_members_v2",Context.MODE_PRIVATE).getString("profiles","[]") ?: "[]")
  (a.length()-1 downTo 0).firstNotNullOfOrNull { i ->
   val o=a.getJSONObject(i)
   val fields=o.optJSONArray("fields")
   if(fields!=null && fields.length()>1 && fields.optString(1).trim().equals(memberNumber,true)) fields.optString(0).trim().takeIf{it.isNotEmpty()}?.let{itName->memberNumber to itName} else null
  }
 }
} catch(_:Exception){null}

private fun attendanceMinutes(value:String):Int? = try {
 val format=SimpleDateFormat("HH:mm",Locale.US).apply{isLenient=false}
 val position=ParsePosition(0)
 val parsed=format.parse(value.trim(),position)
 if(parsed==null || position.index!=value.trim().length) null else {
  val calendar=Calendar.getInstance().apply{time=parsed}
  calendar.get(Calendar.HOUR_OF_DAY)*60+calendar.get(Calendar.MINUTE)
 }
} catch(_:Exception){null}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubAttendanceScreen(context:Context,onBack:()->Unit){
 val entries=remember{mutableStateListOf<AttendanceEntry>().also{it.addAll(readAttendance(context))}}
 var meeting by remember{mutableStateOf("")};var date by remember{mutableStateOf("")};var memberNo by remember{mutableStateOf("")}
 var scheduled by remember{mutableStateOf("10:00")};var duration by remember{mutableStateOf("90")};var arrival by remember{mutableStateOf("")};var status by remember{mutableStateOf("حاضر")}
 var notes by remember{mutableStateOf("")};var search by remember{mutableStateOf("")};var message by remember{mutableStateOf("")};var expanded by remember{mutableStateOf(false)}
 val statuses=listOf("حاضر","غیر حاضر","رخصت")
 val filtered=entries.filter{search.isBlank()||it.meeting.contains(search,true)||it.memberNo.contains(search,true)||it.memberName.contains(search,true)||it.date.contains(search,true)}
 val present=filtered.count{it.status=="حاضر"};val absent=filtered.count{it.status=="غیر حاضر"};val leave=filtered.count{it.status=="رخصت"};val totalFines=filtered.sumOf{it.fineAmount}
 val scheduledMinutes=attendanceMinutes(scheduled);val arrivalMinutes=attendanceMinutes(arrival)
 val durationMinutes=duration.toIntOrNull()?.takeIf{it>0};val late=if(status=="حاضر"&&scheduledMinutes!=null&&arrivalMinutes!=null&&durationMinutes!=null)(arrivalMinutes-scheduledMinutes).coerceAtLeast(0).coerceAtMost(durationMinutes) else 0
 val fine=when{status=="غیر حاضر"->300.0;status=="رخصت"->0.0;durationMinutes==null->0.0;else->(300.0*late/durationMinutes).coerceIn(0.0,300.0)}
 Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))){
  Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){
   TextButton(onClick=onBack){Text(appText(LocalAppLanguage.current, "واپس", "Back"),color=Color.White)};Spacer(Modifier.weight(1f));Text(appText(LocalAppLanguage.current, "اجلاس حاضری اور تاخیر", "Meeting Attendance & Lateness"),color=Color.White,fontWeight=FontWeight.Bold,fontSize=18.sp)
  }
  Column(Modifier.weight(1f).padding(12.dp)){
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text(appText(LocalAppLanguage.current, "حاضری درج کریں", "Record Attendance"),color=Color(0xFF123D2B),fontWeight=FontWeight.Bold,fontSize=17.sp)
     OutlinedTextField(meeting,{meeting=it},label={Text(appText(LocalAppLanguage.current, "اجلاس / میٹنگ کا عنوان", "Meeting Title"))},modifier=Modifier.fillMaxWidth())
     OutlinedButton(onClick={
      val mins=duration.toIntOrNull()
      if(meeting.isBlank()||date.isBlank()||attendanceMinutes(scheduled)==null||mins==null||mins<=0) message="نوٹیفکیشن کے لیے عنوان، تاریخ، درست وقت اور دورانیہ درج کریں۔"
      else { val endTotal=(attendanceMinutes(scheduled)!!+mins)%1440; val end=String.format(Locale.US,"%02d:%02d",endTotal/60,endTotal%60); val text="مسلم پریس کلب ماہڑہ خاص\nاجلاس: $meeting\nتاریخ: $date\nآغاز: $scheduled\nاختتام: $end\nدورانیہ: $mins منٹ\nوقت پر تشریف لائیں۔ مکمل غیر حاضری پر 300 روپے اور تاخیر پر 300 روپے کو اجلاس کے دورانیے کے تناسب سے جرمانہ ہوگا۔ ماہانہ ممبرشپ فیس الگ ہے۔"; val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text); context.startActivity(Intent.createChooser(send,"اجلاس کا نوٹیفکیشن شیئر کریں")) }
     },modifier=Modifier.fillMaxWidth()){Text(appText(LocalAppLanguage.current, "اجلاس کا نوٹیفکیشن تیار / شیئر کریں", "Create / Share Meeting Notice"))}

     OutlinedTextField(date,{date=it},label={Text(appText(LocalAppLanguage.current, "تاریخ YYYY-MM-DD", "Date YYYY-MM-DD"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(memberNo,{memberNo=it},label={Text(appText(LocalAppLanguage.current, "ممبرشپ نمبر", "Membership Number"))},modifier=Modifier.fillMaxWidth())
     val memberName=attendanceMemberName(context,memberNo)
     Text(if(memberNo.isBlank())"ممبرشپ نمبر درج کریں" else if(memberName!=null)"رجسٹرڈ رکن: "+memberName else "یہ نمبر ممبران کے ریکارڈ میں موجود نہیں",modifier=Modifier.fillMaxWidth(),color=if(memberName==null&&memberNo.isNotBlank())Color(0xFFB3261E)else Color(0xFF237447),fontSize=12.sp)
     QrAttendanceScanner(context){ payload ->
      val found=attendanceMemberFromQr(context,payload)
      if(found==null) message="یہ QR کوڈ کلب کے کسی رجسٹرڈ ممبر کا نہیں ہے۔"
      else {
       val now=Date()
       val scanDate=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(now)
       val scanTime=SimpleDateFormat("HH:mm",Locale.US).format(now)
       memberNo=found.first; date=scanDate; arrival=scanTime; status="حاضر"
       when {
        meeting.isBlank() -> message="ممبر کی تصدیق ہوگئی؛ پہلے اجلاس کا عنوان درج کریں، پھر دوبارہ اسکین کریں تاکہ حاضری خود محفوظ ہو۔"
        scheduledMinutes==null || durationMinutes==null -> message="ممبر کی تصدیق ہوگئی؛ خودکار حاضری کے لیے مقررہ وقت اور اجلاس کا دورانیہ درست درج کریں۔"
        entries.any{it.meeting.equals(meeting.trim(),true)&&it.date==scanDate&&it.memberNo.equals(found.first,true)} -> message="اس اجلاس میں اس ممبر کی حاضری پہلے ہی درج ہے۔"
        else -> {
         val scanMinutes=attendanceMinutes(scanTime) ?: 0
         val scanLate=(scanMinutes-scheduledMinutes!!).coerceAtLeast(0).coerceAtMost(durationMinutes!!)
         val scanFine=300.0*scanLate/durationMinutes!!
         val entry=AttendanceEntry(System.currentTimeMillis().toString(),meeting.trim(),scanDate,found.first,found.second,"حاضر",scheduled.trim(),scanTime,scanLate,"QR اسکین کے ذریعے خودکار حاضری",durationMinutes!!,scanFine)
         entries.add(0,entry); saveAttendance(context,entries.toList())
         memberNo=""; arrival=""; notes=""
         message="QR تصدیق ہوگئی؛ "+found.second+" کی حاضری خودکار طور پر محفوظ ہوگئی۔"
        }
       }
      }
     }
     OutlinedTextField(scheduled,{scheduled=it},label={Text(appText(LocalAppLanguage.current, "اجلاس کا مقررہ وقت (24 گھنٹے، HH:mm)", "Scheduled Meeting Time (24-hour, HH:mm)"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(duration,{duration=it.filter{ch->ch.isDigit()}},label={Text(appText(LocalAppLanguage.current, "اجلاس کا دورانیہ منٹس میں (مثلاً 60، 90، 120)", "Meeting Duration in Minutes (e.g. 60, 90, 120)"))},modifier=Modifier.fillMaxWidth())
     ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it},modifier=Modifier.fillMaxWidth()){
      OutlinedTextField(value=status,onValueChange={},readOnly=true,label={Text(appText(LocalAppLanguage.current, "حاضری کی کیفیت", "Attendance Status"))},trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)},modifier=Modifier.menuAnchor().fillMaxWidth())
      ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){statuses.forEach{s->DropdownMenuItem(text={Text(s)},onClick={status=s;expanded=false})}}
     }
     OutlinedTextField(arrival,{arrival=it},label={Text(appText(LocalAppLanguage.current, "آمد کا وقت (HH:mm، اگر حاضر ہوں)", "Arrival Time (HH:mm, if present)"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(notes,{notes=it},label={Text(appText(LocalAppLanguage.current, "نوٹس / غیر حاضری کی وجہ", "Notes / Reason for Absence"))},modifier=Modifier.fillMaxWidth(),minLines=2)
     Text("حساب شدہ تاخیر: "+late+" منٹ • متوقع جرمانہ: "+String.format(Locale.US,"%.2f",fine)+" روپے",modifier=Modifier.fillMaxWidth(),color=Color(0xFF8A6A22),fontWeight=FontWeight.Bold)
     Button(onClick={
      val name=attendanceMemberName(context,memberNo)
      when{
       meeting.isBlank()||date.isBlank()||memberNo.isBlank()->message="اجلاس، تاریخ اور ممبرشپ نمبر ضروری ہیں۔"
       name==null->message="صرف رجسٹرڈ ممبر کا درست نمبر درج کریں۔"
       status=="حاضر"&&(scheduledMinutes==null||arrivalMinutes==null)->message="مقررہ اور آمد کا وقت HH:mm کی درست شکل میں درج کریں۔"
       durationMinutes==null->message="اجلاس کا دورانیہ منٹس میں درست درج کریں۔"
       entries.any{it.meeting.equals(meeting.trim(),true)&&it.date==date.trim()&&it.memberNo.equals(memberNo.trim(),true)}->message="اس اجلاس میں اس رکن کی حاضری پہلے درج ہے۔"
       else->{entries.add(0,AttendanceEntry(System.currentTimeMillis().toString(),meeting.trim(),date.trim(),memberNo.trim(),name,status,scheduled.trim(),arrival.trim(),late,notes.trim(),durationMinutes!!,fine));saveAttendance(context,entries.toList());memberNo="";arrival="";notes="";message="حاضری محفوظ ہوگئی۔"}
      }
     },modifier=Modifier.fillMaxWidth()){Text(appText(LocalAppLanguage.current, "حاضری محفوظ کریں", "Save Attendance"))}
     if(message.isNotBlank())Text(message,modifier=Modifier.fillMaxWidth(),color=Color(0xFF123D2B))
    }
   }
   Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.SpaceBetween){Text("رخصت: "+leave,color=Color.Gray);Text("غیر حاضر: "+absent,color=Color(0xFFB3261E));Text("حاضر: "+present,color=Color(0xFF237447),fontWeight=FontWeight.Bold)}
   Text("اس فہرست کے اجلاس جرمانے: "+String.format(Locale.US,"%.2f",totalFines)+" روپے • ماہانہ ممبرشپ فیس اس سے الگ ہے",modifier=Modifier.fillMaxWidth(),color=Color(0xFFB3261E),fontWeight=FontWeight.Bold)
   OutlinedTextField(search,{search=it},label={Text(appText(LocalAppLanguage.current, "اجلاس، تاریخ، نام یا نمبر سے تلاش", "Search by meeting, date, name or number"))},modifier=Modifier.fillMaxWidth())
   LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=8.dp)){
    items(filtered,key={it.id}){e->Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
     Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.End){
      Text(e.meeting+" • "+e.date,fontWeight=FontWeight.Bold,color=Color(0xFF123D2B));Text(e.memberName+" • "+e.memberNo+" • "+e.status)
      Text("مقررہ: "+e.scheduled+" • دورانیہ: "+e.durationMinutes+" منٹ • آمد: "+(e.arrival.ifBlank{"—"})+" • تاخیر: "+e.lateMinutes+" منٹ",fontSize=12.sp)
      Text("اجلاس جرمانہ: "+String.format(Locale.US,"%.2f",e.fineAmount)+" روپے",fontWeight=FontWeight.Bold,color=Color(0xFFB3261E))
      if(e.notes.isNotBlank())Text(e.notes,fontSize=12.sp,color=Color.Gray)
      TextButton(onClick={entries.remove(e);saveAttendance(context,entries.toList())}){Text(appText(LocalAppLanguage.current, "یہ حاضری حذف کریں", "Delete This Attendance"),color=Color(0xFFB3261E))}
     }
    }}
   }
   Text("یہ ریکارڈ اسی موبائل میں محفوظ ہے؛ متعدد موبائلوں پر مشترکہ ریکارڈ کے لیے محفوظ آن لائن ڈیٹابیس درکار ہے۔",color=Color(0xFF8A6A22),fontSize=10.sp)
  }
 }
}
