package top.aimusicbattle.radio.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun parsesSongsResponseFromApiShape() {
        val json = """
            {"songs":[
              {"id":"abc123","slug":"demo","title":"Demo Song","playCount":42,
               "owner":{"id":"u1","name":"Laura Meier"},"extraField":true}
            ]}
        """.trimIndent()
        val response = Gson().fromJson(json, SongsResponse::class.java)
        val song = response.songs!!.single()

        assertEquals("abc123", song.id)
        assertEquals("Demo Song", song.displayTitle)
        assertEquals(42, song.playCount)
        assertEquals("Laura Meier", song.artist)
        assertEquals("https://aimusicbattle.top/api/songs/abc123/file", song.audioUrl)
        assertEquals("https://aimusicbattle.top/api/songs/abc123/cover?w=640", song.coverUrl)
    }

    @Test
    fun toleratesMissingAndNullFields() {
        val json = """{"songs":[{"id":"x1","title":null,"owner":null},{"id":"x2"}]}"""
        val response = Gson().fromJson(json, SongsResponse::class.java)
        val songs = response.songs!!

        assertEquals(2, songs.size)
        assertEquals("Untitled", songs[0].displayTitle)
        assertEquals("Unknown artist", songs[0].artist)
        assertEquals(0, songs[0].playCount)
        assertEquals("Unknown artist", songs[1].artist)
        assertEquals("https://aimusicbattle.top/api/songs/x1/file", songs[0].audioUrl)
    }

    @Test
    fun toleratesMissingSongsList() {
        val response = Gson().fromJson("{}", SongsResponse::class.java)
        assertNull(response.songs)
    }

    @Test
    fun blankFieldsFallBackToDefaults() {
        val song = Song(id = "id1", title = "  ", owner = Owner(name = ""))
        assertEquals("Untitled", song.displayTitle)
        assertEquals("Unknown artist", song.artist)
        assertEquals("https://aimusicbattle.top/api/songs/id1/cover?w=640", song.coverUrl)
    }

    @Test
    fun emptySongsListIsTolerated() {
        val response = Gson().fromJson("""{"songs":[]}""", SongsResponse::class.java)
        assertTrue(response.songs!!.isEmpty())
    }

    @Test
    fun parsesTotalAndPlayResponse() {
        val response = Gson().fromJson("""{"songs":[],"total":186}""", SongsResponse::class.java)
        assertEquals(186, response.total)

        val play = Gson().fromJson("""{"playCount":28,"counted":true}""", PlayResponse::class.java)
        assertEquals(28, play.playCount)
        assertEquals(true, play.counted)

        val empty = Gson().fromJson("{}", PlayResponse::class.java)
        assertNull(empty.playCount)
        assertNull(empty.counted)
    }
}
