package pk.maahra.muslimpressclub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val Navy = Color(0xFF10243A)
private val Gold = Color(0xFFD5A84B)
private val Canvas = Color(0xFFF3F6F8)
private val Ink = Color(0xFF172B3D)

data class ClubSection(val title: String, val subtitle: String, val icon: String, val detail: String)

private val sections = listOf(
    ClubSection("ممبران", "ارکان اور ممبرشپ", "👥", "ممبران کا اندراج، پروفائل، عہدہ، رکنیت کی حیثیت اور کارکردگی ریکارڈ۔"),
    ClubSection("مالیات", "آمدن، اخراجات، لین دین", "💳", "آمدن و اخراجات، سابقہ بقایاجات، عطیات، فیس اور مالی کھاتوں کا ریکارڈ۔"),
    ClubSection("رسید بک", "رسیدیں اور ادائیگیاں", "🧾", "نئی رسید، رسیدوں کی تلاش، پرنٹ اور PDF/JPG رپورٹ کی تیاری۔"),
    ClubSection("اشتہارات", "اشتہاری ریکارڈ", "📢", "اشتہار وصولی، کلائنٹ، رقم، ادائیگی، بقایا اور تشہیری رپورٹس۔"),
    ClubSection("خبریں و پریس ریلیز", "ادارے کی اشاعتیں", "📰", "خبریں، پریس ریلیز، تصاویر اور صحافتی سرگرمیوں کا ریکارڈ۔"),
    ClubSection("نوٹیفکیشنز", "اعلانات اور سرکلرز", "🔔", "سرکاری اعلانات، نوٹیفکیشن، ہدایات اور اہم پیغامات۔"),
    ClubSection("آئین و ضوابط", "قوانین اور پالیسی", "📘", "آئین، قواعد، ضابطہ اخلاق، ممبران کی ذمہ داریاں اور ترامیم۔"),
    ClubSection("اجلاس و کارروائی", "میٹنگ منٹس", "🗓️", "اجلاس کا شیڈول، حاضری، ایجنڈا، فیصلے اور کارروائی۔"),
    ClubSection("عہدیداران", "انتظامی باڈی", "🏛️", "صدر، جنرل سیکرٹری، دیگر عہدیداران اور ذمہ داریوں کا ریکارڈ۔"),
    ClubSection("سرگرمیاں", "ایونٹس اور رپورٹس", "🎤", "پروگرام، تقریبات، دورے، میڈیا سرگرمیاں اور تصویری ریکارڈ۔"),
    ClubSection("رپورٹس", "ماہانہ و سالانہ", "📊", "مالی، ممبرشپ، اشتہارات اور کارکردگی کی قابلِ پرنٹ رپورٹس۔"),
    ClubSection("ترتیبات", "صارفین اور بیک اپ", "⚙️", "ایپ کی ترتیبات، صارف کردار، ڈیٹا بیک اپ اور سکیورٹی۔")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ClubApp() }
    }
}

@Composable
fun ClubApp() {
    var selected by remember { mutableStateOf<ClubSection?>(null) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Gold, background = Canvas)) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            if (selected == null) Dashboard(onOpen = { selected = it }) else
                SectionScreen(section = selected!!, onBack = { selected = null })
        }
    }
}

@Composable
fun Dashboard(onOpen: (ClubSection) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().background(Navy).padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text("مسلم پریس کلب", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("ماہڑہ خاص", color = Gold, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Text("ڈیجیٹل انتظامی و صحافتی نظام", color = Color(0xFFE4EAF0), fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryPill("شعبے", "12", Modifier.weight(1f))
                SummaryPill("مرکزی نظام", "فعال", Modifier.weight(1f))
                SummaryPill("ورژن", "1.0", Modifier.weight(1f))
            }
        }
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text("مرکزی ڈیش بورڈ", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("اپنے مطلوبہ شعبے کا انتخاب کریں", color = Color.Gray, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false
            ) {
                items(sections) { section ->
                    SectionCard(section = section, onClick = { onOpen(section) })
                }
            }
            Text("مسلم پریس کلب ماہڑہ خاص • آفیشل ایپ", color = Color.Gray, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SummaryPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF203A53), RoundedCornerShape(12.dp)).padding(10.dp),
        horizontalAlignment = Alignment.End) {
        Text(value, color = Gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(label, color = Color.White, fontSize = 11.sp)
    }
}

@Composable
fun SectionCard(section: ClubSection, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().height(132.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(13.dp), horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween) {
            Text(section.icon, fontSize = 27.sp)
            Column(horizontalAlignment = Alignment.End) {
                Text(section.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(section.subtitle, color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun SectionScreen(section: ClubSection, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(Navy).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("واپس", color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(section.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text(section.subtitle, color = Gold, fontSize = 12.sp)
            }
        }
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.End) {
            Text(section.icon, fontSize = 42.sp)
            Spacer(Modifier.height(12.dp))
            Text(section.detail, color = Ink, fontSize = 17.sp, textAlign = TextAlign.End, lineHeight = 28.sp)
            Spacer(Modifier.height(20.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.End) {
                    Text("اس شعبے کا بنیادی صفحہ تیار ہے", color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("اگلے مرحلے میں یہاں اندراج، تلاش، ترمیم، محفوظ کرنے اور رپورٹ کے مکمل افعال شامل کیے جائیں گے۔ فی الحال کوئی فرضی ریکارڈ محفوظ نہیں کیا جاتا۔",
                        color = Color.Gray, textAlign = TextAlign.End, fontSize = 13.sp, lineHeight = 22.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onBack) { Text("ڈیش بورڈ پر واپس جائیں") }
        }
    }
}
