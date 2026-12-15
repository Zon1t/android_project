package com.example.minigames.core.beacon;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.UUID;

public class BeaconTrackerTest {

    private static final long TIMEOUT = BeaconConfig.SIGNAL_TIMEOUT_MS;

    private static final String FIRST = "AA:BB:CC:DD:EE:01";
    private static final String SECOND = "AA:BB:CC:DD:EE:02";

    /** 두 비콘의 번호가 같아도 MAC 주소로 구분되어야 한다. */
    private final BeaconId id = new BeaconId(new UUID(1, 1), 1, 1);
    private final BeaconTracker tracker = new BeaconTracker();

    @Test
    public void 번호가_같아도_MAC이_다르면_평균을_따로_계산한다() {
        tracker.onReceived(FIRST, id, -50, 0);
        tracker.onReceived(SECOND, id, -90, 0);
        assertEquals(-55, tracker.onReceived(FIRST, id, -60, 10).getAverageRssi(), 0.001);
        assertEquals(-90, tracker.onReceived(SECOND, id, -90, 10).getAverageRssi(), 0.001);
    }

    @Test
    public void 제한_시간이_지나면_신호_없음을_한_번만_알린다() {
        tracker.onReceived(FIRST, id, -50, 0);
        assertTrue(tracker.collectLost(TIMEOUT - 1).isEmpty());

        List<BeaconSignal> lost = tracker.collectLost(TIMEOUT);
        assertEquals(1, lost.size());
        assertEquals(FIRST, lost.get(0).getAddress());
        assertEquals(Proximity.NO_SIGNAL, lost.get(0).getProximity());
        assertTrue(tracker.collectLost(TIMEOUT * 2).isEmpty());
    }

    @Test
    public void 다시_잡히면_이전_평균을_쓰지_않는다() {
        tracker.onReceived(FIRST, id, -50, 0);
        tracker.collectLost(TIMEOUT);
        BeaconSignal signal = tracker.onReceived(FIRST, id, -90, TIMEOUT + 1);
        assertEquals(-90, signal.getAverageRssi(), 0.001);
        assertEquals(Proximity.FAR, signal.getProximity());
    }

    @Test
    public void 알_수_없는_RSSI는_무시한다() {
        assertNull(tracker.onReceived(FIRST, id, 127, 0));
        assertTrue(tracker.collectLost(TIMEOUT).isEmpty());
    }
}
