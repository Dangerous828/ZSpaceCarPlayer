package com.ktools.zspacecarplayer.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ktools.zspacecarplayer.player.stream.BufferingPolicy;
import com.ktools.zspacecarplayer.player.stream.StreamTier;

import org.junit.Test;

/** 预取身份是建源时的完整 URL，不是只有 songId。 */
public class PrefetchUrlLifecycleTest {

    private static final String OLD_URL = "https://jellyfin.test/Audio/next/stream.m4a"
            + "?api_key=old-token&static=true";
    private static final String NEW_URL = "https://jellyfin.test/Audio/next/stream.m4a"
            + "?api_key=new-token&static=true";
    private static final String NEXT = "next";

    @Test
    public void sameSongWithRotatedTokenInvalidatesOldUrl() {
        assertFalse(NEW_URL.equals(OLD_URL));
        assertFalse(BufferingPolicy.isSamePrefetch(NEXT, OLD_URL, NEXT, NEW_URL));
    }

    @Test
    public void sameSongWithChangedTierInvalidatesOldUrl() {
        String prefetchedUrl = url(StreamTier.SMOOTH, "token");
        String newUrl = url(StreamTier.HIGH, "token");
        assertFalse(newUrl.equals(prefetchedUrl));
        assertFalse(BufferingPolicy.isSamePrefetch(NEXT, prefetchedUrl, NEXT, newUrl));
    }

    @Test
    public void exactUrlIsReusedButDifferentNextSongIsNot() {
        assertTrue(BufferingPolicy.isSamePrefetch(NEXT, OLD_URL, NEXT, OLD_URL));
        assertFalse(BufferingPolicy.isSamePrefetch(NEXT, OLD_URL, "another", OLD_URL));
        assertFalse("第一次预取不能把空 URL 当成已有预取",
                BufferingPolicy.isSamePrefetch(null, null, NEXT, NEW_URL));
    }

    @Test
    public void songOnlyDedupeDoesNotHideUrlRotation() {
        assertFalse("songId 相同不等于 URL 相同",
                BufferingPolicy.isSamePrefetch(NEXT, OLD_URL, NEXT, NEW_URL));
        assertTrue(BufferingPolicy.isSamePrefetch(NEXT, OLD_URL, NEXT, OLD_URL));
        assertFalse(BufferingPolicy.isSamePrefetch(null, OLD_URL, NEXT, OLD_URL));
        assertFalse(BufferingPolicy.isSamePrefetch(NEXT, null, NEXT, OLD_URL));
    }

    private static String url(int tier, String token) {
        if (tier == StreamTier.SMOOTH) {
            return "https://jellyfin.test/Audio/smooth/stream.m4a?api_key=" + token + "&static=true";
        }
        return "https://jellyfin.test/Audio/high/stream.m4a?api_key=" + token + "&static=true";
    }
}
