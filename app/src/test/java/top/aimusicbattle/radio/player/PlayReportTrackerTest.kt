package top.aimusicbattle.radio.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayReportTrackerTest {
    @Test
    fun reportsOncePerPlaySession() {
        val tracker = PlayReportTracker()
        assertTrue(tracker.shouldReport("a", true))
        assertFalse(tracker.shouldReport("a", true))
        assertFalse(tracker.shouldReport("a", false))
        // Resuming after a pause is not a new play.
        assertFalse(tracker.shouldReport("a", true))
    }

    @Test
    fun reportsNewTrackEvenWhenIsPlayingStaysTrue() {
        val tracker = PlayReportTracker()
        assertTrue(tracker.shouldReport("a", true))
        tracker.onMediaItemTransition("b")
        assertTrue(tracker.shouldReport("b", true))
        assertFalse(tracker.shouldReport("b", true))
    }

    @Test
    fun reportsAgainAfterPlaybackEnded() {
        val tracker = PlayReportTracker()
        assertTrue(tracker.shouldReport("a", true))
        tracker.onPlaybackEnded()
        assertFalse(tracker.shouldReport("a", false))
        assertTrue(tracker.shouldReport("a", true))
        assertFalse(tracker.shouldReport("a", true))
    }

    @Test
    fun transitionToSameItemDoesNotReset() {
        val tracker = PlayReportTracker()
        assertTrue(tracker.shouldReport("a", true))
        tracker.onMediaItemTransition("a")
        assertFalse(tracker.shouldReport("a", true))
        tracker.onMediaItemTransition("b")
        assertTrue(tracker.shouldReport("b", true))
    }

    @Test
    fun ignoresMissingIdsAndNotPlayingState() {
        val tracker = PlayReportTracker()
        assertFalse(tracker.shouldReport(null, true))
        assertFalse(tracker.shouldReport("", true))
        assertFalse(tracker.shouldReport("   ", true))
        assertFalse(tracker.shouldReport("a", false))
        assertTrue(tracker.shouldReport("a", true))
    }
}
