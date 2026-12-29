package top.aimusicbattle.radio.player

/**
 * Decides when playback should be reported to the platform's play counter.
 *
 * One report per play session: pausing and resuming or buffering does not count
 * again, while moving to another track or replaying a track after it ended does.
 */
class PlayReportTracker {
    private var currentItemId: String? = null
    private var reportedForItem = false

    fun onMediaItemTransition(mediaId: String?) {
        if (mediaId != currentItemId) {
            currentItemId = mediaId
            reportedForItem = false
        }
    }

    fun onPlaybackEnded() {
        reportedForItem = false
    }

    /**
     * Call whenever playback state or the current item may have changed.
     * Returns true at most once per play session, exactly when it should be reported.
     */
    fun shouldReport(mediaId: String?, isPlaying: Boolean): Boolean {
        if (!isPlaying) return false
        val id = mediaId?.takeIf { it.isNotBlank() } ?: return false
        if (id != currentItemId) {
            currentItemId = id
            reportedForItem = false
        }
        if (reportedForItem) return false
        reportedForItem = true
        return true
    }
}
