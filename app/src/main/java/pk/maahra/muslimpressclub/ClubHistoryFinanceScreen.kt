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

private data class Term(val id:String,val no:String,val name:String,val office:String,val start:String,val end:String)
private data class Fee(val id:String,val no:String,val name:String,val month:String,val due:Double,val paid:Double,val receipt:String,val date:String)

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
 (0 until a.length()).map { val o=a.getJSONObject(it); Fee(o.optString("id"),o.optString("no"),o.optString("name"),o.optString("month"),o.optDouble("due"),o.optDouble("paid"),o.optString("receipt"),o.optString("date")) }
} catch(_:Exception){emptyList()}
private fun saveFees(c:Context,l:List<Fee>){
 val a=JSONArray(); l.forEach { a.put(JSONObject().put("id",it.id).put("no",it.no).put("name",it.name).put("month",it.month).put("due",it.due).put("paid",it.paid).put("receipt",it.receipt).put("date",it.date)) }
 c.getSharedPreferences("club_history_v1",0).edit().putString("fees",a.toString()).apply()
}

@Composable
fun ClubHistoryFinanceScreen(context:Context,onBack:()->Unit){
 val terms=remember { mutableStateListOf<Term>().also{it.addAll(readTerms(context))} }
 val fees=remember { mutableStateListOf<Fee>().also{it.addAll(readFees(context))} }
 var no by remember{mutableStateOf("")}; var name by remember{mutableStateOf("")}; var office by remember{mutableStateOf("")}
 var start by remember{mutableStateOf("")}; var end by remember{mutableStateOf("")}
 var fno by remember{mutableStateOf("")}; var fname by remember{mutableStateOf("")}; var month by remember{mutableStateOf("")}
 var due by remember{mutableStateOf("")}; var paid by remember{mutableStateOf("")}; var receipt by remember{mutableStateOf("")}; var date by remember{mutableStateOf("")}
 var filter by remember{mutableStateOf("")}; var year by remember{mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString())}; var msg by remember{mutableStateOf("")}
 val filtered=fees.filter{filter.isBlank() || it.no.contains(filter.trim(),true)}
 val annual=filtered.filter{it.month.startsWith(year.trim())}
 val sumDue=annual.sumOf{it.due}; val sumPaid=annual.sumOf{it.paid}
 Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))){
  Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),verticalAlignment=Alignment.CenterVertically){
   TextButton(onClick=onBack){Text("واپس",color=Color.White)}; Spacer(Modifier.weight(1f))
   Column(horizontalAlignment=Alignment.End){Text("عہدوں کی تاریخ اور ماہانہ فیس",color=Color.White,fontWeight=FontWeight.Bold,fontSize=18.sp);Text("مدت وار ریکارڈ، وصولی اور بقایاجات",color=Color(0xFFD8B45A),fontSize=11.sp)}
  }
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),horizontalAlignment=Alignment.End){
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("عہدے کی مدت درج کریں",fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
     OutlinedTextField(name,{name=it},label={Text("رکن کا نام")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(no,{no=it},label={Text("ممبرشپ نمبر")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(office,{office=it},label={Text("عہدہ، مثلاً صدر / جنرل سیکرٹری")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(start,{start=it},label={Text("آغاز کی تاریخ YYYY-MM-DD")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(end,{end=it},label={Text("اختتام کی تاریخ، موجودہ ہو تو خالی چھوڑیں")},modifier=Modifier.fillMaxWidth())
     Button(onClick={
      if(name.isBlank()||no.isBlank()||office.isBlank()||start.isBlank()) msg="نام، ممبرشپ نمبر، عہدہ اور آغاز کی تاریخ درج کریں۔"
      else {terms.add(0,Term(System.currentTimeMillis().toString(),no.trim(),name.trim(),office.trim(),start.trim(),end.trim()));saveTerms(context,terms.toList());name="";no="";office="";start="";end="";msg="عہدے کی مدت محفوظ ہوگئی؛ پرانی مدت برقرار ہے۔"}
     },modifier=Modifier.fillMaxWidth()){Text("عہدے کی مدت محفوظ کریں")}
    }
   }
   Spacer(Modifier.height(10.dp))
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("ماہانہ فیس / چندہ درج کریں",fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
     OutlinedTextField(fname,{fname=it},label={Text("رکن کا نام")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(fno,{fno=it},label={Text("ممبرشپ نمبر")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(month,{month=it},label={Text("مہینہ YYYY-MM")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(due,{due=it},label={Text("واجب الادا رقم روپے")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     OutlinedTextField(paid,{paid=it},label={Text("جمع شدہ رقم روپے")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
     OutlinedTextField(receipt,{receipt=it},label={Text("رسید نمبر")},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(date,{date=it},label={Text("وصولی کی تاریخ")},modifier=Modifier.fillMaxWidth())
     Button(onClick={
      val d=due.toDoubleOrNull();val p=paid.toDoubleOrNull()
      if(fname.isBlank()||fno.isBlank()||!month.matches(Regex("\\d{4}-\\d{2}"))||d==null||p==null||d<0||p<0) msg="درست نام، ممبرشپ نمبر، YYYY-MM اور رقم درج کریں۔"
      else if(fees.any{it.no==fno.trim()&&it.month==month.trim()}) msg="اس ممبر کا اس مہینے کا حساب پہلے موجود ہے؛ پرانا ریکارڈ تبدیل نہیں کیا۔"
      else {fees.add(0,Fee(System.currentTimeMillis().toString(),fno.trim(),fname.trim(),month.trim(),d,p,receipt.trim(),date.trim()));saveFees(context,fees.toList());fname="";fno="";month="";due="";paid="";receipt="";date="";msg="ماہانہ حساب محفوظ ہوگیا۔"}
     },modifier=Modifier.fillMaxWidth()){Text("ماہانہ حساب محفوظ کریں")}
    }
   }
   Text("سالانہ فیس کا خلاصہ",modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123D2B))
   OutlinedTextField(filter,{filter=it},label={Text("ممبرشپ نمبر سے فلٹر کریں")},modifier=Modifier.fillMaxWidth())
   OutlinedTextField(year,{year=it},label={Text("سال YYYY")},modifier=Modifier.fillMaxWidth())
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text("کل واجب الادا: "+ "%.2f".format(sumDue)+" روپے")
     Text("کل جمع شدہ: "+ "%.2f".format(sumPaid)+" روپے")
     Text("بقایا: "+ "%.2f".format((sumDue-sumPaid).coerceAtLeast(0.0))+" روپے",color=Color(0xFFB3261E),fontWeight=FontWeight.Bold)
     Text("مکمل ادا شدہ ماہ: "+annual.count{it.due>0&&it.paid>=it.due}+" • جزوی/غیر ادا شدہ ماہ: "+annual.count{it.due>it.paid})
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
   Text("ماہانہ وصولی کا ریکارڈ",modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
   filtered.forEach{
    Card(Modifier.fillMaxWidth().padding(top=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){
     Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.End){
      Text(it.name+" • "+it.month,fontWeight=FontWeight.Bold)
      Text("واجب الادا: "+it.due+" • جمع: "+it.paid+" • بقایا: "+(it.due-it.paid).coerceAtLeast(0.0),fontSize=12.sp)
      Text("رسید: "+it.receipt+" • تاریخ: "+it.date,fontSize=11.sp)
     }
    }
   }
   if(msg.isNotBlank()) Text(msg,color=Color(0xFF123D2B),modifier=Modifier.padding(top=8.dp))
   Text("صرف درج شدہ مہینے شمار ہوتے ہیں؛ خالی مہینوں کو خودکار طور پر ادا شدہ یا بقایا فرض نہیں کیا جاتا۔",color=Color(0xFF8A5A12),fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
  }
 }
}
