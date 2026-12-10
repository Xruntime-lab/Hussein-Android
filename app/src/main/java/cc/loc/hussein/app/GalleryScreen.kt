package cc.loc.hussein.app

import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class GalleryScreen : Screen {
    private lateinit var activity: MainActivity
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var list: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var adapter: GalleryAdapter

    override fun createView(activity: MainActivity): View {
        this.activity = activity
        val v = LayoutInflater.from(activity).inflate(R.layout.screen_gallery, null)
        swipe = v.findViewById(R.id.swipe)
        list = v.findViewById(R.id.galleryList)
        emptyText = v.findViewById(R.id.emptyText)
        swipe.setColorSchemeColors(activity.resources.getColor(R.color.accent, null))
        swipe.setOnRefreshListener { activity.refreshData() }
        list.layoutManager = GridLayoutManager(activity, 3)
        list.setHasFixedSize(true)
        adapter = GalleryAdapter(activity.galleryIds) { id ->
            activity.openImage(ImageLoader.absUrl("/gal/$id"))
        }
        list.adapter = adapter
        render()
        return v
    }

    override fun onShow() {}

    override fun onHide() {}

    override fun onDataUpdated() {
        swipe.isRefreshing = false
        render()
    }

    private fun render() {
        adapter.update(activity.galleryIds)
        emptyText.visibility = if (activity.galleryIds.isEmpty()) View.VISIBLE else View.GONE
    }
}
