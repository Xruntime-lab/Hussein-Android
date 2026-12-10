package cc.loc.hussein.app

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Plain HttpURLConnection client. No third-party HTTP libraries — keeps the app light.
 * Every request sends User-Agent: HusseinApp/3.0.
 *
 * NOTE: the site's POST endpoints (/api/chat, /api/contact) require the same
 * headers a browser sends: Origin: https://hussein.loc.cc and
 * X-Requested-With: hs (the Worker's sameOriginOk check). Without them the
 * server answers 403, so postJson always sends both.
 */
object ApiClient {
    const val BASE = "https://hussein.loc.cc"
    const val UA = "HusseinApp/3.0"
    private const val CONNECT_TIMEOUT = 15000
    private const val READ_TIMEOUT = 20000

    /** GET; returns the response body for any HTTP status, null only on network failure. */
    fun get(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT
                readTimeout = READ_TIMEOUT
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/json")
            }
            readBody(conn)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /** POST JSON; returns the response body for any HTTP status, null only on network failure. */
    fun postJson(url: String, body: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT
                readTimeout = READ_TIMEOUT
                doOutput = true
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Origin", BASE)
                setRequestProperty("X-Requested-With", "hs")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            readBody(conn)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun readBody(conn: HttpURLConnection): String? {
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                ?: return null
            val sb = StringBuilder()
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { r ->
                val buf = CharArray(4096)
                var n: Int
                while (r.read(buf).also { n = it } != -1) sb.append(buf, 0, n)
            }
            sb.toString()
        } catch (e: Exception) {
            null
        }
    }
}
