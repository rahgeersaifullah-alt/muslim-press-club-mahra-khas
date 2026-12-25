package pk.maahra.muslimpressclub

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ClubReportSnapshot(val title:String, val lines:List<String>)

private fun reportSnapshot(context:Context, section:String):ClubReportSnapshot {
    val prefs=context.getSharedPreferences("club_records",Context.MODE_PRIVATE)
    val date=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date())
    fun array(key:String):JSONArray = try { JSONArray(prefs.getString(key,"[]") ?: "[]") } catch(_:Exception){ JSONArray() }
    fun moduleArray(pref:String,key:String):JSONArray = try { JSONArray(context.getSharedPreferences(pref,Context.MODE_PRIVATE).getString(key,"[]") ?: "[]") } catch(_:Exception){ JSONArray() }
    val lines= mutableListOf("Muslim Press Club Maahra Khas","Report generated: $date","")
    when(section) {
        "مالیات" -> {
            val a=moduleArray("mpc_module_finance_v1","ledger_entries")
            var income=0L; var expense=0L
            for(i in 0 until a.length()){ val o=a.optJSONObject(i) ?: continue; val amount=o.optLong("amount"); if(o.optString("kind").contains("آمدن")) income+=amount else expense+=amount }
            lines.addAll(listOf("Finance Ledger","Entries: ${a.length()}","Income (PKR): $income","Expenses (PKR): $expense","Net balance (PKR): ${income-expense}"))
            lines.add("Individual entries:")
            for(i in 0 until a.length()){val o=a.optJSONObject(i) ?: continue; lines.add("${o.optString("date")} | ${o.optString("kind")} | ${o.optString("category")} | PKR ${o.optLong("amount")} | ${o.optString("party")}") }
        }
        "رسید بک" -> {
            val a=moduleArray("mpc_module_receipts_v1","receipt_entries")
            lines.addAll(listOf("Receipt Register","Receipts issued: ${a.length()}"))
            for(i in 0 until a.length()){val o=a.optJSONObject(i) ?: continue; lines.add("${("MPC-" + o.optInt("number").toString().padStart(5, '0'))} | ${o.optString("date")} | ${o.optString("payer")} | PKR ${o.optLong("amount")} | ${o.optString("status")}") }
        }
        "اشتہارات" -> {
            val a=moduleArray("mpc_module_ads_v1","ad_contracts")
            var agreed=0L; var arrears=0L; var paid=0L; var due=0L
            lines.add("Advertising Contracts and Collections")
            for(i in 0 until a.length()){val o=a.optJSONObject(i) ?: continue; val contract=o.optLong("agreed"); val old=o.optLong("openingArrears"); val p=o.optJSONArray("payments") ?: JSONArray(); var got=0L; for(j in 0 until p.length()) got+=p.optJSONObject(j)?.optLong("amount") ?: 0L; agreed+=contract; arrears+=old; paid+=got; due+=(contract+old-got).coerceAtLeast(0); lines.add("${o.optString("advertiser")} | ${o.optString("campaign")} | Contract PKR $contract | Previous arrears PKR $old | Paid PKR $got | Due PKR ${(contract+old-got).coerceAtLeast(0)}") }
            lines.addAll(listOf("Contracts: ${a.length()}","Agreed amount (PKR): $agreed","Previous arrears (PKR): $arrears","Received (PKR): $paid","Outstanding (PKR): $due"))
        }
        "کارکردگی" -> {
            val a=moduleArray("club_performance_v1","items")
            var approvedPoints=0
            lines.addAll(listOf("Member Performance Register","Contributions: ${a.length()}"))
            for(i in 0 until a.length()) {
                val o=a.optJSONObject(i) ?: continue
                val approved=o.optBoolean("approved")
                if(approved) approvedPoints+=o.optInt("points")
                lines.add("${o.optString("date")} | ${o.optString("name")} (${o.optString("no")}) | ${o.optString("kind")} | ${o.optString("title")} | Points: ${o.optInt("points")} | ${if(approved) "Approved" else "Pending"} | ${o.optString("detail")}")
            }
            lines.add("Approved points: $approvedPoints")
        }
        "حاضری" -> {
            val a=moduleArray("club_attendance_v1","entries")
            var present=0; var absent=0; var late=0
            lines.addAll(listOf("Meeting Attendance Register","Attendance entries: ${a.length()}"))
            for(i in 0 until a.length()) {
                val o=a.optJSONObject(i) ?: continue
                val status=o.optString("status")
                if(status.contains("حاضر") || status.equals("PRESENT",true)) present++
                if(status.contains("غیر حاضر") || status.equals("ABSENT",true)) absent++
                if(o.optInt("lateMinutes")>0) late++
                lines.add("${o.optString("date")} | ${o.optString("meeting")} | ${o.optString("memberName")} (${o.optString("memberNo")}) | $status | Arrival: ${o.optString("arrival")} | Late minutes: ${o.optInt("lateMinutes")} | Fine: ${o.optDouble("fineAmount")}")
            }
            lines.addAll(listOf("Present records: $present","Absent records: $absent","Late records: $late"))
        }
        "انتخابات" -> {
            val a=moduleArray("club_elections_v1","candidates")
            val votes=try { JSONObject(context.getSharedPreferences("club_elections_v1",Context.MODE_PRIVATE).getString("vote_counts","{}") ?: "{}") } catch(_:Exception) { JSONObject() }
            lines.addAll(listOf("Election Candidates and Results","Candidates: ${a.length()}"))
            for(i in 0 until a.length()) {
                val o=a.optJSONObject(i) ?: continue
                lines.add("${o.optString("year")} | ${o.optString("office")} | ${o.optString("name")} | Member: ${o.optString("memberNo")} | Symbol: ${o.optString("symbol")} | Votes: ${votes.optInt(o.optString("id"),0)}")
            }
            lines.add("Ballots recorded: ${moduleArray("club_elections_v1","ballots").length()}")
        }
        "عہدوں اور فیس کی تاریخ" -> {
            val terms=moduleArray("club_history_v1","terms")
            val fees=moduleArray("club_history_v1","fees")
            lines.addAll(listOf("Office Terms and Membership Fees","Office terms: ${terms.length()}"))
            for(i in 0 until terms.length()) {
                val o=terms.optJSONObject(i) ?: continue
                lines.add("${o.optString("no")} | ${o.optString("name")} | ${o.optString("office")} | ${o.optString("start")} - ${o.optString("end")}")
            }
            var due=0.0; var paid=0.0
            lines.add("Fee records: ${fees.length()}")
            for(i in 0 until fees.length()) {
                val o=fees.optJSONObject(i) ?: continue
                due+=o.optDouble("due"); paid+=o.optDouble("paid")
                lines.add("${o.optString("month")} | ${o.optString("name")} (${o.optString("no")}) | Due: ${o.optDouble("due")} | Paid: ${o.optDouble("paid")} | Receipt: ${o.optString("receipt")} | ${o.optString("kind")}")
            }
            lines.addAll(listOf("Total fees due: $due","Total fees received: $paid","Outstanding: ${due-paid}"))
        }
        "ممبران" -> {
            val a=moduleArray("club_members_v2","profiles")
            lines.add("Member Directory Summary")
            lines.add("Saved member profiles: ${a.length()}")
            for(i in 0 until a.length()){val o=a.optJSONObject(i) ?: continue; val f=o.optJSONArray("fields") ?: JSONArray(); lines.add("Member: ${f.optString(0)} | Membership No: ${f.optString(1)} | Position: ${f.optString(2)}") }
        }
        else -> {
            lines.add("General Club Records")
            val keys=listOf("members","elections","history_finance","performance","attendance","finance","receipts","ads","news","notices","constitution","meetings","office","activities","reports","settings")
            keys.forEach { key -> lines.add("$key: ${array(key).length()} records") }
        }
    }
    return ClubReportSnapshot("Muslim Press Club Maahra Khas - $section",lines)
}

private fun createReportPdf(context:Context,snapshot:ClubReportSnapshot):Boolean {
    val doc=PdfDocument(); val pageWidth=595; val pageHeight=842; val margin=36; val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;textSize=11f;typeface=Typeface.create("sans-serif",Typeface.NORMAL)}
    var pageNumber=1; var page=doc.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,pageNumber).create()); var canvas=page.canvas; var y=margin.toFloat()
    fun newPage(){doc.finishPage(page);pageNumber++;page=doc.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,pageNumber).create());canvas=page.canvas;y=margin.toFloat()}
    snapshot.lines.forEachIndexed { index,line ->
        val text=if(line.isBlank()) " " else line
        val isHeading=index==0 || index==2
        val p=Paint(paint).apply{if(index==0){textSize=18f;typeface=Typeface.create("sans-serif",Typeface.BOLD);color=android.graphics.Color.rgb(23,63,44)} else if(index==2){textSize=14f;typeface=Typeface.DEFAULT_BOLD}else{textSize=11f;typeface=Typeface.DEFAULT}}
        val width=pageWidth-margin*2
        val layout=android.text.StaticLayout.Builder.obtain(text,0,text.length,android.text.TextPaint(p),width).setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL).setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL).setIncludePad(true).build()
        if(y+layout.height>pageHeight-margin)newPage()
        canvas.save();canvas.translate(margin.toFloat(),y);layout.draw(canvas);canvas.restore();y+=layout.height+8f
    }
    doc.finishPage(page)
    return try { val uri=if(Build.VERSION.SDK_INT>=29){val values=ContentValues().apply{put(MediaStore.Downloads.DISPLAY_NAME,"MPC_Report_${System.currentTimeMillis()}.pdf");put(MediaStore.Downloads.MIME_TYPE,"application/pdf");put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/MuslimPressClub")};context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)}else null
        val out:OutputStream?=if(uri!=null)context.contentResolver.openOutputStream(uri) else context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)?.resolve("MPC_Report_${System.currentTimeMillis()}.pdf")?.outputStream()
        if(out==null)false else {out.use{doc.writeTo(it)};true}
    } catch(_:Exception){false} finally {doc.close()}
}

private fun createReportJpg(context:Context,snapshot:ClubReportSnapshot):Boolean {
    val width=1240; val padding=64; val textPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.BLACK;textSize=30f;typeface=Typeface.create("sans-serif",Typeface.NORMAL)}
    val titlePaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(23,63,44);textSize=42f;typeface=Typeface.create("sans-serif",Typeface.BOLD)}
    val layouts=snapshot.lines.mapIndexed { index,line -> val p=if(index==0)titlePaint else textPaint; android.text.StaticLayout.Builder.obtain(if(line.isBlank())" " else line,0,(if(line.isBlank())" " else line).length,android.text.TextPaint(p),width-padding*2).setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL).setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL).setIncludePad(true).build() }
    val height=(padding*2+layouts.sumOf{it.height+18}).coerceAtMost(12000)
    val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888); val canvas=Canvas(bitmap);canvas.drawColor(android.graphics.Color.WHITE);var y=padding.toFloat()
    layouts.forEachIndexed{index,layout->canvas.save();canvas.translate(padding.toFloat(),y);layout.draw(canvas);canvas.restore();y+=layout.height+18}
    return try {val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"MPC_Report_${System.currentTimeMillis()}.jpg");put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/MuslimPressClub")}
        val uri=context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values) ?: return false
        val out=context.contentResolver.openOutputStream(uri) ?: return false;out.use{bitmap.compress(Bitmap.CompressFormat.JPEG,94,it)};true
    }catch(_:Exception){false}finally{bitmap.recycle()}
}

@Composable
fun ClubReportsScreen(context:Context,onBack:()->Unit) {
    var section by remember{mutableStateOf("عمومی رپورٹ")}
    var message by remember{mutableStateOf("")}
    val choices=listOf("عمومی رپورٹ","مالیات","رسید بک","اشتہارات","ممبران","کارکردگی","حاضری","انتخابات","عہدوں اور فیس کی تاریخ")
    Column(Modifier.fillMaxSize().background(Color(0xFFF3F5F2))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF123D2B)).padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(appText(LocalAppLanguage.current, "واپس", "Back"),color=Color.White,modifier=Modifier.clickable{onBack()}.padding(8.dp));Spacer(Modifier.weight(1f))
            Text(appText(LocalAppLanguage.current, "رپورٹس اور برآمد", "Reports & Export"),color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),horizontalAlignment=Alignment.End) {
            Text(appText(LocalAppLanguage.current, "رپورٹ کا شعبہ منتخب کریں", "Select Report Module"),fontSize=18.sp,fontWeight=FontWeight.Bold,color=Color(0xFF173F2C))
            choices.forEach { item -> Row(Modifier.fillMaxWidth().clickable{section=item}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(selected=section==item,onClick={section=item});Spacer(Modifier.weight(1f));Text(item)} }
            Text("رپورٹ میں موجودہ محفوظ ریکارڈ شامل ہوگا۔ PDF فائل Downloads/MuslimPressClub میں اور JPG تصویر Pictures/MuslimPressClub میں محفوظ ہوگی۔",fontSize=12.sp,color=Color.DarkGray,textAlign=TextAlign.End,modifier=Modifier.padding(vertical=12.dp))
            Button(onClick={val s=reportSnapshot(context,section);message=if(createReportPdf(context,s))"PDF رپورٹ کامیابی سے محفوظ ہوگئی۔" else "PDF محفوظ نہیں ہوسکی۔ دوبارہ کوشش کریں۔"},modifier=Modifier.fillMaxWidth()){Text(appText(LocalAppLanguage.current, "PDF رپورٹ بنائیں", "Generate PDF Report"))}
            OutlinedButton(onClick={val s=reportSnapshot(context,section);message=if(createReportJpg(context,s))"JPG تصویر کامیابی سے محفوظ ہوگئی۔" else "JPG محفوظ نہیں ہوسکی۔ دوبارہ کوشش کریں۔"},modifier=Modifier.fillMaxWidth()){Text(appText(LocalAppLanguage.current, "JPG تصویر بنائیں", "Create JPG Image"))}
            if(message.isNotBlank())Text(message,color=Color(0xFF173F2C),fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=14.dp))
        }
    }
}
