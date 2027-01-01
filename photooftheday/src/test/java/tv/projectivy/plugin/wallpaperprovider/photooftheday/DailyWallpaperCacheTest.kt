package tv.projectivy.plugin.wallpaperprovider.photooftheday

import java.io.File
import java.io.IOException
import java.util.Calendar
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DailyWallpaperCacheTest {
    @get:Rule val folder = TemporaryFolder()
    private val now = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, 31, 23, 59, 59)
    }
    private val file by lazy { File(folder.root, "cache.json") }
    private val calls = AtomicInteger()
    private var response: String? = list("old")

    private fun list(vararg names: String) = names.joinToString(",", """{"images":[""", "]}") {
        """{"title":"$it","url":"/$it","copyright":"author","copyrightlink":"link","extra":42}"""
    }

    private fun cache() = DailyWallpaperCache(file, {
        calls.incrementAndGet()
        response ?: throw IOException("offline")
    }, { now.timeInMillis })

    @Test fun reuseTheEntireListAcrossServiceRestartsAndRefreshAtLocalMidnight() {
        response = list("one", "two")
        assertEquals(listOf("one", "two"), cache().get("a").map { it.title })
        response = list("next")
        val restarted = cache()
        assertEquals(2, restarted.get("a").size)
        assertEquals(1, calls.get())
        now.add(Calendar.SECOND, 1)
        assertEquals("next", restarted.get("a").single().title)
        assertEquals("next", cache().get("a").single().title)
        assertEquals(2, calls.get())
    }

    @Test fun failedUpdatesPreserveLastGoodListAndRetryOnNextRequest() {
        cache().get("a")
        now.add(Calendar.DATE, 1)
        for (bad in listOf(null, "", "not json", list(), list("ok").replace("/ok", " "))) {
            response = bad
            assertEquals("old", cache().get("a").single().title)
        }
        response = list("new")
        assertEquals("new", cache().get("a").single().title)
        assertEquals(7, calls.get())
    }

    @Test fun noCrossSourceFallbackOrStaleResultWhenChangingSettings() {
        cache().get("n=8")
        response = null
        assertTrue(cache().get("n=1").isEmpty())
        assertEquals("old", cache().get("n=8").single().title)
        response = list("today")
        assertEquals("today", cache().get("n=1").single().title)
        assertEquals(3, calls.get())
    }

    @Test fun corruptCacheIsReplacedAndClockRollbackRefreshes() {
        file.writeText("{")
        assertEquals("old", cache().get("a").single().title)
        now.add(Calendar.DATE, -1)
        response = list("back")
        assertEquals("back", cache().get("a").single().title)
        assertEquals(2, calls.get())
    }

    @Test fun readOnlyCacheDoesNotLoseDownloadedImages() {
        val blocked = File(folder.newFile(), "not-a-directory")
        val cache = DailyWallpaperCache(blocked, { list("ok") })
        assertEquals("ok", cache.get("a").single().title)
    }

    @Test fun concurrentRequestsShareOneRefresh() {
        val service = cache()
        val pool = Executors.newFixedThreadPool(4)
        try {
            val results = List(8) { pool.submit<String> { service.get("a").single().title } }
            results.forEach { assertEquals("old", it.get()) }
            assertEquals(1, calls.get())
        } finally {
            pool.shutdownNow()
        }
    }
}
