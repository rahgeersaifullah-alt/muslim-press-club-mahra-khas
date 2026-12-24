package pk.maahra.muslimpressclub

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Optional local-only usage audit; never uploads data or reads sensitive phone content. */
object UsageAudit {
    private const val PREFS = "mpc_usage_audit_v1"
    private const val CONSENT = "analytics_consent"
    private const val EVENTS = "events"
    private const val SESSION_START = "session_start"

    fun consentGiven(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(CONSENT, false)

    fun setConsent(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(CONSENT, enabled).apply()
        if (enabled && !prefs.getBoolean("first_consent_recorded", false)) {
            append(context, "first_opt_in", "ایپ استعمال کے اعدادوشمار کی رضامندی")
            prefs.edit().putBoolean("first_consent_recorded", true).apply()
        }
    }

    fun append(context: Context, event: String, detail: String = "") {
        if (!consentGiven(context)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val log = try { JSONArray(prefs.getString(EVENTS, "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now))
        val appVersion = try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown" } catch (_: Exception) { "unknown" }
        log.put(JSONObject().put("event", event).put("detail", detail).put("timestamp", now)
            .put("dateTime", stamp).put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("androidVersion", Build.VERSION.RELEASE ?: "unknown").put("appVersion", appVersion))
        while (log.length() > 2000) log.remove(0)
        prefs.edit().putString(EVENTS, log.toString()).apply()
    }

    fun startSession(context: Context) {
        if (!consentGiven(context)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("first_launch_recorded", false)) {
            val installedAt = try { Date(context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime).toString() } catch (_: Exception) { "نامعلوم" }
            append(context, "first_launch", "اس ڈیوائس پر پہلی رضامندی یافتہ اوپن؛ انسٹال وقت: $installedAt")
            prefs.edit().putBoolean("first_launch_recorded", true).apply()
        }
        prefs.edit().putLong(SESSION_START, System.currentTimeMillis()).apply()
        append(context, "app_foreground", "ایپ کھولی/سامنے لائی گئی")
    }

    fun endSession(context: Context) {
        if (!consentGiven(context)) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val start = prefs.getLong(SESSION_START, 0L)
        if (start > 0L) {
            val duration = ((System.currentTimeMillis() - start).coerceAtLeast(0L) / 1000L)
            append(context, "app_background", "ایپ پس منظر میں گئی؛ دورانیہ $duration سیکنڈ")
            prefs.edit().remove(SESSION_START).apply()
        }
    }

    fun logSectionVisit(context: Context, sectionId: String, title: String) {
        append(context, "section_visit", "$title ($sectionId)")
    }

    fun logSectionExit(context: Context, sectionId: String, title: String, durationSeconds: Long) {
        append(context, "section_exit", "$title ($sectionId)؛ دورانیہ $durationSeconds سیکنڈ")
    }

    fun eventCount(context: Context, eventName: String): Int {
        val log = read(context)
        return (0 until log.length()).count { log.optJSONObject(it)?.optString("event") == eventName }
    }

    fun read(context: Context): JSONArray {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(EVENTS, "[]") ?: "[]"
        return try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }
}