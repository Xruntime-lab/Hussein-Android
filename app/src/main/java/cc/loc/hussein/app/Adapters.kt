package cc.loc.hussein.app

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class ChatMsg(val role: String, val content: String)

class GalleryAdapter(
    private var ids: List<String>,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<GalleryAdapter.Holder>() {

    class Holder(val img: ImageView) : RecyclerView.ViewHolder(img)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gallery, parent, false) as ImageView
        return Holder(v)
    }

    override fun onBindViewHolder(h: Holder, pos: Int) {
        val id = ids[pos]
        ImageLoader.load(ImageLoader.thumbUrl("/gal/$id"), h.img, reqWidth = 320)
        h.img.setOnClickListener { onClick(id) }
    }

    override fun getItemCount(): Int = ids.size

    fun update(newIds: List<String>) {
        ids = newIds
        notifyDataSetChanged()
    }
}

class AppsAdapter(
    private var apps: List<SiteApp>,
    private val onAction: (SiteApp) -> Unit
) : RecyclerView.Adapter<AppsAdapter.Holder>() {

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.appImage)
        val icon: TextView = v.findViewById(R.id.appIcon)
        val title: TextView = v.findViewById(R.id.appTitle)
        val desc: TextView = v.findViewById(R.id.appDesc)
        val meta: TextView = v.findViewById(R.id.appMeta)
        val btn: TextView = v.findViewById(R.id.appBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(h: Holder, pos: Int) {
        val a = apps[pos]
        if (a.image.isNotEmpty()) {
            h.img.visibility = View.VISIBLE
            ImageLoader.load(ImageLoader.thumbUrl(a.image), h.img, reqWidth = 640)
        } else {
            h.img.visibility = View.GONE
        }
        if (a.icon.isNotEmpty()) {
            h.icon.visibility = View.VISIBLE
            h.icon.text = a.icon
        } else {
            h.icon.visibility = View.GONE
        }
        h.title.text = if (a.title.isNotEmpty()) a.title else a.tg
        if (a.description.isNotEmpty()) {
            h.desc.visibility = View.VISIBLE
            h.desc.text = a.description
        } else {
            h.desc.visibility = View.GONE
        }
        val metaParts = ArrayList<String>()
        if (a.badge.isNotEmpty()) metaParts.add(a.badge)
        if (a.tagline.isNotEmpty()) metaParts.add(a.tagline)
        if (a.size.isNotEmpty()) metaParts.add(a.size)
        if (a.downloads.isNotEmpty()) metaParts.add(a.downloads)
        if (a.rating.isNotEmpty()) metaParts.add("\u2605 " + a.rating)
        if (metaParts.isNotEmpty()) {
            h.meta.visibility = View.VISIBLE
            h.meta.text = metaParts.joinToString(" \u00b7 ")
        } else {
            h.meta.visibility = View.GONE
        }
        h.btn.text = if (a.download.startsWith("/dl/")) {
            h.btn.context.getString(R.string.download)
        } else {
            h.btn.context.getString(R.string.open)
        }
        h.btn.setOnClickListener { onAction(a) }
    }

    override fun getItemCount(): Int = apps.size

    fun update(newApps: List<SiteApp>) {
        apps = newApps
        notifyDataSetChanged()
    }
}

class ChatAdapter(
    private val messages: List<ChatMsg>
) : RecyclerView.Adapter<ChatAdapter.Holder>() {

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val text: TextView = v.findViewById(R.id.msgText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_msg, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(h: Holder, pos: Int) {
        val m = messages[pos]
        h.text.text = m.content
        val lp = h.text.layoutParams as FrameLayout.LayoutParams
        val ctx = h.text.context
        if (m.role == "user") {
            lp.gravity = Gravity.END
            lp.marginStart = dp(ctx, 48)
            lp.marginEnd = 0
            h.text.setBackgroundResource(R.drawable.bg_bubble_user)
        } else {
            lp.gravity = Gravity.START
            lp.marginStart = 0
            lp.marginEnd = dp(ctx, 48)
            h.text.setBackgroundResource(R.drawable.bg_bubble_ai)
        }
        h.text.layoutParams = lp
    }

    override fun getItemCount(): Int = messages.size
}
