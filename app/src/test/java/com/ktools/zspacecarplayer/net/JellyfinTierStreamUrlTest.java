package com.ktools.zspacecarplayer.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ktools.zspacecarplayer.model.SongItem;
import com.ktools.zspacecarplayer.player.stream.StreamTier;

import org.junit.Test;

/**
 * 验证三档都选中正确的 Jellyfin item 与容器 URL。
 *
 * <p>关键约束：流畅档 2026-10-30 起改播 NAS 预转的 128kbps AAC 副本（{@code static=true}），
 * 因为服务端实时转码那条流是 chunked、不认 Range、无 Content-Length——磁盘缓存空转、
 * 断流不能续传、首字节 1.6~4.7 秒，且服务端忽略 maxStreamingBitrate 固定出 256kbps。
 */
public class JellyfinTierStreamUrlTest {

    private static final String BASE = "https://jellyfin.example.test/";
    private static final String TOKEN = "probe-token";

    @Test
    public void mappedAacUsesStaticM4aStream() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                // 高品：命中 512k 副本 → 静态 m4a
                assertEquals(BASE + "Audio/aac-copy/stream.m4a?api_key=" + TOKEN + "&static=true",
                        api.getStreamUrlForTier("source-flac", "", StreamTier.HIGH, "aac-copy", ""));
                // 原曲本身是有损格式：它自己就是最好的来源，不再转一次
                assertEquals(BASE + "Audio/source-mp3/stream.mp3?api_key=" + TOKEN + "&static=true",
                        api.getStreamUrlForTier("source-mp3", "", StreamTier.HIGH, "source-mp3", ""));
            }
        });
    }

    @Test
    public void unmappedHighFallsBackToSmoothTier() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                // 高品副本缺失 → 退回流畅档；流畅副本也没有 → 才用服务端实时转码。
                // 绝不退回无损原件：那正是高品档要避开的（会一次吃掉 100+KB/s）。
                assertEquals(BASE + "Audio/unmapped/stream.mp3?api_key=" + TOKEN
                                + "&static=false&maxStreamingBitrate=128000",
                        api.getStreamUrlForTier("unmapped", "", StreamTier.HIGH, "", ""));
            }
        });
    }

    /** 流畅档命中预转副本：必须是 static=true 的 m4a（有总长、认 Range）。 */
    @Test
    public void smoothTierPrefersStaticAacCopy() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                assertEquals(BASE + "Audio/smooth-copy/stream.m4a?api_key=" + TOKEN + "&static=true",
                        api.getStreamUrlForTier("source-flac", "", StreamTier.SMOOTH, "", "smooth-copy"));
            }
        });
    }

    /** 流畅档副本缺失：退回服务端实时转码，仍能播（只是退回 chunked 老形态）。 */
    @Test
    public void smoothTierFallsBackToServerTranscode() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                assertEquals(BASE + "Audio/no-copy/stream.mp3?api_key=" + TOKEN
                                + "&static=false&maxStreamingBitrate=128000",
                        api.getStreamUrlForTier("no-copy", "", StreamTier.SMOOTH, "", ""));
            }
        });
    }

    /**
     * 有损原曲在流畅档直接播自己：再转一次只是多一代损失。
     *
     * <p>实测（2026-10-30）{@code static=true} 的 mp3 原件有 Content-Length 且
     * {@code Accept-Ranges: bytes}，续传与缓存都正常，没有非转不可的理由。
     */
    @Test
    public void smoothTierUsesLossyOriginalDirectly() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                assertEquals(BASE + "Audio/mp3-original/stream.mp3?api_key=" + TOKEN + "&static=true",
                        api.getStreamUrlForTier("mp3-original", "", StreamTier.SMOOTH,
                                "", "mp3-original"));
            }
        });
    }

    /** 无损档不受副本影响：仍走原件直传。 */
    @Test
    public void losslessTierIgnoresCopies() {
        withProbe(new Body() {
            @Override
            public void run(JellyfinApiClient api) {
                assertEquals(BASE + "Audio/flac-source/stream.mp3?api_key=" + TOKEN + "&static=true",
                        api.getStreamUrlForTier("flac-source", "", StreamTier.LOSSLESS,
                                "aac-copy", "smooth-copy"));
            }
        });
    }

    /**
     * 有损原曲不得被 128k 副本顶替。
     *
     * <p>扫描时有损原曲已把自己登记为流畅档来源（{@code smoothItemId == id}）。本库 mp3 中位
     * 256kbps，实测 {@code static=true} 原件有 Content-Length 且认 Range——换成 128k 副本
     * 只会白降音质。副本只补给无损原曲（FLAC/WAV，原件 20~44MB、100~151KB/s）。
     */
    @Test
    public void lossyOriginalIsNotOverwrittenBySmoothCopy() {
        SongItem mp3 = new SongItem();
        mp3.setId("mp3-original");
        mp3.setSmoothItemId("mp3-original"); // 扫描时自引用
        assertFalse("有损原曲自引用时不得采纳副本",
                JellyfinApiClient.shouldAdoptSmoothCopy(mp3));

        SongItem flac = new SongItem();
        flac.setId("flac-source");
        flac.setSmoothItemId(""); // 无损原曲：尚未映射
        assertTrue("无损原曲必须采纳副本",
                JellyfinApiClient.shouldAdoptSmoothCopy(flac));

        assertFalse("空 id 不得采纳", JellyfinApiClient.shouldAdoptSmoothCopy(new SongItem()));
        assertFalse("null 不得采纳", JellyfinApiClient.shouldAdoptSmoothCopy(null));
    }

    private interface Body {
        void run(JellyfinApiClient api);
    }

    private static void withProbe(Body body) {
        JellyfinApiClient api = JellyfinApiClient.getInstance();
        String previousUrl = api.getServerUrl();
        String previousUser = api.getUserId();
        String previousToken = api.getAccessToken();
        try {
            api.setServerUrl(BASE);
            api.setAuthInfo("probe-user", TOKEN);
            body.run(api);
        } finally {
            api.setServerUrl(previousUrl);
            api.setAuthInfo(previousUser, previousToken);
        }
    }
}
