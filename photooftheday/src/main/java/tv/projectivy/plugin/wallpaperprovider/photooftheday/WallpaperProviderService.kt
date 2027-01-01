package tv.projectivy.plugin.wallpaperprovider.photooftheday

import android.app.Service
import android.content.Intent
import android.os.IBinder
import java.io.File
import tv.projectivy.plugin.wallpaperprovider.api.Event
import tv.projectivy.plugin.wallpaperprovider.api.IWallpaperProviderService
import tv.projectivy.plugin.wallpaperprovider.api.Wallpaper
import tv.projectivy.plugin.wallpaperprovider.api.WallpaperDisplayMode
import tv.projectivy.plugin.wallpaperprovider.api.WallpaperType

class WallpaperProviderService : Service() {
    private val cache by lazy {
        DailyWallpaperCache(File(cacheDir, "daily-wallpapers.json"), NetClientManager::request)
    }

    override fun onCreate() {
        super.onCreate()
        PreferencesManager.init(this)
    }

    override fun onBind(intent: Intent): IBinder = binder

    private val binder = object : IWallpaperProviderService.Stub() {
        override fun getWallpapers(event: Event?): List<Wallpaper> {
            // The synchronous IPC call runs on a Binder thread in the plugin process.
            return cache.get(PreferencesManager.wallpaperSourceUrl).map {
                Wallpaper(
                    "https://www.bing.com" + it.url, WallpaperType.IMAGE,
                    WallpaperDisplayMode.DEFAULT, it.title, it.copyrightlink, it.copyright
                )
            }
        }

        override fun getPreferences(): String {
            return PreferencesManager.export()
        }

        override fun setPreferences(params: String) {
            PreferencesManager.import(params)
        }
    }
}
