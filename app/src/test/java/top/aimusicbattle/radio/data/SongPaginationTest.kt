package top.aimusicbattle.radio.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SongPaginationTest {
    private fun song(id: String, plays: Int = 0) = Song(id = id, title = "Song $id", playCount = plays)

    @Test
    fun loadsEveryPageInOrder() = runBlocking {
        val all = (1..5).map { song("s$it", 10 - it) }
        val calls = mutableListOf<Int>()
        val result = loadAllSongs(pageSize = 2, maxPages = 10) { limit, offset ->
            calls += offset
            SongsResponse(songs = all.drop(offset).take(limit), total = all.size)
        }
        assertEquals(listOf("s1", "s2", "s3", "s4", "s5"), result.map { it.id })
        assertEquals(listOf(0, 2, 4), calls)
    }

    @Test
    fun stopsWhenServerIgnoresOffset() = runBlocking {
        var calls = 0
        val page = listOf(song("a"), song("b"))
        val result = loadAllSongs(pageSize = 2, maxPages = 10) { _, _ ->
            calls += 1
            SongsResponse(songs = page, total = 10)
        }
        assertEquals(listOf("a", "b"), result.map { it.id })
        assertEquals(2, calls)
    }

    @Test
    fun continuesWhenServerReturnsSmallerPagesButReportsTotal() = runBlocking {
        val all = listOf(song("s1"), song("s2"), song("s3"))
        val result = loadAllSongs(pageSize = 2, maxPages = 10) { _, offset ->
            SongsResponse(songs = all.drop(offset).take(1), total = all.size)
        }
        assertEquals(listOf("s1", "s2", "s3"), result.map { it.id })
    }

    @Test
    fun stopsWithoutTotalOnShortPage() = runBlocking {
        var calls = 0
        val result = loadAllSongs(pageSize = 2, maxPages = 10) { _, offset ->
            calls += 1
            SongsResponse(songs = listOf(song("a"), song("b")).drop(offset))
        }
        assertEquals(listOf("a", "b"), result.map { it.id })
        assertEquals(2, calls)
    }

    @Test
    fun deduplicatesAcrossPagesAndSkipsBlankIds() = runBlocking {
        val result = loadAllSongs(pageSize = 5, maxPages = 5) { _, offset ->
            when (offset) {
                0 -> SongsResponse(songs = listOf(song("a"), song(""), Song(id = null), song("b")), total = 5)
                else -> SongsResponse(songs = listOf(song("b"), song("c"), song("d")), total = 5)
            }
        }
        assertEquals(listOf("a", "b", "c", "d"), result.map { it.id })
    }

    @Test
    fun respectsMaxPagesCap() = runBlocking {
        var next = 0
        val result = loadAllSongs(pageSize = 1, maxPages = 3) { _, _ ->
            val page = listOf(song("s${next++}"))
            SongsResponse(songs = page, total = 1000)
        }
        assertEquals(listOf("s0", "s1", "s2"), result.map { it.id })
    }
}
