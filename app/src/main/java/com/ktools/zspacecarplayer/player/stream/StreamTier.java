package com.ktools.zspacecarplayer.player.stream;

/**
 * 音质档位——<b>由车主手选，绝不自动切换</b>。
 *
 * <p>存在理由（2026-10-08 T1 基准重审，{@code docs/audit_t1_baseline_20261008.md} L2）：市面
 * T1 全部把"用哪一档"作为用户可选项，并把所需带宽讲明白（Amazon：HD 1.5–2Mbps、Ultra HD
 * 5–10Mbps；YouTube Music：Wi-Fi / 蜂窝 / 下载三套独立档）。我们此前只有一条自动选择的取流
 * 形态，外加一个<b>已被车主否决</b>的自动降档（曾由 `StreamRateGovernor` 持有，现已连同档位状态一起删除）。
 * 这一层把选择权交回去：档位只改<b>下一首</b>的取流 URL，链路撑不起无损时由 app 明示，
 * 换不换由人说。
 *
 * <p><b>档位名按服务端实测写，不按请求参数写</b>：2026-10-08 拿同一首歌（181.812s）实测，
 * {@code maxStreamingBitrate=128000 / 320000}、{@code audioBitRate=128000 / 320000}、
 * {@code MaxStreamingBitrate}（大写）、加 {@code enableTranscoding=true}、加
 * {@code audioCodec+audioBitRate+audioSampleRate}——七种请求返回的字节数<b>完全相同</b>
 * （5,819,950B = 256.1kbps）。也就是说这台 Jellyfin 的 mp3 转码固定 256kbps，码率参数一概不认。
 * 所以"流畅档"的真实代价是 <b>31.3 KB/s</b>（仍然只有无损的约 1/3），而不是标签上的 128k；
 * 把 128 写进用户可见文案就是假广告。请求参数仍然带着（无害，且日后服务端配置改了会自动生效）。
 */
public final class StreamTier {

    /** 原件直传：无损 FLAC/WAV 原件，音质最好、要带宽最多。 */
    public static final int LOSSLESS = 0;
    /** 服务端转码 mp3，实测固定 256kbps = 31.3KB/s；持久化档位值 1 固定对应流畅。 */
    public static final int SMOOTH = 1;
    /** NAS 预转 AAC-LC 512kbps，独立文件直传，约需 65KB/s。 */
    public static final int HIGH = 2;

    /** 默认档：不动音质。降级是车主的权利，不是我们的默认行为。 */
    public static final int DEFAULT = LOSSLESS;

    private StreamTier() {
    }

    /**
     * 用户可见的档位名（设置页那颗 pill）。
     */
    public static String label(int tier) {
        switch (clamp(tier)) {
            case HIGH: return "高品";
            case SMOOTH: return "流畅";
            default: return "无损";
        }
    }

    /**
     * 档位说明（设置页副标题）。数字一律按本库与样曲实测，不按请求参数写。
     *
     * <p>流畅档 2026-10-30 起播 NAS 预转的 128kbps AAC 副本：样曲实测
     * 20,177,208B FLAC → 3,816,637B，129.4kbps ≈ 16.2KB/s，写「约需 20KB/s」留了余量。
     */
    public static String describe(int tier) {
        switch (clamp(tier)) {
            case HIGH: return "AAC-LC 512kbps，约需 65KB/s";
            case SMOOTH: return "AAC-LC 128kbps，约需 20KB/s";
            default: return "原始文件直传，本库实测需 100~151KB/s";
        }
    }

    /** 合法性钳制：外部或手动写入的持久化值可能超出有效范围。 */
    public static int clamp(int tier) {
        return tier == HIGH ? HIGH : tier == SMOOTH ? SMOOTH : LOSSLESS;
    }

    /** 循环切换：无损 → 高品 → 流畅 → 无损。 */
    public static int next(int tier) {
        switch (clamp(tier)) {
            case LOSSLESS: return HIGH;
            case HIGH: return SMOOTH;
            default: return LOSSLESS;
        }
    }
}
