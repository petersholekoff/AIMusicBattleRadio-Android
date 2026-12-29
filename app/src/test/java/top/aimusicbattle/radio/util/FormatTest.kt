package top.aimusicbattle.radio.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatMs_formatsMinutesAndSeconds() {
        assertEquals("0:00", formatMs(0))
        assertEquals("0:05", formatMs(5_000))
        assertEquals("0:59", formatMs(59_999))
        assertEquals("1:00", formatMs(60_000))
        assertEquals("3:05", formatMs(185_000))
        assertEquals("59:59", formatMs(3_599_000))
        assertEquals("60:00", formatMs(3_600_000))
    }

    @Test
    fun formatMs_clampsNegativeValues() {
        assertEquals("0:00", formatMs(-1))
        assertEquals("0:00", formatMs(-5_000))
    }

    @Test
    fun formatPlayCount_handlesSmallAndLargeNumbers() {
        assertEquals("0", formatPlayCount(0))
        assertEquals("0", formatPlayCount(-3))
        assertEquals("999", formatPlayCount(999))
        assertEquals("1K", formatPlayCount(1_000))
        assertEquals("1.5K", formatPlayCount(1_500))
        assertEquals("1M", formatPlayCount(1_000_000))
        assertEquals("2.5M", formatPlayCount(2_500_000))
    }
}
