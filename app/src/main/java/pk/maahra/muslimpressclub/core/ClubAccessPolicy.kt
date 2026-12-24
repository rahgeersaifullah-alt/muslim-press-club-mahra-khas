package pk.maahra.muslimpressclub.core

/**
 * Central, fail-closed authorization rules shared by navigation and feature actions.
 *
 * Admin permissions intentionally match the Urdu labels already stored in
 * club_admin_grants_v1. Do not rename those labels without a migration.
 */
enum class ClubRole { SUPER_ADMIN, ADMIN, USER }
enum class ClubAction { READ, CREATE, UPDATE, DELETE, APPROVE, EXPORT, ADMINISTER }

data class ClubAccessSession(
    val role: ClubRole,
    val memberNo: String = "",
    val grantId: String = "",
    val permissions: Set<String> = emptySet(),
    val grantActive: Boolean = false
)

object ClubAccessPolicy {
    private const val MEMBER_VIEW = "ممبران کا ریکارڈ دیکھنا"
    private const val MEMBER_EDIT = "ممبر شامل / ترمیم کرنا"
    private const val MEMBER_APPROVE = "ممبرشپ منظوری"
    private const val ATTENDANCE = "حاضری اور QR اسکین"
    private const val FINANCE_VIEW = "مالیات اور واجبات دیکھنا"
    private const val RECEIPT_CREATE = "رسید بنانا"
    private const val FINANCE_EDIT = "مالی ریکارڈ میں ترمیم"
    private const val ELECTIONS = "انتخابات اور نتائج"
    private const val MEETINGS = "اجلاس اور نوٹس"
    private const val NEWS = "خبریں اور پریس ریلیز"
    private const val PERFORMANCE = "کارکردگی رپورٹس"
    private const val SOCIAL_PUBLISHING = "سوشل میڈیا اور رکن کی خبریں"
    private const val ADMIN_SETTINGS = "تمام انتظامی ترتیبات"

    private data class Rule(val view: Set<String>, val write: Set<String>, val approve: Set<String> = emptySet())

    private val rules = mapOf(
        "members" to Rule(setOf(MEMBER_VIEW, MEMBER_EDIT), setOf(MEMBER_EDIT), setOf(MEMBER_APPROVE)),
        "attendance" to Rule(setOf(ATTENDANCE), setOf(ATTENDANCE)),
        "finance" to Rule(setOf(FINANCE_VIEW, FINANCE_EDIT), setOf(FINANCE_EDIT)),
        "history_finance" to Rule(setOf(FINANCE_VIEW, FINANCE_EDIT), setOf(FINANCE_EDIT)),
        "receipts" to Rule(setOf(FINANCE_VIEW, RECEIPT_CREATE, FINANCE_EDIT), setOf(RECEIPT_CREATE, FINANCE_EDIT)),
        "ads" to Rule(setOf(FINANCE_VIEW, FINANCE_EDIT), setOf(FINANCE_EDIT)),
        "elections" to Rule(setOf(ELECTIONS), setOf(ELECTIONS)),
        "meetings" to Rule(setOf(MEETINGS), setOf(MEETINGS)),
        "notices" to Rule(setOf(MEETINGS), setOf(MEETINGS)),
        "news" to Rule(setOf(NEWS), setOf(NEWS)),
        "performance" to Rule(setOf(PERFORMANCE), setOf(PERFORMANCE)),
        "social_publishing" to Rule(setOf(SOCIAL_PUBLISHING), setOf(SOCIAL_PUBLISHING)),
        "reports" to Rule(setOf(PERFORMANCE, FINANCE_VIEW, MEMBER_VIEW, NEWS, ATTENDANCE, ELECTIONS), emptySet()),
        "office" to Rule(setOf(ADMIN_SETTINGS), emptySet()),
        "activities" to Rule(setOf(MEETINGS, NEWS), setOf(MEETINGS, NEWS)),
        "constitution" to Rule(setOf(ADMIN_SETTINGS), emptySet()),
        "settings" to Rule(emptySet(), emptySet()),
        "admin_access" to Rule(emptySet(), emptySet()),
        "backup_restore" to Rule(emptySet(), emptySet()),
        "governance" to Rule(emptySet(), emptySet()),
        "usage_audit" to Rule(emptySet(), emptySet())
    )

    private val userReadableModules = setOf("news", "notices", "meetings", "activities")

    fun isAllowed(session: ClubAccessSession, moduleId: String, action: ClubAction): Boolean {
        if (session.role == ClubRole.SUPER_ADMIN) return true
        if (session.role == ClubRole.USER) {
            // Ordinary members receive read-only access to public club information only.
            // Membership, finance, elections, reports and administration remain private.
            return action == ClubAction.READ && moduleId in userReadableModules
        }
        if (!session.grantActive || session.memberNo.isBlank() || session.grantId.isBlank()) return false
        val rule = rules[moduleId] ?: return false
        return when (action) {
            ClubAction.READ -> session.permissions.any { it in rule.view }
            ClubAction.CREATE, ClubAction.UPDATE -> session.permissions.any { it in rule.write }
            // No generic permission label grants deletion. Deletion must be explicitly
            // introduced as its own permission after a separate approval workflow exists.
            ClubAction.DELETE -> false
            ClubAction.APPROVE -> session.permissions.any { it in rule.approve }
            ClubAction.EXPORT -> session.permissions.any { it in rule.view }
            ClubAction.ADMINISTER -> ADMIN_SETTINGS in session.permissions && moduleId !in setOf("admin_access", "backup_restore")
        }
    }

    /** Used to build a least-privilege dashboard; unknown modules are never exposed to Admins. */
    fun visibleModules(session: ClubAccessSession, moduleIds: Iterable<String>): Set<String> =
        moduleIds.filter { isAllowed(session, it, ClubAction.READ) }.toSet()
}
