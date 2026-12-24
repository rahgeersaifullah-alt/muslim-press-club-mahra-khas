package pk.maahra.muslimpressclub

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text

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
    OutlinedButton(onClick = {
        val next = if (language == AppLanguage.URDU) AppLanguage.ENGLISH else AppLanguage.URDU
        setLanguage(next)
    }) {
        Text(if (language == AppLanguage.URDU) "English" else "اردو")
    }
}
