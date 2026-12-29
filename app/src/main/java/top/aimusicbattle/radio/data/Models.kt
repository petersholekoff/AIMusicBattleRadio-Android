package top.aimusicbattle.radio.data

data class SongsResponse(
    val songs: List<Song>? = null,
    val total: Int? = null
)

/**
 * Fields are nullable because Gson bypasses Kotlin constructors and can leave
 * missing or null JSON values in non-null properties. Use the safe accessors
 * below instead of reading the raw fields in UI code.
 */
data class Song(
    val id: String? = null,
    val slug: String? = null,
    val title: String? = null,
    val playCount: Int = 0,
    val owner: Owner? = null
) {
    val audioUrl: String get() = "${RadioApi.BASE_URL}api/songs/${id.orEmpty()}/file"
    val coverUrl: String get() = "${RadioApi.BASE_URL}api/songs/${id.orEmpty()}/cover?w=640"
    val displayTitle: String get() = title?.takeIf { it.isNotBlank() } ?: "Untitled"
    val artist: String get() = owner?.name?.takeIf { it.isNotBlank() } ?: "Unknown artist"
}

data class Owner(
    val id: String? = null,
    val name: String? = null
)

/** Response of POST /api/songs/{id}/play. */
data class PlayResponse(
    val playCount: Int? = null,
    val counted: Boolean? = null
)
