package cc.loc.hussein.app

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import java.util.Locale

/**
 * Applies the in-app language (fa/ar/en) to the activity's resources, so
 * getString() returns the right language even when the device locale differs.
 */
open class BaseActivity : Activity() {
    override fun attachBaseContext(newBase: Context) {
        val lang = Store.lang(newBase)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }
}
