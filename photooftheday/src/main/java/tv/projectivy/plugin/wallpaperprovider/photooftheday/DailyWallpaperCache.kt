package tv.projectivy.plugin.wallpaperprovider.photooftheday

import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toOkioPath

/** Keep one last-known-good list across service restarts, separate from plugin preferences. */
internal class DailyWallpaperCache(
    private val file: File,
    private val fetch: (String) -> String?,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    @Serializable
    private data class Snapshot(val source: String, val day: String, val images: List<BingWallpaper>)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        allowTrailingComma = true
    }

    // Projectivy can call the service on multiple Binder threads.
    @Synchronized
    fun get(source: String): List<BingWallpaper> {
        // Resolve the TV's current time zone on each call, including after a zone change.
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(clock()))
        val previous = read()?.takeIf { it.source == source && it.images.isNotEmpty() }
        if (previous?.day == today) return previous.images

        val images = try {
            fetch(source)?.let { json.decodeFromString<BingResponse>(it).images }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            // Invalid source URL or invalid JSON.
            null
        }

        // Don't advance the date on failure. A later request can retry the same day.
        if (images.isNullOrEmpty() || images.any { it.url.isBlank() }) {
            return previous?.images.orEmpty()
        }

        save(Snapshot(source, today, images))
        return images
    }

    private fun read(): Snapshot? = try {
        json.decodeFromString<Snapshot>(file.readText())
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun save(snapshot: Snapshot) {
        val temp = File(file.parentFile, file.name + ".tmp")
        try {
            temp.writeText(json.encodeToString(snapshot))
            // Same-directory rename leaves the old list intact on an interrupted write.
            FileSystem.SYSTEM.atomicMove(temp.toOkioPath(), file.toOkioPath())
        } catch (_: IOException) {
            // The downloaded list is still usable if the cache directory is full.
            temp.delete()
        }
    }
}
