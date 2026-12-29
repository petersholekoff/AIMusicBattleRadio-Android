package top.aimusicbattle.radio.data

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Keeps the platform's anonymous visitor cookie (amb_vid) on disk so the server's
 * "one counted play per visitor per 10 minutes" rule works across app restarts.
 */
class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val editor = prefs.edit()
        val now = System.currentTimeMillis()
        for (cookie in cookies) {
            val key = "${cookie.name}@${cookie.domain}@${cookie.path}"
            if (cookie.expiresAt <= now) editor.remove(key) else editor.putString(key, cookie.value)
        }
        editor.apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val result = ArrayList<Cookie>()
        for ((key, value) in prefs.all) {
            if (value !is String) continue
            val parts = key.split("@", limit = 3)
            if (parts.size != 3) continue
            val name = parts[0]
            val domain = parts[1]
            val path = parts[2]
            if (url.host != domain && !url.host.endsWith(".$domain")) continue
            val cookie = try {
                Cookie.Builder()
                    .name(name)
                    .value(value)
                    .domain(domain)
                    .path(path)
                    .expiresAt(now + EXPIRY_MS)
                    .build()
            } catch (_: IllegalArgumentException) {
                null
            }
            if (cookie != null) result.add(cookie)
        }
        return result
    }

    private companion object {
        const val PREFS_NAME = "radio_cookies"
        const val EXPIRY_MS = 365L * 24 * 60 * 60 * 1000
    }
}
