package top.aimusicbattle.radio.data

/**
 * Loads every published song, ordered by plays (most played first), by paging
 * through GET /api/songs until the server has no more rows.
 *
 * The dedupe-by-id guard also stops safely against older servers that ignore
 * `offset` and return the same page again.
 */
internal suspend fun loadAllSongs(
    pageSize: Int = RadioApi.PAGE_SIZE,
    maxPages: Int = 100,
    fetchPage: suspend (limit: Int, offset: Int) -> SongsResponse
): List<Song> {
    val byId = LinkedHashMap<String, Song>()
    var offset = 0
    var total: Int? = null
    repeat(maxPages) {
        val response = fetchPage(pageSize, offset)
        val page = response.songs ?: emptyList()
        if (response.total != null) total = response.total
        val before = byId.size
        for (song in page) {
            val id = song.id?.takeIf { it.isNotBlank() } ?: continue
            if (!byId.containsKey(id)) byId[id] = song
        }
        if (page.isEmpty()) return byId.values.toList()
        offset += page.size
        if (byId.size == before) return byId.values.toList()
        val expected = total
        if (expected != null) {
            if (offset >= expected) return byId.values.toList()
        } else if (page.size < pageSize) {
            return byId.values.toList()
        }
    }
    return byId.values.toList()
}
