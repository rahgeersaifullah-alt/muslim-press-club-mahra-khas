package pk.maahra.muslimpressclub

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

enum class AppLanguage { URDU, ENGLISH }

private const val LANGUAGE_PREFS = "mpc_language_v1"
private const val LANGUAGE_KEY = "selected_language"

fun loadAppLanguage(context: Context): AppLanguage {
    val saved = context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE)
        .getString(LANGUAGE_KEY, AppLanguage.URDU.name)
    return runCatching { AppLanguage.valueOf(saved ?: AppLanguage.URDU.name) }
        .getOrDefault(AppLanguage.URDU)
}

fun saveAppLanguage(context: Context, language: AppLanguage) {
    context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(LANGUAGE_KEY, language.name).apply()
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.URDU }
val LocalSetAppLanguage = compositionLocalOf<(AppLanguage) -> Unit> { {} }

fun appText(language: AppLanguage, urdu: String, english: String): String =
    if (language == AppLanguage.ENGLISH) english else urdu

@Composable
fun AppLanguageSwitch() {
    val language = LocalAppLanguage.current
    val setLanguage = LocalSetAppLanguage.current
    Row(
        modifier = androidx.compose.ui.Modifier
            .background(androidx.compose.ui.graphics.Color(0xFFE8EFEA), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = appText(language, "زبان:", "Language:"),
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium
        )
        if (language == AppLanguage.URDU) {
            androidx.compose.material3.Button(
                onClick = { setLanguage(AppLanguage.URDU) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = androidx.compose.ui.Modifier.height(34.dp)
            ) { Text("اردو") }
            androidx.compose.material3.OutlinedButton(
                onClick = { setLanguage(AppLanguage.ENGLISH) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = androidx.compose.ui.Modifier.height(34.dp)
            ) { Text("English") }
        } else {
            androidx.compose.material3.OutlinedButton(
                onClick = { setLanguage(AppLanguage.URDU) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = androidx.compose.ui.Modifier.height(34.dp)
            ) { Text("اردو") }
            androidx.compose.material3.Button(
                onClick = { setLanguage(AppLanguage.ENGLISH) },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = androidx.compose.ui.Modifier.height(34.dp)
            ) { Text("English") }
        }
    }
}

fun localizedSectionTitle(language: AppLanguage, id: String, fallback: String): String {
    if (language == AppLanguage.URDU) return fallback
    return mapOf(
        "members" to "Members",
        "elections" to "Elections & Voting",
        "history_finance" to "Office History & Fees",
        "performance" to "Meetings & Performance",
        "attendance" to "Meeting Attendance",
        "finance" to "Finance",
        "receipts" to "Receipts",
        "ads" to "Advertisements",
        "news" to "News & Press Releases",
        "notices" to "Notifications",
        "constitution" to "Constitution & Rules",
        "meetings" to "Meetings & Minutes",
        "office" to "Office Bearers",
        "activities" to "Activities",
        "reports" to "Performance Reports",
        "settings" to "Settings",
        "admin_access" to "Admin Permissions",
        "backup_restore" to "Backup & Restore",
        "public_opinion" to "Public Opinion & Referendum",
        "governance" to "Governance & Constitution",
        "usage_audit" to "App Usage Report"
    )[id] ?: fallback
}

fun localizedSectionSubtitle(language: AppLanguage, id: String, fallback: String): String {
    if (language == AppLanguage.URDU) return fallback
    return mapOf(
        "members" to "Members and membership",
        "elections" to "Candidates, symbols and results",
        "history_finance" to "Terms, monthly fees and dues",
        "performance" to "Responsibilities and approved tasks",
        "attendance" to "Attendance and late arrivals",
        "finance" to "Income, expenses and dues",
        "receipts" to "Collections and payment receipts",
        "ads" to "Advertising and payments",
        "news" to "Club publications",
        "notices" to "Announcements and circulars",
        "constitution" to "Policies and rules",
        "meetings" to "Minutes and decisions",
        "office" to "Management team",
        "activities" to "Programs and events",
        "reports" to "Performance reviews",
        "settings" to "App preferences",
        "admin_access" to "Delegated administrator permissions",
        "backup_restore" to "Protect and restore records",
        "public_opinion" to "Public votes, concerns and suggestions",
        "governance" to "Rules, elections and office powers",
        "usage_audit" to "Local usage records with consent"
    )[id] ?: fallback
}

fun appTypography(language: AppLanguage): Typography {
    val base = Typography()
    val family = if (language == AppLanguage.URDU) FontFamily(Font(R.font.noto_nastaliq_urdu)) else FontFamily.Default
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family)
    )
}
