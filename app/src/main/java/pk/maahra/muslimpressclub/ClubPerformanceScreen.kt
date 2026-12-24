package pk.maahra.muslimpressclub
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Contribution(val id:String,val no:String,val name:String,val kind:String,val title:String,val date:String,val detail:String,val points:Int,val approved:Boolean)
private fun readContributions(c:Context):List<Contribution> = try {
 val a=JSONArray(c.getSharedPreferences("club_performance_v1",0).getString("items","[]") ?: "[]")
 (0 until a.length()).map { val o=a.getJSONObject(it); Contribution(o.optString("id"),o.optString("no"),o.optString("name"),o.optString("kind"),o.optString("title"),o.optString("date"),o.optString("detail"),o.optInt("points"),o.optBoolean("approved")) }
} catch(_:Exception){emptyList()}
private fun saveContributions(c:Context,l:List<Contribution>){
 val a=JSONArray();l.forEach{a.put(JSONObject().put("id",it.id).put("no",it.no).put("name",it.name).put("kind",it.kind).put("title",it.title).put("date",it.date).put("detail",it.detail).put("points",it.points).put("approved",it.approved))}
 c.getSharedPreferences("club_performance_v1",0).edit().putString("items",a.toString()).apply()
}
private fun performanceMemberExists(context: Context, memberNo: String): Boolean {
 val raw = context.getSharedPreferences("club_members_v2", Context.MODE_PRIVATE)
  .getString("profiles", "[]") ?: "[]"
 return try {
  val profiles = JSONArray(raw)
  (0 until profiles.length()).any { i ->
   val fields = profiles.getJSONObject(i).optJSONArray("fields")
   fields != null && fields.length() > 1 &&
    fields.optString(1).trim().equals(memberNo.trim(), ignoreCase = true)
  }
 } catch (_: Exception) { false }
}
private fun scoreFor(kind:String)=when(kind){"مستند خصوصی خبر"->10;"اہم خبر کا فالو اَپ"->8;"تصدیق شدہ خبر"->5;"اجلاس میں تجویز"->3;"ذمہ داری مکمل"->4;"پریس ریلیز / رپورٹ"->2;else->1}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubPerformanceScreen(context:Context,onBack:()->Unit){
 val entries=remember{mutableStateListOf<Contribution>().also{it.addAll(readContributions(context))}}
 var no by remember{mutableStateOf("")};var name by remember{mutableStateOf("")};var kind by remember{mutableStateOf("تصدیق شدہ خبر")}
 var title by remember{mutableStateOf("")};var date by remember{mutableStateOf("")};var detail by remember{mutableStateOf("")}
 var approved by remember{mutableStateOf(false)};var search by remember{mutableStateOf("")};var message by remember{mutableStateOf("")}
 val kinds=listOf("مستند خصوصی خبر","اہم خبر کا فالو اَپ","تصدیق شدہ خبر","اجلاس میں تجویز","ذمہ داری مکمل","پریس ریلیز / رپورٹ","دیگر کام")
 val filtered=entries.filter{search.isBlank()||it.no.contains(search,true)||it.name.contains(search,true)}
 val ranking=entries.filter{it.approved}.groupBy{it.no}.map{(k,v)->Triple(k,v.first().name,v.sumOf{it.points})}.sortedByDescending{it.third}
 Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))){
  Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){
   TextButton(onClick=onBack){Text(appText(LocalAppLanguage.current, "واپس", "Back"),color=Color.White)};Spacer(Modifier.weight(1f));Text(appText(LocalAppLanguage.current, "اجلاس، ذمہ داریاں اور کارکردگی", "Meetings, Responsibilities & Performance"),color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp)
  }
  Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),horizontalAlignment=Alignment.End){
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){
    Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.End){
     Text(appText(LocalAppLanguage.current, "نئی کارکردگی انٹری", "New Performance Entry"),fontWeight=FontWeight.Bold,color=Color(0xFF123D2B),fontSize=17.sp)
     OutlinedTextField(name,{name=it},label={Text(appText(LocalAppLanguage.current, "رکن کا نام", "Member Name"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(no,{no=it},label={Text(appText(LocalAppLanguage.current, "ممبرشپ نمبر", "Membership Number"))},modifier=Modifier.fillMaxWidth())
     var expanded by remember{mutableStateOf(false)}
     ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it},modifier=Modifier.fillMaxWidth()){
      OutlinedTextField(value=kind,onValueChange={},readOnly=true,label={Text(appText(LocalAppLanguage.current, "کام / خبر کی نوعیت", "Work / News Type"))},trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)},modifier=Modifier.menuAnchor().fillMaxWidth())
      ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){kinds.forEach{k->DropdownMenuItem(text={Text(k)},onClick={kind=k;expanded=false})}}
     }
     OutlinedTextField(title,{title=it},label={Text(appText(LocalAppLanguage.current, "خبر، تجویز یا ذمہ داری کا عنوان", "News, Proposal or Task Title"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(date,{date=it},label={Text(appText(LocalAppLanguage.current, "تاریخ YYYY-MM-DD", "Date YYYY-MM-DD"))},modifier=Modifier.fillMaxWidth())
     OutlinedTextField(detail,{detail=it},label={Text(appText(LocalAppLanguage.current, "تفصیل، لنک یا اجلاس کا حوالہ", "Details, Link or Meeting Reference"))},modifier=Modifier.fillMaxWidth(),minLines=2)
     Text("بنیادی پوائنٹس: "+scoreFor(kind),modifier=Modifier.fillMaxWidth().padding(top=5.dp),fontWeight=FontWeight.Bold,color=Color(0xFF123D2B))
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.End){
      Checkbox(checked=approved,onCheckedChange={approved=it});Text(appText(LocalAppLanguage.current, "انتظامیہ نے تصدیق اور پوائنٹس منظور کیے", "Verified and points approved by management"))
     }
     Button(onClick={
      if(name.isBlank()||no.isBlank()||title.isBlank()||date.isBlank())message="نام، ممبرشپ نمبر، عنوان اور تاریخ درج کریں۔"
      else if(approved&&!performanceMemberExists(context,no))message="منظوری سے پہلے رکن کا نمبر ممبران کے ریکارڈ میں ہونا ضروری ہے۔"
      else{entries.add(0,Contribution(System.currentTimeMillis().toString(),no.trim(),name.trim(),kind,title.trim(),date.trim(),detail.trim(),scoreFor(kind),approved));saveContributions(context,entries.toList());name="";no="";title="";date="";detail="";approved=false;message="کارکردگی انٹری محفوظ ہوگئی۔"}
     },modifier=Modifier.fillMaxWidth()){Text(appText(LocalAppLanguage.current, "کارکردگی محفوظ کریں", "Save Performance"))}
    }
   }
   Text(appText(LocalAppLanguage.current, "کارکردگی رینکنگ (صرف منظور شدہ پوائنٹس)", "Performance Ranking (Approved Points Only)"),modifier=Modifier.fillMaxWidth().padding(top=12.dp),fontWeight=FontWeight.Bold,fontSize=17.sp,color=Color(0xFF123D2B))
   ranking.forEachIndexed{index,item->Card(Modifier.fillMaxWidth().padding(top=4.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically){Text(item.third.toString()+" پوائنٹس",fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Text((index+1).toString()+". "+item.second+" • "+item.first,fontWeight=FontWeight.Bold)}}}
   OutlinedTextField(search,{search=it},label={Text(appText(LocalAppLanguage.current, "نام یا ممبرشپ نمبر سے تلاش", "Search by Name or Membership Number"))},modifier=Modifier.fillMaxWidth().padding(top=10.dp))
   filtered.forEach{e->Card(Modifier.fillMaxWidth().padding(top=5.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.fillMaxWidth().padding(10.dp),horizontalAlignment=Alignment.End){Text(e.name+" • "+e.no,fontWeight=FontWeight.Bold);Text(e.kind+" • "+e.title);Text(e.date+" • "+e.points+" پوائنٹس • "+if(e.approved)"منظور شدہ" else "زیرِ تصدیق",fontSize=11.sp,color=if(e.approved)Color(0xFF237447) else Color(0xFF8A5A12));if(e.detail.isNotBlank())Text(e.detail,fontSize=12.sp)}}}
   if(message.isNotBlank())Text(message,color=Color(0xFF123D2B),modifier=Modifier.padding(top=8.dp))
   Text("پوائنٹس انتظامیہ کی منظوری کے بعد ہی رینکنگ میں شمار ہوتے ہیں۔ یہ ابتدائی اسکورنگ ہے؛ حتمی معیار کلب کے منظور شدہ ضابطے کے مطابق ہونا چاہیے۔",color=Color(0xFF8A5A12),fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
  }
 }
}
