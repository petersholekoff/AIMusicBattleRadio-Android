package top.aimusicbattle.radio.player

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorsTest {
    @Test
    fun trackSpecificErrors_areSkippable() {
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED))
        assertTrue(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED))
    }

    @Test
    fun networkErrors_areNotSkippable() {
        assertFalse(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED))
        assertFalse(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertFalse(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_IO_UNSPECIFIED))
        assertFalse(isTrackSpecificPlaybackError(PlaybackException.ERROR_CODE_UNSPECIFIED))
    }

    @Test
    fun friendlyPlaybackError_mapsCommonErrorCodes() {
        assertEquals(
            "Network error. Check your connection and try again.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        )
        assertEquals(
            "Network error. Check your connection and try again.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT)
        )
        assertEquals(
            "This track is unavailable right now.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        )
        assertEquals(
            "This track is unavailable right now.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
        )
        assertEquals(
            "This track's audio format is not supported.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED)
        )
        assertEquals(
            "Playback failed. Tap play to try again.",
            friendlyPlaybackError(PlaybackException.ERROR_CODE_UNSPECIFIED)
        )
    }
}
