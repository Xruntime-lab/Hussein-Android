package cc.loc.hussein.app

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

/** Language choice + last-good server JSON cache (SharedPreferences). */
object Store {
    private const val PREFS = "hussein_native"
    private const val KEY_LANG = "lang"
    private const val KEY_PUBLIC = "public_json"
    private const val KEY_APPS = "apps_json"

    val LANGS = arrayOf("fa", "ar", "en")

    fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** fa -> fa, ar -> ar, anything else -> en. */
    fun defaultLang(): String {
        return when (Locale.getDefault().language) {
            "fa" -> "fa"
            "ar" -> "ar"
            else -> "en"
        }
    }

    fun lang(ctx: Context): String {
        val saved = prefs(ctx).getString(KEY_LANG, null)
        return if (saved != null && LANGS.contains(saved)) saved else defaultLang()
    }

    fun setLang(ctx: Context, code: String) {
        if (LANGS.contains(code)) prefs(ctx).edit().putString(KEY_LANG, code).apply()
    }

    /** Next language in the cycle fa -> ar -> en -> fa (shown on the top-bar button). */
    fun nextLang(current: String): String = when (current) {
        "fa" -> "ar"
        "ar" -> "en"
        else -> "fa"
    }

    fun loadPublicJson(ctx: Context): String? = prefs(ctx).getString(KEY_PUBLIC, null)
    fun savePublicJson(ctx: Context, json: String) {
        prefs(ctx).edit().putString(KEY_PUBLIC, json).apply()
    }

    fun loadAppsJson(ctx: Context): String? = prefs(ctx).getString(KEY_APPS, null)
    fun saveAppsJson(ctx: Context, json: String) {
        prefs(ctx).edit().putString(KEY_APPS, json).apply()
    }
}
