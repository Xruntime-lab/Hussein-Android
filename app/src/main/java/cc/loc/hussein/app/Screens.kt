package cc.loc.hussein.app

import android.content.Context
import android.view.View

/** One bottom-nav screen. MainActivity swaps these into its container. */
interface Screen {
    fun createView(activity: MainActivity): View
    fun onShow()
    fun onHide()
    /** Called after fresh data arrived (also stops any swipe-refresh spinner). */
    fun onDataUpdated()
}

internal fun dp(ctx: Context, v: Int): Int =
    (v * ctx.resources.displayMetrics.density).toInt()
