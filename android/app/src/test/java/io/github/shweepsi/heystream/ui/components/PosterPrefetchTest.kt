package io.github.shweepsi.heystream.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.request.CachePolicy
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Affiches téléchargées d'avance : peu à la fois, arrêt si le serveur refuse, rien en mémoire. */
@RunWith(AndroidJUnit4::class)
class PosterPrefetchTest {
    private val asked = mutableListOf<String>()
    private val batches = mutableListOf<List<String>>()

    private fun urls(count: Int) = List(count) { "https://exemple.com/$it.jpg" }

    @Test fun asksEachPosterOnceInOrder() = runTest {
        prefetchPosters(urls(5) + urls(5), fetch = { asked += it; Prefetched.AlreadyCached }, onDownloaded = { batches += it })
        assertEquals(urls(5), asked)
        assertEquals(emptyList<List<String>>(), batches) // déjà là : rien à redessiner
    }

    @Test fun neverMoreThanAFewAtOnce() = runTest {
        var running = 0
        var peak = 0
        prefetchPosters(urls(20), fetch = {
            running++
            peak = maxOf(peak, running)
            delay(10)
            running--
            Prefetched.Downloaded(1)
        })
        assertEquals(PREFETCH_PARALLEL, peak)
    }

    @Test fun announcesDownloadsInBatchesThenTheRest() = runTest {
        prefetchPosters(urls(PREFETCH_BATCH + 3), fetch = { Prefetched.Downloaded(1) }, onDownloaded = { batches += it })
        assertEquals(listOf(PREFETCH_BATCH, 3), batches.map { it.size })
        assertEquals(urls(PREFETCH_BATCH + 3), batches.flatten())
    }

    @Test fun stopsWhenTheServerKeepsFailing() = runTest {
        prefetchPosters(urls(50), fetch = { asked += it; Prefetched.Failed })
        assertEquals(PREFETCH_MAX_FAILURES, asked.size)
    }

    @Test fun aFewMissingPostersDoNotStopTheRest() = runTest {
        prefetchPosters(urls(50), fetch = { asked += it; if (asked.size % 2 == 0) Prefetched.Failed else Prefetched.Downloaded(1) })
        assertEquals(50, asked.size)
    }

    @Test fun hugePostersStopAtTheByteBudget() = runTest {
        prefetchPosters(urls(50), fetch = { asked += it; Prefetched.Downloaded(PREFETCH_MAX_BYTES / 4) })
        assertEquals(4, asked.size)
    }

    @Test fun leavingTheScreenStopsTheDownloads() = runTest {
        val job = launch { prefetchPosters(urls(50), fetch = { asked += it; delay(1_000); Prefetched.Downloaded(1) }) }
        runCurrent()
        job.cancelAndJoin()
        assertEquals(PREFETCH_PARALLEL, asked.size)
    }

    @Test fun prefetchedPostersStayOutOfMemory() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val request = prefetchRequest(context, "https://exemple.com/a.jpg")
        assertEquals(CachePolicy.DISABLED, request.memoryCachePolicy)
        assertEquals(CachePolicy.ENABLED, request.networkCachePolicy)
        assertEquals(CachePolicy.ENABLED, request.diskCachePolicy)
    }
}
