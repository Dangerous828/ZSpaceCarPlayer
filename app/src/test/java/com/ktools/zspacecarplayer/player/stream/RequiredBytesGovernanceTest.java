package com.ktools.zspacecarplayer.player.stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 高品 / 流畅 / 无损三档的所需速率基线不得串用。 */
public class RequiredBytesGovernanceTest {

    private static final String LOSSLESS =
            "https://jellyfin.test/Audio/source/stream.flac?api_key=k&static=true";
    private static final String HIGH =
            "https://jellyfin.test/Audio/high/stream.m4a?api_key=k&static=true";
    private static final String SMOOTH =
            "https://jellyfin.test/Audio/smooth/stream.m4a?api_key=k&static=true";
    private static final String TRANSCODE =
            "https://jellyfin.test/Audio/source/stream.mp3?api_key=k&static=false";
    private static final long LOSSLESS_RATE = 151_000L;
    private static final long HIGH_RATE = 64_183L;
    private static final long SMOOTH_RATE = 16_384L;

    @Test
    public void highAacNeverReplacesLosslessBaseline() {
        assertFalse(BufferingPolicy.shouldRememberLosslessRate(
                StreamTier.HIGH, HIGH, HIGH_RATE));
        assertFalse(BufferingPolicy.shouldRememberLosslessRate(
                StreamTier.SMOOTH, SMOOTH, SMOOTH_RATE));
        assertTrue(BufferingPolicy.shouldRememberLosslessRate(
                StreamTier.LOSSLESS, LOSSLESS, LOSSLESS_RATE));
        assertTrue(BufferingPolicy.shouldRememberLosslessRate(
                StreamTier.LOSSLESS,
                "https://jellyfin.test/Audio/source/stream.mp3?api_key=k&static=true",
                LOSSLESS_RATE));
        assertFalse(BufferingPolicy.shouldRememberLosslessRate(
                StreamTier.LOSSLESS, LOSSLESS, -1L));
    }

    @Test
    public void smoothUsesItsOwnMeasuredRate() {
        assertEquals(SMOOTH_RATE,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.SMOOTH, SMOOTH, SMOOTH_RATE, LOSSLESS_RATE));
        assertEquals(16_384L,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.SMOOTH, TRANSCODE, 16_384L, LOSSLESS_RATE));
    }

    @Test
    public void unknownStaticSmoothDoesNotBorrowHighAacRate() {
        assertEquals(-1L,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.SMOOTH, SMOOTH, -1L, LOSSLESS_RATE));
        assertEquals(-1L,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.SMOOTH, SMOOTH, -1L, -1L));
    }

    @Test
    public void onlyUnknownChunkedTranscodeBorrowsLosslessBaseline() {
        assertEquals(LOSSLESS_RATE,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.SMOOTH, TRANSCODE, -1L, LOSSLESS_RATE));
        assertEquals(-1L,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.HIGH, HIGH, -1L, LOSSLESS_RATE));
        assertEquals(-1L,
                BufferingPolicy.governanceRequiredBytes(
                        StreamTier.LOSSLESS, LOSSLESS, -1L, LOSSLESS_RATE));
    }
}
