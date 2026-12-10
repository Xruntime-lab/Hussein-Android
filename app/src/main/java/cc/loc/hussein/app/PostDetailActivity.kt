package cc.loc.hussein.app

import android.os.Bundle
import android.view.View
import android.widget.TextView

/**
 * Full post text. Launched from the blog list (extras carry the post) or from
 * a deep link /post/<lang>/<slug> (then the post is looked up by slug).
 */
class PostDetailActivity : BaseActivity() {

    companion object {
        const val EXTRA_LANG = "lang"
        const val EXTRA_SLUG = "slug"
        const val EXTRA_TITLE = "title"
        const val EXTRA_DATE = "date"
        const val EXTRA_BODY = "body"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_detail)
        val titleView: TextView = findViewById(R.id.postTitle)
        val dateView: TextView = findViewById(R.id.postDate)
        val bodyView: TextView = findViewById(R.id.postBody)
        val notFound: TextView = findViewById(R.id.notFound)

        val title = intent.getStringExtra(EXTRA_TITLE)
        val body = intent.getStringExtra(EXTRA_BODY)
        if (!title.isNullOrEmpty() && body != null) {
            titleView.text = title
            dateView.text = intent.getStringExtra(EXTRA_DATE) ?: ""
            bodyView.text = body
            return
        }

        val lang = intent.getStringExtra(EXTRA_LANG) ?: "en"
        val slug = intent.getStringExtra(EXTRA_SLUG) ?: ""
        Thread {
            var post: Post? = null
            val cached = Models.parsePublic(Store.loadPublicJson(this))
            post = cached?.first?.lang(lang)?.posts?.firstOrNull { Slug.of(it.title) == slug }
            if (post == null) {
                val fresh = ApiClient.get(ApiClient.BASE + "/api/public")
                if (fresh != null) {
                    Models.parsePublic(fresh)?.let {
                        Store.savePublicJson(this, fresh)
                        post = it.first.lang(lang).posts.firstOrNull { p -> Slug.of(p.title) == slug }
                    }
                }
            }
            val found = post
            runOnUiThread {
                if (found != null) {
                    titleView.text = found.title
                    dateView.text = found.date
                    bodyView.text = found.body
                } else {
                    titleView.visibility = View.GONE
                    dateView.visibility = View.GONE
                    bodyView.visibility = View.GONE
                    notFound.visibility = View.VISIBLE
                }
            }
        }.start()
    }
}
