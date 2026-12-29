package top.aimusicbattle.radio.util

import java.util.Locale

/** Formats a playback position in milliseconds as m:ss, for example 185000 -> "3:05". */
fun formatMs(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

/** Compact play count, for example 999 -> "999", 1500 -> "1.5K", 2000000 -> "2M". */
fun formatPlayCount(count: Int): String {
    val value = count.coerceAtLeast(0)
    return when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0).replace(".0M", "M")
        value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0).replace(".0K", "K")
        else -> value.toString()
    }
}
