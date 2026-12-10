package cc.loc.hussein.app

import android.Manifest
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File

class MainActivity : BaseActivity() {

    var content: SiteContent? = null
    var galleryIds: List<String> = emptyList()
    var apps: List<SiteApp> = emptyList()

    private lateinit var container: FrameLayout
    private lateinit var navBar: LinearLayout
    private lateinit var updateBanner: LinearLayout
    private lateinit var updateText: TextView

    private var currentTab = TAB_HOME
    private var currentScreen: Screen? = null
    private var loading = false

    private var updateApkUrl: String? = null
    private var updateDownloadId: Long = -1
    private var updateReceiver: BroadcastReceiver? = null
    private var pendingDownload: Triple<String, String, String>? = null

    companion object {
        const val TAB_HOME = "home"
        const val TAB_GALLERY = "gallery"
        const val TAB_APPS = "apps"
        const val TAB_CHAT = "chat"
        const val TAB_CONTACT = "contact"
        private const val REQ_STORAGE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ImageLoader.init(this)
        setContentView(R.layout.activity_main)
        container = findViewById(R.id.container)
        navBar = findViewById(R.id.navBar)
        updateBanner = findViewById(R.id.updateBanner)
        updateText = findViewById(R.id.updateText)
        findViewById<View>(R.id.langBtn).setOnClickListener { cycleLanguage() }
        findViewById<View>(R.id.updateBtn).setOnClickListener { downloadUpdate() }
        loadCache()
        showTab(TAB_HOME)
        refreshData()
        checkUpdate()
        registerUpdateReceiver()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onDestroy() {
        try {
            updateReceiver?.let { unregisterReceiver(it) }
        } catch (e: Exception) {
            // already unregistered
        }
        super.onDestroy()
    }

    fun currentLang(): String = Store.lang(this)

    // ---------------- data ----------------

    private fun loadCache() {
        Models.parsePublic(Store.loadPublicJson(this))?.let {
            content = it.first
            galleryIds = it.second
        }
        apps = Models.parseApps(Store.loadAppsJson(this))
    }

    /** Fetches /api/public + /api/apps in the background, caches, re-renders. */
    fun refreshData() {
        if (loading) return
        loading = true
        Thread {
            val pubJson = ApiClient.get(ApiClient.BASE + "/api/public")
            val appsJson = ApiClient.get(ApiClient.BASE + "/api/apps")
            if (pubJson != null) {
                Models.parsePublic(pubJson)?.let {
                    content = it.first
                    galleryIds = it.second
                    Store.savePublicJson(this, pubJson)
                }
            }
            if (appsJson != null) {
                var ok = false
                try {
                    ok = JSONObject(appsJson).optBoolean("ok", false)
                } catch (e: Exception) {
                    ok = false
                }
                if (ok) {
                    apps = Models.parseApps(appsJson)
                    Store.saveAppsJson(this, appsJson)
                }
            }
            loading = false
            runOnUiThread {
                rebuildNav()
                currentScreen?.onDataUpdated()
            }
        }.start()
    }

    // ---------------- navigation ----------------

    fun showTab(tab: String) {
        if (tab == currentTab && currentScreen != null) return
        currentScreen?.onHide()
        currentTab = tab
        val screen: Screen = when (tab) {
            TAB_GALLERY -> GalleryScreen()
            TAB_APPS -> AppsScreen()
            TAB_CHAT -> ChatScreen()
            TAB_CONTACT -> ContactScreen()
            else -> HomeScreen()
        }
        container.removeAllViews()
        container.addView(screen.createView(this))
        currentScreen = screen
        screen.onShow()
        rebuildNav()
    }

    private fun rebuildNav() {
        if (currentTab == TAB_CHAT && content?.aiOn != true) currentTab = TAB_HOME
        if (currentTab == TAB_CONTACT && content?.showForm != true) currentTab = TAB_HOME
        val tabs = ArrayList<Pair<String, Int>>()
        tabs.add(TAB_HOME to R.string.nav_home)
        tabs.add(TAB_GALLERY to R.string.nav_gallery)
        tabs.add(TAB_APPS to R.string.nav_apps)
        if (content?.aiOn == true) tabs.add(TAB_CHAT to R.string.nav_chat)
        if (content?.showForm == true) tabs.add(TAB_CONTACT to R.string.nav_contact)
        navBar.removeAllViews()
        val selectable = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, selectable, true)
        for ((tab, labelRes) in tabs) {
            val tv = TextView(this)
            tv.text = getString(labelRes)
            tv.gravity = Gravity.CENTER
            tv.textSize = 13f
            tv.setPadding(0, dp(this, 10), 0, dp(this, 10))
            tv.layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            val selected = tab == currentTab
            tv.setTextColor(
                resources.getColor(if (selected) R.color.accent else R.color.muted, null)
            )
            tv.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            tv.setBackgroundResource(selectable.resourceId)
            tv.setOnClickListener { showTab(tab) }
            navBar.addView(tv)
        }
    }

    private fun cycleLanguage() {
        Store.setLang(this, Store.nextLang(currentLang()))
        recreate()
    }

    // ---------------- deep links ----------------

    private fun handleIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.host != "hussein.loc.cc") return
        val seg = uri.pathSegments
        if (seg.size >= 3 && seg[0] == "post") {
            val lang = seg[1]
            val slug = uri.encodedPath?.split("/")?.getOrNull(3) ?: ""
            if (slug.isNotEmpty()) openPostBySlug(lang, slug)
        } else {
            showTab(TAB_HOME)
        }
    }

    fun openPost(lang: String, post: Post) {
        val i = Intent(this, PostDetailActivity::class.java)
        i.putExtra(PostDetailActivity.EXTRA_LANG, lang)
        i.putExtra(PostDetailActivity.EXTRA_TITLE, post.title)
        i.putExtra(PostDetailActivity.EXTRA_DATE, post.date)
        i.putExtra(PostDetailActivity.EXTRA_BODY, post.body)
        startActivity(i)
    }

    fun openPostBySlug(lang: String, slug: String, triedFetch: Boolean = false) {
        val c = content
        if (c != null) {
            val post = c.lang(lang).posts.firstOrNull { Slug.of(it.title) == slug }
            if (post != null) {
                openPost(lang, post)
            } else {
                Toast.makeText(this, R.string.post_not_found, Toast.LENGTH_SHORT).show()
            }
            return
        }
        if (triedFetch) {
            Toast.makeText(this, R.string.post_not_found, Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            val pubJson = ApiClient.get(ApiClient.BASE + "/api/public")
            if (pubJson != null) {
                Models.parsePublic(pubJson)?.let {
                    content = it.first
                    galleryIds = it.second
                    Store.savePublicJson(this, pubJson)
                }
            }
            runOnUiThread { openPostBySlug(lang, slug, true) }
        }.start()
    }

    fun openImage(url: String) {
        val i = Intent(this, ImageViewerActivity::class.java)
        i.putExtra(ImageViewerActivity.EXTRA_URL, url)
        startActivity(i)
    }

    fun openExternal(url: String) {
        if (url.isEmpty()) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.error_loading, Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------- apps: download / open ----------------

    fun onAppAction(app: SiteApp) {
        if (app.download.startsWith("/dl/")) {
            downloadAppFile(app)
        } else if (app.url.isNotEmpty()) {
            openExternal(app.url)
        }
    }

    private fun downloadAppFile(app: SiteApp) {
        val url = ImageLoader.absUrl(app.download)
        val fileName = Uri.parse(url).lastPathSegment
            ?: ((if (app.title.isNotEmpty()) app.title else "app") + ".apk")
        enqueueDownload(url, fileName, if (app.title.isNotEmpty()) app.title else getString(R.string.app_name))
    }

    private fun enqueueDownload(url: String, fileName: String, title: String) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = Triple(url, fileName, title)
            Toast.makeText(this, R.string.need_storage, Toast.LENGTH_LONG).show()
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                REQ_STORAGE
            )
            return
        }
        try {
            val req = DownloadManager.Request(Uri.parse(url))
            req.setMimeType("application/vnd.android.package-archive")
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            req.setTitle(title)
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(req)
            if (fileName == "Hussein.apk") updateDownloadId = id
            Toast.makeText(this, R.string.download_started, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            openExternal(url)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_STORAGE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            val p = pendingDownload
            pendingDownload = null
            if (p != null) enqueueDownload(p.first, p.second, p.third)
        }
    }

    // ---------------- self-update ----------------

    private fun checkUpdate() {
        Thread {
            val json = ApiClient.get(
                "https://api.github.com/repos/Xruntime-lab/Hussein-Android/releases/latest"
            )
            val parsed = Models.parseLatestRelease(json) ?: return@Thread
            val (tag, apkUrl) = parsed
            if (apkUrl.isEmpty()) return@Thread
            if (!Models.isNewerVersion(tag, BuildConfig.VERSION_NAME)) return@Thread
            runOnUiThread {
                updateApkUrl = apkUrl
                updateText.text = getString(R.string.update_available, tag)
                updateBanner.visibility = View.VISIBLE
            }
        }.start()
    }

    private fun downloadUpdate() {
        val url = updateApkUrl ?: return
        enqueueDownload(url, "Hussein.apk", getString(R.string.app_name))
    }

    private fun registerUpdateReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (id == -1L || id != updateDownloadId) return
                val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                val c = dm.query(DownloadManager.Query().setFilterById(id))
                var ok = false
                try {
                    if (c.moveToFirst()) {
                        ok = c.getInt(
                            c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                        ) == DownloadManager.STATUS_SUCCESSFUL
                    }
                } catch (e: Exception) {
                    ok = false
                } finally {
                    c.close()
                }
                if (ok) installUpdateFile()
            }
        }
        updateReceiver = receiver
        ContextCompat.registerReceiver(
            this, receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun installUpdateFile() {
        val file = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Hussein.apk"
        )
        if (!file.exists()) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_LONG).show()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(
                this, "cc.loc.hussein.twa.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_LONG).show()
        }
    }
}
