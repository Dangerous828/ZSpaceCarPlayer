package com.ktools.zspacecarplayer.player.stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 已知系统有损流不得触发 16 字节无损嗅探；可疑原件必须保留嗅探。 */
public class SystemCodecStreamPolicyTest {

    @Test
    public void skipsPreTranscodedAacAndRealtimeMp3() throws Exception {
        String m4a = "https://jellyfin.test/Audio/high/stream.m4a?api_key=k&static=true";
        String proxyMp3 = "http://127.0.0.1:30141/stream?u="
                + java.net.URLEncoder.encode("https://jellyfin.test/Audio/source/stream.mp3"
                        + "?api_key=k&static=false", "UTF-8");
        assertEquals(m4a, HttpProxyServer.extractRemoteUrl(m4a));
        assertTrue(BufferingPolicy.isKnownSystemCodecStream(m4a));
        assertTrue(BufferingPolicy.isKnownSystemCodecStream(
                "https://jellyfin.test/Audio/source/stream.mp3?api_key=k&static=false"
                        + "&maxStreamingBitrate=128000"));
        assertTrue(BufferingPolicy.isKnownSystemCodecStream(
                "https://jellyfin.test/Audio/smooth/stream.m4a?api_key=k&static=true"));
        assertTrue("拆出远端 URL 后也必须可判定",
                BufferingPolicy.isKnownSystemCodecStream(HttpProxyServer.extractRemoteUrl(proxyMp3)));
    }

    @Test
    public void preservesOriginalAndLosslessProbing() {
        assertFalse("static=true 原件直传可能是 FLAC/WAV",
                BufferingPolicy.isKnownSystemCodecStream(
                        "https://jellyfin.test/Audio/source/stream.mp3?api_key=k&static=true"));
        assertFalse(BufferingPolicy.isKnownSystemCodecStream(
                "https://jellyfin.test/Audio/source/stream.flac?api_key=k&static=true"));
        assertFalse(BufferingPolicy.isKnownSystemCodecStream(
                "https://jellyfin.test/Audio/source/stream.wav?api_key=k&static=true"));
        assertFalse("实时 FLAC 转码仍不是明确的有损系统流",
                BufferingPolicy.isKnownSystemCodecStream(
                        "https://jellyfin.test/Audio/source/stream.flac?api_key=k&static=false"
                                + "&audioCodec=flac"));
        assertFalse(BufferingPolicy.isKnownSystemCodecStream(null));
        assertFalse(BufferingPolicy.isKnownSystemCodecStream("/music/song.m4a"));
    }
}
