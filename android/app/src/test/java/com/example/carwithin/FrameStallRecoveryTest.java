package com.example.carwithin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FrameStallRecoveryTest {
    @Test
    public void firstFrameRequestsAtOneSecondIntervals() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        assertTrue(recovery.shouldRequest(0, false));
        assertFalse(recovery.shouldRequest(500, false));
        assertTrue(recovery.shouldRequest(1000, false));
    }

    @Test
    public void flowingsFramesDoNotRequestKeyframes() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        recovery.frame(0);
        recovery.frame(1000);
        assertFalse(recovery.shouldRequest(4000, false));
        assertFalse(recovery.takeStallNotice());
    }

    @Test
    public void stallRequestsThrottledAndReportsOnce() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        recovery.frame(0);
        assertFalse(recovery.shouldRequest(4999, false));
        assertTrue(recovery.shouldRequest(5000, false));
        assertTrue(recovery.takeStallNotice());
        assertFalse(recovery.takeStallNotice());
        assertFalse(recovery.shouldRequest(5500, false));
        assertTrue(recovery.shouldRequest(6000, false));
    }

    @Test
    public void stallGivesUpAfterMaximumAttempts() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        recovery.frame(0);
        int requests = 0;
        for (long at = 5000; at <= 5000 + FrameStallRecovery.MAX_ATTEMPTS * FrameStallRecovery.RETRY_MS * 2;
             at += FrameStallRecovery.RETRY_MS) {
            if (recovery.shouldRequest(at, false)) requests++;
        }
        assertEquals(FrameStallRecovery.MAX_ATTEMPTS, requests);
        assertTrue(recovery.takeGiveUpNotice());
        assertFalse(recovery.shouldRequest(60000, false));
    }

    @Test
    public void recoveryReturnsGapAndResetsState() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        recovery.frame(0);
        assertTrue(recovery.shouldRequest(5000, false));
        assertEquals(6500, recovery.frame(6500));
        assertFalse(recovery.takeStallNotice());
        assertFalse(recovery.shouldRequest(6600, false));
    }

    @Test
    public void waitingForKeyRequestsDuringFlow() {
        FrameStallRecovery recovery = new FrameStallRecovery();
        recovery.frame(0);
        assertTrue(recovery.shouldRequest(1000, true));
        assertFalse(recovery.shouldRequest(1500, true));
        assertTrue(recovery.shouldRequest(2000, true));
    }
}
