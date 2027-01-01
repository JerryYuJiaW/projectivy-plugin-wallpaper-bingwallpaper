package tv.projectivy.plugin.wallpaperprovider.photooftheday

import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.time.Duration.Companion.seconds

internal object NetClientManager {
    private val client = OkHttpClient.Builder()
        .callTimeout(5.seconds)
        .build()

    fun request(url: String): String? {
        // DailyWallpaperCache decides when the list is fresh, not a rolling HTTP max-age.
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

        return client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body.string() else null
        }
    }
}
