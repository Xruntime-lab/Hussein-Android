package cc.loc.hussein.app

import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

class ContactScreen : Screen {
    private lateinit var activity: MainActivity
    private lateinit var nameInput: EditText
    private lateinit var contactInput: EditText
    private lateinit var messageInput: EditText
    private lateinit var status: TextView
    private var sending = false

    override fun createView(activity: MainActivity): View {
        this.activity = activity
        val v = LayoutInflater.from(activity).inflate(R.layout.screen_contact, null)
        nameInput = v.findViewById(R.id.nameInput)
        contactInput = v.findViewById(R.id.contactInput)
        messageInput = v.findViewById(R.id.messageInput)
        status = v.findViewById(R.id.status)
        v.findViewById<View>(R.id.sendBtn).setOnClickListener { send() }
        return v
    }

    override fun onShow() {}

    override fun onHide() {}

    override fun onDataUpdated() {}

    private fun send() {
        if (sending) return
        val n = nameInput.text.toString().trim().take(80)
        val c = contactInput.text.toString().trim().take(120)
        val m = messageInput.text.toString().trim().take(3000)
        if (n.isEmpty() || m.isEmpty()) {
            Toast.makeText(activity, R.string.contact_required, Toast.LENGTH_SHORT).show()
            return
        }
        sending = true
        status.visibility = View.GONE
        val body = JSONObject()
            .put("n", n)
            .put("c", c)
            .put("m", m)
            .put("h", "")
            .toString()
        Thread {
            val resp = ApiClient.postJson(ApiClient.BASE + "/api/contact", body)
            var ok = false
            if (resp != null) {
                try {
                    ok = JSONObject(resp).optBoolean("ok", false)
                } catch (e: Exception) {
                    ok = false
                }
            }
            activity.runOnUiThread {
                sending = false
                status.visibility = View.VISIBLE
                if (ok) {
                    status.text = activity.getString(R.string.contact_sent)
                    status.setTextColor(activity.resources.getColor(R.color.accent, null))
                    nameInput.setText("")
                    contactInput.setText("")
                    messageInput.setText("")
                } else {
                    status.text = activity.getString(R.string.contact_error)
                    status.setTextColor(activity.resources.getColor(R.color.danger, null))
                }
            }
        }.start()
    }
}
