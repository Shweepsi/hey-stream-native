package io.github.shweepsi.heystream.ui.home

import io.github.shweepsi.heystream.core.CatalogItem
import io.github.shweepsi.heystream.core.Section
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Affiches du mur de l'accueil : une lecture par compte, rien d'adulte une fois le code saisi. */
class WallPostersTest {
    private fun item(id: Long, image: String?) = CatalogItem(
        section = Section.MOVIES,
        id = id,
        name = "t$id",
        image = image,
        categoryId = "1",
        extension = null,
        epgChannelId = null,
        rating = null,
        plot = null,
        number = null,
        progress = null,
        watched = false,
    )

    private var unlocked = false
    private var reads = 0
    private var movies = listOf(item(1, "a"), item(2, null), item(3, " "), item(4, "a"), item(5, "b"))
    private val wall = WallPosters(
        unlocked = { unlocked },
        latest = { section, _ -> reads++; if (section == Section.MOVIES) movies else emptyList() },
    )

    @Test fun readsOnceWhileLocked() = runTest {
        wall.load(); wall.load()
        assertEquals(listOf("a", "b"), wall.urls.value) // sans image, vide ou en double : écarté
        assertEquals(2, reads) // films et séries, une seule fois
    }

    @Test fun staysEmptyOnceUnlocked() = runTest {
        unlocked = true; wall.load()
        assertEquals(emptyList<String>(), wall.urls.value); assertEquals(0, reads)
    }

    @Test fun neverRereadsAfterTheCodeIsEntered() = runTest {
        wall.load(); unlocked = true; movies = listOf(item(9, "adulte")); wall.load()
        assertEquals(listOf("a", "b"), wall.urls.value)
    }

    @Test fun anEmptyCatalogGivesAnEmptyWall() = runTest {
        movies = emptyList(); wall.load(); assertEquals(emptyList<String>(), wall.urls.value)
    }

    @Test fun aWallLeftEmptyIsReadAgainAfterARefresh() = runTest {
        movies = emptyList(); wall.load()
        movies = listOf(item(1, "a")); wall.reloadIfEmpty()
        assertEquals(listOf("a"), wall.urls.value)
    }

    @Test fun aFilledWallIsNotReadAgainAfterARefresh() = runTest {
        wall.load(); movies = listOf(item(7, "c")); wall.reloadIfEmpty()
        assertEquals(listOf("a", "b"), wall.urls.value); assertEquals(2, reads)
    }

    @Test fun aRefreshWhileUnlockedLeavesTheWallEmpty() = runTest {
        unlocked = true; wall.load(); movies = listOf(item(9, "adulte")); wall.reloadIfEmpty()
        assertEquals(emptyList<String>(), wall.urls.value); assertEquals(0, reads)
    }

    @Test fun resetForgetsThePreviousAccount() = runTest {
        wall.load(); wall.reset(); assertEquals(emptyList<String>(), wall.urls.value)
        movies = listOf(item(7, "c")); wall.load(); assertEquals(listOf("c"), wall.urls.value)
    }

    @Test fun aFailedReadCanBeRetried() = runTest {
        var closed = true
        val flaky = WallPosters(unlocked = { false }, latest = { _, _ -> if (closed) error("fermé") else listOf(item(1, "a")) })
        flaky.load(); assertEquals(emptyList<String>(), flaky.urls.value)
        closed = false; flaky.load(); assertEquals(listOf("a"), flaky.urls.value)
    }
}
