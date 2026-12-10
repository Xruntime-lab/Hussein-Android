package cc.loc.hussein.app

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class HomeScreen : Screen {
    private lateinit var activity: MainActivity
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var offlineBox: LinearLayout
    private lateinit var heroBox: LinearLayout
    private lateinit var avatar: ImageView
    private lateinit var nameView: TextView
    private lateinit var roleView: TextView
    private lateinit var aboutView: TextView
    private lateinit var socialScroll: HorizontalScrollView
    private lateinit var socialRow: LinearLayout
    private lateinit var clockView: TextView
    private lateinit var tickerView: TextView
    private lateinit var skillsTitle: TextView
    private lateinit var skillsGrid: GridLayout
    private lateinit var resumeTitle: TextView
    private lateinit var resumeBox: LinearLayout
    private lateinit var worksTitle: TextView
    private lateinit var worksBox: LinearLayout
    private lateinit var blogTitle: TextView
    private lateinit var blogBox: LinearLayout
    private lateinit var novaBox: LinearLayout
    private lateinit var novaBtn: TextView
    private lateinit var loadingText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var clockRunning = false
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 60_000)
        }
    }

    override fun createView(activity: MainActivity): View {
        this.activity = activity
        val v = LayoutInflater.from(activity).inflate(R.layout.screen_home, null)
        swipe = v.findViewById(R.id.swipe)
        offlineBox = v.findViewById(R.id.offlineBox)
        heroBox = v.findViewById(R.id.heroBox)
        avatar = v.findViewById(R.id.avatar)
        nameView = v.findViewById(R.id.name)
        roleView = v.findViewById(R.id.role)
        aboutView = v.findViewById(R.id.about)
        socialScroll = v.findViewById(R.id.socialScroll)
        socialRow = v.findViewById(R.id.socialRow)
        clockView = v.findViewById(R.id.clock)
        tickerView = v.findViewById(R.id.ticker)
        skillsTitle = v.findViewById(R.id.skillsTitle)
        skillsGrid = v.findViewById(R.id.skillsGrid)
        resumeTitle = v.findViewById(R.id.resumeTitle)
        resumeBox = v.findViewById(R.id.resumeBox)
        worksTitle = v.findViewById(R.id.worksTitle)
        worksBox = v.findViewById(R.id.worksBox)
        blogTitle = v.findViewById(R.id.blogTitle)
        blogBox = v.findViewById(R.id.blogBox)
        novaBox = v.findViewById(R.id.novaBox)
        novaBtn = v.findViewById(R.id.novaBtn)
        loadingText = v.findViewById(R.id.loadingText)

        swipe.setColorSchemeColors(activity.resources.getColor(R.color.accent, null))
        swipe.setOnRefreshListener { activity.refreshData() }
        v.findViewById<View>(R.id.retryBtn).setOnClickListener { activity.refreshData() }
        render()
        return v
    }

    override fun onShow() {
        val c = activity.content
        if (c != null && c.clockEnabled) startClock()
    }

    override fun onHide() {
        stopClock()
    }

    override fun onDataUpdated() {
        swipe.isRefreshing = false
        render()
        val c = activity.content
        if (c != null && c.clockEnabled) startClock() else stopClock()
    }

    private fun render() {
        val c = activity.content
        if (c == null) {
            offlineBox.visibility = View.VISIBLE
            heroBox.visibility = View.GONE
            socialScroll.visibility = View.GONE
            clockView.visibility = View.GONE
            tickerView.visibility = View.GONE
            skillsTitle.visibility = View.GONE
            skillsGrid.visibility = View.GONE
            resumeTitle.visibility = View.GONE
            resumeBox.visibility = View.GONE
            worksTitle.visibility = View.GONE
            worksBox.visibility = View.GONE
            blogTitle.visibility = View.GONE
            blogBox.visibility = View.GONE
            novaBox.visibility = View.GONE
            loadingText.visibility = View.GONE
            return
        }
        offlineBox.visibility = View.GONE
        loadingText.visibility = View.GONE
        val langCode = activity.currentLang()
        val lang = c.lang(langCode)

        heroBox.visibility = View.VISIBLE
        nameView.text = lang.name
        roleView.text = lang.role
        aboutView.text = lang.about
        roleView.visibility = if (lang.role.isEmpty()) View.GONE else View.VISIBLE
        aboutView.visibility = if (lang.about.isEmpty()) View.GONE else View.VISIBLE
        ImageLoader.load(ImageLoader.thumbUrl("/photo"), avatar, circular = true, reqWidth = 256)

        // Social buttons: only links that are set.
        socialRow.removeAllViews()
        var anySocial = false
        fun addSocial(label: String, value: String, urlOf: (String) -> String) {
            if (value.isBlank()) return
            anySocial = true
            val tv = TextView(activity)
            tv.text = label
            tv.setTextColor(activity.resources.getColor(R.color.accent, null))
            tv.setBackgroundResource(R.drawable.bg_btn_outline)
            tv.setPadding(dp(activity, 14), dp(activity, 8), dp(activity, 14), dp(activity, 8))
            tv.textSize = 14f
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.marginEnd = dp(activity, 8)
            tv.layoutParams = lp
            tv.setOnClickListener { activity.openExternal(urlOf(value.trim())) }
            socialRow.addView(tv)
        }
        addSocial("Telegram", c.link("telegram")) { "https://t.me/" + it.removePrefix("@") }
        addSocial("Instagram", c.link("instagram")) { "https://instagram.com/" + it.removePrefix("@") }
        addSocial("GitHub", c.link("github")) { "https://github.com/" + it.removePrefix("@") }
        addSocial("Email", c.link("email")) { "mailto:$it" }
        addSocial("CV", c.link("cv")) { cvUrl(it) }
        socialScroll.visibility = if (anySocial) View.VISIBLE else View.GONE

        // Clock: time in the configured zone, updated once a minute.
        if (c.clockEnabled) {
            clockView.visibility = View.VISIBLE
            updateClock()
        } else {
            clockView.visibility = View.GONE
        }

        // Ticker: marquee row, only when enabled and non-empty.
        if (c.showTicker && lang.ticker.isNotEmpty()) {
            tickerView.visibility = View.VISIBLE
            tickerView.text = lang.ticker.joinToString("   \u2022   ")
            tickerView.isSelected = true
            try {
                tickerView.setTextColor(Color.parseColor(c.tickerColor))
            } catch (e: Exception) {
                tickerView.setTextColor(activity.resources.getColor(R.color.accent, null))
            }
        } else {
            tickerView.visibility = View.GONE
        }

        // Skills chips.
        if (lang.skills.isNotEmpty()) {
            skillsTitle.visibility = View.VISIBLE
            skillsGrid.visibility = View.VISIBLE
            skillsGrid.removeAllViews()
            for (skill in lang.skills) {
                val chip = TextView(activity)
                chip.text = skill
                chip.setTextColor(activity.resources.getColor(R.color.text, null))
                chip.setBackgroundResource(R.drawable.bg_chip)
                chip.setPadding(dp(activity, 12), dp(activity, 6), dp(activity, 12), dp(activity, 6))
                chip.textSize = 13f
                val lp = GridLayout.LayoutParams()
                lp.setMargins(0, 0, dp(activity, 8), dp(activity, 8))
                chip.layoutParams = lp
                skillsGrid.addView(chip)
            }
        } else {
            skillsTitle.visibility = View.GONE
            skillsGrid.visibility = View.GONE
        }

        // Resume: experience + education.
        if (c.showResume && (lang.expItems.isNotEmpty() || lang.eduItems.isNotEmpty())) {
            resumeTitle.visibility = View.VISIBLE
            resumeBox.visibility = View.VISIBLE
            resumeBox.removeAllViews()
            if (lang.expItems.isNotEmpty()) {
                resumeBox.addView(sectionLabel(activity.getString(R.string.home_experience)))
                for (row in lang.expItems) resumeBox.addView(resumeRow(row))
            }
            if (lang.eduItems.isNotEmpty()) {
                resumeBox.addView(sectionLabel(activity.getString(R.string.home_education)))
                for (row in lang.eduItems) resumeBox.addView(resumeRow(row))
            }
        } else {
            resumeTitle.visibility = View.GONE
            resumeBox.visibility = View.GONE
        }

        // Works.
        if (c.showWorks && lang.works.isNotEmpty()) {
            worksTitle.visibility = View.VISIBLE
            worksBox.visibility = View.VISIBLE
            worksBox.removeAllViews()
            for (row in lang.works) {
                val v = LayoutInflater.from(activity).inflate(R.layout.row_work, worksBox, false)
                v.findViewById<TextView>(R.id.rowTitle).text = row[0]
                val desc = v.findViewById<TextView>(R.id.rowDesc)
                if (row[1].isNotEmpty()) {
                    desc.visibility = View.VISIBLE
                    desc.text = row[1]
                } else {
                    desc.visibility = View.GONE
                }
                if (row[2].isNotEmpty()) {
                    v.setOnClickListener { activity.openExternal(row[2]) }
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = dp(activity, 10)
                v.layoutParams = lp
                worksBox.addView(v)
            }
        } else {
            worksTitle.visibility = View.GONE
            worksBox.visibility = View.GONE
        }

        // Blog.
        if (c.showBlog) {
            blogTitle.visibility = View.VISIBLE
            blogBox.visibility = View.VISIBLE
            blogBox.removeAllViews()
            if (lang.posts.isEmpty()) {
                val empty = TextView(activity)
                empty.text = activity.getString(R.string.empty_posts)
                empty.setTextColor(activity.resources.getColor(R.color.muted, null))
                empty.textSize = 14f
                blogBox.addView(empty)
            } else {
                for (post in lang.posts) {
                    val v = LayoutInflater.from(activity).inflate(R.layout.row_post, blogBox, false)
                    v.findViewById<TextView>(R.id.rowDate).text = post.date
                    v.findViewById<TextView>(R.id.rowTitle).text = post.title
                    val ex = v.findViewById<TextView>(R.id.rowExcerpt)
                    if (post.excerpt.isNotEmpty()) {
                        ex.visibility = View.VISIBLE
                        ex.text = post.excerpt
                    } else {
                        ex.visibility = View.GONE
                    }
                    v.setOnClickListener { activity.openPost(langCode, post) }
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.bottomMargin = dp(activity, 10)
                    v.layoutParams = lp
                    blogBox.addView(v)
                }
            }
        } else {
            blogTitle.visibility = View.GONE
            blogBox.visibility = View.GONE
        }

        // NOVA section.
        val novaLink = c.link("nova")
        if (c.showNova && novaLink.isNotEmpty()) {
            novaBox.visibility = View.VISIBLE
            novaBtn.setOnClickListener { activity.openExternal(novaUrl(novaLink)) }
        } else {
            novaBox.visibility = View.GONE
        }
    }

    private fun sectionLabel(text: String): TextView {
        val tv = TextView(activity)
        tv.text = text
        tv.setTextColor(activity.resources.getColor(R.color.text, null))
        tv.textSize = 15f
        tv.setTypeface(null, android.graphics.Typeface.BOLD)
        tv.setPadding(0, dp(activity, 10), 0, dp(activity, 2))
        return tv
    }

    private fun resumeRow(row: List<String>): View {
        val v = LayoutInflater.from(activity).inflate(R.layout.row_resume, resumeBox, false)
        v.findViewById<TextView>(R.id.rowDate).text = row[0]
        v.findViewById<TextView>(R.id.rowTitle).text = row[1]
        val desc = v.findViewById<TextView>(R.id.rowDesc)
        if (row[2].isNotEmpty()) {
            desc.visibility = View.VISIBLE
            desc.text = row[2]
        } else {
            desc.visibility = View.GONE
        }
        return v
    }

    private fun cvUrl(v: String): String {
        return when {
            v.startsWith("http://") || v.startsWith("https://") -> v
            v.startsWith("/") -> ApiClient.BASE + v
            else -> "https://$v"
        }
    }

    private fun novaUrl(v: String): String {
        return when {
            v.startsWith("http://") || v.startsWith("https://") -> v
            v.startsWith("/") -> ApiClient.BASE + v
            else -> "https://t.me/" + v.removePrefix("@")
        }
    }

    private fun startClock() {
        if (clockRunning) return
        clockRunning = true
        handler.post(clockRunnable)
    }

    private fun stopClock() {
        if (!clockRunning) return
        clockRunning = false
        handler.removeCallbacks(clockRunnable)
    }

    private fun updateClock() {
        val c = activity.content ?: return
        if (!c.clockEnabled) return
        val tz = if (c.clockMode == "local") {
            TimeZone.getDefault()
        } else {
            try {
                TimeZone.getTimeZone(c.clockTimeZone)
            } catch (e: Exception) {
                TimeZone.getTimeZone("Asia/Baghdad")
            }
        }
        val fmt = SimpleDateFormat("HH:mm", Locale(activity.currentLang()))
        fmt.timeZone = tz
        clockView.text = fmt.format(Date())
    }
}
