package com.example.carwithin;

/** 停帧检测与关键帧恢复：移植 iOS KeyframeRecovery/PullStallWatchdog 的节奏控制。
 *
 * 连续 {@link #STALL_MS} 没有编码输出时，按 {@link #RETRY_MS} 的间隔请求 IDR，
 * 最多 {@link #MAX_ATTEMPTS} 次；新帧到达后自动复位。首帧尚未出图时也按同样节奏请求，
 * 避免旧逻辑每 0.5 秒无脑请求关键帧浪费带宽。
 */
final class FrameStallRecovery {
    static final long STALL_MS = 5_000;
    static final long RETRY_MS = 1_000;
    static final int MAX_ATTEMPTS = 8;

    private long lastFrameAt = -1;
    private long lastRequestAt = -1;
    private int attempts;
    private boolean stalled;
    private boolean gaveUp;
    private boolean stallNotice;
    private boolean giveUpNotice;

    /** @return 本轮是否应请求关键帧。 */
    boolean shouldRequest(long now, boolean waitingKey) {
        if (lastFrameAt < 0) {
            if (lastRequestAt >= 0 && now - lastRequestAt < RETRY_MS) return false;
            lastRequestAt = now;
            return true;
        }
        boolean stalledNow = now - lastFrameAt >= STALL_MS;
        if (stalledNow && !stalled) {
            stalled = true;
            attempts = 0;
            gaveUp = false;
            stallNotice = true;
        }
        if (!stalledNow && !waitingKey) return false;
        if (gaveUp) return false;
        if (lastRequestAt >= 0 && now - lastRequestAt < RETRY_MS) return false;
        if (++attempts > MAX_ATTEMPTS) {
            gaveUp = true;
            giveUpNotice = true;
            return false;
        }
        lastRequestAt = now;
        return true;
    }

    /** 每编码出一帧调用；停顿恢复时返回停顿毫秒数，正常时返回 -1。 */
    long frame(long now) {
        long gap = lastFrameAt < 0 ? 0 : now - lastFrameAt;
        boolean wasStalled = stalled;
        lastFrameAt = now;
        stalled = false;
        attempts = 0;
        gaveUp = false;
        return wasStalled ? gap : -1;
    }

    /** 当前距上一帧的毫秒数，尚未出帧时返回 0。 */
    long gap(long now) {
        return lastFrameAt < 0 ? 0 : now - lastFrameAt;
    }

    /** 首次进入停帧时返回 true，只返回一次。 */
    boolean takeStallNotice() {
        boolean value = stallNotice;
        stallNotice = false;
        return value;
    }

    /** 重试次数耗尽时返回 true，只返回一次。 */
    boolean takeGiveUpNotice() {
        boolean value = giveUpNotice;
        giveUpNotice = false;
        return value;
    }
}
