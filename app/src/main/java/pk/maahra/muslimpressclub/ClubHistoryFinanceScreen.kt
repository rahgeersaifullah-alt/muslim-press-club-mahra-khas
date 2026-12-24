package pk.maahra.muslimpressclub

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Term(val id:String,val no:String,val name:String,val office:String,val start:String,val end:String)
private data class Fee(val id:String,val no:String,val name:String,val month:String,val due:Double,val paid:Double,val receipt:String,val date:String,val kind:String="MONTHLY")

private fun readTerms(c:Context):List<Term> = try {
 val a=JSONArray(c.getSharedPreferences("club_history_v1",0).getString("terms","[]") ?: "[]")
 (0 until a.length()).map { val o=a.getJSONObject(it); Term(o.optString("id"),o.optString("no"),o.optString("name"),o.optString("office"),o.optString("start"),o.optString("end")) }
} catch(_:Exception){emptyList()}
private fun saveTerms(c:Context,l:List<Term>){
 val a=JSONArray(); l.forEach { a.put(JSONObject().put("id",it.id).put("no",it.no).put("name",it.name).put("office",it.office).put("start",it.start).put("end",it.end)) }
 c.getSharedPreferences("club_history_v1",0).edit().putString("terms",a.toString()).apply()
}
private fun readFees(c:Context):List<Fee> = try {
 val a=JSONArray(c.getSharedPreferences("club_history_v1",0).getString("fees","[]") ?: "[]")
 (0 until a.length()).map { val o=a.getJSONObject(it); Fee(o.optString("id"),o.optString("no"),o.optString("name"),o.optString("month"),o.optDouble("due"),o.optDouble("paid"),o.optString("receipt"),o.optString("date"),o.optString("kind","MONTHLY")) }
} catch(_:Exception){emptyList()}
private fun saveFees(c:Context,l:List<Fee>){
 val a=JSONArray(); l.forEach { a.put(JSONObject().put("id",it.id).put("no",it.no).put("name",it.name).put("month",it.month).put("due",it.due).put("paid",it.paid).put("receipt",it.receipt).put("date",it.date).put("kind",it.kind)) }
 c.getSharedPreferences("club_history_v1",0).edit().putString("fees",a.toString()).apply()
}
private fun isoToday():String=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
private fun isIsoDate(value:String):Boolean=try{
 val f=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false}
 val p=java.text.ParsePosition(0); val d=f.parse(value.trim(),p)
 d!=null && p.index==value.trim().length
}catch(_:Exception){false}
private fun feePenalty(f:Fee,today:String,monthlyPenalty:Double,annualPenalty:Double):Double{
 if(f.kind=="JOIN" || f.due<=0.0) return 0.0
 val dueDate=when(f.kind){
  "MONTHLY" -> if(f.month.matches(Regex("\\d{4}-\\d{2}"))) "${f.month}-05" else return 0.0
  "ANNUAL" -> if(f.month.matches(Regex("\\d{4}"))) "${f.month}-01-05" else return 0.0
  else -> return 0.0
 }
 val checkDate=if(f.paid>=f.due){
  if(!isIsoDate(f.date)) return 0.0
  f.date.trim()
 }else today
 return if(checkDate>dueDate) if(f.kind=="ANNUAL") annualPenalty else monthlyPenalty else 0.0
}

@Composable
fun ClubHistoryFinanceScreen(context:Context,onBack:()->Unit){
 val terms=remember { mutableStateListOf<Term>().also{it.addAll(readTerms(context))} }
 val fees=remember { mutableStateListOf<Fee>().also{it.addAll(readFees(context))} }
 val prefs=context.getSharedPreferences("club_fee_policy_v1",Context.MODE_PRIVATE)
 var monthlyPenalty by remember{mutableStateOf(prefs.getFloat("monthlyPenalty",100f).toString())}
 var annualPenalty by remember{mutableStateOf(prefs.getFloat("annualPenalty",100f).toString())}
 var no by remember{mutableStateOf("")}; var name by remember{mutableStateOf("")}; var office by remember{mutableStateOf("")}
 var start by remember{mutableStateOf("")}; var end by remember{mutableStateOf("")}
 var fno by remember{mutableStateOf("")}; var fname by remember{mutableStateOf("")}; var month by remember{mutableStateOf("")}
 var due by remember{mutableStateOf("")}; var paid by remember{mutableStateOf("")}; var receipt by remember{mutableStateOf("")}; var date by remember{mutableStateOf("")}
 var kind by remember{mutableStateOf("MONTHLY")}
 var filter by remember{mutableStateOf("")}; var year by remember{mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString())}; var msg by remember{mutableStateOf("")}
 val monthlyFine=monthlyPenalty.toDoubleOrNull()?.coerceAtLeast(0.0)?:100.0
 val annualFine=annualPenalty.toDoubleOrNull()?.coerceAtLeast(0.0)?:100.0
 val today=isoToday()
 val filtered=fees.filter{filter.isBlank() || it.no.contains(filter.trim(),true)}
 val annual=filtered.filter{it.kind=="MONTHLY"&&it.month.startsWith(year.trim())}
 val sumDue=annual.sumOf{it.due}; val sumPaid=annual.sumOf{it.paid}
 val allPenalties=filtered.sumOf{feePenalty(it,today,monthlyFine,annualFine)}
 val totalOutstanding=filtered.sumOf{(it.due-it.paid).coerceAtLeast(0.0)+feePenalty(it,today,monthlyFine,annualFine)}
 Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))){
  Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),verticalAlignment=Alignment.CenterVertically){
   TextButton(onClick=onBack){Text(appText(LocalAppLanguage.current, "واپس", "Back"),color=Color.White)}; Spacer(Modifier.weight(1f))
   Column(horizontalAlignment=Alignment.End){Text("عہدوں کی تاریخ اور مالیاتی نظام",color=Color.White,fontWeight=FontWeight.Bold,fontSize=18.sp);Text("ماہانہ فیس، سالانہ ممبرشپ، داخلہ فیس اور جرمانے",color=Color(0xFFD8B45A),fontSize=11.sp)}
  }
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),horizontalAlignment=Alignment.End){
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("عہدے کی مدت درج کریں",fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
     OutlinedTextField(name,{name=it},label={Text(appText(LocalAppLanguage.current, "رکن کا نام", "Member Name"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(no,{no=it},label={Text(appText(LocalAppLanguage.current, "ممبرشپ نمبر", "Membership Number"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(office,{office=it},label={Text("عہدہ، مثلاً صدر / جنرل سیکرٹری")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(start,{start=it},label={Text("آغاز کی تاریخ YYYY-MM-DD")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(end,{end=it},label={Text("اختتام کی تاریخ، موجودہ ہو تو خالی چھوڑیں")},modifier=Modifier.fillMaxWidth())
     Button(onClick={
      if(name.isBlank()||no.isBlank()||office.isBlank()||!isIsoDate(start)) msg="نام، ممبرشپ نمبر، عہدہ اور درست آغاز کی تاریخ درج کریں۔"
      else {terms.add(0,Term(System.currentTimeMillis().toString(),no.trim(),name.trim(),office.trim(),start.trim(),end.trim()));saveTerms(context,terms.toList());name="";no="";office="";start="";end="";msg="عہدے کی مدت محفوظ ہوگئی؛ پرانی مدت برقرار ہے۔"}
     },modifier=Modifier.fillMaxWidth()){Text("عہدے کی مدت محفوظ کریں")}
    }
   }
   Spacer(Modifier.height(10.dp))
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("فیس / ممبرشپ کی وصولی درج کریں",fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
     Text("قسم منتخب کریں؛ ہر قسم کا حساب الگ محفوظ ہوگا۔",fontSize=11.sp,color=Color.Gray)
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
      listOf("MONTHLY" to "ماہانہ فیس","ANNUAL" to "سالانہ فیس","JOIN" to "نئی / دوبارہ داخلہ").forEach{(value,label)->
       Button(onClick={kind=value;due=when(value){"ANNUAL"->"2000";"JOIN"->"5000";else->""};month=""},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp,vertical=8.dp),colors=ButtonDefaults.buttonColors(containerColor=if(kind==value)Color(0xFF123D2B)else Color(0xFF75877C))){Text(label,fontSize=10.sp)}
      }
     }
     OutlinedTextField(fname,{fname=it},label={Text(appText(LocalAppLanguage.current, "رکن کا نام", "Member Name"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(fno,{fno=it},label={Text(appText(LocalAppLanguage.current, "ممبرشپ نمبر", "Membership Number"))},modifier=Modifier.fillMaxWidth())
     if(kind!="JOIN") OutlinedTextField(month,{month=it},label={Text(if(kind=="MONTHLY")"مہینہ YYYY-MM" else "سال YYYY")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(due,{due=it},label={Text("واجب الادا رقم روپے (ماہانہ فیس کلب مقرر کرے)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     OutlinedTextField(paid,{paid=it},label={Text("جمع شدہ رقم روپے")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     OutlinedTextField(receipt,{receipt=it},label={Text("رسید نمبر")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(date,{date=it},label={Text("ادائیگی کی تاریخ YYYY-MM-DD")},modifier=Modifier.fillMaxWidth())
     Button(onClick={
      val d=due.toDoubleOrNull();val p=paid.toDoubleOrNull()
      val periodOk=when(kind){"MONTHLY"->month.matches(Regex("\\d{4}-\\d{2}"));"ANNUAL"->month.matches(Regex("\\d{4}"));else->true}
      val duplicate=kind!="JOIN"&&fees.any{it.no==fno.trim()&&it.month==month.trim()&&it.kind==kind}
      if(fname.isBlank()||fno.isBlank()||!periodOk||d==null||p==null||d<0||p<0||p>d) msg="نام، ممبرشپ نمبر، درست مدت اور ایسی رقم درج کریں جس میں جمع شدہ رقم واجب الادا سے زیادہ نہ ہو۔"
      else if(p>0 && !isIsoDate(date)) msg="رقم وصول ہوئی ہے، اس لیے درست ادائیگی کی تاریخ YYYY-MM-DD درج کریں۔"
      else if(duplicate) msg="اس ممبر کی اس مدت کی فیس پہلے درج ہے؛ ڈپلیکیٹ اندراج نہیں کیا۔"
      else {
       val period=if(kind=="JOIN")"JOIN" else month.trim()
       fees.add(0,Fee(System.currentTimeMillis().toString(),fno.trim(),fname.trim(),period,d,p,receipt.trim(),date.trim(),kind))
       saveFees(context,fees.toList())
       fname="";fno="";month="";due="";paid="";receipt="";date=""
       msg=when(kind){"JOIN"->"داخلہ / دوبارہ ممبرشپ فیس 5,000 روپے کا ریکارڈ محفوظ ہوگیا۔";"ANNUAL"->"سالانہ ممبرشپ فیس 2,000 روپے کا ریکارڈ محفوظ ہوگیا۔";else->"ماہانہ فیس کا حساب محفوظ ہوگیا۔"}
      }
     },modifier=Modifier.fillMaxWidth()){Text("فیس / ممبرشپ ریکارڈ محفوظ کریں")}
    }
   }
   Card(Modifier.fillMaxWidth().padding(top=10.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("تاخیری جرمانے کی پالیسی",fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=16.sp)
     Text("ماہانہ فیس ہر ماہ کی 5 تاریخ تک؛ سالانہ فیس ہر سال 5 جنوری تک۔ اس کے بعد ایک مرتبہ جرمانہ لگے گا۔",fontSize=12.sp)
     OutlinedTextField(monthlyPenalty,{monthlyPenalty=it.filter{ch->ch.isDigit()||ch=='.'}},label={Text("ماہانہ تاخیری جرمانہ (ڈیفالٹ 100 روپے)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     OutlinedTextField(annualPenalty,{annualPenalty=it.filter{ch->ch.isDigit()||ch=='.'}},label={Text("سالانہ تاخیری جرمانہ (ڈیفالٹ 100 روپے)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     Button(onClick={
      val m=monthlyPenalty.toFloatOrNull();val a=annualPenalty.toFloatOrNull()
      if(m==null||a==null||m<0||a<0) msg="جرمانے کی درست رقم درج کریں۔"
      else {prefs.edit().putFloat("monthlyPenalty",m).putFloat("annualPenalty",a).apply();msg="تاخیری جرمانے کی پالیسی محفوظ ہوگئی۔"}
     },modifier=Modifier.fillMaxWidth()){Text("جرمانے کی پالیسی محفوظ کریں")}
    }
   }
   Text("مالیاتی خلاصہ",modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123D2B))
   OutlinedTextField(filter,{filter=it},label={Text("ممبرشپ نمبر سے فلٹر کریں")},modifier=Modifier.fillMaxWidth())
   OutlinedTextField(year,{year=it},label={Text("سال YYYY")},modifier=Modifier.fillMaxWidth())
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("ماہانہ فیس کا کل واجب الادا: "+ "%.2f".format(sumDue)+" روپے")
     Text("ماہانہ فیس کل جمع شدہ: "+ "%.2f".format(sumPaid)+" روپے")
     Text("ماہانہ فیس کا اصل بقایا: "+ "%.2f".format((sumDue-sumPaid).coerceAtLeast(0.0))+" روپے",color=Color(0xFFB3261E),fontWeight=FontWeight.Bold)
     Text("تمام درج شدہ مدات کے تاخیری جرمانے: "+ "%.2f".format(allPenalties)+" روپے")
     Text("کل بقایا بمع جرمانہ: "+ "%.2f".format(totalOutstanding)+" روپے",color=Color(0xFFB3261E),fontWeight=FontWeight.Bold)
     Text("ماہانہ مکمل ادا شدہ: "+annual.count{it.due>0&&it.paid>=it.due}+" • جزوی/غیر ادا شدہ: "+annual.count{it.due>it.paid})
     Text("درج شدہ ماہ: "+annual.size)
    }
   }
   Text("عہدوں کی سابقہ تاریخ",modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
   terms.filter{filter.isBlank()||it.no.contains(filter.trim(),true)}.forEach{
    Card(Modifier.fillMaxWidth().padding(top=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
     Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.End){
      Text(it.name+" • "+it.office,fontWeight=FontWeight.Bold)
      Text("ممبرشپ: "+it.no+" • "+it.start+" تا "+if(it.end.isBlank()) "تاحال" else it.end,fontSize=12.sp)
     }
    }
   }
   Text("فیس اور جرمانوں کا ریکارڈ",modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
   filtered.forEach{fee->
    val penalty=feePenalty(fee,today,monthlyFine,annualFine)
    val kindLabel=when(fee.kind){"JOIN"->"داخلہ / دوبارہ ممبرشپ";"ANNUAL"->"سالانہ ممبرشپ";else->"ماہانہ فیس"}
    val periodLabel=when(fee.kind){"JOIN"->"داخلہ";"ANNUAL"->"سال "+fee.month;else->fee.month}
    Card(Modifier.fillMaxWidth().padding(top=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
     Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.End){
      Text(fee.name+" • "+kindLabel,fontWeight=FontWeight.Bold)
      Text("ممبرشپ: "+fee.no+" • "+periodLabel,fontSize=12.sp)
      Text("واجب الادا: "+fee.due+" • جمع: "+fee.paid+" • اصل بقایا: "+(fee.due-fee.paid).coerceAtLeast(0.0),fontSize=12.sp)
      Text("تاخیری جرمانہ: "+penalty+" روپے • کل بقایا: "+((fee.due-fee.paid).coerceAtLeast(0.0)+penalty)+" روپے",fontSize=12.sp,color=if(penalty>0)Color(0xFFB3261E)else Color(0xFF237447))
      Text("رسید: "+fee.receipt+" • تاریخ: "+fee.date,fontSize=11.sp)
     }
    }
   }
   if(msg.isNotBlank()) Text(msg,color=Color(0xFF123D2B),modifier=Modifier.padding(top=8.dp))
   Text("پرانے مالیاتی ریکارڈ برقرار ہیں۔ نئی فیس میں ماہانہ آخری تاریخ ہر ماہ 5 تاریخ، سالانہ آخری تاریخ 5 جنوری، اور دونوں کے لیے ڈیفالٹ ایک مرتبہ 100 روپے جرمانہ ہے۔ داخلہ / دوبارہ داخلہ 5,000 اور سالانہ فیس 2,000 روپے ہے۔",color=Color(0xFF8A5A12),fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
  }
 }
}
