package cc.loc.hussein.app

import android.os.Bundle
import android.view.View
import android.widget.ImageView

/** Full-screen image viewer. Tap anywhere to close. */
class ImageViewerActivity : BaseActivity() {

    companion object {
        const val EXTRA_URL = "url"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_viewer)
        val img: ImageView = findViewById(R.id.fullImage)
        val url = intent.getStringExtra(EXTRA_URL) ?: ""
        ImageLoader.load(url, img, reqWidth = 2048)
        findViewById<View>(R.id.viewerRoot).setOnClickListener { finish() }
        img.setOnClickListener { finish() }
    }
}
