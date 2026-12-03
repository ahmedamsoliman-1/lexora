package com.lexora.app.core.network

import com.lexora.app.core.storage.SecureStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

@Serializable
private data class CookieRecord(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresAt: Long? = null,
    val secure: Boolean,
    val hostOnly: Boolean,
)

/**
 * OkHttp cookie jar persisted in encrypted storage.
 *
 * The BFF authenticates with the httpOnly `lexora-session` cookie, so it must
 * survive cold restarts exactly like browser cookies do.
 */
class PersistentCookieJar(private val store: SecureStore) : CookieJar {
    private val lock = Any()
    private val cookies = mutableListOf<Cookie>()

    init {
        load()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            for (incoming in cookies) {
                this.cookies.removeAll {
                    it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
                }
                val sessionCookie = incoming.expiresAt == Long.MIN_VALUE
                if (sessionCookie || incoming.expiresAt > System.currentTimeMillis()) {
                    this.cookies.add(incoming)
                }
            }
            persist()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val valid = cookies.filter { (it.expiresAt == Long.MIN_VALUE || it.expiresAt > now) && it.matches(url) }
            if (valid.size != cookies.size) {
                cookies.removeAll { it.expiresAt != Long.MIN_VALUE && it.expiresAt <= now }
                persist()
            }
            return valid
        }
    }

    fun clear() {
        synchronized(lock) {
            cookies.clear()
            store.remove(KEY)
        }
    }

    fun isEmpty(): Boolean = synchronized(lock) {
        val now = System.currentTimeMillis()
        cookies.none { it.expiresAt == Long.MIN_VALUE || it.expiresAt > now }
    }

    private fun load() {
        val raw = store.getString(KEY) ?: return
        runCatching {
            val records = NetworkJson.decodeFromString<List<CookieRecord>>(raw)
            val now = System.currentTimeMillis()
            records.filter { it.expiresAt == null || it.expiresAt > now }.forEach { record ->
                val builder = Cookie.Builder()
                    .name(record.name)
                    .value(record.value)
                    .path(record.path)
                if (record.hostOnly) builder.hostOnlyDomain(record.domain) else builder.domain(record.domain)
                if (record.secure) builder.secure()
                record.expiresAt?.let { builder.expiresAt(it) }
                cookies.add(builder.build())
            }
        }
    }

    private fun persist() {
        val records = cookies.map {
            CookieRecord(
                name = it.name,
                value = it.value,
                domain = it.domain,
                path = it.path,
                expiresAt = if (it.expiresAt == Long.MIN_VALUE) null else it.expiresAt,
                secure = it.secure,
                hostOnly = it.hostOnly,
            )
        }
        store.putString(KEY, NetworkJson.encodeToString(records))
    }

    private companion object {
        const val KEY = "cookies"
    }
}
