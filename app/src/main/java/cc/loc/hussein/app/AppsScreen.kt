package cc.loc.hussein.app

import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class AppsScreen : Screen {
    private lateinit var activity: MainActivity
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var list: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var adapter: AppsAdapter

    override fun createView(activity: MainActivity): View {
        this.activity = activity
        val v = LayoutInflater.from(activity).inflate(R.layout.screen_apps, null)
        swipe = v.findViewById(R.id.swipe)
        list = v.findViewById(R.id.appsList)
        emptyText = v.findViewById(R.id.emptyText)
        swipe.setColorSchemeColors(activity.resources.getColor(R.color.accent, null))
        swipe.setOnRefreshListener { activity.refreshData() }
        list.layoutManager = LinearLayoutManager(activity)
        list.setHasFixedSize(true)
        adapter = AppsAdapter(activity.apps) { app ->
            activity.onAppAction(app)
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
        adapter.update(activity.apps)
        emptyText.visibility = if (activity.apps.isEmpty()) View.VISIBLE else View.GONE
    }
}
