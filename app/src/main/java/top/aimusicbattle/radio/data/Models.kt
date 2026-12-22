package top.aimusicbattle.radio.data

data class SongsResponse(val songs: List<Song> = emptyList())

data class Song(
    val id: String = "",
    val slug: String = "",
    val title: String = "",
    val playCount: Int = 0,
    val owner: Owner = Owner()
) {
    val audioUrl: String get() = "https://aimusicbattle.top/api/songs/$id/file"
    val coverUrl: String get() = "https://aimusicbattle.top/api/songs/$id/cover?w=640"
    val artist: String get() = owner.name
}

data class Owner(
    val id: String = "",
    val name: String = "Unknown artist"
)
