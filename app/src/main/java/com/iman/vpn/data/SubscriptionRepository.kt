package com.iman.vpn.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class SubscriptionRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true).build()

    suspend fun fetch(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://", true)) { "فقط لینک HTTPS پذیرفته می‌شود" }
            val request = Request.Builder().url(url).header("User-Agent", "IMAN-VPN/0.1").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = response.body?.string().orEmpty()
                require(body.isNotBlank() && body.length <= 2_000_000) { "محتوای اشتراک خالی یا بیش از حد بزرگ است" }
                body
            }
        }
    }
}
