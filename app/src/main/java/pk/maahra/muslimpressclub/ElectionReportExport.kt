package pk.maahra.muslimpressclub

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private fun reportLines(year: String, office: String, resultLines: List<String>): List<String> =
    listOf("مسلم پریس کلب ماہڑہ خاص", "سرکاری انتخابی نتائج", "انتخابی سال: $year", "عہدہ: $office", " ") +
        resultLines + listOf(" ", "یہ رپورٹ مرکزی انتخابی سرور سے حاصل کردہ نتائج پر مبنی ہے۔")

fun shareElectionReport(context: Context, year: String, office: String, resultLines: List<String>, pdf: Boolean) {
    val lines = reportLines(year, office, resultLines)
    val outputDir = File(context.cacheDir, "election-reports").apply { mkdirs() }
    val file = File(outputDir, "MPCMK-Election-$year-${System.currentTimeMillis()}.${if (pdf) "pdf" else "jpg"}")
    if (pdf) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 55, 38)
            textSize = 18f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            textDirection = Paint.DIRECTION_RTL
        }
        var y = 70f
        lines.forEachIndexed { index, line ->
            if (index == 1) paint.textSize = 22f else paint.textSize = 15f
            canvas.drawText(line, 555f, y, paint)
            y += 30f
        }
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
    } else {
        val bitmap = Bitmap.createBitmap(1240, 1754, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 55, 38)
            textSize = 42f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            textDirection = Paint.DIRECTION_RTL
        }
        var y = 130f
        lines.forEachIndexed { index, line ->
            paint.textSize = if (index == 1) 52f else 34f
            canvas.drawText(line, 1160f, y, paint)
            y += 78f
        }
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 94, it) }
        bitmap.recycle()
    }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (pdf) "application/pdf" else "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "مسلم پریس کلب ماہڑہ خاص — انتخابی نتائج")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "انتخابی رپورٹ شیئر کریں"))
}
