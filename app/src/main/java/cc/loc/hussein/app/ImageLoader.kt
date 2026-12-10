package cc.loc.hussein.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.LruCache
import android.widget.ImageView
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Small image loader: background threads, memory LruCache + disk cache,
 * downsampling so big photos never blow up memory. No third-party image libraries.
 */
object ImageLoader {
    private val executor = Executors.newFixedThreadPool(4)

    private val memCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private var diskDir: File? = null

    fun init(ctx: Context) {
        if (diskDir == null) diskDir = File(ctx.cacheDir, "img").apply { mkdirs() }
    }

    /** Absolute URL for a site path ("/gal/abc" or "https://..."). */
    fun absUrl(path: String): String {
        if (path.isEmpty()) return ""
        return if (path.startsWith("http://") || path.startsWith("https://")) path
        else ApiClient.BASE + path
    }

    /** Thumbnail URL: /gal/<id> and /photo get ?w=320 (server resizes); others unchanged. */
    fun thumbUrl(path: String): String {
        if (path.isEmpty()) return ""
        val abs = absUrl(path)
        val isResizable = path == "/photo" || path.startsWith("/photo?") ||
            path.startsWith("/gal/")
        if (!isResizable) return abs
        val sep = if (abs.contains("?")) "&" else "?"
        return abs + sep + "w=320"
    }

    fun load(url: String, view: ImageView, circular: Boolean = false, reqWidth: Int = 640) {
        if (url.isEmpty()) {
            view.setImageBitmap(null)
            return
        }
        view.setTag(R.id.img_tag_url, url)
        val cached = memCache.get(url + if (circular) "|c" else "")
        if (cached != null) {
            view.setImageBitmap(cached)
            return
        }
        view.setImageBitmap(null)
        executor.execute {
            val bmp = fetch(url, circular, reqWidth)
            if (bmp != null) {
                memCache.put(url + if (circular) "|c" else "", bmp)
                if (view.getTag(R.id.img_tag_url) == url) {
                    view.post { view.setImageBitmap(bmp) }
                }
            }
        }
    }

    private fun fetch(url: String, circular: Boolean, reqWidth: Int): Bitmap? {
        return try {
            val bytes = diskBytes(url) ?: downloadBytes(url) ?: return null
            var bmp = decodeSampled(bytes, reqWidth) ?: return null
            if (circular) bmp = circularCrop(bmp)
            bmp
        } catch (e: Exception) {
            null
        }
    }

    private fun diskFile(url: String): File? {
        val dir = diskDir ?: return null
        val name = md5(url) + ".img"
        return File(dir, name)
    }

    private fun diskBytes(url: String): ByteArray? {
        return try {
            val f = diskFile(url) ?: return null
            if (!f.exists() || f.length() == 0L) return null
            f.readBytes()
        } catch (e: Exception) {
            null
        }
    }

    private fun downloadBytes(url: String): ByteArray? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("User-Agent", ApiClient.UA)
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return null
            try {
                val f = diskFile(url)
                if (f != null) FileOutputStream(f).use { it.write(bytes) }
            } catch (e: Exception) {
                // disk cache is best-effort only
            }
            bytes
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun decodeSampled(bytes: ByteArray, reqWidth: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            val w = bounds.outWidth
            while (w / sample > reqWidth && sample < 16) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Exception) {
            null
        }
    }

    private fun circularCrop(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = size / 2f
        canvas.drawCircle(cx, cx, cx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val left = (src.width - size) / 2f
        val top = (src.height - size) / 2f
        canvas.drawBitmap(src, -left, -top, paint)
        return out
    }

    private fun md5(s: String): String {
        return try {
            val d = MessageDigest.getInstance("MD5").digest(s.toByteArray(Charsets.UTF_8))
            d.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        } catch (e: Exception) {
            s.hashCode().toString()
        }
    }
}
