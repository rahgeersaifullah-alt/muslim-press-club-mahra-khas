package pk.maahra.muslimpressclub.core

/**
 * Central catalogue for the app's independent feature modules.
 * A module owns its screens, data namespace, permissions and lifecycle.
 * Keep IDs stable: they are used by existing SharedPreferences records.
 */
enum class ModuleStatus {
    ACTIVE,
    PLANNED,
    MAINTENANCE,
    DISABLED
}

data class ClubModule(
    val id: String,
    val title: String,
    val description: String,
    val legacyRecordKey: String? = null,
    val status: ModuleStatus = ModuleStatus.ACTIVE
)

object ClubModuleRegistry {
    val modules: List<ClubModule> = listOf(
        ClubModule("members", "ممبرشپ", "ارکان، پروفائل اور ممبرشپ منظوری"),
        ClubModule("elections", "انتخابات", "امیدوار، عہدے، انتخابی نشان، ووٹنگ اور نتائج"),
        ClubModule("history_finance", "عہدوں کی تاریخ و فیس", "مدت وار عہدے، فیس اور بقایاجات"),
        ClubModule("performance", "کارکردگی", "ذمہ داریاں، سرگرمیاں اور منظور شدہ کارکردگی"),
        ClubModule("social_publishing", "میری خبریں اور سوشل میڈیا", "اپنے اکاؤنٹس کے لنکس، خبر کے مسودے اور ڈیجیٹل کارکردگی"),
        ClubModule("attendance", "حاضری", "اجلاس، حاضری، تاخیر اور QR ریکارڈ"),
        ClubModule("finance", "مالیات", "آمدن، اخراجات، فنڈز اور مالیاتی کھاتہ", "finance"),
        ClubModule("receipts", "رسید بک", "نمبر وار رسیدیں، وصولی اور منسوخی کا ریکارڈ", "receipts"),
        ClubModule("ads", "اشتہارات", "اشتہاری معاہدے، بل، وصولیاں اور بقایاجات", "ads"),
        ClubModule("news", "خبریں و پریس ریلیز", "ادارتی مواد، اشاعت اور حوالہ جات", "news"),
        ClubModule("notices", "نوٹیفکیشنز", "اعلانات، سرکلرز اور دفتری مراسلت", "notices"),
        ClubModule("constitution", "آئین و ضوابط", "قواعد، ترامیم اور منظوریوں کا ریکارڈ", "constitution"),
        ClubModule("meetings", "اجلاس و کارروائی", "ایجنڈا، منٹس، فیصلے اور فالو اَپ", "meetings"),
        ClubModule("office", "عہدیداران", "انتظامی باڈی اور عہدوں کی تفصیل", "office"),
        ClubModule("activities", "سرگرمیاں", "پروگرام، تقریبات اور شرکاء", "activities"),
        ClubModule("reports", "رپورٹس", "شعبہ وار اور مدت وار رپورٹس", "reports"),
        ClubModule("settings", "ترتیبات", "ایپ کی عمومی اور ادارہ جاتی ترتیبات", "settings"),
        ClubModule("admin_access", "ایڈمن اجازت نامے", "سپر ایڈمن کی طرف سے محدود اختیارات", status = ModuleStatus.ACTIVE),
        ClubModule("backup_restore", "بیک اَپ اور بحالی", "مقامی ڈیٹا کا محفوظ بیک اَپ اور ضم شدہ بحالی", status = ModuleStatus.ACTIVE),
        ClubModule("governance", "دستور، حلف نامہ اور انتظامی رہنما", "قواعد، حلف، انتخابات، عہدوں کے اختیارات اور ترمیم"),
        ClubModule("usage_audit", "ایپ وزٹ اور استعمال کا ریکارڈ", "رضامندی کے ساتھ مقامی استعمال اور سیشن آڈٹ")
    )

    private val byId = modules.associateBy(ClubModule::id)

    fun find(moduleId: String): ClubModule? = byId[moduleId]

    fun require(moduleId: String): ClubModule =
        find(moduleId) ?: throw IllegalArgumentException("Unknown club module: $moduleId")

    fun isKnown(moduleId: String): Boolean = byId.containsKey(moduleId)
}
