package cc.loc.hussein.app

import org.json.JSONArray
import org.json.JSONObject

/** One blog post: [date, title, excerpt, body?] — old posts have only 3 fields. */
data class Post(
    val date: String,
    val title: String,
    val excerpt: String,
    val body: String
)

data class LangContent(
    val name: String = "",
    val role: String = "",
    val about: String = "",
    val skills: List<String> = emptyList(),
    val expItems: List<List<String>> = emptyList(),
    val eduItems: List<List<String>> = emptyList(),
    val works: List<List<String>> = emptyList(),
    val posts: List<Post> = emptyList(),
    val ticker: List<String> = emptyList(),
    val tkLabel: String = "",
    val aiTitle: String = "",
    val aiHello: String = "",
    val aiPh: String = ""
)

data class SiteContent(
    val showResume: Boolean = false,
    val showWorks: Boolean = false,
    val showBlog: Boolean = false,
    val showTicker: Boolean = false,
    val showNova: Boolean = false,
    val showForm: Boolean = false,
    val clockEnabled: Boolean = false,
    val clockMode: String = "zone",
    val clockTimeZone: String = "Asia/Baghdad",
    val tickerColor: String = "#00E5FF",
    val aiOn: Boolean = false,
    val links: Map<String, String> = emptyMap(),
    val fa: LangContent = LangContent(),
    val ar: LangContent = LangContent(),
    val en: LangContent = LangContent()
) {
    fun lang(code: String): LangContent = when (code) {
        "fa" -> fa
        "ar" -> ar
        else -> en
    }

    fun link(key: String): String = links[key] ?: ""
}

data class SiteApp(
    val id: String,
    val title: String,
    val tg: String,
    val category: String,
    val icon: String,
    val image: String,
    val description: String,
    val url: String,
    val download: String,
    val banner: String,
    val tagline: String,
    val badge: String,
    val rating: String,
    val size: String,
    val downloads: String,
    val shots: List<String>,
    val featured: Boolean,
    val enabled: Boolean,
    val order: Int
)

object Models {

    private fun strArr(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a == null) return out
        for (i in 0 until a.length()) {
            val s = a.optString(i, "")
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }

    /** Rows are [a, b, c] arrays; missing cells become "". */
    private fun rowsArr(a: JSONArray?): List<List<String>> {
        val out = ArrayList<List<String>>()
        if (a == null) return out
        for (i in 0 until a.length()) {
            val r = a.optJSONArray(i) ?: continue
            val row = ArrayList<String>()
            for (j in 0 until 3) row.add(r.optString(j, ""))
            if (row.any { it.isNotEmpty() }) out.add(row)
        }
        return out
    }

    private fun parsePost(a: JSONArray): Post {
        val date = a.optString(0, "")
        val title = a.optString(1, "")
        val excerpt = a.optString(2, "")
        val body = if (a.length() > 3) a.optString(3, "") else ""
        return Post(date, title, excerpt, if (body.isNotEmpty()) body else excerpt)
    }

    fun parseLang(o: JSONObject?): LangContent {
        if (o == null) return LangContent()
        val posts = ArrayList<Post>()
        val pa = o.optJSONArray("posts")
        if (pa != null) {
            for (i in 0 until pa.length()) {
                val p = pa.optJSONArray(i) ?: continue
                val post = parsePost(p)
                if (post.title.isNotEmpty()) posts.add(post)
            }
        }
        return LangContent(
            name = o.optString("name", ""),
            role = o.optString("role", ""),
            about = o.optString("about", ""),
            skills = strArr(o.optJSONArray("skills")),
            expItems = rowsArr(o.optJSONArray("expItems")),
            eduItems = rowsArr(o.optJSONArray("eduItems")),
            works = rowsArr(o.optJSONArray("works")),
            posts = posts,
            ticker = strArr(o.optJSONArray("ticker")),
            tkLabel = o.optString("tkLabel", ""),
            aiTitle = o.optString("aiTitle", ""),
            aiHello = o.optString("aiHello", ""),
            aiPh = o.optString("aiPh", "")
        )
    }

    /** Parses GET /api/public -> {ok, content, gallery, pv, rev}. Returns null when not ok. */
    fun parsePublic(json: String?): Pair<SiteContent, List<String>>? {
        if (json.isNullOrEmpty()) return null
        return try {
            val root = JSONObject(json)
            if (!root.optBoolean("ok", false)) return null
            val c = root.optJSONObject("content") ?: return null
            val show = c.optJSONObject("show")
            val clock = c.optJSONObject("clock")
            val ai = c.optJSONObject("ai")
            val linksObj = c.optJSONObject("links")
            val links = HashMap<String, String>()
            if (linksObj != null) {
                val keys = linksObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    links[k] = linksObj.optString(k, "")
                }
            }
            val content = SiteContent(
                showResume = show?.optBoolean("resume", false) ?: false,
                showWorks = show?.optBoolean("works", false) ?: false,
                showBlog = show?.optBoolean("blog", false) ?: false,
                showTicker = show?.optBoolean("ticker", false) ?: false,
                showNova = show?.optBoolean("nova", false) ?: false,
                showForm = show?.optBoolean("form", false) ?: false,
                clockEnabled = clock?.optBoolean("enabled", false) ?: false,
                clockMode = clock?.optString("mode", "zone") ?: "zone",
                clockTimeZone = clock?.optString("timeZone", "Asia/Baghdad") ?: "Asia/Baghdad",
                tickerColor = c.optString("tickerColor", "#00E5FF"),
                aiOn = ai?.optBoolean("on", false) ?: false,
                links = links,
                fa = parseLang(c.optJSONObject("fa")),
                ar = parseLang(c.optJSONObject("ar")),
                en = parseLang(c.optJSONObject("en"))
            )
            val gallery = strArr(root.optJSONArray("gallery"))
            Pair(content, gallery)
        } catch (e: Exception) {
            null
        }
    }

    /** Parses GET /api/apps -> {ok, apps:[...]}. Returns empty list when not ok. */
    fun parseApps(json: String?): List<SiteApp> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val root = JSONObject(json)
            if (!root.optBoolean("ok", false)) return emptyList()
            val arr = root.optJSONArray("apps") ?: return emptyList()
            val out = ArrayList<SiteApp>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val rating = o.opt("rating")
                val ratingStr = when (rating) {
                    null, JSONObject.NULL -> ""
                    is Number -> rating.toString()
                    else -> rating.toString()
                }
                out.add(
                    SiteApp(
                        id = o.optString("id", ""),
                        title = o.optString("title", ""),
                        tg = o.optString("tg", ""),
                        category = o.optString("category", ""),
                        icon = o.optString("icon", ""),
                        image = o.optString("image", ""),
                        description = o.optString("description", ""),
                        url = o.optString("url", ""),
                        download = o.optString("download", ""),
                        banner = o.optString("banner", ""),
                        tagline = o.optString("tagline", ""),
                        badge = o.optString("badge", ""),
                        rating = ratingStr,
                        size = o.optString("size", ""),
                        downloads = o.optString("downloads", ""),
                        shots = strArr(o.optJSONArray("shots")),
                        featured = o.optBoolean("featured", false),
                        enabled = o.optBoolean("enabled", true),
                        order = o.optInt("order", 0)
                    )
                )
            }
            // Enabled only, featured first, then by order.
            out.filter { it.enabled }.sortedWith(
                compareByDescending<SiteApp> { it.featured }.thenBy { it.order }
            )
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Parses GitHub releases/latest. Returns (tagName, apkDownloadUrl) or null. */
    fun parseLatestRelease(json: String?): Pair<String, String>? {
        if (json.isNullOrEmpty()) return null
        return try {
            val root = JSONObject(json)
            val tag = root.optString("tag_name", "")
            if (tag.isEmpty()) return null
            var apkUrl = ""
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        break
                    }
                }
            }
            Pair(tag, apkUrl)
        } catch (e: Exception) {
            null
        }
    }

    /** "v3.0.1" vs "3.0.0" -> true when the tag is newer. */
    fun isNewerVersion(tag: String, current: String): Boolean {
        fun parts(v: String): List<Int> {
            return v.trim().removePrefix("v").split(".", "-", "_")
                .map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        }
        val a = parts(tag)
        val b = parts(current)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val x = if (i < a.size) a[i] else 0
            val y = if (i < b.size) b[i] else 0
            if (x != y) return x > y
        }
        return false
    }
}
