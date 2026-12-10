package cc.loc.hussein.app

import java.net.URLEncoder
import java.util.Locale

/**
 * Post slug, exactly like the site's postSlug():
 * lowercase, whitespace runs -> "-", keep only letters/digits/hyphens,
 * max 80 chars, then percent-encoded. Deep links compare the encoded form.
 */
object Slug {
    fun of(title: String): String {
        val s = title.trim().lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), "-")
            .filter { it.isLetterOrDigit() || it == '-' }
            .take(80)
        if (s.isEmpty()) return ""
        return try {
            URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        } catch (e: Exception) {
            s
        }
    }
}
