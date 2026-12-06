package com.ktools.zspacecarplayer.service;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class GeelyAmpWakeStrategyTest {

    private static final class FakeClock implements GeelyAmpWakeStrategy.Clock {
        long nowMs;

        @Override
        public long elapsedRealtime() {
            return nowMs;
        }
    }

    private static final class FakeAmp implements GeelyAmpWakeStrategy.AmpController {
        int maxVolume = 10;
        int currentVolume;
        boolean muted;
        /** false = 模拟「这台 ROM 读不到静音标志」, 唤醒必须 fail-safe 跳过 */
        boolean muteReadable = true;
        final List<Integer> writes = new ArrayList<Integer>();

        @Override
        public int getMaxMusicVolume() {
            return maxVolume;
        }

        @Override
        public int getMusicVolume() {
            return currentVolume;
        }

        @Override
        public boolean isMusicMuted() {
            return muted;
        }

        @Override
        public GeelyAmpWakeStrategy.MuteState readMuteState() {
            if (!muteReadable) {
                return GeelyAmpWakeStrategy.MuteState.UNKNOWN;
            }
            return muted ? GeelyAmpWakeStrategy.MuteState.MUTED
                    : GeelyAmpWakeStrategy.MuteState.UNMUTED;
        }

        @Override
        public void setMusicVolume(int volume) {
            writes.add(volume);
        }
    }

    /** 可注入的用户音量意图源: lastChangeAtMs < 0 表示从未观察到用户改动。 */
    private static final class FakeUserIntent implements GeelyAmpWakeStrategy.UserVolumeIntent {
        long lastChangeAtMs = -1L;

        @Override
        public long lastUserChangeAtMs() {
            return lastChangeAtMs;
        }

        @Override
        public void notifyAppVolumeWriteStart() {
        }

        @Override
        public void notifyAppVolumeWriteEnd(int writtenVolume) {
        }
    }

    @Test
    public void masterMuteIsNeverUndoneByWake() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        // 实车复现形态: ROM 静音键保持音量值但置 mute 标志, setStreamVolume 会隐式解除
        amp.currentVolume = 5;
        amp.muted = true;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(1L));
        Assert.assertTrue(amp.writes.isEmpty());
    }

    @Test
    public void zeroSystemVolumeIsNeverUnmutedOrRaised() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 0;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertFalse(strategy.wake(1L));
        Assert.assertTrue(amp.writes.isEmpty());
    }

    @Test
    public void fiveSecondWindowAppliesAcrossDifferentKeys() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertTrue(strategy.wake(10L));
        Assert.assertEquals(1, amp.writes.size());

        // 新 key 在 5s 限频窗口内: 限频拦截, 不写音量
        clock.nowMs = 4999L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.RATE_LIMITED, strategy.wakeDetailed(11L));
        Assert.assertEquals(1, amp.writes.size());

        clock.nowMs = 5000L;
        Assert.assertTrue(strategy.wake(11L));
    }

    @Test
    public void sameEpisodeRetryAllowedWithinWindowThenTerminal() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        // 首次唤醒 (原样重发当前音量 = 1 次写入)
        Assert.assertTrue(strategy.wake(10L));
        Assert.assertEquals(1, amp.writes.size());

        // 同 key 在 5s 限频窗口内: 限频拦截 (可重试), 不写音量
        clock.nowMs = 4999L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.RATE_LIMITED, strategy.wakeDetailed(10L));
        Assert.assertEquals(1, amp.writes.size());

        // 5s 后同 key: 处于 20s 重试窗口内 → 允许再次下发 (功放 DSP 晚就绪场景)
        clock.nowMs = 5000L;
        Assert.assertTrue(strategy.wake(10L));
        Assert.assertEquals(2, amp.writes.size());

        // 同 key 超过 20s 重试窗口: 终态拒绝, 不再扰动音量
        clock.nowMs = 30000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(10L));
        Assert.assertEquals(2, amp.writes.size());

        // 新 episode (新 key) 不受旧 episode 窗口影响
        Assert.assertTrue(strategy.wake(11L));
        Assert.assertEquals(3, amp.writes.size());
    }

    @Test
    public void retryWindowIsMeasuredFromEpisodeFirstNudgeNotLastNudge() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        // 首次唤醒于 t=0; 之后每 5s 成功重试一次, 窗口始终以 t=0 (首次) 起算,
        // 最终必然终止 —— 防止"每次成功重试都把窗口续期"造成无限扰动。
        Assert.assertTrue(strategy.wake(7L));
        int writes = 1;
        for (long t = 5000L; t <= 20000L; t += 5000L) {
            clock.nowMs = t;
            if (t - 0L > GeelyAmpWakeStrategy.RETRY_WINDOW_MS) {
                Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(7L));
            } else {
                Assert.assertTrue(strategy.wake(7L));
                writes += 1;
            }
        }
        clock.nowMs = 25000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(7L));
        Assert.assertEquals(writes, amp.writes.size());
        Assert.assertTrue(writes <= 10);
    }

    @Test
    public void fiveSecondLimitIsSharedAcrossStrategyInstances() {
        FakeClock clock = new FakeClock();
        FakeAmp firstAmp = new FakeAmp();
        FakeAmp secondAmp = new FakeAmp();
        firstAmp.currentVolume = 5;
        secondAmp.currentVolume = 5;
        GeelyAmpWakeStrategy.WakeLimiter limiter = new GeelyAmpWakeStrategy.WakeLimiter();
        GeelyAmpWakeStrategy first = new GeelyAmpWakeStrategy(clock, firstAmp, limiter);
        GeelyAmpWakeStrategy second = new GeelyAmpWakeStrategy(clock, secondAmp, limiter);

        Assert.assertTrue(first.wake(1L));
        clock.nowMs = 4999L;
        Assert.assertFalse(second.wake(1L));
        Assert.assertTrue(secondAmp.writes.isEmpty());

        clock.nowMs = 5000L;
        Assert.assertTrue(second.wake(1L));
    }

    @Test
    public void wakeDetailedDistinguishesTerminalSkipFromRetryableRateLimit() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 0;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        // 音量为 0: 终态拦截, 调用方不应重试 (红线)
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(1L));

        // 新 key 正常唤醒
        amp.currentVolume = 5;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(2L));
        // 同 key 在限频窗口内: 限频拦截 (可重试), 不再是终态
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.RATE_LIMITED, strategy.wakeDetailed(2L));

        // 5s 窗口内的新 key: 限频拦截 (不写音量), 窗口过后允许以同一 key 重试
        clock.nowMs = 4999L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.RATE_LIMITED,
                strategy.wakeDetailed(3L));
        Assert.assertEquals(1, amp.writes.size());

        clock.nowMs = 5000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(3L));
        Assert.assertEquals(2, amp.writes.size());
    }

    @Test
    public void unreadableMuteFlagFailsSafeWithoutTouchingVolume() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        // 实车 ROM 上 isMasterMute/isStreamMute 都反射不到: 旧实现回退 false 照常重发,
        // 结果把用户静音打掉 (#2/#3)。现在读不到 = 拿不准 = 不动系统音量。
        amp.currentVolume = 5;
        amp.muteReadable = false;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(1L));
        Assert.assertTrue(amp.writes.isEmpty());
    }

    @Test
    public void userVolumeChangeTerminatesEpisodeNudges() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertTrue(strategy.wake(10L));
        Assert.assertEquals(1, amp.writes.size());

        // 用户把音量从 5 调到 3: 本 episode 剩余 nudge/重试一律终态让位 (#5)
        amp.currentVolume = 3;
        clock.nowMs = 6000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(10L));
        Assert.assertTrue(strategy.isUserIntentBlocked());
        Assert.assertEquals(1, amp.writes.size());

        clock.nowMs = 12000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(10L));
        Assert.assertEquals(1, amp.writes.size());
    }

    @Test
    public void newEpisodeRebaselinesOnUserVolumeAndNeverRestoresOldValue() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertTrue(strategy.wake(10L));
        // 用户调低到 3, 旧 episode 被封; 新 episode (切歌/恢复) 必须以 3 为基线原样重发,
        // 绝不能把音量写回 App 记住的 5 —— 那正是「调低了又被抬回去」的劫持感
        amp.currentVolume = 3;
        clock.nowMs = 6000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(10L));

        clock.nowMs = 12000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(11L));
        Assert.assertEquals(2, amp.writes.size());
        Assert.assertEquals(Integer.valueOf(3), amp.writes.get(1));
        Assert.assertFalse(strategy.isUserIntentBlocked());
    }

    @Test
    public void nudgeYieldsWhileUserIsAdjustingVolume() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        FakeUserIntent intent = new FakeUserIntent();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);
        strategy.setUserVolumeIntent(intent);

        Assert.assertTrue(strategy.wake(20L));
        Assert.assertEquals(1, amp.writes.size());

        // 用户 500ms 前刚按过音量键 (长按连发): 静默期内绝不与用户抢旋钮
        intent.lastChangeAtMs = 6000L;
        clock.nowMs = 6500L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(21L));
        Assert.assertEquals(1, amp.writes.size());

        // 静默期过后, 新 episode 恢复正常唤醒
        clock.nowMs = 12000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(22L));
        Assert.assertEquals(2, amp.writes.size());
    }

    @Test
    public void wakeResumesAfterUserReleasesMuteFlag() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        amp.currentVolume = 5;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertTrue(strategy.wake(30L));
        Assert.assertEquals(1, amp.writes.size());

        // 用户按静音键 (ROM 只置标志、不动音量值): 唤醒必须停手, 不能把标志打掉 (#3)
        amp.muted = true;
        clock.nowMs = 6000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(30L));
        Assert.assertEquals(1, amp.writes.size());

        // 用户解除静音: 车机功放媒体通道此时往往仍静默, 必须允许在同一 episode 内重新唤醒
        amp.muted = false;
        clock.nowMs = 12000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(30L));
        Assert.assertEquals(2, amp.writes.size());
        Assert.assertEquals(Integer.valueOf(5), amp.writes.get(1));
        Assert.assertFalse(strategy.isUserIntentBlocked());
    }

    @Test
    public void wakeResumesAfterUserRaisesVolumeFromZero() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        // 起播时用户处于音量 0: 一律不动系统音量
        amp.currentVolume = 0;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.SKIPPED, strategy.wakeDetailed(40L));
        Assert.assertTrue(amp.writes.isEmpty());

        // 用户把音量抬到 8: 这就是「解除静音后功放通道静默」的场景, 必须在 8 上做净零唤醒
        amp.currentVolume = 8;
        clock.nowMs = 6000L;
        Assert.assertEquals(GeelyAmpWakeStrategy.WakeResult.WOKEN, strategy.wakeDetailed(40L));
        Assert.assertEquals(1, amp.writes.size());
        Assert.assertEquals(Integer.valueOf(8), amp.writes.get(0));
    }

    @Test
    public void wakeNeverWritesIntermediateVolume() {
        FakeClock clock = new FakeClock();
        FakeAmp amp = new FakeAmp();
        // 症状 1 实车形态: 当前 15、max>15。旧实现先写 16 再写回 15, 这台 ROM 上两次
        // setStreamVolume 异步乱序会把 16 残留成用户音量。新实现只写当前值, 净效果恒为零。
        amp.maxVolume = 16;
        amp.currentVolume = 15;
        GeelyAmpWakeStrategy strategy = new GeelyAmpWakeStrategy(clock, amp);

        Assert.assertTrue(strategy.wake(50L));
        Assert.assertEquals(1, amp.writes.size());
        Assert.assertEquals(Integer.valueOf(15), amp.writes.get(0));
    }
}
