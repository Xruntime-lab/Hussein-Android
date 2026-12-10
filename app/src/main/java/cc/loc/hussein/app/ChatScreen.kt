package cc.loc.hussein.app

import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import org.json.JSONObject

class ChatScreen : Screen {
    private lateinit var activity: MainActivity
    private lateinit var list: RecyclerView
    private lateinit var input: EditText
    private lateinit var sendBtn: TextView
    private lateinit var adapter: ChatAdapter
    private val messages = ArrayList<ChatMsg>()
    private var sending = false

    override fun createView(activity: MainActivity): View {
        this.activity = activity
        val v = LayoutInflater.from(activity).inflate(R.layout.screen_chat, null)
        list = v.findViewById(R.id.messages)
        input = v.findViewById(R.id.input)
        sendBtn = v.findViewById(R.id.sendBtn)
        val lm = LinearLayoutManager(activity)
        lm.stackFromEnd = true
        list.layoutManager = lm
        list.setHasFixedSize(false)
        if (messages.isEmpty()) {
            val hello = activity.content?.lang(activity.currentLang())?.aiHello ?: ""
            if (hello.isNotEmpty()) messages.add(ChatMsg("assistant", hello))
        }
        adapter = ChatAdapter(messages)
        list.adapter = adapter
        sendBtn.setOnClickListener { send() }
        return v
    }

    override fun onShow() {}

    override fun onHide() {}

    override fun onDataUpdated() {
        // Greeting may arrive with the first content load.
        if (messages.isEmpty()) {
            val hello = activity.content?.lang(activity.currentLang())?.aiHello ?: ""
            if (hello.isNotEmpty()) {
                messages.add(ChatMsg("assistant", hello))
                adapter.notifyItemInserted(messages.size - 1)
            }
        }
    }

    private fun send() {
        if (sending) return
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        messages.add(ChatMsg("user", text.take(400)))
        adapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()
        sending = true
        messages.add(ChatMsg("assistant", activity.getString(R.string.chat_thinking)))
        adapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()

        // The request carries the last 6 messages (without the thinking row).
        val arr = JSONArray()
        val history = messages.dropLast(1).takeLast(6)
        for (m in history) {
            arr.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        val body = JSONObject()
            .put("messages", arr)
            .put("lang", activity.currentLang())
            .toString()

        Thread {
            val resp = ApiClient.postJson(ApiClient.BASE + "/api/chat", body)
            var reply: String? = null
            if (resp != null) {
                try {
                    val root = JSONObject(resp)
                    if (root.optBoolean("ok", false)) reply = root.optString("reply", "")
                } catch (e: Exception) {
                    reply = null
                }
            }
            val finalReply = if (!reply.isNullOrEmpty()) reply
            else activity.getString(R.string.chat_error)
            activity.runOnUiThread {
                sending = false
                if (messages.isNotEmpty()) {
                    messages[messages.size - 1] = ChatMsg("assistant", finalReply)
                    adapter.notifyItemChanged(messages.size - 1)
                    scrollToBottom()
                }
            }
        }.start()
    }

    private fun scrollToBottom() {
        if (messages.isEmpty()) return
        list.scrollToPosition(messages.size - 1)
    }
}
